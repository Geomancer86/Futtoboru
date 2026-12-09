package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.match.ecs.ai.Captain;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * ECS-CMD (D46): how well an order suits the match as it stands, in words and 1-5 stars, and the "why" of each order.
 * The judgement reads the score and the minute only (what everyone on the ground sees), so the stars are exact: the
 * captain's own call ({@link Captain#order}) is "just right", an order that pulls the same way is sound, one that pulls
 * against the score is doubtful or ill-judged. A style has no judgement (it depends on the men, not the score). Pure:
 * no draw, no state. Placeholder bands (D30).
 */
public final class OrderAdvice {

    /** No judgement for this order (a style). */
    public static final int NONE = 0;
    /** The minute from which a lead or a deficit counts as late (an average captain's, {@link Captain#LATE_MINUTE}). */
    static final double LATE = Captain.LATE_MINUTE;

    private OrderAdvice() {
    }

    /**
     * The band 1..5 of an order for a side {@code goalDiff} up (negative: behind) at {@code minute} (on 90), or
     * {@link #NONE} when the order has no judgement.
     */
    public static int band(MatchCommand.Kind kind, int arg, int goalDiff, double minute) {
        return switch (kind) {
            case SHAPE -> shapeBand(Shape.values()[arg], goalDiff, minute);
            case INSTRUCTION -> instructionBand(TeamInstruction.values()[arg], goalDiff, minute);
            default -> NONE;
        };
    }

    static int instructionBand(TeamInstruction order, int goalDiff, double minute) {
        TeamInstruction call = Captain.order(goalDiff, minute, 0.5);
        if (order == call) {
            return call == TeamInstruction.NONE ? 4 : 5;
        }
        if (order == TeamInstruction.NONE) {
            return 2; // the captain would order something: leaving it is doubtful
        }
        boolean late = minute >= LATE;
        int lean = lean(order);
        if (goalDiff == 0) {
            return lean == 0 ? 4 : 3;
        }
        int want = goalDiff < 0 ? 1 : -1;
        if (lean == want) {
            return 4;
        }
        if (lean == 0) {
            return 3;
        }
        return late ? 1 : 2;
    }

    /** +1 an order that goes at them, -1 one that holds what they have, 0 neither. */
    static int lean(TeamInstruction order) {
        return switch (order) {
            case PRESS, BACKS_UP, LONG_KICKS -> 1;
            case STAY_HOME, MAN_FOR_MAN, KEEP_TIGHT -> -1;
            default -> 0;
        };
    }

    static int shapeBand(Shape shape, int goalDiff, double minute) {
        int forwards = switch (shape) {
            case TWO_THREE_FIVE -> 0;
            case TWO_TWO_SIX -> 1;
            case ONE_TWO_SEVEN -> 2;
            case ONE_THREE_SIX -> 1; // TAC-03: one forward more, and one back fewer
            case W_M -> 0; // ERA-25: not an in-match order (Shape.inMatchOrder); read as the 2-3-5's men
            // TAC65-02/05: the 1958-70 shapes (in-match orders from their season) read as balanced (placeholder)
            case FOUR_TWO_FOUR, FOUR_THREE_THREE, FOUR_FOUR_TWO, CATENACCIO, ONE_THREE_THREE_THREE -> 0;
        };
        boolean late = minute >= LATE;
        if (goalDiff > 0) {
            return forwards == 0 ? 5 : forwards == 1 ? (late ? 1 : 2) : 1;
        }
        if (goalDiff == 0) {
            return forwards == 0 ? 4 : forwards == 1 ? 3 : 2;
        }
        boolean deep = goalDiff <= -2;
        if (forwards == 0) {
            return late || deep ? 2 : 3;
        }
        if (forwards == 1) {
            return late || deep ? 4 : 3;
        }
        return late && deep ? 5 : late || deep ? 3 : 2;
    }

    /** The word of a band ("Ill-judged" .. "Just right"); null for no judgement. */
    public static String wordKey(int band) {
        return band <= NONE ? null : "watch_fit_" + Math.min(5, band);
    }

    /** The stars of a band: whole and exact (the score is seen alike by all). */
    public static PerceptionStars.Rating stars(int band) {
        return PerceptionStars.whole(band);
    }

    /** The "why" of an order: what it makes the side do, one tooltip each. */
    public static String whyKey(MatchCommand.Kind kind, int arg) {
        return switch (kind) {
            case SHAPE -> "watch_why_shape_" + Shape.values()[arg].name().toLowerCase(java.util.Locale.ROOT);
            case STYLE -> "watch_why_style_"
                    + com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle.values()[arg].name().toLowerCase(java.util.Locale.ROOT);
            case INSTRUCTION -> "watch_why_" + TeamInstruction.values()[arg].name().toLowerCase(java.util.Locale.ROOT);
            default -> null;
        };
    }
}
