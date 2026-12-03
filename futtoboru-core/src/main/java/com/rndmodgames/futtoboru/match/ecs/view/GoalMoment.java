package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * The look of a goal (pure view state, headless): fed the match's events, it keeps the last goal and answers, for a
 * view time, who is celebrating ({@link #CELEBRATE_S}), how loud the crowd near that goal is, and how visible the
 * "GOAL!" banner is; EV-POST: and how the attacking side's people roar at a near thing ({@link #roar}). It also kicks the {@link CameraShake} for goals and big charges. Time is the view clock (it stops
 * while paused), so nothing here depends on the frame rate and nothing here reaches the simulation.
 */
public final class GoalMoment {

    public static final double CELEBRATE_S = 2.0;
    public static final double DEJECTED_S = 3.0;
    public static final double BANNER_S = 2.6;
    public static final double CHEER_S = 4.0;
    /** The crowd within this many metres (along the pitch) of the goal reacts. */
    public static final double CHEER_REACH_M = 45.0;
    private static final double FADE_IN_S = 0.15;
    private static final double FADE_OUT_S = 0.45;

    private double startSeconds = Double.NEGATIVE_INFINITY;
    private Team side;
    private int scorerRef = -1;
    private double goalX;
    private double goalY;
    private boolean ownGoal;
    /** EV-POST: how long the roar at a near thing lasts (s), and its peak. placeholder (D30) */
    public static final double ROAR_S = 3.5;
    public static final double ROAR_PEAK = 0.7;
    private double roarStart = Double.NEGATIVE_INFINITY;
    private Team roarSide;
    private double roarX;

    /**
     * Reads one event at view time {@code now}. A GOAL starts the moment and shakes the camera hard; a rough or keeper
     * charge, or a man badly hurt, shakes it a little.
     *
     * @return true when the event was a goal (the moment started)
     */
    public boolean onEvent(MatchEvent e, double now, CameraShake shake) {
        if (e == null) {
            return false;
        }
        if (e.type() == MatchEventType.GOAL) {
            startSeconds = now;
            side = e.side();
            ownGoal = e.ownGoal();
            scorerRef = ownGoal ? -1 : e.actor();
            goalX = e.x();
            goalY = e.y();
            if (shake != null) {
                shake.kick(3.0, 0.8);
            }
            return true;
        }
        if (e.nearThing() && e.side() != null) {
            // EV-POST: the roar at a near thing, from the attacking side's people near that end
            roarStart = now;
            roarSide = e.type() == MatchEventType.SAVE ? e.side().other() : e.side();
            roarX = e.x();
            if (shake != null && e.type() == MatchEventType.WOODWORK) {
                shake.kick(1.0, 0.25);
            }
            return false;
        }
        if (shake != null) {
            if (e.type() == MatchEventType.FOUL && (e.foulKind() == 2 || e.foulKind() == 3)) {
                shake.kick(1.5, 0.3);
            } else if (e.type() == MatchEventType.INJURY && e.severity() >= MatchEvent.PASSENGER) {
                shake.kick(1.5, 0.35);
            }
        }
        return false;
    }

    private double age(double now) {
        return now - startSeconds;
    }

    /** View seconds since the last goal; NaN before the first. */
    public double secondsSince(double now) {
        return side == null ? Double.NaN : age(now);
    }

    /**
     * Whether a man plays the celebrate animation: the scorer, and every outfield team-mate (the keeper stays home)
     * of the side the goal counts for, for {@link #CELEBRATE_S} seconds.
     */
    public boolean celebrating(Team team, int slot, double now) {
        return celebrating(team, slot, slot == 0, now);
    }

    /** VIEW-NOKEEPER: {@link #celebrating(Team, int, double)} with who keeps goal said ({@code keeper}); none may. */
    public boolean celebrating(Team team, int slot, boolean keeper, double now) {
        double a = age(now);
        if (side == null || team != side || a < 0 || a >= CELEBRATE_S) {
            return false;
        }
        return !keeper || MatchEvent.ref(team.ordinal(), slot) == scorerRef;
    }

    /** ANIM-01: the outfield men of the side that conceded stand dejected for {@link #DEJECTED_S} after the goal. */
    public boolean dejected(Team team, int slot, double now) {
        return dejected(team, slot, slot == 0, now);
    }

    /** VIEW-NOKEEPER: {@link #dejected(Team, int, double)} with who keeps goal said ({@code keeper}). */
    public boolean dejected(Team team, int slot, boolean keeper, double now) {
        double a = age(now);
        return side != null && team != side && !keeper && a >= 0 && a < DEJECTED_S;
    }

    /** The banner's opacity 0..1 (0 when none is showing). */
    public double bannerAlpha(double now) {
        double a = age(now);
        if (side == null || a < 0 || a >= BANNER_S) {
            return 0;
        }
        return Math.min(1, Math.min(a / FADE_IN_S, (BANNER_S - a) / FADE_OUT_S));
    }

    /** How hard the crowd at metre {@code x} along the pitch cheers 0..1: loudest at the goal, fading with distance and time. */
    public double cheer(double x, double now) {
        double a = age(now);
        if (side == null || a < 0 || a >= CHEER_S) {
            return 0;
        }
        double near = 1 - Math.abs(x - goalX) / CHEER_REACH_M;
        if (near <= 0) {
            return 0;
        }
        double rise = Math.min(1, a / 0.2);
        return near * rise * (1 - a / CHEER_S);
    }

    /**
     * EV-POST: how hard the people at metre {@code x} along the pitch roar 0..{@link #ROAR_PEAK} at the last near thing
     * (the woodwork, a near miss, a big save): loudest at that end, fading with distance and over {@link #ROAR_S}. The
     * side whose people roar is {@link #roarSide()}.
     */
    public double roar(double x, double now) {
        double a = now - roarStart;
        if (roarSide == null || a < 0 || a >= ROAR_S) {
            return 0;
        }
        double near = 1 - Math.abs(x - roarX) / CHEER_REACH_M;
        if (near <= 0) {
            return 0;
        }
        return ROAR_PEAK * near * Math.min(1, a / 0.15) * (1 - a / ROAR_S);
    }

    /** EV-POST: the attacking side of the last near thing (its people roar), null none yet. */
    public Team roarSide() {
        return roarSide;
    }

    /** View time the last goal went in (negative infinity before the first). */
    public double startSeconds() {
        return startSeconds;
    }

    public Team side() {
        return side;
    }

    /** Player ref of the scorer, -1 for an own goal or none yet. */
    public int scorerRef() {
        return scorerRef;
    }

    public boolean ownGoal() {
        return ownGoal;
    }

    /** FUT-03 D-15: metres along the pitch where the last goal went in (the end it is at). */
    public double goalX() {
        return goalX;
    }

    /** FUT-03 D-15: metres across where the last goal crossed the line. */
    public double goalY() {
        return goalY;
    }
}
