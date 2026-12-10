package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * UXP-07, headless: the Fixtures screen of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors) and
 * the 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the smoke. The next match is the
 * primary action, the filter narrows the month, the upcoming list and the results to one competition, a played match
 * shows in the results card with its score and links, and nothing clips.
 */
@Tag("slow")
class FixturesUxpLayoutTest extends SaveScreenHarness {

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

    /** a fixture of the club played 2-1, so the results card has a row */
    private Match playOne() {
        Club club = game.getCurrentClub();
        List<Match> pool = new ArrayList<>();
        if (club.getScheduledMatches() != null) {
            pool.addAll(club.getScheduledMatches());
        }
        for (Match m : pool) {
            if (m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                m.setIsPlayed(true);
                m.setHomeGoals(2);
                m.setAwayGoals(1);
                return m;
            }
        }
        return null;
    }

    private void pass(String who, boolean mustHaveFixtures) {
        Match played = playOne();
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.SCHEDULE);
            Button next = find(FixturesPanel_NEXT);
            assertNotNull(next, where + ": the primary action");
            assertTrue(next.isVisible(), where);
            assertNotNull(find(FixturesPanel_SHEET), where + ": pick the side");
            if (mustHaveFixtures) {
                assertTrue(text(next).contains(" v "), where + ": the next match names its opponent: " + text(next));
                assertNull(find(FixturesPanel_EMPTY), where + ": no empty state with fixtures");
            }
            if (played != null) {
                assertNotNull(find(FixturesPanel_RESULT_ROW + played.getId()), where + ": the played match is in Results");
            } else {
                assertNotNull(find(FixturesPanel_NO_RESULTS), where + ": Results says none yet");
            }
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp07_"), where + ": a raw key\n" + page);
            if (size[0] >= 1920) {
                assertNotNull(find("fixtures.month.grid"), where + ": the month sits beside the list");
            }
            VisSelectBox<String> filter = find(FixturesPanel_FILTER);
            if (filter != null && filter.getItems().size > 2) {
                filter.setSelectedIndex(1);
                frame();
                assertFits(where + " filtered " + filter.getSelected());
                filter = find(FixturesPanel_FILTER);
                assertEquals(1, filter.getSelectedIndex(), where + ": the filter holds");
                filter.setSelectedIndex(0);
                frame();
            }
            assertFits(where);
            noErrors(where);
        }
    }

    // the panel's names are package-private to tables.schedule: the same strings
    private static final String FixturesPanel_NEXT = "uxp07.next";
    private static final String FixturesPanel_SHEET = "uxp07.sheet";
    private static final String FixturesPanel_FILTER = "uxp07.filter";
    private static final String FixturesPanel_EMPTY = "uxp07.empty";
    private static final String FixturesPanel_RESULT_ROW = "uxp07.result.row.";
    private static final String FixturesPanel_NO_RESULTS = "uxp07.results.none";

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England", true);
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina", true);
    }

    @Test
    void autumn1888() {
        pass("1888", true);
    }

    @Test
    void noFixturesYetShowsWhyAndTheInbox() {
        Club club = game.getCurrentClub();
        club.setScheduledMatches(new ArrayList<>());
        club.setPlayedMatches(new ArrayList<>());
        club.setProposedMatches(new ArrayList<>());
        for (int[] size : WINDOWS) {
            String where = "empty " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.SCHEDULE);
            assertNotNull(find(FixturesPanel_EMPTY), where + ": the empty state says why");
            assertTrue(text(find(FixturesPanel_NEXT)).length() > 0, where + ": and the way forward (the inbox)");
            press(find(FixturesPanel_NEXT));
            frame();
            assertEquals(GameScreenId.INBOX, current(), where);
            noErrors(where);
        }
    }
}
