package com.rndmodgames.futtoboru.menu.topmenu;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * PT1-13: the top bar's busy state while a Continue (a day, a run of days, the player's match) is processed.
 * <ul>
 * <li>{@link #begin} accepts one press; every press until {@link #end} is refused, so double presses never queue.</li>
 * <li>{@link #indicatorShown} is true once the work has taken {@link #INDICATOR_AFTER_MS}: the bar then reads
 * "Working..." and shows its busy bar; a quick day shows nothing. It clears at {@link #end}.</li>
 * <li>{@link #offThread} runs a slow pure step (the ECS engine's match outcomes) on a worker thread so the window keeps
 * repainting; {@link #poll}, called every frame on the render thread, hands its result to the continuation there,
 * so the game state is only ever changed on the render thread.</li>
 * </ul>
 * Render thread only, apart from the work given to {@link #offThread}.
 */
final class BusyWork {

    /** A Continue that takes longer than this shows the busy indicator. */
    static final long INDICATOR_AFTER_MS = 150;

    private final ExecutorService worker;
    private boolean busy;
    private long startedAt;
    private Future<?> pending;
    private Runnable continuation;

    BusyWork() {
        this(Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "continue-worker");
            t.setDaemon(true);
            return t;
        }));
    }

    BusyWork(ExecutorService worker) {
        this.worker = worker;
    }

    /** Accepts a press at {@code nowMs}; false (the press is ignored) while busy. */
    boolean begin(long nowMs) {
        if (busy) {
            return false;
        }
        busy = true;
        startedAt = nowMs;
        return true;
    }

    /** The Continue is over: the next press is accepted and the indicator clears. */
    void end() {
        busy = false;
        pending = null;
        continuation = null;
    }

    boolean busy() {
        return busy;
    }

    /** True while work handed to {@link #offThread} has not been taken back by {@link #poll}. */
    boolean working() {
        return pending != null;
    }

    /** True when the indicator should show at {@code nowMs}. */
    boolean indicatorShown(long nowMs) {
        return busy && nowMs - startedAt >= INDICATOR_AFTER_MS;
    }

    /**
     * Runs {@code work} on the worker thread; {@code then} gets its result from {@link #poll} on the calling thread,
     * {@code failed} its error instead.
     */
    <T> void offThread(Callable<T> work, Consumer<T> then, Consumer<Throwable> failed) {
        Future<T> future = worker.submit(work);
        pending = future;
        continuation = () -> {
            T result;
            try {
                result = future.get();
            } catch (ExecutionException e) {
                failed.accept(e.getCause() != null ? e.getCause() : e);
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                failed.accept(e);
                return;
            }
            then.accept(result);
        };
    }

    /** FIX-HOME65-TABLE: the table is gone (its screen disposed): the worker thread stops, a running step is interrupted */
    void shutdown() {
        worker.shutdownNow();
        end();
    }

    /** Each frame: when the off-thread work is done, its continuation runs here. True when one ran. */
    boolean poll() {
        if (pending == null || !pending.isDone()) {
            return false;
        }
        Runnable next = continuation;
        pending = null;
        continuation = null;
        next.run();
        return true;
    }
}
