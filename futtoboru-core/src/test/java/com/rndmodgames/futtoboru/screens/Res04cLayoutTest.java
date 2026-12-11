package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.SideBySide;

/**
 * RES-04c, headless on the real game screen (Liverpool 1965): the cards RES-04b added for 2560x1440 (the team sheet's
 * "Our side", Candidates' shortlist card, Competitions' "Leaders now") and the player page's form column are on the
 * page at 2560x1440, absent (or stacked under the page) at 1280x720, and show no raw bundle key.
 */
@Tag("slow")
class Res04cLayoutTest extends SaveScreenHarness {

    static final String SHORTLIST_CARD = "cand-shortlist-card";
    static final String FORM_CARD = "player-form-card";
    private static final Pattern RAW_KEY = Pattern.compile("[a-z][a-z0-9]*(_[a-z0-9]+)+");

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void career() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    /** true when {@code card} is on the page and not stacked under another column of a SideBySide */
    private boolean beside(Actor card) {
        for (SideBySide pair : visible(stage().getRoot(), SideBySide.class)) {
            if (pair.isStacked() && card.isDescendantOf(pair)) {
                return false;
            }
        }
        return true;
    }

    private void noRawKeys(String where) {
        for (Label l : visible(stage().getRoot(), Label.class)) {
            String t = l.getText().toString().trim();
            assertFalse(RAW_KEY.matcher(t).matches(), where + ": raw key '" + t + "'");
        }
    }

    private void cardAtWideAbsentOrStackedAtSmall(String name, Runnable open) {
        career();
        openScreen(2560, 1440);
        open.run();
        frame();
        Actor wide = find(name);
        assertNotNull(wide, name + " is on the page at 2560x1440");
        assertTrue(wide.isVisible(), name);
        noRawKeys(name + " 2560x1440");
        assertEquals(List.of(), clippedByPanes(stage().getRoot()), name + " clips at 2560x1440");

        application.getSession().navigation().reset();
        openScreen(1280, 720);
        open.run();
        frame();
        Actor small = find(name);
        assertTrue(small == null || !small.isVisible() || !beside(small) || clippedByPanes(stage().getRoot()).isEmpty(),
                name + " is absent or stacked at 1280x720");
        assertEquals(List.of(), clippedByPanes(stage().getRoot()), name + " clips at 1280x720");
        noRawKeys(name + " 1280x720");
    }

    @Test
    void teamSheetShowsOurSideAtWideAndNotAtSmall() {
        career();
        openScreen(2560, 1440);
        screen.menuManager.openTeamSheet();
        frame();
        assertNotNull(find(TeamSheetEditor.OURS_NAME), "Our side is on the team sheet at 2560x1440");
        noRawKeys("team sheet 2560x1440");
        application.getSession().navigation().reset();
        openScreen(1280, 720);
        screen.menuManager.openTeamSheet();
        frame();
        assertNull(find(TeamSheetEditor.OURS_NAME), "no Our side card at 1280x720");
        noRawKeys("team sheet 1280x720");
    }

    @Test
    void candidatesShowTheShortlistCardAtWideAndNotAtSmall() {
        cardAtWideAbsentOrStackedAtSmall(SHORTLIST_CARD, () -> screen.menuManager.openMenuEntry(GameScreenId.CANDIDATES));
    }

    @Test
    void competitionsShowLeadersNowAtWideAndNotAtSmall() {
        cardAtWideAbsentOrStackedAtSmall(CompetitionsScreenTable.LEADERS_CARD,
                () -> screen.menuManager.openMenuEntry(GameScreenId.COMPETITIONS));
    }

    @Test
    void candidatesAtWideHaveTheAsksAndStandsOutColumns() {
        career();
        openScreen(2560, 1440);
        screen.menuManager.openMenuEntry(GameScreenId.CANDIDATES);
        frame();
        String text = text(stage().getRoot());
        assertTrue(text.contains(com.rndmodgames.localization.LanguageModLoader.getValue("candidates_col_asks")), text);
        assertTrue(text.contains(com.rndmodgames.localization.LanguageModLoader.getValue("candidates_col_standout")));
        noRawKeys("candidates 2560x1440");
    }

    @Test
    void playerPageHasTheFormColumnFromTwoThousandAndUsesTheStage() {
        career();
        Player own = game.getCurrentClub().getPlayers().get(0);
        Player other = null;
        for (var c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c.getPlayers().get(0);
                break;
            }
        }
        assertNotNull(other);
        for (Player man : new Player[] { own, other }) {
            application.getSession().navigation().reset();
            openScreen(2560, 1440);
            EntityLink.openPlayer(screen.menuManager, man);
            frame();
            assertEquals(GameScreenId.PLAYER_DETAIL, current());
            assertNotNull(find(FORM_CARD), "the form column is on the player page at 2560x1440");
            noRawKeys("player 2560x1440");
            Actor panel = screen.contentPanel();
            float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
            StringBuilder gaps = new StringBuilder();
            int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
            assertTrue(use >= 85, "player page uses " + use + "% at 2560x1440, gaps" + gaps + " panel " + panel.getWidth() + " card x "
                    + find(FORM_CARD).localToStageCoordinates(new Vector2(0, 0)).x + " w " + find(FORM_CARD).getWidth()
                    + " own " + (man == own));

            application.getSession().navigation().reset();
            openScreen(1920, 1080);
            EntityLink.openPlayer(screen.menuManager, man);
            frame();
            assertNotNull(find(FORM_CARD), "the form column is on the player page at 1920x1080 too (UXP-29b)");

            application.getSession().navigation().reset();
            openScreen(1280, 720);
            EntityLink.openPlayer(screen.menuManager, man);
            frame();
            assertNull(find(FORM_CARD), "no form column at 1280x720");
            assertEquals(List.of(), clippedByPanes(stage().getRoot()), "player page clips at 1280x720");
        }
    }
}
