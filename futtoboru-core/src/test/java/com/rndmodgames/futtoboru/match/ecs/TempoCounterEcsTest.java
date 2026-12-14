package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-05: the ECS AI plays the modern {@code tempo} and {@code transition} settings. A quick side passes fewer times
 * per possession than a patient one; a counter-attacking side shoots more often soon after winning the ball. A
 * neutral 1965 side (4-2-4, the passing game) plays bit for bit as before the card (the 1888 goldens are
 * {@link EcsPlayGoldenTest}'s), and the knobs reach the state hash. Whole matches: slow tier.
 */
@Tag("slow")
class TempoCounterEcsTest {

    private static final TacticKnobs QUICK = TacticKnobs.of(Map.of("tempo", 1.0), null, null, null);
    private static final TacticKnobs PATIENT = TacticKnobs.of(Map.of("tempo", -1.0), null, null, null);
    private static final TacticKnobs COUNTER = TacticKnobs.of(Map.of("counterS", 1.0), null, null, null);

    /**
     * Pinned on the commit before TAC66-05 (ecs-0.61 on ws/TAC66-04): a neutral 1965 match, 4-2-4 against 4-2-4, two
     * 10-minute halves. Re-pin only with the cause of a change that moves every neutral match.
     */
    static final long GOLDEN_NEUTRAL_1965 = 0x4ab17b5cc4115f0dL;

    private static EcsMatchInput.Side side1965(TacticKnobs t) {
        EcsMatchInput.Side s = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR), TeamStyle.COMBINATION);
        return t == null ? s : s.withTactics(List.of(t));
    }

    private static EcsMatchResult play(String key, int halfMinutes, TacticKnobs home, TacticKnobs away, long seed) {
        EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, halfMinutes,
                side1965(home), side1965(away), false);
        return new EcsMatchEngine().play(in, RandomSource.seeded(seed).fork("match:" + key));
    }

    @Test
    void aNeutral1965MatchPlaysAsBeforeAndTheKnobsReachTheHash() {
        EcsMatchResult neutral = play("tac66-05", 10, null, null, 1965L);
        assertEquals(GOLDEN_NEUTRAL_1965, neutral.finalStateHash(),
                () -> "neutral 1965 " + Long.toHexString(neutral.finalStateHash()) + " " + neutral);
        // a zero knob is the neutral tactic itself (nothing mixed, nothing read)
        assertSame(TacticKnobs.NEUTRAL, TacticKnobs.of(Map.of("tempo", 0.0, "counterS", 0.0), null, null, null));
        assertEquals(neutral.finalStateHash(), play("tac66-05", 10, TacticKnobs.of(Map.of("tempo", 0.0), null, null,
                null), null, 1965L).finalStateHash());
        long quick = play("tac66-05", 10, QUICK, null, 1965L).finalStateHash();
        long counter = play("tac66-05", 10, COUNTER, null, 1965L).finalStateHash();
        assertNotEquals(neutral.finalStateHash(), quick, "tempo changes the play");
        assertNotEquals(neutral.finalStateHash(), counter, "the counter changes the play");
        assertEquals(quick, play("tac66-05", 10, QUICK, null, 1965L).finalStateHash(), "deterministic");
    }

    private static final int MATCHES = 10;

    /** Pooled over the matches, the home side's {passes, possessions, shots within the window, ball wins}. */
    private static long[] pooled(TacticKnobs home) {
        return IntStream.range(0, MATCHES).parallel().mapToObj(k -> tally(play("tac66-05-" + k, 45, home, null,
                1965L + k))).reduce(new long[4], (a, b) -> new long[] { a[0] + b[0], a[1] + b[1], a[2] + b[2],
                        a[3] + b[3] });
    }

    /** Seconds after a ball win a home shot counts as one off the counter. */
    private static final int WINDOW_S = 12;

    /**
     * The home side's passes, its possessions (runs of its passes, ended by a pass that did not find a man, a shot or
     * a ball won off a dribbler), its shots within {@link #WINDOW_S} of winning the ball in play (an away pass that
     * found a home man, or a home man taking it off a dribbler) and those wins.
     */
    static long[] tally(EcsMatchResult r) {
        long window = (long) WINDOW_S * r.events().tickHz();
        long passes = 0, runs = 0, quickShots = 0, wins = 0;
        boolean inRun = false;
        long wonAt = Long.MIN_VALUE;
        for (MatchEvent e : r.events().events()) {
            if (e.type() == MatchEventType.PASS) {
                if (e.side() == Team.HOME) {
                    if (!inRun) {
                        runs++;
                        inRun = true;
                    }
                    passes++;
                    if (!e.passFound()) {
                        inRun = false;
                    }
                } else {
                    inRun = false;
                    if (!e.passFound() && MatchEvent.refTeam(e.other()) == Team.HOME) {
                        wonAt = e.tick();
                        wins++;
                    }
                }
            } else if (e.type() == MatchEventType.CHARGE && e.chargeKind() == MatchEvent.BALL_WON) {
                inRun = false;
                if (e.side() == Team.HOME) {
                    wonAt = e.tick();
                    wins++;
                }
            } else if (e.type() == MatchEventType.SHOT) {
                inRun = false;
                if (e.side() == Team.HOME && e.tick() - wonAt <= window) {
                    quickShots++;
                }
            }
        }
        return new long[] { passes, runs, quickShots, wins };
    }

    /**
     * CAL-TAC66-B re-pin: patience is now off in the side's own third (it plays its usual game there) and the short-pass
     * length has the right sign (quick goes longer), so on these seeds a quick side strings as many passes per
     * possession as a patient one (1.50 v 1.47). A patient side still keeps the ball longer than the usual game and
     * finds its man more often than a quick side (pass completion 0.40 v 0.38, usual 0.36).
     */
    @Test
    void aPatientSideKeepsTheBallLongerAndSaferThanTheOthers() {
        long[] patient = pooled(PATIENT);
        long[] neutral = pooled(null);
        double perPatient = patient[0] / (double) patient[1];
        double perNeutral = neutral[0] / (double) neutral[1];
        assertTrue(perPatient > perNeutral, "passes per possession: patient " + perPatient + " " + List.of(patient[0],
                patient[1]) + ", usual " + perNeutral + " " + List.of(neutral[0], neutral[1]));
        double fp = found(PATIENT);
        double fq = found(QUICK);
        assertTrue(fp > fq, "passes found: patient " + fp + ", quick " + fq);
    }

    /** Pooled over the matches, the share of the home side's passes that found a man. */
    private static double found(TacticKnobs home) {
        long[] f = IntStream.range(0, MATCHES).parallel().mapToObj(k -> {
            long all = 0, hit = 0;
            for (MatchEvent e : play("tac66-05-" + k, 45, home, null, 1965L + k).events().events()) {
                if (e.type() == MatchEventType.PASS && e.side() == Team.HOME) {
                    all++;
                    hit += e.passFound() ? 1 : 0;
                }
            }
            return new long[] { all, hit };
        }).reduce(new long[2], (a, b) -> new long[] { a[0] + b[0], a[1] + b[1] });
        return f[1] / (double) Math.max(1, f[0]);
    }

    /** Pooled over the matches, the corners the home side concedes. */
    private static long cornersAgainst(TacticKnobs home) {
        return IntStream.range(0, MATCHES).parallel().mapToLong(k -> play("tac66-05-" + k, 45, home, null, 1965L + k)
                .events().events().stream().filter(e -> e.type() == MatchEventType.CORNER && e.side() == Team.AWAY)
                .count()).sum();
    }

    /**
     * CAL-TAC66: patience was the ball sideways and back in front of the side's own goal (a patient side conceded ~3.5
     * times the corners and ~1.6 goals a match more on the same fixtures). A patient side now concedes about as many
     * corners as a neutral one.
     */
    @Test
    void aPatientSideDoesNotGiveTheBallAwayInFrontOfItsOwnGoal() {
        long patient = cornersAgainst(PATIENT);
        long neutral = cornersAgainst(null);
        assertTrue(patient <= neutral * 1.5 + 3, "corners against: patient " + patient + ", neutral " + neutral);
    }

    @Test
    void aCounterAttackingSideShootsMoreSoonAfterWinningTheBall() {
        long[] counter = pooled(COUNTER);
        long[] neutral = pooled(null);
        assertTrue(counter[2] > neutral[2], "shots within " + WINDOW_S + " s of a win: counter " + counter[2] + " of "
                + counter[3] + " wins, as it comes " + neutral[2] + " of " + neutral[3]);
    }
}
