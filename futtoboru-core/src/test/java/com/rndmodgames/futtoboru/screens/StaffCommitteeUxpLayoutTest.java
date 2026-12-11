package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.CommitteeActions;
import com.rndmodgames.futtoboru.tables.club.StaffActions;
import com.rndmodgames.futtoboru.tables.club.StaffScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-12, headless on the real game screen: the Staff and Committee pages at 1920x1080, 2560x1440 and 3840x2160 (1280x720
 * as the no-clip smoke) in the 1888-89 save and the 1965 England and Argentina careers. One primary action each with a
 * why line; pressing it lands where it says (a short list opens, another page opens, or the page scrolls to the
 * motions or the reasons); the usage floors of ScreenUsageTest hold.
 */
@Tag("slow")
class StaffCommitteeUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private final StringBuilder gaps = new StringBuilder();

    private int usage() {
        gaps.setLength(0);
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
    }

    private void floors(String where, int width) {
        if (width == 1920) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + " uses " + use + "% gaps" + gaps);
        } else if (width == 2560) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + " uses " + use + "% gaps" + gaps);
        }
    }

    private VisTextButton primary(String name, String why, String where) {
        VisTextButton b = find(name);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible(), where);
        assertNotNull(find(why), where + ": the why line");
        return b;
    }

    private boolean shown(Actor a) {
        Actor panel = screen.contentPanel();
        Vector2 low = a.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = a.localToStageCoordinates(new Vector2(0, a.getHeight()));
        Vector2 pl = panel.localToStageCoordinates(new Vector2(0, 0));
        Vector2 ph = panel.localToStageCoordinates(new Vector2(0, panel.getHeight()));
        return high.y > pl.y && low.y < ph.y;
    }

    private void allCases(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);

            // the Staff page
            open(GameScreenId.STAFF);
            primary(StaffActions.PRIMARY, StaffActions.WHY, where + " staff");
            floors(where + " staff", size[0]);
            assertFits(where + " staff");
            noErrors(where + " staff");

            // the Committee page
            open(GameScreenId.COMMITTEE);
            primary(CommitteeActions.PRIMARY, CommitteeActions.WHY, where + " committee");
            assertTrue(find(CommitteeActions.SECONDARY) != null
                    || find(CommitteeActions.PRIMARY) instanceof VisTextButton b && b.getText().toString()
                            .equals(LanguageModLoader.getValue("uxp_com_wait")), where);
            floors(where + " committee", size[0]);
            assertFits(where + " committee");
            noErrors(where + " committee");
        }
        pressStaff(who);
        pressCommittee(who);
    }

    private void pressStaff(String who) {
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        open(GameScreenId.STAFF);
        StaffOverview.Row vacant = StaffActions.firstVacant(game, game.getCurrentClub());
        press(find(StaffActions.PRIMARY));
        frame();
        if (vacant != null && StaffHire.emptyPosts(game, game.getCurrentClub()).contains(vacant.post())) {
            assertEquals(GameScreenId.STAFF, current(), who);
            assertEquals(LanguageModLoader.getValue("staff_hire_hide"),
                    findAnyButtonText(StaffScreenTable.SHORTLIST_NAME), who + ": the short list opened");
        } else if (vacant != null) {
            assertEquals(vacant.hireScreen() != null ? vacant.hireScreen() : GameScreenId.COMMITTEE, current(), who);
        } else {
            assertEquals(GameScreenId.COMMITTEE, current(), who);
        }
        noErrors(who + " staff primary");
    }

    private String findAnyButtonText(String prefix) {
        for (VisTextButton b : visible(stage().getRoot(), VisTextButton.class)) {
            if (b.getName() != null && b.getName().startsWith(prefix)) {
                return b.getText().toString();
            }
        }
        return null;
    }

    private void pressCommittee(String who) {
        application.getSession().navigation().reset();
        openScreen(1280, 720);
        open(GameScreenId.COMMITTEE);
        if (((VisTextButton) find(CommitteeActions.PRIMARY)).getText().toString()
                .equals(LanguageModLoader.getValue("uxp_com_wait"))) { // the body has not met yet: the club page
            assertNull(find(CommitteeActions.SECONDARY), who);
            press(find(CommitteeActions.PRIMARY));
            frame();
            assertEquals(GameScreenId.CLUB_INFO, current(), who);
            return;
        }
        String target = ((VisTextButton) find(CommitteeActions.PRIMARY)).getText().toString()
                .equals(LanguageModLoader.getValue("uxp_com_read")) ? CommitteeActions.REASONS : CommitteeActions.MOTIONS;
        press(find(CommitteeActions.PRIMARY));
        frame();
        assertEquals(GameScreenId.COMMITTEE, current(), who);
        Actor there = find(target);
        assertNotNull(there, who + ": the " + target + " card");
        assertTrue(shown(there), who + ": the page scrolled to " + target);
        press(find(CommitteeActions.SECONDARY));
        frame();
        assertTrue(shown(find(CommitteeActions.MEMBERS)), who + ": the page scrolled to the members");
        noErrors(who + " committee primary");
    }

    @Test
    void england1888() {
        loadTheSave();
        allCases("1888");
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        allCases("1965 England");
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        allCases("1965 Argentina");
    }
}
