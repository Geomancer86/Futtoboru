package com.rndmodgames.futtoboru.match.ecs.scene;

import java.util.List;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant.Role;

/**
 * R-06a: the scripts of the five drills (RECRUITMENT_AND_TRIALS.md §5.1). Every number here (spots, speeds, powers,
 * time limits) is a placeholder (D30) until the trial research gives the period's drills.
 */
final class Drills {

    private Drills() {
    }

    static Drill of(SceneInput in, RandomSource sceneRng, PhysicsParams params) {
        return switch (in.type()) {
            case SPRINT -> new Sprint(in, sceneRng, params);
            case SHOOTING -> new Shooting(in, sceneRng, params, false);
            case KEEPER_TRIAL -> new Shooting(in, sceneRng, params, true);
            case DRIBBLE_DUEL -> new DribbleDuel(in, sceneRng, params);
            case HEADING -> new Heading(in, sceneRng, params);
            default -> throw new IllegalArgumentException(in.type() + " is not a drill");
        };
    }

    // ---- the hundred yards ---------------------------------------------------------------------------------------

    /** Two to six men race the sprint's distance in lanes along the pitch, from a standing start after "Go". */
    static final class Sprint extends Drill {
        static final double LANE_M = 2.4;
        static final double GO_SECONDS = 1.5;
        static final double FULL_EFFORT_MS = 12;
        private final double startX;
        private final double finishX;
        private final long[] finished;
        private final long goTick;

        Sprint(SceneInput in, RandomSource rng, PhysicsParams params) {
            super(in, rng, params);
            startX = -hl + 4;
            finishX = startX + in.params().yards() * 0.9144;
            finished = new long[men.size()];
            goTick = Math.round(GO_SECONDS * hz);
        }

        @Override
        boolean defends(SceneParticipant p) {
            return p.role() != Role.TRIALIST; // our men in home shirts, the trialists in away shirts
        }

        @Override
        double[] startSpot(SceneParticipant p, int i, int slot) {
            return new double[] { -hl + 4, -LANE_M * (in.participants().size() - 1) / 2.0 + LANE_M * i };
        }

        @Override
        double[] ballStart() {
            return new double[] { -hl + 4 + in.params().yards() * 0.9144, -LANE_M * in.participants().size() - 3 };
        }

        @Override
        void steer() {
            long t = world.tickCount();
            for (int i = 0; i < men.size(); i++) {
                if (t < goTick) {
                    move[i].stop();
                } else if (finished[i] > 0) {
                    move[i].toward(body[i].x, body[i].y, finishX + 8, spotY[i], 2); // pulls up past the line
                } else {
                    move[i].set(FULL_EFFORT_MS, 0);
                }
            }
        }

        @Override
        void read() {
            long t = world.tickCount();
            if (t == goTick) {
                mark(SceneMark.Kind.REP_START, -1);
            }
            boolean all = true;
            for (int i = 0; i < men.size(); i++) {
                if (finished[i] == 0 && body[i].x >= finishX && t > goTick) {
                    finished[i] = t;
                    measure(i, DrillMeasure.SPRINT_SECONDS, seconds(t - goTick));
                    mark(SceneMark.Kind.FINISH, i);
                }
                all &= finished[i] > 0 || off(i);
            }
            if (all && t > goTick) {
                end();
            }
        }

        @Override
        void timeUp() {
            for (int i = 0; i < men.size(); i++) {
                if (finished[i] == 0) {
                    measure(i, DrillMeasure.SPRINT_DNF, 1);
                }
            }
        }

        @Override
        double focusX() {
            double lead = -hl;
            for (int i = 0; i < men.size(); i++) {
                lead = Math.max(lead, body[i].x);
            }
            return Math.min(lead, finishX);
        }
    }

    // ---- a shot at goal, and how it ended -------------------------------------------------------------------------

