package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-08 (D88): the day step {@code internationals.tournament}. On each day of an edition of an international
 * tournament ({@code tournament_*.json}, any competition the data holds fixtures for) it plays that day's fixtures
 * (and any earlier one not yet played, so a career begun during the edition catches up) and keeps them in the
 * edition's saved {@link TournamentState}; the group tables and the knock-out slots are worked out from what was
 * played ({@link Tournament#fromState}). A match of two sides that each have a squad in the game (the men
 * {@link TournamentCallUps} called up) is played by the instant result with the selectors' XIs
 * ({@link InternationalMatch}); a side with no squad in the game plays by its strength (placeholder, D30). A level
 * knock-out tie goes to extra time, then a replay of the final when the competition's rules say so, then lots. Every
 * result goes to the {@link NationalRecord} (and so to the paper). A side the player manages is left for its own match
 * day (NAT-21: {@link #nextFor}, {@link #settle}) when both sides can field a team; else it plays by strength. An edition an older save had under way keeps the H-14a seeded model and is not touched. No
 * tournament, country or year is named here (D80).
 */
public final class TournamentPlay {

    /** Engine id of a match played by the sides' strengths (a side with no squad in the game). */
    public static final String STRENGTH = "strength";

    /** Placeholder (D30): extra time's share of a match's goals (30 of 90 minutes). */
    static final double EXTRA_TIME_SHARE = 1.0 / 3.0;

    private TournamentPlay() {
    }

    /** The day's step on the loaded data; the side the player manages (NAT-21) is left for its match day. */
    public static List<TournamentState.Match> daily(SaveGame game, LocalDateTime today, RandomSource root) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        return daily(game, today, root, db != null ? db.getGameData() : null,
                country -> game != null && country != null && country.equals(NationalJob.country(game)));
    }

    /**
     * @param managed a country whose side the player manages: its matches are left for its match day
     * @return the matches played today, in play order
     */
    public static List<TournamentState.Match> daily(SaveGame game, LocalDateTime today, RandomSource root, GameData data,
            Predicate<String> managed) {
        List<TournamentState.Match> out = new ArrayList<>();
        if (game == null || today == null || root == null || data == null) {
            return out;
        }
        LocalDate day = today.toLocalDate();
        long seed = game.getSeed() == null ? 0L : game.getSeed();
        for (String competition : Tournament.competitions(data)) {
            Tournament.Result empty = Tournament.fromState(data, competition, null, seed);
            boolean drawn = TournamentGen.decidedByQualifying(data, competition);
            LocalDate drawDay = drawn ? TournamentGen.drawDay(data, competition) : null;
            if (empty == null || day.isBefore(drawn ? drawDay : empty.opens())) {
                continue; // a drawn edition opens its state on its draw day, before its first match
            }
            TournamentState state = TournamentState.find(game, competition);
            if (state == null && day.isAfter(empty.closes())) {
                continue; // ended before the career: history on the seeded model
            }
            if (state == null) {
                state = TournamentState.ensure(game, competition, false);
                QualifyingGroups.history(data, competition, state, day); // NAT66C-01: matches before the career met it
            }
            if (state.isSeededModel()) {
                continue; // Q-8: an edition an older save had under way ends on the seeded model
            }
            if (drawn && state.getField() == null) {
                state.setField(draw(game, data, competition, seed));
            }
            playDue(game, day, root, data, competition, state, managed, seed, out);
        }
        QualifyingGroups.settle(game, data, day, seed);
        return out;
    }

    /**
     * NAT-11b: the finals field of a generated edition on its draw day: the sides in outright plus the qualifiers the
     * career's own qualifying produced. A career with no qualifying of its own (begun after it ended) gets the
     * provisional pick by strength (placeholder, D30).
     */
    static List<String> draw(SaveGame game, GameData data, String competition, long seed) {
        String q = TournamentGen.qualifyingOf(data, competition);
        TournamentState qs = TournamentState.find(game, q);
        Tournament.Result qr = qs == null || qs.isSeededModel() ? null : Tournament.fromState(data, q, qs, seed);
        return TournamentGen.field(data, competition, qr, seed);
    }

    private static void playDue(SaveGame game, LocalDate day, RandomSource root, GameData data, String competition,
            TournamentState state, Predicate<String> managed, long seed, List<TournamentState.Match> out) {
        NationalData national = NationalData.of(data);
        NationalData.Competition meta = Tournament.meta(data, competition);
        NationalData.Rules finalReplay = meta == null ? NationalData.Rules.DEFAULT : meta.rules();
        boolean calledUp = meta != null && "round-robin".equals(meta.kind()); // NAT66B-07: the men CallUps named
        Map<String, Double> strength = strengths(national);
        List<Club> clubs = null;
        Tournament.Result now = Tournament.fromState(data, competition, state, seed);
        for (Tournament.Fixture f : now.schedule()) {
            if (f.date().isAfter(day)) {
                break;
            }
            if (state.match(f.id()) != null) {
                continue;
            }
            String home = now.side(f, true);
            String away = now.side(f, false);
            if (home == null || away == null) {
                Log.warn(Log.ENGINE_MATCH, "TournamentPlay", "Fixture " + f.id() + " not played: its sides are not known");
                break; // the round before it is not over (an earlier match left for the player's match day)
            }
            if ((managed.test(home) || managed.test(away))
                    && NationalMatchDay.tournamentSides(game, call(f, home, away)) != null) {
                continue; // NAT-21: the player's own match is played on his match day
            }
            if (clubs == null) {
                clubs = NationalCapped.uniqueClubs(game, day);
            }
            if (f.playoff() && (state.match(Tournament.tieId(f)) == null
                    || state.match(Tournament.tieId(f)).winner() != null)) {
                continue; // NAT-FMT-COPA: a play-off is played only when the legs left the tie level
            }
            TournamentState.Match m = play(game, root, f, home, away, now.host(), strength, finalReplay, clubs,
                    state, calledUp);
            state.getPlayed().add(m);
            out.add(m);
            now = Tournament.fromState(data, competition, state, seed);
        }
    }

    /** One fixture: 90 minutes, then extra time, a replay of the final and lots for a level knock-out tie. */
    private static TournamentState.Match play(SaveGame game, RandomSource root, Tournament.Fixture f, String home,
            String away, String host, Map<String, Double> strength, NationalData.Rules finalReplay, List<Club> clubs,
            TournamentState state, boolean calledUp) {
        // NAT66B-05: a side short of men is made up with generated men (as in the friendlies), so its games have scorers
        CallUps.Fixture cf = call(f, home, away);
        NationalSelection.Squad hs = NationalPool.order(game, home, NationalGenerated.topUp(game, home, f.date(),
                calledUp ? InternationalPlay.squad(clubs, cf, home) : squad(clubs, home, f.date())));
        NationalSelection.Squad as = NationalPool.order(game, away, NationalGenerated.topUp(game, away, f.date(),
                calledUp ? InternationalPlay.squad(clubs, cf, away) : squad(clubs, away, f.date())));
        boolean neutral = f.neutral() || host != null && !home.equals(host);
        Score s = match(game, root, root.fork("tour:" + f.competition() + ":" + f.id()), f, f.id(), home, away, hs, as,
                neutral, host, strength);
        return settle(game, root, f, home, away, host, strength, finalReplay, hs, as, neutral, s, state);
    }

    /**
     * The 90 minutes of a fixture given; extra time, the replay of the final and lots for a level knock-out tie;
     * NAT-FMT-COPA: a first leg stands as played, a second leg decides the tie by its rules ({@link Tournament#decideTie}).
     */
    private static TournamentState.Match settle(SaveGame game, RandomSource root, Tournament.Fixture f, String home,
            String away, String host, Map<String, Double> strength, NationalData.Rules finalReplay, NationalSelection.Squad hs,
            NationalSelection.Squad as, boolean neutral, Score s, TournamentState state) {
        RandomSource own = root.fork("tour:" + f.competition() + ":" + f.id());
        int hEt = s.home;
        int aEt = s.away;
        boolean et = false;
        boolean replay = false;
        boolean lots = false;
        String winner = s.home > s.away ? home : s.away > s.home ? away : null;
        if (f.leg() != null) {
            if (!f.firstLeg()) { // NAT-FMT-COPA: the second leg, or the play-off on its own day, decides the tie
                TournamentState.Match first = state == null ? null : state.match(Tournament.firstLegId(f));
                TournamentState.Match second = state == null ? null : state.match(Tournament.tieId(f));
                int[] one = first == null ? new int[] { 0, 0 } : new int[] { first.homeGoals(), first.awayGoals() };
                Tournament.TieOutcome t;
                if (f.playoff()) {
                    if (s.home == s.away) { // a level play-off: extra time by the sides' strengths
                        et = true;
                        int[] x = Tournament.goals(null, strength, home, away, Tournament.MEAN_GOALS * EXTRA_TIME_SHARE,
                                own.fork("et"));
                        hEt += x[0];
                        aEt += x[1];
                    }
                    String w = hEt > aEt ? home : aEt > hEt ? away : null;
                    int[] two = second == null ? new int[] { 0, 0 }
                            : new int[] { second.homeGoals(), second.awayGoals() };
                    t = Tournament.decideTie(f.leg().decide(), home, away, one, two, () -> w,
                            () -> own.fork("lots").nextBoolean());
                } else {
                    t = Tournament.decideTie(f.leg().decide(), away, home, one, new int[] { s.home, s.away }, null,
                            () -> own.fork("lots").nextBoolean());
                }
                winner = t.winner();
                lots = t.lots();
            }
            return new TournamentState.Match(f.id(), home, away, s.home, s.away, hEt, aEt, et, false, lots, winner,
                    s.engine);
        }
        boolean knockout = !Tournament.groupLike(f.stage());
        if (knockout && winner == null) {
            et = true;
            int[] x = Tournament.goals(host, strength, home, away, Tournament.MEAN_GOALS * EXTRA_TIME_SHARE,
                    own.fork("et"));
            hEt += x[0];
            aEt += x[1];
            winner = hEt > aEt ? home : aEt > hEt ? away : null;
        }
        if (knockout && winner == null && finalReplay.replays(f.stage())) {
            replay = true; // the final alone is replayed; its result decides (lots only if level again)
            Score r = match(game, root, own.fork("replay"), f, f.id() + "-replay", home, away, hs, as, neutral, host,
                    strength);
            winner = r.home > r.away ? home : r.away > r.home ? away : null;
        }
        if (knockout && winner == null) {
            lots = true;
            winner = own.fork("lots").nextBoolean() ? home : away;
        }
        return new TournamentState.Match(f.id(), home, away, s.home, s.away, hEt, aEt, et, replay, lots, winner,
                s.engine);
    }

    private static Map<String, Double> strengths(NationalData national) {
        Map<String, Double> strength = new LinkedHashMap<>();
        for (NationalData.Side s : national.sides()) {
            strength.put(s.country(), s.strength());
        }
        return strength;
    }

    /** A tournament fixture as the match day takes it (its sides known). */
    static CallUps.Fixture call(Tournament.Fixture f, String home, String away) {
        return new CallUps.Fixture(f.id(), f.date(), home, away, f.venue(), f.competition());
    }

    /** The live edition of {@code competition} (saved, not the seeded model, its field drawn), or null. */
    private static Tournament.Result live(SaveGame game, GameData data, String competition) {
        TournamentState state = TournamentState.find(game, competition);
        if (state == null || state.isSeededModel()
                || TournamentGen.decidedByQualifying(data, competition) && state.getField() == null) {
            return null;
        }
        return Tournament.fromState(data, competition, state, game.getSeed() == null ? 0L : game.getSeed());
    }

    /**
     * NAT-21: the first match of the player's country still to be played on or before {@code day}, in any live
     * edition, that both sides can field a team for; else null.
     */
    static CallUps.Fixture nextFor(SaveGame game, LocalDate day, String country) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db == null ? null : db.getGameData();
        if (game == null || day == null || country == null || data == null) {
            return null;
        }
        for (String competition : Tournament.competitions(data)) {
            Tournament.Result now = live(game, data, competition);
            if (now == null) {
                continue;
            }
            TournamentState state = TournamentState.find(game, competition);
            for (Tournament.Fixture f : now.schedule()) {
                if (f.date().isAfter(day)) {
                    break;
                }
                String home = now.side(f, true);
                String away = now.side(f, false);
                if (state.match(f.id()) != null || NationalRecord.has(game, f.id()) || home == null || away == null
                        || !country.equals(home) && !country.equals(away)) {
                    continue;
                }
                CallUps.Fixture c = call(f, home, away);
                if (NationalMatchDay.tournamentSides(game, c) != null) {
                    return c;
                }
            }
        }
        return null;
    }

    /** NAT-21: true when {@code f} is a fixture of a live tournament edition. */
    static boolean isTournament(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        return f != null && f.competition() != null && db != null && db.getGameData() != null
                && Tournament.competitions(db.getGameData()).contains(f.competition())
                && live(game, db.getGameData(), f.competition()) != null;
    }

    /** NAT-21: true when {@code f} is a knock-out match of a live edition. */
    static boolean knockout(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Tournament.Result now = db == null || f == null ? null : live(game, db.getGameData(), f.competition());
        if (now != null) {
            for (Tournament.Fixture x : now.schedule()) {
                if (x.id().equals(f.id())) {
                    return x.decides(); // NAT-FMT-COPA: a first leg settles nothing
                }
            }
        }
        return false;
    }

    /** NAT66B-08: the stage ("final", "semi-final"...) of a live edition's fixture, or null. */
    public static String stageOf(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Tournament.Result now = db == null || f == null ? null : live(game, db.getGameData(), f.competition());
        if (now != null) {
            for (Tournament.Fixture x : now.schedule()) {
                if (x.id().equals(f.id())) {
                    return x.stage();
                }
            }
        }
        return null;
    }

    /**
     * NATARG-16: the stage of the match the winner of {@code f} goes on to in the live edition's draw ("final" after a
     * semi-final), or null when no later fixture takes the winner (a final, a group match, no live edition).
     */
    public static String nextStageOf(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Tournament.Result now = db == null || f == null ? null : live(game, db.getGameData(), f.competition());
        if (now == null) {
            return null;
        }
        String tie = null;
        for (Tournament.Fixture x : now.schedule()) {
            if (x.id().equals(f.id())) {
                tie = x.leg() == null ? x.id() : Tournament.tieId(x);
            }
        }
        for (Tournament.Fixture x : now.schedule()) {
            if (tie != null && (("W:" + tie).equals(x.homeSlot()) || ("W:" + tie).equals(x.awaySlot()))) {
                return x.stage();
            }
        }
        return null;
    }

    /** NAT66B-07: true when {@code f} is a fixture of a round-robin edition (its men are called up match by match). */
    static boolean calledUp(CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        NationalData.Competition meta = db == null || db.getGameData() == null || f == null || f.competition() == null
                ? null : Tournament.meta(db.getGameData(), f.competition());
        return meta != null && "round-robin".equals(meta.kind());
    }

    /**
     * NAT66B-10: whose Association keeps the gate of {@code f}: the host of a live tournament that has one, else the
     * home side of the match.
     */
    static String gateHolder(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Tournament.Result now = db == null || f == null || f.competition() == null ? null
                : live(game, db.getGameData(), f.competition());
        if (now != null && now.host() != null) {
            return now.host();
        }
        return f == null ? null : f.home();
    }

    /** NAT-21: true when the match is played on neutral ground (a side that is not the edition's host). */
    static boolean neutral(SaveGame game, CallUps.Fixture f) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Tournament.Result now = db == null || f == null ? null : live(game, db.getGameData(), f.competition());
        if (now == null) {
            return false;
        }
        for (Tournament.Fixture x : now.schedule()) {
            if (x.id().equals(f.id()) && x.neutral()) {
                return true; // NAT66C-01b: a play-off
            }
        }
        return now.host() != null && !f.home().equals(now.host());
    }

    /**
     * NAT-21: the player's match, played on his match day with {@code r} after 90 minutes: extra time, a replay of the
     * final and lots as for any tie, and the match kept in the edition's saved state so the table and the draw advance.
     *
     * @return null when the fixture is not of a live edition
     */
    static TournamentState.Match settle(SaveGame game, RandomSource root, CallUps.Fixture cf, NationalMatchDay.Sides sides,
            InternationalMatch.Result r) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db == null || cf == null ? null : db.getGameData();
        Tournament.Result now = data == null ? null : live(game, data, cf.competition());
        TournamentState state = now == null ? null : TournamentState.find(game, cf.competition());
        if (state == null || state.match(cf.id()) != null) {
            return null;
        }
        Tournament.Fixture f = null;
        for (Tournament.Fixture x : now.schedule()) {
            if (x.id().equals(cf.id())) {
                f = x;
            }
        }
        if (f == null) {
            return null;
        }
        NationalData.Competition meta = Tournament.meta(data, cf.competition());
        NationalData.Rules finalReplay = meta == null ? NationalData.Rules.DEFAULT : meta.rules();
        TournamentState.Match m = settle(game, root, f, cf.home(), cf.away(), now.host(),
                strengths(NationalData.of(data)), finalReplay, sides.home(), sides.away(),
                f.neutral() || now.host() != null && !cf.home().equals(now.host()),
                new Score(r.homeGoals(), r.awayGoals(), r.engine()), state);
        state.getPlayed().add(m);
        return m;
    }

    private record Score(int home, int away, String engine) {
    }

    /** 90 minutes on the instant result with both XIs, else by strength; the result goes to the national record. */
    private static Score match(SaveGame game, RandomSource root, RandomSource own, Tournament.Fixture f, String key,
            String home, String away, NationalSelection.Squad hs, NationalSelection.Squad as, boolean neutral,
            String host, Map<String, Double> strength) {
        NationalRecord.Entry e;
        Score score;
        if (hs.men().size() >= CallUps.SIDE && as.men().size() >= CallUps.SIDE) {
            InternationalMatch.Result r = InternationalMatch.play(game, root, new InstantMatchEngine(), key,
                    f.date().atTime(InternationalMatch.KICK_OFF),
                    new InternationalMatch.Side(home, CallUps.countryName(home), hs, null),
                    new InternationalMatch.Side(away, CallUps.countryName(away), as, null), f.venue(), neutral);
            score = new Score(r.homeGoals(), r.awayGoals(), r.engine());
            e = new NationalRecord.Entry(key, f.date().toString(), f.competition(), f.venue(), home, away,
                    r.homeGoals(), r.awayGoals(), InternationalPlay.names(hs, r.homeScorerIds()),
                    InternationalPlay.names(as, r.awayScorerIds()), r.homeGoalMinutes(), r.awayGoalMinutes(),
                    r.engine());
        } else {
            int[] g = Tournament.goals(host, strength, home, away, Tournament.MEAN_GOALS, own.fork("90:" + key));
            score = new Score(g[0], g[1], STRENGTH);
            e = new NationalRecord.Entry(key, f.date().toString(), f.competition(), f.venue(), home, away, g[0], g[1],
                    List.of(), List.of(), List.of(), List.of(), STRENGTH);
        }
        if (!NationalRecord.has(game, key)) {
            game.getNationalRecord().add(e);
            InternationalPlay.matchGate(game, CallUps.national(), call(f, home, away), host != null ? host : f.home()); // NAT66B-10
        }
        return score;
    }

    /** The men the selectors called up to the tournament for {@code country}, best first (the XI is the first 11). */
    static NationalSelection.Squad squad(List<Club> clubs, String country, LocalDate day) {
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, day);
        NationalData.SelectionRules rules = row == null ? null : row.rules();
        List<NationalSelection.Chosen> men = new ArrayList<>();
        for (Club club : clubs) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && country.equals(p.getWorldCupSide())) {
                    men.add(new NationalSelection.Chosen(p, club));
                }
            }
        }
        men.sort(Comparator.comparingDouble((NationalSelection.Chosen c) -> -NationalSelection.score(c.player(), rules))
                .thenComparing(c -> c.player().getId() != null ? c.player().getId() : Long.MAX_VALUE));
        return new NationalSelection.Squad(men);
    }
}
