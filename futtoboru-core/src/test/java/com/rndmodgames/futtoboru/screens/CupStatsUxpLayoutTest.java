package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CupDetailScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.LeagueStatsView;

/**
 * UXP-14, headless: a cup's page and the Statistics view of a division in a 1965 English career (Liverpool), a 1965
 * Argentine one (Boca Juniors) and the 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the
 * smoke. The cup page has its primary action with a why line, the rules in words and, before a draw, an empty state;
 * a fixed tie reads "Your tie: ... pick the side" and a lost one "Out in ...". Statistics has the filter to your club.
 */
@Tag("slow")
class CupStatsUxpLayoutTest extends SaveScreenHarness {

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

    /** a click as the game listens for it: a ClickListener, else the touch pair of an input listener */
    private static void click(Actor actor) {
        assertNotNull(actor, "the button");
        List<com.badlogic.gdx.scenes.scene2d.EventListener> all = new ArrayList<>();
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : actor.getListeners()) {
            all.add(l);
        }
        java.util.Collections.reverse(all);
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : all) {
            if (l.getClass().getName().contains("Tooltip")) {
                continue;
            }
            if (l instanceof com.badlogic.gdx.scenes.scene2d.utils.ClickListener c) {
                c.clicked(null, 0, 0);
                return;
            }
            if (l instanceof com.badlogic.gdx.scenes.scene2d.InputListener i) {
                i.touchUp(null, 0, 0, 0, 0);
                return;
            }
        }
        throw new AssertionError("no click listener on " + actor.getName());
    }

    private int use(String where) {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, null);
    }

    private List<Competition> cups() {
        List<Competition> out = new ArrayList<>();
        for (Competition c : game.getAllCups()) {
            if (c.getEditions() != null && !c.getEditions().isEmpty() && out.size() < 3) {
                out.add(c);
            }
        }
        return out;
    }

    private void cupPass(String who) {
        for (Competition cup : cups()) {
            for (int[] size : WINDOWS) {
                String where = who + " " + cup.getName() + " " + size[0] + "x" + size[1];
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                screen.menuManager.setSelectedCup(cup);
                open(GameScreenId.CUP_DETAIL);
                frame();
                Button primary = find(CupDetailScreenTable.PRIMARY_NAME);
                assertNotNull(primary, where + ": the primary action");
                assertTrue(primary.isVisible(), where);
                assertNotNull(find(CupDetailScreenTable.PRIMARY_WHY_NAME), where + ": its why line");
                assertNotNull(find(CupDetailScreenTable.RULES_NAME), where + ": the rules in words");
                String page = text(stage().getRoot());
                assertFalse(page.contains("uxp14_"), where + ": a raw key\n" + page);
                if (find(CupDetailScreenTable.EMPTY_NAME) != null) {
                    assertTrue(text(primary).length() > 0, where + ": the way forward before the draw");
                }
                assertFits(where);
                noErrors(where);
                if (size[0] == 1920) {
                    assertTrue(use(where) >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use(where) + "%");
                } else if (size[0] == 2560) {
                    assertTrue(use(where) >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use(where) + "%");
                }
            }
        }
    }

    /** the edition the page shows (the one running on the day, else the last) */
    private CompetitionEdition editionOf(Competition cup) {
        LocalDateTime now = game.getGameDate();
        for (CompetitionEdition e : cup.getEditions()) {
            if (e.getStartDate() != null && e.getEndDate() != null && !now.isBefore(e.getStartDate())
                    && !now.isAfter(e.getEndDate())) {
                return e;
            }
        }
        return cup.getEditions().get(cup.getEditions().size() - 1);
    }

    private Match tie(CompetitionEdition edition, long id, int round, int position, Club home, Club away,
            LocalDateTime when, Integer hg, Integer ag) {
        Match m = new Match();
        m.setId(id);
        m.setCompetitionEditionId(edition.getId());
        m.setRound(round);
        m.setBracketPosition(position);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        if (hg != null) {
            m.setIsPlayed(true);
            m.setHomeGoals(hg);
            m.setAwayGoals(ag);
        } else {
            m.setIsPlayed(false);
        }
        return m;
    }

    private Club otherClub(int skip) {
        Club own = game.getCurrentClub();
        int seen = 0;
        for (Club c : game.getAllClubs()) {
            if (c != null && c != own && c.getId() != null && c.getName() != null && seen++ >= skip) {
                return c;
            }
        }
        return null;
    }

    private void fixedTies(String who) {
        Competition cup = cups().isEmpty() ? null : cups().get(0);
        if (cup == null) {
            return;
        }
        CompetitionEdition edition = editionOf(cup);
        Club own = game.getCurrentClub();
        Club a = otherClub(0);
        Club b = otherClub(1);
        LocalDateTime now = game.getGameDate();
        // the first round won at home, the second fixed away: "Your tie: ... away, ...: pick the side"
        own.getPlayedMatches().add(tie(edition, 9_900_001L, 1, 0, own, a, now.minusDays(30), 2, 0));
        Match second = tie(edition, 9_900_002L, 2, 0, b, own, now.plusDays(10), null, null);
        own.getScheduledMatches().add(second);
        for (int[] size : WINDOWS) {
            String where = who + " fixed tie " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedCup(cup);
            open(GameScreenId.CUP_DETAIL);
            frame();
            Button primary = find(CupDetailScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where);
            assertTrue(text(primary).contains(b.getName()), where + ": names the opponent: " + text(primary));
            assertNotNull(find(CupDetailScreenTable.OWN_TIE_PREFIX + 9_900_002L), where + ": your path is boxed");
            assertNull(find(CupDetailScreenTable.EMPTY_NAME), where + ": a draw exists");
            assertFits(where);
            noErrors(where);
        }
        // the second tie lost: out
        second.setIsPlayed(true);
        second.setHomeGoals(3);
        second.setAwayGoals(1);
        own.getScheduledMatches().remove(second);
        own.getPlayedMatches().add(second);
        for (int[] size : WINDOWS) {
            String where = who + " out " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedCup(cup);
            open(GameScreenId.CUP_DETAIL);
            frame();
            Button primary = find(CupDetailScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where);
            assertFalse(text(primary).contains("{"), where + ": out: " + text(primary));
            click(primary);
            frame();
            assertEquals(GameScreenId.CUP_PLAYOFFS, current(), where + ": see who is left opens the bracket");
            noErrors(where);
        }
    }

    private void statsPass(String who) {
        League mine = Leagues.of(game, game.getCurrentClub());
        for (int[] size : WINDOWS) {
            String where = who + " statistics " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedLeague(mine);
            open(GameScreenId.LEAGUE_DETAIL);
            frame();
            Button stats = find(LeagueDetailScreenTable.VIEW_STATS_NAME);
            assertNotNull(stats, where);
            click(stats);
            frame();
            Button filter = find(LeagueStatsView.FILTER_NAME);
            assertNotNull(filter, where + ": the primary action\n" + text(stage().getRoot()));
            assertFalse(filter.isDisabled(), where + ": your club plays here");
            assertNotNull(find(LeagueStatsView.FILTER_WHY_NAME), where + ": its why line");
            assertNotNull(find(LeagueStatsView.RECORDS_NAME), where + ": your club's records");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp14_"), where + ": a raw key\n" + page);
            int clubsBefore = ((com.badlogic.gdx.scenes.scene2d.ui.Table) find(LeagueStatsView.TEAMS_NAME)).getRows();
            assertTrue(clubsBefore > 2, where);
            assertFits(where);
            if (size[0] == 1920) {
                assertTrue(use(where) >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use(where) + "%");
            } else if (size[0] == 2560) {
                assertTrue(use(where) >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use(where) + "%");
            }
            click(filter);
            frame();
            int clubsAfter = ((com.badlogic.gdx.scenes.scene2d.ui.Table) find(LeagueStatsView.TEAMS_NAME)).getRows();
            assertEquals(2, clubsAfter, where + ": the header and your club only");
            assertFits(where + " filtered");
            noErrors(where);
        }
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        cupPass("1965 England");
        statsPass("1965 England");
        fixedTies("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        cupPass("1965 Argentina");
        statsPass("1965 Argentina");
    }

    @Test
    void autumn1888() {
        cupPass("1888");
        statsPass("1888");
        fixedTies("1888");
    }

    @Test
    void ruleLinesAreWordsFromTheTieBlocks() {
        List<String> lines = CupDetailScreenTable.ruleLines(TieRules.LEGACY);
        assertTrue(lines.size() >= 2, lines.toString());
        for (String line : lines) {
            assertFalse(line.contains("uxp14_"), line);
        }
        List<String> dated = CupDetailScreenTable.ruleLines(TieRules.of(2, 1965, "EXTRA_TIME", "REPLAY:NEUTRAL*"));
        assertEquals(1 + 2, dated.size(), dated.toString());
    }
}