    /** Follows one struck ball at the west goal until it is in, kept out, wide or dead. */
    abstract static class AtGoal extends Drill {
        static final double SHOT_SECONDS = 4;
        static final double PAUSE_SECONDS = 1.2;
        static final double RESET_SECONDS = 8;
        /** the keeper in the west goal */
        final int keeper;
        long shotTick = -1;
        int shooter = -1;
        boolean keeperTouched;
        boolean caught;
        long pauseUntil = -1;
        long resetFrom = -1;
        int rep;

        AtGoal(SceneInput in, RandomSource rng, PhysicsParams params) {
            super(in, rng, params);
            keeper = keeperIndex();
        }

        int keeperIndex() {
            return indexOf(Role.KEEPER);
        }

        /** Starts following the shot of man {@code i}. */
        final void struck(int i, ActionRecord rec) {
            shooter = i;
            shotTick = world.tickCount();
            keeperTouched = false;
            caught = false;
            measure(i, DrillMeasure.SHOT_SPEED, Math.sqrt(rec.afterVx * rec.afterVx + rec.afterVy * rec.afterVy
                    + rec.afterVz * rec.afterVz));
            mark(SceneMark.Kind.SHOT, i);
        }

        /** After a shot: true once its end is known (then {@link #shotOver} has been told). */
        final boolean followShot() {
            ActionRecord k = record(keeper, null);
            if (k != null && (k.outcome == ActionRecord.CAUGHT || k.outcome == ActionRecord.PARRIED
                    || k.outcome == ActionRecord.PUNCHED)) {
                keeperTouched = true;
                caught |= k.outcome == ActionRecord.CAUGHT;
            }
            boolean crossed = ball.x < -hl;
            boolean in = crossed && Math.abs(ball.y) < mouth && ball.z < bar;
            double speed = StrictMath.hypot(ball.vx, ball.vy);
            boolean dead = caught || crossed || Math.abs(ball.y) > pitch.halfWidth()
                    || (world.tickCount() - shotTick > hz / 2 && speed < 0.6 && ball.z < 0.2)
                    || world.tickCount() - shotTick > SHOT_SECONDS * hz;
            if (!dead) {
                return false;
            }
            boolean goal = in && !caught;
            boolean onTarget = goal || keeperTouched;
            measure(shooter, DrillMeasure.SHOT_ON_TARGET, onTarget ? 1 : 0);
            measure(shooter, DrillMeasure.GOAL, goal ? 1 : 0);
            if (keeper >= 0 && onTarget) {
                measure(keeper, DrillMeasure.SAVE, goal ? 0 : 1);
            }
            mark(goal ? SceneMark.Kind.GOAL : keeperTouched ? SceneMark.Kind.SAVE : SceneMark.Kind.MISS, shooter);
            shotOver(goal);
            shotTick = -1;
            pauseUntil = world.tickCount() + Math.round(PAUSE_SECONDS * hz);
            return true;
        }

        /** Told once per shot, when its end is known. */
        void shotOver(boolean goal) {
        }

        @Override
        double focusX() {
            return -hl + 22;
        }
    }

    // ---- shooting, and the keeper trial ----------------------------------------------------------------------------

    /**
     * Each shooter in turn runs onto a ball at a set spot and shoots at the west goal; the keeper in it tries to keep
     * it out. Shooting: the trialists shoot at our keeper. Keeper trial: our servers shoot at the trialist keeper, and
     * on every other shot our forward charges the keeper once he holds the ball (legal in 1888).
     */
    static final class Shooting extends AtGoal {
        static final double[] SPOT_Y = { 0, -8, 8, -4, 4 };
        static final double SPOT_FROM_GOAL_M = 16;
        static final double RUN_UP_M = 3;
        private final boolean keeperTrial;
        private final List<Integer> shooters;
        private final int charger;
        private int turn;
        private boolean runUp = true;
        private final int total;

