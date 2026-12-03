package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * FUT-03 B-18 / A-14A: advisory per-action bands. A few seeded full matches are tallied per match (passes, completed
 * passes, shots, on target, saves, charges, headers, fouls, corners, throw-ins) and compared to placeholder era bands
 * (1888-89, to be replaced by sourced data); a count outside its band prints a WARN line and never fails (like the
 * calibration contract: bands are the calibration's job). Asserts only that matches finish and that the dead-ball
 * tick count (A-14A) is plausible and repeatable.
 */
@Tag("slow")
class EcsActionBandsTest {

    /** Placeholder per-match bands {name, low, high}; deliberately wide. */
    private static final Object[][] BANDS = { { "passes", 100, 900 }, { "passesFound", 40, 700 }, { "shots", 4, 70 },
            { "onTarget", 1, 40 }, { "saves", 0, 30 }, { "charges", 10, 400 }, { "headers", 0, 40 },
            { "fouls", 0, 40 }, { "corners", 1, 25 }, { "throwIns", 10, 120 } };

    private static int[] tally(EcsMatchEngine.Live live) {
        MatchEventLog log = live.events();
        int passesFound = 0;
        for (MatchEvent e : log.of(MatchEventType.PASS)) {
            passesFound += e.passFound() ? 1 : 0;
        }
        int headers = 0;
        for (MatchEvent e : log.of(MatchEventType.SHOT)) {
            headers += e.header() ? 1 : 0;
        }
        int fouls = 0;
        for (MatchEvent e : log.of(MatchEventType.FOUL)) {
            fouls += e.given() ? 1 : 0;
        }
        int saves = log.count(MatchEventType.SAVE);
        return new int[] { log.count(MatchEventType.PASS), passesFound, log.count(MatchEventType.SHOT),
                saves + log.count(MatchEventType.GOAL), saves, log.count(MatchEventType.CHARGE), headers, fouls,
                log.count(MatchEventType.CORNER), live.throwIns() };
    }

    @Test
    void seededMatchesStayNearTheEraBandsAdvisory() {
        int n = Integer.getInteger("ecs.bands.matches", 4);
        EcsMatchEngine engine = new EcsMatchEngine();
        RandomSource game = RandomSource.seeded(1888L);
        for (int m = 0; m < n; m++) {
            boolean dry = m % 2 == 0;
            EcsMatchInput in = new EcsMatchInput("band" + m,
                    new UniformPitch(dry ? Surface.DRY : Surface.WET, dry ? PitchConditions.DRY : PitchConditions.RAIN),
                    0, 45, new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING),
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.COMBINATION));
            EcsMatchEngine.Live live = engine.start(in, game.fork("match:band" + m));
            while (!live.finished()) {
                live.tick();
            }
            int[] t = tally(live);
            StringBuilder line = new StringBuilder("B-18 match " + m + ":");
            for (int i = 0; i < BANDS.length; i++) {
                int lo = (Integer) BANDS[i][1];
                int hi = (Integer) BANDS[i][2];
                line.append(' ').append(BANDS[i][0]).append('=').append(t[i]);
                if (t[i] < lo || t[i] > hi) {
                    System.err.println(String.format(Locale.ROOT,
                            "WARN B-18 advisory: %s %d outside placeholder band [%d, %d] in match %d", BANDS[i][0],
                            t[i], lo, hi, m));
                }
            }
            // ENG-MEN1 (B-04, B-16): tackles and the new fouls, printed with the line (advisory, no band yet)
            com.rndmodgames.futtoboru.match.ecs.action.ActionSystem as = live.world().engine()
                    .getSystem(com.rndmodgames.futtoboru.match.ecs.action.ActionSystem.class);
            com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem ls = live.world().engine()
                    .getSystem(com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem.class);
            line.append(" tackles=").append(as.tackles()).append(" tackleMisses=").append(as.tackleMisses())
                    .append(" trips=").append(ls.tripsGiven()).append(" pushes=").append(ls.pushesGiven())
                    .append(" handballs=").append(as.handballs()).append('/').append(ls.handballsGiven());
            // FUT-03 "team and era" (B-08 to B-11): every header, aerial duels, chest controls, crosses, completion
            line.append(" allHeaders=").append(as.headers()).append(" duels=").append(as.aerialDuels())
                    .append(" chest=").append(as.chestControls()).append(" crosses=").append(as.crosses())
                    .append(" completion=").append(t[0] == 0 ? 0 : Math.round(100.0 * t[1] / t[0])).append('%');
            System.out.println(line + " | " + live.tickStats());
            assertTrue(live.deadBallTicks() > 0 && live.deadBallTicks() < live.result().ticks(), live.tickStats());
        }
    }

    @Test
    void deadBallTicksAreCountedTheSameTwice() {
        long[] a = new long[2];
        for (int run = 0; run < 2; run++) {
            EcsMatchEngine.Live live = new EcsMatchEngine().start(
                    new EcsMatchInput("dead", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0, 3,
                            EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub()),
                    RandomSource.seeded(7L).fork("match:dead"));
            while (!live.finished()) {
                live.tick();
            }
            a[run] = live.deadBallTicks();
            assertTrue(live.tickStats().contains("dead-ball"), live.tickStats());
        }
        assertEquals(a[0], a[1]);
        assertTrue(a[0] > 0);
    }
}
