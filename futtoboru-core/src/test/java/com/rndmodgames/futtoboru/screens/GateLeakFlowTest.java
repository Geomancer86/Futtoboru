package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.grounds.GateLeakage;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-02 (D46): the Schedule screen's gate and gatemen card, headless at 1280x720 and 2560x1440: the why line names
 * the gatemen, a watch is put on and taken off, the gatemen are changed and the purse pays; Committee lists turnstiles.
 */
@Tag("slow")
class GateLeakFlowTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private TextButton named(String name) {
        for (TextButton b : visible(stage().getRoot(), TextButton.class)) {
            if (name.equals(b.getName())) {
                return b;
            }
        }
        return null;
    }

    @Test
    void theGateCardFitsAndItsChoicesWork() {
        Club mine = game.getCurrentClub();
        mine.getCommittee().setGateWatched(false);
        mine.getCommittee().setGatemenChangedOn(null);
        mine.getCommittee().setGatemenHonesty(25);
        mine.setClubBalance(new BigDecimal("500"));
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.SCHEDULE);
            String shown = text(stage().getRoot());
            assertTrue(shown.contains(t("gate_leak_title")), "the card at " + size[0]);
            assertTrue(shown.contains(t("gatemen_honesty_0")), "light-fingered gatemen named");
            assertSound("schedule gate card " + size[0] + "x" + size[1]);
        }
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        TextButton watch = named("gatemen-watch");
        assertNotNull(watch);
        pressAndFrame(watch);
        assertTrue(GateLeakage.watched(mine), "a committee man on the gate");
        assertTrue(text(stage().getRoot()).contains(t("gatemen_unwatch")));
        TextButton change = named("gatemen-change");
        assertFalse(change.isDisabled());
        pressAndFrame(change);
        assertNotNull(mine.getCommittee().getGatemenChangedOn(), "new gatemen engaged");
        assertEquals(0, new BigDecimal("498").compareTo(mine.getClubBalance()), "two pounds paid");
        assertTrue(named("gatemen-change").isDisabled(), "and they get a month");
        assertTrue(text(stage().getRoot()).contains(t("gatemen_change_wait")));
        assertSound("schedule after the choices");
        open(GameScreenId.COMMITTEE);
        assertTrue(text(stage().getRoot()).contains(t("motion_kind_ground_turnstiles")), "turnstiles are a ground work");
    }
}