        Shooting(SceneInput in, RandomSource rng, PhysicsParams params, boolean keeperTrial) {
            super(in, rng, params);
            this.keeperTrial = keeperTrial;
            this.shooters = indicesOf(keeperTrial ? Role.SERVER : Role.TRIALIST);
            this.charger = keeperTrial ? indexOf(Role.MATE) : -1;
            this.total = shooters.isEmpty() ? 0 : Math.max(1, in.params().reps()) * shooters.size();
            if (total > 0) {
                placeBall(spotX(0), spotY(0));
            }
        }

        @Override
        boolean defends(SceneParticipant p) {
            return p.role() == Role.KEEPER;
        }

        @Override
        double[] startSpot(SceneParticipant p, int i, int slot) {
            if (p.role() == Role.KEEPER) {
                return new double[] { -hl + 1.2, 0 };
            }
            if (p.role() == Role.MATE) {
                return new double[] { -hl + 12, 10 };
            }
            return new double[] { -hl + SPOT_FROM_GOAL_M + RUN_UP_M + 4, -6 + 3 * slot };
        }

        @Override
        double[] ballStart() {
            return new double[] { -hl + SPOT_FROM_GOAL_M, 0 };
        }

        private double spotX(int n) {
            return -hl + SPOT_FROM_GOAL_M;
        }

        private double spotY(int n) {
            return SPOT_Y[(n / Math.max(1, shooters.size())) % SPOT_Y.length];
        }

        private int current() {
            return shooters.get(turn % shooters.size());
        }

        @Override
        void steer() {
            keeper(keeper);
            if (total == 0) {
                return;
            }
            int s = current();
            for (int i : shooters) {
                if (i != s || shotTick >= 0 || pauseUntil >= 0) {
                    walkBack(i);
                }
            }
            if (charger >= 0) {
                boolean holds = poss.held && keeper >= 0 && poss.holderIndex == identity[keeper];
                if (holds && turn % 2 == 1) {
                    move[charger].toward(body[charger].x, body[charger].y, body[keeper].x, body[keeper].y, 6);
                    move[charger].charge = true;
                } else {
                    move[charger].charge = false;
                    walkBack(charger);
                }
            }
            if (shotTick >= 0 || pauseUntil >= 0) {
                return;
            }
            // the run-up: to a spot behind the ball, then onto it and strike for the far side of the goal
            double backX = ball.x + RUN_UP_M;
            if (runUp) {
                move[s].toward(body[s].x, body[s].y, backX, ball.y, 5);
                if (StrictMath.hypot(backX - body[s].x, ball.y - body[s].y) < 0.7) {
                    runUp = false;
                }
                return;
            }
            move[s].toward(body[s].x, body[s].y, ball.x, ball.y, 5);
            if (!act[s].armed() && dist(s) < 1.2) {
                double aim = (ball.y >= 0 ? -1 : 1) * (mouth - 0.7);
                act[s].set(ActionIntent.SHOT, -hl - 0.5, aim, 1.0, 0.8, ARM);
            }
        }

        @Override
        void read() {
            if (total == 0) {
                end();
                return;
            }
            if (world.tickCount() == 1) {
                mark(SceneMark.Kind.REP_START, current());
            }
            if (shotTick < 0 && pauseUntil < 0) {
                ActionRecord rec = record(current(), ActionIntent.SHOT);
                if (rec != null && rec.outcome == ActionRecord.KICKED) {
                    struck(current(), rec);
                }
                return;
            }
            if (shotTick >= 0) {
                followShot();
                return;
            }
            if (world.tickCount() >= pauseUntil) {
                pauseUntil = -1;
                turn++;
                if (turn >= total) {
                    end();
                    return;
                }
                placeBall(spotX(turn), spotY(turn));
                runUp = true;
                mark(SceneMark.Kind.REP_START, current());
            }
        }

        @Override
        void timeUp() {
            if (shotTick >= 0 && shooter >= 0) {
                measure(shooter, DrillMeasure.SHOT_ON_TARGET, keeperTouched ? 1 : 0);
                measure(shooter, DrillMeasure.GOAL, 0);
            }
        }

        boolean keeperTrial() {
            return keeperTrial;
        }
    }

