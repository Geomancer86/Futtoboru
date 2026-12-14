package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.AtInterval;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Rule;

/** GP-04: the trainer's "hurt enough?" read (words and stars) and the law line before the substitute call. */
class HurtReadTests {

    @Test
    void theWordsFollowTheCondition() {
        assertEquals("hurt_read_1", HurtRead.of(30).key(), "spent: he is done");
        assertEquals("hurt_read_2", HurtRead.of(55).key());
        assertEquals("hurt_read_3", HurtRead.of(70).key());
        assertEquals("hurt_read_4", HurtRead.of(85).key(), "he can limp on");
        assertEquals("hurt_read_5", HurtRead.of(97).key());
    }

    @Test
    void theStarsAgreeWithTheWordAndGrowWithTheCondition() {
        HurtRead.Read done = HurtRead.of(30);
        HurtRead.Read well = HurtRead.of(97);
        assertTrue(done.stars().seen());
        assertTrue(done.stars().hi() <= 4, "one star or two at most: " + done.stars());
        assertTrue(well.stars().lo() >= 8, "four stars or five: " + well.stars());
        assertTrue(well.stars().lo() > done.stars().lo());
    }

    @Test
    void theLawLineSaysWhatTheRulesAllow() {
        assertNull(HurtRead.lawKey(AtInterval.NONE), "no substitutes: nothing to explain");
        assertEquals("hurt_law_injury", HurtRead.lawKey(at(new Rule(SubstituteReason.INJURY, 1), 1)));
        assertEquals("hurt_law_any", HurtRead.lawKey(at(new Rule(SubstituteReason.ANY, 2), 2)));
        assertEquals("hurt_law_interval",
                HurtRead.lawKey(at(new Rule(SubstituteReason.ANY, 1, SubstituteWindow.INTERVAL), 1)));
        assertEquals("hurt_law_none_left", HurtRead.lawKey(at(new Rule(SubstituteReason.INJURY, 1), 0)));
    }

    private static InstantSubstitutes.AtInterval at(Rule rule, int left) {
        return new InstantSubstitutes.AtInterval(rule, left, java.util.Set.of(), java.util.Set.of(), false);
    }
}
