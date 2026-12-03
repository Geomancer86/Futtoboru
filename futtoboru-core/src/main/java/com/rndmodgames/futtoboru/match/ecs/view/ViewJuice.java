package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * C-14: the small "juice" of the big moments, all of it view state on the view clock (it stops while paused and never
 * reaches the simulation or the StateHash): a short hold of the picture on a goal ({@link #HOLD_S}), a directional
 * kick of the camera on woodwork and saves, and a brief flash at the goalmouth that scored. One strength (0 turns
 * everything off: the camera-shake switch and Reduce motion set it) and the watch speed scale all three: at 2x the
 * effects are half, at 4x a quarter.
 */
public final class ViewJuice {

    /** The picture holds this long on a goal (view seconds; 80-120 ms). placeholder (D30) */
    public static final double HOLD_S = 0.10;
    /** Peak kick of a post or bar, and of a save, art pixels. placeholder (D30) */
    public static final double WOODWORK_KICK_PX = 3.0;
    public static final double SAVE_KICK_PX = 2.0;
    public static final double KICK_S = 0.20;
    public static final double FLASH_S = 0.22;
    /** Peak white of the goalmouth flash. placeholder (D30) */
    public static final double FLASH_PEAK = 0.5;

    private double strength = 1.0;
    private double speed = 1.0;
    private double flashStart = Double.NEGATIVE_INFINITY;
    private int flashGoal; // 0 = the goal at -x, 1 = the goal at +x

    /** 0 (all off) to 1 (full) */
    public void setStrength(double strength) {
        this.strength = Double.isNaN(strength) ? 0 : Math.max(0, Math.min(1, strength));
    }

    public double strength() {
        return strength;
    }

    /** the watch speed (1x, 2x, 4x) */
    public void setSpeed(double speed) {
        this.speed = speed >= 1 ? speed : 1.0;
    }

    /** strength scaled down for the speed: 1, 1/2, 1/4 */
    public double factor() {
        return strength / speed;
    }

    /**
     * Reads one event at view time {@code now}: woodwork and saves kick the camera toward the goal, a goal starts
     * the flash.
     *
     * @return how long to hold the picture (view seconds), 0 for any event but a goal
     */
    public double onEvent(MatchEvent e, double now, CameraShake shake) {
        double f = factor();
        if (e == null || !(f > 0)) {
            return 0;
        }
        int dir = e.x() < 0 ? -1 : 1;
        if (e.type() == MatchEventType.WOODWORK && shake != null) {
            shake.kickToward(-dir * WOODWORK_KICK_PX * f, 0, KICK_S);
        } else if (e.type() == MatchEventType.SAVE && shake != null) {
            shake.kickToward(-dir * SAVE_KICK_PX * f, 0, KICK_S);
        } else if (e.type() == MatchEventType.GOAL) {
            flashStart = now;
            flashGoal = dir < 0 ? 0 : 1;
            return HOLD_S * f;
        }
        return 0;
    }

    /** the flash's white (0..{@link #FLASH_PEAK}) at view time {@code now}; 0 when none */
    public double flashAlpha(double now) {
        double age = now - flashStart;
        double f = factor();
        if (!(f > 0) || age < 0 || age >= FLASH_S) {
            return 0;
        }
        double k = 1 - age / FLASH_S;
        return FLASH_PEAK * f * k * k;
    }

    /** the first post index (0 or 2) of the goal that last scored; the flash fills its mouth */
    public int flashPost() {
        return flashGoal * 2;
    }
}
