package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Kick;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Result;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * MATCH-05: the penalty kick in the instant result. None before the 1891 laws; after them a few, taken by the side's
 * chosen man (else the best from the spot), on their own stream so the other draws are the same; saved and read back;
 * told in the feed and the report.
 */
class PenaltyKicksTests {

    private static final int SEEDS = 3000;
    private static final LocalDateTime BEFORE = LocalDateTime.of(1888, 12, 8, 15, 0);
    private static final LocalDateTime AFTER = LocalDateTime.of(1891, 12, 5, 15, 0);

    private static final Club HOME = MatchEngineContractTests.club(1, 100, 13);
    private static final Club AWAY = MatchEngineContractTests.club(2, 200, 13);

    private static MatchFixture fixture(String key, LocalDateTime kickOff, TeamSheet home, TeamSheet away) {
        return new MatchFixture(key, HOME, AWAY, kickOff, MatchWeather.DRY, false, home, away, List.of(), List.of(),
                InjuryRules.current(), null, "football-league");
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    @Test
    void theLawsHaveTheKickFromSeptember1891() {
        assertFalse(PenaltyKicks.inForce(LocalDate.of(1888, 9, 8), "football-league"));
        assertFalse(PenaltyKicks.inForce(LocalDate.of(1891, 8, 31), "football-league"));
        assertTrue(PenaltyKicks.inForce(LocalDate.of(1891, 9, 1), "football-league"));
        assertTrue(PenaltyKicks.inForce(LocalDate.of(1891, 9, 5), null), "friendlies too");
        assertFalse(PenaltyKicks.inForce(null, null));
    }

    @Test
    void noPenaltyKickBefore1891() {
        InstantMatchEngine engine = new InstantMatchEngine();
        TeamSheet home = MatchEngineContractTests.sheet(HOME);
        TeamSheet away = MatchEngineContractTests.sheet(AWAY);
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome o = engine.play(fixture("m" + seed, BEFORE, home, away), stream(seed));
            assertEquals(List.of(), o.penalties(), "seed " + seed);
        }
    }

