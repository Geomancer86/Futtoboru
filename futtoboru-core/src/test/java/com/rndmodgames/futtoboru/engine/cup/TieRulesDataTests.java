package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;

import com.rndmodgames.futtoboru.engine.cup.TieResolver.Decision;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Kind;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Played;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Step;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Venue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-11: the dated {@code ties} blocks of the shipped FA Cup and Scottish Cup (core) and of the staged League Cup and
 * European cups ({@code docs/data/staging/competitions.json}), read through {@link TieRules} and settled by
 * {@link TieResolver}.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TieRulesDataTests {

    private static final RandomSource RNG = RandomSource.seeded(1888L);

    private static String faCup;
    private static String scottishCup;
    private static String leagueCup;
    private static String cupWinnersCup;
    private static String europeanCup;

    @BeforeAll
    static void readData() throws IOException {
        GameData data = GameData.loadDefault();
        for (String e : data.getReport().getErrors()) {
            assertFalse(e.contains("ties"), "the GameData spec refuses a ties block: " + e);
        }
        faCup = ties(data.get(GameData.COMPETITION, "fa-cup"));
        scottishCup = ties(data.get(GameData.COMPETITION, "scottish-cup"));
        leagueCup = ties(data.get(GameData.COMPETITION, "football-league-cup")); // C2-18a: moved into core
        Path staging = Path.of("..", "docs", "data", "staging", "competitions.json");
        JsonValue staged = new JsonReader().parse(Files.readString(staging, StandardCharsets.UTF_8));
        for (JsonValue r = staged.child; r != null; r = r.next) {
            String id = r.getString("id", "");
            String json = r.get("ties") != null ? r.get("ties").toJson(OutputType.json) : null;
            if ("european-cup-winners-cup".equals(id)) {
                cupWinnersCup = json;
            } else if ("european-cup".equals(id)) {
                europeanCup = json;
            }
        }
    }

    private static String ties(DataRecord rec) {
        assertNotNull(rec, "competition record loaded");
        JsonValue t = rec.raw("ties");
        assertNotNull(t, rec.id() + " keeps its ties blocks through the GameData spec");
        return t.toJson(OutputType.json);
    }

    @AfterEach
    void clear() {
        TieRules.testBlocks(null, null);
    }

    private static Played m(long id, boolean aHome, int a, int b) {
        return new Played(id, aHome, a, b, false);
    }

    private static Played et(long id, boolean aHome, int a, int b) {
        return new Played(id, aHome, a, b, true);
    }

    private static Decision run(TieRules rules, int season, Played... played) {
        return TieResolver.resolve(rules, List.of(played), null, season, RNG);
    }

    // ------------------------------------------------------------------------------------------- League Cup

    @Test
    void leagueCup1965SemiFinalIsTwoLeggedAndGoesOnAggregate() {
        assertNotNull(leagueCup, "the League Cup is staged with ties blocks");
        TieRules.testBlocks("football-league-cup", leagueCup);
        TieRules semi = TieRules.at(LocalDate.of(1966, 1, 19), "football-league-cup", "SF");
        assertEquals(2, semi.legs());
        assertEquals(Kind.NEXT_LEG, run(semi, 1965, m(1, true, 2, 1)).kind);
        Decision d = run(semi, 1965, m(1, true, 2, 1), m(2, false, 1, 1)); // 3-2 on aggregate
        assertEquals(Kind.DECIDED, d.kind);
        assertTrue(d.aWins);
        assertEquals("AGGREGATE", d.how);
        Decision level = run(semi, 1965, m(1, true, 2, 1), m(2, false, 1, 2)); // 3-3: no away goals in 1965
        assertEquals(Kind.REPLAY, level.kind);
        assertEquals(Venue.NEUTRAL, level.venue);
    }

    @Test
    void leagueCup1965FinalIsTwoLeggedThenOneMatchFrom1967() {
        TieRules.testBlocks("football-league-cup", leagueCup);
        TieRules final66 = TieRules.at(LocalDate.of(1966, 3, 9), "football-league-cup", "F");
        assertEquals(2, final66.legs());
        // 1966: West Ham 2-1 West Bromwich, West Bromwich 4-1 West Ham: 5-3 to West Bromwich (side B)
        Decision d = run(final66, 1965, m(1, true, 2, 1), m(2, false, 1, 4));
        assertFalse(d.aWins);
        assertEquals("AGGREGATE", d.how);
        assertEquals(1, TieRules.at(LocalDate.of(1967, 3, 4), "football-league-cup", "F").legs());
        TieRules early = TieRules.at(LocalDate.of(1965, 9, 22), "football-league-cup", "2");
        assertEquals(1, early.legs());
        assertEquals("[REPLAY:SWAP, EXTRA_TIME, REPLAY:NEUTRAL*]", early.steps().toString());
        assertNull(TieRules.at(LocalDate.of(1959, 10, 1), "football-league-cup", "2"), "no League Cup before 1960");
    }

    // ---------------------------------------------------------------------------------------------- FA Cup

    @Test
    void faCup1965ReplaysAtTheOtherGroundThenExtraTimeThenNeutralReplays() {
        TieRules.testBlocks("fa-cup", faCup);
        TieRules r = TieRules.at(LocalDate.of(1965, 1, 9), "fa-cup", "3");
        assertEquals(1, r.legs());
        assertFalse(r.legacy());
        Decision first = run(r, 1964, m(1, true, 1, 1));
        assertEquals(Kind.REPLAY, first.kind);
        assertEquals(Venue.SWAP, first.venue);
        assertEquals(Kind.EXTRA_TIME, run(r, 1964, m(1, true, 1, 1), m(2, false, 0, 0)).kind);
        Decision second = run(r, 1964, m(1, true, 1, 1), et(2, false, 2, 2));
        assertEquals(Kind.REPLAY, second.kind);
        assertEquals(Venue.NEUTRAL, second.venue);
        Decision won = run(r, 1964, m(1, true, 1, 1), et(2, false, 2, 2), m(3, true, 0, 1));
        assertEquals(Kind.DECIDED, won.kind);
        assertFalse(won.aWins);
        assertEquals("REPLAY", won.how);
        assertEquals(Step.REPLAY, TieRules.at(LocalDate.of(1965, 4, 3), "fa-cup", "SF").steps().get(0).step);
    }

    @Test
    void faCupBefore1927HasNoBlockSoTheLegacyPathStays() {
        TieRules.testBlocks("fa-cup", faCup);
        assertNull(TieRules.at(LocalDate.of(1889, 2, 2), "fa-cup", "1"));
        assertNull(TieRules.at(LocalDate.of(1927, 3, 5), "fa-cup", "F")); // 1926-27
        assertSame(TieRules.LEGACY, TieRules.at(null, LocalDate.of(1965, 1, 9), "fa-cup", "3"), "legacy save");
    }

    @Test
    void faCup1945TwoLegsUpToTheQuarterFinalsAndPenaltiesFrom1991() {
        TieRules.testBlocks("fa-cup", faCup);
        assertEquals(2, TieRules.at(LocalDate.of(1946, 1, 5), "fa-cup", "3").legs());
        assertEquals(2, TieRules.at(LocalDate.of(1946, 3, 2), "fa-cup", "QF").legs());
        assertEquals(1, TieRules.at(LocalDate.of(1946, 3, 23), "fa-cup", "SF").legs());
        assertEquals(1, TieRules.at(LocalDate.of(1947, 1, 11), "fa-cup", "3").legs());
        TieRules r = TieRules.at(LocalDate.of(1992, 1, 4), "fa-cup", "3");
        assertEquals(Step.PENALTIES, r.steps().get(r.steps().size() - 1).step);
        Decision d = run(r, 1991, m(1, true, 0, 0), et(2, false, 1, 1));
        assertEquals(Kind.DECIDED, d.kind);
        assertEquals("PENALTIES", d.how);
    }

    @Test
    void scottishCupBlocksStartAfterTheParityWindow() {
        TieRules.testBlocks("scottish-cup", scottishCup);
        assertNull(TieRules.at(LocalDate.of(1891, 1, 10), "scottish-cup", "1"));
        assertEquals("[REPLAY:SWAP, EXTRA_TIME, REPLAY:NEUTRAL*]",
                TieRules.at(LocalDate.of(1966, 2, 5), "scottish-cup", "2").steps().toString());
    }

    // ------------------------------------------------------------------------------------------ away goals

    @Test
    void awayGoalsCountOnlyFromTheirDatedStart() {
        assertNotNull(cupWinnersCup);
        TieRules.testBlocks("european-cup-winners-cup", cupWinnersCup);
        // A lose 0-1 at home and win 2-1 away: 2-2 on aggregate, A two away goals to B's one
        Played[] tie = { m(1, true, 0, 1), m(2, false, 2, 1) };
        TieRules before = TieRules.at(LocalDate.of(1964, 10, 7), "european-cup-winners-cup", "1");
        Decision d64 = run(before, 1964, tie);
        assertEquals(Kind.REPLAY, d64.kind, "no away goals in 1964-65: the play-off");
        assertTrue(d64.playoff);
        TieRules after = TieRules.at(LocalDate.of(1965, 10, 6), "european-cup-winners-cup", "1");
        Decision d65 = run(after, 1965, tie);
        assertEquals(Kind.DECIDED, d65.kind);
        assertTrue(d65.aWins);
        assertEquals("AWAY_GOALS", d65.how);

        TieRules.testBlocks("european-cup", europeanCup);
        TieRules ec66 = TieRules.at(LocalDate.of(1966, 9, 21), "european-cup", "1");
        assertEquals(Kind.REPLAY, run(ec66, 1966, tie).kind, "the European Cup has no away goals before 1967-68");
        TieRules ec67 = TieRules.at(LocalDate.of(1967, 9, 20), "european-cup", "1");
        assertEquals("AWAY_GOALS", run(ec67, 1967, tie).how);
        assertEquals(1, TieRules.at(LocalDate.of(1968, 5, 29), "european-cup", "F").legs());
    }

    // ------------------------------------------------------------------------------------------ round tokens

    @Test
    void roundTokensAndRanges() {
        assertEquals("F", TieRules.roundToken(6, 6));
        assertEquals("SF", TieRules.roundToken(5, 6));
        assertEquals("QF", TieRules.roundToken(4, 6));
        assertEquals("3", TieRules.roundToken(3, 6));
        assertTrue(TieRules.roundIn("3", "1-QF"));
        assertTrue(TieRules.roundIn("QF", "1-QF"));
        assertFalse(TieRules.roundIn("SF", "1-QF"));
        assertTrue(TieRules.roundIn("F", "SF-F"));
        assertTrue(TieRules.roundIn("SF", "SF"));
        assertFalse(TieRules.roundIn(null, "SF"));
        assertFalse(TieRules.roundIn("Q2", "1-QF"));
    }
}
