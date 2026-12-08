package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionRules;

/** START-89: a League made for a 1889-90 start keeps the period's two points for a win, as a 1888-89 one does. */
class LeagueRulesForStartTests extends BaseTest {

    @Test
    void historicalStartsGiveTwoPointsForAWin() {
        for (LocalDateTime start : new LocalDateTime[] { LocalDateTime.of(1888, 4, 1, 0, 0),
                LocalDateTime.of(1889, 4, 1, 0, 0) }) {
            CompetitionRules rules = ScriptsManager.rulesFor(start, "football-league");
            assertEquals(2, rules.getPointsForWin(), "win, start " + start);
            assertEquals(1, rules.getPointsForDraw(), "draw, start " + start);
            assertEquals(0, rules.getPointsForLoss(), "loss, start " + start);
        }
    }

    @Test
    void aModernStartKeepsThreePoints() {
        assertEquals(3, ScriptsManager.rulesFor(LocalDateTime.of(2026, 7, 1, 0, 0), "football-league").getPointsForWin());
    }

    @Test
    void noCompetitionInTheDataAssumesNoLeagueRules() {
        assertEquals(3, ScriptsManager.rulesFor(LocalDateTime.of(1888, 4, 1, 0, 0), null).getPointsForWin());
    }
}
