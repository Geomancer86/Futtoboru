package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** MATCH-UX-5: the Substitute button's "used/allowed" and its why come from the era's laws, not from literals. */
class SubCountTest {

    private static final EraProfile ERA = EraProfile.loadDefault();

    private static RulesProfile rules(int y, int m, int d, int seasonStart) {
        return RulesProfile.fromEra(ERA.at(LocalDate.of(y, m, d)), seasonStart);
    }

    @Test
    void aLeagueMatchOf1965AllowsOneSubstituteForInjury() {
        SubCount c = SubCount.of(rules(1965, 9, 4, 1965), 0, null);
        assertTrue(c.any());
        assertEquals(1, c.allowed());
        assertTrue(c.label().endsWith("0/1"), c.label());
        assertFalse(c.why().isEmpty());
        assertTrue(SubCount.of(rules(1965, 9, 4, 1965), 1, null).label().endsWith("1/1"));
    }

    @Test
    void anOldMatchAllowsNoneAndTheButtonIsGreyedWithTheWhy() {
        SubCount c = SubCount.of(rules(1888, 9, 8, 1888), 0, null);
        assertFalse(c.any());
        assertTrue(c.label().endsWith("0/0"), c.label());
        assertFalse(c.why().isEmpty());
        assertEquals("Cup rules", SubCount.of(rules(1888, 9, 8, 1888), 0, "Cup rules").why());
    }
}
