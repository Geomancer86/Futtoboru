package com.rndmodgames.futtoboru.match.ecs.events;

import java.util.function.IntUnaryOperator;

import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;

/**
 * EV-POST: the near things of a match (docs/design/MATCH_ENGINE_ECS.md §5.1 POST/BAR, MATCH_CROWD_POLISH §3 "Roar"):
 * WOODWORK when the ball strikes a post or the bar, NEAR_MISS when an untouched shot goes over the goal line close to
 * the frame, and the {@link MatchEvent#BIG_SAVE} mark of a keeper's save of a hard shot that was going in. Fed by
 * {@link MatchEventDetector} from state the simulation already keeps; it only reads, draws no random numbers and
 * allocates nothing per tick, so the simulation is the same with or without it.
 */
final class ChanceDetector {

    /** A shot this close past a post or over the bar (m) is a near miss. placeholder (D30) */
    static final double NEAR_MISS_M = 1.0;
    /** A save of a ball at least this fast (m/s) heading in under the bar is a big save. placeholder (D30) */
    static final double BIG_SAVE_SPEED_MS = 12.0;
    private static final double GRAVITY = 9.81;

    private final MatchEventLog log;
    private final double halfLength;
    private final double mouthHalfWidth;
    private final double barUndersideZ;
    private final double ballRadius;
    /** team ordinal -> +1 when it attacks the east goal, -1 the west */
    private final IntUnaryOperator attackSign;

    /** The next frame contact is a new WOODWORK (re-armed by every touch of the ball). */
    private boolean armed = true;
    /** The pending shot struck the frame already (no NEAR_MISS after it). */
    private boolean framed;

    ChanceDetector(MatchEventLog log, double halfLength, double mouthHalfWidth, double barUndersideZ,
            double ballRadius, IntUnaryOperator attackSign) {
        this.log = log;
        this.halfLength = halfLength;
        this.mouthHalfWidth = mouthHalfWidth;
        this.barUndersideZ = barUndersideZ;
        this.ballRadius = ballRadius;
        this.attackSign = attackSign;
    }

    /** Someone played the ball: the next frame contact counts again. */
    void touched() {
        armed = true;
    }

    /** A shot was logged. */
    void shot() {
        framed = false;
    }

    /**
     * The ball touched the frame this tick.
     *
     * @param x, y      the ball where it touched
     * @param member    {@code FrameMember} ordinal
     * @param lastTeam  team ordinal of the last man to play the ball (-1 none), {@code lastRef} his player ref
     * @param shotTeam  team of the pending shot (-1 none), {@code shotRef} the shooter
     * @param wasInPlay the ball was in play when the tick began
     */
    void woodwork(long tick, double x, double y, int member, int lastTeam, int lastRef, int shotTeam, int shotRef,
            boolean wasInPlay) {
        if (!armed || !wasInPlay || Math.abs(x) > halfLength) {
            return; // hit from behind the goal line (dead ball), or already told for this flight
        }
        armed = false;
        framed = true;
        int attackers = attackSign.applyAsInt(0) * x > 0 ? 0 : 1;
        int actor = lastTeam == attackers ? lastRef : shotTeam == attackers ? shotRef : -1;
        int other = lastTeam == 1 - attackers ? lastRef : -1;
        log.add(tick, MatchEventType.WOODWORK, attackers, actor, other, x, y, member);
    }

    /**
     * The ball went out of play at (x, y), its centre {@code z} high where it crossed; {@code shotTeam} (-1 none) the
     * side whose shot nobody touched since.
     */
    void outOfPlay(long tick, double x, double y, double z, int shotTeam, int shotRef) {
        if (shotTeam < 0 || framed) {
            return;
        }
        double sign = attackSign.applyAsInt(shotTeam);
        if (x * sign < halfLength - ballRadius) {
            return; // over a touchline, or the wrong goal line
        }
        double wide = Math.abs(y) - mouthHalfWidth;
        double over = z - ballRadius - barUndersideZ;
        boolean isOver;
        double by;
        if (wide > 0) {
            isOver = over > wide;
            by = Math.max(wide, over);
        } else {
            isOver = true;
            by = Math.max(0, over);
        }
        if (by > NEAR_MISS_M) {
            return;
        }
        int cm = (int) Math.round(by * 100);
        log.add(tick, MatchEventType.NEAR_MISS, shotTeam, shotRef, -1, x, y, (isOver ? MatchEvent.MISS_OVER : 0)
                | (cm << 1));
    }

    /**
     * A big save: the keeper of {@code r.team} stopped a ball of at least {@link #BIG_SAVE_SPEED_MS} that, flying on
     * as it came (gravity, no drag), would have crossed his goal line between the posts and under the bar.
     */
    boolean bigSave(ActionRecord r) {
        if (r.team < 0 || r.team > 1) {
            return false;
        }
        double vx = r.beforeVx;
        double vy = r.beforeVy;
        double vz = r.beforeVz;
        if (Math.sqrt(vx * vx + vy * vy + vz * vz) < BIG_SAVE_SPEED_MS) {
            return false;
        }
        double goalX = -attackSign.applyAsInt(r.team) * halfLength;
        double dx = goalX - r.beforeX;
        if (vx * dx <= 0) {
            return false;
        }
        double t = dx / vx;
        double y = r.beforeY + vy * t;
        double z = Math.max(0, r.beforeZ + vz * t - 0.5 * GRAVITY * t * t);
        return Math.abs(y) <= mouthHalfWidth && z + 2 * ballRadius <= barUndersideZ;
    }
}
