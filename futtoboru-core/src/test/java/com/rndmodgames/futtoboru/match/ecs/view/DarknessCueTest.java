package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-DARKCUE: the referee's glance, the thicker match flares and the one-time caption as the light goes. */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class DarknessCueTest {

    private static final LocalDateTime DUSK_1890 = LocalDateTime.of(1890, 12, 13, 16, 0);
    private static final LocalDateTime DUSK_1889_EARLY = LocalDateTime.of(1889, 1, 5, 16, 0);
    private static final LocalDateTime NOON_1890 = LocalDateTime.of(1890, 6, 14, 14, 0);
    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();

    private int referee;

    private MatchViewer viewer(LocalDateTime kickOff, long seed) {
        MatchWorld w = VfxParticlesTest.world(Surface.DRY, 0.0);
        int k = 0;
        for (Entity e : w.engine().getEntities()) {
            IdentityComponent id = e.getComponent(IdentityComponent.class);
            if (id != null && id.role == SpawnRole.OFFICIAL) {
                e.add(k == 0 ? new OfficialComponent(OfficialComponent.REFEREE, null, 1, 0, 0, -38)
                        : new OfficialComponent(OfficialComponent.UMPIRE, k == 1 ? com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME
                                : com.rndmodgames.futtoboru.match.ecs.pitch.Team.AWAY, 1, 0.2, k == 1 ? -25 : 25,
                                k == 1 ? -30 : 30));
                if (k == 0) {
                    referee = id.index;
                }
                k++;
            }
        }
        MatchViewer v = VfxParticlesTest.viewer(w, kickOff, seed);
        v.view().setCrowdSize(9000);
        v.view().setCrowdCapacity(10000);
        v.setAtmosphere(AtmosphereContext.plain(kickOff.toLocalDate(), LocalTime.of(kickOff.getHour(), 0), "england",
                "league"), ERA);
        v.view().setVoiceWords(key -> DarknessCue.CAPTION_KEY.equals(key) ? "The light is going" : null);
        return v;
    }

    /** What a run saw: the view seconds of each referee pose start, the frames the caption showed, flares alive. */
    private record Seen(List<Double> signals, int captionFrames, int lastCaptionFrame, int frames, int flares) {
    }

    private Seen run(MatchViewer v, double seconds) {
        List<Double> signals = new ArrayList<>();
        int caption = 0;
        int last = -1;
        int flares = 0;
        ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
        int flare = -1;
        for (VfxCatalog.Emitter e : p.catalog().emitters()) {
            if (e.id.equals("match_flare")) {
                flare = e.index;
            }
        }
        PoseCues.Cue was = PoseCues.Cue.NONE;
        int frames = (int) (seconds * 60);
        for (int f = 0; f < frames; f++) {
            v.frame(1.0 / 60);
            PoseCues.Cue now = v.view().cues().cue(referee, v.view().viewSeconds());
            if (now == PoseCues.Cue.SIGNAL && was != PoseCues.Cue.SIGNAL) {
                signals.add(v.view().viewSeconds());
            }
            was = now;
            if (v.world().engine().getSystem(LabelPass.class).darknessCaption() != null) {
                caption++;
                last = f;
            }
            flares = Math.max(flares, p.aliveByEmitter()[flare]);
        }
        return new Seen(signals, caption, last, frames, flares);
    }

    @Test
    void asTheLightGoesIn1890TheRefereeLooksAtHisWatchTheCaptionShowsAndMatchesAreStruck() {
        MatchViewer v = viewer(DUSK_1890, 7L);
        v.view().begin(0, 0, 0);
        assertTrue(v.view().darknessCue().darkness() >= DarknessCue.MIN_DARK, "a 16:00 December kick-off is in the dusk");
        Seen s = run(v, 150);
        assertTrue(v.view().darknessCue().active());
        assertTrue(s.signals().size() >= 2, "the referee glances now and then: " + s.signals());
        assertTrue(s.captionFrames() > 0, "the caption shows");
        assertTrue(s.flares() > 0, "matches are struck");
        assertEquals(DarknessCue.FLARE_BOOST, v.view().darknessCue().flareBoost());
    }

    @Test
    void theCaptionShowsOnceOnly() {
        MatchViewer v = viewer(DUSK_1890, 7L);
        Seen s = run(v, 150);
        assertTrue(s.captionFrames() > 0);
        assertTrue(s.captionFrames() < (DarknessCue.CAPTION_S + 0.5) * 60, "one showing, not repeated");
        assertTrue(s.lastCaptionFrame() < s.frames() - 600, "long gone before the end of the run");
        assertTrue(v.view().darknessCue().captionStarted());
        assertEquals(0f, v.view().darknessCue().captionAlpha(v.view().viewSeconds()));
        assertNull(v.world().engine().getSystem(LabelPass.class).darknessCaption());
    }

    @Test
    void theSameMatchGlancesAtTheSameMoments() {
        Seen a = run(viewer(DUSK_1890, 7L), 120);
        Seen b = run(viewer(DUSK_1890, 7L), 120);
        assertEquals(a.signals(), b.signals(), "deterministic on replay");
        assertEquals(a.captionFrames(), b.captionFrames());
    }

    @Test
    void beforeJune1889ThereIsOnlyTheGloom() {
        MatchViewer v = viewer(DUSK_1889_EARLY, 7L);
        v.view().begin(0, 0, 0);
        assertTrue(v.view().darknessCue().darkness() >= DarknessCue.MIN_DARK, "it is as dark as 1890");
        Seen s = run(v, 150);
        assertFalse(AtmosphereEmitters.allowed(v.view(), DarknessCue.EFFECT));
        assertFalse(v.view().darknessCue().active());
        assertTrue(s.signals().isEmpty(), "no referee check");
        assertEquals(0, s.captionFrames(), "no caption");
        assertFalse(v.view().darknessCue().captionStarted());
        assertEquals(1.0, v.view().darknessCue().flareBoost(), "no extra matches");
    }

    @Test
    void inDaylightThereIsNoCue() {
        MatchViewer v = viewer(NOON_1890, 7L);
        Seen s = run(v, 150);
        assertFalse(v.view().darknessCue().active());
        assertTrue(s.signals().isEmpty());
        assertEquals(0, s.captionFrames());
        assertEquals(1.0, v.view().darknessCue().flareBoost());
    }

    @Test
    void withNoContextTheCueIsDenied() {
        MatchWorld w = VfxParticlesTest.world(Surface.DRY, 0.0);
        MatchViewer v = VfxParticlesTest.viewer(w, DUSK_1890, 7L);
        run(v, 30);
        assertFalse(v.view().darknessCue().active(), "default deny");
        assertFalse(v.view().darknessCue().captionStarted());
    }
}
