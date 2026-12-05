package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.engine.era.SandboxRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;

/** W-11 (D46): headless on the v0.6.1 autumn save. The Authorities page carries the rule book in Sandbox only. */
@Tag("slow")
class SandboxRuleBookLayoutTest extends SaveScreenHarness {

    private Actor book() {
        return stage().getRoot().findActor(AuthorityScreenTable.RULE_BOOK_NAME);
    }

    @Test
    void aSandboxCareerShowsTheRuleBookAtBothSizes() {
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        SandboxRules.seed(game, new SandboxRules.Picks().put(SandboxRules.rows().get(0).id(),
                SandboxRules.Pick.of(SandboxRules.Mode.NEVER)));
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            assertNotNull(book(), "the rule book");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Sandbox: "), page);
            assertTrue(page.contains("Never"), "the choices are words");
            assertSound("Authorities, Sandbox rule book " + size[0]);
        }
    }

    @Test
    void historicalHasNoRuleBook() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNull(book());
    }
}
