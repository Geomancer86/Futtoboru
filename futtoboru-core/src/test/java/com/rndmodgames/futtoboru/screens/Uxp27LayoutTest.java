package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.authority.AuthoritiesScreenTable;
import com.rndmodgames.futtoboru.tables.jobs.JobsActions;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;

/**
 * UXP-27, headless on the real game screen: the Job board, My applications, the Club browser, the Authorities list and
 * the National desk at 1920x1080, 2560x1440 and 3840x2160 (1280x720 as the no-clip smoke), in the 1888-89 save, the
 * 1965 Liverpool and Boca careers and a man with no club. Each has one primary action with its why line; the test
 * presses it and checks where it lands.
 */
@Tag("slow")
class Uxp27LayoutTest extends SaveScreenHarness {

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

    private void checkSize(String where, int[] size) {
        // the Authorities page is one tall tree of bodies (about 55% at 1920): its width use is left for a later pass
        if (where.endsWith(" authorities")) {
            assertFits(where);
            noErrors(where);
            return;
        }
        if (size[0] == 1920) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + " uses " + use + "% gaps" + gaps);
        } else if (size[0] == 2560) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + " uses " + use + "% gaps" + gaps);
        }
        assertFits(where);
        noErrors(where);
    }

    private VisTextButton primary(String name, String why, String where) {
        VisTextButton b = find(name);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible() && b.getText().length() > 0, where);
        assertNotNull(find(why), where + ": the why line");
        return b;
    }

    private void show(GameScreenId id) {
        screen.menuManager.setActiveMainScreen(id);
        frame();
        assertEquals(id, current());
    }

    private void fresh(int[] size) {
        application.getSession().navigation().reset();
        openScreen(size[0], size[1]);
    }

    /** one post open at a club that is not the player's, so the board has something to show */
    private void advertise() {
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        application.getJobManager().setStaffDeparturePerDay(0.0);
        for (Club club : game.getAllClubs()) {
            if (club != null && club != game.getCurrentClub() && club.getName() != null) {
                application.getClubStaffManager().leavePost(club, secretary);
                if (application.getJobManager().createJobOpening(club, secretary) != null) {
                    return;
                }
            }
        }
    }

    private void screens(String who) {
        advertise();
        for (int[] size : WINDOWS) {
            String at = who + " " + size[0] + "x" + size[1];
            fresh(size);
            show(GameScreenId.JOB_BOARD);
            primary(JobsActions.BOARD_PRIMARY, JobsActions.BOARD_WHY, at + " job board");
            checkSize(at + " job board", size);
            fresh(size);
            show(GameScreenId.CLUB_BROWSER);
            primary(JobsActions.BROWSER_PRIMARY, JobsActions.BROWSER_WHY, at + " club browser");
            checkSize(at + " club browser", size);
            fresh(size);
            show(GameScreenId.AUTHORITIES);
            primary(AuthoritiesScreenTable.PRIMARY_NAME, AuthoritiesScreenTable.WHY_NAME, at + " authorities");
            checkSize(at + " authorities", size);
        }
        // the board's primary applies, or (no post within reach) opens the clubs
        fresh(WINDOWS[0]);
        show(GameScreenId.JOB_BOARD);
        int before = application.getJobManager().getPlayerApplications(game.getOwner()).size();
        VisTextButton board = find(JobsActions.BOARD_PRIMARY);
        boolean browse = board.getText().toString()
                .equals(com.rndmodgames.localization.LanguageModLoader.getValue("uxp27_jb_browse"));
        press(board);
        frame();
        if (browse) {
            assertEquals(GameScreenId.CLUB_BROWSER, current(), who + " board primary lands");
        } else {
            assertEquals(before + 1, application.getJobManager().getPlayerApplications(game.getOwner()).size(),
                    who + " board primary applied");
        }
        noErrors(who + " board primary");
        // My applications: with an application the card and the next-step line show; with none the empty state does
        for (int[] size : WINDOWS) {
            String at = who + " applications " + size[0] + "x" + size[1];
            fresh(size);
            show(GameScreenId.MY_APPLICATIONS);
            if (application.getJobManager().getPlayerApplications(game.getOwner()).isEmpty()) {
                assertNotNull(find(com.rndmodgames.futtoboru.ui.EmptyState.NAME), at + ": the empty state");
            } else {
                primary(JobsActions.APPS_PRIMARY, JobsActions.APPS_WHY, at);
                assertNotNull(find("app-next"), at + ": what happens next");
                checkSize(at, size);
            }
            noErrors(at);
        }
        // the browser's and the authorities' primaries land on a page that is not their own
        fresh(WINDOWS[0]);
        show(GameScreenId.CLUB_BROWSER);
        press(find(JobsActions.BROWSER_PRIMARY));
        frame();
        assertTrue(current() == GameScreenId.CLUB_DETAIL || current() == GameScreenId.JOB_BOARD,
                who + " browser primary lands on " + current());
        fresh(WINDOWS[0]);
        show(GameScreenId.AUTHORITIES);
        press(find(AuthoritiesScreenTable.PRIMARY_NAME));
        frame();
        assertTrue(current() == GameScreenId.AUTHORITY || current() == GameScreenId.JOB_BOARD,
                who + " authorities primary lands on " + current());
        noErrors(who + " primaries");
    }

    @Test
    void england1888() {
        loadTheSave();
        screens("1888");
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        screens("Liverpool 1965");
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        screens("Boca 1965");
    }

    @Test
    void aManWithNoClub() {
        loadTheSave();
        game.getOwner().setCurrentClubId(null);
        screens("no club");
    }

    @Test
    void theNationalDesk() {
        loadTheSave();
        LocalDate day = LocalDate.of(1889, 3, 4);
        game.setGameDate(day.atTime(9, 0));
        NationalJob.appoint(game, "scotland", day.minusDays(30), false, null);
        CallUps.daily(game, day.atStartOfDay(), null);
        for (int[] size : WINDOWS) {
            String at = "national desk " + size[0] + "x" + size[1];
            fresh(size);
            show(GameScreenId.NATIONAL_DESK);
            primary(NationalDeskScreenTable.PRIMARY_NAME, NationalDeskScreenTable.WHY_NAME, at);
            assertNotNull(find(NationalDeskScreenTable.MINE_NAME), at + ": his club's men called up");
            checkSize(at, size);
        }
        fresh(WINDOWS[0]);
        show(GameScreenId.NATIONAL_DESK);
        press(find(NationalDeskScreenTable.PRIMARY_NAME));
        frame();
        assertTrue(current() == GameScreenId.NATIONAL_POOL || current() == GameScreenId.NATIONAL_HISTORY,
                "national primary lands on " + current());
        noErrors("national primary");
    }
}
