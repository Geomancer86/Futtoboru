package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-9, headless: under the Likeness rows a man's page shows the talk about him his club can hear (who said it, the
 * next {label}, a word and its stars, never a number); the talk of another club's staff is not heard.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class HypePageLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private static HypeClaim claim(Player man, String kind, String by, Long club) {
        HypeClaim c = new HypeClaim();
        c.setSubject(man.getId());
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo("A:goodall");
        c.setComparedLabel("W. Goodall");
        c.setByKind(kind);
        c.setBy(by);
        c.setClubId(club);
        c.setDate(LocalDate.of(1889, 9, 2));
        c.setSeason(1889);
        c.setLo(0.65);
        c.setSize(0.75);
        c.setHi(0.85);
        c.setConfidence(0.5);
        return c;
    }

    @Test
    void theTalkAboutAManShowsWhoSaidItAndItsStarsAndNothingOfAnotherClubsStaff() {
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
        String label = LanguageModLoader.getValue("hype_page_label");
        String bit = "W. Goodall";

        for (boolean talk : new boolean[] { false, true }) {
            game.getHypeClaims().clear();
            if (talk) {
                game.getHypeClaims().add(claim(man, HypeClaim.BY_TALK, "talk:" + other.getId(), other.getId()));
                HypeClaim own = claim(man, HypeClaim.BY_OWN, "trainer:1", mine.getId());
                own.setByRole("trainer");
                own.setByName("Mr Boot");
                game.getHypeClaims().add(own);
                // a rival's staff talk stays inside that club
                game.getHypeClaims().add(claim(man, HypeClaim.BY_RIVAL, "trainer:2", other.getId() + 1000));
            }
            for (float[] size : PAGE_SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("hype page talk=" + talk, size);
                    if (size[0] >= 1280) {
                        assertFits(stage, screen, where);
                    } else {
                        // the page's season/career tables already want more than a 960 pane: only these rows are held
                        for (Actor a : collect(screen, Actor.class)) {
                            if (HypeCard.LINE.equals(a.getName())) {
                                assertTrue(bounds(a)[2] <= stage.getWidth() + EPS, where + ": claim past the stage");
                            }
                        }
                    }
                    String text = text(screen);
                    if (talk) {
                        assertTrue(text.contains(label) && text.contains(bit), where + ": " + text);
                        assertTrue(text.contains("The trainer, Mr Boot calls him the next " + bit), where + ": " + text);
                        assertTrue(text.contains(LanguageModLoader.format("hype_page_line_talk", bit)), where + ": " + text);
                        boolean word = false;
                        for (int n = 1; n <= 5; n++) {
                            word |= text.contains(LanguageModLoader.getValue("hype_size_" + n));
                        }
                        assertTrue(word, where + ": the size as a word");
                        assertFalse(text.contains("hype_"), where + ": no raw key");
                        assertFalse(text.contains("0.75") || text.contains("0.8"), where + ": no number");
                        int count = text.split(java.util.regex.Pattern.quote(bit), -1).length - 1;
                        assertTrue(count == 2, where + ": two heard claims, not the rival's: " + count);
                    } else {
                        assertFalse(text.contains(bit), where + ": no talk, no rows");
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
