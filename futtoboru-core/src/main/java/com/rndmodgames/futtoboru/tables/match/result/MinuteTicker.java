package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * CMP-01: the instant result told minute by minute. A pure clock over the stored goal minutes: the match's 90 minutes
 * (longer when a goal is later) pass in {@link #SECONDS} seconds, the score and the scorers appear as their minute
 * comes, and {@link #skip()} jumps to the final score. No engine involved (D40-2).
 */
public final class MinuteTicker {

    /** Real seconds the whole match takes on the ticker (about 20, CMP-01). */
    public static final float SECONDS = 20f;
    /** Minutes of a match. */
    public static final int MINUTES = 90;
    /** Half time. */
    public static final int HALF = 45;

    /** A goal as the ticker tells it. */
    public record Goal(int minute, boolean home, String scorer) {
    }

    private final List<Goal> goals;
    private final int length;
    private float elapsed;
    /** MATCH-02: the minute the clock stops at until {@link #release()} (the change of ends); -1: none */
    private int holdAt = -1;

    public MinuteTicker(List<Goal> goals) {
        this.goals = new ArrayList<>(goals != null ? goals : List.of());
        this.goals.sort(Comparator.comparingInt(Goal::minute));
        int last = this.goals.isEmpty() ? 0 : this.goals.get(this.goals.size() - 1).minute();
        this.length = Math.max(MINUTES, last);
    }

    /** Lets {@code seconds} of real time pass (never past a hold). */
    public void advance(float seconds) {
        if (seconds > 0) {
            float cap = holdAt >= 0 ? Math.min(SECONDS, holdAt * SECONDS / length) : SECONDS;
            elapsed = Math.max(elapsed, Math.min(cap, elapsed + seconds));
        }
    }

    /** MATCH-02: the clock stops at {@code minute} until {@link #release()} (a skip still ends the match). */
    public void holdAt(int minute) {
        holdAt = minute;
    }

    /** MATCH-02: the hold is lifted; the clock runs on. */
    public void release() {
        holdAt = -1;
    }

    /** MATCH-02: true while the clock stands at its hold minute. */
    public boolean held() {
        return holdAt >= 0 && !finished() && minute() >= holdAt;
    }

    /** Real seconds passed on this ticker (MATCH-02: a ticker rebuilt after the interval word starts from here). */
    public float elapsed() {
        return elapsed;
    }

    /** MATCH-02: the clock starts from {@code seconds} already passed (a ticker rebuilt at the change of ends). */
    public void resumeFrom(float seconds) {
        elapsed = Math.max(0, Math.min(SECONDS, seconds));
    }

    /** One press: straight to the final whistle. */
    public void skip() {
        elapsed = SECONDS;
    }

    public boolean finished() {
        return elapsed >= SECONDS;
    }

    /** The minute of the match now (0 at kick-off, {@link #length()} at the end). */
    public int minute() {
        return finished() ? length : (int) Math.floor(elapsed / SECONDS * length + 1e-4); // float steps
    }

    /** The match's length on the ticker: 90, or the last goal's minute when later. */
    public int length() {
        return length;
    }

    /** The goals scored by now, in minute order. */
    public List<Goal> shown() {
        int now = minute();
        List<Goal> out = new ArrayList<>();
        for (Goal g : goals) {
            if (g.minute() <= now) {
                out.add(g);
            }
        }
        return out;
    }

    public int homeScore() {
        return (int) shown().stream().filter(Goal::home).count();
    }

    public int awayScore() {
        return shown().size() - homeScore();
    }
}
