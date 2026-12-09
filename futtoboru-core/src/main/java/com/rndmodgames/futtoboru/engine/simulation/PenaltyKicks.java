package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;

/**
 * MATCH-05: the penalty kick in the instant result, from the day the laws bring it in ({@code rules.penaltyKick} in
 * the era data, IFAB June 1891, in force from 1 September 1891). Before that date nothing here is drawn, so a match
 * reads exactly as it did.
 *
 * <p>In each half each side may be given a penalty (a {@link #AWARD_PER_HALF} chance, placeholder D30 until RS-91
 * gives a band). The side's penalty man takes it: the man the sheet names ({@link TeamSheet#getPenaltyTakerId}) when
 * he is on it, else the best by attributes ({@link #taker}); AI clubs and the secretary's side follow the same rule
 * (D31). His skill against the other keeper's decides it: scored, saved or put wide. Every draw comes from the match's
 * own {@code "penalties"} fork, so the other draws of the match are untouched.
 *
 * <p>Saved on the match as {@link #encode}: one kick per entry, its minute, side, taker and result.
 */
public final class PenaltyKicks {

    /** How a kick ended. */
    public enum Result {
        SCORED, SAVED, MISSED
    }

    /**
     * One kick.
     *
     * @param minute    the minute (a scored kick: its goal's minute once the goals have minutes)
     * @param home      the home side took it
     * @param takerId   person id of the man who took it
     * @param result    scored, saved or missed
     * @param goalIndex a scored kick: the index of its goal in the side's goals (scorer order); -1 otherwise or once
     *                  saved
     */
    public record Kick(int minute, boolean home, Long takerId, Result result, int goalIndex) {

        public Kick {
            if (result == null) {
                throw new IllegalArgumentException("result");
            }
        }
    }

    /** placeholder (D30): the chance a side is given a penalty kick in a half. */
    static final double AWARD_PER_HALF = 0.06;
    /**
     * RULE-EFF1, placeholder (D30): from IFAB 1893 ({@code rules.penaltyForPushing}) pushing in the zone is a penalty
     * offence too, so the chance of a kick in a half grows by this share (the 1891 law: tripping, holding, handling).
     */
    static final double PUSHING_SHARE = 0.15;
    /** placeholder (D30): the share of kicks scored by a taker as good as the keeper. */
    static final double BASE_SCORED = 0.72;
    /** placeholder (D30): how much each point of skill over the keeper's adds to the scored share. */
    static final double SKILL_STEP = 0.03;
    static final double MIN_SCORED = 0.45;
    static final double MAX_SCORED = 0.92;
    /** placeholder (D30): of the kicks not scored, the share put wide or over (the rest the keeper saves). */
    public static final double MISSED_SHARE = 0.4;
    /** a keeper's skill when nobody keeps goal */
    public static final double NO_KEEPER = 3.0;

    private PenaltyKicks() {
    }

    /** True when the laws of the game on {@code date} have the penalty kick (false for a null date: 1888-89). */
    public static boolean inForce(LocalDate date, String competition) {
        return inForce(date, competition, null);
    }

    /** POL-01: as {@link #inForce(LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static boolean inForce(LocalDate date, String competition, String homeCountry) {
        if (date == null) {
            return false;
        }
        return EraRules.matchAt(date, competition, homeCountry).getBoolean("rules.penaltyKick");
    }

    /** True when the fixture is played under laws with the penalty kick. */
    public static boolean inForce(MatchFixture fixture) {
        return fixture.kickOff() != null
                && inForce(fixture.kickOff().toLocalDate(), fixture.competition(), EraRules.countryOf(fixture.home()));
    }

    /**
     * RULE-EFF1: the chance a side is given a kick in a half under the laws on {@code date}: {@link #AWARD_PER_HALF},
     * more by {@link #PUSHING_SHARE} once pushing is a penalty offence (1893). The kicker's second touch (1892) needs
     * nothing here: a kick is one draw with no rebound, which is already the 1892 law.
     */
    public static double awardPerHalf(LocalDate date, String competition) {
        return awardPerHalf(date, competition, null);
    }

    /** POL-01: as {@link #awardPerHalf(LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static double awardPerHalf(LocalDate date, String competition, String homeCountry) {
        if (date == null) {
            return AWARD_PER_HALF;
        }
        return awardPerHalf(EraRules.matchAt(date, competition, homeCountry));
    }

    /** As {@link #awardPerHalf(LocalDate, String)} for one resolved day of the era data. */
    public static double awardPerHalf(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved r) {
        boolean pushing = r.has("rules.penaltyForPushing") && r.getBoolean("rules.penaltyForPushing");
        return AWARD_PER_HALF * (pushing ? 1 + PUSHING_SHARE : 1);
    }

    /** As {@link #awardPerHalf(LocalDate, String)} for the fixture's day. */
    public static double awardPerHalf(MatchFixture fixture) {
        return awardPerHalf(fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null,
                fixture.competition(), EraRules.countryOf(fixture.home()));
    }

    /** A man's skill from the spot: penalty kicks first, his nerve (concentration) a little. */
    public static double skill(Player p) {
        double kick = p.getPenaltyKicks() != null ? p.getPenaltyKicks() : 10.5;
        double nerve = p.getConcentration() != null ? p.getConcentration() : 10.5;
        return 0.8 * kick + 0.2 * nerve;
    }

