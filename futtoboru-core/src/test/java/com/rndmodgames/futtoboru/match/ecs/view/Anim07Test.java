package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-07: shoulder-charge impact (brace, stagger, knock-back), view only. */
class Anim07Test {

    private static ContactRecord charge(int a, int b, boolean aCharged, boolean bCharged, double closing) {
        ContactRecord c = new ContactRecord();
        c.a = a;
        c.b = b;
        c.nx = 1;
        c.ny = 0;
        c.closingSpeed = closing;
        c.aCharged = aCharged;
        c.bCharged = bCharged;
        return c;
    }

    @Test
    void newCuesAreAppended() {
        assertEquals(Cue.DROPKICK.ordinal() + 1, Cue.BRACE.ordinal());
        assertEquals(Cue.BRACE.ordinal() + 1, Cue.STAGGER.ordinal());
    }

    @Test
    void chargeBracesTheChargerAndStaggersTheManCharged() {
        PoseCues cues = new PoseCues();
        KnockBack knock = new KnockBack();
        ChargeImpact.onContact(charge(3, 14, true, false, 4), cues, knock, 10.0);
        assertEquals(Cue.BRACE, cues.cue(3, 10.1));
        assertEquals(Cue.STAGGER, cues.cue(14, 10.1));
        assertTrue(knock.active(14, 10.1));
        assertTrue(!knock.active(3, 10.1), "the charger is not pushed");
        // and the other way round: B charges A
        PoseCues cues2 = new PoseCues();
        ChargeImpact.onContact(charge(3, 14, false, true, 4), cues2, new KnockBack(), 5.0);
        assertEquals(Cue.BRACE, cues2.cue(14, 5.1));
        assertEquals(Cue.STAGGER, cues2.cue(3, 5.1));
        // a plain bump (nobody charged) shows nothing
        PoseCues none = new PoseCues();
        ChargeImpact.onContact(charge(1, 2, false, false, 6), none, new KnockBack(), 1.0);
        assertEquals(Cue.NONE, none.cue(1, 1.1));
        assertEquals(Cue.NONE, none.cue(2, 1.1));
    }

    @Test
    void shoulderToShoulderBothBraceAndNobodyStaggers() {
        PoseCues cues = new PoseCues();
        KnockBack knock = new KnockBack();
        ChargeImpact.onContact(charge(3, 14, true, true, 5), cues, knock, 2.0);
        assertEquals(Cue.BRACE, cues.cue(3, 2.1));
        assertEquals(Cue.BRACE, cues.cue(14, 2.1));
        assertTrue(!knock.active(3, 2.1) && !knock.active(14, 2.1));
    }

    @Test
    void strengthScalesDurationAndKnockBack() {
        assertEquals(ChargeImpact.MIN_SECONDS, ChargeImpact.seconds(ChargeImpact.strength(0)), 1e-12);
        assertEquals(ChargeImpact.MAX_SECONDS, ChargeImpact.seconds(ChargeImpact.strength(99)), 1e-12);
        assertTrue(ChargeImpact.seconds(0.2) < ChargeImpact.seconds(0.8));
        assertTrue(ChargeImpact.knockMetres(0.2) < ChargeImpact.knockMetres(0.8));
        PoseCues soft = new PoseCues();
        PoseCues hard = new PoseCues();
        KnockBack kSoft = new KnockBack();
        KnockBack kHard = new KnockBack();
        ChargeImpact.onContact(charge(1, 2, true, false, 1), soft, kSoft, 0);
        ChargeImpact.onContact(charge(1, 2, true, false, 6), hard, kHard, 0);
        double sSoft = ChargeImpact.seconds(ChargeImpact.strength(1));
        double sHard = ChargeImpact.seconds(ChargeImpact.strength(6));
        assertEquals(Cue.STAGGER, soft.cue(2, sSoft - 0.01));
        assertEquals(Cue.NONE, soft.cue(2, sSoft + 0.01));
        assertEquals(Cue.STAGGER, hard.cue(2, sSoft + 0.01), "a hard charge staggers longer");
        assertEquals(Cue.NONE, hard.cue(2, sHard + 0.01));
        assertTrue(sSoft >= 0.4 && sHard <= 0.6 + 1e-12);
        // the frames run through the whole span whatever its length
        assertEquals(Cue.STAGGER.seconds(), soft.age(2, sSoft - 1e-9), 1e-6);
        assertEquals(Cue.STAGGER.seconds(), hard.age(2, sHard - 1e-9), 1e-6);
        double peak = (sHard / 3);
        assertTrue(kHard.offsetX(2, peak) > kSoft.offsetX(2, sSoft / 3), "a hard charge pushes further");
    }

