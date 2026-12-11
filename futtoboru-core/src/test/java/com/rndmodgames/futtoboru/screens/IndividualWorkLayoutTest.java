package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.IndividualTraining;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-IND (headless, D46): the "Individual work" section of the Training page and the action on an own man's player
 * page, at 1280x720 and 2560x1440. On the Training page the secretary picks a man, a walking cure and two weeks, sets
 * it: the man's line shows his work, its forecast in words and stars and a why line, all inside the panel; Stop takes
 * it off. On the player page he sets extra ball practice and stops it.
 */
@Tag("slow")
class IndividualWorkLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };
    private static final float EDGE = 1f;

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static float[] stageSpan(Actor a) {
        float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
        return new float[] { left, right };
    }

    private static int indexOf(VisSelectBox<String> box, String label) {
        for (int i = 0; i < box.getItems().size; i++) {
            if (box.getItems().get(i).equals(label)) {
                return i;
            }
        }
        return -1;
    }

    private void fitsThePanel(String where) {
        List<TrainingScreenTable> pages = visible(stage().getRoot(), TrainingScreenTable.class);
        assertTrue(!pages.isEmpty(), where + ": the Training page");
        TrainingScreenTable page = pages.get(0);
        float[] area = stageSpan(page);
        List<String> offenders = new ArrayList<>();
        for (Actor a : visible(page, Actor.class)) {
            if (a == page || a.getWidth() <= 0 || a.getHeight() <= 0) {
                continue;
            }
            float[] span = stageSpan(a);
            if (span[0] < area[0] - EDGE || span[1] > area[1] + EDGE) {
                offenders.add(describe(a) + " spans " + Math.round(span[0]) + ".." + Math.round(span[1]));
            }
        }
        if (!offenders.isEmpty()) {
            fail(where + ": the section spills past its panel:\n  " + String.join("\n  ", offenders));
        }
    }

    @Test
    void theTrainingPageSetsShowsAndStopsAMansWorkAtBothSizes() {
        Club mine = game.getCurrentClub();
        for (int[] size : BOTH) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            assertTrue(shown.contains(t("training_ind_title")), where + ": the section");
            assertTrue(shown.contains(t("training_ind_none")), where + ": nobody on work yet");
            VisSelectBox<String> man = find("indMan");
            VisSelectBox<String> kind = find("indKind");
            VisSelectBox<String> length = find("indLength");
            assertNotNull(man, where);
            assertNotNull(find("indSet"), where);
            int cure = indexOf(kind, t("training_ind_kind_walking_cure"));
            assertTrue(cure >= 0, where + ": a walking cure is offered");
            int pickMan = -1;
            for (int i = 0; i < mine.getPlayers().size() && pickMan < 0; i++) {
                Player p = mine.getPlayers().get(i);
                if (p != null && p.getPosition() != com.rndmodgames.futtoboru.data.Position.GOALKEEPER) {
                    pickMan = indexOf(man, com.rndmodgames.futtoboru.engine.training.Training.nameOf(p));
                }
            }
            assertTrue(pickMan >= 0, where);
            man.setSelectedIndex(pickMan);
            kind.setSelectedIndex(cure);
            length.setSelectedIndex(1); // two weeks
            frame();
            pressAndFrame(find("indSet"));
            assertEquals(1, mine.getTraining().getIndividual().size(), where + ": one man on work");
            IndividualWork w = mine.getTraining().getIndividual().get(0);
            assertEquals(IndividualTraining.WALKING_CURE, w.getKind(), where);
            assertEquals(w.getStart().plusWeeks(2), w.getUntil(), where + ": two weeks");
            assertNotNull(find("indStop_" + w.getPlayer()), where + ": his Stop button");
            assertNotNull(find("indWhy_" + w.getPlayer()), where + ": his why line");
            fitsThePanel(where);
            assertSound("individual work at " + where);
            pressAndFrame(find("indStop_" + w.getPlayer()));
            assertTrue(mine.getTraining().getIndividual().isEmpty(), where + ": stopped");
        }
    }

    @Test
    void tooManyMenIsRefusedInWords() {
        Club mine = game.getCurrentClub();
        int n = 0;
        for (Player p : mine.getPlayers()) {
            if (p != null && n < IndividualTraining.maxMen()) {
                IndividualTraining.set(mine, p, IndividualTraining.REST, 1, game.getGameDate());
                n++;
            }
        }
        openScreen(BOTH[0][0], BOTH[0][1]);
        open(GameScreenId.TRAINING);
        VisSelectBox<String> man = find("indMan");
        man.setSelectedIndex(man.getItems().size - 1);
        frame();
        // UXP-18: the refusal is shown up front: Set is greyed and the why line says it in words
        assertTrue(((com.badlogic.gdx.scenes.scene2d.ui.Button) find("indSet")).isDisabled(), "Set is greyed");
        assertNotNull(find("lockwhy.ind"), "the refusal in words");
        assertEquals(IndividualTraining.maxMen(), mine.getTraining().getIndividual().size());
        assertSound("full");
    }

    @Test
    void anOwnMansPageGivesAndStopsHisWorkAtBothSizes() {
        Club mine = game.getCurrentClub();
        Player man = null;
        for (Player p : mine.getPlayers()) {
            if (man == null && p != null && p.getPosition() != com.rndmodgames.futtoboru.data.Position.GOALKEEPER) {
                man = p;
            }
        }
        assertNotNull(man);
        for (int[] size : BOTH) {
            String where = size[0] + "x" + size[1];
            application.getSession().navigation().reset(); // the new screen must not reopen the last page unselected
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedPlayer(man);
            open(GameScreenId.PLAYER_DETAIL);
            assertTrue(text(stage().getRoot()).contains(t("player_ind_none")), where + ": no work yet");
            VisSelectBox<String> kind = find("indKind");
            assertNotNull(kind, where);
            assertTrue(indexOf(kind, t("training_ind_kind_goalkeeping")) < 0, where + ": no keeping for an outfielder");
            kind.setSelectedIndex(indexOf(kind, t("training_ind_kind_extra_ball")));
            frame();
            pressAndFrame(find("indSet"));
            IndividualWork w = IndividualTraining.workOf(mine, man);
            assertNotNull(w, where + ": set from his page");
            assertEquals(IndividualTraining.EXTRA_BALL, w.getKind(), where);
            assertNotNull(find("indStop"), where + ": his Stop button");
            assertNotNull(find("indWhy_" + man.getId()), where + ": the why line");
            assertFits("player page with work at " + where);
            assertSound("player page at " + where);
            pressAndFrame(find("indStop"));
            assertNull(IndividualTraining.workOf(mine, man), where + ": stopped");
        }
    }
}
