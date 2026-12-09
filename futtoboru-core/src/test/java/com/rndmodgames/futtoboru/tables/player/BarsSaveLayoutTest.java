package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.Bars;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-03: an old save's SFA flag loads as one SFA bar (same answers, flag gone on the next save), a dated bar survives
 * the save, and the player page shows the bar's why line and fits, for our man and an AI club's man.
 */
@Tag("slow")
class BarsSaveLayoutTest extends ScreenHarness {

    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    private static Player find(SaveGame g, Long id) {
        for (Club c : g.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (id.equals(p.getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    private static Club club(SaveGame g, String dataId) {
        for (Club c : g.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    @Test
    void anOldFlagLoadsAsABarAndADatedBarSurvivesTheSave() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1889, 10, 1, 9, 0));
        Player old = game.getCurrentClub().getPlayers().get(0);
        Player dated = club(game, "aston-villa").getPlayers().get(0);
        old.setLegacySfaBanned(true); // stands for a save written before TRF-03
        Bars.barBySfa(dated, LocalDate.of(1889, 3, 3));
        String text = SaveCodec.encode(game, "TRF-03", AT);
        assertTrue(text.contains("\"sfaBanned\""), "the old flag is in the old-style text");

        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Player o = find(loaded.getGame(), old.getId());
        Player d = find(loaded.getGame(), dated.getId());
        assertFalse(o.legacySfaBanned(), "migrated on load");
        assertEquals(1, o.getPerson().getBars().size());
        assertNull(o.getPerson().getBars().get(0).getFrom());
        assertTrue(Bars.sfaBarred(o) && Bars.sfaBarred(o, LocalDate.of(1889, 10, 1)), "same answer as the flag");
        PersonBar b = Bars.sfa(d, LocalDate.of(1889, 10, 1));
        assertEquals(LocalDate.of(1889, 3, 3), b.getFrom(), "the bar keeps its day");
        assertFalse(Bars.sfaBarred(d, LocalDate.of(1889, 3, 2)));

        String again = SaveCodec.encode(loaded.getGame(), "TRF-03", AT);
        assertFalse(again.contains("\"sfaBanned\""), "the flag is gone from the next save");
        LoadResult second = SaveCodec.decode(again);
        assertTrue(second.isLoaded(), second.toString());
        assertEquals(1, find(second.getGame(), old.getId()).getPerson().getBars().size(), "load is idempotent");
    }

    @Test
    void thePlayerPageShowsTheWhyLineAndFits() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1889, 10, 1, 9, 0));
        Player ours = game.getCurrentClub().getPlayers().get(0);
        Player theirs = club(game, "aston-villa").getPlayers().get(0);
        Bars.barBySfa(ours, LocalDate.of(1889, 3, 3));
        theirs.setLegacySfaBanned(true);
        for (Player man : new Player[] { ours, theirs }) {
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("player page " + man.getId(), size);
                    assertFits(stage, screen, where);
                    String text = text(screen);
                    assertTrue(text.contains(LanguageModLoader.getValue("trf03_bars_label")), where + text);
                    assertTrue(text.contains(LanguageModLoader.getValue("trf03_reason_went_south")), where + text);
                    assertFalse(text.contains("trf03_"), where + ": no raw key");
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
