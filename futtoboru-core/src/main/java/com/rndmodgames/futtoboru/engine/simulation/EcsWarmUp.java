package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.system.Log;

/**
 * PACE-2: the first match day of a session is played by cold code: every match of the day starts interpreted and the
 * JIT compiles the engine while the day's threads wait on it, so that day took twice as long as the next ones. When a
 * game on the ECS engine is opened, one throwaway match between two stub sides (short halves, its own world and its
 * own seed) is played once on a low-priority daemon thread, so the engine is compiled before the first Continue to a
 * match day. It touches no game state: the ECS engine keeps no static state ({@code EcsDeterminismGuardTest}) and the
 * match's result is dropped, so every real match plays as without it.
 */
public final class EcsWarmUp {

    /** Minutes per half of the throwaway match: enough ticks (~54 000) for the JIT's hot loops, ~0.5 s of one core. */
    static final int HALF_MINUTES = 15;

    private static Thread thread;

    private EcsWarmUp() {
    }

    /** Starts the warm-up once per run of the game (later calls do nothing); returns at once. */
    public static synchronized void start() {
        if (thread != null) {
            return;
        }
        thread = new Thread(EcsWarmUp::run, "ecs-warm-up");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    /** True once {@link #start} was called (tests). */
    static synchronized boolean started() {
        return thread != null;
    }

    /** Waits for a started warm-up to end (tests and the pace harness); returns at once when none was started. */
    static void await() throws InterruptedException {
        Thread t;
        synchronized (EcsWarmUp.class) {
            t = thread;
        }
        if (t != null) {
            t.join();
        }
    }

    private static void run() {
        long t0 = System.nanoTime();
        try {
            playOnce();
            Log.info(Log.ENGINE_MATCH, "EcsWarmUp", "ECS engine warmed up in " + (System.nanoTime() - t0) / 1_000_000
                    + " ms");
        } catch (RuntimeException | AssertionError | StackOverflowError e) {
            Log.warn(Log.ENGINE_MATCH, "EcsWarmUp", "ECS warm-up match failed (" + e + "); the first match day is cold");
        }
    }

    /** The throwaway match on this thread, on the default unwatched clock. */
    static void playOnce() {
        TickProfiles ticks = TickProfiles.loadDefault();
        EcsMatchEngine engine = new EcsMatchEngine(ticks.apply(new PhysicsParams(), ticks.unwatched(null)));
        engine.play(new EcsMatchInput("warm-up", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0,
                HALF_MINUTES), RandomSource.seeded(1888));
    }
}
