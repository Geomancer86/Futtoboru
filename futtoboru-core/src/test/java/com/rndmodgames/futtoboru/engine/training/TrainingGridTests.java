package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * TR-2: the training week grid. A template's grid is its old single-session week; a second session in a day costs
 * more (condition, fatigue, knock risk) and trains more (the drift share); a match day has no session and its eve no
 * afternoon; a hard AI club walks twice a day in a cup week, others never; the trainer's standing order (TRAIN-AUTO)
 * fills the grid from his template; grids survive a save, and a save without them trains to its template's grid.
 */
@Tag("slow") // D111: 46 s, over the 2 s of a per-merge test
class TrainingGridTests extends BaseTest {

    private static final List<String> WALKS = List.of("walking", "walking", "walking", "walking", "walking", "rest");

    @AfterEach
    void clean() {
        TrainingTuning.reset();
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private SaveGame newGame() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        return game;
    }

    /** the first Monday from the game's day whose week has no match for {@code club} */
    private static LocalDate freeMonday(SaveGame game, Club club) {
        LocalDate d = game.getGameDate().toLocalDate().with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY));
        while (true) {
            boolean free = true;
            for (int i = 0; i < 7; i++) {
                free &= !Training.hasMatchOn(club, d.plusDays(i));
            }
            if (free) {
                return d;
            }
            d = d.plusWeeks(1);
        }
    }

    private static Match match(Club home, LocalDate day, long id) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(home.getId() + 1);
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsPlayed(false);
        home.getScheduledMatches().add(m);
        return m;
    }

    private static void day(SaveGame game, LocalDate day) {
        game.setGameDate(day.atTime(4, 0));
        Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null),
                game.getGameDate());
    }

    private static double meanFatigue(Club club) {
        return Fatigue.mean(club);
    }

    // ------------------------------------------------------------------------------------------------- tests

    @Test
    void aTemplatesGridIsItsOldWeekExactly() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        for (TrainingRules.Template tpl : rules.templates()) {
            Training.applyTemplate(mine, tpl.id(), rules);
            TrainingGrid g = TrainingGrids.gridOn(mine, monday, rules);
            assertEquals(Training.planDays(mine, monday.getYear(), rules), g.getAm(), tpl.id() + ": the mornings");
            assertEquals(Training.intensityOf(mine, monday.getYear(), rules), g.getIntensity(), tpl.id());
            assertFalse(g.hasExtras(), tpl.id() + ": no afternoon, no pace of a cell's own");
            assertEquals(TrainingGrid.single(tpl.days(), tpl.intensity()).getAm(), g.getAm(), tpl.id());
            for (int d = 0; d < ClubTraining.DAYS; d++) {
                assertEquals(Training.planDays(mine, monday.getYear(), rules).get(d),
                        Training.sessionOn(mine, monday.plusDays(d), rules), tpl.id() + " day " + d);
                assertNull(TrainingGrids.afternoonOn(mine, monday.plusDays(d), rules));
            }
        }
        // setting the same single week as a grid stores nothing new
        TrainingGrids.setGrid(mine, TrainingGrid.single(WALKS, "normal"), true, monday.atStartOfDay());
        assertNull(mine.getTraining().getGrid(), "a single-session grid is just the plan");
        assertEquals(WALKS, mine.getTraining().getDays());
    }

    @Test
    void aSecondSessionCostsMoreAndTrainsMore() {
        double[] fatigue = new double[2];
        double[] condition = new double[2];
        int[] sessions = new int[2];
        double[] share = new double[2];
        for (int run = 0; run < 2; run++) {
            SaveGame game = newGame();
            Club mine = game.getCurrentClub();
            LocalDate monday = freeMonday(game, mine);
            TrainingGrid g = TrainingGrid.single(WALKS, "normal");
            if (run == 1) {
                g.setPm(1, "walking"); // Tuesday afternoon
            }
            TrainingGrids.setGrid(mine, g, true, monday.atStartOfDay());
            day(game, monday);
            day(game, monday.plusDays(1));
            fatigue[run] = meanFatigue(mine);
            condition[run] = Training.meanCondition(mine, rules());
            sessions[run] = mine.getTraining().getCurrent().getSessions();
            Player man = null;
            for (Player p : mine.getPlayers()) {
                if (man == null && com.rndmodgames.futtoboru.engine.injuries.Availability.isAvailable(p)) {
                    man = p;
                }
            }
            share[run] = Training.driftFor(game, mine, man, monday.plusDays(1), rules()).share();
        }
        assertEquals(sessions[0] + 1, sessions[1], "the afternoon is a session");
        assertTrue(fatigue[1] > fatigue[0], "two a day tire the legs more: " + fatigue[0] + " v " + fatigue[1]);
        assertTrue(condition[1] < condition[0], "and cost condition: " + condition[0] + " v " + condition[1]);
        assertTrue(share[1] > share[0], "and train more: " + share[0] + " v " + share[1]);

        TrainingGrid one = TrainingGrid.single(WALKS, "normal");
        TrainingGrid two = one.copy();
        two.setPm(1, "walking");
        SaveGame game = newGame();
        LocalDate monday = freeMonday(game, game.getCurrentClub());
        TrainingGrids.DayForecast a = TrainingGrids.forecast(game.getCurrentClub(), one, 1, monday, rules());
        TrainingGrids.DayForecast b = TrainingGrids.forecast(game.getCurrentClub(), two, 1, monday, rules());
        assertTrue(b.load() > a.load() && b.riskPerThousand() > a.riskPerThousand()
                && b.sharpening() > a.sharpening(), "the forecast: heavier, riskier, sharper");
        assertTrue(b.legsBand() <= a.legsBand() && b.riskBand() >= a.riskBand());
    }

    @Test
    void aMatchDayHasNoSessionAndItsEveNoAfternoon() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrid g = TrainingGrid.single(WALKS, "normal");
        g.setPm(1, "walking");
        g.setPm(2, "walking");
        TrainingGrids.setGrid(mine, g, true, monday.atStartOfDay());
        assertEquals("walking", TrainingGrids.afternoonOn(mine, monday.plusDays(1), rules), "Tuesday afternoon");
        match(mine, monday.plusDays(2), 9_700_001L); // a match on Wednesday
        assertNull(Training.sessionOn(mine, monday.plusDays(2), rules), "no session on the match day");
        assertNull(TrainingGrids.afternoonOn(mine, monday.plusDays(2), rules));
        assertNull(TrainingGrids.afternoonOn(mine, monday.plusDays(1), rules), "no afternoon on its eve");
        assertEquals("walking", Training.sessionOn(mine, monday.plusDays(1), rules), "the eve's morning stands");
        TrainingGrids.DayForecast wed = TrainingGrids.forecast(mine, g, 2, monday, rules);
        TrainingGrids.DayForecast tue = TrainingGrids.forecast(mine, g, 1, monday, rules);
        assertTrue(wed.matchDay() && tue.eve());
        assertEquals(0, wed.load(), 0);
    }

    @Test
    void aiClubsBuildTheirGridFromTheirProfile() {
        SaveGame game = newGame();
        TrainingRules rules = rules();
        Club hard = null;
        Club careful = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                if (hard == null) {
                    hard = c;
                } else if (careful == null) {
                    careful = c;
                }
            }
        }
        assertNotNull(careful);
        Training.of(hard).setProfile(TrainingProfiles.HARD, null);
        Training.of(careful).setProfile(TrainingProfiles.CAREFUL, null);
        LocalDate monday = freeMonday(game, hard);
        for (Club c : List.of(hard, careful)) {
            Training.applyTemplate(c, Training.CUP_WEEK, rules);
            TrainingGrids.aiGrid(c, Training.CUP_WEEK, monday, rules);
        }
        TrainingGrid h = TrainingGrids.gridOn(hard, monday, rules);
        assertEquals("walking", h.pm(1), "a hard club walks on Tuesday afternoon in a cup week");
        assertEquals("walking", h.pm(3), "and Thursday");
        assertEquals(TrainingGrids.aiHardCupAfternoons(), h.afternoons());
        assertEquals(rules.template(Training.CUP_WEEK).days(), h.getAm(), "its mornings are the cup week's");
        assertFalse(TrainingGrids.gridOn(careful, monday, rules).hasExtras(), "a careful club never trains twice");
        // the same club in its era week: single sessions again
        Training.applyTemplate(hard, Training.ERA_WEEK, rules);
        TrainingGrids.aiGrid(hard, Training.ERA_WEEK, monday, rules);
        assertFalse(TrainingGrids.gridOn(hard, monday, rules).hasExtras());
        // and through the day loop: every AI club's grid is its template's or its profile's, never the player's
        day(game, monday);
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && c.getTraining() != null && c.getTraining().getGrid() != null) {
                assertEquals(TrainingProfiles.HARD, TrainingProfiles.of(c), c.getName());
                assertEquals(Training.CUP_WEEK, c.getTraining().getTemplate(), c.getName());
            }
        }
    }

    @Test
    void theTrainersStandingOrderFillsTheGridFromHisTemplate() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrid g = TrainingGrid.single(WALKS, "hard");
        g.setPm(0, "sprints");
        g.setAmPace(2, "light");
        TrainingGrids.setGrid(mine, g, true, monday.atStartOfDay());
        assertTrue(TrainingGrids.gridOn(mine, monday, rules).hasExtras());
        TrainingDelegate.delegate(game, mine, monday.atStartOfDay());
        String tpl = TrainingDelegate.applyWeekly(game, mine, monday, rules);
        assertNotNull(tpl);
        TrainingGrid filled = TrainingGrids.gridOn(mine, monday, rules);
        assertFalse(filled.hasExtras(), "his grid is his template's week");
        assertEquals(Training.planDays(mine, monday.getYear(), rules), filled.getAm());
        assertEquals(TrainingGrid.single(rules.template(tpl).days(), rules.template(tpl).intensity()).getAm(),
                filled.getAm(), "the template " + tpl);
    }

    @Test
    void aOneWeekGridLastsItsWeek() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrid g = TrainingGrids.standing(mine, monday.getYear(), rules);
        g.setPm(3, "ball-practice");
        TrainingGrids.setGrid(mine, g, false, monday.plusDays(1).atStartOfDay());
        assertEquals("ball-practice", TrainingGrids.gridOn(mine, monday.plusDays(3), rules).pm(3), "this week");
        assertNull(TrainingGrids.gridOn(mine, monday.plusDays(10), rules).pm(3), "next week the standing week");
        assertFalse(mine.getTraining().isChosen(), "the standing plan is untouched");
    }

    @Test
    void gridsSurviveASaveAndASaveWithoutThemTrainsToItsTemplate() {
        SaveGame game = newGame();
        Club mine = game.getCurrentClub();
        TrainingRules rules = rules();
        LocalDate monday = freeMonday(game, mine);
        TrainingGrid g = TrainingGrid.single(WALKS, "hard");
        g.setPm(1, "sprints");
        g.setPmPace(1, "light");
        g.setAmPace(4, "light");
        TrainingGrids.setGrid(mine, g, true, monday.atStartOfDay());
        TrainingGrid once = g.copy();
        once.setPm(3, "ball-practice");
        TrainingGrids.setGrid(mine, once, false, monday.atStartOfDay());

        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Grid", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), loaded.getProblems());
        Club back = loaded.getGame().getClubById(mine.getId());
        assertEquals(g, back.getTraining().getGrid(), "the standing grid");
        assertEquals(once, back.getTraining().getWeekGrid(), "the one-week grid");
        assertEquals(monday.atStartOfDay(), back.getTraining().getWeekGridStart());
        assertEquals(once, TrainingGrids.gridOn(back, monday.plusDays(2), rules));
        assertEquals(g, TrainingGrids.gridOn(back, monday.plusDays(7), rules));

        // a save from before TR-2: a template, no grid fields at all
        SaveGame old = newGame();
        Club oldClub = old.getCurrentClub();
        Training.applyTemplate(oldClub, Training.RECOVERY, rules);
        String text = SaveCodec.encode(old, "Old", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertFalse(text.contains("\"grid\"") || text.contains("weekGrid"), "nothing of the grid is written");
        Club reloaded = SaveCodec.decode(text).getGame().getClubById(oldClub.getId());
        TrainingGrid tpl = TrainingGrids.gridOn(reloaded, monday, rules);
        assertEquals(rules.template(Training.RECOVERY).days(), tpl.getAm(), "it trains to its template's grid");
        assertFalse(tpl.hasExtras());
    }

    @Test
    void theGridsWordsAreInEveryBundle() throws Exception {
        for (String k : new String[] { "training_grid_am", "training_grid_pm", "training_grid_pm_none",
                "training_grid_pace_week", "training_grid_match_day", "training_grid_this_week",
                "training_grid_unsaved", "training_grid_why_match", "training_grid_why_captain",
                "training_grid_why_eve" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(k);
        }
        for (TrainingRules.Intensity i : rules().intensities()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_pace_" + i.id());
        }
        for (int b = 1; b <= 5; b++) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_legs_" + b);
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_sharp_" + b);
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_risk_" + b);
        }
        for (String kind : new String[] { "rest", "ball", "sprints", "runs" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_why_am_" + kind);
            LanguageBundleKeysTest.assertKeyInAllBundles("training_grid_why_pm_" + kind);
        }
    }
}
