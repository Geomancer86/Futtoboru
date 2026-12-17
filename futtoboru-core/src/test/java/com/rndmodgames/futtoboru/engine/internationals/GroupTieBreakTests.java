package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NATARG-19: sides level on points in a World Cup group are parted by the rule of their year. */
class GroupTieBreakTests {

    @Test
    void theRuleComesFromTheCompetitionsTieBreaks() {
        NationalData data = NationalData.of(GameData.load(new GameData.ClasspathSource("gamedata")));
        assertEquals(Tournament.GoalRule.AVERAGE, Tournament.goalRule(data.competition("world-cup-1966")));
        assertEquals(Tournament.GoalRule.DIFFERENCE, Tournament.goalRule(data.competition("world-cup-1970")));
    }

    /** Group 1 of 1970: the Soviet Union 6-1, Mexico 5-0, both five points. */
    @Test
    void levelOnDifferenceGoesToLotsUnlessGoalsScoredCount() {
        Map<String, int[]> level = new LinkedHashMap<>();
        level.put("mexico", new int[] { 3, 2, 1, 0, 5, 0 });
        level.put("soviet-union", new int[] { 3, 2, 1, 0, 6, 1 });
        assertEquals(Set.of("mexico", "soviet-union"), winners(level, Tournament.GoalRule.DIFFERENCE));
        assertEquals(Set.of("soviet-union"), winners(level, Tournament.GoalRule.DIFFERENCE_THEN_SCORED));
        assertEquals(Set.of("mexico"), winners(level, Tournament.GoalRule.AVERAGE));
    }

    private static Set<String> winners(Map<String, int[]> group, Tournament.GoalRule rule) {
        Set<String> out = new TreeSet<>();
        for (long seed = 0; seed < 40; seed++) {
            out.add(Tournament.table(group, "1", seed, rule).get(0).country());
        }
        return out;
    }
}
