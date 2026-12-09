package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.futtoboru.ui.XpBar;
import com.rndmodgames.localization.LanguageModLoader;

/** SUCC-18 (D83 Q-11), headless: the player's own profile shows the manager XP bar and a level bar per skill. */
@Tag("slow")
class PersonalDetailsXpLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
    }

    private void check(Person who, boolean xp, String what) {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(who);
                place(stage, size, screen);
                String where = where(what, size);
                assertFits(stage, screen, where);
                String shown = text(screen);
                assertEquals(xp, shown.contains(LanguageModLoader.getValue("xp_manager")), where + ": manager XP");
                assertEquals(xp, !collect(screen, XpBar.class).isEmpty(), where + ": bars");
                if (xp) {
                    assertTrue(collect(screen, XpBar.class).size() >= 5, where + ": manager bar + a bar per skill");
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aNewManShowsHisXpAndLevels() {
        check(save.getOwner(), true, "new man xp");
    }

    @Test
    void aManNearALevelUpShowsAFullBar() {
        Person me = save.getOwner();
        me.craft().getProgress().put(CraftLearning.PRESS, 0.9);
        me.craft().getProgress().put(CraftLearning.NEGOTIATING, 0.9);
        check(me, true, "near level-up xp");
    }

    @Test
    void anotherMansProfileHasNoXpBar() {
        Person other = new Person();
        other.craft();
        assertFalse(other == save.getOwner());
        check(other, false, "other man");
    }
}
