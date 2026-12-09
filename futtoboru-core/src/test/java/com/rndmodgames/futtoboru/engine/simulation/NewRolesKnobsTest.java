package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs.Knob;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-11 (D84): the new roles' knobs reach the ECS side per slot (chaser, outletWeight, targetWeight, freedom, wShot,
 * cutInside), appended after the old knobs; a sheet without roles compiles to the neutral knobs and hashes as before;
 * the instant result reads the same compiled roles (INST-PAR). The play effects are {@link NewRolesEcsTest}.
 */
class NewRolesKnobsTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static TacticEffect compile(Tactic t) {
        return TacticCompiler.compile(t, TacticContext.neutral(1966), CAT);
    }

    private static TeamTacticsComponent side(Shape shape, TacticKnobs knobs) {
        TeamTacticsComponent tc = new TeamTacticsComponent(Team.HOME, shape, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        tc.setTactics(new TacticKnobs[] {knobs});
        return tc;
    }

    private static long hash(TeamTacticsComponent tc) {
        StateHash h = new StateHash();
        tc.hashInto(h);
        return h.value();
    }

    private static Tactic allNewRoles() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setRole(5, "ball-winner");
        t.setRole(6, "playmaker");
        t.setRole(7, "cut-inside");
        t.setRole(8, "target-man");
        t.setRole(9, "free-role");
        return t;
    }

    @Test
    void theNewKnobsComeAfterTheOldOnes() {
        assertEquals(Knob.TRAP_STEP.ordinal() + 1, Knob.CHASER.ordinal()); // appended after TAC66-12/07's knobs
        List<Knob> fresh = List.of(Knob.CHASER, Knob.OUTLET_WEIGHT, Knob.TARGET_WEIGHT, Knob.FREEDOM, Knob.W_SHOT,
                Knob.CUT_INSIDE);
        for (int k = 0; k < fresh.size(); k++) {
            assertEquals(Knob.CHASER.ordinal() + k, fresh.get(k).ordinal());
        }
        // every knob a role names is one the engine maps
        for (RoleCatalogue.Role r : RoleCatalogue.loadDefault().roles()) {
            for (String k : r.knobs().keySet()) {
                assertTrue("width".equals(k) || Knob.of(k) != null, r.id() + " knob " + k);
            }
        }
    }

    @Test
    void aSheetWithoutRolesIsNeutralAndHashesAsBefore() {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, compile(t), CAT).get(0);
        assertSame(TacticKnobs.NEUTRAL, k);
        TeamTacticsComponent tc = side(Shape.FOUR_TWO_FOUR, k);
        assertFalse(tc.hasSlotRoles());
        for (int s = 0; s < TacticKnobs.SLOTS; s++) {
            for (Knob kn : List.of(Knob.CHASER, Knob.OUTLET_WEIGHT, Knob.TARGET_WEIGHT, Knob.FREEDOM, Knob.W_SHOT,
                    Knob.CUT_INSIDE)) {
                assertEquals(0.0, tc.slotRole(kn, s));
            }
        }
        TeamTacticsComponent plain = new TeamTacticsComponent(Team.HOME, Shape.FOUR_TWO_FOUR, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        assertEquals(hash(plain), hash(tc));
    }

    @Test
    void eachNewRoleReachesItsSlot() {
        Tactic t = allNewRoles();
        TacticEffect e = compile(t);
        assertEquals(5, e.roles().size(), "every new role fits its 4-2-4 slot in 1966: " + e.fallbacks());
        TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, e, CAT).get(0);
        TeamTacticsComponent tc = side(Shape.FOUR_TWO_FOUR, k);
        assertTrue(tc.hasSlotRoles());
        assertEquals(1.0, tc.slotRole(Knob.CHASER, 5));
        assertEquals(1.0, tc.slotRole(Knob.OUTLET_WEIGHT, 6));
        assertEquals(1.0, tc.slotRole(Knob.W_SHOT, 7));
        assertEquals(1.0, tc.slotRole(Knob.CUT_INSIDE, 7));
        assertEquals(1.0, tc.slotRole(Knob.TARGET_WEIGHT, 8));
        assertEquals(1.0, tc.slotRole(Knob.FREEDOM, 9));
        assertEquals(0.0, tc.slotRole(Knob.CHASER, 6), "only his own slot");
        assertEquals(Shape.Duty.SCREEN, tc.anchors().duty(5));
        assertEquals(Shape.Duty.LEAD, tc.anchors().duty(8));
        // another shape played: the roles sit on the 4-2-4's slots and hold nothing
        TeamTacticsComponent other = side(Shape.FOUR_THREE_THREE, k);
        assertFalse(other.hasSlotRoles());
        assertEquals(0.0, other.slotRole(Knob.CHASER, 5));
        TeamTacticsComponent plain = side(Shape.FOUR_TWO_FOUR, TacticKnobs.NEUTRAL);
        assertNotEquals(hash(plain), hash(tc), "the role values are mixed into the hash");
    }

    @Test
    void theInstantReadsTheSameCompiledRoles() {
        Tactic plain = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        TacticEffect base = compile(plain);
        TacticEffect e = compile(allNewRoles());
        RoleCatalogue rc = RoleCatalogue.loadDefault();
        double attack = 1;
        double defence = 1;
        for (TacticEffect.SlotRole r : e.roles()) {
            attack *= rc.role(r.role()).instantAttack();
            defence *= rc.role(r.role()).instantDefence();
        }
        assertNotEquals(1.0, attack);
        assertNotEquals(1.0, defence);
        assertEquals(base.attack() * attack, e.attack(), 1e-12);
        assertEquals(base.defence() * defence, e.defence(), 1e-12);
        assertEquals(1.01, rc.role("playmaker").instantAttack(), 1e-12);
        assertEquals(1.01, rc.role("ball-winner").instantDefence(), 1e-12);
    }
}
