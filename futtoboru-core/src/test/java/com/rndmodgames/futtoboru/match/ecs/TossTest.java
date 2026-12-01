package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** E-23: the seeded toss: winner chooses ends, the loser kicks off, ends change at the break. */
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
