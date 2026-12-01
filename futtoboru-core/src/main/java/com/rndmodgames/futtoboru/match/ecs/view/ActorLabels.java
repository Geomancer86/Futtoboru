package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * Which names the viewer writes over the players (pure, headless): the ball carrier's surname always, and for the man
 * under the pointer his name and position. Names come from the match screen ({@link Names}); the pass only chooses.
 */
public final class ActorLabels {

    /** The closest player within this of the ball (on the ground) has it, metres. */
    public static final double CARRY_RADIUS_M = 1.5;
    /** Above this height the ball is in the air and nobody carries it, metres. */
    public static final double CARRY_MAX_BALL_Z_M = 1.2;

    /** The words of a player, by team ordinal and slot. */
    public interface Names {
        /** The surname, or null when unknown. */
        String surname(int team, int slot);

        /** The position's name, or null when unknown. */
        String position(int team, int slot);
    }

    private ActorLabels() {
    }

    /** Index of the man carrying the ball (closest within {@link #CARRY_RADIUS_M}, ball on the ground), or -1. */
    public static int carrier(double[] x, double[] y, int n, double ballX, double ballY, double ballZ) {
        if (ballZ > CARRY_MAX_BALL_Z_M) {
            return -1;
        }
        int best = -1;
        double bd = CARRY_RADIUS_M * CARRY_RADIUS_M;
        for (int i = 0; i < n; i++) {
            double dx = x[i] - ballX;
            double dy = y[i] - ballY;
            double d = dx * dx + dy * dy;
            if (d <= bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * Index of the man whose box (feet at {@code sx, sy}, {@code halfWidth} each side, {@code height} up) holds the
     * pointer; the nearest to the box's middle when several do; -1 for none or no pointer (NaN).
     */
    public static int hover(double[] sx, double[] sy, double[] halfWidth, double[] height, int n, double px,
            double py) {
        if (Double.isNaN(px) || Double.isNaN(py)) {
            return -1;
        }
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (Math.abs(px - sx[i]) <= halfWidth[i] && py >= sy[i] && py <= sy[i] + height[i]) {
                double dx = px - sx[i];
                double dy = py - (sy[i] + height[i] / 2);
                double d = dx * dx + dy * dy;
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
        }
        return best;
    }

    /** The label of a man: just the surname for the carrier, "Surname, Position" for the hovered one; null for no words. */
    public static String text(Names names, int team, int slot, boolean hovered) {
        if (names == null) {
            return null;
        }
        String surname = names.surname(team, slot);
        if (surname == null || surname.isBlank()) {
            return null;
        }
        if (!hovered) {
            return surname;
        }
        String position = names.position(team, slot);
        return position == null || position.isBlank() ? surname : surname + ", " + position;
    }
}
