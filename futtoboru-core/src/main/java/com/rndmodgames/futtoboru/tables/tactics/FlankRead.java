package com.rndmodgames.futtoboru.tables.tactics;

import com.rndmodgames.futtoboru.ui.TacticBoard;

/**
 * UXP-18: the flank read under the primary action of the Tactics screen. From the opponent's eleven as the club's own
 * scouts rate them ({@code PerceptionStars.Rating}, so the spread of the stars follows the observer, D46) it reads which
 * of their two sides is the weaker, and says to play on the side that meets it: the opponent's left is the side on
 * our right. It is "sure" only when the stars of the two sides do not overlap in the observer's own spread; else it
 * says "seems". With no match, no report or too few men seen it says plainly that the club does not know. No rule:
 * words only.
 */
public final class FlankRead {

    /** a man this far out from the middle (of the board's -1..1) belongs to a flank */
    static final double WIDE = 0.25;
    /** half stars the sides' average must differ by to name a weaker one */
    static final double GAP = 1.0;

    public enum Kind {
        NO_MATCH, NO_REPORT, UNSEEN, ALIKE, WEAK_LEFT, WEAK_RIGHT
    }

    /** @param sure the two sides' stars do not overlap in the observer's spread */
    public record Read(Kind kind, boolean sure) {
        /** the bundle key of the line */
        public String key() {
            String base = "uxp18_flank_" + kind.name().toLowerCase();
            return (kind == Kind.WEAK_LEFT || kind == Kind.WEAK_RIGHT) && !sure ? base + "_maybe" : base;
        }

        /** true when the club knows nothing of their flanks */
        public boolean unknown() {
            return kind == Kind.NO_MATCH || kind == Kind.NO_REPORT || kind == Kind.UNSEEN;
        }
    }

    private FlankRead() {
    }

    /**
     * @param haveOpponent a next match with a known opponent is fixed
     * @param opposition   the overlay of the filed scout report (null or without men: no report)
     */
    public static Read of(boolean haveOpponent, TacticBoard.Opposition opposition) {
        if (!haveOpponent) {
            return new Read(Kind.NO_MATCH, false);
        }
        if (opposition == null || !opposition.available()) {
            return new Read(Kind.NO_REPORT, false);
        }
        double[] left = new double[3]; // n, sum of lo, sum of hi
        double[] right = new double[3];
        for (TacticBoard.Foe f : opposition.men()) {
            if (!f.stars().seen() || Math.abs(f.lateral()) < WIDE) {
                continue;
            }
            double[] side = f.lateral() > 0 ? left : right; // positive lateral: on the opponent's own left
            side[0]++;
            side[1] += f.stars().lo();
            side[2] += f.stars().hi();
        }
        if (left[0] == 0 || right[0] == 0) {
            return new Read(Kind.UNSEEN, false);
        }
        double lMid = (left[1] + left[2]) / (2 * left[0]);
        double rMid = (right[1] + right[2]) / (2 * right[0]);
        if (Math.abs(lMid - rMid) < GAP) {
            return new Read(Kind.ALIKE, false);
        }
        boolean leftWeak = lMid < rMid;
        double[] weak = leftWeak ? left : right;
        double[] strong = leftWeak ? right : left;
        boolean sure = strong[1] / strong[0] > weak[2] / weak[0];
        return new Read(leftWeak ? Kind.WEAK_LEFT : Kind.WEAK_RIGHT, sure);
    }
}
