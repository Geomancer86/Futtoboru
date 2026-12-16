package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/** MOR-01b part 1: spirits in words, and the trainer's note names the lowest and the best. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class SpiritsWordsTests extends BaseTest {

    @Test
    void bandsRunFromFineToSulking() {
        assertEquals("spirits_fine", SpiritsWords.key(90));
        assertEquals("spirits_content", SpiritsWords.key(50));
        assertEquals("spirits_out_of_sorts", SpiritsWords.key(35));
        assertEquals("spirits_sulking", SpiritsWords.key(5));
        assertTrue(!SpiritsWords.word(50).startsWith("spirits_"), "bundle key present");
    }

    @Test
    void noteNamesLowestAndBest() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        List<Player> men = club.getPlayers();
        for (Player p : men) {
            p.setSpirits(50.0);
        }
        men.get(3).setSpirits(10.0);
        men.get(5).setSpirits(95.0);
        assertSame(men.get(3), SpiritsWords.lowest(men));
        assertSame(men.get(5), SpiritsWords.highest(men));
        TrainingWeekReport r = new TrainingWeekReport(java.time.LocalDateTime.of(1888, 9, 3, 0, 0), "normal");
        r.addSession();
        String note = Training.trainerNote(game, club, r, null, trainingRules());
        assertTrue(note.contains(LanguageModLoader.format("trainer_note_spirits_low", Training.nameOf(men.get(3)))), note);
        assertTrue(note.contains(LanguageModLoader.format("trainer_note_spirits_high", Training.nameOf(men.get(5)))), note);
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}
