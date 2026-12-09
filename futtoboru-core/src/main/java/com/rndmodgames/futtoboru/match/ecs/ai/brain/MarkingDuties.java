package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import java.util.Arrays;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Position;

/**
 * B-08 marking duties as data (FUT-03 "team and era", option A): which opposing position each defending position
 * takes when the other side has the ball, from the {@code marking} block of {@code gamedata/core/engine/brains.json}.
 * For each of a side's positions, an ordered list of opposing positions; a man takes the first of them, on his own side
 * of the field, that nobody of his side has taken yet. "His own side": the opponent's kick-off spot, seen from this
 * side (lateral mirrored), lies within {@link #lateralShare} of half the width of his own. Positions are processed in
 * the file's order, slots of one position in slot order. Which line takes the wing men is era research (lane T): the
 * shipped table is placeholder (D30). Immutable.
 */
public final class MarkingDuties {

    /** No duties: every marker marks the nearest man (the pre-B-08 rule). */
    public static final MarkingDuties NONE = new MarkingDuties(new int[0], new int[0][], 0);

    /** The positions that have duties (Position ordinals), in processing order. */
    private final int[] order;
    /** For each entry of {@link #order}, the opposing positions it may take (Position ordinals), in preference order. */
    private final int[][] takes;
    /** How far apart (share of half the width) a man's kick-off spot and his opponent's mirrored spot may be. */
    public final double lateralShare;

    MarkingDuties(int[] order, int[][] takes, double lateralShare) {
        this.order = order.clone();
        this.takes = new int[takes.length][];
        for (int k = 0; k < takes.length; k++) {
            this.takes[k] = takes[k].clone();
        }
        this.lateralShare = lateralShare;
    }

    /** Positions with a duty, in processing order (Position ordinals; a copy). */
    public int[] order() {
        return order.clone();
    }

    public int size() {
        return order.length;
    }

    /** The position (ordinal) of entry {@code k}. */
    public int position(int k) {
        return order[k];
    }

    /** The opposing positions (ordinals) entry {@code k} may take, in preference order. */
    public int takes(int k, int pref) {
        return takes[k][pref];
    }

    public int prefs(int k) {
        return takes[k].length;
    }

    /** Parses a {@code marking} block; {@code null} gives {@link #NONE}. Throws on unknown positions or a bad share. */
    static MarkingDuties parse(JsonValue m) {
        if (m == null) {
            return NONE;
        }
        double share = m.getDouble("lateralShare", 0.45);
        if (!(share > 0 && share <= 2)) {
            throw new IllegalArgumentException("brains.json: marking.lateralShare " + share + " outside 0..2");
        }
        JsonValue duties = m.get("duties");
        int n = 0;
        for (JsonValue v = duties == null ? null : duties.child; v != null; v = v.next) {
            n++;
        }
        int[] order = new int[n];
        int[][] takes = new int[n][];
        int k = 0;
        for (JsonValue v = duties == null ? null : duties.child; v != null; v = v.next, k++) {
            order[k] = position(v.name).ordinal();
            for (int q = 0; q < k; q++) {
                if (order[q] == order[k]) {
                    throw new IllegalArgumentException("brains.json: marking: " + v.name + " twice");
                }
            }
            int c = 0;
            for (JsonValue t = v.child; t != null; t = t.next) {
                c++;
            }
            takes[k] = new int[c];
            int j = 0;
            for (JsonValue t = v.child; t != null; t = t.next) {
                takes[k][j++] = position(t.asString()).ordinal();
            }
        }
        return new MarkingDuties(order, takes, share);
    }

    private static Position position(String name) {
        try {
            return Position.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("brains.json: marking: unknown position " + name, e);
        }
    }

    @Override
    public String toString() {
        StringBuilder b = new StringBuilder("MarkingDuties[share=").append(lateralShare);
        for (int k = 0; k < order.length; k++) {
            b.append(' ').append(Position.values()[order[k]]).append("->").append(Arrays.toString(takes[k]));
        }
        return b.append(']').toString();
    }
}
