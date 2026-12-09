package com.rndmodgames.futtoboru.system.save;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.ProgressSource;

/**
 * FIX-SAVE-HANG-a (D31): one save (named, autosave) written on the save worker while the window repaints. A 1965 save
 * is over 100 MB of JSON: encoded on the render thread it froze the game for seconds.
 *
 * <p>The world is frozen while any job runs ({@link #worldFrozen()}): the day does not advance (the engine waits in
 * {@link #awaitIdle}, the Continue button polls) and the save overlay takes every press. The game objects are only
 * read by the worker; the one part of a save that changes the game ({@link SaveCodec#prepare}) runs on the render
 * thread before the job starts. The progress (the step running and how many are done) is read by the overlay's bar.
 * Jobs run one at a time, in order.
 *
 * <p>FIX-SAVE-RACE (D31): the worker reads the live game, so every driver that changes it waits first: the engine's
 * day ({@code startDay}), the committee holiday's press ({@code CommitteeHoliday.begin}; its window loop skips the
 * frame), the top bar's Continue (polls), every press (the overlay); the autosave is the day's last step.
 */
public final class SaveJob implements ProgressSource {

    /** What a job does on the worker; it reports its steps through {@link SaveJob#begin}. */
    @FunctionalInterface
    public interface Work {
        File run(SaveJob job) throws Exception;
    }

    /** the longest a day (or quitting) waits for a save in progress */
    public static final long DAY_WAIT_MILLIS = 120_000;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "futtoboru-save");
        t.setDaemon(true);
        return t;
    });

    /** jobs started and not finished */
    private static final AtomicInteger ACTIVE = new AtomicInteger();
    private static volatile SaveJob latest;
    /** FIX-SAVE-RACE tests: hears each step on the worker as it begins (may block it); null in the game */
    static volatile java.util.function.Consumer<String> stepHookForTests;

    private final List<String> stepKeys;
    private final String titleKey;
    private final List<String> begunKeys = new java.util.concurrent.CopyOnWriteArrayList<>();
    private volatile int begun;
    private volatile boolean finished;
    private volatile Thread thread;
    private Future<File> future;

    private SaveJob(String titleKey, List<String> stepKeys) {
        this.titleKey = titleKey;
        this.stepKeys = List.copyOf(stepKeys);
    }

    /**
     * Starts {@code work} on the save worker. {@code stepKeys} are the steps it will {@link #begin}, in order (the
     * bar's total); the world is frozen from now until it ends.
     */
    public static SaveJob start(String titleKey, List<String> stepKeys, Work work) {
        SaveJob job = new SaveJob(titleKey, stepKeys);
        ACTIVE.incrementAndGet();
        latest = job;
        job.future = WORKER.submit(() -> {
            job.thread = Thread.currentThread();
            try {
                return work.run(job);
            } finally {
                job.finished = true;
                ACTIVE.decrementAndGet();
            }
        });
        return job;
    }

    /** True while a save is being written: no day advance, no press that changes the game. */
    public static boolean worldFrozen() {
        return ACTIVE.get() > 0;
    }

    /** The job started last (running or done), or null. */
    public static SaveJob latest() {
        return latest;
    }

    /**
     * Waits until every save started is written (the engine before a day; quitting). Never on the worker itself.
     *
     * @return false on timeout
     */
    public static boolean awaitIdle(long timeoutMillis) {
        if (!worldFrozen()) {
            return true;
        }
        SaveJob job = latest;
        if (job != null && job.thread == Thread.currentThread()) {
            return false; // the worker never waits on itself
        }
        try {
            WORKER.submit(() -> { }).get(timeoutMillis, TimeUnit.MILLISECONDS); // in order: every job before is done
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException e) {
            return !worldFrozen();
        }
    }

    /** The worker: the step {@code key} begins (the ones before it are done). */
    public void begin(String key) {
        java.util.function.Consumer<String> hook = stepHookForTests;
        if (hook != null) {
            hook.accept(key);
        }
        int at = stepKeys.indexOf(key);
        if (at >= 0) {
            begunKeys.add(key);
            begun = Math.max(begun, at + 1);
        } else {
            Log.warn(Log.SYSTEM_INIT, "SaveJob", "unknown save step " + key);
        }
    }

    public String titleKey() {
        return titleKey;
    }

    /** the steps begun so far, in order */
    public List<String> begunKeys() {
        return List.copyOf(begunKeys);
    }

    /** the name of the thread the work ran on (null before it started) */
    public String threadName() {
        Thread t = thread;
        return t == null ? null : t.getName();
    }

    @Override
    public float fraction() {
        if (finished) {
            return 1f;
        }
        return stepKeys.isEmpty() ? 0f : (float) Math.max(0, begun - 1) / stepKeys.size();
    }

    @Override
    public String currentKey() {
        if (finished || stepKeys.isEmpty()) {
            return null;
        }
        return stepKeys.get(Math.max(0, begun - 1));
    }

    /** True once the work ended, written or failed. */
    public boolean isDone() {
        return future.isDone();
    }

    /** Waits for the end (tests, quitting). @return false on timeout */
    public boolean await(long timeoutMillis) {
        try {
            future.get(timeoutMillis, TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException e) {
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** After {@link #isDone()}: the file written, or null when it failed. */
    public File file() {
        try {
            return future.isDone() ? future.get() : null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException e) {
            return null;
        }
    }

    /** After {@link #isDone()}: why it failed, or null. */
    public Throwable error() {
        if (!future.isDone()) {
            return null;
        }
        try {
            future.get();
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return e;
        } catch (ExecutionException e) {
            return e.getCause() != null ? e.getCause() : e;
        }
    }
}
