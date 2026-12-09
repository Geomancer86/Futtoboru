package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * RULE-EFF2 on the instant result (Classic): the time the referee adds from 1898 and the advantage from 1903 lift the
 * goal expectation a little; before 1898 the factor is exactly 1, so every 1888-98 match (the seeded 1888-89 season
 * included) is draw for draw the same. The factor reads only the day and the competition: the player's club and the AI
 * clubs play by the same laws.
 */
class RuleEff2InstantTest {

    private static final EraProfile ERA = EraProfile.loadDefault();

    private static EraProfile.Resolved at(int y, int m, int d, String competition) {
        return ERA.at(LocalDate.of(y, m, d), null, competition);
    }

    @Test
    void addedTimeFrom1898AndTheAdvantageFrom1903() {
        double added = 1 + LawGoals.ADDED_MINUTES_PER_HALF / GoalMinutes.HALF;
        assertEquals(1.0, LawGoals.factor(at(1898, 8, 31, "football-league")), 0.0, "1897-98: no added time");
        assertEquals(added, LawGoals.factor(at(1898, 9, 1, "football-league")), 1e-12);
        assertEquals(added, LawGoals.factor(at(1903, 8, 31, "football-league")), 1e-12, "1902-03: no advantage");
        assertEquals(added * LawGoals.ADVANTAGE_GOALS, LawGoals.factor(at(1903, 9, 1, "football-league")), 1e-12);
        assertEquals(added, LawGoals.factor(LocalDate.of(1898, 9, 1), "football-league"), 1e-12, "shipped core: on");
        assertTrue(LawGoals.ADVANTAGE_GOALS > 1 && LawGoals.ADDED_MINUTES_PER_HALF > 0);
    }

    @Test
    void nothingMovesBefore1898() {
        assertEquals(1.0, LawGoals.factor(null, null), 0.0);
        for (LocalDate d = LocalDate.of(1888, 9, 1); d.isBefore(LocalDate.of(1898, 9, 1)); d = d.plusDays(29)) {
            assertEquals(1.0, LawGoals.factor(d, "football-league"), 0.0, "league " + d);
            assertEquals(1.0, LawGoals.factor(d, "fa-cup"), 0.0, "cup " + d);
        }
    }

    @Test
    void everyCompetitionPlaysByTheSameLaws() {
        assertEquals(LawGoals.factor(LocalDate.of(1904, 1, 2), "football-league"),
                LawGoals.factor(LocalDate.of(1904, 1, 2), "fa-cup"), 0.0);
        assertEquals(LawGoals.factor(LocalDate.of(1904, 1, 2), "football-league"),
                LawGoals.factor(LocalDate.of(1904, 1, 2), null), 0.0);
    }
}
