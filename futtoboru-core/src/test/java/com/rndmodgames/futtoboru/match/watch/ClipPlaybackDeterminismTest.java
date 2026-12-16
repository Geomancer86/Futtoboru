package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.ReplayBuffer;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * MD-02d, headless: a seeded match watched through the viewer at key, extended and full ends with the same score and
 * the same state hash as the match played without a viewer: the world ticks every tick at every level, only what is
 * drawn changes. Short halves keep it fast.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class ClipPlaybackDeterminismTest {

    private static final EcsMatchInput INPUT = new EcsMatchInput("md02d",
            new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 4);

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:md02d");
    }

    /** What one watch produced: the result, and the ticks drawn live plus those shown as lead-ins. */
    private record Watched(EcsMatchResult result, long liveTicks, long leadInTicks, int jumps) {
    }

    /** Plays the match the way the watch screen does at {@code level} (at 4x, the screen's fastest speed). */
    private static Watched watch(MatchEventLevel level) {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(INPUT, rng());
        MatchViewer viewer = new MatchViewer(live.world(), new ViewFrame(GraphicsQuality.load()),
                new ViewerClock(live.world().tickSeconds(), 16, 60, 1.0, () -> 0L), () -> {
                    if (!live.finished()) {
                        live.tick();
                    }
                });
        viewer.setSpeed(4);
        ClipPlayback pb = new ClipPlayback(level, live.events().tickHz());
        ClipPlayback.Feed feed = ClipPlayback.of(live);
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        long liveTicks = 0;
        long leadInTicks = 0;
        int jumps = 0;
        pb.start(feed);
        for (int frames = 0; !live.finished() || pb.phase() == ClipPlayback.Phase.LEAD_IN; frames++) {
            assertTrue(frames < 200_000, "the watch must reach full time");
            switch (pb.phase()) {
            case LIVE:
                liveTicks += viewer.frame(1.0 / 30);
                pb.afterLive(feed);
                break;
            case JUMP:
                jumps++;
                viewer.runAhead(64, () -> pb.afterJumpTick(feed));
                break;
            default:
                long tick = live.world().tickCount();
                long hash = live.world().stateHash();
                clip.copyLast(viewer.recorder(), pb.leadIn());
                assertEquals(pb.target(), clip.tickAt(clip.size() - 1), "the lead-in ends on the event's tick");
                viewer.startReplay(clip, true);
                long first = viewer.shownTick();
                assertEquals(pb.target() - pb.leadIn() + 1, first, "the lead-in starts a lead before the event");
                while (viewer.replaying()) {
                    int ran = viewer.frame(1.0 / 30);
                    if (viewer.replaying()) {
                        assertEquals(tick, live.world().tickCount(), "a lead-in never ticks the world");
                        assertEquals(hash, live.world().stateHash());
                    } else {
                        liveTicks += ran; // the frame the lead-in ends in goes on live
                    }
                }
                leadInTicks += pb.leadIn();
                pb.leadInDone();
                break;
            }
        }
        return new Watched(live.result(), liveTicks, leadInTicks, jumps);
    }

    @Test
    void theMatchIsTheSameAtEveryLevel() {
        EcsMatchResult plain = new EcsMatchEngine().play(INPUT, rng());
        Watched full = watch(MatchEventLevel.FULL);
        Watched extended = watch(MatchEventLevel.EXTENDED);
        Watched key = watch(MatchEventLevel.KEY);
        for (Watched w : new Watched[] { full, extended, key }) {
            assertEquals(plain.finalStateHash(), w.result().finalStateHash());
            assertEquals(plain.ticks(), w.result().ticks());
            assertEquals(plain.homeGoals(), w.result().homeGoals());
            assertEquals(plain.awayGoals(), w.result().awayGoals());
            assertEquals(plain.events(), w.result().events());
        }
        // and the levels really differ in what they draw
        assertTrue(full.liveTicks() >= plain.ticks(), "full draws every tick");
        assertEquals(0, full.jumps());
        long keyShown = key.liveTicks() + key.leadInTicks();
        long extShown = extended.liveTicks() + extended.leadInTicks();
        assertTrue(key.jumps() > 0 && key.leadInTicks() > 0, "key plays clips with lead-ins");
        assertTrue(keyShown < extShown, "key " + keyShown + " < extended " + extShown);
        assertTrue(extShown < plain.ticks(), "extended " + extShown + " < full " + plain.ticks());
    }
}
