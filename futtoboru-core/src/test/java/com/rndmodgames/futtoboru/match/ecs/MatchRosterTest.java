package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** A-09 + A-03 (ENG-PERF2): one shared slice per family; the flat hash list follows components added later. */
class MatchRosterTest {

    private static MatchWorld world() {
        return new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DRY),
                RandomSource.seeded(1888L).fork("match:roster"));
    }

    private static BodyComponent body(int slot) {
        return new BodyComponent(Team.HOME, slot, 0.3, 75, slot, 0, 0);
    }

    @Test
    void oneSlicePerFamilyInFamilyOrderWithDefaults() {
        MatchWorld w = world();
        MatchRoster.Slice s = w.roster().slice(Families.all(BodyComponent.class));
        assertSame(s, w.roster().slice(Families.all(BodyComponent.class)));
        w.spawn(SpawnRole.HOME_PLAYER).add(body(0));
        w.spawn(SpawnRole.HOME_PLAYER).add(body(1));
        assertEquals(2, s.refresh());
        int v = s.version();
        assertEquals(2, s.refresh());
        assertEquals(v, s.version(), "no rebuild while the membership is unchanged");
        assertEquals(0, s.body[0].slot);
        assertEquals(1, s.index[1]);
        assertNull(s.athlete[0]);
        assertSame(SkillComponent.AVERAGE, s.skill[0]);
    }

    @Test
    void hashFollowsAComponentAddedAfterTheFirstHash() {
        MatchWorld late = world();
        Entity e = late.spawn(SpawnRole.HOME_PLAYER);
        late.spawn(SpawnRole.BALL);
        long before = late.stateHash();
        e.add(body(3));
        late.engine().getEntities().get(1).add(BallComponent.atRest(0, 0, late.params().ballDryMassKg));
        long after = late.stateHash();

        MatchWorld early = world();
        early.spawn(SpawnRole.HOME_PLAYER).add(body(3));
        early.spawn(SpawnRole.BALL).add(BallComponent.atRest(0, 0, early.params().ballDryMassKg));

        assertNotEquals(before, after);
        assertEquals(early.stateHash(), after);
        assertEquals(early.describeState(), late.describeState());
    }
}
