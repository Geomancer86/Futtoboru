package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-10 (D84): the roles of a tactic's slots reach the ECS anchors per slot (two full backs may differ), a tactic
 * without roles keeps the old knobs and anchors (same instances, same hash), the role values are mixed into the state
 * hash, and the instant result reads the same compiled roles (INST-PAR). The play effect is {@link RoleSlotsEcsTest}.
 */
class RoleSlotKnobsTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static TacticEffect compile(Tactic t) {
        return TacticCompiler.compile(t, TacticContext.neutral(1966), CAT);
    }

    private static TeamTacticsComponent side(Shape shape, List<TacticKnobs> knobs) {
        TeamTacticsComponent tc = new TeamTacticsComponent(Team.HOME, shape, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        tc.setTactics(knobs.toArray(new TacticKnobs[0]));
        return tc;
    }

    private static long hash(TeamTacticsComponent tc) {
        StateHash h = new StateHash();
        tc.hashInto(h);
        return h.value();
    }

    @Test
    void noRolesKeepsTheOldKnobsAnchorsAndHash() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(t, compile(t), CAT);
        for (TacticKnobs k : knobs) {
            assertSame(TacticKnobs.NEUTRAL, k);
        }
        assertSame(TacticKnobs.NEUTRAL, TacticKnobs.NEUTRAL.withSlots(Shape.FOUR_TWO_FOUR, Map.of()));
        TeamTacticsComponent tc = side(Shape.FOUR_TWO_FOUR, knobs);
        assertSame(Shape.FOUR_TWO_FOUR.anchors(), tc.anchors());
        TeamTacticsComponent plain = new TeamTacticsComponent(Team.HOME, Shape.FOUR_TWO_FOUR, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        assertEquals(hash(plain), hash(tc));
    }

    @Test
    void twoFullBacksPlayDifferentRoles() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap"); // right back
        t.setRole(4, "stay-back"); // left back (the 4-2-4's own duty)
        t.setRole(2, "sweeper"); // a centre half as libero
        t.setRole(3, "stopper");
        t.setRole(7, "hug-the-line"); // right winger
        TacticEffect e = compile(t);
        TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, e, CAT).get(0);
        assertTrue(k.hasSlotRoles());
        TeamTacticsComponent tc = side(Shape.FOUR_TWO_FOUR, List.of(k));
        Shape.Anchors a = tc.anchors();
        assertEquals(Duty.OVERLAP, a.duty(1));
        assertEquals(Duty.STAY, a.duty(4));
        assertEquals(Duty.SWEEP, a.duty(2));
        assertEquals(Duty.MARK, a.duty(3));
        assertEquals(Duty.LINK, a.duty(5), "no role: the shape's own duty");
        assertTrue(a.hasSweeper());
        assertSame(a, tc.anchors(), "built once per tactic in force");
        Shape.Slot rw = Shape.FOUR_TWO_FOUR.slot(7);
        Shape.Anchors own = Shape.FOUR_TWO_FOUR.anchors();
        assertTrue(Math.abs(a.lateral(7, rw, Shape.Phase.ATTACK)) > Math.abs(own.lateral(7, rw, Shape.Phase.ATTACK)),
                "hugging the line plays wider in attack");
        assertTrue(Math.abs(a.lateral(7, rw, Shape.Phase.ATTACK)) <= 0.95, "short of the touchline");
        assertEquals(own.lateral(7, rw, Shape.Phase.DEFEND), a.lateral(7, rw, Shape.Phase.DEFEND));
        Shape.Slot rb = Shape.FOUR_TWO_FOUR.slot(1);
        Shape.Slot lb = Shape.FOUR_TWO_FOUR.slot(4);
        assertTrue(a.depth(1, rb, Shape.Phase.ATTACK) > a.depth(4, lb, Shape.Phase.ATTACK), "the overlapper goes up");

        TeamTacticsComponent plain = side(Shape.FOUR_TWO_FOUR, List.of(TacticKnobs.NEUTRAL));
        assertNotEquals(hash(plain), hash(tc), "the role values are mixed into the hash");
        Tactic other = t.copy();
        other.setRole(1, "push-on");
        TeamTacticsComponent pushed = side(Shape.FOUR_TWO_FOUR,
                List.of(EcsMatchEngineAdapter.tacticsOf(other, compile(other), CAT).get(0)));
        assertNotEquals(hash(pushed), hash(tc), "another role, another hash");
    }

    @Test
    void anotherShapeInPlayDropsTheRoles() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(1, "overlap");
        TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, compile(t), CAT).get(0);
        assertSame(Shape.FOUR_THREE_THREE.anchors(), side(Shape.FOUR_THREE_THREE, List.of(k)).anchors());
        assertNotSame(Shape.FOUR_TWO_FOUR.anchors(), side(Shape.FOUR_TWO_FOUR, List.of(k)).anchors());
    }

    @Test
    void theInstantReadsTheSameCompiledRoles() {
        Tactic plain = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        Tactic t = plain.copy();
        t.setRole(1, "overlap");
        t.setRole(4, "push-on");
        TacticEffect base = compile(plain);
        TacticEffect e = compile(t);
        assertEquals(2, e.roles().size());
        assertEquals(base.attack() * 1.01 * 1.005, e.attack(), 1e-12);
        assertEquals(base.defence() * 0.99 * 0.995, e.defence(), 1e-12);
        Tactic held = plain.copy();
        held.setRole(4, "stay-back"); // TAC66-29: stay-back has its own instant numbers (roles.json)
        assertEquals(base.attack() * 0.995, compile(held).attack(), 1e-12);
        assertEquals(base.defence() * 1.005, compile(held).defence(), 1e-12);
    }
}