    // ---- the dribbling duel ----------------------------------------------------------------------------------------

    /**
     * The trialist starts with the ball 34 m out and dribbles at goal past our back, who chases, charges and lunges
     * for the ball; inside 18 m out he shoots past our keeper. A rep ends when the back wins the ball, the shot is
     * over, the ball goes dead or the time runs out.
     */
    static final class DribbleDuel extends AtGoal {
        static final double START_M = 34;
        static final double DEFENDER_M = 20;
        static final double SHOOT_INSIDE_M = 22;
        static final double DUEL_SECONDS = 12;
        private final int trialist;
        private final int defender;
        private long repStart;
        private boolean resetting;

        DribbleDuel(SceneInput in, RandomSource rng, PhysicsParams params) {
            super(in, rng, params);
            trialist = indexOf(Role.TRIALIST);
            defender = indexOf(Role.DEFENDER);
        }

        @Override
        boolean defends(SceneParticipant p) {
            return p.role() == Role.KEEPER || p.role() == Role.DEFENDER;
        }

        @Override
        double[] startSpot(SceneParticipant p, int i, int slot) {
            return switch (p.role()) {
                case KEEPER -> new double[] { -hl + 1.2, 0 };
                case DEFENDER -> new double[] { -hl + DEFENDER_M, 0 };
                default -> new double[] { -hl + START_M, 0 };
            };
        }

        @Override
        double[] ballStart() {
            return new double[] { -hl + START_M - 0.6, 0 };
        }

        @Override
        void steer() {
            keeper(keeper);
            if (trialist < 0) {
                return;
            }
            if (resetting || pauseUntil >= 0) {
                walkBack(trialist);
                if (defender >= 0) {
                    move[defender].charge = false;
                    walkBack(defender);
                }
                return;
            }
            if (defender >= 0 && !off(defender)) {
                move[defender].toward(body[defender].x, body[defender].y, ball.x, ball.y, 4.5);
                move[defender].charge = StrictMath.hypot(body[trialist].x - body[defender].x,
                        body[trialist].y - body[defender].y) < 1.4;
                if (!act[defender].armed() && dist(defender) < 1.6 && shotTick < 0) {
                    move[defender].lunge = true;
                    act[defender].set(ActionIntent.TACKLE, ball.x + 10, ball.y, 0, 0.5, ARM);
                }
            }
            if (shotTick >= 0) {
                move[trialist].stop();
                return;
            }
            move[trialist].toward(body[trialist].x, body[trialist].y, ball.x, ball.y, 6);
            if (!act[trialist].armed() && dist(trialist) < 1.2) {
                if (ball.x < -hl + SHOOT_INSIDE_M) {
                    double aim = (body[keeper < 0 ? trialist : keeper].y >= 0 ? -1 : 1) * (mouth - 0.7);
                    act[trialist].set(ActionIntent.SHOT, -hl - 0.5, aim, 0.8, 0.8, ARM);
                } else {
                    // a touch ahead; with the back close, a touch wide of him, away from his side
                    boolean close = defender >= 0 && !off(defender)
                            && StrictMath.hypot(body[defender].x - ball.x, body[defender].y - ball.y) < 8;
                    double side = !close ? 0 : (body[defender].y >= ball.y ? -5 : 5);
                    double ty = Math.max(-12, Math.min(12, ball.y + side));
                    act[trialist].set(ActionIntent.DRIBBLE_TOUCH, ball.x - 4, ty, 0, 0.35, ARM);
                }
            }
        }