    /**
     * After 1891 the kicks come at a placeholder rate, every result happens, the chosen man takes the home side's,
     * and the rest of the match is the same draw for draw: take the scored kicks away and it is the 1888 match.
     */
    @Test
    void penaltyKicksAfter1891TakenByTheChosenManOnTheirOwnStream() {
        InstantMatchEngine engine = new InstantMatchEngine();
        TeamSheet home = MatchEngineContractTests.sheet(HOME);
        TeamSheet away = MatchEngineContractTests.sheet(AWAY);
        Map<Long, Player> squad = TeamSheets.squadById(HOME);
        // VH-4b: a drinker's off Saturday dips the side's form by the week of the match (VicesForm.wobble), so the 1891
        // and 1888 matches would differ in form, not only by the kicks (seed 3 moved); sober sides keep the comparison
        // about the kicks' own stream
        for (Club c : List.of(HOME, AWAY)) {
            for (Player p : TeamSheets.squadById(c).values()) {
                p.setDrinkHabit(0.0);
            }
        }
        Long chosen = home.getPlayerId(0); // the man in the first place: not the best from the spot by choice
        home.setPenaltyTakerId(chosen);
        Long chosenPerson = squad.get(chosen).getPerson().getId();
        int kicks = 0;
        Set<Result> results = EnumSet.noneOf(Result.class);
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome after = engine.play(fixture("m" + seed, AFTER, home, away), stream(seed));
            MatchOutcome before = engine.play(fixture("m" + seed, BEFORE, home, away), stream(seed));
            int homeScored = 0;
            int awayScored = 0;
            for (Kick k : after.penalties()) {
                kicks++;
                results.add(k.result());
                assertTrue(k.minute() >= 1 && k.minute() <= 90, k.toString());
                if (k.home()) {
                    assertEquals(chosenPerson, k.takerId(), "the chosen man takes the kick");
                }
                if (k.result() == Result.SCORED) {
                    List<Long> scorers = k.home() ? after.homeScorerIds() : after.awayScorerIds();
                    assertEquals(k.takerId(), scorers.get(k.goalIndex()), "the taker is the goal's scorer");
                    if (k.home()) {
                        homeScored++;
                    } else {
                        awayScored++;
                    }
                }
            }
            // (a side that reaches the cap of nine scores no more in the second half: a rout is not compared)
            if (after.homeGoals() < 9) {
                assertEquals(before.homeGoals(), after.homeGoals() - homeScored, "seed " + seed);
            }
            if (after.awayGoals() < 9) {
                assertEquals(before.awayGoals(), after.awayGoals() - awayScored, "seed " + seed);
            }
            assertEquals(before.toss(), after.toss());
            assertEquals(after, engine.play(fixture("m" + seed, AFTER, home, away), stream(seed)), "deterministic");
        }
        double perMatch = (double) kicks / SEEDS;
        assertTrue(perMatch > 0.15 && perMatch < 0.35, "kicks a match " + perMatch);
        assertEquals(EnumSet.allOf(Result.class), results);
    }

    @Test
    void withNobodyNamedTheBestFromTheSpotTakesIt() {
        TeamSheet sheet = MatchEngineContractTests.sheet(HOME);
        Map<Long, Player> squad = TeamSheets.squadById(HOME);
        Long id = sheet.getPlayerId(5);
        Player ace = squad.get(id);
        Float was = ace.getPenaltyKicks();
        try {
            ace.setPenaltyKicks(23f);
            assertEquals(ace, PenaltyKicks.taker(sheet, squad));
            // a man named who is not on the sheet leaves it to the best too
            sheet.setPenaltyTakerId(-99L);
            assertEquals(ace, PenaltyKicks.taker(sheet, squad));
            Long other = sheet.getPlayerId(9);
            sheet.setPenaltyTakerId(other);
            assertEquals(squad.get(other), PenaltyKicks.taker(sheet, squad));
            assertEquals(other, sheet.copy().getPenaltyTakerId(), "the copy keeps the penalty man");
        } finally {
            ace.setPenaltyKicks(was);
        }
        assertNull(PenaltyKicks.taker(new TeamSheet(1L, null, null), squad));
    }

    @Test
    void aBetterTakerAgainstAWorseKeeperScoresMore() {
        assertTrue(PenaltyKicks.scoredShare(18, 8) > PenaltyKicks.scoredShare(10, 10));
        assertTrue(PenaltyKicks.scoredShare(8, 18) < PenaltyKicks.scoredShare(10, 10));
        assertEquals(PenaltyKicks.MAX_SCORED, PenaltyKicks.scoredShare(30, 0), 1e-9);
        assertEquals(PenaltyKicks.MIN_SCORED, PenaltyKicks.scoredShare(0, 30), 1e-9);
    }

    @Test
    void theKicksAreSavedAndReadBack() {
        List<Kick> kicks = List.of(new Kick(12, true, 101L, Result.SCORED, -1), new Kick(70, false, 205L,
                Result.SAVED, -1), new Kick(88, true, 101L, Result.MISSED, -1));
        String saved = PenaltyKicks.encode(kicks);
        assertEquals("12:H:101:SCORED;70:A:205:SAVED;88:H:101:MISSED", saved);
        assertEquals(kicks, PenaltyKicks.decode(saved));
        assertNull(PenaltyKicks.encode(List.of()));
        assertEquals(List.of(), PenaltyKicks.decode(null));
        assertEquals(List.of(new Kick(5, false, 3L, Result.SAVED, -1)),
                PenaltyKicks.decode("rubbish;5:A:3:SAVED;9:H:1:NOPE"));
        // a scored kick takes its goal's minute
        List<Kick> timed = PenaltyKicks.withGoalMinutes(List.of(new Kick(40, true, 101L, Result.SCORED, 1),
                new Kick(30, false, 205L, Result.MISSED, -1)), List.of(10, 33), List.of());
        assertEquals(List.of(new Kick(30, false, 205L, Result.MISSED, -1), new Kick(33, true, 101L, Result.SCORED,
                -1)), timed);
    }

    /** The match keeps its kicks through the simulator's apply, a scored one at its goal's minute. */
    @Test
    void theSimulatorStoresTheKicksOnTheMatch() {
        Match match = new Match();
        match.setHomeGoalMinutes(new java.util.ArrayList<>(List.of(20, 60)));
        match.setAwayGoalMinutes(new java.util.ArrayList<>());
        match.setPenalties(PenaltyKicks.encode(PenaltyKicks.withGoalMinutes(
                List.of(new Kick(77, true, 7L, Result.SCORED, 1)), match.getHomeGoalMinutes(),
                match.getAwayGoalMinutes())));
        assertEquals("60:H:7:SCORED", match.getPenalties());
    }

    @Test
    void theFeedTellsThePenaltyKick() {
        List<MatchVoices.Goal> goals = List.of(new MatchVoices.Goal(10, true, "Ross", -1),
                new MatchVoices.Goal(70, false, "Brady", -1));
        List<MatchFacts.Penalty> penalties = List.of(new MatchFacts.Penalty(10, true, "Ross", Result.SCORED),
                new MatchFacts.Penalty(55, false, "Brady", Result.SAVED),
                new MatchFacts.Penalty(80, true, "Goodall", Result.MISSED));
        MatchVoices.Input in = new MatchVoices.Input("k", "Preston", "Everton", goals, 90, Surface.DRY.ordinal(), 0,
                0, 0, false).withPenalties(penalties);
        for (String name : List.of("BaseBundle_en_uk", "BaseBundle_en_us", "BaseBundle_sp_sp", "BaseBundle_sp_la")) {
            Properties b = bundle(name);
            List<MatchVoices.Line> lines = MatchVoices.lines(in, b::getProperty);
            for (MatchVoices.Line l : lines) {
                assertFalse(l.text().contains("voices_") || l.text().contains("{"), name + ": " + l.text());
            }
            if (name.startsWith("BaseBundle_en")) {
                MatchVoices.Line scored = lines.stream().filter(l -> l.minute() == 10 && l.key()).findFirst()
                        .orElseThrow();
                assertTrue(scored.text().contains("Penalty kick to Preston") && scored.text().contains("Ross"),
                        scored.text());
                assertTrue(lines.stream().anyMatch(l -> l.minute() == 55 && l.key() && l.text().contains("Brady")
                        && l.text().toLowerCase().contains("keeper")), lines.toString());
                assertTrue(lines.stream().anyMatch(l -> l.minute() == 80 && l.key() && l.text().contains("Goodall")),
                        lines.toString());
            }
        }
        // without kicks the feed reads as before
        MatchVoices.Input plain = new MatchVoices.Input("k", "Preston", "Everton", goals, 90, Surface.DRY.ordinal(),
                0, 0, 0, false);
        Properties en = bundle("BaseBundle_en_uk");
        assertEquals(MatchVoices.lines(plain, en::getProperty),
                MatchVoices.lines(plain.withPenalties(List.of()), en::getProperty));
        assertTrue(MatchVoices.lines(plain, en::getProperty).stream().noneMatch(l -> l.text().contains("Penalty")));
    }

    @Test
    void theReportTellsThePenaltyKick() {
        List<MatchFacts.Goal> goals = List.of(new MatchFacts.Goal(10, true, "Ross"),
                new MatchFacts.Goal(70, false, "Brady"));
        MatchFacts facts = new MatchFacts("k", 1891L, "Preston", "Everton", 1, 1, goals, true, Match.LEAGUE_MATCH,
                "Football League", 0, 0, false, false, "Deepdale", 6000, LocalDate.of(1891, 12, 5), null, null);
        List<MatchFacts.Penalty> kicks = List.of(new MatchFacts.Penalty(10, true, "Ross", Result.SCORED));
        String en = MatchReport.write(facts, null, kicks, bundle("BaseBundle_en_uk")::getProperty).getParagraph();
        assertTrue(en.contains("penalty kick") && en.contains("Ross"), en);
        for (String name : List.of("BaseBundle_en_us", "BaseBundle_sp_sp", "BaseBundle_sp_la")) {
            for (Result r : Result.values()) {
                String p = MatchReport.write(facts, null, List.of(new MatchFacts.Penalty(10, true, null, r)),
                        bundle(name)::getProperty).getParagraph();
                assertFalse(p.contains("report_") || p.contains("{"), name + ": " + p);
            }
        }
        // no kicks: the report reads exactly as before
        assertEquals(MatchReport.write(facts, null, bundle("BaseBundle_en_uk")::getProperty).getParagraph(),
                MatchReport.write(facts, null, List.of(), bundle("BaseBundle_en_uk")::getProperty).getParagraph());
    }

    @Test
    void keeperSkillCountsTheKeeper() {
        TeamSheet sheet = MatchEngineContractTests.sheet(AWAY);
        Map<Long, Player> squad = TeamSheets.squadById(AWAY);
        boolean hasKeeper = false;
        for (int s = 0; s < com.rndmodgames.futtoboru.data.TeamShape.SLOTS; s++) {
            hasKeeper |= sheet.position(s) == Position.GOALKEEPER && sheet.getPlayerId(s) != null;
        }
        assertTrue(hasKeeper);
        assertTrue(PenaltyKicks.keeper(sheet, squad) > PenaltyKicks.NO_KEEPER);
        assertEquals(PenaltyKicks.NO_KEEPER, PenaltyKicks.keeper(new TeamSheet(2L, null, null), squad), 1e-9);
    }

    private static Properties bundle(String name) {
        Properties p = new Properties();
        try (InputStream in = PenaltyKicksTests.class.getResourceAsStream("/mods/language/" + name + ".properties")) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return p;
    }
}
