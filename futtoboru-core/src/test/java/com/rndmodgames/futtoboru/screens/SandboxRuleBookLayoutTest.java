package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.engine.era.SandboxRules;
import com.rndmodgames.futtoboru.engine.era.SandboxScope;
import com.rndmodgames.futtoboru.tables.authority.RuleBookPanel;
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

    /**
     * LD-13: the rule book's scope column (Rule, Scope, Where, Value) and the pyramid-link rows fit 1280x720 and
     * 960x540; Add then Save writes a country-scoped rule into the save, shown in words on the page.
     */
    @Test
    void theScopeColumnAndLinkRowsFitAndAddARule() {
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        SandboxRules.seed(game, new SandboxRules.Picks());
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            for (String name : new String[] { RuleBookPanel.SCOPE_TABLE, RuleBookPanel.SCOPE_KIND,
                    RuleBookPanel.SCOPE_WHERE, RuleBookPanel.SCOPE_ADD, RuleBookPanel.LINK_TABLE }) {
                assertNotNull(stage().getRoot().findActor(name), name);
            }
            String page = text(stage().getRoot());
            for (String words : new String[] { "Rules by scope", "Scope", "Where", "Promotion and relegation",
                    "automatic places" }) {
                assertTrue(page.contains(words), words);
            }
            assertFits("rule book with the scope column " + size[0]);
        }
        pressAndFrame(stage().getRoot().findActor(RuleBookPanel.SCOPE_ADD));
        assertNotNull(stage().getRoot().findActor(RuleBookPanel.SCOPE_REMOVE + 0), "the new row");
        pressAndFrame(stage().getRoot().findActor(RuleBookPanel.SAVE));
        String scoped = game.getWorld().get(SandboxScope.SCOPED_KEY);
        assertNotNull(scoped, "saved");
        assertTrue(scoped.startsWith("league.pointsWin@country:") && scoped.endsWith("=3"), scoped);
        open(GameScreenId.AUTHORITY);
        assertTrue(text(stage().getRoot()).contains("Points for a win: 3 (Country: "), "in words");
        assertFits("rule book with a scoped row 960");
    }

    @Test
    void historicalHasNoRuleBook() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNull(book());
    }
}
