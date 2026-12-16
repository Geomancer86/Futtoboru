package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-09: tired men, hair and caps in the wind, and caps blown off (view only; replays show them). */
@Tag("slow") // D111: 2.0 s, over the 2 s of a per-merge test
class Anim09Test {

    private int lastA;
    private int lastB;

    private static ActorSprites.Pose man(int key) {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        p.key = key;
        p.role = SpawnRole.HOME_PLAYER;
        p.index = key;
        p.hasFacing = true;
        p.pixelsPerMetre = 10;
        return p;
    }

    @Test
    void tiredMenBendOverOnlyWhenWornOutAndPlayIsStopped() {
        assertTrue(IndexActorSprites.tired(0.2));
        assertFalse(IndexActorSprites.tired(0.9));
        assertTrue(IndexActorSprites.cadence(true) < IndexActorSprites.cadence(false));
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose p = man(5);
            p.tired = true;
            p.stopped = true;
            assertEquals("player/tired", sprites.actor(p).animation);
            p = man(5);
            p.tired = true; // play runs: he stands as any man
            assertEquals("player/idle", sprites.actor(p).animation);
            p = man(5);
            p.stopped = true; // fresh
            assertEquals("player/idle", sprites.actor(p).animation);
            p = man(5);
            p.tired = true;
            p.stopped = true;
            p.vx = 6;
            assertEquals("player/run", sprites.actor(p).animation, "a tired man running still runs");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void aTiredManRunsALittleSlower() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            int fresh = 0;
            int worn = 0;
            for (int i = 0; i < 40; i++) {
                frame.begin(0.1, 1, i);
                sprites.begin(frame);
                ActorSprites.Pose a = man(3);
                a.vx = 4;
                ActorSprites.Pose b = man(4);
                b.vx = 4;
                b.tired = true;
                int fa = sprites.actor(a).frame;
                int fb = sprites.actor(b).frame;
                if (i > 0) {
                    fresh += (fa - lastA + 16) % 8;
                    worn += (fb - lastB + 16) % 8;
                }
                lastA = fa;
                lastB = fb;
            }
            assertTrue(worn < fresh, "worn " + worn + " fresh " + fresh);
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void hairAndCapsSwayWithTheWindDirectionAndStrength() {
        assertEquals(0f, HairSway.hair(0, 0, 3.0, 4));
        assertEquals(0f, HairSway.hair(Double.NaN, Double.NaN, 3.0, 4));
        float east = HairSway.hair(5, 0, 1.0, 4);
        float west = HairSway.hair(-5, 0, 1.0, 4);
        assertTrue(east > 0, "blown east: " + east);
        assertTrue(west < 0, "blown west: " + west);
        assertTrue(Math.abs(HairSway.hair(9, 0, 1.0, 4)) > Math.abs(HairSway.hair(2, 0, 1.0, 4)), "stronger, further");
        assertTrue(Math.abs(HairSway.hair(60, 0, 1.0, 4)) <= HairSway.MAX_LEAN + HairSway.FLUTTER + 1e-6);
        assertEquals(east * 0.5f, HairSway.cap(east), 1e-6);
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose p = man(5);
            p.windX = 6;
            p.windY = 0;
            float blownEast = sprites.actor(p).hairDx;
            p = man(5);
            p.windX = -6;
            p.windY = 0;
            float blownWest = sprites.actor(p).hairDx;
            p = man(5);
            assertEquals(0f, sprites.actor(p).hairDx, "unknown wind: no sway");
            assertTrue(blownEast > 0 && blownWest < 0, blownEast + " / " + blownWest);
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    private static int lostAfter(long seed, double wind, int men, double seconds) {
        CapWind caps = new CapWind();
        for (int i = 0; i < men; i++) {
            caps.note(i % 2, 1 + i / 2, 10 * i, 0, 0, 0, 0x303030);
        }
        for (double t = 0; t <= seconds; t += 1.0 / 30) {
            caps.update(t, wind, 0, seed);
        }
        return caps.lostCount();
    }

    @Test
    void capsGoOnlyInStrongGustsAndRarely() {
        assertEquals(0, lostAfter(7, 2.0, 22, 5400), "a breeze takes nothing");
        assertEquals(0, lostAfter(7, Double.NaN, 22, 5400), "a still day takes nothing");
        int minute = lostAfter(7, 9.0, 22, 60);
        assertTrue(minute <= 2, "one minute of gale, 22 caps: " + minute);
        int match = lostAfter(7, 9.0, 4, 5400);
        assertTrue(match < 4, "a whole match of gale, 4 caps: " + match);
    }

    @Test
    void whichCapsGoIsDeterministicPerMatchAndIndependentOfTheFrameRate() {
        assertEquals(lostAfter(1888, 9.0, 8, 5400), lostAfter(1888, 9.0, 8, 5400));
        CapWind a = new CapWind();
        CapWind b = new CapWind();
        for (int i = 0; i < 8; i++) {
            a.note(i % 2, 1 + i / 2, 0, 0, 0, 0, 1);
            b.note(i % 2, 1 + i / 2, 0, 0, 0, 0, 1);
        }
        for (double t = 0; t <= 5400; t += 1.0 / 30) {
            a.update(t, 9, 0, 1888);
        }
        for (double t = 0; t <= 5400; t += 1.0 / 144) {
            b.update(t, 9, 0, 1888);
        }
        for (int i = 0; i < 8; i++) {
            assertEquals(a.bare(i % 2, 1 + i / 2), b.bare(i % 2, 1 + i / 2), "man " + i);
        }
        int differing = 0;
        for (long seed = 1; seed <= 6; seed++) {
            differing += lostAfter(seed, 9.0, 8, 5400) != lostAfter(1888, 9.0, 8, 5400) ? 1 : 0;
        }
        assertTrue(differing > 0, "another match, other caps");
    }

    @Test
    void aLostCapStaysLostAndTumblesToRestDownwind() {
        CapWind caps = new CapWind();
        caps.note(0, 4, 10, 5, 0, 0, 0x303030);
        caps.blowNow(0, 4, 100.0, 8, 0);
        assertTrue(caps.bare(0, 4));
        assertFalse(caps.bare(0, 5));
        int i = 4;
        double x0 = caps.tumbleX(i, 100.0);
        double x1 = caps.tumbleX(i, 101.0);
        double xEnd = caps.tumbleX(i, 100 + CapWind.TUMBLE_S);
        assertEquals(10, x0, 1e-9);
        assertTrue(x1 > x0 && xEnd > x1, "downwind");
        assertTrue(xEnd - 10 > 1 && xEnd - 10 < 8, "a few metres: " + (xEnd - 10));
        assertEquals(xEnd, caps.tumbleX(i, 5000), 1e-9, "and lies there for the rest of the match");
        assertEquals(0, caps.tumbleZ(i, 5000), 1e-9);
        caps.note(0, 4, 50, 50, 0, 0, 1); // noting him again does not give it back or move it
        caps.update(200, 20, 0, 1);
        assertTrue(caps.bare(0, 4));
        assertEquals(1, caps.lostCount());
        assertEquals(xEnd, caps.tumbleX(i, 5000), 1e-9);
    }

    @Test
    void aBareMansSpriteHasNoCap() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose keeper = new ActorSprites.Pose().clear();
            keeper.key = 0;
            keeper.role = SpawnRole.HOME_PLAYER;
            keeper.index = 0;
            keeper.pixelsPerMetre = 10;
            ActorSprites.Frame f = sprites.actor(keeper);
            assertTrue(f.capped);
            assertNotNull(f.cap, "keepers wear caps");
            keeper.bare = true;
            f = sprites.actor(keeper);
            assertTrue(f.capped);
            assertNull(f.cap, "bare-headed");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void aReplayShowsTheBareHeadAndTheWornOutMan() {
        MatchWorld w = MatchViewerTest.kickedOff();
        Entity e = w.engine().getEntities().get(0);
        BodyComponent body = new BodyComponent(Team.HOME, 3, 0.4, 75, 10, 10, 0);
        e.add(body);
        AthleteComponent athlete = AthleteComponent.from(AthleteInputs.stub(Position.HALF_BACK), new BodyParams());
        athlete.reserve = 0.1;
        e.add(athlete);
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        viewer.view().capWind().blowNow(0, 3, 0, 8, 0);
        long target = w.tickCount() + 5;
        while (w.tickCount() < target) {
            viewer.frame(1.0 / 30);
        }
        ViewTransform man = viewer.interpolation().of(e);
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(viewer.recorder(), 3);
        viewer.startReplay(clip);
        ActorPass actors = w.engine().getSystem(ActorPass.class);
        IdentityComponent id = e.getComponent(IdentityComponent.class);
        viewer.frame(0);
        ActorSprites.Pose p = actors.pose(man, id, 3, 10);
        assertTrue(p.bare, "the replay shows him bare-headed");
        assertTrue(p.tired, "and worn out");
    }
}
