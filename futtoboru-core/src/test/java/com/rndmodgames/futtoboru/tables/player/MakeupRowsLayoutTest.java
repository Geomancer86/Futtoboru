package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/** VH-3a, headless: the player page shows the judges' words on constitution and temper (never a number), fitting every size. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class MakeupRowsLayoutTest extends ScreenHarness {

    @Test
    void theWordsShowOnlyOnceTheJudgesHaveSeenEnough() {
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
        man.setConstitution(90.0);
        man.setTemperament(95.0);
        String unknown = LanguageModLoader.getValue("makeup_unknown");
        String hardy = LanguageModLoader.getValue("makeup_const_4");
        String quick = LanguageModLoader.getValue("makeup_temper_4");
        for (boolean seen : new boolean[] { false, true }) {
            if (seen) {
                Person trainer = StaffRoles.trainerOf(game, mine);
                Perception.watch(game, Observers.personKey(trainer), man, 180f);
            }
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("player page makeup seen=" + seen, size);
                    assertFits(stage, screen, where);
                    String text = text(screen);
                    assertTrue(text.contains(LanguageModLoader.getValue("player_constitution")), where);
                    assertTrue(text.contains(LanguageModLoader.getValue("player_temper")), where);
                    if (seen) {
                        assertTrue(text.contains(hardy) && text.contains(quick), where + ": the words " + text);
                        assertFalse(text.contains(unknown), where);
                    } else {
                        assertTrue(text.contains(unknown), where);
                        assertFalse(text.contains(hardy) || text.contains(quick), where + ": no word before he is seen");
                    }
                    assertFalse(text.contains("makeup_") || text.contains("player_temper"), where + ": no raw key");
                    assertFalse(text.contains("90.0") || text.contains("95.0"), where + ": no number");
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
