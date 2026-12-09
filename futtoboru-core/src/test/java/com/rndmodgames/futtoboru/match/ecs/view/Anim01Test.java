package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites.Motion;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-01: which new pose each state picks (pure rules, then through the baked sheets) and the replay state restore. */
class Anim01Test {

    private static final double FALL_S = 4 / 6.0;

    private static ActionRecord action(int outcome, ActionIntent intent, int actor, int team, long tick) {
        ActionRecord r = new ActionRecord();
        r.outcome = outcome;
        r.intent = intent;
        r.actor = actor;
        r.team = team;
        r.tick = tick;
        return r;
    }

    @Test
    void slowMenWalkWithHysteresisAndTheManWithTheBallDribbles() {
        assertEquals(Motion.WALK, IndexActorSprites.motion(false, 1.2, false, 0, false, 0, FALL_S, false, false));
        assertEquals(Motion.RUN, IndexActorSprites.motion(false, 2.1, false, 0, false, 0, FALL_S, false, false));
        assertEquals(Motion.WALK, IndexActorSprites.motion(false, 2.1, false, 0, false, 0, FALL_S, false, true),
                "a walker keeps walking up to the leave speed (no flicker at the edge)");
        assertEquals(Motion.RUN, IndexActorSprites.motion(false, 2.6, false, 0, false, 0, FALL_S, false, true));
        assertEquals(Motion.DRIBBLE, IndexActorSprites.motion(false, 5, false, 0, false, 0, FALL_S, true, false));
        assertEquals(Motion.CHARGE, IndexActorSprites.motion(false, 5, false, 0, true, 0, FALL_S, true, false));
        assertEquals(Motion.IDLE, IndexActorSprites.motion(false, 0.1, false, 0, false, 0, FALL_S, true, true));
        assertEquals("player/walk", IndexActorSprites.animationName(Motion.WALK, false, false, 4));
        assertEquals("player/dribble", IndexActorSprites.animationName(Motion.DRIBBLE, false, false, 4));
        assertEquals("keeper/walk", IndexActorSprites.animationName(Motion.WALK, false, true, 0));
        assertEquals("keeper/run", IndexActorSprites.animationName(Motion.DRIBBLE, false, true, 0));
    }

    @Test
    void dribblingNeedsTheBallKnownCloseAndOnTheGround() {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        assertFalse(IndexActorSprites.dribbling(p), "no ball known: never");
        p.ballKnown = true;
        p.ballX = 0.6;
        assertTrue(IndexActorSprites.dribbling(p));
        p.ballZ = 2;
        assertFalse(IndexActorSprites.dribbling(p), "a ball in the air is not at his feet");
        p.ballZ = 0;
        p.ballX = 3;
        assertFalse(IndexActorSprites.dribbling(p));
    }

    @Test
    void firstTouchBounceTackleAndHackCues() {
        ActionRecord touch = action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 3, 0, 100);
        assertEquals(Cue.NONE, PoseCues.forAction(touch, false, 0), "a gentle touch is just running");
        touch.incomingSpeed = PoseCues.TRAP_SPEED_MPS + 1;
        assertEquals(Cue.TRAP, PoseCues.forAction(touch, false, 0), "a fast ball cushioned: first touch");
        assertEquals(Cue.TRAP, PoseCues.forAction(touch, true, 0), "ANIM-02: a keeper cushions a fast ball too");
        assertEquals(Cue.BOUNCE, PoseCues.forAction(action(ActionRecord.BOUNCED, ActionIntent.DRIBBLE_TOUCH, 0, 0, 1),
                true, 0));