    /**
     * The side's penalty man: the man the sheet names when he is on it (and in {@code squad}), else the best of the
     * sheet by {@link #skill} (ties to the lower player id); null with nobody on the sheet.
     */
    public static Player taker(TeamSheet sheet, Map<Long, Player> squad) {
        if (sheet == null) {
            return null;
        }
        Long chosen = sheet.getPenaltyTakerId();
        if (chosen != null && sheet.isSelected(chosen) && squad.get(chosen) != null
                && squad.get(chosen).getPerson() != null) {
            return squad.get(chosen);
        }
        Player best = null;
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p == null || p.getPerson() == null) {
                continue;
            }
            if (best == null || skill(p) > skill(best) || (skill(p) == skill(best) && p.getId() < best.getId())) {
                best = p;
            }
        }
        return best;
    }

    /** The keeper's skill against a kick: his keeping line, or {@link #NO_KEEPER} with nobody in goal. */
    public static double keeper(TeamSheet sheet, Map<Long, Player> squad) {
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (sheet.position(s) == Position.GOALKEEPER && sheet.getPlayerId(s) != null) {
                Player k = squad.get(sheet.getPlayerId(s));
                if (k != null) {
                    return TeamRatings.line(k, Position.Line.GOAL);
                }
            }
        }
        return NO_KEEPER;
    }

    /** The scored share for a taker of {@code skill} against a keeper of {@code keeper}. */
    public static double scoredShare(double skill, double keeper) {
        return Math.max(MIN_SCORED, Math.min(MAX_SCORED, BASE_SCORED + SKILL_STEP * (skill - keeper)));
    }

    /**
     * One side's chance of a kick in the half {@code (from, to]}: a draw for the award, then (when given) one for
     * the minute and one for the result. Null when no kick (or no taker).
     *
     * @param squad      the side's men who can still score in the half
     * @param otherSheet the other side's sheet (its keeper)
     * @param otherSquad the other side's men
     */
    static Kick draw(boolean home, TeamSheet sheet, Map<Long, Player> squad, TeamSheet otherSheet,
            Map<Long, Player> otherSquad, int from, int to, RandomSource stream) {
        return draw(home, sheet, squad, otherSheet, otherSquad, from, to, stream, AWARD_PER_HALF);
    }

    /** As above with the half's award chance {@code award} ({@link #awardPerHalf}). */
    static Kick draw(boolean home, TeamSheet sheet, Map<Long, Player> squad, TeamSheet otherSheet,
            Map<Long, Player> otherSquad, int from, int to, RandomSource stream, double award) {
        if (stream.nextDouble() >= award) {
            return null;
        }
        int minute = from + 1 + stream.nextInt(to - from);
        double r = stream.nextDouble();
        Player taker = taker(sheet, squad);
        if (taker == null) {
            return null;
        }
        double scored = scoredShare(skill(taker), keeper(otherSheet, otherSquad));
        Result result = r < scored ? Result.SCORED
                : r < scored + (1 - scored) * MISSED_SHARE ? Result.MISSED : Result.SAVED;
        return new Kick(minute, home, taker.getPerson().getId(), result, -1);
    }

    /**
     * The kicks with the minute of each scored kick's goal ({@code goalIndex} into the side's goal minutes); a kick
     * whose goal has no minute keeps its own. Sorted by minute.
     */
    public static List<Kick> withGoalMinutes(List<Kick> kicks, List<Integer> homeMinutes, List<Integer> awayMinutes) {
        List<Kick> out = new ArrayList<>();
        for (Kick k : kicks) {
            List<Integer> minutes = k.home() ? homeMinutes : awayMinutes;
            int minute = k.minute();
            if (k.result() == Result.SCORED && k.goalIndex() >= 0 && minutes != null
                    && k.goalIndex() < minutes.size() && minutes.get(k.goalIndex()) != null) {
                minute = minutes.get(k.goalIndex());
            }
            out.add(new Kick(minute, k.home(), k.takerId(), k.result(), -1));
        }
        out.sort((a, b) -> Integer.compare(a.minute(), b.minute()));
        return out;
    }

    /** The saved form: {@code minute:H|A:personId:RESULT} per kick, joined by {@code ;}; null for none. */
    public static String encode(List<Kick> kicks) {
        if (kicks == null || kicks.isEmpty()) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        for (Kick k : kicks) {
            if (out.length() > 0) {
                out.append(';');
            }
            out.append(k.minute()).append(':').append(k.home() ? 'H' : 'A').append(':')
                    .append(k.takerId() != null ? k.takerId() : "").append(':').append(k.result().name());
        }
        return out.toString();
    }

    /** The kicks from their saved form; empty for null and anything unreadable is skipped. */
    public static List<Kick> decode(String s) {
        if (s == null || s.isBlank()) {
            return List.of();
        }
        List<Kick> out = new ArrayList<>();
        for (String entry : s.split(";")) {
            String[] p = entry.split(":", -1);
            if (p.length != 4 || !("H".equals(p[1]) || "A".equals(p[1]))) {
                continue;
            }
            try {
                Long taker = p[2].isEmpty() ? null : Long.valueOf(p[2]);
                out.add(new Kick(Integer.parseInt(p[0]), "H".equals(p[1]), taker, Result.valueOf(p[3]), -1));
            } catch (IllegalArgumentException e) {
                // a damaged entry: left out
            }
        }
        return Collections.unmodifiableList(out);
    }
}
