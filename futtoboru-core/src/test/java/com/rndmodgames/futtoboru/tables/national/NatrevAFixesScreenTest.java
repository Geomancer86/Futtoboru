package com.rndmodgames.futtoboru.tables.national;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.person.PersonActions;

/** NATREV-10: a national manager's own page offers his desk, never a club's job board. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class NatrevAFixesScreenTest extends ScreenHarness {

    @Test
    void theNationalManagersPageOffersTheDeskNotTheJobBoard() {
        application.setSeed(1966L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1966, 6, 1, 4, 0));
        NationalJob.appoint(game, "england", LocalDate.of(1966, 6, 1), true, null);
        Table card = PersonActions.own(game, game.getOwner(), null, null, null);
        VisTextButton primary = card.findActor(PersonActions.PRIMARY);
        assertNotNull(primary);
        assertEquals(LanguageModLoader.getValue("natrev_desk"), primary.getText().toString());
        assertTrue(!primary.getText().toString().contains("Apply"));
    }
}
