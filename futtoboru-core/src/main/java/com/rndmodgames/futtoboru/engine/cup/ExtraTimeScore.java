package com.rndmodgames.futtoboru.engine.cup;

import com.rndmodgames.futtoboru.data.Match;

/**
 * FIX-ET-WATCH: the extra time of a played match, read against its ninety minutes. The tie's resolver plays extra time
 * on the instant result after the match (C2-10, {@code extra-time:<id>}) and adds its goals to the match's score, with
 * no scorers and no events; the engine's play holds only the ninety minutes. So a watched (or rewatched) match shows
 * its ninety minutes, then the score after extra time ({@link #after}) with the extra time's own goals
 * ({@link #goals}): recorded score less the ninety minutes'. Pure: no draw, nothing written.
 */
public final class ExtraTimeScore {

    private ExtraTimeScore() {
    }

    /** True when {@code match} records extra time played and a score. */
    public static boolean played(Match match) {
        return match != null && Boolean.TRUE.equals(match.getExtraTime()) && match.getHomeGoals() != null
                && match.getAwayGoals() != null;
    }

    /**
     * The goals of extra time {home, away}: the recorded score less the ninety minutes' {@code home90}-{@code away90};
     * null when the match had no extra time or the record is below the ninety minutes (another match's record).
     */
    public static int[] goals(Match match, int home90, int away90) {
        if (!played(match)) {
            return null;
        }
        int home = match.getHomeGoals() - home90;
        int away = match.getAwayGoals() - away90;
        return home < 0 || away < 0 ? null : new int[] { home, away };
    }

    /**
     * The score after extra time {home, away} (the recorded score) when {@code match} went to extra time from the
     * ninety minutes' {@code home90}-{@code away90}; null otherwise (the ninety minutes are the result).
     */
    public static int[] after(Match match, int home90, int away90) {
        return goals(match, home90, away90) == null ? null
                : new int[] { match.getHomeGoals(), match.getAwayGoals() };
    }
}
