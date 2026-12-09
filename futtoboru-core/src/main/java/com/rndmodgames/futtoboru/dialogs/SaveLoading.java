package com.rndmodgames.futtoboru.dialogs;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * PT1-13b: the busy state of loading a save (main menu Continue, Load game). {@link #start} accepts one load and refuses
 * every other until the result is handed back, so a double press never loads twice; the file read and decode run on a
 * worker thread while the window repaints; {@link #poll}, called each frame on the render thread, hands the result
 * to the continuation there (the game and its screen are built on the render thread). {@link #indicatorShown} turns
 * on the "Loading..." line once the load has taken {@link #INDICATOR_AFTER_MS}.
 */
public final class SaveLoading<T> {

    /** A load that takes longer than this shows "Loading..." and the busy bar. */
    public static final long INDICATOR_AFTER_MS = 150;

    private final ExecutorService worker;
    private Future<T> pending;
    private Consumer<T> then;
    private Consumer<Throwable> failed;
    private long startedAt;

    public SaveLoading() {
        this(Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "save-load");
            t.setDaemon(true);
            return t;
        }));
    }

    SaveLoading(ExecutorService worker) {
        this.worker = worker;
    }

    /**
     * Starts {@code work} on the worker at {@code nowMs}; false (nothing started) while a load is in progress.
     * {@code then} or {@code failed} runs from {@link #poll} on the polling thread.
     */
    public boolean start(long nowMs, Callable<T> work, Consumer<T> then, Consumer<Throwable> failed) {
        if (pending != null) {
            return false;
        }
        startedAt = nowMs;
        this.then = then;
        this.failed = failed;
        pending = worker.submit(work);
        return true;
    }

    /** True from {@link #start} until its result has been handed back by {@link #poll}. */
    public boolean loading() {
        return pending != null;
    }

    /** FIX-SAVE-HANG-a: true when the worker's part is done and {@link #poll} would hand it back now. */
    public boolean ready() {
        return pending != null && pending.isDone();
    }

    public boolean indicatorShown(long nowMs) {
        return pending != null && nowMs - startedAt >= INDICATOR_AFTER_MS;
    }

    /** Each frame: when the load is done, the state clears and its continuation runs here. True when one ran. */
    public boolean poll() {
        if (pending == null || !pending.isDone()) {
            return false;
        }
        Future<T> done = pending;
        Consumer<T> ok = then;
        Consumer<Throwable> ko = failed;
        pending = null;
        then = null;
        failed = null;
        T result;
        try {
            result = done.get();
        } catch (ExecutionException e) {
            ko.accept(e.getCause() != null ? e.getCause() : e);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ko.accept(e);
            return true;
        }
        ok.accept(result);
        return true;
    }
}
