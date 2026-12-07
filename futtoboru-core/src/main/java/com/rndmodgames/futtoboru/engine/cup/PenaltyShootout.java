package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER66-09 (ERA_RULES_1966_1972, Q-ER66-5): kicks from the penalty mark. A level tie whose competition's era says
 * {@code tie.decider} {@code SHOOTOUT} (the European Cup and the Cup Winners' Cup from 1970-71) is settled by five kicks
 * a side, taken in turn, stopped as soon as one side cannot be caught, then one kick each until one side scores and the
 * other does not. Before the era event nothing here is read: the lot or the coin decides as before.
 * <p>
 * The takers: the order the secretary chose on the sheet ({@link TeamSheet#getShootoutTakerIds}), the rest from the
 * trainer's list ({@link #trainerList}: best from the spot first, the keeper last); AI clubs take the trainer's list
 * (D31). After the eleven have kicked the order starts again. Each kick is the taker's skill against the other keeper
 * ({@link PenaltyKicks#scoredShare}), the same law as a penalty in play. Every draw comes from the stream
 * {@code shootout:<match id>}, so the same seed gives the same shoot-out, and no other draw moves. Both engines: the
 * shoot-out is played after the match by the tie's resolver, whatever engine played the ninety minutes.
 */
public final class PenaltyShootout {

    /** Kicks a side takes before sudden death. */
    public static final int KICKS = 5;

    /** The stream prefix of a shoot-out's draws. */
    public static final String STREAM = "shootout:";

    /** The words of {@link #ERA_PARAM}. */
    public static final String REPLAY = "REPLAY";
    public static final String SHOOTOUT = "SHOOTOUT";

    /** The era parameter that brings the shoot-out in. */
    public static final String ERA_PARAM = "tie.decider";

    /** Safety cap on sudden-death rounds (then the first side's last kick decides: never met in practice). */
    static final int SUDDEN_DEATH_CAP = 60;

    /** placeholder (D30): a taker's skill when the side has nobody (a background tie with no squads). */
    static final double EVEN_SKILL = 10.5;

    private PenaltyShootout() {
    }

    /** One kick, in the order taken. */
    public record Kick(boolean home, Long takerId, PenaltyKicks.Result result) {
    }

    /** The shoot-out: kicks scored by each side and every kick. */
    public record Result(int home, int away, List<Kick> kicks) {

        public boolean homeWins() {
            return home > away;
        }

        /** The saved form: {@code H|A:personId:RESULT} per kick, joined by {@code ;}. */
        public String encode() {
            StringBuilder out = new StringBuilder();
            for (Kick k : kicks) {
                if (out.length() > 0) {
                    out.append(';');
                }
                out.append(k.home() ? 'H' : 'A').append(':').append(k.takerId() != null ? k.takerId() : "")
                        .append(':').append(k.result().name());
            }
            return out.toString();
        }
    }

    /** One side at the spot: the takers in order (cycled) and the chance each scores against the other keeper. */
    public interface Side {
        int size();

        Long taker(int i);

        double scored(int i);
    }

    /** A side with no men known: every kick at the even chance ({@code EVEN_SKILL} against an even keeper). */
    public static Side even() {
        double share = PenaltyKicks.scoredShare(EVEN_SKILL, EVEN_SKILL);
        return new Side() {
            @Override
            public int size() {
                return 1;
            }

            @Override
            public Long taker(int i) {
                return null;
            }

            @Override
            public double scored(int i) {
                return share;
            }
        };
    }

    /** A side of {@code takers} (in order) against a keeper of skill {@code keeper}; even with nobody. */
    public static Side side(List<Player> takers, double keeper) {
        if (takers == null || takers.isEmpty()) {
            return even();
        }
        List<Player> list = List.copyOf(takers);
        return new Side() {
            @Override
            public int size() {
                return list.size();
            }

            @Override
            public Long taker(int i) {
                Player p = list.get(i % list.size());
                return p.getPerson() != null ? p.getPerson().getId() : p.getId();
            }

            @Override
            public double scored(int i) {
                return PenaltyKicks.scoredShare(skill(list.get(i % list.size())), keeper);
            }
        };
    }

    /**
     * The trainer's mark of a man for a shoot-out: penalty kicks first, then his kicking (finishing) and his nerve
     * (concentration, the game's composure).
     */
    public static double skill(Player p) {
        double kick = p.getPenaltyKicks() != null ? p.getPenaltyKicks() : EVEN_SKILL;
        double finish = p.getKicking() != null ? p.getKicking() : EVEN_SKILL;
        double nerve = p.getConcentration() != null ? p.getConcentration() : EVEN_SKILL;
        return 0.6 * kick + 0.2 * finish + 0.2 * nerve;
    }

    /**
     * The trainer's list: the men of the sheet's eleven by {@link #skill}, best first (ties to the lower id), the keeper
     * last. Empty without a sheet.
     */
    public static List<Player> trainerList(TeamSheet sheet, Map<Long, Player> squad) {
        List<Player> out = new ArrayList<>();
        if (sheet == null || squad == null) {
            return out;
        }
        Long keeperId = null;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (sheet.position(s) == Position.GOALKEEPER) {
                keeperId = sheet.getPlayerId(s);
            }
        }
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                out.add(p);
            }
        }
        final Long keeper = keeperId;
        out.sort(Comparator.<Player>comparingInt(p -> p.getId().equals(keeper) ? 1 : 0)
                .thenComparing(Comparator.comparingDouble(PenaltyShootout::skill).reversed())
                .thenComparingLong(Player::getId));
        return out;
    }

    /** The order the side kicks in: the secretary's chosen men (on the sheet) first, then the trainer's list. */
    public static List<Player> takers(TeamSheet sheet, Map<Long, Player> squad) {
        List<Player> trainer = trainerList(sheet, squad);
        List<Long> chosen = sheet != null ? sheet.getShootoutTakerIds() : null;
        if (chosen == null || chosen.isEmpty()) {
            return trainer;
        }
        List<Player> out = new ArrayList<>();
        for (Long id : chosen) {
            for (Player p : trainer) {
                if (p.getId().equals(id) && !out.contains(p)) {
                    out.add(p);
                }
            }
        }
        for (Player p : trainer) {
            if (!out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * Plays a shoot-out: who kicks first is a coin on the stream (placeholder, D30), then the kicks in turn.
     *
     * @param stream the shoot-out's own stream ({@code shootout:<match id>})
     */
    public static Result play(Side home, Side away, RandomSource stream) {
        boolean homeFirst = stream.nextBoolean();
        Side first = homeFirst ? home : away;
        Side second = homeFirst ? away : home;
        List<Kick> kicks = new ArrayList<>();
        int a = 0;
        int b = 0;
        for (int i = 0; i < KICKS; i++) {
            if (kick(first, i, homeFirst, stream, kicks)) {
                a++;
            }
            if (decidedEarly(a, b, i + 1, i)) {
                break;
            }
            if (kick(second, i, !homeFirst, stream, kicks)) {
                b++;
            }
            if (decidedEarly(a, b, i + 1, i + 1)) {
                break;
            }
        }
        for (int i = KICKS; a == b && i < KICKS + SUDDEN_DEATH_CAP; i++) {
            boolean x = kick(first, i, homeFirst, stream, kicks);
            boolean y = kick(second, i, !homeFirst, stream, kicks);
            a += x ? 1 : 0;
            b += y ? 1 : 0;
        }
        if (a == b) {
            a++; // the cap: never met in practice
        }
        return homeFirst ? new Result(a, b, Collections.unmodifiableList(kicks))
                : new Result(b, a, Collections.unmodifiableList(kicks));
    }

    /** True when, after {@code takenA} and {@code takenB} kicks, one side of the first five cannot be caught. */
    static boolean decidedEarly(int a, int b, int takenA, int takenB) {
        return a + (KICKS - takenA) < b || b + (KICKS - takenB) < a;
    }

    private static boolean kick(Side side, int i, boolean home, RandomSource stream, List<Kick> kicks) {
        double share = side.scored(i);
        double r = stream.nextDouble();
        PenaltyKicks.Result result = r < share ? PenaltyKicks.Result.SCORED
                : r < share + (1 - share) * PenaltyKicks.MISSED_SHARE ? PenaltyKicks.Result.MISSED
                        : PenaltyKicks.Result.SAVED;
        kicks.add(new Kick(home, side.taker(i), result));
        return result == PenaltyKicks.Result.SCORED;
    }

    // ------------------------------------------------------------------------------------------------ the era

    /** True when the era settles a level tie of {@code competition} on {@code date} by a shoot-out. */
    public static boolean inForce(LocalDate date, String competition) {
        if (date == null || competition == null) {
            return false;
        }
        EraProfile.Resolved r = EraRules.at(date, competition);
        return r.has(ERA_PARAM) && SHOOTOUT.equals(r.getString(ERA_PARAM));
    }

    /**
     * True when {@code match} is a cup tie whose competition the era settles from the penalty mark on its day (the
     * match preview offers the takers then).
     */
    public static boolean mayDecide(SaveGame save, Match match) {
        if (save == null || match == null || match.getMatchType() == null || match.getMatchType() != Match.CUP_MATCH
                || match.getMatchDateTime() == null) {
            return false;
        }
        String comp = EraRules.competitionOf(save, match);
        if (comp == null) {
            com.rndmodgames.futtoboru.data.Competition c = com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar
                    .competitionOf(save, match.getCompetitionId());
            comp = c != null ? c.getDataId() : null;
        }
        return inForce(match.getMatchDateTime().toLocalDate(), comp);
    }

    // ------------------------------------------------------------------------------------------------ a match

    /**
     * The side of {@code match}'s club {@code home} at the spot: its frozen sheet (else the club's standing sheet)
     * against the other side's keeper; even when the club or its men are unknown.
     */
    public static Side sideOf(SaveGame save, Match match, boolean home) {
        if (save == null || match == null) {
            return even();
        }
        Club club = save.getClubById(home ? match.getHomeClubId() : match.getAwayClubId());
        Club other = save.getClubById(home ? match.getAwayClubId() : match.getHomeClubId());
        if (club == null) {
            return even();
        }
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        if (sheet == null) {
            sheet = club.getTeamSheet();
        }
        TeamSheet otherSheet = home ? match.getAwaySheet() : match.getHomeSheet();
        if (otherSheet == null && other != null) {
            otherSheet = other.getTeamSheet();
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        double keeper = otherSheet != null && other != null
                ? PenaltyKicks.keeper(otherSheet, TeamSheets.squadById(other)) : EVEN_SKILL;
        return side(takers(sheet, squad), keeper);
    }

    /** Puts the shoot-out on the match it followed (the tie's resolver reads it from there). */
    public static void record(Match match, Result r) {
        match.setShootout(r.home(), r.away());
        match.setShootoutKicks(r.encode());
    }

    /** The shoot-out after {@code match}, both sides from their sheets, on the match's own stream. */
    public static Result playAfter(SaveGame save, Match match, RandomSource root) {
        RandomSource stream = root.fork(STREAM + match.getId());
        return play(sideOf(save, match, true), sideOf(save, match, false), stream);
    }
}
