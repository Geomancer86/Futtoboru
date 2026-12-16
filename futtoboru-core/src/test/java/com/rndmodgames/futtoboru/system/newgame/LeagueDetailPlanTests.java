package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * LD-06 (D73): the World step's league-detail plan: preset rows, a hand change turning the dial to Custom and writing
 * {@code country:level=word} overrides (the playable dial only where it differs), the checks, and the round trip
 * through the save's world options into the LD-03 resolver.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class LeagueDetailPlanTests {

    private static DetailPresets presets;

    @BeforeAll
    static void load() {
        presets = DetailPresets.from(GameData.loadDefault());
    }

    private static List<LeagueDetailPlan.Level> levels() {
        return List.of(new LeagueDetailPlan.Level("england", "England", 1, List.of("The Football League"),
                "football-league", 12),
                new LeagueDetailPlan.Level("scotland", "Scotland", 1, List.of("Scottish League"), "scottish-league", 11),
                new LeagueDetailPlan.Level("argentina", "Argentina", 1, List.of(), ForeignLeagues.ARGENTINA, 6));
    }

    private static LeagueDetailPlan plan(NewCareerChoices choices) {
        return new LeagueDetailPlan(presets, choices, "england", Map.of(), levels(), "england:1");
    }

    @Test
    void theHistoricalWorldShowsTodaysRows() {
        LeagueDetailPlan plan = plan(new NewCareerChoices());
        assertEquals(DetailPresets.TIERS, plan.presetIds().get(plan.presetIndex()));
        assertEquals(LeagueDetailPlan.CUSTOM, plan.presetIds().get(plan.presetIds().size() - 1));
        assertFalse(plan.custom());
        LeagueDetailPlan.Row england = plan.row("england:1");
        assertEquals(Detail.FULL, england.value().detail());
        assertTrue(england.value().playable());
        LeagueDetailPlan.Row scotland = plan.row("scotland:1");
        assertEquals(Detail.FULL, scotland.value().detail());
        assertTrue(scotland.value().playable(), "Scotland is playable, as before LD-05 (FIX-LDSTART)");
        assertTrue(scotland.playableAllowed());
        LeagueDetailPlan.Row argentina = plan.row("argentina:1");
        assertEquals(Detail.SCORES, argentina.value().detail());
        assertFalse(argentina.playableAllowed(), "no playable toggle below Quick");
        assertTrue(plan.problems().isEmpty());
        assertEquals(12 + 11, plan.playableClubs());
    }

    @Test
    void aHandChangeTurnsTheDialToCustomAndWritesOverrides() {
        NewCareerChoices choices = new NewCareerChoices();
        LeagueDetailPlan plan = plan(choices);
        plan.setDetail("scotland:1", Detail.SQUADS);
        assertTrue(plan.custom());
        assertEquals(LeagueDetailPlan.CUSTOM, choices.leagueDetail());
        assertEquals(Detail.SQUADS, choices.leagueDetailOverrides().get("scotland:1"));
        assertEquals(Detail.FULL, choices.leagueDetailOverrides().get("england:1"), "Custom keeps the other rows");
        assertEquals(Detail.SCORES, choices.leagueDetailOverrides().get("argentina:1"));
        assertEquals(Detail.FULL, plan.row("england:1").value().detail());
        assertTrue(plan.row("england:1").value().playable());
        assertEquals("argentina:1=scores,england:1=full,scotland:1=squads",
                WorldOptions.encodeOverrides(choices.leagueDetailOverrides(), choices.leagueDetailPlayable()),
                "the LD-02 format; no playable mark where the level gets it anyway");
    }

    @Test
    void thePlayableToggleIsWrittenOnlyWhereItDiffers() {
        NewCareerChoices choices = new NewCareerChoices();
        LeagueDetailPlan plan = plan(choices);
        plan.setDetail("argentina:1", Detail.FULL);
        assertFalse(plan.row("argentina:1").value().playable(), "a raised level keeps its playable dial");
        plan.setPlayable("argentina:1", true);
        assertTrue(plan.row("argentina:1").value().playable());
        assertEquals(Boolean.TRUE, choices.leagueDetailPlayable().get("argentina:1"));
        plan.setPlayable("scotland:1", false);
        String text = WorldOptions.encodeOverrides(choices.leagueDetailOverrides(), choices.leagueDetailPlayable());
        assertTrue(text.contains("argentina:1=full/play"), text);
        assertTrue(text.contains("scotland:1=full/ai"), text);
        plan.setDetail("argentina:1", Detail.SQUADS);
        assertFalse(plan.row("argentina:1").value().playable(), "playable needs Quick or Full");
        plan.setPlayable("argentina:1", true);
        assertFalse(plan.row("argentina:1").value().playable(), "the toggle is ignored below Quick");
    }

    @Test
    void theChecksSayWhatIsWrong() {
        NewCareerChoices choices = new NewCareerChoices();
        LeagueDetailPlan plan = plan(choices);
        plan.setPlayable("scotland:1", false); // FIX-LDSTART: Scotland is playable in the Historical world
        plan.setPlayable("england:1", false);
        assertEquals(List.of(LeagueDetailPlan.Problem.CLUB_NOT_PLAYABLE, LeagueDetailPlan.Problem.NONE_PLAYABLE),
                plan.problems());
        assertEquals(2, plan.problemLines().size());
        plan.setPlayable("england:1", true);
        assertTrue(plan.problems().isEmpty());
        plan.setDetail("england:1", Detail.SQUADS);
        assertEquals(List.of(LeagueDetailPlan.Problem.CLUB_NOT_PLAYABLE, LeagueDetailPlan.Problem.NONE_PLAYABLE),
                plan.problems());
        plan.setDetail("england:1", Detail.QUICK);
        assertTrue(plan.row("england:1").value().playable(), "back to Quick: the start level is playable again");
    }

    @Test
    void aPresetClearsTheHandChangesAndTheSizeFollows() {
        NewCareerChoices choices = new NewCareerChoices();
        LeagueDetailPlan plan = plan(choices);
        int historical = plan.worldSizeStars();
        plan.setDetail("scotland:1", Detail.OFF);
        plan.setDetail("england:1", Detail.SCORES);
        assertTrue(plan.worldSizeStars() <= historical);
        plan.pickPreset("deep");
        assertEquals("deep", choices.leagueDetail());
        assertTrue(choices.leagueDetailOverrides().isEmpty());
        assertTrue(choices.leagueDetailPlayable().isEmpty());
        assertFalse(plan.custom());
        plan.pickPreset(LeagueDetailPlan.CUSTOM);
        assertTrue(plan.custom());
        assertEquals(3, choices.leagueDetailOverrides().size(), "Custom from the dial keeps every row as it stood");
    }

    @Test
    void theSavedOverridesReachTheResolver() {
        NewCareerChoices choices = new NewCareerChoices();
        LeagueDetailPlan plan = plan(choices);
        plan.setDetail("argentina:1", Detail.QUICK);
        plan.setPlayable("argentina:1", true);
        SaveGame game = new SaveGame();
        WorldOptions.recordLeagueDetail(game, choices.leagueDetail(), choices.leagueDetailOverrides(),
                choices.leagueDetailPlayable());
        assertEquals(LeagueDetailPlan.CUSTOM, WorldOptions.leagueDetail(game));
        assertEquals(Detail.QUICK, WorldOptions.leagueDetailOverrides(game).get("argentina:1"));
        assertEquals(Boolean.TRUE, WorldOptions.leagueDetailPlayable(game).get("argentina:1"));
        LeagueDetail.Value v = LeagueDetail.resolve(presets, WorldOptions.leagueDetail(game),
                WorldOptions.leagueDetailOverrides(game), WorldOptions.leagueDetailPlayable(game), "england", Map.of(),
                new LeagueDetail.Place(ForeignLeagues.ARGENTINA, "argentina", 1), Detail.SCORES);
        assertEquals(Detail.QUICK, v.detail());
        assertTrue(v.playable());
        assertEquals(Map.of("x:1", false), WorldOptions.parsePlayableOverrides("x:1=quick/ai,y:2=full,bad/play"));
        assertEquals(Detail.QUICK, WorldOptions.parseOverrides("x:1=quick/ai").get("x:1"));
    }
}
