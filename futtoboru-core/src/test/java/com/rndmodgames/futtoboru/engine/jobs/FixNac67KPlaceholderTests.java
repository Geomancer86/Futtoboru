package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyReach;

/** NAC67-30: an invented continental entrant is no rival and no friendly partner. */
class FixNac67KPlaceholderTests {

    @Test
    void aPlaceholderEntrantIsNoRivalNoFriendlyPartner() {
        Club mine = new Club("Gimnasia");
        Club real = new Club("Real");
        Club fake = new Club("Champions of Malta");
        fake.setPlaceholderEntrant(true);
        assertTrue(TrainerHiring.sameCountryClubs(mine, real));
        assertFalse(TrainerHiring.sameCountryClubs(mine, fake));
        assertFalse(FriendlyReach.withinReach(mine, fake));
        assertTrue(FriendlyReach.withinReach(mine, real));
    }
}
