package com.rndmodgames.futtoboru.match.ecs.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.CrowdComponent;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;

/**
 * FUT-03 B-19 "voices on the pitch" (lane ENG-VOICES) in whole matches: the layer off leaves no trace, a match with it
 * on repeats, calls and the captain's relay change the play, far men hear the captain later (V8), the 1888 bench (V9)
 * and the crowd's noise. Slow: a few short matches.
 */
@org.junit.jupiter.api.Tag("slow")
class VoiceMatchTest {

    // ---- matches -------------------------------------------------------------------------------------------------------

    private static EcsMatchInput input(String key, int attendance) {
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 12,
                EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, attendance);
    }

    private static EcsMatchEngine.Live play(PhysicsParams params, EcsMatchInput in) {
        EcsMatchEngine.Live live = new EcsMatchEngine(params).start(in, RandomSource.seeded(1888L).fork("match:"
                + in.matchKey()));
        while (!live.finished()) {
            live.tick();
        }
        return live;
    }

    private static VoiceComponent voiceOf(EcsMatchEngine.Live live) {
        return live.world().engine().getSystem(VoiceSystem.class).voice();
    }

    @Test
    void offTheWorldHasNoVoiceStateAndPlaysTheSame() {
        PhysicsParams off = new PhysicsParams();
        off.voice = new VoiceParams();
        off.voice.enabled = false;
        EcsMatchEngine.Live a = play(off, input("v-off", 8000));
        assertNull(voiceOf(a));
        CrowdComponent crowd = a.world().engine().getEntitiesFor(Families.all(CrowdComponent.class)).get(0)
                .getComponent(CrowdComponent.class);
        assertNull(crowd.noise, "no noise field");
        assertEquals(0, a.world().engine().getSystem(VoiceSystem.class).log().total());
        EcsMatchEngine.Live b = play(off, input("v-off", 8000));
        assertEquals(a.result().finalStateHash(), b.result().finalStateHash());
    }

    @Test
    void aMatchIsFullOfVoicesAndRepeats() {
        PhysicsParams on = new PhysicsParams();
        EcsMatchEngine.Live a = play(on, input("v-on", 8000));
        VoiceComponent v = voiceOf(a);
        assertNotNull(v);
        EcsMatchResult r = a.result();
        StringBuilder kinds = new StringBuilder();
        for (int k = 0; k < Shout.KINDS; k++) {
            kinds.append(Shout.key(k)).append('=').append(v.shoutsByKind[k]).append(' ');
        }
        System.out.println(String.format(Locale.ROOT,
                "B-19 voices (2 x 12 min, 8000): %d shouts [%s] understood %d confused %d lost %d; orders heard %d"
                        + " missed %d; appeals heard %d (repeated %d) unheard %d; lean decided %d (crowd %d);"
                        + " dropped %d; score %d-%d",
                v.shouts, kinds, v.heardUnderstood, v.heardConfused, v.heardLost, v.ordersHeard, v.ordersMissed,
                v.appealsHeard, v.appealsRepeated, v.appealsUnheard, v.leanDecided, v.crowdSwayed, v.dropped,
                r.homeGoals(), r.awayGoals()));
        assertTrue(v.shouts > 20, "they talk: " + v.shouts);
        assertTrue(v.shoutsByKind[Shout.CAPTAIN_ORDER] > 0, "the captain relays");
        assertTrue(v.ordersHeard > 0);
        assertTrue(v.heardUnderstood > 0);
        assertEquals(0, v.dropped, "the queue never overflows");
        EcsMatchEngine.Live b = play(on, input("v-on", 8000));
        assertEquals(r.finalStateHash(), b.result().finalStateHash(), "two runs, one match");
        assertEquals(r.events().encode(), b.result().events().encode());
    }

    @Test
    void callsAndTheRelayChangeThePlay() {
        long all = play(new PhysicsParams(), input("v-ab", 8000)).result().finalStateHash();
        PhysicsParams quiet = new PhysicsParams();
        quiet.voice = new VoiceParams();
        quiet.voice.emitChance = 0; // nobody calls; the captain still relays
        long relayOnly = play(quiet, input("v-ab", 8000)).result().finalStateHash();
        PhysicsParams told = new PhysicsParams();
        told.voice = new VoiceParams();
        told.voice.relay = false; // everyone knows the phase at once
        long callsOnly = play(told, input("v-ab", 8000)).result().finalStateHash();
        assertNotEquals(all, relayOnly, "the calls change what men do");
        assertNotEquals(all, callsOnly, "the relay changes what men do");
    }

    /** V8: the side's new phase reaches far men later than near ones (distance from the captain at the order). */
    @Test
    void farMenHearTheCaptainLater() {
        EcsMatchEngine.Live live = new EcsMatchEngine(new PhysicsParams()).start(input("v-relay", 3000),
                RandomSource.seeded(1888L).fork("match:v-relay"));
        live.tick();
        com.rndmodgames.futtoboru.match.ecs.MatchRoster.Slice s = live.world().roster()
                .slice(com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem.family());
        VoiceComponent v = voiceOf(live);
        int n = v.n;
        int[] last = {-1, -1};
        long[] orderTick = new long[2];
        double[] dist = new double[n];
        boolean[] waiting = new boolean[n];
        long[] nearSum = new long[1];
        long[] farSum = new long[1];
        int near = 0;
        int far = 0;
        while (!live.finished()) {
            live.tick();
            long now = live.world().tickCount();
            for (int t = 0; t < 2; t++) {
                int cur = v.orderedPhase[t];
                if (cur == last[t]) {
                    continue;
                }
                last[t] = cur;
                orderTick[t] = now;
                int captain = -1;
                for (int i = 0; i < n; i++) {
                    if (s.body[i].team.ordinal() == t && v.knownPhase[i] == cur) {
                        captain = captain < 0 ? i : captain;
                    }
                }
                boolean dead = com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase.of(cur).deadBall();
                for (int i = 0; i < n; i++) {
                    if (s.body[i].team.ordinal() != t) {
                        continue;
                    }
                    waiting[i] = !dead && captain >= 0 && v.knownPhase[i] != cur;
                    if (waiting[i]) {
                        double dx = s.body[i].x - s.body[captain].x;
                        double dy = s.body[i].y - s.body[captain].y;
                        dist[i] = Math.sqrt(dx * dx + dy * dy);
                    }
                }
            }
            for (int i = 0; i < n; i++) {
                int t = s.body[i].team.ordinal();
                if (!waiting[i] || v.knownPhase[i] != last[t]) {
                    continue;
                }
                waiting[i] = false;
                long delay = now - orderTick[t];
                if (dist[i] < 15) {
                    nearSum[0] += delay;
                    near++;
                } else if (dist[i] > 30) {
                    farSum[0] += delay;
                    far++;
                }
            }
        }
        assertTrue(near > 10 && far > 10, "deliveries near " + near + " far " + far);
        double nearMean = nearSum[0] / (double) near;
        double farMean = farSum[0] / (double) far;
        assertTrue(farMean > nearMean, "near " + nearMean + " ticks, far " + farMean + " ticks");
    }

    /** V9: in 1888 a new shape waits for the interval; from benchOrders 1 it goes in at the next stoppage. */
    @Test
    void theEighteenEightyEightBenchChangesShapeOnlyAtTheInterval() {
        for (int bench = 0; bench <= 1; bench++) {
            PhysicsParams params = new PhysicsParams();
            params.voice = new VoiceParams();
            params.voice.benchOrders = bench;
            EcsMatchEngine.Live live = new EcsMatchEngine(params).start(input("v-bench", 3000),
                    RandomSource.seeded(1888L).fork("match:v-bench"));
            int before = live.orderState(com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME).shape();
            int wanted = (before + 1) % com.rndmodgames.futtoboru.match.ecs.body.Shape.values().length;
            live.command(new com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand(600,
                    com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME,
                    com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.SHAPE, wanted));
            long changed = -1;
            boolean firstHalfChange = false;
            while (!live.finished() && changed < 0) {
                live.tick();
                if (live.orderState(com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME).shape() == wanted) {
                    changed = live.world().tickCount();
                    firstHalfChange = !live.inSecondHalf();
                }
            }
            assertTrue(changed > 600, "bench " + bench + ": the shape changed");
            assertEquals(bench == 1, firstHalfChange, "bench " + bench + ": changed in the first half");
        }
    }

    @Test
    void aFullGroundDrownsMoreCallsThanAnEmptyOne() {
        VoiceComponent quiet = voiceOf(play(new PhysicsParams(), input("v-noise", 400)));
        VoiceComponent loud = voiceOf(play(new PhysicsParams(), input("v-noise", 10000)));
        double quietLost = quiet.heardLost / (double) (quiet.heardLost + quiet.heardUnderstood + quiet.heardConfused);
        double loudLost = loud.heardLost / (double) (loud.heardLost + loud.heardUnderstood + loud.heardConfused);
        assertTrue(loudLost > quietLost, "lost share " + quietLost + " (400) vs " + loudLost + " (10000)");
    }
}
