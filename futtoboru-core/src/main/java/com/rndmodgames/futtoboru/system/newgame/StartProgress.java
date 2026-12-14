package com.rndmodgames.futtoboru.system.newgame;

import java.time.LocalDate;

/**
 * FIX-START-HOLIDAY (D31): told each day a new career's close season moves on before the desk day ({@link AugustStart}),
 * from the thread that builds the career (New Career runs it on a worker and shows "Day 31 of 107: 31 Jan 1965").
 * {@link #cancelled()} true stops the run before the next day: the career then begins on the day reached.
 */
public interface StartProgress {

    /** nobody listens, nothing cancels */
    StartProgress NONE = (done, total, date) -> {
    };

    /** @param done days played so far, @param total days to the desk day, @param date the game's date now */
    void day(int done, int total, LocalDate date);

    /** FIX-LOADING: the build enters a named stage (a language key: "start_stage_close_season") */
    default void stage(String key) {
    }

    /** true to stop before the next day (the career begins on the day reached) */
    default boolean cancelled() {
        return false;
    }
}
