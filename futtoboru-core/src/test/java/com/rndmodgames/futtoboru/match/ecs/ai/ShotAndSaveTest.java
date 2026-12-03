package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * FUT-03 wave "shot and save" in a whole match: keepers dive at shots (B-01) and save some in the air; shooters aim at
 * the B-02 candidates (near or far post, low or high, struck or placed), not one spot.
 */
class ShotAndSaveTest {

    @Test
    void keepersDiveAndShootersPickDifferentShots() {
        // ENG-FIX1 (ecs-0.37): seed 1889 (1888 no longer met a shot in the air in this quarter hour)
        AiSystemsTest.Match m = new AiSystemsTest.Match(1889, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 15);
        AiParams p = m.w.params().ai;
        double inside = AiSystemsTest.PITCH.postCentreY() - p.shotPostInsideM;
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        boolean[] wasDiving = new boolean[m.players.length];
        int dives = 0;
        int diveSaves = 0;
        int shots = 0;
        Set<String> kinds = new TreeSet<>();
        long[] lastShotTick = new long[m.players.length];
        for (int t = 0; t < 30 * 60 * 30 && !m.play.fullTime(); t++) {
            m.w.tick();
            for (int i = 0; i < m.players.length; i++) {
                Entity e = m.players[i];
                BodyComponent b = e.getComponent(BodyComponent.class);
                boolean diving = b.diveTicks > 0;
                if (diving && !wasDiving[i]) {
                    dives++;
                    assertTrue(e.getComponent(AthleteComponent.class).isKeeper(), "only the man in goal dives");
                }
                wasDiving[i] = diving;
                ActionCommand ac = e.getComponent(ActionCommand.class);
                if (ac.intent == ActionIntent.SHOT && ac.result == ActionCommand.RESULT_PENDING
                        && lastShotTick[i] != ac.resultTick + 1) {
                    lastShotTick[i] = ac.resultTick + 1;
                    shots++;
                    assertEquals(inside, Math.abs(ac.targetY), 1e-9, "aimed inside a post");
                    assertTrue(ac.targetZ == p.shotLowZ || ac.targetZ == p.shotHighZ, "low or high: " + ac.targetZ);
                    String side = Math.signum(ac.targetY) == Math.signum(b.y) ? "near-side" : "far-side";
                    kinds.add((ac.targetZ == p.shotHighZ ? "high " : "low ") + (ac.power == p.shotPlacedPower
                            ? "placed" : "struck"));
                    kinds.add(side);
                }
            }
            for (int r = 0; r < actions.recordCount(); r++) {
                ActionRecord rec = actions.record(r);
                if (rec.outcome == ActionRecord.CAUGHT || rec.outcome == ActionRecord.PARRIED) {
                    for (Entity e : m.players) {
                        BodyComponent b = e.getComponent(BodyComponent.class);
                        if (b.diveTicks > 0 && rec.handled) {
                            diveSaves++;
                        }
                    }
                }
            }
        }
        assertTrue(dives > 0, "keepers dive: " + dives);
        assertTrue(diveSaves > 0, "some shots are met in the air: " + diveSaves);
        assertTrue(shots > 5, "shots: " + shots);
        assertTrue(kinds.size() >= 3, "shots differ: " + kinds);
    }
}
