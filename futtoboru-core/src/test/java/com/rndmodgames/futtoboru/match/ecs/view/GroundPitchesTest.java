package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * PITCH-01a: every ground has a pitch within the 1888 Laws; the viewer's pitch is the venue's (neutral venue
 * included); the simulated men are scaled into the drawn pitch (corners onto corners); slope shades only a sloped pitch.
 */
class GroundPitchesTest {

    private static Set<String> coreGrounds() throws IOException {
        try (InputStream in = GroundPitchesTest.class.getClassLoader().getResourceAsStream(GroundPitches.GROUNDS_PATH)) {
            return GroundPitches.groundIds(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyGroundHasAPitchWithinTheLaws() throws IOException {
        GroundPitches pitches = GroundPitches.shared();
        Set<String> grounds = coreGrounds();
        assertEquals(74, grounds.size()); // 43 of 1888-89 + 11 Scottish League grounds (SCO-1890) + 19 league-less Scottish (PACK-89) + Wembley (CUP65-02)
        int placeholder = 0;
        int sloped = 0;
        for (String id : grounds) {
            GroundPitches.Pitch p = pitches.pitch(id);
            assertNotNull(p, id + " has no pitch entry");
            assertTrue(p.lengthYd() >= 100 && p.lengthYd() <= 200, id + " length " + p.lengthYd());
            assertTrue(p.widthYd() >= 50 && p.widthYd() <= 100, id + " width " + p.widthYd());
            assertNotNull(p.geometry(), id);
            placeholder += p.placeholder() ? 1 : 0;
            sloped += p.sloped() ? 1 : 0;
        }
        assertTrue(placeholder > 0 && placeholder < grounds.size(), "some sourced, some placeholder: " + placeholder);
        assertTrue(sloped >= 3, "the grounds the history says slope: " + sloped);
        assertEquals(110, pitches.pitch("olive-grove").lengthYd(), "sourced: 110 x 70 yd");
        assertEquals(70, pitches.pitch("olive-grove").widthYd());
        assertEquals(115, pitches.pitch("gregory-ground").lengthYd(), "sourced: 115 x 75 yd");
        assertFalse(pitches.pitch("anfield").sloped(), "sourced: perfectly level");
        assertTrue(pitches.pitch("wellington-road").sloped(), "sourced: sloped away from one goal");
    }

    @Test
    void aSizeOutsideTheLawsOrAnUnknownGroundIsRejected() {
        Set<String> known = Set.of("a");
        String bad = "{\"schemaVersion\":1,\"grounds\":{\"a\":{\"lengthYd\":90,\"widthYd\":70}}}";
        assertThrows(IllegalArgumentException.class, () -> GroundPitches.parse(bad, known));
        String wide = "{\"schemaVersion\":1,\"grounds\":{\"a\":{\"lengthYd\":110,\"widthYd\":101}}}";
        assertThrows(IllegalArgumentException.class, () -> GroundPitches.parse(wide, known));
        String unknown = "{\"schemaVersion\":1,\"grounds\":{\"b\":{\"lengthYd\":110,\"widthYd\":70}}}";
        assertThrows(IllegalArgumentException.class, () -> GroundPitches.parse(unknown, known));
        String ok = "{\"schemaVersion\":1,\"grounds\":{\"a\":{\"lengthYd\":120,\"widthYd\":80,"
                + "\"slope\":{\"toward\":\"town\",\"fallM\":1.0},\"surface\":\"sandy\"}}}";
        GroundPitches.Pitch p = GroundPitches.parse(ok, known).pitch("a");
        assertEquals(1.0, p.signedFallM(), "falls to the right (town) end");
        assertEquals(PitchArt.Turf.DRY, PitchStyles.of(p).turf());
    }

    @Test
    void theMatchesVenueDecidesTheDrawnPitchNeutralVenueIncluded() {
        GroundPitches pitches = GroundPitches.shared();
        Stadium deepdale = ground("deepdale");
        Stadium oval = ground("kennington-oval");
        Map<String, Stadium> byId = Map.of("deepdale", deepdale, "kennington-oval", oval);
        GroundPitches.Pitch home = pitches.forMatch(false, null, byId::get, deepdale);
        assertSame(pitches.pitch("deepdale"), home);
        GroundPitches.Pitch neutral = pitches.forMatch(true, "kennington-oval", byId::get, deepdale);
        assertSame(pitches.pitch("kennington-oval"), neutral, "a neutral venue uses its own pitch");
        assertSame(home, pitches.forMatch(true, "nowhere", byId::get, deepdale), "an unknown venue falls to the home ground");
        assertSame(GroundPitches.Pitch.DEFAULT, pitches.forMatch(false, null, byId::get, null), "no ground: the old default");
        assertSame(GroundPitches.Pitch.DEFAULT, pitches.forMatch(false, null, byId::get, ground("not-a-ground")));
        assertEquals(PitchParams.DEFAULT_LENGTH_YD, GroundPitches.Pitch.DEFAULT.lengthYd());
        assertEquals(PitchArt.Style.of1888(), PitchStyles.of(GroundPitches.Pitch.DEFAULT), "the default pitch looks as before");
    }

    private static Stadium ground(String id) {
        Stadium s = new Stadium();
        s.setDataId(id);
        s.setName(id);
        return s;
    }

    @Test
    void simCornersLandOnTheDrawnCorners() {
        PitchGeometry sim = new PitchGeometry(PitchParams.defaults1888());
        PitchGeometry drawn = new PitchGeometry(PitchParams.laws1888(130, 55));
        PitchMap map = PitchMap.of(sim, drawn);
        assertFalse(map.identity());
        assertEquals(drawn.halfLength(), map.x(sim.halfLength()), 1e-9);
        assertEquals(-drawn.halfLength(), map.x(-sim.halfLength()), 1e-9);
        assertEquals(drawn.halfWidth(), map.y(sim.halfWidth()), 1e-9);
        assertEquals(-drawn.halfWidth(), map.y(-sim.halfWidth()), 1e-9);
        assertEquals(0, map.x(0), 1e-12, "the centre spot stays");
        assertSame(PitchMap.IDENTITY, PitchMap.of(sim, new PitchGeometry(PitchParams.defaults1888())));
        assertSame(PitchMap.IDENTITY, PitchMap.of(null, drawn));
    }

    @Test
    void theInterpolationPassPutsTheMenOnTheDrawnTurf() {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, 0),
                RandomSource.seeded(1888L).fork("match:pitchmap"));
        MatchSystems.installSimulation(w);
        Entity player = w.spawn(SpawnRole.HOME_PLAYER);
        BodyComponent body = new BodyComponent(Team.HOME, 0, 0.4, 75, 0, 0, 0);
        player.add(body);
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        PitchGeometry sim = new PitchGeometry(PitchParams.defaults1888());
        PitchGeometry drawn = new PitchGeometry(PitchParams.laws1888(125, 60));
        frame.setSimPitch(sim);
        frame.setPitch(drawn, PitchArt.Style.of1888(), 1);
        InterpolationPass pass = w.addDrawPass(new InterpolationPass(w, new BodyPose()).mapInto(frame));
        double[][] corners = { { sim.halfLength(), sim.halfWidth() }, { -sim.halfLength(), sim.halfWidth() },
                { sim.halfLength(), -sim.halfWidth() }, { -sim.halfLength(), -sim.halfWidth() } };
        for (double[] c : corners) {
            body.x = c[0];
            body.y = c[1];
            w.tick();
            frame.begin(1.0 / 60, 1.0, w.tickCount());
            pass.draw(frame);
            ViewTransform t = pass.of(player);
            assertEquals(Math.signum(c[0]) * drawn.halfLength(), t.x, 1e-3, "x on the drawn goal line");
            assertEquals(Math.signum(c[1]) * drawn.halfWidth(), t.y, 1e-3, "y on the drawn touchline");
        }
        // no sim pitch set: positions pass through
        ViewFrame plain = new ViewFrame(GraphicsQuality.load());
        plain.setPitch(drawn, PitchArt.Style.of1888(), 1);
        assertTrue(plain.pitchMap().identity());
    }

    @Test
    void slopeShadesOnlyASlopedPitch() {
        GroundPitches pitches = GroundPitches.shared();
        GroundPitches.Pitch flat = pitches.pitch("anfield");
        GroundPitches.Pitch slope = pitches.pitch("wellington-road");
        PitchArt flatArt = new PitchArt(flat.geometry(), PitchStyles.of(flat));
        PitchArt flatAgain = new PitchArt(flat.geometry(), PitchStyles.of(flat).withSlope(0));
        assertArrayEquals(flatAgain.rgb, flatArt.rgb, "a level ground has no slope bands");
        assertEquals(0, PitchStyles.of(flat).slopeFallM(), "level");
        PitchArt noSlope = new PitchArt(slope.geometry(), PitchStyles.of(slope).withSlope(0));
        PitchArt withSlope = new PitchArt(slope.geometry(), PitchStyles.of(slope));
        assertNotEquals(PitchStyles.of(slope).slopeFallM(), 0.0);
        assertFalse(java.util.Arrays.equals(noSlope.rgb, withSlope.rgb), "slope bands change the picture");
    }

    /** D31: a bounce at a sim corner is thrown up at the drawn corner on a non-default pitch (VfxEventPass maps it). */
    @Test
    void aContactAtASimCornerDrawsAtTheDrawnCorner() {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, 0),
                RandomSource.seeded(1888L).fork("match:pitchmap-vfx"));
        com.rndmodgames.futtoboru.match.ecs.ball.BallComponent ball =
                com.rndmodgames.futtoboru.match.ecs.ball.BallComponent.atRest(0, 0, w.params().ballDryMassKg);
        w.spawn(SpawnRole.BALL).add(ball);
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        PitchGeometry sim = new PitchGeometry(PitchParams.defaults1888());
        PitchGeometry drawn = new PitchGeometry(PitchParams.laws1888(125, 60));
        frame.setSimPitch(sim);
        frame.setPitch(drawn, PitchArt.Style.of1888(), 1);
        InterpolationPass pass = w.addDrawPass(new InterpolationPass(w, new BallPose()).mapInto(frame));
        VfxEventPass events = w.addDrawPass(new VfxEventPass(frame, pass));
        w.tick();
        frame.begin(1.0 / 60, 1.0, w.tickCount());
        pass.draw(frame);
        events.draw(frame); // the first look sets the contact counter
        ball.contactX = sim.halfLength();
        ball.contactY = -sim.halfWidth();
        ball.vx = 6;
        ball.vz = 4;
        ball.groundContacts++;
        w.tick();
        frame.begin(1.0 / 60, 1.0, w.tickCount());
        pass.draw(frame);
        events.draw(frame);
        VfxEvents queue = frame.vfx();
        boolean found = false;
        for (int k = 0; k < queue.size(); k++) {
            int slot = queue.slot(k);
            if (queue.event(slot) == VfxCatalog.Event.BOUNCE) {
                found = true;
                assertEquals((float) drawn.halfLength(), queue.x(slot), 1e-3, "the drawn goal line");
                assertEquals((float) -drawn.halfWidth(), queue.y(slot), 1e-3, "the drawn touchline");
            }
        }
        assertTrue(found, "the landing threw up a bounce");
    }
}
