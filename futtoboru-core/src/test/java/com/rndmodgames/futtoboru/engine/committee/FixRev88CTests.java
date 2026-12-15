package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-REV88-C: a members' committee reads committee words; a board or comision club keeps the plain key. */
class FixRev88CTests extends BaseTest {

    @Test
    void committeeClubsGetCommitteeWordsAndBoardClubsDoNot() {
        EngineTestWorld world = new EngineTestWorld(application, 1);
        Club club = world.club(0);
        ClubCommittee c = club.getCommittee() != null ? club.getCommittee() : new ClubCommittee();
        club.setCommittee(c);
        for (String key : new String[] { "gp01b_over_budget", "gp01b_title_over_budget", "gp09b_purse_warn",
                "gp09b_purse_refuse", "gp09b_week_ask", "gp09c_start_body", "gp09c_nowork_body" }) {
            c.setKind(CommitteeBodies.MEMBERS_COMMITTEE);
            String got = CommitteeBodies.wording(world.game, club, key);
            assertEquals(key + "_committee", got);
            String text = LanguageModLoader.getValue(got).toLowerCase();
            assertFalse(text.contains("chairman") || text.contains("director") || text.contains("board"), text);
            c.setKind(CommitteeBodies.BOARD);
            assertEquals(key, CommitteeBodies.wording(world.game, club, key));
            c.setKind(CommitteeBodies.COMISION_DIRECTIVA);
            assertEquals(key, CommitteeBodies.wording(world.game, club, key));
        }
        assertTrue(LanguageModLoader.hasValue("gp01b_over_budget_committee"));
    }
}
