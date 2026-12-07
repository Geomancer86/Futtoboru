package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.cup.TieState.Phase;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * POL-11: the one model of a tie's state (legs played, aggregate, how it was decided) and its words: a first leg only,
 * an aggregate win, a level aggregate settled by each method the data uses, a single-leg tie unchanged, and a cup played
 * through the engine reading back the same.
 */
class TieStateTests extends BaseTest {

    private static final long A = 1L;
    private static final long B = 2L;
    private static final RandomSource RNG = RandomSource.seeded(1965L);

    @AfterEach
    void clear() {
        TieRules.testBlocks(null, null);
    }

    private static String name(Long id) {
        return id == null ? "?" : id == A ? "Arsenal" : "Chelsea";
    }

    /** A cup match of the tie: the home side, its goals, the away goals; null goals = not played. */
    private static Match m(long id, long home, Integer hg, Integer ag, boolean extra) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.CUP_MATCH);
        m.setHomeClubId(home);
        m.setAwayClubId(home == A ? B : A);
        m.setCompetitionEditionId(1L);
        m.setRound(1);
        m.setBracketPath(id == 10 ? "R1M1" : "R1M1L2");
        if (hg != null) {
            m.setHomeGoals(hg);
            m.setAwayGoals(ag);
            m.setIsPlayed(true);
        }
        m.setExtraTime(extra);
        return m;
    }

    private static TieState state(TieRules rules, int season, Match... chain) {
        return TieState.of(rules, List.of(chain), season, RNG);
    }

    private static String line(TieState s) {
        return TieText.line(s, TieStateTests::name);
    }

    // ------------------------------------------------------------------------------------- two legs

    @Test
    void aFirstLegOnlyShowsTheLegAndTheAggregate() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "COIN_TOSS");
        TieState s = state(rules, 1965, m(10, A, 2, 1, false), m(11, B, null, null, false));
        assertEquals(Phase.FIRST_LEG_PLAYED, s.phase());
        assertTrue(s.twoLegged());
        assertEquals(1, s.legsPlayed().size());
        assertEquals(2, s.aggregateA());
        assertEquals(1, s.aggregateB());
        assertNull(s.how());
        assertNull(s.winnerId());
        assertEquals("First leg: Arsenal 2-1 Chelsea; aggregate 2-1.", line(s));
    }

    @Test
    void nothingPlayedYetOfATwoLeggedTieSaysSo() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "COIN_TOSS");
        TieState s = state(rules, 1965, m(10, A, null, null, false));
        assertEquals(Phase.NOT_STARTED, s.phase());
        assertTrue(line(s).startsWith("First leg of a two-legged tie"));
    }

    @Test
    void anAggregateWinGoesThroughOnTheAggregate() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "COIN_TOSS");
        TieState s = state(rules, 1965, m(10, A, 2, 1, false), m(11, B, 1, 1, false));
        assertEquals(Phase.DECIDED, s.phase());
        assertEquals("AGGREGATE", s.how());
        assertEquals(A, s.winnerId());
        assertEquals(3, s.aggregateA());
        assertEquals(2, s.aggregateB());
        assertFalse(s.levelOnAggregate());
        assertEquals("Aggregate: Arsenal 3-2 Chelsea; Arsenal go through.", line(s));
    }

    @Test
    void levelOnAggregateIsSettledOnAwayGoalsFromTheirSeason() {
        TieRules rules = TieRules.of(2, 1965, "AWAY_GOALS", "COIN_TOSS");
        // 2-1 then 1-0 to Chelsea at home: 2-2 on aggregate, Chelsea scored one away, Arsenal none
        TieState s = state(rules, 1965, m(10, A, 2, 1, false), m(11, B, 1, 0, false));
        assertEquals("AWAY_GOALS", s.how());
        assertEquals(B, s.winnerId());
        assertTrue(s.levelOnAggregate());
        assertEquals(0, s.awayGoalsA());
        assertEquals(1, s.awayGoalsB());
        assertEquals("Level on aggregate (2-2): Chelsea go through on away goals (0-1).", line(s));
        // the same legs before the rule's season: no away goals, the next step settles it
        TieState before = state(rules, 1964, m(10, A, 2, 1, false), m(11, B, 1, 0, false));
        assertEquals("COIN_TOSS", before.how());
        assertFalse(before.awayGoalsApply());
        assertFalse(line(state(rules, 1964, m(10, A, 2, 1, false), m(11, B, null, null, false)))
                .contains("Away goals count"));
        assertTrue(line(state(rules, 1965, m(10, A, 2, 1, false), m(11, B, null, null, false)))
                .endsWith("Away goals count if the aggregate is level."));
    }

    @Test
    void levelOnAggregateIsSettledByEachTiebreakTheDataUses() {
        String[][] methods = { { "COIN_TOSS", "won on the toss of a coin" }, { "LOTS", "won by drawing lots" },
                { "PENALTIES", "won on penalties" } };
        for (String[] method : methods) {
            TieRules rules = TieRules.of(2, Integer.MAX_VALUE, method[0]);
            TieState s = state(rules, 1991, m(10, A, 1, 1, false), m(11, B, 0, 0, false));
            assertEquals(method[0], s.how());
            assertNotNull(s.winnerId(), method[0]);
            assertTrue(s.winnerId() == A || s.winnerId() == B);
            assertEquals("Level on aggregate (1-1): " + name(s.winnerId()) + " " + method[1] + ".", line(s), method[0]);
        }
    }

    @Test
    void levelOnAggregateIsSettledInExtraTime() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "EXTRA_TIME", "PENALTIES");
        // 1-1, then 0-1 (Chelsea at home, goals after extra time included): 2-1 to Arsenal
        TieState s = state(rules, 1991, m(10, A, 1, 1, false), m(11, B, 0, 1, true));
        assertEquals("EXTRA_TIME", s.how());
        assertEquals(A, s.winnerId());
        assertEquals("Level on aggregate after the two legs: Arsenal won in extra time (2-1).", line(s));
    }

    @Test
    void levelOnAggregateGoesToAPlayOffThenItsWinner() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "PLAYOFF_NEUTRAL", "COIN_TOSS");
        TieState open = state(rules, 1965, m(10, A, 0, 0, false), m(11, B, 0, 0, false));
        assertEquals(Phase.OPEN, open.phase());
        assertEquals("Level on aggregate (0-0): not yet settled.", line(open));
        Match playoff = m(12, A, 0, 2, false);
        playoff.setBracketPath("R1M1R");
        TieState done = state(rules, 1965, m(10, A, 0, 0, false), m(11, B, 0, 0, false), playoff);
        assertEquals("REPLAY", done.how());
        assertEquals(B, done.winnerId());
        assertEquals(0, done.aggregateA(), "the aggregate stays the two legs'");
        assertEquals("Level on aggregate (0-0): Chelsea won the play-off.", line(done));
    }

    // ------------------------------------------------------------------------------------- single leg

    @Test
    void aSingleLegTieIsUnchanged() {
        TieRules rules = TieRules.of(1, Integer.MAX_VALUE, "REPLAY:SWAP", "COIN_TOSS");
        TieState won = state(rules, 1888, m(10, A, 2, 1, false));
        assertFalse(won.twoLegged());
        assertEquals("SCORE", won.how());
        assertEquals(A, won.winnerId());
        assertNull(line(won), "a plain win adds no line");
        assertNull(line(state(rules, 1888, m(10, A, null, null, false))), "nor does a match to come");
        TieState drawn = state(rules, 1888, m(10, A, 1, 1, false), m(11, B, null, null, false));
        assertEquals(Phase.OPEN, drawn.phase());
        assertNull(line(drawn), "a drawn match waiting for its replay adds none");
        Match replay = m(11, B, 0, 1, false);
        replay.setBracketPath("R1M1R");
        TieState replayed = state(rules, 1888, m(10, A, 1, 1, false), replay);
        assertEquals("REPLAY", replayed.how());
        assertNull(line(replayed), "a replay won on the score adds none");
    }

    @Test
    void aSingleLegTieSettledBeyondTheScoreIsShownAsSuch() {
        TieState extra = state(TieRules.of(1, Integer.MAX_VALUE, "EXTRA_TIME", "PENALTIES"), 1999,
                m(10, A, 2, 1, true));
        assertEquals("Level after ninety minutes: Arsenal won in extra time.", line(extra));
        TieState coin = state(TieRules.of(1, Integer.MAX_VALUE, "REPLAY:SWAP", "COIN_TOSS"), 1888,
                m(10, A, 1, 1, false), m(11, B, 1, 1, false));
        assertEquals("COIN_TOSS", coin.how());
        assertEquals("Level: " + name(coin.winnerId()) + " won on the toss of a coin.", line(coin));
        TieState kicks = state(TieRules.of(1, Integer.MAX_VALUE, "EXTRA_TIME", "PENALTIES"), 1999,
                m(10, B, 1, 1, true));
        assertEquals("PENALTIES", kicks.how());
        assertTrue(line(kicks).endsWith("won on penalties."));
    }

    // ------------------------------------------------------------------------------------- through the engine

    @Test
    void aCupPlayedThroughTheEngineReadsBackTheSame() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        world.game.setTieRules(TieRules.DATED);
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        cup.competition.setDataId("test-tie-cup");
        TieRules.testBlocks("test-tie-cup", "[{\"from\":\"1888-89\",\"legs\":2,\"awayGoalsFrom\":\"1888-89\","
                + "\"tie\":[\"AWAY_GOALS\",\"PLAYOFF_NEUTRAL\"]}]");
        Match sf1 = cup.byPath("R1M1");
        TieState before = TieState.of(world.game, sf1, null, RNG);
        assertEquals(Phase.NOT_STARTED, before.phase());
        assertTrue(before.awayGoalsApply());

        EngineTestWorld.score(sf1, 1, 0);
        recorder.record(sf1);
        Match leg2 = null;
        List<Match> all = new ArrayList<>(TieState.editionMatches(world.game, cup.edition.getId()));
        for (Match x : all) {
            if ("R1M1L2".equals(x.getBracketPath())) {
                leg2 = x;
            }
        }
        assertNotNull(leg2, "the second leg is scheduled");
        TieState one = TieState.of(world.game, leg2, null, RNG);
        assertEquals(Phase.FIRST_LEG_PLAYED, one.phase());
        assertEquals(sf1.getHomeClubId(), one.sideA());
        assertEquals(1, one.aggregateA());

        EngineTestWorld.score(leg2, 1, 1);
        recorder.record(leg2);
        TieState two = TieState.of(world.game, leg2, null, RNG);
        assertEquals(Phase.DECIDED, two.phase());
        assertEquals("AGGREGATE", two.how());
        assertEquals(sf1.getHomeClubId(), two.winnerId());
        assertEquals(2, two.aggregateA());
        assertEquals(1, two.aggregateB());
    }

    @Test
    void aRuleDoesNotShowBeforeItsDate() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        world.game.setTieRules(TieRules.DATED);
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        cup.competition.setDataId("test-tie-cup");
        TieRules.testBlocks("test-tie-cup", "[{\"from\":\"1888-89\",\"legs\":2,\"awayGoalsFrom\":\"1965-66\","
                + "\"tie\":[\"AWAY_GOALS\",\"COIN_TOSS\"]}]");
        TieState s = TieState.of(world.game, cup.byPath("R1M1"), null, RNG);
        assertTrue(s.twoLegged());
        assertFalse(s.awayGoalsApply(), "away goals count only from 1965-66");
    }
}
