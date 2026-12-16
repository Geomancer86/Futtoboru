package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-DARKSTOP: what the player sees when the referee stops a match for bad light (and not for a lamp failure). */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class DarkStopTest {

    private static final LocalDateTime DUSK_1890 = LocalDateTime.of(1890, 12, 13, 16, 0);
    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final String STOP_WORDS = "Stopped for bad light";
    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private MatchViewer viewer(boolean abandoned, ExhibitionPlan lamps) {
        MatchWorld w = VfxParticlesTest.world(Surface.DRY, 0.0);
        MatchViewer v = VfxParticlesTest.viewer(w, DUSK_1890, 7L);
        v.view().setCrowdSize(9000);
        v.view().setCrowdCapacity(10000);
        v.setAtmosphere(new AtmosphereContext(DUSK_1890.toLocalDate(), LocalTime.of(16, 0), "england",
                java.util.Set.of("league"), null, lamps, null), ERA);
        v.view().setAbandoned(abandoned);
        v.view().setVoiceWords(key -> DarknessCue.STOP_CAPTION_KEY.equals(key) ? STOP_WORDS
                : DarknessCue.CAPTION_KEY.equals(key) ? "The light is going" : null);
        return v;
    }

    /** Plays {@code seconds} after the whistle; returns the caption of the last frame. */
    private String afterWhistle(MatchViewer v, double seconds) {
        v.view().setMatchState(1, 2, 0, 0, true);
        for (int f = 0; f < (int) (seconds * 60); f++) {
            v.frame(1.0 / 60);
        }
        return v.world().engine().getSystem(LabelPass.class).darknessCaption();
    }

    @Test
    void aMatchAbandonedWithNoLampPlanIsAStopForBadLight() {
        assertTrue(viewer(true, null).view().darkStop());
        assertFalse(viewer(false, null).view().darkStop(), "played out");
    }

    @Test
    void theStopCaptionShowsAfterTheWhistleOfADarknessStopOnly() {
        assertEquals(STOP_WORDS, afterWhistle(viewer(true, null), 2));
        assertFalse(STOP_WORDS.equals(afterWhistle(viewer(false, null), 2)), "a match played out has no stop caption");
    }

    @Test
    void aLampFailureKeepsItsOwnWording() {
        ExhibitionPlan lamps = new ExhibitionPlan("wells-light", 14, 800);
        MatchViewer v = viewer(true, lamps);
        assertFalse(v.view().darkStop());
        assertFalse(STOP_WORDS.equals(afterWhistle(v, 2)), "no bad-light caption for a lamp failure");
    }

    @Test
    void theStopCaptionIsDeterministic() {
        assertEquals(afterWhistle(viewer(true, null), 3), afterWhistle(viewer(true, null), 3));
        assertEquals(0f, DarknessCue.stopAlpha(Double.NaN));
        assertEquals(1f, DarknessCue.stopAlpha(5));
    }

    @Test
    void theOutroOfAStopSkipsTheCheersAndEveryoneWalksOff() {
        PostMatchScene s = new PostMatchScene(pitch);
        s.setHomeSide(-1);
        s.setStopped(true);
        assertEquals(PostMatchScene.Phase.WALK_OFF, s.phase());
        assertTrue(s.duration() < PostMatchScene.totalSeconds());
        PostMatchScene.Placement p = new PostMatchScene.Placement();
        s.place(SpawnRole.OFFICIAL, 0, 10, 5, 0.5, p);
        assertTrue(p.cheering, "the referee waves them off");
        assertEquals(10, p.x, 1e-9, "and has not moved yet");
        s.place(SpawnRole.HOME_PLAYER, 3, 10, 5, 0.5, p);
        assertFalse(p.cheering);
        assertEquals(10, p.x, 1e-9, "the men stay put for the wave, no gathering");
        for (SpawnRole who : new SpawnRole[] { SpawnRole.HOME_PLAYER, SpawnRole.AWAY_PLAYER, SpawnRole.OFFICIAL }) {
            for (int slot = 0; slot < 11; slot++) {
                s.place(who, slot, 10, 5, s.duration(), p);
                assertTrue(Math.abs(p.y) > pitch.halfWidth() || Math.abs(p.x) > pitch.halfLength(), who + " " + slot);
            }
        }
        s.advance(s.duration() + 0.1);
        assertFalse(s.active());
    }

    @Test
    void theViewerStopsTheOutroOnlyForADarknessStop() {
        MatchViewer v = viewer(true, null);
        PostMatchScene s = new PostMatchScene(v.view().pitch());
        v.setOutro(s);
        assertTrue(s.stopped());
        MatchViewer lamp = viewer(true, new ExhibitionPlan("wells-light", 14, 800));
        PostMatchScene s2 = new PostMatchScene(lamp.view().pitch());
        lamp.setOutro(s2);
        assertFalse(s2.stopped(), "a lamp failure keeps the usual full-time scene");
    }

    @Test
    void theCrowdDriftsAwayAfterAStopAndNotAfterAMatchPlayedOut() {
        CrowdMoments.State s = new CrowdMoments.State();
        s.fullTime = true;
        s.sinceWhistle = 12;
        s.halfLength = 52;
        s.halfWidth = 33;
        s.seed = 11;
        int gone = 0;
        int goneNormal = 0;
        CrowdMoments.Pose pose = new CrowdMoments.Pose();
        for (int i = 0; i < 300; i++) {
            s.darkStop = true;
            CrowdMoments.pose(s, 1, i, 5, 40, 0, pose);
            gone += pose.gone ? 1 : 0;
            s.darkStop = false;
            CrowdMoments.pose(s, 1, i, 5, 40, 0, pose);
            goneNormal += pose.gone ? 1 : 0;
        }
        assertTrue(gone > 120, "most of the stands empty: " + gone);
        assertEquals(0, goneNormal);
    }
}
