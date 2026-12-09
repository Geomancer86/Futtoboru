package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * TAC66-12: the dead-ball men a side's sheet names, as original sheet slots (0..10, -1 none): the corner taker, the
 * free-kick taker (near their goal), the long-throw taker (throw-ins near their goal), and a named man-marker with the
 * opposing sheet slot he marks. Read by {@link SetPieceRole} and {@link UnitDefence}; a named man not on the field
 * leaves it to the best by attribute. Fixed before kick-off (an input); {@link #NONE} plays and hashes as before.
 */
public record NamedTakers(int corner, int freeKick, int longThrow, int marker, int markTarget) {

    /** Nobody named. */
    public static final NamedTakers NONE = new NamedTakers(-1, -1, -1, -1, -1);

    public NamedTakers {
        corner = slot(corner);
        freeKick = slot(freeKick);
        longThrow = slot(longThrow);
        marker = slot(marker);
        markTarget = slot(markTarget);
    }

    /** True when a marker and his man are both named. */
    public boolean marks() {
        return marker >= 0 && markTarget >= 0;
    }

    private static int slot(int s) {
        return s < 0 || s > 10 ? -1 : s;
    }

    /** True when nobody is named. */
    public boolean none() {
        return corner < 0 && freeKick < 0 && longThrow < 0 && !marks();
    }

    /** The same names with the marker's man at opposing sheet slot {@code target} (-1: none). */
    public NamedTakers withTarget(int target) {
        return new NamedTakers(corner, freeKick, longThrow, marker, target);
    }

    /** Mixes the names that are set (call only when not {@link #none()}). */
    void hashInto(StateHash h) {
        if (corner >= 0) {
            h.mix("take.corner", corner);
        }
        if (freeKick >= 0) {
            h.mix("take.freeKick", freeKick);
        }
        if (longThrow >= 0) {
            h.mix("take.longThrow", longThrow);
        }
        if (marks()) {
            h.mix("take.marker", marker);
            h.mix("take.markTarget", markTarget);
        }
    }
}
