package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-08: heading duels (jump, header, land, hop) and the keeper's dive landing and get-up, view only. */
class Anim08Test {

    private static ActionRecord header(int actor) {
        ActionRecord r = new ActionRecord();
        r.actor = actor;
        r.outcome = ActionRecord.HEADED;
        r.intent = ActionIntent.HEADER;
        return r;
    }

    @Test
    void newCuesAreAppended() {
        assertEquals(Cue.STAGGER.ordinal() + 1, Cue.JUMP.ordinal());
        assertEquals(Cue.JUMP.ordinal() + 1, Cue.LAND.ordinal());
        assertEquals(Cue.LAND.ordinal() + 1, Cue.HEADER_LEAP.ordinal());
        assertEquals(Cue.HEADER_LEAP.ordinal() + 1, Cue.values().length);
    }

    @Test
    void aHighBallWithMenOfBothSidesUnderItIsADuel() {
        AerialDuel d = new AerialDuel();
        PoseCues cues = new PoseCues();
        // falling at 8 m/s from 3.0 m: 0.16 s from head height, inside the lead; drops 1 m on in x
        assertTrue(d.begin(0, 0, 3.0, 6, 0, -8, false));
        d.offer(3, 0, 1.2, 0.3);
        d.offer(15, 1, 0.8, -0.5);
        d.offer(7, 0, 9, 9); // far away: not in it
        assertTrue(d.contested());
        assertTrue(d.resolve(cues, 10.0));
        assertEquals(Cue.JUMP, cues.cue(3, 10.05));
        assertEquals(Cue.JUMP, cues.cue(15, 10.05));
        assertEquals(Cue.NONE, cues.cue(7, 10.05));
    }

    @Test
    void oneSideAloneOrAHeldOrFarBallIsNoDuel() {
        AerialDuel d = new AerialDuel();
        assertTrue(d.begin(0, 0, 3.0, 0, 0, -8, false));
        d.offer(3, 0, 0.5, 0);
        d.offer(4, 0, -0.5, 0);
        assertFalse(d.contested(), "two men of one side");
        assertFalse(d.begin(0, 0, 3.0, 0, 0, -8, true), "a held ball");
        assertFalse(d.begin(0, 0, 3.5, 0, 0, -2, false), "still 0.9 s from head height");
        assertFalse(d.begin(0, 0, 0.3, 0, 0, -8, false), "on the ground");
        assertFalse(d.begin(0, 0, 6.0, 0, 0, -8, false), "far over their heads");
    }

    @Test
    void theWinnerHeadsFromTheLeapAndTheLoserLands() {
        PoseCues cues = new PoseCues();
        cues.contest(3, 10.0);
        cues.contest(15, 10.0);
        double apex = 10.0 + Cue.JUMP.seconds() / 2;
        assertTrue(cues.leaping(3, apex));
        cues.onAction(header(3), false, 0, 0, apex); // the sim says man 3 won it
        assertEquals(Cue.HEADER_LEAP, cues.cue(3, apex + 0.05));
        assertEquals("header", Cue.HEADER_LEAP.anim, "the existing header frames");
        assertEquals(Cue.JUMP, cues.cue(15, apex + 0.05), "the loser is still up");
        double down = 10.0 + Cue.JUMP.seconds();
        assertEquals(Cue.LAND, cues.cue(15, down + 0.02));
        assertEquals(0.02, cues.age(15, down + 0.02), 1e-9, "the landing runs from its own start");
        assertEquals(Cue.NONE, cues.cue(15, down + Cue.LAND.seconds() + 0.01));
    }

    @Test
    void aHeaderWithoutALeapIsTheOrdinaryHeader() {
        PoseCues cues = new PoseCues();
        cues.onAction(header(4), false, 0, 0, 5.0);
        assertEquals(Cue.HEADER, cues.cue(4, 5.05));
    }

