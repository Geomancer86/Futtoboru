package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * HELP-CTX-01 guard: every screen has the "?" and its three help keys, or is in {@code help-allowlist.txt}. The
 * allowlist (screens not yet done) may only shrink: a covered screen must leave it, a new screen must be covered.
 */
class HelpCoverageGuardTest extends com.rndmodgames.futtoboru.tables.ScreenHarness {

    /** the allowlist's size when the guard began; lower it as screens get their help, never raise it */
    private static final int ALLOWLIST_MAX = 0;

    private static Set<GameScreenId> allowlist() throws IOException {
        Set<GameScreenId> out = EnumSet.noneOf(GameScreenId.class);
        try (InputStream in = HelpCoverageGuardTest.class.getResourceAsStream("/help-allowlist.txt")) {
            assertNotNull(in, "help-allowlist.txt");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String id = line.trim();
                if (!id.isEmpty() && !id.startsWith("#")) {
                    out.add(GameScreenId.valueOf(id));
                }
            }
        }
        return out;
    }

    @Test
    void everyScreenIsCoveredOrAllowlisted() throws IOException {
        Set<GameScreenId> allowed = allowlist();
        for (GameScreenId screen : GameScreenId.values()) {
            if (screen == GameScreenId.NONE) {
                continue;
            }
            boolean covered = HelpPanel.has(screen);
            assertTrue(covered != allowed.contains(screen), screen + (covered
                    ? " has help: remove it from help-allowlist.txt"
                    : " has no help: add it to HelpPanel.COVERED with its keys (or to the allowlist, which may not grow)"));
        }
    }

    @Test
    void theAllowlistOnlyShrinks() throws IOException {
        assertTrue(allowlist().size() <= ALLOWLIST_MAX, "the allowlist grew: " + allowlist().size());
    }

    @Test
    void coveredScreensHaveThreeKeysAndTheButton() throws IOException {
        LanguageBundleKeysTest.assertKeyInAllBundles("help_title");
        LanguageBundleKeysTest.assertKeyInAllBundles("help_close");
        LanguageBundleKeysTest.assertKeyInAllBundles("help_button_tip");
        for (String part : HelpPanel.PARTS) {
            LanguageBundleKeysTest.assertKeyInAllBundles("help_part_" + part);
        }
        BreadcrumbBar bar = new BreadcrumbBar(i -> { });
        for (GameScreenId screen : HelpPanel.COVERED) {
            for (String part : HelpPanel.PARTS) {
                LanguageBundleKeysTest.assertKeyInAllBundles(HelpPanel.key(screen, part));
            }
            bar.setHelpScreen(screen);
            bar.show(List.of());
            assertNotNull(bar.findActor(HelpPanel.BUTTON_NAME), screen + ": no ? button on the bar");
        }
        bar.setHelpScreen(GameScreenId.NONE);
        bar.show(List.of());
        assertNull(bar.findActor(HelpPanel.BUTTON_NAME));
        assertEquals(GameScreenId.values().length - 1, HelpPanel.COVERED.size());
    }
}
