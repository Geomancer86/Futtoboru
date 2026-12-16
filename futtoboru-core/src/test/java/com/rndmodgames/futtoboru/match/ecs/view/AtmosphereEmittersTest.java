package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;

/** C-08 / E-03: pipe haze, cigarette embers, struck matches and era-gated breath, all view only, all era gated. */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class AtmosphereEmittersTest {

    private static final LocalDateTime JAN = LocalDateTime.of(1889, 1, 5, 15, 30);
    private static final LocalDateTime SEPT = LocalDateTime.of(1888, 9, 8, 15, 30);
    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();

    private static MatchViewer viewer(LocalDateTime kickOff, long seed, boolean context) {
        MatchViewer v = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), kickOff, seed);
        v.view().setCrowdSize(9000);
        v.view().setCrowdCapacity(10000);
        if (context) {
            v.setAtmosphere(AtmosphereContext.plain(kickOff.toLocalDate(), LocalTime.of(15, 30), "england", "league"),
                    ERA);
        }
        return v;
    }

    private static int[] run(MatchViewer v, double seconds) {
        ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
        int[] most = new int[p.catalog().emitters().size()];
        for (int f = 0; f < seconds * 60; f++) {
            v.frame(1.0 / 60);
            int[] now = p.aliveByEmitter();
            for (int i = 0; i < most.length; i++) {
                most[i] = Math.max(most[i], now[i]);
            }
        }
        return most;
    }

    private static int id(MatchViewer v, String name) {
        for (VfxCatalog.Emitter e : v.world().engine().getSystem(ParticlePass.class).catalog().emitters()) {
            if (e.id.equals(name)) {
                return e.index;
            }
        }
        throw new AssertionError(name);
    }

    @Test
    void theShippedCatalogueHasTheSmokeFamilyAndTheQuotaKnobs() {
        VfxCatalog c = VfxCatalog.load();
        for (VfxCatalog.Event e : new VfxCatalog.Event[] { VfxCatalog.Event.HAZE, VfxCatalog.Event.EMBER,
                VfxCatalog.Event.FLARE }) {
            for (VfxCatalog.Ground g : VfxCatalog.Ground.values()) {
                assertTrue(c.emitter(e, g).ambient, e + " is ambient: it never takes the ball's reserve");
            }
        }
        assertTrue(c.emitter(VfxCatalog.Event.HAZE, VfxCatalog.Ground.DRY).alpha <= 0.25, "haze alpha cap");
        assertTrue(c.emitter(VfxCatalog.Event.EMBER, VfxCatalog.Ground.DRY).emissive);
        assertTrue(c.emitter(VfxCatalog.Event.FLARE, VfxCatalog.Ground.DRY).emissive);
        assertTrue(c.emitter(VfxCatalog.Event.FLARE, VfxCatalog.Ground.DRY).light > 0, "light field set for C-04");
    }

    @Test
    void noContextMeansNoHazeEmbersOrFlares() {
        MatchViewer v = viewer(SEPT, 5L, false);
        int[] most = run(v, 30);
        assertEquals(0, most[id(v, "haze_puff")]);
        assertEquals(0, most[id(v, "ember_glow")]);
        assertEquals(0, most[id(v, "match_flare")]);
    }

    @Test
    void aFullGroundOfPipesHazesAndSmokesIn1888() {
        MatchViewer v = viewer(SEPT, 5L, true);
        int[] most = run(v, 30);
        assertTrue(most[id(v, "haze_puff")] > 0, "pipe haze over a full bank");
        assertTrue(most[id(v, "ember_glow")] > 0, "cigarette embers");
        assertEquals(0, most[id(v, "match_flare")], "no matches struck in full daylight");
    }

    @Test
    void anEmptyGroundMakesNoHaze() {
        MatchViewer v = viewer(SEPT, 5L, true);
        v.view().setCrowdSize(0);
        int[] most = run(v, 30);
        assertEquals(0, most[id(v, "haze_puff")]);
    }

    @Test
    void theEraTableDeniesWhatItHasNoRowFor() {
        MatchViewer v = viewer(SEPT, 5L, false);
        v.setAtmosphere(AtmosphereContext.plain(SEPT.toLocalDate(), LocalTime.NOON, "england", "league"),
                AtmosphereEra.EMPTY);
        int[] most = run(v, 30);
        assertEquals(0, most[id(v, "haze_puff")], "default deny");
        assertEquals(0, v.world().engine().getSystem(VfxEventPass.class).atmosphere().pushed());
        // and a day before the first row (the game starts April 1888)
        v.setAtmosphere(AtmosphereContext.plain(LocalDate.of(1880, 1, 1), LocalTime.NOON, "england", "league"), ERA);
        assertFalse(AtmosphereEmitters.allowed(v.view(), AtmosphereEmitters.HAZE));
        assertEquals(0, AtmosphereEmitters.share(v.view(), AtmosphereEmitters.EMBERS));
    }

    @Test
    void matchesAreStruckOnlyAsTheLightGoes() {
        MatchViewer v = viewer(SEPT, 5L, true);
        v.view().begin(0, 0, 0);
        assertEquals(0, v.world().engine().getSystem(VfxEventPass.class).atmosphere().darkness(), 0.05,
                "bright at kick-off");
        MatchViewer late = viewer(LocalDateTime.of(1889, 1, 5, 16, 45), 5L, true);
        late.view().begin(0, 0, 0);
        assertTrue(late.world().engine().getSystem(VfxEventPass.class).atmosphere().darkness() > 0.2,
                "a 16:45 kick-off in January starts in the dusk");
        int[] most = run(late, 120);
        assertTrue(most[id(late, "match_flare")] > 0, "a match is struck in the dusk");
    }

    @Test
    void breathFollowsTheTableWhenThereIsAContext() {
        MatchViewer v = viewer(JAN, 5L, true);
        assertTrue(run(v, 20)[id(v, "breath")] > 0, "allowed: the cold breath shows");
        MatchViewer off = viewer(JAN, 5L, false);
        off.setAtmosphere(AtmosphereContext.plain(JAN.toLocalDate(), LocalTime.NOON, "england", "league"),
                AtmosphereEra.EMPTY);
        assertEquals(0, run(off, 20)[id(off, "breath")], "the table has no row: no breath");
    }

    @Test
    void theSameSeedSmokesTheSameWayAndTheQuotaHolds() {
        long[] prints = new long[3];
        long[] seeds = { 9L, 9L, 10L };
        for (int k = 0; k < 3; k++) {
            MatchViewer v = viewer(SEPT, seeds[k], true);
            run(v, 20);
            ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
            prints[k] = p.fingerprint();
            assertTrue(p.aliveAmbient() <= (int) v.view().quality().knob(ParticlePass.MODULE, "ambient"));
            assertEquals(ParticlePass.POOL, p.poolLength());
        }
        assertEquals(prints[0], prints[1]);
        assertNotEquals(prints[0], prints[2]);
    }
}
