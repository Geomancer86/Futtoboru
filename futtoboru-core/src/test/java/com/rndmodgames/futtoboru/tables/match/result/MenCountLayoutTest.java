package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.report.EcsParityTests;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAT-01, headless at 1280x720 and 2560x1440: a match the ECS engine played shows each man's count from its log (with
 * his mark in stars) on the result screen and the reporter's count in the report; an instant match keeps the ratings
 * table and no count; the player page's season block carries his count only when a match of his kept a log.
 */
class MenCountLayoutTest extends ScreenHarness {

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        home = world.club(0);
        away = world.club(1);
        home.setName("Preston North End Football and Athletic Club");
        away.setName("Everton");
        match = world.leagueMatch(home, away);
    }

    private MatchResultScreenTable result(Stage stage, float[] size) {
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        screen.updateDynamicComponents();
        place(stage, size, screen);
        return screen;
    }

    @Test
    void anEcsMatchShowsEachMansCountAndFits() {
        EcsParityTests.playedByEcs(world.game, match, home, away);
        MatchRatings.apply(match, home, away);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                Group men = screen.findActor(MenCountTable.NAME);
                assertNotNull(men, where + ": the men's count");
                String t = text(men);
                assertTrue(t.contains("Ross") && t.contains("Smalley"), where + ": " + t);
                assertTrue(t.contains(LanguageModLoader.getValue("men_col_shots")), where);
                assertTrue(t.contains(LanguageModLoader.getValue("men_col_passes")), where + ": the log keeps passes");
                assertEquals(22, named(men, MenCountTable.ROW_NAME), where + ": both elevens");
                assertFalse(collect(men, StarRating.class).isEmpty(), where + ": marks in stars");
                assertFalse(text(screen).contains(LanguageModLoader.getValue("match_ratings_heading")),
                        where + ": the count replaces the ratings table");
                Label report = screen.findActor(MenCountTable.REPORT_NAME);
                assertNotNull(report, where + ": the reporter's count");
                assertTrue(report.getText().toString().contains("Ross"), where + ": " + report.getText());
                assertTrue(report.getText().toString().contains("Smalley"), where + ": " + report.getText());
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anInstantMatchKeepsTodaysView() {
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        EngineTestWorld.score(match, 2, 1);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = where("result", size);
                MatchResultScreenTable screen = result(stage, size);
                assertNull(screen.findActor(MenCountTable.NAME), where);
                assertNull(screen.findActor(MenCountTable.REPORT_NAME), where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("match_ratings_heading")), where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void thePlayerPageCarriesHisSeasonCountAndFits() {
        EcsParityTests.playedByEcs(world.game, match, home, away);
        MatchRatings.apply(match, home, away);
        world.game.setGameDate(LocalDateTime.of(1891, 10, 10, 9, 0));
        Player ross = home.getPlayers().get(9);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = where("player page", size);
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(ross);
                place(stage, size, screen);
                Label count = screen.findActor(PlayerDetailScreenTable.SEASON_COUNT_NAME);
                assertNotNull(count, where + ": his count this season");
                assertTrue(count.getText().toString().contains(LanguageModLoader.getValue("stats_shots") + " 3"),
                        where + ": " + count.getText());
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        // an instant season: no count line
        match.setEventLog(null);
        Stage stage = stage();
        try {
            PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
            screen.updateDynamicComponents(ross);
            place(stage, SIZES[0], screen);
            assertNull(screen.findActor(PlayerDetailScreenTable.SEASON_COUNT_NAME));
        } finally {
            stage.dispose();
        }
    }

    private static int named(Group root, String name) {
        int n = 0;
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                n++;
            }
        }
        return n;
    }

    private static void assertNoRawKeys(Group root, String where) {
        for (Label l : collect(root, Label.class)) {
            String t = l.getText().toString();
            assertFalse(t.startsWith("men_") || t.startsWith("match_men") || t.startsWith("player_season_count")
                    || t.contains("{0}") || t.contains("{1}"), where + ": raw key " + t);
        }
    }
}
