package com.rndmodgames.futtoboru.match.ecs.body;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * A player's body on the pitch (E-13): a circle on the ground plane (axes as the ball: x along the pitch, y across,
 * origin at the centre spot; SI units, doubles). Written by {@link LocomotionSystem} (movement) and
 * {@link ContactSystem} (collisions, falls).
 */
public final class BodyComponent implements Component, HashedComponent {

    public final Team team;
    /** Slot in the team's shape (0 = keeper), see {@link Shape}. */
    public final int slot;
    /** Circle radius, m (physique by position, D22). */
    public final double radius;
    /** Body mass without kit, kg (physique by position, D22). */
    public final double bodyMassKg;

    public double x, y;
    public double vx, vy;
    /** Position at the start of the current tick (before locomotion), for swept contacts. */
    public double prevX, prevY;
    /**
     * Direction the player faces, rad (0 = +x, counter-clockwise); the direction of motion while moving. Read it with
     * {@link #facing()}: after {@link #turn(double, double)} it is {@code StrictMath.atan2(fy, fx)}, worked out only
     * when read (E-19c: the simulation itself reads it only at half-time and in the state hash).
     */
    private double facing;
    /** True when {@link #facing} is owed {@code atan2(fy, fx)} of the unit vector set by {@link #turn}. */
    private boolean facingOwed;
    /**
     * Unit vector of the facing. Write it only through {@link #turn(double, double)} or {@link #face(double)}, which
     * keep the angle in step.
     */
    public double fx, fy;
    /** Body plus kit (boots as they soak, shin pads), kg; refreshed every tick by locomotion. */
    public double massKg;
    /** Ticks left without full control after a stumble. */
    public int stumbleTicks;
    /** Ticks left on the ground after a knock-down (no control, no contacts given). */
    public int downTicks;
    /**
     * B-01: ticks left in the flight of a keeper's dive (committed: no control, he flies on at the launch velocity;
     * his hands reach further, {@code ActionParams#diveReachMinM}).
     */
    public int diveTicks;
    /** B-01: ticks left on the ground after a dive (no control, the ball only if he holds it). */
    public int diveRecoverTicks;
    /**
     * B-04: ticks left in a tackler's lunge (committed: he runs on at the launch velocity, his foot reaches further,
     * {@code ActionParams#tackleReachMinM}); ended early when he plays the ball or meets a man (a trip, B-16).
     */
    public int lungeTicks;

    public BodyComponent(Team team, int slot, double radius, double bodyMassKg, double x, double y, double facing) {
        if (team == null || !(radius > 0) || !(bodyMassKg > 0)) {
            throw new IllegalArgumentException("team, radius and mass are required");
        }
        this.team = team;
        this.slot = slot;
        this.radius = radius;
        this.bodyMassKg = bodyMassKg;
        this.massKg = bodyMassKg;
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        face(facing);
    }

    /** Sets the facing angle and its unit vector (spawn time, tests: uses StrictMath.cos/sin). */
    public void face(double angle) {
        facing = angle;
        facingOwed = false;
        fx = StrictMath.cos(angle);
        fy = StrictMath.sin(angle);
    }

    /**
     * Turns to the unit vector (hx, hy): the angle becomes {@code StrictMath.atan2(hy, hx)}, computed at the next
     * {@link #facing()} (the same bits as computing it now, since only this method and {@link #face} move the vector).
     */
    public void turn(double hx, double hy) {
        fx = hx;
        fy = hy;
        facingOwed = true;
    }

    /** Direction the player faces, rad in [-pi, pi] (0 = +x, counter-clockwise). */
    public double facing() {
        if (facingOwed) {
            facing = StrictMath.atan2(fy, fx);
            facingOwed = false;
        }
        return facing;
    }

    /** Turns about: the vector reversed, the angle moved by pi toward zero (half-time change of ends). */
    public void turnAbout() {
        double f = facing();
        fx = -fx;
        fy = -fy;
        facing = f >= 0 ? f - StrictMath.PI : f + StrictMath.PI;
    }

    public double speed() {
        return Math.sqrt(vx * vx + vy * vy);
    }

    public boolean isDown() {
        return downTicks > 0;
    }

    /** B-01: in a dive, in the air or getting up from it. */
    public boolean isDiving() {
        return diveTicks > 0 || diveRecoverTicks > 0;
    }

    /** On the ground: knocked down, or getting up after a dive (B-01). */
    public boolean onGround() {
        return downTicks > 0 || diveRecoverTicks > 0;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("body.team", team.ordinal());
        h.mix("body.slot", slot);
        h.mix("body.radius", radius);
        h.mix("body.bodyMass", bodyMassKg);
        h.mix("body.x", x);
        h.mix("body.y", y);
        h.mix("body.vx", vx);
        h.mix("body.vy", vy);
        h.mix("body.prevX", prevX);
        h.mix("body.prevY", prevY);
        h.mix("body.facing", facing());
        h.mix("body.fx", fx);
        h.mix("body.fy", fy);
        h.mix("body.mass", massKg);
        h.mix("body.stumble", stumbleTicks);
        h.mix("body.down", downTicks);
        h.mix("body.dive", diveTicks);
        h.mix("body.diveRecover", diveRecoverTicks);
        h.mix("body.lunge", lungeTicks);
    }
}
