package com.rndmodgames.futtoboru.match.ecs;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.Family;

/**
 * Ashley's {@code Family.all(...)} goes through one static, unsynchronized builder and a static family registry, so two
 * threads asking for a family at once can each get the other's (FIX-04: matches of a match day built and ticked on a
 * thread pool, E-19a, crashed with players of the wrong family). Every family in the engine and its viewer is asked for
 * here, under {@link #LOCK}, the same lock under which a match world is built ({@link EcsMatchEngine#start}).
 */
public final class Families {

    /** Guards Ashley's statics: the family builder and registry, and the component-type registry. */
    static final Object LOCK = new Object();

    private Families() {
    }

    /** R-06a: the same lock, for worlds built outside this package (trial scenes, {@code match.ecs.scene}). */
    public static Object lock() {
        return LOCK;
    }

    /** The family of entities with all of {@code types}. */
    @SafeVarargs
    public static Family all(Class<? extends Component>... types) {
        synchronized (LOCK) {
            return Family.all(types).get();
        }
    }

    /** The family of entities with all of {@code types} and none of {@code excluded}. */
    public static Family allBut(Class<? extends Component>[] types, Class<? extends Component>[] excluded) {
        synchronized (LOCK) {
            return Family.all(types).exclude(excluded).get();
        }
    }
}
