package com.rndmodgames.futtoboru.engine.injuries;

import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * GP-04 (FUT-07 card 20): "hurt enough?" The trainer's read of a man hurt and still standing, before the secretary
 * calls the substitute: words and 1-5 stars ({@link PerceptionStars}, spread = the trainer's doubt), from the same
 * condition the trainer's advice reads ({@link HurtMen#advice}); and the law of the day in one key. No draw.
 * Placeholders (D30): no source rates a 1965 trainer's eye.
 */
public final class HurtRead {

    /** the cuts of the condition (0..100) between the five words, rising */
    public static final double[] CUTS = { 50, 65, 80, 92 };
    /** the trainer's doubt, in attribute points either side (placeholder) */
    public static final double SPREAD = 1.0;

    /** @param band 1 (he is done) .. 5 (he can play on) */
    public record Read(int band, PerceptionStars.Rating stars) {
        /** @return the bundle key of his words ({@code hurt_read_1..5}) */
        public String key() {
            return "hurt_read_" + band;
        }
    }

    private HurtRead() {
    }

    /** @return the trainer's read of a man whose condition is {@code condition} */
    public static Read of(double condition) {
        return new Read(PerceptionStars.band(condition, CUTS), PerceptionStars.around(condition, CUTS, SPREAD));
    }

    /**
     * What the law of the day allows, as a bundle key: {0} = substitutes left. Null when the rules allow none.
     * {@code hurt_law_any}, {@code hurt_law_injury} (an injured man only), {@code hurt_law_interval} (only up to
     * half-time), {@code hurt_law_none_left}.
     */
    public static String lawKey(InstantSubstitutes.AtInterval bench) {
        if (bench == null || bench.rule() == null || !bench.rule().allows()) {
            return null;
        }
        if (bench.left() <= 0) {
            return "hurt_law_none_left";
        }
        if (bench.rule().window() == com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow.INTERVAL) {
            return "hurt_law_interval";
        }
        return bench.rule().reason() == com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason.ANY
                ? "hurt_law_any" : "hurt_law_injury";
    }
}
