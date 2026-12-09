package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.data.Position;

/**
 * TB-03 (D90): how well a man suits a place of the shape, in the five bands the tactics board glows by. It adds no
 * rule: the band is the cut of {@link TeamRatings#fit}, the factor the team sheet already multiplies a man's rating by
 * in a place (his own place or a kin place 1.0, same line 0.93, position unknown 0.85, next line 0.8, two lines apart
 * 0.7, keeper and outfield player 0.5). Placeholder cuts (D30).
 */
public final class SlotFit {

    /** the factor each band from 2 to 5 starts at (below the first: band 1, unsuited) */
    private static final double[] CUTS = { 0.8, 0.85, 0.93, 1.0 };

    private SlotFit() {
    }

    /** @return the band 1 (unsuited) .. 5 (natural) of a man whose own place is {@code natural} in {@code slot}; 0 for no place */
    public static int band(Position natural, Position slot) {
        if (slot == null) {
            return 0;
        }
        double f = TeamRatings.fit(natural, slot);
        int band = 1;
        for (double c : CUTS) {
            if (f >= c - 1e-9) {
                band++;
            }
        }
        return band;
    }

    /** @return the bundle key of a band's word ({@code tac_fit_1..5}) */
    public static String wordKey(int band) {
        return "tac_fit_" + band;
    }
}
