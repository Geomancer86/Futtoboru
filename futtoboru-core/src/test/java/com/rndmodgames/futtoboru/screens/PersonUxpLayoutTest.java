package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.person.PersonActions;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-16, headless on the real game screen: Personal details, the player's own page and another man's, at 1920x1080,
 * 2560x1440 and 3840x2160 (1280x720 as the no-clip smoke), in the 1888-89 save, the 1965 England and Argentina careers
 * and a man with no club. One primary action each with its why line, and where it lands.
 */
@Tag("slow")
class PersonUxpLayoutTest extends SaveScreenHarness {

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

    private VisTextButton primary(String where) {
        VisTextButton b = find(PersonActions.PRIMARY);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible() && b.getText().length() > 0, where);
        assertNotNull(find(PersonActions.WHY), where + ": the why line");
        return b;
    }

    /** a man other than the player: at another club when the world has one, else any */
    private Person other() {
        Person me = game.getOwner();
        for (Person p : game.getAllPersons()) {
            if (p != me && p.getCurrentClubId() != null && !p.getCurrentClubId().equals(me.getCurrentClubId())
                    && game.getClubById(p.getCurrentClubId()) != null) {
                return p;
            }
        }
        for (Person p : game.getAllPersons()) {
            if (p != me) {
                return p;
            }
        }
        throw new AssertionError("another person");
    }

    private void allCases(String who, boolean jobless) {
        Person him = other();
        Club hisClub = him.getCurrentClubId() == null ? null : game.getClubById(him.getCurrentClubId());
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);

            open(GameScreenId.PERSON_DETAILS);
            VisTextButton own = primary(where + " own");
            if (jobless) {
                assertTrue(own.getText().toString().equals(LanguageModLoader.getValue("uxp16_board"))
                        || own.getText().toString().startsWith(
                                LanguageModLoader.format("uxp16_apply", "").trim())
                        || own.getText().toString().startsWith(
                                LanguageModLoader.format("uxp16_answer_offer", "").trim()), where + ": " + own.getText());
            }
            if (size[0] == 1920) {
                int use = usage();
                assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + " own page uses " + use + "% gaps" + gaps);
            } else if (size[0] == 2560) {
                int use = usage();
                assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + " own page uses " + use + "% gaps" + gaps);
            }
            assertFits(where + " own");
            noErrors(where + " own");

            EntityLink.openPerson(screen.menuManager, him);
            frame();
            assertEquals(GameScreenId.PERSON_DETAILS, current());
            VisTextButton theirs = primary(where + " other");
            if (hisClub != null && hisClub != game.getCurrentClub()) {
                assertEquals(LanguageModLoader.format("uxp16_his_club", hisClub.getName()), theirs.getText().toString(),
                        where);
            }
            assertFits(where + " other");
            noErrors(where + " other");
        }
        // where the own primary action lands
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        open(GameScreenId.PERSON_DETAILS);
        press(find(PersonActions.PRIMARY));
        frame();
        assertEquals(jobless ? GameScreenId.JOB_BOARD : GameScreenId.COMMITTEE,
                jobless && current() == GameScreenId.JOB_OFFER ? GameScreenId.JOB_BOARD : current(), who);
        noErrors(who + " primary");
        // and another club's man: his club's page
        if (hisClub != null && hisClub != game.getCurrentClub()) {
            application.getSession().navigation().reset();
            openScreen(1920, 1080);
            open(GameScreenId.PERSON_DETAILS);
            EntityLink.openPerson(screen.menuManager, him);
            frame();
            press(find(PersonActions.PRIMARY));
            frame();
            assertEquals(GameScreenId.CLUB_DETAIL, current(), who + " his club");
        }
    }

    @Test
    void england1888() {
        loadTheSave();
        allCases("1888", false);
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        allCases("1965 England", false);
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        allCases("1965 Argentina", false);
    }

    @Test
    void aManWithNoClub() {
        loadTheSave();
        game.getOwner().setCurrentClubId(null);
        allCases("no club", true);
    }
}
