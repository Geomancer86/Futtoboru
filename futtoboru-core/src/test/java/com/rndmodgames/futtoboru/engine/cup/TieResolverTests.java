package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.cup.TieResolver.Decision;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Kind;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Played;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Venue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** C2-10: the unit table of every tie rule of {@link TieResolver}, the legacy path and the dated data. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TieResolverTests {

    private static final RandomSource RNG = RandomSource.seeded(1888L);

    @AfterEach
    void clear() {
        TieRules.testBlocks(null, null);
    }

    /** A match: id, A at home?, A's goals, B's goals. */
    private static Played m(long id, boolean aHome, int a, int b) {
        return new Played(id, aHome, a, b, false);
    }

    private static Played et(long id, boolean aHome, int a, int b) {
        return new Played(id, aHome, a, b, true);
    }

    private static Decision run(TieRules rules, Played... played) {
        return TieResolver.resolve(rules, List.of(played), null, 1965, RNG);
    }

    /** The legacy coin: true when the home side of match {@code id} wins it. */
    private static boolean coin(long id) {
        return RNG.fork(TieResolver.DECIDER_STREAM + id).nextBoolean();
    }

    // ------------------------------------------------------------------------------------- the unit table

    @Test
    void singleMatchWinnerIsDecidedOnTheScore() {
        Decision d = run(TieRules.of(1, Integer.MAX_VALUE, "REPLAY:SWAP"), m(1, true, 2, 1));
        assertEquals(Kind.DECIDED, d.kind);
        assertTrue(d.aWins);
        assertEquals("SCORE", d.how);
        assertFalse(run(TieRules.LEGACY, m(1, true, 0, 3)).aWins);
    }

    @Test
    void twoLegsWaitForTheSecondLegThenGoOnAggregate() {
        TieRules two = TieRules.of(2, Integer.MAX_VALUE, "PLAYOFF_NEUTRAL");
        assertEquals(Kind.NEXT_LEG, run(two, m(1, true, 3, 0)).kind);
        Decision d = run(two, m(1, true, 3, 0), m(2, false, 1, 2)); // 4-2 on aggregate
        assertEquals(Kind.DECIDED, d.kind);
        assertTrue(d.aWins);
        assertEquals("AGGREGATE", d.how);
        assertFalse(run(two, m(1, true, 1, 0), m(2, false, 0, 3)).aWins);
    }

    @Test
    void extraTimeIsPlayedOnceThenItsScoreDecides() {
        TieRules r = TieRules.of(1, Integer.MAX_VALUE, "EXTRA_TIME", "REPLAY:SWAP");
        assertEquals(Kind.EXTRA_TIME, run(r, m(1, true, 1, 1)).kind);
        Decision d = run(r, et(1, true, 1, 2));
        assertEquals(Kind.DECIDED, d.kind);
        assertFalse(d.aWins);
        assertEquals("EXTRA_TIME", d.how);
        Decision still = run(r, et(1, true, 2, 2)); // level after extra time: the next step
        assertEquals(Kind.REPLAY, still.kind);
        assertEquals(Venue.SWAP, still.venue);
    }

    @Test
    void awayGoalsCountOnlyFromTheirSeason() {
        TieRules r = TieRules.of(2, 1965, "AWAY_GOALS", "PLAYOFF_NEUTRAL");
        Played leg1 = m(1, true, 2, 1); // A home 2-1
        Played leg2b = m(2, false, 2, 3); // B home 3-2: aggregate 4-4, A away 2, B away 1
        Decision d = TieResolver.resolve(r, List.of(leg1, leg2b), null, 1965, RNG);
        assertEquals(Kind.DECIDED, d.kind);
        assertTrue(d.aWins);
        assertEquals("AWAY_GOALS", d.how);
        Decision before = TieResolver.resolve(r, List.of(leg1, leg2b), null, 1964, RNG);
        assertEquals(Kind.REPLAY, before.kind, "away goals not yet in force: the play-off");
        assertTrue(before.playoff);
        Decision levelAway = TieResolver.resolve(r, List.of(m(1, true, 1, 1), m(2, false, 1, 1)), null, 1965, RNG);
        // 2-2 on aggregate, one away goal each: the play-off
        assertEquals(Kind.REPLAY, levelAway.kind);
        assertEquals(Venue.NEUTRAL, levelAway.venue);
    }

    @Test
    void awayGoalsNeverApplyToASingleMatch() {
        Decision d = run(TieRules.of(1, 1900, "AWAY_GOALS", "REPLAY:SAME"), m(1, true, 1, 1));
        assertEquals(Kind.REPLAY, d.kind);
        assertEquals(Venue.SAME, d.venue);
    }

    @Test
    void replaysAreCountedNThenTheNextStep() {
        TieRules r = TieRules.of(1, Integer.MAX_VALUE, "REPLAY:SWAP", "REPLAY:NEUTRAL", "COIN_TOSS");
        assertEquals(Venue.SWAP, run(r, m(1, true, 0, 0)).venue);
        assertEquals(Venue.NEUTRAL, run(r, m(1, true, 0, 0), m(2, false, 1, 1)).venue);
        Decision d = run(r, m(1, true, 0, 0), m(2, false, 1, 1), m(3, true, 2, 2));
        assertEquals(Kind.DECIDED, d.kind);
        assertEquals("COIN_TOSS", d.how);
        assertEquals(coin(3), d.aWins, "match 3 had A at home: A wins on the home side's coin");
        Decision won = run(r, m(1, true, 0, 0), m(2, false, 1, 1), m(3, true, 0, 1));
        assertFalse(won.aWins);
        assertEquals("REPLAY", won.how);
    }

    @Test
    void unlimitedReplaysGoOnToTheCapThenLots() {
        TieRules r = TieRules.of(1, Integer.MAX_VALUE, "REPLAY:SWAP", "REPLAY:NEUTRAL*");
        List<Played> tie = new ArrayList<>();
        tie.add(m(1, true, 1, 1));
        tie.add(m(2, false, 0, 0));
        for (int i = 0; i < TieRules.UNLIMITED_REPLAY_CAP - 1; i++) {
            Decision d = TieResolver.resolve(r, tie, null, 1965, RNG);
            assertEquals(Kind.REPLAY, d.kind, "replay " + (i + 2));
            assertEquals(Venue.NEUTRAL, d.venue);
            tie.add(m(3 + i, true, 2, 2));
        }
        Decision d = TieResolver.resolve(r, tie, null, 1965, RNG);
        assertEquals(Kind.DECIDED, d.kind);
        assertEquals("LOTS", d.how);
        assertEquals(TieRules.UNLIMITED_REPLAY_CAP + 1, tie.size());
    }

    @Test
    void neutralPlayOffAfterTwoLegs() {
        TieRules r = TieRules.of(2, Integer.MAX_VALUE, "PLAYOFF_NEUTRAL", "LOTS");
        Decision d = run(r, m(1, true, 1, 0), m(2, false, 0, 1));
        assertEquals(Kind.REPLAY, d.kind);
        assertTrue(d.playoff);
        assertEquals(Venue.NEUTRAL, d.venue);
        assertTrue(run(r, m(1, true, 1, 0), m(2, false, 0, 1), m(3, true, 2, 0)).aWins);
        Decision lots = run(r, m(1, true, 1, 0), m(2, false, 0, 1), m(3, true, 1, 1));
        assertEquals("LOTS", lots.how);
    }

    @Test
    void coinTossAndLotsDrawTheLegacyStream() {
        for (long id = 10; id < 30; id++) {
            Decision home = run(TieRules.of(1, Integer.MAX_VALUE, "COIN_TOSS"), m(id, true, 0, 0));
            assertEquals(coin(id), home.aWins);
            Decision away = run(TieRules.of(1, Integer.MAX_VALUE, "LOTS"), m(id, false, 0, 0));
            assertEquals(!coin(id), away.aWins);
        }
    }

    @Test
    void upperSideStays() {
        TieRules r = TieRules.of(1, Integer.MAX_VALUE, "UPPER_STAYS");
        assertFalse(TieResolver.resolve(r, List.of(m(1, true, 1, 1)), Boolean.FALSE, 1893, RNG).aWins);
        assertTrue(TieResolver.resolve(r, List.of(m(1, true, 1, 1)), Boolean.TRUE, 1893, RNG).aWins);
        assertEquals("UPPER_STAYS", TieResolver.resolve(r, List.of(m(1, true, 1, 1)), null, 1893, RNG).how);
    }

    @Test
    void sharedHasNoWinner() {
        assertEquals(Kind.SHARED, run(TieRules.of(1, Integer.MAX_VALUE, "SHARED"), m(1, true, 2, 2)).kind);
    }

    @Test
    void noStepsLeftGoesToLots() {
        Decision d = run(TieRules.of(1, Integer.MAX_VALUE), m(5, true, 0, 0));
        assertEquals("LOTS", d.how);
        assertEquals(coin(5), d.aWins);
    }

    @Test
    void legacyIsOneSwappedReplayThenTheCoin() {
        Decision first = run(TieRules.LEGACY, m(1, true, 2, 2));
        assertEquals(Kind.REPLAY, first.kind);
        assertEquals(Venue.SWAP, first.venue);
        Decision coin = run(TieRules.LEGACY, m(1, true, 2, 2), m(2, false, 1, 1));
        assertEquals(Kind.DECIDED, coin.kind);
        // the pre-C2-10 code: replay-decider:<replay id>, true = the replay's home side (side B) wins
        assertEquals(!coin(2), coin.aWins);
        assertTrue(TieRules.LEGACY.legacy());
    }

    @Test
    void wordsParseAndUnknownWordsAreSkipped() {
        TieRules r = TieRules.of(1, Integer.MAX_VALUE, "replay:neutral*", "CORNERS", "extra_time", "REPLAY");
        assertEquals("[REPLAY:NEUTRAL*, EXTRA_TIME, REPLAY:SWAP]", r.steps().toString());
        assertNull(TieRules.rule("REPLAY:MOON"));
        assertEquals(Venue.NEUTRAL, TieRules.rule("PLAYOFF_NEUTRAL").venue);
    }

    // ------------------------------------------------------------------------------------- dated data + flag

    @Test
    void datedBlocksAreReadBySeason() {
        TieRules.testBlocks("test-cup", "[{\"from\":\"1888-89\",\"until\":\"1964-65\",\"tie\":[\"REPLAY:SWAP\","
                + "\"REPLAY:NEUTRAL*\"]},{\"from\":\"1965-66\",\"legs\":2,\"awayGoalsFrom\":\"1966-67\","
                + "\"tie\":[\"AWAY_GOALS\",\"PLAYOFF_NEUTRAL\"]}]");
        TieRules early = TieRules.at(LocalDate.of(1890, 1, 18), "test-cup");
        assertEquals(1, early.legs());
        assertEquals("[REPLAY:SWAP, REPLAY:NEUTRAL*]", early.steps().toString());
        assertFalse(early.legacy());
        TieRules late = TieRules.at(LocalDate.of(1965, 11, 3), "test-cup");
        assertEquals(2, late.legs());
        assertEquals(1966, late.awayGoalsFrom());
        assertNull(TieRules.at(LocalDate.of(1890, 1, 18), "no-such-cup"));
    }

    @Test
    void theSaveFlagKeepsLegacyWhateverTheData() {
        TieRules.testBlocks("test-cup", "[{\"from\":\"1888-89\",\"tie\":[\"REPLAY:SWAP\",\"REPLAY:NEUTRAL*\"]}]");
        LocalDate day = LocalDate.of(1890, 1, 18);
        SaveGame old = new SaveGame();
        assertTrue(TieRules.legacySave(old), "an older save (no flag) is legacy");
        assertSame(TieRules.LEGACY, TieRules.at(old, day, "test-cup"));
        old.setTieRules(TieRules.LEGACY_FLAG);
        assertSame(TieRules.LEGACY, TieRules.at(old, day, "test-cup"));
        SaveGame fresh = new SaveGame();
        fresh.setTieRules(TieRules.DATED);
        assertFalse(TieRules.at(fresh, day, "test-cup").legacy());
        assertSame(TieRules.LEGACY, TieRules.at(fresh, day, "football-association-challenge-cup-no-block"),
                "a competition without a block keeps the legacy path");
    }
}
