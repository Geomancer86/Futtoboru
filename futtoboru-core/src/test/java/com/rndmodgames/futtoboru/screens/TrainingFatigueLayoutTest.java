package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-3a (D46 headless): the Training page on the autumn save at 1280x720 and 2560x1440 shows the squad's legs and
 * sharpness in words (no number), the reports' "Legs" column, the trainer's note with the hard-week line, and the
 * ground's line on a frozen day. Nothing is cut off, every button listens.
 */
@Tag("slow")
class TrainingFatigueLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    @Test
    void theLegsAndSharpnessShowInWordsTheReportAndNoteSayAHardWeekAndItFits() {
        Club mine = game.getCurrentClub();
        for (Player p : mine.getPlayers()) {
            p.setFatigue(80.0);
        }
        TrainingWeekReport closed = new TrainingWeekReport(game.getGameDate().minusDays(14).toLocalDate()
                .atStartOfDay(), "hard");
        closed.setFatigue(72f);
        closed.setEdge(95f);
        closed.setCondition(70f);
        Training.of(mine).getReports().add(closed);
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            assertTrue(shown.contains(t("training_squad_freshness")), "the legs row at " + size[0]);
            assertTrue(shown.contains(t("training_squad_sharpness")), "the sharpness row");
            assertTrue(shown.contains(t(Fatigue.wordKey(80))), "worn men are named in words");
            assertTrue(shown.contains(t("training_col_fatigue")), "the reports' legs column");
            assertTrue(shown.contains(t("trainer_note_fatigue_hard")), "the note's hard-week line");
            assertFalse(shown.contains("80.0"), "never the number");
            assertSound("fatigue card at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void aFrozenDayIsSaidInTheTrainingLine() {
        Club mine = game.getCurrentClub();
        LocalDate frost = null;
        for (int i = 0; i < 400 && frost == null; i++) {
            LocalDate d = game.getGameDate().toLocalDate().plusDays(i);
            if (Fatigue.groundOn(application.random(), mine, d) == Fatigue.Ground.FROST) {
                frost = d;
            }
        }
        assertNotNull(frost, "a frozen day within the year");
        game.setGameDate(frost.atStartOfDay());
        openScreen(BOTH[0][0], BOTH[0][1]);
        open(GameScreenId.TRAINING);
        assertTrue(text(stage().getRoot()).contains(t("training_ground_frost")));
        assertSound("frost line");
    }
}
