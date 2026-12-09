package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-06: schema 2 emitters (looks, blend, ramps, spin, trails, emissive), closed form, schema 1 unchanged. */
class VfxLooksTest {

    private static final String BASE = "\"count\":6,\"speed\":[0.5,1.5],\"up\":[1,2],\"life\":[0.8,1.2],"
            + "\"size\":[0.1,0.2],\"gravity\":9.8,\"drag\":0.5,\"grow\":0.1,\"alpha\":0.8,\"rgb\":\"FFFFFF\","
            + "\"owner\":\"gameplay\"";

    private static String catalog(int schema, String extra) {
        String map = "{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"}";
        return "{\"schemaVersion\":" + schema + ",\"emitters\":{\"e\":{" + BASE + extra + "}},\"events\":{"
                + "\"BOUNCE\":" + map + ",\"HEADER\":" + map + ",\"BREATH\":" + map + ",\"WOODWORK\":" + map
                + ",\"PUDDLE\":" + map + ",\"SLIDE\":" + map + ",\"CHARGE\":" + map + ",\"SHOT\":" + map
                + ",\"STEP_WET\":" + map + ",\"SAVE_DIVE\":" + map + "}}";
    }

    private static ParticlePass pass(String json, ViewFrame frame) {
        return new ParticlePass(frame, VfxCatalog.parse(json));
    }

    private static ViewFrame frame() {
        return new ViewFrame(GraphicsQuality.load());
    }

    /** One burst at view second 0, then the view clock moved to {@code seconds} in steps of {@code step}. */
    private static ParticlePass run(String json, double seconds, double step) {
        ViewFrame f = frame();
        ParticlePass p = pass(json, f);
        f.begin(0, 0, 0);
        f.vfx().push(VfxCatalog.Event.BOUNCE, 3, 2, 0.1, 1, 1, 0, 4242L, 0);
        p.update();
        for (double t = 0; t < seconds - 1e-9; t += step) {
            f.begin(step, 0, 0);
            p.update();
        }
        return p;
    }

    @Test
    void theShippedCatalogueIsSchemaTwoAndTheExistingEventsAreTextured() {
        VfxCatalog c = VfxCatalog.load();
        assertEquals(VfxCatalog.Look.FLAKE, c.emitter(VfxCatalog.Event.BOUNCE, VfxCatalog.Ground.WET).look);
        assertEquals(VfxCatalog.Look.DOT, c.emitter(VfxCatalog.Event.BOUNCE, VfxCatalog.Ground.DRY).look);
        assertEquals(VfxCatalog.Look.DOT, c.emitter(VfxCatalog.Event.BREATH, VfxCatalog.Ground.DRY).look);
    }

    @Test
    void schemaTwoFieldsParseWithTheirDefaults() {
        VfxCatalog plain = VfxCatalog.parse(catalog(2, ""));
        VfxCatalog.Emitter d = plain.emitter(0);
        assertEquals(VfxCatalog.Look.SQUARE, d.look);
        assertTrue(!d.additive && !d.emissive && !d.alphaRamp && !d.sizeRamp && d.spin == 0 && d.ghosts == 0);
        assertEquals(0xFFFFFF, d.rgb0);
        assertEquals(0xFFFFFF, d.rgb1);

        VfxCatalog.Emitter e = VfxCatalog.parse(catalog(2, ",\"look\":\"spark\",\"additive\":true,\"emissive\":true,"
                + "\"rgb0\":\"FFE8A0\",\"rgb1\":\"C03010\",\"alpha0\":1,\"alpha1\":0,\"size0\":1.5,\"size1\":0.2,"
                + "\"spin\":6,\"ghosts\":3,\"ghostDt\":0.05,\"light\":2")).emitter(0);
        assertEquals(VfxCatalog.Look.SPARK, e.look);
        assertTrue(e.additive && e.emissive && e.alphaRamp && e.sizeRamp);
        assertEquals(0xFFE8A0, e.rgb0);
        assertEquals(0xC03010, e.rgb1);
        assertEquals(3, e.ghosts);
        assertEquals(2f, e.light);
    }

    @Test
    void schemaOneFilesStayLoadableButMayNotUseSchemaTwoFields() {
        assertNotNull(VfxCatalog.parse(catalog(1, "")));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse(catalog(1, ",\"spin\":3")));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse(catalog(3, "")));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse(catalog(2, ",\"look\":\"star\"")));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse(catalog(2, ",\"ghosts\":99")));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse(catalog(2, ",\"alpha1\":2")));
    }

    @Test
    void aSchemaOneEmitterSpendsTheSameRandomDrawsAsAnExplicitSchemaTwoDefault() {
        String explicit = ",\"look\":\"square\",\"additive\":false,\"emissive\":false,\"spin\":0,\"ghosts\":0";
        long a = run(catalog(1, ""), 0.4, 1.0 / 60).fingerprint();
        long b = run(catalog(2, explicit), 0.4, 1.0 / 60).fingerprint();
        assertEquals(a, b);
        assertTrue(a != run(catalog(1, ""), 0.1, 1.0 / 60).fingerprint());
    }

    @Test
    void theClosedFormPathIsTheSameWhateverTheFrameRate() {
        String spinning = ",\"look\":\"flake\",\"spin\":8,\"size0\":1,\"size1\":0.3,\"rgb0\":\"FF0000\",\"rgb1\":\"0000FF\"";
        ParticlePass fine = run(catalog(2, spinning), 0.5, 1.0 / 120);
        ParticlePass coarse = run(catalog(2, spinning), 0.5, 0.25);
        assertTrue(fine.alive() > 0);
        assertEquals(fine.fingerprint(), coarse.fingerprint());
        VfxCatalog.Emitter e = fine.catalog().emitter(0);
        for (int p = 0; p < ParticlePass.POOL; p++) {
            assertEquals(fine.turn(p, 0.5, e), coarse.turn(p, 0.5, e), 1e-12);
        }
        assertTrue(fine.phase(0) >= 0 && fine.phase(0) < 1);
    }

    @Test
    void additiveAndEmissiveParticlesAreCountedApart() {
        ParticlePass plain = run(catalog(2, ""), 0.2, 1.0 / 60);
        assertTrue(plain.alive() > 0);
        assertEquals(0, plain.aliveAdditive());
        assertEquals(0, plain.aliveEmissive());
        ParticlePass add = run(catalog(2, ",\"additive\":true"), 0.2, 1.0 / 60);
        assertEquals(add.alive(), add.aliveAdditive());
        assertEquals(0, add.aliveEmissive());
        ParticlePass emi = run(catalog(2, ",\"additive\":true,\"emissive\":true"), 0.2, 1.0 / 60);
        assertEquals(emi.alive(), emi.aliveEmissive());
        assertEquals(0, emi.aliveAdditive(), "an emissive particle is the emissive pass's, not the additive one's");
    }

    @Test
    void theLooksAreGeneratedPixelsWithSoftEdges() {
        int[] size = new int[2];
        assertNull(ViewArt.lookPixels(VfxCatalog.Look.SQUARE, size));
        for (VfxCatalog.Look look : VfxCatalog.Look.values()) {
            if (look == VfxCatalog.Look.SQUARE) {
                continue;
            }
            int[] px = ViewArt.lookPixels(look, size);
            assertEquals(size[0] * size[1], px.length, look.name());
            int max = 0;
            for (int c : px) {
                max = Math.max(max, c >>> 24);
                assertEquals(0xFFFFFF, c & 0xFFFFFF, "white, tinted by the emitter");
            }
            assertTrue(max > 100, look.name() + " has visible pixels");
        }
        int[] dot = ViewArt.lookPixels(VfxCatalog.Look.DOT, size);
        assertTrue((dot[0] >>> 24) < (dot[3 * 8 + 3] >>> 24), "the dot is soft: clear at the corner, solid in the middle");
    }
}