    @Test
    void knockBackStartsAndEndsOnTheSimSpotAlongTheCharge() {
        KnockBack k = new KnockBack();
        k.start(5, 0, -2, 1.0, 10.0); // not a unit vector: still a direction
        double span = ChargeImpact.seconds(1);
        assertEquals(0, k.offsetX(5, 10.0), 1e-12);
        assertEquals(0, k.offsetY(5, 10.0), 1e-12, "no jump when it starts");
        double mid = k.offsetY(5, 10.0 + span / 3);
        assertEquals(-ChargeImpact.knockMetres(1), mid, 1e-9, "peaks along the charge");
        assertEquals(0, k.offsetX(5, 10.0 + span / 3), 1e-12);
        double prev = Double.MAX_VALUE;
        for (double t = span / 3; t < span; t += span / 50) {
            double d = Math.abs(k.offsetY(5, 10.0 + t));
            assertTrue(d <= prev + 1e-12, "it eases back, never springs");
            prev = d;
        }
        assertEquals(0, k.offsetY(5, 10.0 + span - 1e-9), 1e-6);
        assertEquals(0, k.offsetY(5, 10.0 + span + 0.5), 0.0, "back on the sim spot for good");
        assertTrue(!k.active(5, 10.0 + span + 1e-6));
    }

    @Test
    void aLongerContactDoesNotRestartARunningStagger() {
        PoseCues cues = new PoseCues();
        KnockBack knock = new KnockBack();
        ContactRecord c = charge(1, 2, true, false, 6);
        ChargeImpact.onContact(c, cues, knock, 0);
        double age = cues.age(2, 0.2);
        ChargeImpact.onContact(c, cues, knock, 0.2); // the bodies still touch next tick
        assertEquals(age, cues.age(2, 0.2), 1e-12, "the same stagger goes on");
        assertEquals(Cue.STAGGER, cues.cue(2, 0.2));
    }

    @Test
    void aMenTheSimPutsDownIsLeftToTheFall() {
        PoseCues cues = new PoseCues();
        KnockBack knock = new KnockBack();
        ContactRecord c = charge(1, 2, true, false, 6);
        c.bFall = ContactRecord.DOWN;
        ChargeImpact.onContact(c, cues, knock, 0);
        assertEquals(Cue.BRACE, cues.cue(1, 0.1));
        assertEquals(Cue.NONE, cues.cue(2, 0.1), "no stagger for a man who goes down");
        // a man already lying with a stagger running still draws the fall
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose p = new ActorSprites.Pose().clear();
            p.role = SpawnRole.HOME_PLAYER;
            p.index = 3;
            p.hasFacing = true;
            p.pixelsPerMetre = 10;
            p.cue = Cue.STAGGER;
            p.cueAge = 0.1;
            ActorSprites.Frame f = sprites.actor(p);
            assertEquals("player/stagger", f.animation);
            assertNotNull(f.sprite);
            p.down = true;
            assertEquals("player/fall", sprites.actor(p).animation, "the fall wins");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void braceAndStaggerAreBakedForPlayersAndStaggerForKeepers() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            for (int dir = 0; dir < 8; dir++) {
                ActorSprites.Pose p = new ActorSprites.Pose().clear();
                p.role = SpawnRole.HOME_PLAYER;
                p.index = 3;
                p.hasFacing = true;
                p.facing = dir * Math.PI / 4;
                p.pixelsPerMetre = 10;
                p.cue = Cue.BRACE;
                assertEquals("player/brace", sprites.actor(p).animation);
                assertNotNull(sprites.actor(p).sprite);
                p.cue = Cue.STAGGER;
                p.cueAge = 0.4;
                ActorSprites.Frame f = sprites.actor(p);
                assertEquals("player/stagger", f.animation);
                assertEquals(3, f.frame);
                p.index = 0; // the keeper
                assertEquals("keeper/stagger", sprites.actor(p).animation);
            }
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void replayPlaysTheRecordedStagger() {
        MatchWorld w = MatchViewerTest.kickedOff();
        Entity e = w.engine().getEntities().get(0);
        e.add(new BodyComponent(Team.HOME, 3, 0.4, 75, 10, 10, 0));
        ViewFrame vf = MatchViewerTest.frame();
        MatchViewer viewer = new MatchViewer(w, vf, MatchViewerTest.clock(w));
        for (int i = 0; i < 3; i++) {
            viewer.frame(1.0 / 30);
        }
        ViewTransform man = viewer.interpolation().of(e);
        IdentityComponent id = e.getComponent(IdentityComponent.class);
        vf.cues().startSpan(id.index, Cue.STAGGER, vf.viewSeconds(), 0.5);
        viewer.frame(1.0 / 30);
        viewer.frame(1.0 / 30);
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(viewer.recorder(), 2);
        viewer.startReplay(clip);
        ActorPass actors = w.engine().getSystem(ActorPass.class);
        viewer.frame(0);
        ActorSprites.Pose p = actors.pose(man, id, 1, 10);
        assertEquals(Cue.STAGGER, p.cue, "the replay shows the stagger it recorded");
        assertTrue(p.cueAge >= 0 && p.cueAge < Cue.STAGGER.seconds());
    }
}
