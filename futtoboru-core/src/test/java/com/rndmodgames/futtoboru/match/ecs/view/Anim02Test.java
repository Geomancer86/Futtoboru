package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-02: the trainers who help a downed man off, the keeper's new frames, the umpires' flags and the referee's signal. */
class Anim02Test {

    private static final double DT = 1.0 / 30;

    @Test
    void aTrainerWalksOnKneelsHelpsTheManOffAndGoesBack() {
        TrainerLife life = new TrainerLife();
        life.setPitch(55, 35);
        double homeX = life.x(0);
        double restY = life.y(0);
        assertEquals(35 + TrainerLife.BEHIND_M, restY, 1e-9);
        assertEquals(TrainerLife.IDLE, life.anim(0));
        // a man of the home side lies off at (10, -20): the far touchline is 55 m away, the near one is 15
        double mx = 10;
        double my = -20;
        double t = 0;
        boolean attended = false;
        for (; t < 40 && !attended; t += DT) {
            life.update(DT, 0, 7, mx, my, false);
            attended = life.anim(0) == TrainerLife.ATTEND;
        }
        assertTrue(attended, "he reaches the man and kneels");
        assertEquals(mx, life.x(0), 1.0);
        assertEquals(my, life.y(0), 1.5);
        assertTrue(life.onPitchTrip(0));
        assertEquals(TrainerLife.IDLE, life.anim(1), "the other trainer stays at his spot");
        assertEquals(TrainerLife.AWAY_X, life.x(1), 1e-9);
        // helped off: the man now lies beyond the line, the trainer is with him a moment, then back
        double offY = -(35 + 2.5);
        boolean withHim = false;
        for (int i = 0; i < (int) (30 / DT) && !withHim; i++) { // helped at TrainerLife.HELPED_MPS
            life.update(DT, 0, 7, mx, offY, true);
            withHim = Math.abs(life.y(0) - (offY + TrainerLife.BESIDE_M)) < 0.01;
        }
        assertTrue(withHim, "he walks off alongside the man");
        for (int i = 0; i < (int) (TrainerLife.STAY_S / DT) + 5; i++) {
            life.update(DT, 0, 7, mx, offY, true);
        }
        assertTrue(life.seen(7), "the man has been seen to");
        for (int i = 0; i < 60 / DT && life.onPitchTrip(0); i++) {
            life.update(DT, 0, -1, 0, 0, false);
        }
        assertFalse(life.onPitchTrip(0));
        assertEquals(homeX, life.x(0), 1e-9);
        assertEquals(restY, life.y(0), 1e-9);
    }

    @Test
    void aPausedViewHoldsTheTrainerStill() {
        TrainerLife life = new TrainerLife();
        life.setPitch(55, 35);
        life.update(0, 1, 3, 0, 20, false);
        life.update(0, 1, 3, 0, 20, false);
        assertEquals(TrainerLife.AWAY_X, life.x(1), 1e-9);
        life.update(1.0, 1, 3, 0, 20, false);
        assertTrue(life.x(1) != TrainerLife.AWAY_X || life.y(1) != 35 + TrainerLife.BEHIND_M);
        assertEquals(TrainerLife.WALK, life.anim(1));
    }

    @Test
    void theViewerSendsTheTrainerToAManTheSimulationHelpsOffAndTheReplayKeepsHisTrack() {
        MatchWorld w = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        Entity man = w.engine().getEntities().get(5);
        BodyComponent body = new BodyComponent(Team.HOME, 5, 0.4, 75, 10, -20, 0);
        InjuryComponent injury = new InjuryComponent();
        man.add(body);
        man.add(injury);
        injury.injure(InjuryComponent.OFF, 900, 30);
        TrainerLife life = viewer.view().trainers();
        viewer.frame(DT);
        double restY = life.y(0);
        double farthest = 0;
        boolean attended = false;
        long target = w.tickCount() + 28 * 30;
        while (w.tickCount() < target) {
            if (w.tickCount() == 20 * 30 && !injury.carriedOff) {
                // what LocomotionSystem does after carryOffSeconds: laid down beyond the touchline
                injury.carriedOff = true;
                body.y = -(restY + 2);
            }
            viewer.frame(DT);
            farthest = Math.max(farthest, restY - life.y(0));
            attended |= life.anim(0) == TrainerLife.ATTEND;
        }
        assertTrue(farthest > 5, "the home trainer walked on to him");
        assertTrue(attended);
        assertEquals(TrainerLife.IDLE, life.anim(1));
        ReplayBuffer ring = viewer.recorder();
        assertTrue(ring.hasTrainers(), "the trainers' positions are recorded with the frames");
        boolean moved = false;
        for (int k = 0; k < ring.size(); k++) {
            moved |= ring.trainerAt(k, 0, ReplayBuffer.T_Y) < restY - 1;
        }
        assertTrue(moved);
        ReplayBuffer copy = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        copy.copyFrom(ring);
        for (int k = 0; k < ring.size(); k += 17) {
            assertEquals(ring.trainerAt(k, 0, ReplayBuffer.T_Y), copy.trainerAt(k, 0, ReplayBuffer.T_Y));
            assertEquals(ring.trainerAt(k, 0, ReplayBuffer.T_ANIM), copy.trainerAt(k, 0, ReplayBuffer.T_ANIM));
        }
    }

