package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * TAC66-10 (D31): a tactic file keeps the roles of the tactic's slots (export then import gives them back), a tactic
 * without roles writes the file as before (no {@code roles} key), an older file loads with no roles, and an unknown
 * role is refused.
 */
class TacticFilesRolesTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    @Test
    void aRoundTripKeepsTheRoles() {
        Tactic t = new Tactic("t", "Wingless", TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap");
        t.setRole(4, "stay-back");
        t.setRole(2, "sweeper");
        String json = TacticFiles.toJson(t, "Wingless", CAT);
        TacticFiles.Imported in = TacticFiles.fromJson(json, CAT, 1966, null);
        assertFalse(in.refused(), String.valueOf(in.refusedKey()));
        assertEquals(t.getRoles(), in.tactic().getRoles());
        assertEquals(TeamShape.FOUR_TWO_FOUR, in.tactic().getShape());
    }

    @Test
    void noRolesWritesAndReadsAsBefore() {
        Tactic t = new Tactic("t", "Plain", TeamShape.FOUR_TWO_FOUR, null);
        String json = TacticFiles.toJson(t, "Plain", CAT);
        assertFalse(json.contains("roles"), json);
        String old = "{\"format\":\"futtoboru-tactic\",\"version\":1,\"catalogue\":1,\"name\":\"Old\","
                + "\"shape\":\"" + CAT.shapeStep(TeamShape.FOUR_TWO_FOUR).id() + "\",\"steps\":{},\"notes\":{}}";
        TacticFiles.Imported in = TacticFiles.fromJson(old, CAT, 1966, null);
        assertFalse(in.refused());
        assertTrue(in.tactic().getRoles().isEmpty());
    }

    @Test
    void anUnknownRoleIsRefused() {
        Tactic t = new Tactic("t", "Odd", TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "no-such-role");
        TacticFiles.Imported in = TacticFiles.fromJson(TacticFiles.toJson(t, "Odd", CAT), CAT, 1966, null);
        assertTrue(in.refused());
        assertEquals(TacticFiles.REFUSE_ROLE, in.refusedKey());
    }
}