        @Override
        void read() {
            if (trialist < 0) {
                end();
                return;
            }
            long t = world.tickCount();
            if (t == 1) {
                repStart = t;
                mark(SceneMark.Kind.REP_START, trialist);
            }
            if (resetting) {
                boolean back = StrictMath.hypot(spotX[trialist] - body[trialist].x, spotY[trialist] - body[trialist].y) < 0.8
                        && (defender < 0 || StrictMath.hypot(spotX[defender] - body[defender].x,
                                spotY[defender] - body[defender].y) < 0.8);
                if (back || t - resetFrom > RESET_SECONDS * hz) {
                    resetting = false;
                    placeBall(spotX[trialist] - 0.6, spotY[trialist]);
                    repStart = t;
                    mark(SceneMark.Kind.REP_START, trialist);
                }
                return;
            }
            if (pauseUntil >= 0) {
                if (t >= pauseUntil) {
                    pauseUntil = -1;
                    nextRep();
                }
                return;
            }
            if (shotTick >= 0) {
                followShot();
                return;
            }
            ActionRecord shot = record(trialist, ActionIntent.SHOT);
            if (shot != null && shot.outcome == ActionRecord.KICKED) {
                measure(trialist, DrillMeasure.DUEL_WON, 1);
                if (defender >= 0) {
                    measure(defender, DrillMeasure.TACKLE_WON, 0);
                }
                struck(trialist, shot);
                return;
            }
            boolean won = defender >= 0 && poss.lastTouchIndex == identity[defender]
                    && poss.lastTouchTick > repStart;
            boolean dead = Math.abs(ball.y) > pitch.halfWidth() || ball.x < -hl || ball.x > hl
                    || t - repStart > DUEL_SECONDS * hz;
            if (won || dead) {
                measure(trialist, DrillMeasure.DUEL_WON, 0);
                if (defender >= 0) {
                    measure(defender, DrillMeasure.TACKLE_WON, won ? 1 : 0);
                }
                mark(won ? SceneMark.Kind.TACKLE : SceneMark.Kind.MISS, won ? defender : trialist);
                pauseUntil = t + Math.round(PAUSE_SECONDS * hz);
            }
        }

        private void nextRep() {
            rep++;
            if (rep >= Math.max(1, in.params().reps())) {
                end();
                return;
            }
            resetting = true;
            resetFrom = world.tickCount();
            placeBall(spotX[trialist] - 0.6, spotY[trialist]);
        }

        @Override
        void shotOver(boolean goal) {
            // the pause that follows ends in the next rep
        }

        @Override
        void timeUp() {
            if (!resetting && pauseUntil < 0 && shotTick < 0) {
                measure(trialist, DrillMeasure.DUEL_WON, 0);
            }
        }
    }

    // ---- heading ---------------------------------------------------------------------------------------------------

    /**
     * Our server on the left wing crosses a lofted ball toward the penalty spot; the trialist runs to meet it and
     * heads at goal past our keeper. A rep ends when the header is over, the keeper takes the cross, or the ball comes
     * down unmet.
     */
    static final class Heading extends AtGoal {
        static final double CROSS_SECONDS = 8;
        private final int trialist;
        private final int server;
        private long repStart = 1;
        private boolean crossed;
        private boolean wasHigh;
        private boolean resetting;

        Heading(SceneInput in, RandomSource rng, PhysicsParams params) {
            super(in, rng, params);
            trialist = indexOf(Role.TRIALIST);
            server = indexOf(Role.SERVER);
        }

        @Override
        boolean defends(SceneParticipant p) {
            return p.role() == Role.KEEPER;
        }

        @Override
        double[] startSpot(SceneParticipant p, int i, int slot) {
            return switch (p.role()) {
                case KEEPER -> new double[] { -hl + 1.2, 0 };
                case SERVER -> new double[] { -hl + 21, -27 };
                default -> new double[] { -hl + 12, 3 };
            };
        }

        @Override
        double[] ballStart() {
            return new double[] { -hl + 20.4, -27 };
        }

