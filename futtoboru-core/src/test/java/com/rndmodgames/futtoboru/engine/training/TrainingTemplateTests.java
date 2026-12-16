package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** TR-2t: four plan templates change the week in one press and the next trainer's note says so. */
@Tag("slow") // D111: 23 s, over the 2 s of a per-merge test
class TrainingTemplateTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private TrainingRules rules;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        rules = trainingRules();
        for (Player p : preston.getPlayers()) {
            p.setCondition(80.0);
        }
    }

    @Test
    void fourTemplatesWithKeys() throws java.io.IOException {
        assertEquals(4, rules.templates().size());
        for (TrainingRules.Template t : rules.templates()) {
            assertEquals(6, t.days().size());
            LanguageBundleKeysTest.assertKeyInAllBundles("training_template_" + t.id().replace('-', '_'));
        }
    }

    @Test
    void aTemplateChangesTheWeek() {
        assertTrue(Training.applyTemplate(preston, Training.RECOVERY, rules));
        assertEquals(rules.template(Training.RECOVERY).days(), Training.planDays(preston, 1888, rules));
        assertEquals("light", Training.intensityOf(preston, 1888, rules));
        assertTrue(Training.applyTemplate(preston, Training.CUP_WEEK, rules));
        assertEquals("hard", Training.intensityOf(preston, 1888, rules));
        assertTrue(Training.applyTemplate(preston, Training.ERA_WEEK, rules));
        assertFalse(preston.getTraining().isChosen(), "the era week hands the week back to the trainer");
        assertFalse(Training.applyTemplate(preston, "nonsense", rules));
    }

    @Test
    void theNextNoteReflectsTheChosenWeek() {
        Training.applyTemplate(preston, Training.PRE_SEASON, rules);
        TrainingWeekReport r = new TrainingWeekReport(LocalDateTime.of(1888, 9, 3, 0, 0), "hard");
        r.setTemplate(preston.getTraining().getTemplate());
        r.setCondition(75f);
        String note = Training.trainerNote(game, preston, r, null, trainingRules());
        assertTrue(note.contains(LanguageModLoader.getValue("training_template_pre_season")), note);
        r.setTemplate(null);
        assertFalse(Training.trainerNote(game, preston, r, null, trainingRules())
                .contains(LanguageModLoader.getValue("training_template_pre_season")));
        // a plan set by hand drops the template
        Training.setPlan(preston, rules.template(Training.RECOVERY).days(), "light");
        assertEquals(null, preston.getTraining().getTemplate());
    }

    @Test
    void aiClubsPickByDate() {
        assertEquals(Training.PRE_SEASON, Training.aiTemplate(preston, LocalDate.of(1888, 8, 6), rules));
        assertNotNull(Training.aiTemplate(preston, LocalDate.of(1888, 10, 8), rules));
        for (Player p : preston.getPlayers()) {
            p.setCondition(30.0);
        }
        assertEquals(Training.RECOVERY, Training.aiTemplate(preston, LocalDate.of(1888, 11, 5), rules));
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}
