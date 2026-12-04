package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather.Wind;

/**
 * MATCH-04: the toss of the coin before kick-off. The captains toss; the winner chooses ends. With a wind down the
 * ground he takes it at his back for the first half, or (less often) faces it first to have it after the interval when
 * legs are tired; on a still day, or with the wind across the ground, he picks his end by the sun or the slope, which
 * the instant result does not weigh. Recorded on the match ({@link #encode}) for the report and the minute feed.
 *
 * <p>Drawn on the match's own {@code "toss"} fork, so the other draws of the match are untouched. The same rule for
 * every side, AI or not (D31).
 *
 * @param homeWon  the home captain won the toss
 * @param choice   what the winner chose
 * @param wind     the wind of the day
 * @param across   the wind blew across the ground
 */
public record MatchToss(boolean homeWon, Choice choice, Wind wind, boolean across) {

    /** What the winner of the toss chose. */
    public enum Choice {
        /** with the wind at his back in the first half */
        WIND_FIRST,
        /** against the wind first, to have it after the interval */
        WIND_LATER,
        /** the end with the sun at his men's backs (no effect on the result) */
        SUN,
        /** the end playing down the slope (no effect on the result) */
        SLOPE,
        /**
         * TAC-03: he took the kick-off ("the winner picks kick-off or ends"); the loser chose the ends and, with a wind
         * down the ground, took it at his back first
         */
        KICK_OFF
    }

    /** TAC-03: the toss steps of the tactics catalogue ({@code toss} setting). */
    public static final String CAPTAIN_DECIDES = "captainDecides", WIND_FIRST_STEP = "windFirst",
            WIND_LATER_STEP = "windLater", KICK_OFF_STEP = "kickOff";

    /** placeholder (D30): share of winners who take the wind first. */
    static final double WIND_FIRST_SHARE = 0.75;

    public MatchToss {
        if (choice == null || wind == null) {
            throw new IllegalArgumentException(choice + " " + wind);
        }
    }

    /** The toss of a match with this weather, two draws on {@code stream} (the match's {@code "toss"} fork). */
    public static MatchToss draw(MatchWeather weather, RandomSource stream) {
        boolean homeWon = stream.nextDouble() < 0.5;
        double r = stream.nextDouble();
        Choice choice;
        if (weather.windEdge() > 0) {
            choice = r < WIND_FIRST_SHARE ? Choice.WIND_FIRST : Choice.WIND_LATER;
        } else {
            choice = r < 0.5 ? Choice.SUN : Choice.SLOPE;
        }
        return new MatchToss(homeWon, choice, weather.wind(), weather.windAcross());
    }

    /**
     * TAC-03: the toss with each captain's orders from his side's tactic (the {@code toss} setting's step: null or
     * "captainDecides" leave the drawn choice, so the draw is bit for bit as before). The winner's order decides: with
     * the wind first or later (only when the wind favours an end; else the captain picks by the sun or slope as drawn),
     * or the kick-off. Two draws on {@code stream} as {@link #draw(MatchWeather, RandomSource)}, nothing more.
     */
    public static MatchToss draw(MatchWeather weather, RandomSource stream, String homeStep, String awayStep) {
        MatchToss drawn = draw(weather, stream);
        String order = drawn.homeWon ? homeStep : awayStep;
        if (order == null || CAPTAIN_DECIDES.equals(order)) {
            return drawn;
        }
        boolean wind = weather.windEdge() > 0;
        Choice c = drawn.choice;
        if (WIND_FIRST_STEP.equals(order) && wind) {
            c = Choice.WIND_FIRST;
        } else if (WIND_LATER_STEP.equals(order) && wind) {
            c = Choice.WIND_LATER;
        } else if (KICK_OFF_STEP.equals(order)) {
            c = Choice.KICK_OFF;
        }
        return c == drawn.choice ? drawn : new MatchToss(drawn.homeWon, c, drawn.wind, drawn.across);
    }

    /**
     * True when the wind favoured one end (a choice of {@link Choice#WIND_FIRST} or {@link Choice#WIND_LATER}, or
     * TAC-03 a kick-off taken on a windy day: the loser took the wind).
     */
    public boolean windMatters() {
        return choice == Choice.WIND_FIRST || choice == Choice.WIND_LATER
                || choice == Choice.KICK_OFF && wind.edge > 0 && !across;
    }

    /** The edge the wind gave the side with it at its back (0 when it favoured no end). */
    public double edge() {
        return windMatters() && !across ? wind.edge : 0.0;
    }

    /**
     * Who had the wind at their back in a half: +1 the home side, -1 the away side, 0 neither.
     *
     * @param half 1 or 2
     */
    public int windWith(int half) {
        if (!windMatters()) {
            return 0;
        }
        boolean winnerFirst = choice == Choice.WIND_FIRST; // TAC-03: KICK_OFF: the loser had it first
        boolean winnerHasIt = half == 1 ? winnerFirst : !winnerFirst;
        boolean home = winnerHasIt == homeWon;
        return home ? 1 : -1;
    }

    /** The saved form on the match: {@code H|A:CHOICE:WIND:across(0|1)}. */
    public String encode() {
        return (homeWon ? "H" : "A") + ":" + choice.name() + ":" + wind.name() + ":" + (across ? 1 : 0);
    }

    /** The toss from its saved form; null for null or anything unreadable (a match played before MATCH-04). */
    public static MatchToss decode(String s) {
        if (s == null) {
            return null;
        }
        String[] p = s.split(":");
        if (p.length != 4 || !("H".equals(p[0]) || "A".equals(p[0]))) {
            return null;
        }
        try {
            return new MatchToss("H".equals(p[0]), Choice.valueOf(p[1]), Wind.valueOf(p[2]), "1".equals(p[3]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
