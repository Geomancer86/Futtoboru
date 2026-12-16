package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** REV-88-1214 R88-01: a neutral-ground semi-final/final draw letter names the ground, not home or away. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Rev881214Tests extends BaseTest {

    @Test
    void aNeutralFinalLetterNamesItsGround() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = new Club("Rovers");
        other.setId(987654L);
        Competition cup = new Competition();
        cup.setName("The Cup");
        Message m = application.getGameEngine().getMessageManager().createCupDrawResultMessage(cup, mine, other,
                LocalDateTime.of(1889, 3, 30, 15, 0), LanguageModLoader.getValue("msg_round_final"),
                "kennington-oval");
        assertNotNull(m);
        String text = m.getPlainTextMessage();
        assertTrue(text.contains("Kennington Oval"), text);
        assertFalse(text.contains("drawn at home"), text);
        assertFalse(text.contains("drawn away"), text);
    }
}
