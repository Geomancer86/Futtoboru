package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;

/**
 * How a player reads the game from his beliefs (B-06 split of {@link DecisionSystem}), shared by every role: the
 * offside line he believes in, who of his side gets to the ball first ({@link #ranking}), his own offside judgement,
 * time-to-ball and interception estimates, and the opponent scans (nearest man, a clear lane). Results that a think
 * passes on go into the {@link AiContext} scratch fields.
 */
final class AiReading {

    private final AiContext c;
    private final AiParams p;

    /** Believed positions of the carrier's on-field opponents, in player order; {@code oppN} valid. */
    private double[] oppX = new double[0];
    private double[] oppY = new double[0];
    private int oppN;

    AiReading(AiContext c) {
        this.c = c;
        this.p = c.p;
    }

    /**
     * Team-frame x of the offside line from i's beliefs: the n-th last opponent of the day's law (the third-last until
     * 1925, the second-last after; ERA-25), or the ball if it is further, never behind halfway from 1907.
     */
    double onsideLine(int i) {
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double a = -AiGeometry.INF;
        double b = -AiGeometry.INF;
        double cc = -AiGeometry.INF;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == c.side[i] || !c.onField(j)) {
                continue;
            }
            double x = s * pc.x(j);
            if (x > a) {
                cc = b;
                b = a;
                a = x;
            } else if (x > b) {
                cc = b;
                b = x;
            } else if (x > cc) {
                cc = x;
            }
        }
        double ball = s * pc.ballX;
        // ERA-25: the n-th last opponent of the day's law (3 until 1925, then 2); 1888-89 reads the third as before
        int n = c.world.params().rules.offsideOpponents();
        double nth = n >= 3 ? cc : n == 2 ? b : a;
        double line = nth > -AiGeometry.INF ? nth : c.hl;
        line = Math.max(line, ball);
        if (c.world.params().rules.offsideOwnHalfExempt() && line < 0) {
            line = 0; // ERA-25: from 1907 nobody is offside in his own half, so the line is never behind halfway
        }
        return line;
    }

    /** A-07: the lagged snapshot's source (null: the present truth, for worlds without perception). */
    private PerceptionSystem perceptionSystem;
    /** A-07: think period in ticks (one ranking per side per round of thinks). */
    private int think = 1;

    /** B-09: this tick's shared lagged snapshot of the men (x, y, vx, vy each, AI order), null before perception. */
    double[] snapPlayers() {
        return perceptionSystem != null ? perceptionSystem.laggedPlayers() : null;
    }

    /** B-09: this tick's shared lagged ball (x, y, z, vx, vy, ...), null before perception. */
    double[] snapBall() {
        return perceptionSystem != null ? perceptionSystem.laggedBall() : null;
    }

    void setPerception(PerceptionSystem ps, int thinkEveryTicks) {
        this.perceptionSystem = ps;
        this.think = Math.max(1, thinkEveryTicks);
    }

    /**
     * A-07 (FUT-03, producer option B): once per think round, one time to the ball per man for each side, from the
     * shared lagged snapshot (the one perception reads this tick, without any man's noise): one quadratic per man
     * instead of one per man per thinker. Each man's own time as he misjudges it adds counter-based noise
     * ({@link AiParams#rankSelfSigmaS} times his {@link AiParams#perceptionScale}) keyed on his {@code ai:rank} fork
     * and the round, so two men may go for one ball, or none. Stored on each {@link BrainComponent} (hashed). No draws.
     */
    void shareRanking(long tick) {
        long round = tick / think;
        int n = c.cached;
        if (n == 0 || c.brain[0].rankRound == round) {
            return;
        }
        double[] snap = perceptionSystem != null ? perceptionSystem.laggedPlayers() : null;
        double[] sb = perceptionSystem != null ? perceptionSystem.laggedBall() : null;
        double bx;
        double by;
        double bz;
        double vx;
        double vy;
        if (snap != null && sb != null && snap.length >= 4 * n) {
            bx = sb[0];
            by = sb[1];
            bz = sb[2];
            vx = sb[3];
            vy = sb[4];
        } else {
            snap = null;
            bx = c.ball.x;
            by = c.ball.y;
            bz = c.ball.z;
            vx = c.ball.vx;
            vy = c.ball.vy;
        }
        double scale = bz > 0.3 ? 0.85 : 0.7; // the ball slows: plan with part of its speed (as quickTime)
        double bvx = vx * scale;
        double bvy = vy * scale;
        double bvv = bvx * bvx + bvy * bvy;
        for (int j = 0; j < n; j++) {
            BrainComponent br = c.brain[j];
            br.rankRound = round;
            if (!c.onField(j)) {
                br.rankTime = AiGeometry.INF;
                br.rankSelf = AiGeometry.INF;
                continue;
            }
            double px = snap != null ? snap[4 * j] : c.body[j].x;
            double py = snap != null ? snap[4 * j + 1] : c.body[j].y;
            double t = p.startDelayS + AiGeometry.solve(bx - px, by - py, bvx, bvy, bvv, c.sprint(j), 0.8);
            br.rankTime = t;
            if (t >= AiGeometry.INF) {
                br.rankSelf = t;
                continue;
            }
            SkillComponent sk = c.skill[j];
            double sigma = p.rankSelfSigmaS * p.perceptionScale(sk.perception, sk.concentration, c.athlete[j].reserve);
            long k = SplittableRandomSource.mix64(c.rankSeed[j] + (round + 1) * SplittableRandomSource.GOLDEN_GAMMA);
            br.rankSelf = t + sigma * PerceptionSystem.unit(k >>> 11);
        }
    }

    /**
     * Who of his side gets to the ball first, from the side's shared ranking (A-07, {@link #shareRanking}): sets
     * {@link AiContext#rank} (team-mates quicker than his own misjudged time, keeper left out of the outfield
     * ranking), and for the keeper only {@link AiContext#tMateBest} and {@link AiContext#tOppBest}; his own run
     * target in ix, iy from his beliefs.
     */
    void ranking(int i, boolean keeper) {
        PerceptionComponent pc = c.perception[i];
        shareRanking(c.world.tickCount());
        double tMe = c.brain[i].rankSelf;
        intercept(pc, c.body[i].x, c.body[i].y, c.sprint(i));
        double tMeR = tMe - c.incumbentLead(i) - c.sweeperClaim(i); // TAC66-23: the libero takes the ball behind
        int rank = 0;
        double tMateBest = AiGeometry.INF;
        double tOppBest = AiGeometry.INF;
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        for (int j = 0; j < c.cached; j++) {
            if (j == i || !c.onField(j)) {
                continue;
            }
            if (!keeper && c.side[j] != c.side[i]) {
                continue; // only the keeper reads tOppBest: skip the opponents' times for everyone else
            }
            if (c.side[j] == c.side[i]) {
                // skipped mates never use their time: test before solving (the tests do not read it)
                int sj = tc.slotOf[c.body[j].slot];
                if (!keeper && sj == 0) {
                    continue;
                }
                if (c.injury[j] != null && c.injury[j].state == InjuryComponent.PASSENGER || holdsOff(j)) {
                    continue;
                }
            }
            double t = c.brain[j].rankTime;
            if (c.side[j] == c.side[i]) {
                // B-06H exit hysteresis: a man already going for the ball ranks with his head start
                double tr = t - c.incumbentLead(j) - c.sweeperClaim(j);
                if (tr < tMeR - p.rankMarginS || tr <= tMeR + p.rankMarginS && j < i) {
                    rank++;
                }
                if (t < tMateBest) {
                    tMateBest = t;
                }
            } else if (t < tOppBest) {
                tOppBest = t;
            }
        }
        if (holdsOff(i)) {
            rank = c.cached; // he believes he was offside when the ball was played: he leaves it to others
        }
        c.rank = rank;
        c.tMateBest = tMateBest;
        c.tOppBest = tOppBest;
    }

    /**
     * When a team-mate has played the ball with player i in the offside snapshot, i judges once whether he was
     * offside: the true margin plus his misjudgement (perception noise growing with the distance to the third-last
     * defender, and a forward's optimism), so he sometimes goes for a ball he should leave and the umpires give it.
     */
    void judgeOffside(int i) {
        PlayStateComponent play = c.play;
        int q = c.index[i];
        if (play.snapshotTeam != c.side[i] || play.snapshotTick == c.judgedSnapshot[i] || q < 0
                || q >= PlayStateComponent.MAX_TRACKED || (play.snapshotMask & (1L << q)) == 0) {
            return;
        }
        c.judgedSnapshot[i] = play.snapshotTick;
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double toLine = Math.abs(c.onside - s * pc.x(i));
        double sigma = p.offsideJudgeSigmaM + p.playerSigmaPerM * toLine;
        double believed = play.margin[q] + sigma * c.whims[i].nextGaussian() - p.offsideJudgeLeanM;
        c.believesOffside[i] = believed > 0;
    }

    /** Player j leaves the ball alone because he believes he was offside when it was last played. */
    boolean holdsOff(int j) {
        return c.believesOffside[j] && c.judgedSnapshot[j] == c.play.snapshotTick && c.play.snapshotTeam == c.side[j];
    }

    /** Aim inside the post on the side away from where he believes the opposing keeper stands. */
    double keeperSideAim(int i) {
        PerceptionComponent pc = c.perception[i];
        TeamTacticsComponent opp = c.tactics[1 - c.side[i]];
        int k = opp.keeperPlayer();
        int j = k < 0 ? -1 : c.member[1 - c.side[i]][k];
        double ky = j < 0 ? 0 : pc.y(j);
        double inside = c.postY - 0.7;
        return ky > 0 ? -inside : inside;
    }

    /** B-02: the opposing keeper (AI player order) as {@code i} counts him, -1 when the slot is empty. */
    int opponentKeeper(int i) {
        TeamTacticsComponent opp = c.tactics[1 - c.side[i]];
        int k = opp.keeperPlayer();
        return k < 0 ? -1 : c.member[1 - c.side[i]][k];
    }

    /**
     * B-02: {@link #laneGathered} leaving out the gathered opponent standing exactly at (skipX, skipY) (the keeper, as
     * the same belief gave his place): only the bodies that can block a shot before he can.
     */
    double laneGatheredSkip(double x0, double y0, double x1, double y1, double skipX, double skipY) {
        double sx = x1 - x0;
        double sy = y1 - y0;
        double len2 = sx * sx + sy * sy;
        double best = Double.POSITIVE_INFINITY;
        for (int k = 0; k < oppN; k++) {
            double ox = oppX[k];
            double oy = oppY[k];
            if (ox == skipX && oy == skipY) {
                continue;
            }
            double t = ((ox - x0) * sx + (oy - y0) * sy) / len2;
            if (t <= 0 || t > 1.05) {
                continue;
            }
            double qx = x0 + sx * t - ox;
            double qy = y0 + sy * t - oy;
            double d2 = qx * qx + qy * qy;
            if (d2 < best) {
                best = d2;
            }
        }
        return AiGeometry.rootOrInf(best);
    }

    // ---- estimates ---------------------------------------------------------------------------------------------------

    /** Quick time for a man at (px, py) running at {@code speed} to reach the believed ball (one quadratic). */
    double quickTime(PerceptionComponent pc, double px, double py, double speed) {
        double scale = pc.ballZ > 0.3 ? 0.85 : 0.7; // the ball slows: plan with part of its speed
        return p.startDelayS + AiGeometry.solve(pc.ballX - px, pc.ballY - py, pc.ballVx * scale, pc.ballVy * scale, speed, 0.8);
    }

    /** Where (ix, iy) and when he meets the believed ball, with constant deceleration (three refinements). */
    double intercept(PerceptionComponent pc, double px, double py, double speed) {
        double v = Math.sqrt(pc.ballVx * pc.ballVx + pc.ballVy * pc.ballVy);
        double a = pc.ballZ > 0.3 ? p.airDecelBelief : p.rollDecelBelief;
        double ux = v > 1e-6 ? pc.ballVx / v : 0;
        double uy = v > 1e-6 ? pc.ballVy / v : 0;
        double tStop = v / a;
        double t = 2.0;
        for (int k = 0; k < 3; k++) {
            double veff = t <= 0 ? v : AiGeometry.travel(v, a, tStop, t) / t;
            double tn = AiGeometry.solve(pc.ballX - px, pc.ballY - py, ux * veff, uy * veff, speed, 0.8);
            t = tn >= AiGeometry.INF ? Math.max(tStop, 6) : tn;
        }
        double s = AiGeometry.travel(v, a, tStop, t);
        c.ix = c.clampX(pc.ballX + ux * s);
        c.iy = c.clampY(pc.ballY + uy * s);
        return t + p.startDelayS;
    }

    // ---- opponent scans ----------------------------------------------------------------------------------------------

    /**
     * Distance to the nearest opponent (of {@code team}) as {@code pc} believes them, AiGeometry.INF when none. E-19b-b: the
     * minimum is taken over the squared distances and rooted once; sqrt is correctly rounded and monotone, so
     * sqrt(min d2) is bit-identical to min sqrt(d2).
     */
    double nearestOpponent(PerceptionComponent pc, int team, double x, double y) {
        double best = Double.POSITIVE_INFINITY;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == team || !c.onField(j)) {
                continue;
            }
            double dx = x - pc.x(j);
            double dy = y - pc.y(j);
            double d2 = dx * dx + dy * dy;
            if (d2 < best) {
                best = d2;
            }
        }
        return AiGeometry.rootOrInf(best);
    }

    /** E-19b-b: the carrier's believed on-field opponents, gathered once per decision on the ball. */
    void gatherOpponents(PerceptionComponent pc, int team) {
        if (oppX.length < c.cached) {
            oppX = new double[c.cached];
            oppY = new double[c.cached];
        }
        int n = 0;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == team || !c.onField(j)) {
                continue;
            }
            oppX[n] = pc.x(j);
            oppY[n] = pc.y(j);
            n++;
        }
        oppN = n;
    }

    /** {@link #nearestOpponent} over the gathered opponents (same values, same order). */
    double nearestGathered(double x, double y) {
        double best = Double.POSITIVE_INFINITY;
        for (int k = 0; k < oppN; k++) {
            double dx = x - oppX[k];
            double dy = y - oppY[k];
            double d2 = dx * dx + dy * dy;
            if (d2 < best) {
                best = d2;
            }
        }
        return AiGeometry.rootOrInf(best);
    }

    /** B-05: how many opponents {@link #gatherOpponents} gathered, and the believed place of the k-th. */
    int gatheredCount() {
        return oppN;
    }

    double gatheredX(int k) {
        return oppX[k];
    }

    double gatheredY(int k) {
        return oppY[k];
    }

    /**
     * B-03 pass safety as a race: for a ground pass from (x0, y0) to (x1, y1) planned to arrive at {@code arrival}
     * m/s, rolling at {@link AiParams#rollDecelBelief}, each gathered opponent races the ball to the point of its path
     * nearest him (the target for a man beyond it; none behind the passer): his time is
     * {@link AiParams#startDelayS} plus the gap beyond his reach at {@link AiParams#passRaceOppSpeedMps}. Returns the
     * smallest margin (his time minus the ball's), s; {@link AiGeometry#INF} when none races. Beliefs only, no draws.
     */
    double raceGathered(double x0, double y0, double x1, double y1, double arrival) {
        double sx = x1 - x0;
        double sy = y1 - y0;
        double len2 = sx * sx + sy * sy;
        if (len2 < 1e-12) {
            return AiGeometry.INF;
        }
        double len = Math.sqrt(len2);
        double a = p.rollDecelBelief;
        double v0sq = arrival * arrival + 2 * a * len;
        double v0 = Math.sqrt(v0sq);
        double best = AiGeometry.INF;
        for (int k = 0; k < oppN; k++) {
            double ox = oppX[k];
            double oy = oppY[k];
            double t = ((ox - x0) * sx + (oy - y0) * sy) / len2;
            if (t <= 0) {
                continue;
            }
            if (t > 1) {
                t = 1;
            }
            double qx = x0 + sx * t - ox;
            double qy = y0 + sy * t - oy;
            double q = Math.sqrt(qx * qx + qy * qy);
            double tBall = (v0 - Math.sqrt(Math.max(0, v0sq - 2 * a * t * len))) / a;
            double tOpp = p.startDelayS + Math.max(0, q - p.passRaceReachM) / p.passRaceOppSpeedMps;
            double m = tOpp - tBall;
            if (m < best) {
                best = m;
            }
        }
        return best;
    }

    /**
     * Closest a gathered opponent stands to the segment from (x0, y0) to (x1, y1) (ends excluded behind the passer),
     * AiGeometry.INF when none; minimum over squared distances, rooted once (see {@link #nearestOpponent}).
     */
    double laneGathered(double x0, double y0, double x1, double y1) {
        double sx = x1 - x0;
        double sy = y1 - y0;
        double len2 = sx * sx + sy * sy;
        double best = Double.POSITIVE_INFINITY;
        for (int k = 0; k < oppN; k++) {
            double ox = oppX[k];
            double oy = oppY[k];
            double t = ((ox - x0) * sx + (oy - y0) * sy) / len2;
            if (t <= 0 || t > 1.05) {
                continue;
            }
            double qx = x0 + sx * t - ox;
            double qy = y0 + sy * t - oy;
            double d2 = qx * qx + qy * qy;
            if (d2 < best) {
                best = d2;
            }
        }
        return AiGeometry.rootOrInf(best);
    }
}
