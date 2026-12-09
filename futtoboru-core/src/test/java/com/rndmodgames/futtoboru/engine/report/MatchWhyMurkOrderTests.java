package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ORD-FOG: when the murk order mattered (the side shifted enough to be a cause), the report's why line names it: "in
 * the fog they kept the ball on the ground, as ordered before the match" / "... played their usual game, as ordered
 * before the match". Left to the captain the line is ENG-SIGHT-c's; a small shift names no order.
 */
class MatchWhyMurkOrderTests extends BaseTest {

    private static List<String> played(String shift, boolean home) {
        Match m = new Match();
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setSightShift(shift);
        return MatchWhy.played(m, new MatchEventLog(10, 45, Surface.DRY.ordinal(), 0), null, home);
    }

    private static String line(List<String> played) {
        return MatchWhy.line(MatchWhy.withPlayed(played, List.of()), id -> null);
    }

    @Test
    void theOrderIsNamedWhenItMattered() {
        List<String> ground = played("f1000G|d900hU", true);
        List<String> usual = played("f1000G|d900hU", false);
        assertEquals(List.of(MatchWhy.SIGHT + ":f:" + MatchWhy.MURK_GROUND), ground);
        assertEquals(List.of(MatchWhy.SIGHT + ":d:" + MatchWhy.MURK_USUAL), usual);
        assertEquals(LanguageModLoader.getValue("match_why_sight_fog_ground"), line(ground));
        assertEquals(LanguageModLoader.getValue("match_why_sight_dark_usual"), line(usual));
        assertTrue(line(ground).contains("on the ground") && line(ground).contains("ordered"), line(ground));
        assertTrue(line(usual).contains("usual game"), line(usual));
        String dusk = line(played("g600U|", true));
        assertEquals(LanguageModLoader.getValue("match_why_sight_dusk_usual"), dusk);
        for (String l : new String[] { line(ground), line(usual), dusk,
                line(played("|d600G", false)), line(played("g600G|", true)), line(played("|f600U", false)) }) {
            assertFalse(l.contains("match_why_"), l);
        }
    }

    @Test
    void leftToTheCaptainOrTooSmallNamesNoOrder() {
        assertEquals(List.of(MatchWhy.SIGHT + ":f"), played("f1000|", true));
        assertEquals(List.of(MatchWhy.SIGHT + ":f:" + MatchWhy.HELD), played("f1000h|", true));
        assertEquals(List.of(), played("f200G|f100U", true));
        assertEquals(List.of(), played("f200G|f100U", false));
    }
}
