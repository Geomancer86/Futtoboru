package com.rndmodgames.futtoboru.ui.gfx;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.PreferencesManager;

/**
 * VIEW-QPICK: the viewer's first-open benchmark (docs/design/MATCH_VIEWER_PLAN.md section 2.4). A few seconds of the
 * first real frames are timed; {@link #pick} turns the numbers into a picture quality (low, medium, high, ultra) that
 * Settings > Match shows as "Suggested: ..." and that Auto then uses. The player's own choice always wins: nothing
 * is measured when the Picture quality row is not Auto, nor headless, nor under {@code -Dfuttoboru.gfx.quality}.
 *
 * <p>The numbers are the work time of one viewer frame (ticks plus draw passes, not the wait for the display) and
 * the real time between frames, taken at the level the viewer was drawing at (High unless the machine is a CPU
 * renderer, which is never measured). The thresholds are {@code autoPick} in {@code gfx/quality.json}, placeholders
 * (D30). Pure logic apart from {@link #firstOpen}; nothing here touches a match result or any random source.
 */
public final class QualityPick {

    /** The preference id (see {@link MatchGraphics#prefKey}) of the measured suggestion; absent until measured. */
    public static final String SUGGESTED = "match_suggested";

    private QualityPick() {
    }

    /** The thresholds of {@code autoPick}; every field is required in the file, so a typo cannot go unseen. */
    public record Thresholds(int warmupFrames, int sampleFrames, double ultraMs, double highMs, double mediumMs,
            double slowFrameMs, double lowFrameMs) {

        private static final Set<String> FIELDS = Set.of("placeholder", "warmupFrames", "sampleFrames", "workMs",
                "slowFrameMs", "lowFrameMs");
        private static final Set<String> WORK_FIELDS = Set.of("ultra", "high", "medium");

        public static final Thresholds DEFAULTS = new Thresholds(120, 300, 3.0, 7.0, 12.0, 25.0, 50.0);

        public Thresholds {
            if (warmupFrames < 0 || sampleFrames < 10) {
                throw new IllegalArgumentException("autoPick: warmupFrames >= 0 and sampleFrames >= 10");
            }
            if (!(0 < ultraMs && ultraMs <= highMs && highMs <= mediumMs)) {
                throw new IllegalArgumentException("autoPick: workMs must rise from ultra to high to medium");
            }
            if (!(0 < slowFrameMs && slowFrameMs <= lowFrameMs)) {
                throw new IllegalArgumentException("autoPick: slowFrameMs must not exceed lowFrameMs");
            }
        }

        public static Thresholds parse(JsonValue node) {
            for (JsonValue f = node.child; f != null; f = f.next) {
                if (!FIELDS.contains(f.name)) {
                    throw new IllegalArgumentException("gfx/quality.json: autoPick: unknown field " + f.name);
                }
            }
            JsonValue work = node.get("workMs");
            if (work == null || !work.isObject()) {
                throw new IllegalArgumentException("gfx/quality.json: autoPick.workMs is missing");
            }
            for (JsonValue f = work.child; f != null; f = f.next) {
                if (!WORK_FIELDS.contains(f.name)) {
                    throw new IllegalArgumentException("gfx/quality.json: autoPick.workMs: unknown field " + f.name);
                }
            }
            for (String key : new String[] { "warmupFrames", "sampleFrames", "slowFrameMs", "lowFrameMs" }) {
                if (!node.has(key)) {
                    throw new IllegalArgumentException("gfx/quality.json: autoPick." + key + " is missing");
                }
            }
            for (String key : WORK_FIELDS) {
                if (!work.has(key)) {
                    throw new IllegalArgumentException("gfx/quality.json: autoPick.workMs." + key + " is missing");
                }
            }
            return new Thresholds(node.getInt("warmupFrames"), node.getInt("sampleFrames"), work.getDouble("ultra"),
                    work.getDouble("high"), work.getDouble("medium"), node.getDouble("slowFrameMs"),
                    node.getDouble("lowFrameMs"));
        }
    }

