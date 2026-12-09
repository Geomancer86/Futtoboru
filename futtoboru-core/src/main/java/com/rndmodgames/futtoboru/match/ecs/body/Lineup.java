package com.rndmodgames.futtoboru.match.ecs.body;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Position;

/**
 * ENG-NVN: the places one side plays in: its slots (position + kick-off spot, as {@link Shape.Slot}), the slot of the
 * man who kicks off, and whether slot 0 is a goalkeeper. Eleven a side is exactly a {@link Shape}'s ({@link #of});
 * small sides (practice games, n from {@value #MIN_SIZE} to {@value #MAX_SIZE}, keeper or not) get a simple shape
 * scaled from the 2-3-5's proportions ({@link #small}). Slot order: keeper (if any), backs, halves, forwards; within a
 * line right to left, as in {@link Shape}.
 */
public record Lineup(List<Shape.Slot> slots, int kickerSlot, boolean keeper) {

    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 11;

    public Lineup {
        if (slots == null || slots.size() < MIN_SIZE || slots.size() > MAX_SIZE || kickerSlot < 0
                || kickerSlot >= slots.size()) {
            throw new IllegalArgumentException("1..11 slots and a kicker among them");
        }
        slots = List.copyOf(slots);
        if (keeper != (slots.get(0).position() == Position.GOALKEEPER)) {
            throw new IllegalArgumentException("slot 0 is the keeper exactly when the lineup has one");
        }
        for (int s = 1; s < slots.size(); s++) {
            if (slots.get(s).position() == Position.GOALKEEPER) {
                throw new IllegalArgumentException("only slot 0 may keep goal");
            }
        }
    }

    private static final Lineup[] OF_SHAPE = new Lineup[Shape.values().length];

    static {
        for (Shape shape : Shape.values()) {
            OF_SHAPE[shape.ordinal()] = new Lineup(shape.slots(), shape.kickerSlot(), true);
        }
    }

    /** The eleven places of {@code shape} (one shared instance per shape, no allocation). */
    public static Lineup of(Shape shape) {
        return OF_SHAPE[shape.ordinal()];
    }

    /** Number of men. */
    public int size() {
        return slots.size();
    }

    public Shape.Slot slot(int s) {
        return slots.get(s);
    }

    /**
     * A small side of {@code n} men (D: the 2-3-5's line shares 2/10 backs, 3/10 halves, 5/10 forwards of the
     * outfielders, rounded, at least one forward and, from three outfielders, one back). Depths and widths are the
     * 2-3-5's lines; men of a line spread evenly across its width.
     */
    public static Lineup small(int n, boolean keeper) {
        if (n < MIN_SIZE || n > MAX_SIZE) {
            throw new IllegalArgumentException("n a side: " + n);
        }
        if (n == MAX_SIZE && keeper) {
            return of(Shape.TWO_THREE_FIVE);
        }
        int out = keeper ? n - 1 : n;
        int backs = (int) Math.round(out * 0.2);
        int halves = (int) Math.round(out * 0.3);
        if (out >= 3 && backs == 0) {
            backs = 1;
        }
        while (out > 0 && backs + halves >= out) {
            if (halves > 0) {
                halves--;
            } else {
                backs--;
            }
        }
        int forwards = out - backs - halves;
        List<Shape.Slot> slots = new ArrayList<>(n);
        if (keeper) {
            slots.add(new Shape.Slot(Position.GOALKEEPER, 0.02, 0));
        }
        line(slots, backs, 0.30, 0.25, Position.FULL_BACK);
        line(slots, halves, 0.55, 0.55, Position.HALF_BACK);
        int firstForward = slots.size();
        line(slots, forwards, 1, 0.80, null);
        int kicker = firstForward;
        for (int s = firstForward; s < slots.size(); s++) {
            if (Math.abs(slots.get(s).lateral()) < Math.abs(slots.get(kicker).lateral())) {
                kicker = s;
            }
        }
        if (slots.isEmpty() || kicker >= slots.size()) {
            kicker = 0;
        }
        return new Lineup(slots, kicker, keeper);
    }

    private static void line(List<Shape.Slot> out, int count, double depth, double width, Position pos) {
        for (int i = 0; i < count; i++) {
            double lateral = count == 1 ? 0 : -width + 2 * width * i / (count - 1);
            out.add(new Shape.Slot(pos != null ? pos : forward(lateral), depth, lateral));
        }
    }

    /** A forward's position by his place across (negative lateral: the right, as in {@link Shape}). */
    private static Position forward(double lateral) {
        if (lateral <= -0.6) {
            return Position.RIGHT_WING;
        }
        if (lateral >= 0.6) {
            return Position.LEFT_WING;
        }
        if (lateral < -0.05) {
            return Position.INSIDE_RIGHT;
        }
        if (lateral > 0.05) {
            return Position.INSIDE_LEFT;
        }
        return Position.CENTRE_FORWARD;
    }
}
