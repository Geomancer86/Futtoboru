package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.ReplayBuffer;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-02g, headless flow: a seeded match watched at key level through {@link ClipPlayback}, its voices fed the way the
 * watch screen feeds them (the crowd sampled after world ticks, events released up to the tick on screen). No voice
 * line is given before its moment is on screen, the same watch reads the same, and the world ends with the same state
 * hash as the match played with no viewer and no voices (they read, never draw).
 */
@Tag("slow") // D111: 2.1 s, over the 2 s of a per-merge test
class LiveVoicesWatchTest {

    private static final EcsMatchInput INPUT = new EcsMatchInput("md02g",
            new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 4);

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:md02g");
    }

    private record Watched(EcsMatchResult result, List<LiveVoices.Line> lines) {
    }

    /** the screen's feed: what it does in syncTicker, up to the tick on screen */
    private static final class Feed {
        final EcsMatchEngine.Live live;
        final LiveVoices voices;
        final List<LiveVoices.Line> lines = new ArrayList<>();
        int read;

        Feed(EcsMatchEngine.Live live) {
            this.live = live;
            MatchEventLog log = live.events();
            this.voices = new LiveVoices(INPUT.matchKey(), Team.HOME, "Ross", "Preston", ref -> "Man" + ref,
                    log::minuteOf, LanguageModLoader::getValue);
        }

        void sample() {
            long t = live.world().tickCount();
            CrowdSystem crowd = live.world().engine().getSystem(CrowdSystem.class);
            if (crowd != null && t % live.events().tickHz() == 0) {
                voices.crowd(t, crowd.homeMood(), crowd.maxEncroachment());
            }
        }

        void sync(long shownLimit) {
            MatchEventLog log = live.events();
            long shown = Math.min(shownLimit, live.world().tickCount());
            for (; read < log.size() && log.tick(read) + 1 <= shownLimit; read++) {
                take(voices.upTo(log.tick(read)), shown);
                take(voices.event(log.get(read)), shown);
            }
            take(voices.upTo(shown), shown);
        }

        private void take(List<LiveVoices.Line> said, long shown) {
            for (LiveVoices.Line l : said) {
                assertTrue(l.tick() <= shown, "line at tick " + l.tick() + " given with tick " + shown + " on screen: "
                        + l.text());
                lines.add(l);
            }
        }
    }

    private static Watched watch(MatchEventLevel level) {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(INPUT, rng());
        Feed feed = new Feed(live);
        MatchViewer viewer = new MatchViewer(live.world(), new ViewFrame(GraphicsQuality.load()),
                new ViewerClock(live.world().tickSeconds(), 16, 60, 1.0, () -> 0L), () -> {
                    if (!live.finished()) {
                        live.tick();
                        feed.sample();
                    }
                });
        viewer.setSpeed(4);
        live.order(Team.HOME, com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.INSTRUCTION, 1);
        feed.voices.order(0, "press");
        ClipPlayback pb = new ClipPlayback(level, live.events().tickHz());
        ClipPlayback.Feed clips = ClipPlayback.of(live);
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        pb.start(clips);
        for (int frames = 0; !live.finished() || pb.phase() == ClipPlayback.Phase.LEAD_IN; frames++) {
            assertTrue(frames < 200_000, "the watch must reach full time");
            switch (pb.phase()) {
            case LIVE:
                viewer.frame(1.0 / 30);
                feed.sync(Long.MAX_VALUE);
                pb.afterLive(clips);
                break;
            case JUMP:
                viewer.runAhead(64, () -> pb.afterJumpTick(clips));
                feed.sync(Long.MAX_VALUE);
                break;
            default:
                feed.sync(pb.target() - 1); // the card holds short of the clip's event
                clip.copyLast(viewer.recorder(), pb.leadIn());
                viewer.startReplay(clip, true);
                while (viewer.replaying()) {
                    viewer.frame(1.0 / 30);
                    feed.sync(viewer.replaying() ? viewer.shownTick() : Long.MAX_VALUE);
                }
                pb.leadInDone();
                break;
            }
        }
        feed.sync(Long.MAX_VALUE);
        return new Watched(live.result(), feed.lines);
    }

    @Test
    void voicesComeOnTheirMomentAndLeaveTheMatchAlone() {
        EcsMatchEngine.Live plainLive = new EcsMatchEngine().start(INPUT, rng());
        plainLive.order(Team.HOME, com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.INSTRUCTION, 1);
        while (!plainLive.finished()) {
            plainLive.tick();
        }
        EcsMatchResult plain = plainLive.result();
        Watched key = watch(MatchEventLevel.KEY);
        assertEquals(plain.finalStateHash(), key.result().finalStateHash(), "voices never change the world");
        assertEquals(plain.events(), key.result().events());
        assertFalse(key.lines().isEmpty());
        assertTrue(key.lines().stream().anyMatch(l -> l.voice() == Voice.CAPTAIN), "at least the whistles");
        for (LiveVoices.Line l : key.lines()) {
            assertFalse(l.text().contains("voices_") || l.text().contains("{"), l.text());
        }
        // the same watch reads the same
        assertEquals(key.lines(), watch(MatchEventLevel.KEY).lines());
    }
}
