package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.GroundPitches;
import com.rndmodgames.futtoboru.match.ecs.view.PitchMap;

/** PITCH-01b: each ground's pitch (size, slope, season wear) reaches the ECS engine, and the viewer draws the same. */
class PitchFeedTests {

    private static final LocalDateTime OCT_1888 = LocalDateTime.of(1888, 10, 6, 15, 30);
    private static final MatchWeather WET = new MatchWeather(Surface.WET, PitchConditions.RAIN);

    private static Club clubAt(String groundId, long id) {
        Stadium ground = new Stadium();
        ground.setDataId(groundId);
        Club club = new Club();
        club.setId(id);
        club.setStadium(ground);
        return club;
    }

    private static MatchFixture fixture(String groundId, MatchWeather weather) {
        return new MatchFixture("pitch:" + groundId, clubAt(groundId, 7L), clubAt(null, 8L), OCT_1888, weather, false,
                new TeamSheet(), new TeamSheet());
    }

    @Test
    void eachGroundsSizeReachesTheEngine() {
        GroundPitches.Pitch gregory = GroundPitches.shared().pitch("gregory-ground");
        assertNotNull(gregory, "Gregory Ground has a sourced size");
        MatchFixture f = fixture("gregory-ground", WET);
        PitchParams engine = new EcsMatchEngineAdapter().engineFor(f).pitchParams();
        assertEquals(gregory.lengthYd() * PitchParams.YARD, engine.lengthM(), 1e-9);
        assertEquals(gregory.widthYd() * PitchParams.YARD, engine.widthM(), 1e-9);
        // a ground with no entry plays on the old default
        PitchParams unknown = new EcsMatchEngineAdapter().engineFor(fixture("no-such-ground", WET)).pitchParams();
        assertEquals(PitchParams.DEFAULT_LENGTH_YD * PitchParams.YARD, unknown.lengthM(), 1e-9);
    }

    @Test
    void theViewerDrawsThePitchTheEnginePlaysOn() {
        int grounds = 0;
        for (String id : GroundPitches.shared().groundIds()) {
            MatchFixture f = fixture(id, WET);
            PitchGeometry simulated = new PitchGeometry(new EcsMatchEngineAdapter().engineFor(f).pitchParams());
            PitchGeometry drawn = EcsMatchEngineAdapter.pitchOf(f).geometry();
            assertTrue(PitchMap.of(simulated, drawn).identity(), id);
            grounds++;
        }
        assertTrue(grounds >= 40, "grounds " + grounds);
    }

    @Test
    void aSlopingGroundFallsTowardTheEndTheFileNames() {
        GroundPitches.Pitch town = new GroundPitches.Pitch(110, 70, GroundPitches.Toward.TOWN, 1.0,
                GroundPitches.Surface.GRASS, true);
        GroundPitches.Pitch country = new GroundPitches.Pitch(110, 70, GroundPitches.Toward.COUNTRY, 1.0,
                GroundPitches.Surface.GRASS, true);
        assertEquals(1.0 / (110 * PitchParams.YARD), EcsMatchEngineAdapter.slopeGrade(town), 1e-12);
        assertEquals(-EcsMatchEngineAdapter.slopeGrade(town), EcsMatchEngineAdapter.slopeGrade(country), 1e-12);
        assertEquals(0, EcsMatchEngineAdapter.slopeGrade(GroundPitches.Pitch.DEFAULT));
        // Leamington Road (slopes to the town end) reaches the engine's input as a fall toward EAST
        MatchFixture f = fixture("leamington-road", WET);
        EcsMatchEngineAdapter.Eleven[] sides = EcsMatchEngineAdapter.Eleven.pair(f);
        assertTrue(EcsMatchEngineAdapter.input(f, sides[0], sides[1]).slopeGrade() > 0);
    }

