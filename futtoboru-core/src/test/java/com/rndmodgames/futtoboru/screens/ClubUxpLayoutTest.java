package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.ClubActions;
import com.rndmodgames.futtoboru.tables.club.ClubFrontPage;
import com.rndmodgames.futtoboru.tables.club.ClubInfoScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-05, headless on the real game screen: the Club page of the player's own club and of another club at 1920x1080,
 * 2560x1440 and 3840x2160 (1280x720 as the no-clip smoke), in the 1888-89 save and in the 1965 England and Argentina
 * careers. One primary action each (own: fill the vacant post, else what the committee or board expects; another club:
 * look at its squad), people and leagues as links, the own page using at least 80% of a 1920x1080 stage.
 */
@Tag("slow")
class ClubUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private Club other() {
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                return c;
            }
        }
        throw new AssertionError("another club");
    }

    private StringBuilder gaps = new StringBuilder();

    private int usage() {
        gaps.setLength(0);
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
    }

    private VisTextButton primary(String where) {
        VisTextButton b = find(ClubActions.PRIMARY);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible(), where);
        assertNotNull(find(ClubActions.WHY), where + ": the why line");
        return b;
    }

    private void allCases(String who) {
        Club mine = game.getCurrentClub();
        Club theirs = other();
        boolean vacant = com.rndmodgames.futtoboru.engine.jobs.StaffOverview.rows(game, mine).stream().anyMatch(r -> r.vacant());
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);

            open(GameScreenId.CLUB_INFO);
            VisTextButton own = primary(where + " own");
            assertFalse(own.getText().length() == 0, where);
            assertNotNull(find(ClubInfoScreenTable.LEAGUE_NAME), where + ": the league is a link");
            if (size[0] == 1920) {
                int use = usage();
                assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + " own page uses " + use + "% gaps" + gaps);
            }
            assertFits(where + " own");
            noErrors(where + " own");

            EntityLink.openClub(screen.menuManager, theirs);
            frame();
            assertEquals(GameScreenId.CLUB_DETAIL, current());
            VisTextButton squad = primary(where + " other");
            if (ClubActions.nextAgainst(game, theirs) == null && ClubActions.watchedMen(game, theirs) == 0) { // UXP-26
                assertEquals(LanguageModLoader.getValue("uxp_club_squad"), squad.getText().toString(), where);
            }
            assertNotNull(find(ClubFrontPage.SQUAD_NAME), where + ": the squad block");
            assertNotNull(find(ClubFrontPage.SECRETARY_NAME), where + ": the secretary is a link");
            press(squad);
            frame();
            assertFits(where + " other");
            noErrors(where + " other");
        }
        // the own page's primary action opens the staff page for a vacant post, else the committee or board
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        open(GameScreenId.CLUB_INFO);
        press(find(ClubActions.PRIMARY));
        frame();
        assertEquals(vacant ? GameScreenId.STAFF : GameScreenId.COMMITTEE, current(), who);
        noErrors(who + " primary");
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
