package com.rndmodgames.futtoboru.engine.matchday;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * OPP-WATCH (MATCH_DAY.md 1.1 and 1.4): "a man sent to watch them". Before our match the secretary may send the
 * trainer or a committee man to see the opponent play a match of theirs that comes first. The fare is booked at once
 * (by distance to that ground, the placeholder fares of SCT-01, D30). Once their match is played he has seen their
 * eleven for ninety minutes ({@link Perception#watch}: watching is contact), so our view of those men narrows (the
 * opposition card's stars read {@code ClubJudges}, which reads that exposure), and his line (the best and the weakest
 * of them by his own eye, and how sure he is) is kept on the trip for the card. When their match is not played before
 * ours he comes back with nothing; the fare is spent.
 *
 * <p>The AI clubs (D31) go through the same {@link #send}: sometimes ({@link #AI_CHANCE}, one named draw per club and
 * match) and only by their means (a balance of {@link #AI_RESERVE_PENCE} left after the fare), the trainer first.
 * No libGDX; all draws are named forks.
 */
public final class OppositionWatch {

    /** the chance an AI club sends a man to watch its next opponent, when it can (placeholder, D30) */
    public static final double AI_CHANCE = 0.35;
    /** what an AI club keeps in hand after the fare to think it worth it: £20 (placeholder, D30) */
    public static final int AI_RESERVE_PENCE = 20 * 240;
    /** how far ahead an AI secretary looks at his fixtures for one to send a man before (placeholder, D30) */
    public static final int AI_HORIZON_DAYS = 14;
    /** how far ahead the card looks for a fixture a man can be sent ahead for (the Calendar's next weeks) */
    public static final int OPTION_HORIZON_DAYS = 60;

    private OppositionWatch() {
    }

    /**
     * What the hub's card offers for one match of a club.
     *
     * @param target   their match he would watch (null: none comes before ours)
     * @param fare     the fare in pence to that match
     * @param watchers who may go (trainer, committee men)
     * @param trip     the trip already sent for this match, or null
     */
    public record Plan(Match target, int fare, List<Observers.Observer> watchers, OppositionWatchTrip trip) {

        /** @return true when a man can be sent now */
        public boolean canSend() {
            return trip == null && target != null && !watchers.isEmpty();
        }
    }

    /** @return the other side of {@code ours} for {@code club}, or null */
    public static Club opponentOf(SaveGame game, Club club, Match ours) {
        if (game == null || club == null || club.getId() == null || ours == null) {
            return null;
        }
        Long id = club.getId().equals(ours.getHomeClubId()) ? ours.getAwayClubId()
                : club.getId().equals(ours.getAwayClubId()) ? ours.getHomeClubId() : null;
        return id != null ? game.getClubById(id) : null;
    }

    /**
     * Their match to watch: the opponent's last unplayed match dated from {@code today} and before the day of ours,
     * not against us.
     *
     * @return the match, or null when none comes first
     */
    public static Match target(SaveGame game, Club club, Match ours, LocalDate today) {
        Club opp = opponentOf(game, club, ours);
        if (opp == null || today == null || ours.getMatchDateTime() == null || opp.getScheduledMatches() == null
                || Boolean.TRUE.equals(ours.getIsPlayed())) {
            return null;
        }
        LocalDate day = ours.getMatchDateTime().toLocalDate();
        Match best = null;
        for (Match m : opp.getScheduledMatches()) {
            if (m == null || m == ours || m.getId() == null || m.getMatchDateTime() == null
                    || Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeClubId() == null
                    || m.getAwayClubId() == null || club.getId().equals(m.getHomeClubId())
                    || club.getId().equals(m.getAwayClubId())) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isBefore(today) || !d.isBefore(day)) {
                continue;
            }
            if (best == null || m.getMatchDateTime().isAfter(best.getMatchDateTime())) {
                best = m;
            }
        }
        return best;
    }

    /** @return the fare in pence from the club to the ground of {@code watched}: near, same country, far */
    public static int farePence(SaveGame game, Club club, Match watched) {
        PoolRegion own = CandidatePools.regionOf(game, club);
        Club host = watched != null && game != null && watched.getHomeClubId() != null
                ? game.getClubById(watched.getHomeClubId()) : null;
        PoolRegion there = host != null ? CandidatePools.regionOf(game, host) : null;
        if (own == null || there == null) {
            return WatchTrips.FARE_COUNTRY;
        }
        if (own.dataId().equals(there.dataId())) {
            return WatchTrips.FARE_NEAR;
        }
        return own.country() != null && own.country().equals(there.country()) ? WatchTrips.FARE_COUNTRY
                : WatchTrips.FARE_FAR;
    }

    /** @return the latest trip this club sent for this match of theirs, or null */
    public static OppositionWatchTrip tripFor(SaveGame game, Long club, Long forMatch) {
        OppositionWatchTrip found = null;
        if (game == null || club == null || forMatch == null) {
            return null;
        }
        for (OppositionWatchTrip t : game.getOppositionWatches()) {
            if (club.equals(t.getClub()) && forMatch.equals(t.getForMatch())) {
                found = t;
            }
        }
        return found;
    }

    /** @return what the card offers for this match */
    public static Plan plan(SaveGame game, Club club, Match ours, LocalDateTime now, RandomSource root) {
        OppositionWatchTrip trip = club != null && ours != null ? tripFor(game, club.getId(), ours.getId()) : null;
        Match target = trip == null && now != null ? target(game, club, ours, now.toLocalDate()) : null;
        List<Observers.Observer> watchers = trip == null && target != null ? WatchTrips.watchers(game, club, root)
                : List.of();
        return new Plan(target, target != null ? farePence(game, club, target) : 0, watchers, trip);
    }

    /**
     * Sends {@code observerKey} to watch the opponent of {@code ours}: the fare is booked now, once.
     *
     * @return the trip, or null when no match of theirs comes first, the watcher is not the club's, a man was sent for
     *         this match already, or the club cannot pay ({@link CandidateSources#canAfford})
     */
    public static OppositionWatchTrip send(SaveGame game, Club club, Match ours, String observerKey,
            LocalDateTime now, RandomSource root) {
        if (game == null || club == null || club.getId() == null || ours == null || ours.getId() == null
                || observerKey == null || now == null || tripFor(game, club.getId(), ours.getId()) != null) {
            return null;
        }
        Match target = target(game, club, ours, now.toLocalDate());
        if (target == null) {
            return null;
        }
        Observers.Observer who = null;
        for (Observers.Observer o : WatchTrips.watchers(game, club, root)) {
            if (o.key().equals(observerKey)) {
                who = o;
            }
        }
        int fare = farePence(game, club, target);
        if (who == null || !CandidateSources.canAfford(club, fare)) {
            return null;
        }
        Shortlists.book(club, fare, now);
        Club opp = opponentOf(game, club, ours);
        OppositionWatchTrip trip = new OppositionWatchTrip(club.getId(), opp.getId(), ours.getId(), target.getId(),
                who.key(), who.role(), who.name(), now, fare);
        game.getOppositionWatches().add(trip);
        return trip;
    }

    /** The day: trips whose match was played count what he saw; then the AI clubs may send a man. */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null) {
            return;
        }
        resolve(game, now, root);
        aiSends(game, now, root);
    }

    /** Every open trip whose match was played is over: he saw their eleven; one not played before ours lapses. */
    public static void resolve(SaveGame game, LocalDateTime now, RandomSource root) {
        for (OppositionWatchTrip t : game.getOppositionWatches()) {
            if (t.isDone()) {
                continue;
            }
            Club opp = game.getClubById(t.getOpponent());
            Match watched = matchOf(opp, t.getWatchedMatch());
            if (watched != null && Boolean.TRUE.equals(watched.getIsPlayed())) {
                saw(game, t, opp, watched, root);
                continue;
            }
            Club club = game.getClubById(t.getClub());
            Match ours = matchOf(club, t.getForMatch());
            if (watched == null || ours == null || Boolean.TRUE.equals(ours.getIsPlayed())
                    || (ours.getMatchDateTime() != null
                            && now.toLocalDate().isAfter(ours.getMatchDateTime().toLocalDate()))) {
                t.setDone(true); // their match was not played in time: he comes back with nothing
            }
        }
    }

    private static void saw(SaveGame game, OppositionWatchTrip t, Club opp, Match watched, RandomSource root) {
        t.setDone(true);
        t.setSeen(true);
        boolean home = opp.getId().equals(watched.getHomeClubId());
        TeamSheet sheet = home ? watched.getHomeSheet() : watched.getAwaySheet();
        if (sheet == null) {
            sheet = opp.getTeamSheet();
        }
        Map<Long, Player> squad = TeamSheets.squadById(opp);
        List<Player> men = new ArrayList<>();
        if (sheet != null) {
            for (Long id : sheet.selectedIds()) {
                Player p = id != null ? squad.get(id) : null;
                if (p != null) {
                    men.add(p);
                    Perception.watch(game, t.getObserver(), p, Perception.MATCH_MINUTES);
                }
            }
        }
        Observers.Observer who = null;
        for (Observers.Observer o : Observers.of(game, game.getClubById(t.getClub()), root)) {
            if (o.key().equals(t.getObserver())) {
                who = o;
            }
        }
        if (who == null || men.isEmpty()) {
            return; // he has left the club's service since: what he saw counts, but nobody writes it down
        }
        Player best = null;
        Player weak = null;
        double bestQ = Double.NEGATIVE_INFINITY;
        double weakQ = Double.POSITIVE_INFINITY;
        Map<Perception.Attr, Perception.Range> bestRanges = null;
        for (Player p : men) {
            Map<Perception.Attr, Perception.Range> ranges = view(game, who, p, root);
            double q = quality(ranges, isKeeper(p));
            if (q > bestQ) {
                bestQ = q;
                best = p;
                bestRanges = ranges;
            }
            if (q < weakQ) {
                weakQ = q;
                weak = p;
            }
        }
        t.setBestId(best != null ? best.getId() : null);
        t.setWeakId(weak != null && weak != best ? weak.getId() : null);
        t.setConfidenceKey(bestRanges != null ? Perception.confidenceKey(bestRanges, isKeeper(best)) : null);
    }

    /** One watcher's own ranges on a man, from what he has seen (the same named draws as every view). */
    public static Map<Perception.Attr, Perception.Range> view(SaveGame game, Observers.Observer o, Player p,
            RandomSource root) {
        float minutes = Perception.minutes(game, o, p, null);
        Map<Perception.Attr, Perception.Range> ranges = new java.util.LinkedHashMap<>();
        for (Perception.Attr a : Perception.ATTRIBUTES) {
            ranges.put(a, Perception.perceive(root, o, p, a, minutes, false, false));
        }
        return ranges;
    }

    /** The mean estimate over his attributes (a keeper's for a keeper, the outfield ones otherwise). */
    public static double quality(Map<Perception.Attr, Perception.Range> ranges, boolean keeper) {
        double sum = 0;
        int n = 0;
        for (Map.Entry<Perception.Attr, Perception.Range> e : ranges.entrySet()) {
            boolean keeperAttr = e.getKey().group() == Perception.Group.KEEPER;
            if (keeperAttr == keeper && e.getValue() != null && e.getValue().seen()) {
                sum += e.getValue().centre();
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    public static boolean isKeeper(Player p) {
        return p != null && p.getPosition() == Position.GOALKEEPER;
    }

    /** @return the match with this id among the club's scheduled and played matches, or null */
    public static Match matchOf(Club club, Long id) {
        if (club == null || id == null) {
            return null;
        }
        for (List<Match> list : List.of(nonNull(club.getScheduledMatches()), nonNull(club.getPlayedMatches()))) {
            for (Match m : list) {
                if (m != null && id.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }

    private static List<Match> nonNull(List<Match> l) {
        return l != null ? l : List.of();
    }

    /** @return the man a club sends first: its trainer, else its first committee man; null when it has nobody */
    public static Observers.Observer firstWatcher(SaveGame game, Club club, RandomSource root) {
        Observers.Observer pick = null;
        for (Observers.Observer o : WatchTrips.watchers(game, club, root)) {
            if (pick == null || (Observers.TRAINER.equals(o.role()) && !Observers.TRAINER.equals(pick.role()))) {
                pick = o;
            }
        }
        return pick;
    }

    /**
     * A fixture of ours a man can be sent ahead for.
     *
     * @param ours     our match
     * @param opponent its other side
     * @param target   their match he would watch first
     * @param fare     the fare in pence to it
     */
    public record Option(Match ours, Club opponent, Match target, int fare) {
    }

    /**
     * OPP-WATCH findability: the nearest of our fixtures to come (within {@link #OPTION_HORIZON_DAYS}) whose opponent
     * plays a match first and for which nobody was sent yet, nearest first.
     *
     * @param except a match to leave out (the one on screen), or null
     * @param limit  how many at most
     */
    public static List<Option> options(SaveGame game, Club club, LocalDate today, Match except, int limit) {
        List<Option> out = new ArrayList<>();
        if (game == null || club == null || club.getId() == null || today == null) {
            return out;
        }
        for (Match m : comingMatches(club, today, today.plusDays(OPTION_HORIZON_DAYS))) {
            if (out.size() >= limit) {
                break;
            }
            if (m == except || tripFor(game, club.getId(), m.getId()) != null) {
                continue;
            }
            Match target = target(game, club, m, today);
            if (target != null) {
                out.add(new Option(m, opponentOf(game, club, m), target, farePence(game, club, target)));
            }
        }
        return out;
    }

    /** @return the club's unplayed matches with both sides known, dated from {@code today} to {@code last} */
    public static List<Match> comingMatches(Club club, LocalDate today, LocalDate last) {
        List<Match> out = new ArrayList<>();
        if (club == null || club.getScheduledMatches() == null) {
            return out;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getId() == null || m.getMatchDateTime() == null || m.getHomeClubId() == null
                    || m.getAwayClubId() == null || Boolean.TRUE.equals(m.getIsPlayed())
                    || m.getMatchDateTime().toLocalDate().isBefore(today)
                    || m.getMatchDateTime().toLocalDate().isAfter(last)) {
                continue;
            }
            out.add(m);
        }
        out.sort(java.util.Comparator.comparing(Match::getMatchDateTime));
        return out;
    }

    /**
     * The AI side (D31): each club the player does not run may send its trainer (else a committee man) to watch its
     * next opponent, through {@link #send}, when a match of theirs comes first, its one draw says so and the fare
     * leaves it {@link #AI_RESERVE_PENCE} in hand.
     *
     * @return the trips sent today
     */
    public static int aiSends(SaveGame game, LocalDateTime now, RandomSource root) {
        int sent = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club)) {
                continue;
            }
            if (aiConsiders(game, club, now, root) != null) {
                sent++;
            }
        }
        return sent;
    }

    /**
     * One AI club's choice: for its matches of the next {@link #AI_HORIZON_DAYS} days, the first with a match of the
     * opponent's to watch first, no man sent yet, a draw under {@link #AI_CHANCE} (one named draw per club and match,
     * so the answer does not change from day to day) and the means to pay (package: tested).
     */
    static OppositionWatchTrip aiConsiders(SaveGame game, Club club, LocalDateTime now, RandomSource root) {
        if (root == null) {
            return null;
        }
        LocalDate today = now.toLocalDate();
        for (Match ours : comingMatches(club, today, today.plusDays(AI_HORIZON_DAYS))) {
            if (tripFor(game, club.getId(), ours.getId()) != null) {
                continue;
            }
            Match target = target(game, club, ours, today);
            if (target == null
                    || root.fork("oppwatch:" + club.getId() + ":" + ours.getId()).nextDouble() >= AI_CHANCE) {
                continue;
            }
            int fare = farePence(game, club, target);
            BigDecimal after = CandidateSources.balanceAfter(club, fare);
            if (after.compareTo(Shortlists.pounds(AI_RESERVE_PENCE)) < 0) {
                return null;
            }
            Observers.Observer pick = firstWatcher(game, club, root);
            return pick != null ? send(game, club, ours, pick.key(), now, root) : null;
        }
        return null;
    }
}