        @Override
        void steer() {
            keeper(keeper);
            if (trialist < 0 || server < 0) {
                return;
            }
            if (resetting || pauseUntil >= 0) {
                walkBack(trialist);
                walkBack(server);
                return;
            }
            if (!crossed) {
                move[server].toward(body[server].x, body[server].y, ball.x, ball.y, 4);
                if (!act[server].armed() && dist(server) < 1.2) {
                    act[server].set(ActionIntent.CROSS, -hl + 9, 0, 1.7, 0.42, ARM).withSpin(3);
                }
                walkBack(trialist);
                return;
            }
            walkBack(server);
            if (shotTick >= 0) {
                move[trialist].stop();
                return;
            }
            double disc = ball.vz * ball.vz + 2 * 9.81 * (ball.z - 1.6);
            if (ball.z > 0.5 && disc > 0) {
                double tf = (ball.vz + Math.sqrt(disc)) / 9.81;
                move[trialist].toward(body[trialist].x, body[trialist].y, ball.x + ball.vx * tf,
                        ball.y + ball.vy * tf, 6);
            } else {
                move[trialist].toward(body[trialist].x, body[trialist].y, ball.x, ball.y, 6);
            }
            if (!act[trialist].armed() && ball.z > 1.2 && dist(trialist) < 3) {
                double aim = (keeper >= 0 && body[keeper].y >= 0 ? -1 : 1) * (mouth - 1.0);
                act[trialist].set(ActionIntent.HEADER, -hl - 0.5, aim, 1.0, 0.5, ARM);
            }
        }

        @Override
        void read() {
            if (trialist < 0 || server < 0) {
                end();
                return;
            }
            long t = world.tickCount();
            if (t == 1) {
                mark(SceneMark.Kind.REP_START, trialist);
            }
            if (resetting) {
                boolean back = StrictMath.hypot(spotX[trialist] - body[trialist].x, spotY[trialist] - body[trialist].y) < 0.8
                        && StrictMath.hypot(spotX[server] - body[server].x, spotY[server] - body[server].y) < 0.8;
                if (back || t - resetFrom > RESET_SECONDS * hz) {
                    resetting = false;
                    placeBall(-hl + 20.4, -27);
                    repStart = t;
                    mark(SceneMark.Kind.REP_START, trialist);
                }
                return;
            }
            if (pauseUntil >= 0) {
                if (t >= pauseUntil) {
                    pauseUntil = -1;
                    nextRep();
                }
                return;
            }
            if (shotTick >= 0) {
                followShot();
                return;
            }
            if (!crossed) {
                ActionRecord c = record(server, ActionIntent.CROSS);
                if (c != null && c.outcome == ActionRecord.KICKED) {
                    crossed = true;
                    wasHigh = false;
                    repStart = t;
                } else if (t - repStart > CROSS_SECONDS * hz) {
                    unmet(t);
                }
                return;
            }
            wasHigh |= ball.z > 0.5;
            ActionRecord h = record(trialist, ActionIntent.HEADER);
            if (h != null && h.outcome == ActionRecord.HEADED) {
                measure(trialist, DrillMeasure.HEADER_WON, 1);
                mark(SceneMark.Kind.HEADER, trialist);
                struck(trialist, h);
                return;
            }
            boolean keeperTook = keeper >= 0 && poss.held && poss.holderIndex == identity[keeper];
            boolean down = wasHigh && ball.z < 0.15;
            if (keeperTook || down || Math.abs(ball.y) > pitch.halfWidth() || ball.x < -hl
                    || t - repStart > CROSS_SECONDS * hz) {
                unmet(t);
            }
        }

        private void unmet(long t) {
            measure(trialist, DrillMeasure.HEADER_WON, 0);
            mark(SceneMark.Kind.MISS, trialist);
            pauseUntil = t + Math.round(PAUSE_SECONDS * hz);
        }

        private void nextRep() {
            rep++;
            crossed = false;
            if (rep >= Math.max(1, in.params().reps())) {
                end();
                return;
            }
            resetting = true;
            resetFrom = world.tickCount();
            placeBall(-hl + 20.4, -27);
        }

        @Override
        void timeUp() {
            if (!resetting && pauseUntil < 0 && shotTick < 0) {
                measure(trialist, DrillMeasure.HEADER_WON, 0);
            }
        }
    }
}
