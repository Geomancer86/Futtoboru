package com.rndmodgames.futtoboru.system.newgame;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.ProgressSource;

/**
 * FIX-LOADING (D31): where a new career's build is, for the loading view. The build runs on a worker and tells this
 * object its stage ({@link #stage}) and each close-season day ({@link #day}); the render thread reads it every frame
 * (a {@link ProgressSource}: the bar, the stage in words, "Days: 31 of 107"). Esc sets {@link #cancel()}.
 */
public final class StartRun implements StartProgress, ProgressSource {

    public static final String SETUP = "start_stage_setup";
    public static final String CLOSE_SEASON = "start_stage_close_season";
    public static final String DESK = "start_stage_desk";
    public static final String NOUN_DAYS = "start_noun_days";

    private volatile String stage = SETUP;
    private volatile int done;
    private volatile int total;
    private volatile LocalDate date;
    private volatile boolean cancelled;
    private volatile boolean finished;

    @Override
    public void stage(String key) {
        stage = key;
    }

    @Override
    public void day(int done, int total, LocalDate date) {
        this.stage = CLOSE_SEASON;
        this.done = done;
        this.total = total;
        this.date = date;
    }

    @Override
    public boolean cancelled() {
        return cancelled;
    }

    public void cancel() {
        cancelled = true;
    }

    /** the worker is over (well or not) */
    public void finish() {
        finished = true;
    }

    public LocalDate date() {
        return date;
    }

    /** setup is the first tenth, the days eight tenths, the desk the rest; a start with no days moves by stage */
    @Override
    public float fraction() {
        if (finished) {
            return 1f;
        }
        String s = stage;
        if (DESK.equals(s)) {
            return 0.92f;
        }
        if (CLOSE_SEASON.equals(s)) {
            return total <= 0 ? 0.1f : 0.1f + 0.8f * Math.min(1f, (float) done / total);
        }
        return 0.05f;
    }

    @Override
    public String currentKey() {
        return finished ? null : stage;
    }

    @Override
    public LoadProgress.Count progressCount() {
        return !finished && CLOSE_SEASON.equals(stage) && total > 0 ? new LoadProgress.Count(NOUN_DAYS, done, total) : null;
    }
}
