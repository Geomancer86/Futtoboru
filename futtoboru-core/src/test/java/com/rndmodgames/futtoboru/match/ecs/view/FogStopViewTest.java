package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ENG-FOGSTOP: a match the referee stopped for fog shows "Stopped for fog" after the whistle and the VIEW-DARKSTOP
 * walk-off; a darkness stop keeps "Stopped for bad light".
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FogStopViewTest {

    private static final LocalDateTime NOV_1890 = LocalDateTime.of(1890, 11, 22, 14, 0);
    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final String FOG_WORDS = "Stopped for fog";
    private static final String DARK_WORDS = "Stopped for bad light";

    private static MatchViewer viewer(String why) {
        MatchWorld w = VfxParticlesTest.world(Surface.WET, 0.5);
        MatchViewer v = VfxParticlesTest.viewer(w, NOV_1890, 7L);
        v.view().setCrowdSize(9000);
        v.view().setCrowdCapacity(10000);
        v.setAtmosphere(new AtmosphereContext(NOV_1890.toLocalDate(), LocalTime.of(14, 0), "england",
                java.util.Set.of("league"), null, null, null), ERA);
        v.view().setAbandoned(true);
        v.view().setAbandonWhy(why);
        v.view().setVoiceWords(key -> DarknessCue.FOG_STOP_CAPTION_KEY.equals(key) ? FOG_WORDS
                : DarknessCue.STOP_CAPTION_KEY.equals(key) ? DARK_WORDS : null);
        return v;
    }

    private static String afterWhistle(MatchViewer v, double seconds) {
        v.view().setMatchState(1, 2, 0, 0, true);
        for (int f = 0; f < (int) (seconds * 60); f++) {
            v.frame(1.0 / 60);
        }
        return v.world().engine().getSystem(LabelPass.class).darknessCaption();
    }

    @Test
    void aFogStopShowsItsOwnCaptionAndADarknessStopKeepsBadLight() {
        MatchViewer fog = viewer("fog");
        assertTrue(fog.view().fogStop());
        assertTrue(fog.view().darkStop(), "a referee's stop: the same walk-off");
        assertEquals(DarknessCue.FOG_STOP_CAPTION_KEY, fog.view().stopCaptionKey());
        assertEquals(FOG_WORDS, afterWhistle(fog, 2));
        MatchViewer dark = viewer("darkness");
        assertFalse(dark.view().fogStop());
        assertEquals(DarknessCue.STOP_CAPTION_KEY, dark.view().stopCaptionKey());
        assertEquals(DARK_WORDS, afterWhistle(dark, 2));
        assertEquals(DarknessCue.STOP_CAPTION_KEY, viewer(null).view().stopCaptionKey(), "unknown: bad light");
        assertEquals(afterWhistle(viewer("fog"), 3), afterWhistle(viewer("fog"), 3), "deterministic");
    }

    @Test
    void theFogStopWalksEveryoneOff() {
        MatchViewer v = viewer("fog");
        PostMatchScene s = new PostMatchScene(v.view().pitch());
        v.setOutro(s);
        assertTrue(s.stopped(), "the referee waves them off, no cheers");
        assertEquals(PostMatchScene.Phase.WALK_OFF, s.phase());
    }
}
