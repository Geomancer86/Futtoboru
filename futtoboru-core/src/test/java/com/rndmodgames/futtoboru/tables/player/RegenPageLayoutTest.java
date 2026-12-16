package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.regen.RegenProfiles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/** RG-7, headless: a regen's page tells whose cloth he is cut from, in words and stars (no number); others show nothing. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class RegenPageLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void aRegenSaysWhoHeIsCutLikeAndANonRegenSaysNothing() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        Player man = other.getPlayers().get(0);
        String cloth = LanguageModLoader.format("regen_page_cloth", "W. Goodall");
        String label = LanguageModLoader.getValue("regen_page_label");

        for (boolean regen : new boolean[] { false, true }) {
            if (regen) {
                RegenProfile t = new RegenProfile();
                t.setId("A:goodall");
                t.setLabel("W. Goodall");
                t.setShape(RegenProfiles.shape(man)); // his own shape: as alike as can be
                java.util.List<RegenProfile> pool = new java.util.ArrayList<>();
                pool.add(t);
                game.setRegenProfiles(pool);
                man.getPerson().setRegenOf("A:goodall");
            }
            for (float[] size : PAGE_SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("regen page regen=" + regen, size);
                    if (size[0] >= 1280) {
                        assertFits(stage, screen, where);
                    } else {
                        // the page's season/career tables already want more than a 960 pane (not RG-7's rows): only
                        // the rows of this card are held to the stage here
                        for (com.badlogic.gdx.scenes.scene2d.Actor a : collect(screen,
                                com.badlogic.gdx.scenes.scene2d.Actor.class)) {
                            if ("regen-provenance".equals(a.getName())) {
                                assertTrue(bounds(a)[2] <= stage.getWidth() + EPS, where + ": provenance past the stage");
                            }
                        }
                    }
                    String text = text(screen);
                    if (regen) {
                        assertTrue(text.contains(cloth), where + ": " + text);
                        assertTrue(text.contains(label) && text.contains(LanguageModLoader.getValue("regen_page_alike")),
                                where);
                        assertTrue(text.contains(LanguageModLoader.getValue("regen_alike_5")), where + ": the word");
                        assertFalse(text.contains("regen_page_") || text.contains("regen_alike_"), where + ": no raw key");
                        assertFalse(text.contains("0.99") || text.contains("1.0"), where + ": no number");
                    } else {
                        assertFalse(text.contains(cloth) || text.contains(label), where + ": nothing for a non-regen");
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
