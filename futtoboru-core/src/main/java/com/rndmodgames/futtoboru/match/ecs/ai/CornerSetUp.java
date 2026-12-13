package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * TAC66-27b: the defending side's corner set-up in the first seconds after the kick (TACTICS_MODERN.md 1). At the dead
 * ball {@link SetPieceRole} gives each man of a zonal or man-for-man set-up his duty ({@link BrainComponent#cornerDuty}):
 * a zone for every named man of the set-up's tree (zonal: posts, six-yard line, spot; man for man: the posts and the
 * near corner of the six-yard box), a man for every marker. Once the corner is struck, while the ball is in the air
 * and the other side last touched it:
 * <ul>
 * <li><b>Zone.</b> He attacks a ball he can head inside his zone ({@link #ZONE_M} of its middle): set and facing the
 * ball, he times his jump, so he meets it {@link #ZONE_EDGE_M} further out, as if that much nearer, and wins more of
 * the aerial duels ({@code ActionCommand#edgeM}), heading it clear. A ball he cannot meet in his zone he leaves (he
 * holds it). <i>Cost:</i> at the rim of his zone (beyond {@link #ZONE_CORE_M}, the seam with the next) an attacker
 * coming in from a planned run ({@code ActionCommand#runIn}) takes the edge from him in the duel: runs into the gaps
 * beat zonal.</li>
 * <li><b>Man.</b> He stays goal-side of his man as he sees him and goes up with him for a ball he can head near him
 * ({@link #MAN_CONTEST_M}); goal-side of him at the jump (nearer the goal's middle by {@link #GOAL_SIDE_MARGIN_M}) he
 * has the body position, an edge of {@link #MAN_EDGE_M}. <i>Cost:</i> a man who darts in from a planned run to the
 * near post ({@link #NEAR_POST_OUT_M}) gets across him: he is on the wrong side, the edge against him.</li>
 * </ul>
 * The duty ends when his side touches the ball, the ball comes down, {@link #DUTY_S} after the kick, or at the next
 * stoppage. Beliefs only (a run is seen), no draws, no allocation; a side without a set-up never has a duty and plays
 * as before. Placeholder numbers (D30).
 */
final class CornerSetUp {

    /** TAC66-27b (placeholder D30): a zonal man attacks a ball he can meet within this of his zone's middle, m. */
    static final double ZONE_M = 3.5;
    /** TAC66-27b (placeholder D30): a zonal man's edge at a ball in his zone, m. */
    static final double ZONE_EDGE_M = 1.5;
    /** TAC66-27b (placeholder D30): beyond this of his zone's middle a ball is in the seam with the next zone, m. */
    static final double ZONE_CORE_M = 1.5;
    /** TAC66-27b (placeholder D30): the near post, for a dart across a marker: within this of the goal line, m. */
    static final double NEAR_POST_OUT_M = 8;
    /** TAC66-27b (placeholder D30): a marker goes up for a ball he can meet within this of his man, m. */
    static final double MAN_CONTEST_M = 2.5;
    /** TAC66-27b (placeholder D30): a marker goal-side of his man at the jump has this edge, m. */
    static final double MAN_EDGE_M = 1.0;
    /** TAC66-27b (placeholder D30): goal-side means nearer the goal's middle than his man by this, m. */
    static final double GOAL_SIDE_MARGIN_M = 0.3;
    /** TAC66-27b (placeholder D30): a marker stands this far goal-side of his man in play, m. */
    static final double MARK_GOAL_SIDE_M = 0.8;
    /** TAC66-27b (placeholder D30): the duty lasts this long after the corner is struck, s. */
    static final double DUTY_S = 3.0;
    /** TAC66-27b: a ball still low this long after the kick (as he sees it) is down: a short corner, s. */
    static final double SETTLE_S = 0.5;

    private final AiContext c;
    private final OnBallRole onBall;

    CornerSetUp(AiContext c, OnBallRole onBall) {
        this.c = c;
        this.onBall = onBall;
    }

    /** His think while his corner duty holds (true: done); false when he has none (or it just ended). */
    boolean think(int i, long tick, boolean ourBall) {
        BrainComponent br = c.brain[i];
        if (br.cornerDuty == BrainComponent.DUTY_NONE) {
            return false;
        }
        PlayStateComponent play = c.play;
        if (br.dutyLive < 0) {
            br.dutyLive = tick; // his first think since the corner was struck
        }
        if (ourBall || br.dutyRestart != play.readyTick || play.restartType() != RestartType.CORNER_KICK
                || tick - br.dutyLive > c.secondsToTicks(DUTY_S)) {
            br.dutyEnd();
            return false;
        }
        PerceptionComponent pc = c.perception[i];
        if (tick - br.dutyLive > c.secondsToTicks(SETTLE_S) && pc.ballZ <= c.ap.footMaxZ * 0.9 && pc.ballVz <= 0) {
            br.dutyEnd(); // the ball is down: open play
            return false;
        }
        BodyComponent b = c.body[i];
        if (br.cornerDuty == BrainComponent.DUTY_ZONE) {
            if (onBall.aerialNear(i, br.dutyX, br.dutyY, ZONE_M)) {
                c.go(i, c.ix, c.iy, c.sprint(i));
                // at the rim of his zone (the seam with the next) a man coming in from a planned run takes his edge
                edge(i, ZONE_EDGE_M, AiGeometry.dist(c.ix, c.iy, br.dutyX, br.dutyY) > ZONE_CORE_M);
                return true;
            }
            double d = AiGeometry.dist(b.x, b.y, br.dutyX, br.dutyY);
            c.go(i, br.dutyX, br.dutyY, d > 1.5 ? c.sprint(i) : c.cruise(i));
            return true;
        }
        int m = br.dutyMan;
        if (m < 0 || m >= c.cached || !c.onField(m)) {
            br.dutyEnd();
            return false;
        }
        double mx = pc.x(m);
        double my = pc.y(m);
        double gx = -c.tactics[c.side[i]].attackSign * c.hl;
        if (onBall.aerialNear(i, mx, my, MAN_CONTEST_M)) {
            c.go(i, c.ix, c.iy, c.sprint(i));
            boolean goalSide = AiGeometry.dist(b.x, b.y, gx, 0) + GOAL_SIDE_MARGIN_M < AiGeometry.dist(mx, my, gx, 0);
            // his man darting in from a planned run to the near post gets across him: he is on the wrong side
            boolean dart = c.brain[m].runRestart == play.readyTick && Math.abs(c.ix - gx) <= NEAR_POST_OUT_M
                    && c.iy * Math.signum(play.restartY) >= 0;
            edge(i, dart ? -MAN_EDGE_M : goalSide ? MAN_EDGE_M : 0, false);
            return true;
        }
        double ux = gx - mx;
        double uy = -my;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        c.go(i, c.clampX(mx + ux / n * MARK_GOAL_SIDE_M), c.clampY(my + uy / n * MARK_GOAL_SIDE_M), c.sprint(i));
        return true;
    }

    /** The edge on his armed header (none armed yet: nothing). */
    private void edge(int i, double m, boolean seam) {
        ActionCommand a = c.act[i];
        if (a.armed() && a.intent == ActionIntent.HEADER) {
            a.edgeM = m;
            a.edgeZone = seam && m > 0;
        }
    }
}
