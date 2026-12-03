package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * FUT-03 wave "between men" part 1 in a whole match: ground passes are weighted by length and lane (B-03, not the old
 * fixed 3 m/s), touches shorten with a man close and turn across or back, some shield (B-05), and outfielders lunge
 * into tackles that win the ball (B-04); only an outfielder lunges.
 */
class BetweenMenTest {

    @Test
    void passesAreWeightedTouchesVaryAndOutfieldersTackle() {
        AiSystemsTest.Match m = new AiSystemsTest.Match(1888, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 15);
        ActionParams ap = m.w.params().action;
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        boolean[] wasLunging = new boolean[m.players.length];
        long[] armed = new long[m.players.length];
        int lunges = 0;
        int tackled = 0;
        int firm = 0;
        int ground = 0;
        int shields = 0;
        int touches = 0;
        Set<Long> touchPowers = new TreeSet<>();
        for (int t = 0; t < 30 * 60 * 20 && !m.play.fullTime(); t++) {
            m.w.tick();
            for (int i = 0; i < m.players.length; i++) {
                Entity e = m.players[i];
                BodyComponent b = e.getComponent(BodyComponent.class);
                boolean lunging = b.lungeTicks > 0;
                if (lunging && !wasLunging[i]) {
                    assertTrue(!e.getComponent(AthleteComponent.class).isKeeper(), "only an outfielder lunges");
                }
                wasLunging[i] = lunging;
                ActionCommand ac = e.getComponent(ActionCommand.class);
                if (ac.result != ActionCommand.RESULT_PENDING || armed[i] == ac.resultTick + 1) {
                    continue;
                }
                armed[i] = ac.resultTick + 1;
                if (ac.intent == ActionIntent.TACKLE) {
                    lunges++;
                } else if (ac.intent == ActionIntent.PASS && ac.targetZ == 0) {
                    ground++;
                    firm += ap.groundArrival(ac.power) > ap.passArrivalMps + 0.5 ? 1 : 0;
                } else if (ac.intent == ActionIntent.DRIBBLE_TOUCH) {
                    touches++;
                    shields += ac.power == 0 ? 1 : 0;
                    touchPowers.add(Math.round(ac.power * 20));
                }
            }
            for (int r = 0; r < actions.recordCount(); r++) {
                if (actions.record(r).outcome == ActionRecord.TACKLED) {
                    tackled++;
                }
            }
        }
        assertTrue(lunges > 0, "outfielders lunge: " + lunges);
        assertTrue(tackled > 5, "lunges win the ball: " + tackled + " tackles, " + lunges + " lunges seen armed");
        assertTrue(ground > 10 && firm > 0, "longer or tighter ground passes go firmer: " + firm + " of " + ground);
        assertTrue(touches > 20 && touchPowers.size() >= 4,
                "touches of many sizes: " + touchPowers + " (" + shields + " shields)");
    }
}
