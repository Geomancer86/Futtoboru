package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** PT-C02a: the trainer's Monday note names the two most jaded men and says when condition fell. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TrainerNoteTests extends BaseTest {

    private SaveGame game;
    private Club preston;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        for (Player p : preston.getPlayers()) {
            p.setCondition(80.0);
        }
    }

    private static TrainingWeekReport week(float condition) {
        TrainingWeekReport r = new TrainingWeekReport(LocalDateTime.of(1888, 9, 3, 0, 0), "normal");
        r.addSession();
        r.setCondition(condition);
        return r;
    }

    @Test
    void namesTheTwoMostJadedMen() {
        Player a = preston.getPlayers().get(0);
        Player b = preston.getPlayers().get(1);
        Player c = preston.getPlayers().get(2);
        a.setCondition(30.0);
        b.setCondition(40.0);
        c.setCondition(55.0);
        String note = Training.trainerNote(game, preston, week(75f), null, trainingRules());
        assertTrue(note.contains(Training.nameOf(a)), note);
        assertTrue(note.contains(Training.nameOf(b)), note);
        assertFalse(note.contains(Training.nameOf(c)), "only the two worst: " + note);
    }

    @Test
    void aHardWeekSaysConditionFell() {
        String fell = Training.trainerNote(game, preston, week(60f), week(78f), trainingRules());
        String rose = Training.trainerNote(game, preston, week(78f), week(60f), trainingRules());
        assertTrue(fell.contains(LanguageModLoader.getValue("trainer_note_fell")), fell);
        assertFalse(rose.contains(LanguageModLoader.getValue("trainer_note_fell")), rose);
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}
