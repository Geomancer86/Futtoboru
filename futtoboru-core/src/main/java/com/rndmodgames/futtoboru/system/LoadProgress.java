package com.rndmodgames.futtoboru.system;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * FIX-LOADING: a long load cut into named steps, so the splash (or a loading overlay) can draw a progress bar between
 * them. The steps run on the calling (render) thread, a time budget per frame ({@link #runFor}), never on another
 * thread: the shared state and the skin are not thread-safe. Without a window ({@code Gdx.gl} null: tests, tools) the
 * same steps run at once with {@link #runAll()}, so there is one code path.
 *
 * <p>The static {@link #note} hook is set beside each "FINISHED LOADING x" log line of the loader.
 */
public final class LoadProgress implements ProgressSource {

    private static volatile String lastNote = "";
    private static volatile Consumer<String> noteListener;

    private final List<String> labelKeys = new ArrayList<>();
    private final List<Runnable> work = new ArrayList<>();
    private int done;

    /** a step: {@code labelKey} is a language key shown while it runs ("Building the world..."), then the work */
    public LoadProgress add(String labelKey, Runnable step) {
        labelKeys.add(labelKey);
        work.add(step);
        return this;
    }

    /** every step of {@code other}, after this one's */
    public LoadProgress addAll(LoadProgress other) {
        labelKeys.addAll(other.labelKeys);
        work.addAll(other.work);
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

    /** Runs the next step; false when there was none. */
    public boolean step() {
        if (finished()) {
            return false;
        }
        work.get(done).run();
        done++;
        return true;
    }

    /** Runs steps until {@code nanos} are used up (at least one per call); true when everything is done. */
    public boolean runFor(long nanos) {
        long end = System.nanoTime() + nanos;
        do {
            if (!step()) {
                break;
            }
        } while (!finished() && System.nanoTime() < end);
        return finished();
    }

    /** All the steps now (headless, tests, tools). */
    public void runAll() {
        while (step()) {
            // each step runs in turn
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
