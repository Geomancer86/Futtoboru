package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;

/** E-06: fireworks after the final whistle, only on an occasion at dusk, a closed form of the seed and the view clock. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FireworksTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalDateTime NIGHT = LocalDateTime.of(1892, 9, 14, 19, 30);
    private static final LocalDateTime NOON = LocalDateTime.of(1892, 9, 14, 12, 30);

    private static MatchViewer viewer(LocalDateTime kickOff, long seed, String... kinds) {
        MatchViewer v = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), kickOff, seed);
        v.setAtmosphere(AtmosphereContext.plain(kickOff.toLocalDate(),
                LocalTime.of(kickOff.getHour(), kickOff.getMinute()), "england", kinds), ERA);
        v.view().setMatchState(1.0, 2, 1, 0, true);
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

    private static int stars(MatchViewer v, int[] most) {
        return most[id(v, "firework_burst_gold")] + most[id(v, "firework_burst_red")]
                + most[id(v, "firework_burst_blue")];
    }

    @Test
    void theShippedCatalogueHasTheDisplayEmittersWithLight() {
        VfxCatalog c = VfxCatalog.load();
        for (VfxCatalog.Event e : VfxCatalog.Event.values()) {
            if (e.name().startsWith("FIREWORK")) {
                VfxCatalog.Emitter em = c.emitter(e, VfxCatalog.Ground.DRY);
                assertTrue(em.emissive && em.additive, e + " is drawn on the emissive layer");
                assertTrue(em.light > 0, e + " lights the light map");
            }
        }
    }

    @Test
    void aGalaNightShowsRocketsBurstsAndSparksAfterTheWhistle() {
        MatchViewer v = viewer(NIGHT, 7L, "friendly", "gala");
        int[] most = run(v, 25);
        assertTrue(most[id(v, "firework_rocket")] > 0, "rockets climb");
        assertTrue(stars(v, most) > 0, "bursts");
        assertTrue(most[id(v, "firework_sparks")] > 0, "sparks fall");
        assertTrue(v.world().engine().getSystem(VfxEventPass.class).fireworks().pushed() > 0);
    }

    @Test
    void noOccasionNoDaylightNoWhistleNoFireworks() {
        MatchViewer plain = viewer(NIGHT, 7L, "friendly");
        assertEquals(0, stars(plain, run(plain, 25)), "an ordinary friendly");
        MatchViewer day = viewer(NOON, 7L, "friendly", "gala");
        assertEquals(0, stars(day, run(day, 25)), "full daylight");
        MatchViewer playing = viewer(NIGHT, 7L, "friendly", "gala");
        playing.view().setMatchState(0.5, 1, 0, 0, false);
        assertEquals(0, stars(playing, run(playing, 25)), "the match is still on");
        MatchViewer later = viewer(NIGHT, 7L, "friendly", "gala");
        later.setAtmosphere(AtmosphereContext.plain(LocalDate.of(1905, 9, 14), LocalTime.of(19, 30), "england",
                "friendly", "gala"), ERA);
        assertEquals(0, stars(later, run(later, 25)), "the era row ends in 1900");
    }

    @Test
    void theShowIsAClosedFormOfTheSeed() {
        double[] a = new double[4];
        double[] b = new double[4];
        var g = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), NIGHT, 1L).view().pitch();
        for (int i = 0; i < Fireworks.MAX_SHOTS; i++) {
            Fireworks.shot(9L, i, g, a);
            Fireworks.shot(9L, i, g, b);
            assertArrayEquals(a, b);
            assertTrue(a[0] >= Fireworks.DELAY_SECONDS && a[3] >= 0 && a[3] <= 2);
        }
        long[] prints = new long[2];
        for (int k = 0; k < 2; k++) {
            MatchViewer v = viewer(NIGHT, 9L, "friendly", "gala");
            run(v, 9);
            prints[k] = v.world().engine().getSystem(ParticlePass.class).fingerprint();
        }
        assertEquals(prints[0], prints[1], "the same match shows the same display");
        assertTrue(prints[0] != 1125899906842597L, "something is in the air");
    }

    @Test
    void theKnobSizesTheShow() {
        assertTrue(VfxCatalog.Event.valueOf("FIREWORK_ROCKET").ordinal() > 0);
        MatchViewer v = viewer(NIGHT, 7L, "friendly", "gala");
        run(v, 40);
        int shots = v.world().engine().getSystem(VfxEventPass.class).fireworks().pushed();
        int knob = (int) v.view().quality().knob(ParticlePass.MODULE, Fireworks.KNOB);
        assertEquals(2 * knob, shots, "a rocket and a burst for each shot of the knob");
    }
}
