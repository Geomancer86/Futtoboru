package com.rndmodgames.futtoboru.match.ecs.body;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * SUB-05a (D73, ERA_RULES_1946_1966.md 6.3): a named substitute, on a {@code SpawnRole.BENCH} entity created at
 * kick-off after every other entity (stable index, fixed hash order). The entity has no body, athlete or command: no
 * simulation system sees it, so it is inactive until SUB-05b brings him on. His inputs and state feed the state hash,
 * so two runs with different benches never share a hash.
 */
public final class BenchComponent implements Component, HashedComponent {

    public final Team team;
    /** 0-based place on the side's bench ({@code TeamSheet#bench} order). */
    public final int benchIndex;
    /** What the body simulation will need when he comes on. */
    public final AthleteInputs inputs;
    /** True once he has come on (SUB-05b); false on the bench. */
    public boolean active;

    public BenchComponent(Team team, int benchIndex, AthleteInputs inputs) {
        if (team == null || inputs == null || benchIndex < 0) {
            throw new IllegalArgumentException("team, place and inputs are required");
        }
        this.team = team;
        this.benchIndex = benchIndex;
        this.inputs = inputs;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("bench.team", team.ordinal());
        h.mix("bench.index", benchIndex);
        h.mix("bench.active", active ? 1 : 0);
        AthleteInputs a = inputs;
        h.mix("bench.position", a.position().ordinal());
        h.mix("bench.speed", a.speed());
        h.mix("bench.acceleration", a.acceleration());
        h.mix("bench.dexterity", a.dexterity());
        h.mix("bench.stamina", a.stamina());
        h.mix("bench.endurance", a.endurance());
        h.mix("bench.strength", a.strength());
        h.mix("bench.age", a.age());
        h.mix("bench.condition", a.condition());
        h.mix("bench.kicking", a.kicking());
        h.mix("bench.technique", a.technique());
        h.mix("bench.heading", a.heading());
        h.mix("bench.handling", a.handling());
        h.mix("bench.dribbling", a.dribbling());
        h.mix("bench.tackling", a.tackling());
        h.mix("bench.concentration", a.concentration());
        h.mix("bench.knock", a.knock());
    }
}
