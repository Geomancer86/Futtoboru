package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.training.IndividualTraining;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEPTH-INDIV (headless, D46): on an own man's player page the secretary picks the narrow focus "Heading and
 * charging"; his line shows the progress since he began in words and stars ("nothing to show yet" at first, more once
 * his heading has come on), inside the page at 1280x720 and 2560x1440; "Back with the eleven" takes it off.
 */
@Tag("slow")
class DepthIndivLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static int indexOf(VisSelectBox<String> box, String label) {
        for (int i = 0; i < box.getItems().size; i++) {
            if (box.getItems().get(i).equals(label)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void aMansFocusShowsHisProgressAtBothSizes() {
        Club mine = game.getCurrentClub();
        Player man = null;
        for (Player p : mine.getPlayers()) {
            if (man == null && p != null && p.getPosition() != Position.GOALKEEPER) {
                man = p;
            }
        }
        assertNotNull(man);
        for (int[] size : BOTH) {
            String where = size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedPlayer(man);
            open(GameScreenId.PLAYER_DETAIL);
            VisSelectBox<String> kind = find("indKind");
            assertNotNull(kind, where);
            int heading = indexOf(kind, t("training_ind_kind_heading_charging"));
            assertTrue(heading >= 0, where + ": heading and charging is offered");
            assertTrue(indexOf(kind, t("training_ind_kind_extra_dribbling")) >= 0, where);
            assertTrue(indexOf(kind, t("training_ind_kind_extra_kicking")) >= 0, where);
            kind.setSelectedIndex(heading);
            frame();
            pressAndFrame(find("indSet"));
            IndividualWork w = IndividualTraining.workOf(mine, man);
            assertNotNull(w, where);
            assertEquals(IndividualTraining.HEADING_CHARGING, w.getKind(), where);
            assertNotNull(find("indProgress_" + man.getId()), where + ": his progress verdict");
            assertTrue(text(stage().getRoot()).contains(t("training_ind_progress_1")), where + ": nothing yet");
            // his heading comes on: the words move
            man.setHeading(man.getHeading() + 3f);
            man.setStrength(man.getStrength() + 1f);
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedPlayer(man);
            open(GameScreenId.PLAYER_DETAIL);
            assertTrue(text(stage().getRoot()).contains(t("training_ind_progress_4")), where + ": much improved");
            assertFits("player page with a focus at " + where);
            assertSound("player page focus at " + where);
            assertTrue(text(stage().getRoot()).contains(t("training_ind_stop")), where + ": back with the eleven");
            pressAndFrame(find("indStop"));
            assertNull(IndividualTraining.workOf(mine, man), where + ": back with the eleven");
            man.setHeading(man.getHeading() - 3f);
            man.setStrength(man.getStrength() - 1f);
        }
    }
}
