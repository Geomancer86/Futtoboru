package com.rndmodgames.futtoboru.match.ecs.ai;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * TAC66-14: the catalogue steps a side may be ordered in play ({@link MatchCommand.Kind#STEP}), as the engine plays
 * them: by step code, the setting the step belongs to and its knob deltas against the step the side's picked tactic
 * holds in that setting (added to the tactic in force, {@link TacticKnobs#plus}). {@code match.ecs} never reads game
 * data: the adapter builds this from the catalogue and the compiled tactic. Immutable; {@link #NONE} offers nothing.
 */
public final class StepOrders {

    /** One orderable step: its setting's id and the knob deltas by {@link TacticKnobs.Knob} ordinal. */
    public record Entry(String setting, double[] delta) {
        public Entry {
            if (setting == null || delta == null || delta.length != TacticKnobs.Knob.values().length) {
                throw new IllegalArgumentException("bad step entry " + setting);
            }
            delta = delta.clone();
        }

        /** The deltas (a copy). */
        @Override
        public double[] delta() {
            return delta.clone();
        }

        double delta(int k) {
            return delta[k];
        }
    }

    /** No step can be ordered (a side built before TAC66-14, the tests' default). */
    public static final StepOrders NONE = new StepOrders(Map.of());

    private final Map<Integer, Entry> byCode;

    private StepOrders(Map<Integer, Entry> byCode) {
        this.byCode = Collections.unmodifiableMap(new TreeMap<>(byCode));
    }

    /** The steps by code; empty or null: {@link #NONE}. */
    public static StepOrders of(Map<Integer, Entry> byCode) {
        return byCode == null || byCode.isEmpty() ? NONE : new StepOrders(byCode);
    }

    /** @return the step of this code, or null when the side cannot be ordered it */
    public Entry get(int code) {
        return byCode.get(code);
    }

    /** The codes offered, in ascending order. */
    public java.util.Set<Integer> codes() {
        return byCode.keySet();
    }

    public boolean isEmpty() {
        return byCode.isEmpty();
    }
}
