package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-06: the shared checks of the League table pass, headless on the real game screen at 1920x1080, 2560x1440 and
 * 3840x2160 (1280x720 as the smoke): the primary action (the next match), clubs as links, the era's goal measure,
 * the empty state before the first match, form / results / scorers beside the table where the window is wide, at
 * least 80% of a 1920x1080 stage used, nothing clipped.
 */
abstract class LeagueUxpBase extends SaveScreenHarness {

    static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    /** what a table page showed at one window size */
    record Seen(String page, int usePercent, boolean sideBeside) {
    }

    Seen check(League league, String who, int[] size, boolean tableMustShowMeasure) {
        String where = who + " " + size[0] + "x" + size[1];
        openScreen(size[0], size[1]);
        Club own = game.getCurrentClub();
        screen.menuManager.setSelectedLeague(league);
        open(GameScreenId.LEAGUE_DETAIL);
        frame();
        String page = text(stage().getRoot());

        List<Actor> tables = new java.util.ArrayList<>();
        collect(stage().getRoot(), LeagueDetailScreenTable.STANDINGS_NAME, tables);
        assertTrue(tables.size() >= 1, where + ": a table");
        int clubs = 0;
        for (League l : leaguesShown(league)) {
            clubs += l.getLeagueClubs() != null ? l.getLeagueClubs().size() : 0;
        }
        assertTrue(clubs > 0, where);
        int links = 0;
        for (EntityLink link : visible(stage().getRoot(), EntityLink.class)) {
            links += link.getText().length() > 0 ? 1 : 0;
        }
        assertTrue(links >= clubs, where + ": every club is a link (" + links + " links, " + clubs + " clubs)");

        // the primary action: the next match (the player's own league, a fixture left)
        Actor next = find(LeagueDetailScreenTable.NEXT_FIXTURE_NAME);
        if (Leagues.of(game, own) == league) {
            assertNotNull(next, where + ": the next match is the primary action");
            assertTrue(next.isVisible(), where);
        }
        // the era's goal measure: one of the two, never both
        boolean gd = page.contains(LanguageModLoader.getValue("table_gd"));
        boolean gav = page.contains(LanguageModLoader.getValue("table_gavg"));
        assertTrue(gd ^ gav || !tableMustShowMeasure, where + ": goal difference or goal average: " + page);

        // an empty table says so and shows the way forward
        Label empty = find(LeagueDetailScreenTable.EMPTY_LINE_NAME);
        boolean played = false;
        for (League l : leaguesShown(league)) {
            for (Club c : l.getLeagueClubs()) {
                played |= c.getPlayedMatches() != null && c.getPlayedMatches().stream()
                        .anyMatch(m -> m.getMatchType() != null && m.getMatchType() == com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH
                                && Boolean.TRUE.equals(m.getIsPlayed()));
            }
        }
        if (played) {
            assertNull(empty, where + ": matches played, no empty line");
        } else {
            assertNotNull(empty, where + ": no match yet, the empty line");
            assertNotNull(find(LeagueDetailScreenTable.EMPTY_FIXTURES_NAME), where + ": its way forward");
        }

        Actor scorers = find(LeagueDetailScreenTable.SCORERS_NAME);
        assertNotNull(scorers, where + ": the scorers card");
        boolean beside = false;
        if (size[0] >= 1920) {
            Actor table = tables.get(0);
            Vector2 t = table.localToStageCoordinates(new Vector2(0, 0));
            Vector2 s = scorers.localToStageCoordinates(new Vector2(0, 0));
            beside = s.x >= t.x + table.getWidth() - 1f;
        }

        assertFits(where);
        noErrors(where);
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, null);
        return new Seen(page, use, beside);
    }

    /** the leagues whose tables the page shows (the league itself) */
    List<League> leaguesShown(League league) {
        return List.of(league);
    }

    static void collect(Actor a, String name, List<Actor> out) {
        if (name.equals(a.getName())) {
            out.add(a);
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group g) {
            for (Actor c : g.getChildren()) {
                collect(c, name, out);
            }
        }
    }

    void wideLayoutHolds(Seen seen, String where, int[] size) {
        if (size[0] >= 1920) {
            assertTrue(seen.sideBeside(), where + ": form, results and scorers sit beside the table");
        }
        if (size[0] == 1920) {
            assertTrue(seen.usePercent() >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + seen.usePercent() + "%");
        }
    }

    static void unused() {
        assertEquals(1, 1);
    }
}
