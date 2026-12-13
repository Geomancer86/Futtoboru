package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-11, headless: the Training screen of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors) and the
 * 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the smoke. One primary action with its why
 * line, the card of the men who need attention, and what each primary does when pressed.
 */
@Tag("slow")
class TrainingUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private void show(int w, int h) {
        application.getSession().navigation().reset();
        openScreen(w, h);
        open(GameScreenId.TRAINING);
    }

    private void pass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            show(size[0], size[1]);
            Button primary = find(TrainingDeskNames.PRIMARY);
            assertNotNull(primary, where + ": the primary action");
            assertTrue(primary.isVisible() && !primary.isDisabled(), where);
            Label why = find(TrainingDeskNames.WHY);
            assertNotNull(why, where + ": the why line");
            assertTrue(why.getText().length() > 20, where + ": " + why.getText());
            assertNotNull(find(TrainingDeskNames.ATTENTION), where + ": the men who need attention");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp11_"), where + ": a raw key\n" + page);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina");
    }

    @Test
    void autumn1888() {
        pass("1888");
    }

    private static String label(Button b) {
        return ((TextButton) b).getText().toString();
    }

    private void tire(Club club, int men) {
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null && p.getInjury() == null && n < men) {
                Fatigue.add(p, 100);
                n++;
            }
        }
    }

    @Test
    void tiredMenMakeTheLighterWeekThePrimaryAndPressingItSetsTheRecoveryWeek() {
        bind(Career1965.start());
        Club club = game.getCurrentClub();
        tire(club, 4);
        show(1920, 1080);
        Button primary = find(TrainingDeskNames.PRIMARY);
        assertNotNull(primary);
        assertEquals(t("uxp11_lighter"), label(primary), "tired men: a lighter week");
        assertTrue(((Label) find(TrainingDeskNames.WHY)).getText().toString().contains("tired"), "the why line names the tired men");
        assertNotNull(find(TrainingDeskNames.ATTENTION), "tired men are listed");
        press(primary);
        frame();
        assertEquals(Training.RECOVERY, Training.of(club).getTemplate(), "the recovery week was set");
        assertNotNull(find(TrainingDeskNames.EFFECT), "its effect is written in words");
        Button after = find(TrainingDeskNames.PRIMARY);
        assertTrue(!t("uxp11_lighter").equals(label(after)), "the lighter week is not offered twice");
        noErrors("lighter");
    }

    @Test
    void approvingThePlanSettlesTheWeekAndThenTheSquadIsThePrimary() {
        bind(Career1965.start());
        Club club = game.getCurrentClub();
        for (Player p : club.getPlayers()) {
            if (p != null) {
                p.setFatigue(0.0);
                p.setInjury(null);
            }
        }
        Training.of(club).setSettled(false);
        show(1920, 1080);
        Button primary = find(TrainingDeskNames.PRIMARY);
        String first = label(primary);
        assertTrue(first.equals(t("uxp11_approve")) || first.equals(t("uxp11_between")), first);
        if (first.equals(t("uxp11_approve"))) {
            press(primary);
            frame();
            assertTrue(Training.of(club).isSettled(), "the plan is approved");
        } else {
            Training.of(club).setSettled(true);
            show(1920, 1080);
        }
        Button squad = find(TrainingDeskNames.PRIMARY);
        assertEquals(t("uxp11_squad"), label(squad));
        press(squad);
        frame();
        assertEquals(GameScreenId.MAIN_SQUAD, current(), "the squad page");
        noErrors("approve");
    }

    @Test
    void noTrainerPointsToTheStaffScreen() {
        bind(Career1965.start());
        Club club = game.getCurrentClub();
        club.setStaffId(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                .getProfessionByDataId(com.rndmodgames.futtoboru.data.Profession.TRAINER).getId(), null);
        show(1920, 1080);
        Button primary = find(TrainingDeskNames.PRIMARY);
        assertEquals(t("uxp11_find_trainer"), label(primary));
        press(primary);
        frame();
        assertEquals(GameScreenId.STAFF, current());
        noErrors("no trainer");
    }

    /** the actor names of the desk (package-private there, repeated here) */
    private static final class TrainingDeskNames {
        static final String PRIMARY = "uxp11.primary";
        static final String WHY = "uxp11.why";
        static final String ATTENTION = "uxp11.attention";
        static final String EFFECT = "uxp11.effect";
    }
}
