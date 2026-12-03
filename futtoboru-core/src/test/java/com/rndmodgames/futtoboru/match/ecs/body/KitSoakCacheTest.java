package com.rndmodgames.futtoboru.match.ecs.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** PERF-1: a dry tick skips the boot's exp, and the boot mass stays the bits the full formula gives. */
class KitSoakCacheTest {

    private static double formula(KitComponent k) {
        return k.bootMassDryKg * (1 + k.bootWetGain * (1 - StrictMath.exp(-k.exposureMin / k.bootSoakTauMin)));
    }

    @Test
    void dryAndWetTicksGiveTheFormulasBits() {
        KitComponent k = new KitComponent(0.45, 0.6, 20, Studs.values()[0], true, 0.1);
        double[] wet = {0, 0, 0.7, 0.7, 0, 0, 1, 0, 0.2, 0};
        for (int t = 0; t < 2000; t++) {
            k.soak(wet[t % wet.length], 1 / 30.0);
            assertEquals(Double.doubleToRawLongBits(formula(k)), Double.doubleToRawLongBits(k.bootMassKg), "tick " + t);
        }
    }

    @Test
    void aDryMatchKeepsTheDryBoot() {
        KitComponent k = new KitComponent(0.45, 0.6, 20, Studs.values()[0], false, 0.1);
        for (int t = 0; t < 100; t++) {
            k.soak(0, 1 / 30.0);
        }
        assertEquals(0.45, k.bootMassKg, 0);
        assertEquals(2 * 0.45, k.carriedMassKg(), 0);
    }
}
