package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-FH-ENG: the why line names the match's own weather; the ticker's variant probes log no missing key. */
class FixFhEngTests extends BaseTest {

    private static String why(Surface surface, String shift, boolean home) {
        Match m = new Match();
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setSightShift(shift);
        List<String> played = MatchWhy.played(m, new MatchEventLog(10, 45, surface.ordinal(), 0), null, home);
        return MatchWhy.line(MatchWhy.withPlayed(played, List.of()), id -> null);
    }

    @Test
    void aWetMatchNeverYieldsAFogLineAndAFrozenOneNamesTheFrost() {
        for (String shift : new String[] { "f1000|", "f1000h|", "f1000G|", "f1000U|" }) {
            for (Surface s : new Surface[] { Surface.WET, Surface.MUDDY }) {
                String line = why(s, shift, true);
                assertTrue(line.contains("rain"), line);
                assertFalse(line.toLowerCase().contains("fog"), line);
                assertFalse(line.contains("match_why_"), line);
            }
            String frost = why(Surface.FROZEN, shift, true);
            assertTrue(frost.contains("frost") && !frost.toLowerCase().contains("fog"), frost);
        }
        // dusk and the dark are not weather: they read the same on any ground
        assertTrue(why(Surface.WET, "g900|", true).contains("light"), why(Surface.WET, "g900|", true));
    }

    @Test
    void aDryMatchKeepsItsFogWordingAndNeverNamesTheRain() {
        String line = why(Surface.DRY, "f1000|", true);
        assertTrue(line.contains("fog") && !line.contains("rain"), line);
    }

    @Test
    void theTickersProbesAskForNoMissingKey() {
        LanguageModLoader.drainMissingKeys();
        com.rndmodgames.futtoboru.match.watch.Commentary c = new com.rndmodgames.futtoboru.match.watch.Commentary("Liverpool", "Blackburn", ref -> "Ross");
        c.officials("Mr Smith", "Jones", "Brown");
        c.neutral(true);
        c.linesmen(true);
        int[] grounds = { 0, 1, 2, 3 };
        for (int surface : grounds) {
            c.ground(surface, surface == 1 ? 0.6 : 0.0);
            for (MatchEventType type : MatchEventType.values()) {
                for (int minute = 1; minute <= 90; minute += 3) {
                    c.line(new MatchEvent(minute * 30L, minute, type, Team.HOME, 0, 1, 0, 0, minute % 4));
                }
            }
        }
        Map<String, Integer> missing = LanguageModLoader.drainMissingKeys();
        assertEquals(Map.of(), missing, "the variant probes must not log a missing key");
    }
}
