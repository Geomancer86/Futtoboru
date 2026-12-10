package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;

/**
 * UXP-08 (D46): a figure's movement in a word, pure. Two readings of the same line (this week's takings and last
 * week's, the balance now and a few weeks ago) become rising, steady or falling; a difference within
 * {@link #STEADY_SHARE} of the larger reading is steady. The share is a placeholder (D30).
 */
public final class FinanceTrend {

    /** a change within this share of the larger reading reads as steady (placeholder, D30) */
    public static final BigDecimal STEADY_SHARE = new BigDecimal("0.05");

    /** what the figure did */
    public enum Move {
        /** no earlier reading to set it against */
        UNKNOWN,
        RISING,
        STEADY,
        FALLING
    }

    private FinanceTrend() {
    }

    /** @return how {@code now} stands against {@code before}; UNKNOWN when either is missing */
    public static Move of(BigDecimal now, BigDecimal before) {
        if (now == null || before == null) {
            return Move.UNKNOWN;
        }
        BigDecimal diff = now.subtract(before);
        BigDecimal larger = now.abs().max(before.abs());
        if (diff.abs().compareTo(larger.multiply(STEADY_SHARE)) <= 0) {
            return Move.STEADY;
        }
        return diff.signum() > 0 ? Move.RISING : Move.FALLING;
    }

    /** @return the language key of a move's word ("Rising", "Steady", "Falling", "Too early to say") */
    public static String wordKey(Move move) {
        switch (move) {
            case RISING:
                return "uxp08_trend_rising";
            case STEADY:
                return "uxp08_trend_steady";
            case FALLING:
                return "uxp08_trend_falling";
            default:
                return "uxp08_trend_unknown";
        }
    }
}
