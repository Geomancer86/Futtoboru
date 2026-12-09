package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.era.EraSchedule;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.RulesOfGamePanel;

/** W-12 (D46): headless on the v0.6.1 autumn save. The Authorities page lists the rules, when and how, at both sizes. */
@Tag("slow")
class RulesOfGameLayoutTest extends SaveScreenHarness {

    private static final String PENALTY = "ifab-1891-penalty-kick";

    @Test
    void historicalListsTheRulesOnTheirHistoricalDates() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        game.setGameDate(java.time.LocalDateTime.of(1892, 1, 10, 9, 0)); // ENGREV-09: rules from before the career are not listed
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            assertNotNull(stage().getRoot().findActor(RulesOfGamePanel.NAME), "the list");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Rules of the game: when and how"), page);
            assertTrue(page.contains("In force since"), page);
            assertTrue(page.contains("How: on its historical date.") || page.contains("How: a technology floor"), page);
            assertSound("Authorities, rules of the game " + size[0]);
        }
    }

    @Test
    void aVotedRuleShowsTheVoteAndTheBody() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.getEraSchedule().clear();
        Meetings.ensureSeeded(game);
        LocalDate day = game.getGameDate().toLocalDate().minusMonths(2);
        EraSchedule.schedule(game, PENALTY, day.plusMonths(1));
        EraSchedule.record(game, PENALTY, day.plusMonths(1), EraSchedule.How.VOTE);
        game.getMeetingLog().put(day + " ifab", PENALTY + "=passed 3/4");
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            String page = text(stage().getRoot());
            assertTrue(page.contains("3 for, 1 against"), page);
            assertTrue(page.contains("How: voted"), page);
            assertSound("Authorities, a voted rule " + size[0]);
        }
    }
}
