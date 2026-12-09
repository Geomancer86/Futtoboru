package com.rndmodgames.futtoboru.system;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * FIX-LOADING: a long load cut into named steps, so the splash (or a loading overlay) can draw a progress bar between
 * them. The steps run on the calling (render) thread, a time budget per frame ({@link #runFor}): the shared state and
 * the skin are not thread-safe. Without a window ({@code Gdx.gl} null: tests, tools) the same steps run at once with
 * {@link #runAll()}, so there is one code path.
 *
 * <p>FIX-SPLASH-ASYNC: a step that only reads files into new objects nobody else holds yet (the game data read, ~20 s
 * with every pack) may be a <b>background</b> step ({@link #addBackground}): it runs on its own daemon thread while the
 * render thread keeps drawing the bar, and the next step starts on the render thread once it is done. A failure is
 * thrown on the render thread, at the step that failed. Before this, the read was one render-thread step and the window
 * froze with no bar for the whole read.
 *
 * <p>The static {@link #note} hook is set beside each "FINISHED LOADING x" log line of the loader.
 */
public final class LoadProgress implements ProgressSource {

    private static volatile String lastNote = "";
    private static volatile Consumer<String> noteListener;

    private final List<String> labelKeys = new ArrayList<>();
    private final List<Runnable> work = new ArrayList<>();
    private final List<Boolean> background = new ArrayList<>();
    private int done;
    /** the background step now running (null: none) and what it threw */
    private Thread running;
    private volatile Throwable failure;

    /** a step: {@code labelKey} is a language key shown while it runs ("Building the world..."), then the work */
    public LoadProgress add(String labelKey, Runnable step) {
        labelKeys.add(labelKey);
        work.add(step);
        background.add(false);
        return this;
    }

    /**
     * FIX-SPLASH-ASYNC: a step run on a background thread while the window keeps drawing. Only for work that reads into
     * fresh objects and touches no shared game state, skin or GL (the game data read).
     */
    public LoadProgress addBackground(String labelKey, Runnable step) {
        labelKeys.add(labelKey);
        work.add(step);
        background.add(true);
        return this;
    }

    /** every step of {@code other}, after this one's */
    public LoadProgress addAll(LoadProgress other) {
        labelKeys.addAll(other.labelKeys);
        work.addAll(other.work);
        background.addAll(other.background);
        return this;
    }

    public int total() {
        return work.size();
    }

    public int done() {
        return done;
    }

    public boolean finished() {
        return done >= work.size();
    }

    /** 0 to 1: the steps finished of all of them (1 when there are none) */
    public float fraction() {
        return work.isEmpty() ? 1f : (float) done / work.size();
    }

    /** the language key of the step that runs next (what the bar says while it works); null when finished */
    public String currentKey() {
        return finished() ? null : labelKeys.get(done);
    }

    /** true while a background step is running (the caller should draw and come back) */
    public boolean waiting() {
        return running != null && running.isAlive();
    }

    /**
     * Runs the next step, or starts it when it is a background step, or finishes the background step that ended;
     * false when there was nothing to do. While a background step is still running it returns at once (true).
     */
    public boolean step() {
        if (running != null) {
            if (running.isAlive()) {
                return true;
            }
            running = null;
            Throwable t = failure;
            failure = null;
            if (t != null) {
                rethrow(t);
            }
            done++;
            return true;
        }
        if (finished()) {
            return false;
        }
        if (background.get(done)) {
            Runnable r = work.get(done);
            Thread th = new Thread(() -> {
                try {
                    r.run();
                } catch (Throwable t) {
                    failure = t;
                }
            }, "futtoboru-load-" + labelKeys.get(done));
            th.setDaemon(true);
            running = th;
            th.start();
            return true;
        }
        work.get(done).run();
        done++;
        return true;
    }

    private static void rethrow(Throwable t) {
        if (t instanceof RuntimeException re) {
            throw re;
        }
        if (t instanceof Error e) {
            throw e;
        }
        throw new IllegalStateException(t);
    }

    /**
     * Runs steps until {@code nanos} are used up (at least one per call); true when everything is done. A background
     * step that is still running ends the call at once, so the frame is drawn.
     */
    public boolean runFor(long nanos) {
        long end = System.nanoTime() + nanos;
        do {
            if (!step()) {
                break;
            }
            if (waiting()) {
                break;
            }
        } while (!finished() && System.nanoTime() < end);
        return finished();
    }

    /** All the steps now (headless, tests, tools): a background step is waited for. */
    public void runAll() {
        while (!finished()) {
            step();
            Thread th = running;
            if (th != null) {
                try {
                    th.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("load interrupted", e);
                }
            }
        }
    }

    /** The loader finished {@code what} ("5 CONTINENTS"): beside each FINISHED LOADING log line. */
    public static void note(String what) {
        lastNote = what == null ? "" : what;
        Consumer<String> l = noteListener;
        if (l != null) {
            l.accept(lastNote);
        }
    }

    public static String lastNote() {
        return lastNote;
    }

    /** a test or a screen that wants every note (null = none) */
    public static void setNoteListener(Consumer<String> listener) {
        noteListener = listener;
    }
}
