package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** E-23: the seeded toss: winner chooses ends, the loser kicks off, ends change at the break. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TossTest {

    private static EcsMatchEngine.Live live(long seed) {
        return new EcsMatchEngine().start(
                new EcsMatchInput("toss", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 45,
                        EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, 4200),
                RandomSource.seeded(seed).fork("match:toss"));
    }

    @Test
    void deterministicPerSeedAndBothOutcomesOccur() {
        Set<Team> winners = EnumSet.noneOf(Team.class);
        Set<PitchEnd> ends = EnumSet.noneOf(PitchEnd.class);
        for (long seed = 1; seed <= 40; seed++) {
            EcsMatchEngine.Live a = live(seed);
            EcsMatchEngine.Live b = live(seed);
            assertEquals(a.tossWinner(), b.tossWinner());
            assertEquals(a.tossWinnerDefends(), b.tossWinnerDefends());
            winners.add(a.tossWinner());
            ends.add(a.tossWinnerDefends());
        }
        assertEquals(2, winners.size(), "both sides win the toss over seeds");
        assertEquals(2, ends.size(), "both ends are chosen over seeds");
    }

    @Test
    void loserKicksOffAndWinnerHasHisEnd() {
        for (long seed = 1; seed <= 12; seed++) {
            EcsMatchEngine.Live l = live(seed);
            Team winner = l.tossWinner();
            assertEquals(winner.other(), l.kickingOff());
            assertEquals(l.tossWinnerDefends(), l.firstHalfEnds().endDefendedBy(winner));
            assertNotEquals(l.firstHalfEnds().endDefendedBy(winner),
                    l.firstHalfEnds().changed().endDefendedBy(winner));
        }
    }

    @Test
    void secondHalfKickOffIsTheTossWinners() {
        EcsMatchEngine.Live l = live(7);
        while (!l.finished()) {
            l.tick();
        }
        MatchEvent second = null;
        for (MatchEvent e : l.events().of(MatchEventType.KICK_OFF)) {
            if (e.minute() > 45 && second == null) {
                second = e;
            }
        }
        assertNotNull(second);
        assertEquals(l.tossWinner(), second.side());
    }

    // ---- ECS-WIND: the game's toss (MATCH-04) and the wind --------------------------------------------------------

    private static EcsMatchInput input(int halfMinutes) {
        return new EcsMatchInput("wind", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, halfMinutes,
                EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, 4200);
    }

    private static EcsMatchEngine.Live live(long seed, EcsMatchInput in) {
        return new EcsMatchEngine().start(in, RandomSource.seeded(seed).fork("match:wind"));
    }

    private static final EcsMatchInput.Wind STRONG = new EcsMatchInput.Wind(9.4, false);

    @Test
    void theGamesTossNamesTheWinnerAndHeKeepsHisEnd() {
        for (long seed = 1; seed <= 12; seed++) {
            for (Team winner : Team.values()) {
                EcsMatchEngine.Live l = live(seed, input(45).withWind(EcsMatchInput.Wind.CALM,
                        new EcsMatchInput.Toss(winner, EcsMatchInput.Toss.Choice.OTHER)));
                assertEquals(winner, l.tossWinner());
                assertEquals(winner.other(), l.kickingOff());
                assertEquals(l.tossWinnerDefends(), l.firstHalfEnds().endDefendedBy(winner));
                assertEquals(0.0, l.windX(), 0.0, "a still day");
                assertEquals(0.0, l.windY(), 0.0);
                assertEquals(winner, l.events().get(0).side(), "the feed's toss line names the game's winner");
            }
        }
    }

    @Test
    void theWindBlowsTowardTheEndTheWinnerChoseToHaveItAt() {
        for (long seed = 1; seed <= 12; seed++) {
            EcsMatchEngine.Live first = live(seed, input(45).withWind(STRONG,
                    new EcsMatchInput.Toss(Team.HOME, EcsMatchInput.Toss.Choice.WIND_FIRST)));
            PitchEnd attacksFirst = first.firstHalfEnds().endDefendedBy(Team.HOME).opposite();
            assertEquals(attacksFirst.sign(), Math.signum(first.windX()), 0.0, "wind at the winner's back");
            assertEquals(0.0, first.windY(), 0.0);
            assertTrue(Math.abs(first.windX()) > 1, "a strong wind is felt: " + first.windX());

            EcsMatchEngine.Live later = live(seed, input(45).withWind(STRONG,
                    new EcsMatchInput.Toss(Team.AWAY, EcsMatchInput.Toss.Choice.WIND_LATER)));
            PitchEnd defends = later.firstHalfEnds().endDefendedBy(Team.AWAY);
            assertEquals(defends.sign(), Math.signum(later.windX()), 0.0, "the winner faces it first");

            EcsMatchEngine.Live across = live(seed, input(45).withWind(new EcsMatchInput.Wind(9.4, true),
                    new EcsMatchInput.Toss(Team.AWAY, EcsMatchInput.Toss.Choice.OTHER)));
            assertEquals(0.0, across.windX(), 0.0);
            assertTrue(Math.abs(across.windY()) > 1, "across the ground: " + across.windY());
        }
    }

    @Test
    void windyMatchesAreDeterministicAndAStillDayIsTheOldMatch() {
        EcsMatchInput still = input(2);
        EcsMatchInput windy = input(2).withWind(new EcsMatchInput.Wind(18.9, false),
                new EcsMatchInput.Toss(Team.HOME, EcsMatchInput.Toss.Choice.WIND_FIRST));
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult a = engine.play(still, RandomSource.seeded(3).fork("match:wind"));
        EcsMatchResult b = engine.play(still.withWind(EcsMatchInput.Wind.CALM, null),
                RandomSource.seeded(3).fork("match:wind"));
        assertEquals(a.finalStateHash(), b.finalStateHash(), "a still day without a drawn toss is the old match");
        EcsMatchResult w1 = engine.play(windy, RandomSource.seeded(3).fork("match:wind"));
        EcsMatchResult w2 = engine.play(windy, RandomSource.seeded(3).fork("match:wind"));
        assertEquals(w1, w2, "same seed, same windy match");
        assertNotEquals(a.finalStateHash(), w1.finalStateHash(), "a gale changes the match");
    }

    @Test
    void tossIsLoggedFirst() {
        EcsMatchEngine.Live l = live(5);
        MatchEvent t = l.events().get(0);
        assertEquals(MatchEventType.TOSS, t.type());
        assertEquals(l.tossWinner(), t.side());
        assertEquals(l.tossWinnerDefends().ordinal(), t.data());
        assertEquals(1, l.events().count(MatchEventType.TOSS));
    }
}