    @Test
    void theHopIsZeroAtBothEndsAndNeverNegative() {
        assertEquals(0, PoseCues.hop(Cue.JUMP, 0), 0);
        assertEquals(0, PoseCues.hop(Cue.JUMP, Cue.JUMP.seconds()), 1e-12);
        assertEquals(PoseCues.HOP_M, PoseCues.hop(Cue.JUMP, Cue.JUMP.seconds() / 2), 1e-12);
        assertEquals(PoseCues.HOP_M, PoseCues.hop(Cue.HEADER_LEAP, 0), 1e-12, "the header takes over at the apex");
        assertEquals(0, PoseCues.hop(Cue.HEADER_LEAP, Cue.HEADER_LEAP.seconds()), 0);
        assertEquals(0, PoseCues.hop(Cue.LAND, 0.1), 0);
        assertEquals(0, PoseCues.hop(Cue.NONE, 0.1), 0);
        for (double a = 0; a <= Cue.JUMP.seconds(); a += 0.01) {
            assertTrue(PoseCues.hop(Cue.JUMP, a) >= 0 && PoseCues.hop(Cue.HEADER_LEAP, a) >= 0);
        }
    }

    @Test
    void jumpAndLandAreBakedAndTheHopIsOnTheFrame() {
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
                p.role = SpawnRole.AWAY_PLAYER;
                p.index = 5;
                p.hasFacing = true;
                p.facing = dir * Math.PI / 4;
                p.pixelsPerMetre = 10;
                p.cue = Cue.JUMP;
                p.cueAge = 0;
                ActorSprites.Frame f = sprites.actor(p);
                assertEquals("player/jump", f.animation);
                assertNotNull(f.sprite);
                assertEquals(0, f.lift, 0f, "on the ground when it starts");
                p.cueAge = Cue.JUMP.seconds() / 2;
                assertEquals(PoseCues.HOP_M, sprites.actor(p).lift, 1e-6);
                p.cue = Cue.LAND;
                p.cueAge = 0.1;
                f = sprites.actor(p);
                assertEquals("player/land", f.animation);
                assertEquals(0, f.lift, 0f);
                p.cue = Cue.HEADER_LEAP;
                assertEquals("player/header", sprites.actor(p).animation);
            }
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void aKeeperDivesLandsLiesAndGetsUp_theSimStayingDownWins() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.0, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose p = keeper();
            p.diving = true;
            p.vy = 4.5;
            assertEquals("keeper/dive", sprites.actor(p).animation);

            frame.begin(0.5, 1, 0);
            sprites.begin(frame);
            p = keeper();
            p.dived = true;
            p.down = true; // the sim counts the recovery as down
            ActorSprites.Frame f = sprites.actor(p);
            assertEquals("keeper/dive_land", f.animation);
            assertEquals(0, f.frame, "the landing starts");
            frame.begin(1.0, 1, 0);
            sprites.begin(frame);
            f = sprites.actor(p);
            assertEquals("keeper/dive_land", f.animation);
            assertTrue(f.frame >= 3, "then lies");

            // the sim stands him up: the landing played backwards (the get-up approach)
            frame.begin(1.1, 1, 0);
            sprites.begin(frame);
            p = keeper();
            f = sprites.actor(p);
            assertEquals("keeper/dive_land", f.animation);
            assertEquals(3, f.frame, "starts from the lying frame");
            frame.begin(1.1 + PoseCues.GET_UP_S - 0.01, 1, 0);
            sprites.begin(frame);
            assertEquals(0, sprites.actor(p).frame);
            frame.begin(1.1 + PoseCues.GET_UP_S + 0.05, 1, 0);
            sprites.begin(frame);
            assertTrue(!"keeper/dive_land".equals(sprites.actor(p).animation), "up again");

            // sim keeps him down after the dive (a knock): the fall, not the get-up
            frame.begin(5.0, 1, 0);
            sprites.begin(frame);
            p = keeper();
            p.dived = true;
            p.down = true;
            sprites.actor(p);
            frame.begin(5.5, 1, 0);
            sprites.begin(frame);
            p = keeper();
            p.down = true;
            assertEquals("keeper/fall", sprites.actor(p).animation);
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    private static ActorSprites.Pose keeper() {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        p.key = 0;
        p.role = SpawnRole.HOME_PLAYER;
        p.index = 0;
        p.hasFacing = true;
        p.pixelsPerMetre = 10;
        return p;
    }

    @Test
    void aReplayRecordsTheSameCuesSoItPlaysTheSame() {
        PoseCues live = new PoseCues();
        live.contest(3, 2.0);
        double a = 2.0 + 0.1;
        // what ReplayBuffer stores: the ordinal and the age; the view derives the hop from them alone
        Cue stored = Cue.values()[live.cue(3, a).ordinal()];
        assertEquals(PoseCues.hop(live.cue(3, a), live.age(3, a)), PoseCues.hop(stored, live.age(3, a)), 0);
        assertEquals(Cue.JUMP, stored);
    }
}
