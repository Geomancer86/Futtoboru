package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import org.junit.jupiter.api.Test;

/** A-10 view: the sim's pitch patches drawn read only, the mud seeded from the ground, the knob read from the quality. */
class PatchTintTest {

    private static final double HL = 55, HW = 36;

    @Test
    void cellsAreTheSimsOwnAndWornGroundIsMudOnAWetDay() {
        PatchTint t = new PatchTint();
        assertTrue(t.prepare(1888L, Surface.WET));
        PatchPitch.Patch[] cells = PatchPitch.layout(1888L);
        for (int r = 0; r < PatchPitch.ROWS; r++) {
            for (int c = 0; c < PatchPitch.COLS; c++) {
                Surface s = PatchPitch.surface(Surface.WET, cells[r * PatchPitch.COLS + c]);
                float want = s == Surface.MUDDY ? 1 : s == Surface.DRY ? -1 : 0;
                assertEquals(want, t.cell(c, r), "cell " + c + "," + r);
            }
        }
        assertEquals(1f, t.cell(0, PatchPitch.ROWS / 2), "the goalmouth is mud on a wet day");
        assertTrue(t.level(-HL + 1, 0, HL, HW) > 0.5f);
    }

    @Test
    void firmDaysHaveNoPatchesAndTheEdgesAreSoft() {
        assertFalse(new PatchTint().prepare(7L, Surface.DRY));
        PatchTint t = new PatchTint();
        t.prepare(1888L, Surface.WET);
        float prev = t.level(-HL, 0, HL, HW);
        float maxStep = 0;
        for (double x = -HL; x <= HL; x += 0.25) {
            float v = t.level(x, 0, HL, HW);
            maxStep = Math.max(maxStep, Math.abs(v - prev));
            prev = v;
        }
        assertTrue(maxStep < 0.3f, "blended, not stepped: " + maxStep);
        assertEquals(0f, t.level(HL + 5, 0, HL, HW), "nothing off the pitch");
    }

    @Test
    void sameGroundSameLookAndTheViewerMudFollowsTheSimsGround() {
        PatchTint a = new PatchTint();
        PatchTint b = new PatchTint();
        a.prepare(99L, Surface.MUDDY);
        b.prepare(99L, Surface.MUDDY);
        for (double x = -50; x < 50; x += 7) {
            assertEquals(a.level(x, 3, HL, HW), b.level(x, 3, HL, HW));
        }
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        frame.setPitch(new PitchGeometry(com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams.defaults1888()),
                PitchArt.Style.of1888(), 5L);
        assertEquals(5L, frame.mudSeed());
        PitchConditions ground = PatchPitch.of(new UniformPitch(Surface.WET, 0.8), 4242L, HL, HW);
        frame.setPatches((PatchPitch) ground);
        assertEquals(4242L, frame.mudSeed(), "the viewer's mud is seeded from the sim's ground");
        assertSame(ground, frame.patches());
    }

    @Test
    void theKnobIsReadFromTheQualityLevels() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select("low");
        assertEquals(0f, q.knob(MarksPass.MODULE, "patches"));
        q.select("high");
        assertTrue(q.knob(MarksPass.MODULE, "patches") > 0);
    }
}
