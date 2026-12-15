package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ENG-SIGHT-c: a side that adapted its game to the fog, the unlit patches or the dusk has a played cause in the match
 * report: "in the fog they kept the ball on the ground", or "in the fog they kept kicking long, as ordered" when the
 * long-kick order held it back. A small shift is no cause; an instant match has none.
 */
class MatchWhySightTests extends BaseTest {

    private static Match match(String shift) {
        Match m = new Match();
        m.setHomeGoals(0);
        m.setAwayGoals(0);
        m.setSightShift(shift);
        return m;
    }

    private static List<String> played(String shift, boolean home) {
        return MatchWhy.played(match(shift), new MatchEventLog(10, 45, Surface.DRY.ordinal(), 0), null, home); // FIX-FH-ENG: a wet match names its rain (FixFhEngTests)
    }

    @Test
    void aSideThatAdaptedHasItsWhy() {
        List<String> home = played("f1000|d600h", true);
        List<String> away = played("f1000|d600h", false);
        assertEquals(List.of(MatchWhy.SIGHT + ":f"), home);
        assertEquals(List.of(MatchWhy.SIGHT + ":d:held"), away);
        assertTrue(MatchWhy.isPlayed(home.get(0)));

        String fog = MatchWhy.line(MatchWhy.withPlayed(home, List.of()), id -> null);
        assertEquals(LanguageModLoader.getValue("match_why_sight_fog"), fog);
        assertTrue(fog.contains("fog") && fog.contains("on the ground"), fog);
        String lamps = MatchWhy.line(MatchWhy.withPlayed(away, List.of()), id -> null);
        assertEquals(LanguageModLoader.getValue("match_why_sight_dark_held"), lamps);
        assertTrue(lamps.contains("as ordered"), lamps);
        String dusk = MatchWhy.line(MatchWhy.withPlayed(played("g400|", true), List.of()), id -> null);
        assertEquals(LanguageModLoader.getValue("match_why_sight_dusk"), dusk);
        for (String line : new String[] { fog, lamps, dusk }) {
            assertFalse(line.contains("match_why_"), line);
        }
    }

    @Test
    void aSmallShiftOrNoneIsNoCause() {
        assertEquals(List.of(), played("f200|f249", true));
        assertEquals(List.of(), played("f200|f249", false));
        assertEquals(List.of(), played(null, true));
        assertNull(MatchWhy.sight("|f800", true));
        assertEquals(MatchWhy.SIGHT + ":g", MatchWhy.sight("|g" + MatchWhy.SIGHT_MIN_PERMILLE, false));
    }
}
