package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * RULE-EFF2: the laws of the day that move the instant result's goal expectation, read from the era data like the ECS
 * engine reads them ({@code RulesProfile.fromEra}): the time the referee adds to each half from IFAB 1898
 * ({@code rules.addedTime}) and the advantage from IFAB 1903 ({@code rules.advantage}: an attack fouled need not be
 * stopped). Before 1898 the factor is exactly 1, so every earlier match is draw for draw the same. Every club, the
 * player's and the AI's, plays by the same laws. Numbers are placeholders (D30).
 */
public final class LawGoals {

    /** placeholder (D30): minutes the referee adds to a half from 1898 (the ECS engine adds a share of the dead ball). */
    static final double ADDED_MINUTES_PER_HALF = 1.5;
    /** placeholder (D30): the goals the advantage is worth from 1903 (a fouled attack goes on, no free kick). */
    static final double ADVANTAGE_GOALS = 1.03;

    private LawGoals() {
    }

    /** The goal factor under the laws on {@code date} (1 for a null date: 1888-89). */
    public static double factor(LocalDate date, String competition) {
        return factor(date, competition, null);
    }

    /** POL-01: as {@link #factor(LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static double factor(LocalDate date, String competition, String homeCountry) {
        if (date == null) {
            return 1.0;
        }
        return factor(EraRules.matchAt(date, competition, homeCountry));
    }

    /** As {@link #factor(LocalDate, String)} for one resolved day of the era data. */
    public static double factor(EraProfile.Resolved r) {
        double f = 1.0;
        if (on(r, "rules.addedTime")) {
            f *= 1 + ADDED_MINUTES_PER_HALF / GoalMinutes.HALF;
        }
        if (on(r, "rules.advantage")) {
            f *= ADVANTAGE_GOALS;
        }
        return f;
    }

    /** As {@link #factor(LocalDate, String)} for the fixture's day. */
    public static double factor(MatchFixture fixture) {
        return factor(fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null, fixture.competition(),
                EraRules.countryOf(fixture.home()));
    }

    private static boolean on(EraProfile.Resolved r, String param) {
        return r.has(param) && r.getBoolean(param);
    }
}