    @Test
    void theRefereeSignalsAfterTheDecisionAndTheUmpireFlagsAtOnce() {
        PoseCues cues = new PoseCues();
        cues.startLater(0, Cue.SIGNAL, 10.0, PoseCues.SIGNAL_DELAY_S);
        assertEquals(Cue.NONE, cues.cue(0, 10.2), "nothing shows before the delay");
        assertEquals(Cue.SIGNAL, cues.cue(0, 10.0 + PoseCues.SIGNAL_DELAY_S + 0.01));
        assertEquals(Cue.NONE, cues.cue(0, 10.5 + Cue.SIGNAL.seconds()));
        cues.start(1, Cue.FLAG, Double.NaN, 20.0);
        assertEquals(Cue.FLAG, cues.cue(1, 20.0));
        assertEquals(Cue.FLAG, cues.cue(1, 21.4), "the flag stays up a moment");

        LawRecord r = new LawRecord();
        r.type = LawRecord.OFFSIDE;
        assertFalse(PoseCues.decision(r), "play goes on: no decision");
        r.restartType = 1;
        assertTrue(PoseCues.decision(r));
        r.type = LawRecord.OUT_OF_PLAY;
        assertFalse(PoseCues.decision(r), "a throw-in is not signalled");
        r.type = LawRecord.GOAL;
        assertTrue(PoseCues.decision(r));
        assertEquals(Cue.BOUNCE.ordinal() + 2, Cue.SIGNAL.ordinal(), "new cues are appended (replay stores ordinals)");
    }

    private static ActorSprites.Pose official(int index) {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        p.key = 40 + index;
        p.role = SpawnRole.OFFICIAL;
        p.index = index;
        p.pixelsPerMetre = 10;
        return p;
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
    void flagsSignalsAndTheKeeperSetPlayFromTheBakedSheets() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);

            ActorSprites.Pose p = official(1);
            assertEquals("umpire-a/idle", sprites.actor(p).animation);
            p.cue = Cue.FLAG;
            p.cueAge = 0.7;
            ActorSprites.Frame f = sprites.actor(p);
            assertEquals("umpire-a/flag", f.animation);
            assertEquals(1, f.frame, "the flag is up after half a second");
            p = official(2);
            p.cue = Cue.FLAG;
            assertEquals("umpire-b/flag", sprites.actor(p).animation);
            p = official(0);
            p.cue = Cue.SIGNAL;
            p.cueAge = 0.1;
            assertEquals("referee/signal", sprites.actor(p).animation);
            p.cue = Cue.FLAG;
            assertEquals("referee/idle", sprites.actor(p).animation, "the referee carries no flag");

            for (Cue c : new Cue[] { Cue.APPEAL, Cue.TRAP }) {
                p = keeper();
                p.cue = c;
                p.cueAge = 0.2;
                f = sprites.actor(p);
                assertEquals("keeper/" + c.anim, f.animation);
                assertNotNull(f.sprite);
            }

            // trainer sheet: the kneeling pose is baked in every direction
            for (String d : TouchlinePass.DIRS) {
                assertNotNull(sprites.sprite("people", "trainer/attend/" + d + "/0", 2), d);
                assertNotNull(sprites.sprite("people", "trainer/attend/" + d + "/2", 1), d);
            }
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }
}
