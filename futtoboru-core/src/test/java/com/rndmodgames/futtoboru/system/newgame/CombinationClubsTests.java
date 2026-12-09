package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.season.FoundingRule;
import com.rndmodgames.localization.LanguageModLoader;

/** ALL-01f2: the Combination club tag reads the founding rule, not a list of its own. */
class CombinationClubsTests {

    private static FoundingRule rule() {
        return new FoundingRule("football-alliance", "Football Alliance", 2, LocalDate.of(1889, 5, 1), 7, 7, 12, 6,
                List.of("darwen", "newton-heath"));
    }

    @Test
    void invitedClubsBeforeTheFoundingAreTagged() {
        assertTrue(CombinationClubs.isCombinationClub("darwen", LocalDate.of(1888, 9, 1), rule()));
        assertTrue(CombinationClubs.isCombinationClub("newton-heath", LocalDate.of(1888, 9, 1), rule()));
        assertFalse(CombinationClubs.isCombinationClub("preston-north-end", LocalDate.of(1888, 9, 1), rule()));
    }

    @Test
    void noTagOnceTheAllianceExistsOrWithoutARule() {
        assertFalse(CombinationClubs.isCombinationClub("darwen", LocalDate.of(1889, 5, 1), rule()));
        assertFalse(CombinationClubs.isCombinationClub("darwen", LocalDate.of(1891, 9, 1), rule()));
        assertFalse(CombinationClubs.isCombinationClub("darwen", LocalDate.of(1888, 9, 1), null));
        assertFalse(CombinationClubs.isCombinationClub(null, LocalDate.of(1888, 9, 1), rule()));
        assertFalse(CombinationClubs.isCombinationClub("darwen", null, rule()));
    }

    @Test
    void theShippedRuleInvitesClubsAndTheTextExists() {
        FoundingRule shipped = FoundingRule.alliance(null);
        assertNotNull(shipped);
        String first = shipped.invitations().get(0);
        assertTrue(CombinationClubs.isCombinationClub(first, LocalDate.of(1888, 9, 1), shipped));
        assertFalse(LanguageModLoader.getValue(CombinationClubs.TAG_KEY).isBlank());
        assertFalse(LanguageModLoader.getValue(CombinationClubs.WHY_KEY).isBlank());
        assertEquals(12, shipped.chairs());
    }
}
