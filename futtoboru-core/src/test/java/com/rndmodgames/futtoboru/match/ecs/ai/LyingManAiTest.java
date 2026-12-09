package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;

/**
 * E-21-PUSH in a whole match: a man lying where play is (injured off, beside the ball) is never moved by the others,
 * nobody runs through him, and play does come by him (they go round, not through); then he is helped off.
 */
class LyingManAiTest {

    @Test
    void playersGoRoundAManLyingByTheBallAndNeverShoveHim() {
        AiSystemsTest.Match m = new AiSystemsTest.Match(1888L, TeamStyle.DRIBBLING, TeamStyle.DRIBBLING, 45);
        m.w.runTicks(150); // kick-off taken, play on
        Entity down = m.players[3]; // a home half
        BodyComponent d = down.getComponent(BodyComponent.class);
        InjuryComponent inj = down.getComponent(InjuryComponent.class);
        inj.state = InjuryComponent.OFF;
        d.x = m.ball.x + 0.8;
        d.y = m.ball.y;
        d.vx = 0;
        d.vy = 0;
        double x0 = d.x;
        double y0 = d.y;
        int near = 0;
        int carry = (int) Math.ceil(m.w.params().body.carryOffSeconds / m.w.tickSeconds());
        for (int t = 0; t < carry - 2; t++) {
            m.w.tick();
            assertEquals(x0, d.x, 0, "never shoved, tick " + t);
            assertEquals(y0, d.y, 0, "never shoved, tick " + t);
            for (Entity e : m.players) {
                if (e == down) {
                    continue;
                }
                BodyComponent o = e.getComponent(BodyComponent.class);
                double gap = Math.hypot(o.x - d.x, o.y - d.y) - (o.radius + d.radius);
                assertTrue(gap > -1e-9, "nobody ends a tick inside him: " + gap + " tick " + t);
                if (gap < 1.0) {
                    near++;
                }
            }
        }
        assertTrue(near > 0, "play came by him");
        m.w.runTicks(5);
        assertTrue(inj.carriedOff, "then he is helped off");
    }
}
