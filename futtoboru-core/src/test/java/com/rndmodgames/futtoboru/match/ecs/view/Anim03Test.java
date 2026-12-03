package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** ANIM-03: the carried-off man is eased to the simulation's spot in the view; the trainers have benches on both sides. */
class Anim03Test {

    private static final double DT = 1.0 / 30;

    @Test
    void theHelpedManMovesAtMostHisPaceEachFrameAndEndsOnTheSimulationSpot() {
        TrainerLife life = new TrainerLife();
        life.setPitch(55, 35);
        double mx = 10;
        double my = 20; // the home bench side
        for (int i = 0; i < 20 * 30 && life.anim(0) != TrainerLife.ATTEND; i++) {
            life.update(DT, 0, 4, mx, my, false);
        }
        assertEquals(TrainerLife.ATTEND, life.anim(0));
        assertEquals(-1, life.helpKey(0));
        double simY = 37.5;
        life.update(DT, 0, 4, mx, simY, true);
        assertEquals(4, life.helpKey(0));
        assertEquals(my, life.helpY(0), HELPED_STEP, "he is still drawn where he lay");
        double px = life.helpX(0);
        double py = life.helpY(0);
        double travelled = 0;
        int frames = 0;
        while (life.helpKey(0) >= 0 && frames++ < 60 * 30) {
            life.update(DT, 0, 4, mx, simY, true);
            double step = Math.hypot(life.helpX(0) - px, life.helpY(0) - py);
            assertTrue(step <= TrainerLife.HELPED_MPS * DT + 1e-9, "no teleport: " + step);
            travelled += step;
            px = life.helpX(0);
            py = life.helpY(0);
        }
        assertEquals(-1, life.helpKey(0), "he is the simulation's again");
        assertEquals(mx, life.helpX(0), 1e-9);
        assertEquals(simY, life.helpY(0), 1e-9);
        assertTrue(travelled > 10 && travelled < 20, "over the whole walk: " + travelled);
        for (int i = 0; i < 10 * 30 && !life.seen(4); i++) {
            life.update(DT, 0, 4, mx, simY, true);
        }
        assertTrue(life.seen(4));
    }

    private static final double HELPED_STEP = TrainerLife.HELPED_MPS * DT + 1e-9;

    @Test
    void eachTrainerTakesTheShortWayToAManOnHisOwnTouchline() {
        TrainerLife life = new TrainerLife();
        life.setPitch(55, 35);
        assertEquals(35 + TrainerLife.BEHIND_M, life.y(0), 1e-9, "home bench: the far side");
        assertEquals(-(35 + TrainerLife.BEHIND_M), life.y(1), 1e-9, "away bench: the near side");
        double home = route(life, 0, 12, 28);
        double away = route(life, 1, 12, -28);
        assertTrue(home < 25 && away < 25, "a man by his own bench is a short walk: " + home + ", " + away);
        TrainerLife other = new TrainerLife();
        other.setPitch(55, 35);
        double across = route(other, 1, 12, 28);
        assertTrue(across > 55, "a man on the other side is across the pitch: " + across);
    }

    private static double route(TrainerLife life, int team, double mx, double my) {
        double len = 0;
        double x = life.x(team);
        double y = life.y(team);
        for (int i = 0; i < 60 * 30 && life.anim(team) != TrainerLife.ATTEND; i++) {
            life.update(DT, team, 1, mx, my, false);
            len += Math.hypot(life.x(team) - x, life.y(team) - y);
            x = life.x(team);
            y = life.y(team);
        }
        assertEquals(TrainerLife.ATTEND, life.anim(team));
        return len;
    }

    @Test
    void theViewerDrawsTheCarriedManWhereTheTrainerHelpsHimAndTheReplayKeepsTheTrack() {
        MatchWorld w = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        Entity man = w.engine().getEntities().get(5);
        BodyComponent body = new BodyComponent(Team.HOME, 5, 0.4, 75, 10, 20, 0);
        InjuryComponent injury = new InjuryComponent();
        man.add(body);
        man.add(injury);
        injury.injure(InjuryComponent.OFF, 900, 30);
        TrainerLife life = viewer.view().trainers();
        viewer.frame(DT);
        double simY = life.spotY(0) - 2;
        long target = w.tickCount() + 45 * 30;
        while (w.tickCount() < target) {
            if (w.tickCount() == 28 * 30 && !injury.carriedOff) {
                injury.carriedOff = true; // what LocomotionSystem does: laid down beyond the touchline
                body.y = simY;
            }
            viewer.frame(DT);
        }
        ReplayBuffer ring = viewer.recorder();
        boolean helped = false;
        double lastY = Double.NaN;
        int lastK = -1;
        for (int k = 0; k < ring.size(); k++) {
            if (ring.trainerAt(k, 0, ReplayBuffer.T_MAN) >= 0) {
                helped = true;
                double y = ring.trainerAt(k, 0, ReplayBuffer.T_MY);
                if (lastK == k - 1) {
                    assertTrue(Math.abs(y - lastY) <= TrainerLife.HELPED_MPS * viewer.view().tickSeconds() + 1e-3,
                            "the replay shows no jump");
                }
                lastY = y;
                lastK = k;
            }
        }
        assertTrue(helped, "the helped man is recorded with the frames");
        assertTrue(Math.abs(lastY - simY) < 0.5 || life.helpKey(0) < 0, "and ends on the simulation's spot");
        ReplayBuffer copy = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        copy.copyFrom(ring);
        for (int k = 0; k < ring.size(); k += 13) {
            assertEquals(ring.trainerAt(k, 0, ReplayBuffer.T_MY), copy.trainerAt(k, 0, ReplayBuffer.T_MY));
            assertEquals(ring.trainerAt(k, 0, ReplayBuffer.T_MAN), copy.trainerAt(k, 0, ReplayBuffer.T_MAN));
        }
    }
}