    @Test
    void wornTurfIsMudOnAWetDay() {
        Club home = clubAt("deepdale", 7L);
        float[] wear = new float[PatchPitch.COLS * PatchPitch.ROWS];
        int goalmouth = 3 * PatchPitch.COLS; // row 3, the WEST goalmouth
        int field = 2 * PatchPitch.COLS + 3; // an ordinary cell, worn bare
        wear[goalmouth] = 0.9f;
        wear[field] = 0.9f;
        home.getStadium().setTurf(wear);
        MatchFixture f = new MatchFixture("turf", home, clubAt(null, 8L), OCT_1888, WET, false, new TeamSheet(),
                new TeamSheet());
        boolean[] bare = EcsMatchEngineAdapter.bareOf(f);
        assertTrue(bare[goalmouth] && bare[field]);
        assertFalse(bare[PatchPitch.COLS * PatchPitch.ROWS - 1 - 3 * PatchPitch.COLS], "the fresh EAST goalmouth");

        PitchConditions ground = PatchPitch.of(new UniformPitch(Surface.WET, 0.3), 42, 50, 32, bare);
        PatchPitch patched = (PatchPitch) ground;
        double cellL = 100.0 / PatchPitch.COLS;
        double cellW = 64.0 / PatchPitch.ROWS;
        double fx = -50 + 3.5 * cellL;
        double fy = -32 + 2.5 * cellW;
        assertEquals(PatchPitch.Patch.WORN, patched.patchAt(fx, fy));
        assertEquals(Surface.MUDDY, ground.surfaceAt(fx, fy), "a bare cell is mud on a wet day");
        // the goalmouths stay worn by play however fresh the turf; a fresh ordinary cell keeps the A-10 layout
        assertEquals(PatchPitch.Patch.WORN, patched.patchAt(50 - cellL / 2, 0));
        int fresh = 2 * PatchPitch.COLS + 5;
        assertEquals(PatchPitch.layout(42)[fresh], PatchPitch.layout(42, bare)[fresh]);
        assertNotEquals(PatchPitch.Patch.WORN, PatchPitch.layout(42)[field], "the worn field cell is the turf's doing");
        // and mud slows the ball and the runners and tires them more than wet turf
        PhysicsParams p = new PhysicsParams();
        assertTrue(p.surface(Surface.MUDDY).rollDrag > p.surface(Surface.WET).rollDrag);
        assertTrue(p.body.surface(Surface.MUDDY).speedFactor < p.body.surface(Surface.WET).speedFactor);
        assertTrue(p.body.surface(Surface.MUDDY).fatigueFactor > p.body.surface(Surface.WET).fatigueFactor);
        // a dry day plays one firm surface whatever the wear
        assertTrue(PatchPitch.of(new UniformPitch(Surface.DRY, 0), 42, 50, 32, bare) instanceof UniformPitch);
    }

    @Test
    void roughTurfGoesBareSoonerThanALawn() {
        assertTrue(EcsMatchEngineAdapter.bareAt(GroundPitches.Surface.ROUGH)
                < EcsMatchEngineAdapter.bareAt(GroundPitches.Surface.GRASS));
        assertTrue(EcsMatchEngineAdapter.bareAt(GroundPitches.Surface.LAWN)
                > EcsMatchEngineAdapter.bareAt(GroundPitches.Surface.GRASS));
        assertEquals(EcsMatchEngineAdapter.BARE_WEAR, EcsMatchEngineAdapter.bareAt(GroundPitches.Surface.GRASS), 1e-12);
    }

    @Test
    void theSnapshotKeepsTheBareCellsSoAReplayPlaysTheSameGround() {
        MatchFixture f = fixture("deepdale", WET);
        EcsMatchEngineAdapter.Eleven[] s = EcsMatchEngineAdapter.Eleven.pair(f);
        boolean[] bare = new boolean[EngineSnapshot.CELLS];
        bare[0] = true;
        bare[40] = true;
        bare[EngineSnapshot.CELLS - 1] = true;
        String text = EngineSnapshot.encode(100, s[0].sheet, s[0].style, s[1].sheet, s[1].style, bare);
        assertArrayEquals(bare, EngineSnapshot.decode(text).bare());
        assertNull(EngineSnapshot.decode(EngineSnapshot.encode(100, s[0].sheet, s[0].style, s[1].sheet, s[1].style))
                .bare(), "a snapshot from before PITCH-01b");
        // the replay reads the snapshot's cells, not the ground's wear today
        Club home = clubAt("deepdale", 7L);
        home.getStadium().setTurf(new float[EngineSnapshot.CELLS]);
        MatchFixture played = new MatchFixture("snap", home, clubAt(null, 8L), OCT_1888, WET, false, new TeamSheet(),
                new TeamSheet(), null, null, null, text);
        assertArrayEquals(bare, EcsMatchEngineAdapter.bareOf(played));
    }
}
