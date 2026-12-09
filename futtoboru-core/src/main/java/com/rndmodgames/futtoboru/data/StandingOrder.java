package com.rndmodgames.futtoboru.data;

import java.util.Locale;

/**
 * MATCH-02: the standing order given to the captain before kick-off, one conditional instruction for the change of
 * ends ("if we lead at the change, keep it tight"). When the match is not followed minute by minute, or the secretary
 * leaves the interval to the captain, he applies it by himself ({@link #resolve}). Stored on the team sheet with the
 * other orders to the captain (MD-01c).
 */
public enum StandingOrder {

    /** No standing order: the captain says nothing at the change. */
    NONE(null, null, null),
    /** If we lead at the change, keep it tight. */
    AHEAD_TIGHT(IntervalWord.TIGHT, null, null),
    /** If we are level at the change, go at them. */
    LEVEL_ATTACK(null, IntervalWord.ATTACK, null),
    /** If we are behind at the change, throw men forward. */
    BEHIND_ATTACK(null, null, IntervalWord.ATTACK);

    private final IntervalWord ahead;
    private final IntervalWord level;
    private final IntervalWord behind;

    StandingOrder(IntervalWord ahead, IntervalWord level, IntervalWord behind) {
        this.ahead = ahead;
        this.level = level;
        this.behind = behind;
    }

    /**
     * The word the order gives at the change of ends.
     *
     * @param goalsFor     the side's goals at half time
     * @param goalsAgainst the opponent's goals at half time
     * @return the word, or null when the order does not apply to this score (nothing said)
     */
    public IntervalWord resolve(int goalsFor, int goalsAgainst) {
        if (goalsFor > goalsAgainst) {
            return ahead;
        }
        return goalsFor == goalsAgainst ? level : behind;
    }

    /** @return the bundle key of the order in words ({@code standing_order_ahead_tight}) */
    public String labelKey() {
        return "standing_order_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return {@code order}, or {@link #NONE} for null */
    public static StandingOrder orNone(StandingOrder order) {
        return order != null ? order : NONE;
    }
}