    /**
     * The decision: the 90th percentile of the frame work time picks the level (at or under the ultra number: ultra,
     * then high, then medium, else low); a slow display rate caps it (a 90th percentile frame over {@code slowFrameMs}
     * allows medium at most, over {@code lowFrameMs} only low).
     */
    public static String pick(Thresholds t, double workP90Ms, double frameP90Ms) {
        String byWork = workP90Ms <= t.ultraMs() ? GraphicsQuality.ULTRA
                : workP90Ms <= t.highMs() ? GraphicsQuality.HIGH
                        : workP90Ms <= t.mediumMs() ? GraphicsQuality.MEDIUM : GraphicsQuality.LOW;
        if (frameP90Ms > t.lowFrameMs()) {
            return GraphicsQuality.LOW;
        }
        if (frameP90Ms > t.slowFrameMs() && GraphicsQuality.QUALITIES.indexOf(byWork) > 1) {
            return GraphicsQuality.MEDIUM;
        }
        return byWork;
    }

    /** Whether this is a level the suggestion may hold. */
    public static boolean valid(String level) {
        return level != null && GraphicsQuality.QUALITIES.contains(level);
    }

    /** The 90th percentile of the values (nearest rank); 0 for none. */
    static double percentile90(double[] values, int count) {
        if (count <= 0) {
            return 0;
        }
        double[] sorted = Arrays.copyOf(values, count);
        Arrays.sort(sorted);
        return sorted[Math.min(count - 1, (int) Math.ceil(count * 0.9) - 1)];
    }

    /** Collects frame timings; done after the warm-up and the sample, then {@link #result()} says the level. */
    public static final class Probe {
        private final Thresholds t;
        private final Consumer<String> store;
        private final double[] work;
        private final double[] frame;
        private int seen;
        private int taken;
        private String result;

        public Probe(Thresholds t, Consumer<String> store) {
            this.t = t;
            this.store = store;
            this.work = new double[t.sampleFrames()];
            this.frame = new double[t.sampleFrames()];
        }

        /**
         * One viewer frame.
         *
         * @param frameSeconds real time since the last frame
         * @param workNanos time the viewer spent on this frame
         */
        public void sample(double frameSeconds, long workNanos) {
            if (result != null) {
                return;
            }
            seen++;
            if (seen <= t.warmupFrames()) {
                return;
            }
            // a pause for a loading hitch or a dragged window is not the machine's speed
            if (frameSeconds > 0.25) {
                if (seen > t.warmupFrames() + 4 * t.sampleFrames() && taken > 0) {
                    finish();
                }
                return;
            }
            work[taken] = workNanos / 1e6;
            frame[taken] = frameSeconds * 1000.0;
            taken++;
            if (taken >= t.sampleFrames()) {
                finish();
            }
        }

        private void finish() {
            result = pick(t, percentile90(work, taken), percentile90(frame, taken));
            store.accept(result);
        }

        public boolean done() {
            return result != null;
        }

        /** The level picked, null while measuring. */
        public String result() {
            return result;
        }
    }

    /**
     * The probe of this viewer, or null when nothing should be measured: not a real desktop window (headless, tests,
     * the in-memory preferences of the test run), the level forced on the command line, the player's own Picture
     * quality choice (anything but Auto), a CPU renderer (Low already), or a suggestion already stored.
     */
    public static Probe firstOpen(GraphicsQuality quality) {
        if (Gdx.app == null || Gdx.app.getType() != Application.ApplicationType.Desktop || Gdx.graphics == null
                || Gdx.gl == null || PreferencesManager.inMemory()) {
            return null;
        }
        if (System.getProperty(GraphicsQuality.QUALITY_PROPERTY) != null
                || GraphicsQuality.isSoftwareRenderer(GfxFallback.glRenderer())) {
            return null;
        }
        Preferences prefs = PreferencesManager.open();
        if (prefs == null || !MatchGraphics.AUTO.equals(MatchGraphics.quality(prefs.getString(
                MatchGraphics.prefKey(MatchGraphics.QUALITY), null)))
                || valid(prefs.getString(MatchGraphics.prefKey(SUGGESTED), null))) {
            return null;
        }
        return new Probe(quality.autoPick(), level -> {
            prefs.putString(MatchGraphics.prefKey(SUGGESTED), level);
            prefs.flush();
        });
    }
}