        PoseCues cues = new PoseCues();
        cues.onAction(action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 3, 0, 100), false, 0, 0, 10.0);
        assertEquals(Cue.NONE, cues.cue(3, 10.0));
        // an opponent plays the ball within the window: a tackle
        cues.onAction(action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 14, 1, 110), false, 0, 0, 10.4);
        assertEquals(Cue.TACKLE, cues.cue(14, 10.4));
        assertEquals(Cue.NONE, cues.cue(14, 10.4 + Cue.TACKLE.seconds() + 0.01), "it ends by itself");
        // too late, or a team-mate: no tackle
        cues.onAction(action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 15, 0, 111), false, 0, 0, 10.5);
        cues.onAction(action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 16, 1, 111 + PoseCues.TACKLE_WINDOW_TICKS + 1),
                false, 0, 0, 12);
        assertEquals(Cue.NONE, cues.cue(16, 12));

        LawRecord foul = new LawRecord();
        foul.type = LawRecord.FOUL;
        foul.foulKind = LawRecord.FOUL_FROM_BEHIND;
        foul.offender = 7;
        cues.onLaw(foul, 20);
        assertEquals(Cue.TACKLE, cues.cue(7, 20.1), "the hack behind a from-behind foul");
        foul.offender = 8;
        foul.foulKind = LawRecord.FOUL_KEEPER_CHARGE;
        cues.onLaw(foul, 20);
        assertEquals(Cue.NONE, cues.cue(8, 20.1));
    }

    @Test
    void claimsAreAppealsAndTheArmStaysUpAMoment() {
        LawRecord r = new LawRecord();
        r.type = LawRecord.DISPUTED_GOAL;
        assertFalse(PoseCues.claim(r), "nobody claimed");
        r.appealed = true;
        r.appealingTeam = 1;
        assertTrue(PoseCues.claim(r));
        r.type = LawRecord.GOAL;
        assertFalse(PoseCues.claim(r), "a plain goal is not a claim");
        PoseCues cues = new PoseCues();
        cues.start(4, Cue.APPEAL, Double.NaN, 5.0);
        assertEquals(Cue.APPEAL, cues.cue(4, 5.9));
        assertTrue(Cue.APPEAL.seconds() > (double) Cue.APPEAL.frames / Cue.APPEAL.fps, "the last frame is held");
        assertEquals(Cue.NONE, cues.cue(4, 5.0 + Cue.APPEAL.seconds() + 0.01));
        assertEquals(Cue.TACKLE.ordinal() + 2, Cue.BOUNCE.ordinal(), "new cues are appended (replay stores ordinals)");
    }

    @Test
    void theSideThatConcededIsDejectedButNotTheScorersOrTheKeeper() {
        GoalMoment m = new GoalMoment();
        assertFalse(m.dejected(Team.AWAY, 5, 0), "no goal yet");
        MatchEvent goal = new MatchEvent(1L, 100, MatchEventType.GOAL, Team.HOME, 9, -1, 52.0, 0.0, 0);
        assertTrue(m.onEvent(goal, 10.0, null));
        assertTrue(m.dejected(Team.AWAY, 5, 11.0));
        assertFalse(m.dejected(Team.AWAY, 0, 11.0), "the keeper is not asked to droop");
        assertFalse(m.dejected(Team.HOME, 5, 11.0), "the scorers celebrate");
        assertFalse(m.dejected(Team.AWAY, 5, 10.0 + GoalMoment.DEJECTED_S + 0.1), "it passes");
    }

    // ---- through the baked sheets ----------------------------------------------------------------------------------

    private static ActorSprites.Pose man(int key, boolean keeper) {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        p.key = key;
        p.role = SpawnRole.HOME_PLAYER;
        p.index = keeper ? 0 : key;
        p.hasFacing = true;
        p.pixelsPerMetre = 10;
        return p;
    }

    @Test
    void everyNewAnimationIsPlayedFromTheBakedSheets() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);

            ActorSprites.Pose p = man(5, false);
            p.vx = 1.2;
            assertEquals("player/walk", sprites.actor(p).animation);
            p.vx = 6;
            p.ballKnown = true;
            p.ballX = p.x + 0.5;
            assertEquals("player/dribble", sprites.actor(p).animation);

            for (Cue c : new Cue[] { Cue.TRAP, Cue.TACKLE, Cue.APPEAL }) {
                p = man(6, false);
                p.cue = c;
                p.cueAge = 0.2;
                ActorSprites.Frame f = sprites.actor(p);
                assertEquals("player/" + c.anim, f.animation);
                assertNotNull(f.sprite);
            }
            p = man(7, false);
            p.dejected = true;
            assertEquals("player/dejected", sprites.actor(p).animation);
            p.vx = 5;
            assertEquals("player/run", sprites.actor(p).animation, "a man running back is not drooping");

            p = man(0, true);
            p.vx = 1.0;
            assertEquals("keeper/walk", sprites.actor(p).animation);
            p = man(0, true);
            p.holding = true;
            assertEquals("keeper/bounce", sprites.actor(p).animation);
            p = man(0, true);
            p.cue = Cue.BOUNCE;
            assertEquals("keeper/bounce", sprites.actor(p).animation);
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void aReplayDoesNotLeaveItsLastFacingBehind() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            ActorSprites.Pose p = man(5, false);
            p.vx = 6;
            assertEquals(2, sprites.actor(p).direction, "running east, live");

            frame.setReplaying(true);
            sprites.begin(frame);
            p = man(5, false);
            p.vx = -6;
            assertEquals(6, sprites.actor(p).direction, "the replay shows him running west");

            frame.setReplaying(false);
            sprites.begin(frame);
            p = man(5, false);
            assertEquals(2, sprites.actor(p).direction, "standing again after the replay: his live facing, not the replay's");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }
}
