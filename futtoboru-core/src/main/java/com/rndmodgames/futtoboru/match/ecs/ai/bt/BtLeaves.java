package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import java.util.List;

/**
 * The fixed registry of behaviour-tree leaves (B-06H stage 2, MATCH_AI_HYBRID 5): every condition and action a tree
 * in {@code gamedata/core/engine/trees/} may name, with the kind of argument it takes after a colon
 * ({@code "cornerTo:far-post"}). An unknown leaf or argument fails {@link BtCompiler} and {@code tools/data/validate.py}
 * (which keeps the same lists). The engine implements them ({@link Host}); each reads beliefs and the rules and writes
 * only the man's {@code MoveCommand}/{@code ActionCommand}.
 */
public final class BtLeaves {

    /** Leaf status. */
    public static final int RUNNING = 0, SUCCESS = 1, FAILURE = 2;

    /** Argument kinds. */
    public static final int ARG_NONE = 0, ARG_POSITION = 1, ARG_ZONE = 2, ARG_ROUTINE = 3, ARG_AIM = 4, ARG_COUNT = 5;

    /** Conditions (instant SUCCESS or FAILURE), in id order. */
    public static final List<String> CONDITIONS = List.of("restartReady", "rules.penalties", "rules.keeperHandsOwnHalf",
            "rules.keeperChargeProtected", "rules.directFreeKick", "mateFree", "zone", "goalDirect", "isKeeper",
            "opponentClose", "spaceAhead", "holdDue", "bouncesBelow");
    /** Actions (may run over several thinks), in id order after the conditions. */
    public static final List<String> ACTIONS = List.of("take", "goToBall", "kick", "cornerTo", "crossTo",
            "holdPosition", "keeperStand", "penaltyStand", "release", "releaseNow", "bounce", "holdShape",
            // TAC66-12: a ground pass to a named position (the short corner), a throw-in to one (the long throw)
            "passTo", "throwTo",
            // TAC66-27: the planned run from a start spot to the man's named position as the corner is struck, and a
            // defender taking an attacker in the goalmouth goal-side (the man-for-man corner set-up)
            "attackRun", "markMan");

    public static final int C_RESTART_READY = 0, C_PENALTIES = 1, C_HANDS_OWN_HALF = 2, C_CHARGE_PROTECTED = 3,
            C_DIRECT_FREE_KICK = 4, C_MATE_FREE = 5, C_ZONE = 6, C_GOAL_DIRECT = 7, C_IS_KEEPER = 8,
            C_OPPONENT_CLOSE = 9, C_SPACE_AHEAD = 10, C_HOLD_DUE = 11, C_BOUNCES_BELOW = 12;
    private static final int A0 = 13;
    public static final int A_TAKE = A0, A_GO_TO_BALL = A0 + 1, A_KICK = A0 + 2, A_CORNER_TO = A0 + 3,
            A_CROSS_TO = A0 + 4, A_HOLD_POSITION = A0 + 5, A_KEEPER_STAND = A0 + 6, A_PENALTY_STAND = A0 + 7,
            A_RELEASE = A0 + 8, A_RELEASE_NOW = A0 + 9, A_BOUNCE = A0 + 10, A_HOLD_SHAPE = A0 + 11,
            A_PASS_TO = A0 + 12, A_THROW_TO = A0 + 13, A_ATTACK_RUN = A0 + 14, A_MARK_MAN = A0 + 15;

    /** Argument kind of each leaf id. */
    private static final int[] ARG = {ARG_NONE, ARG_NONE, ARG_NONE, ARG_NONE, ARG_NONE, ARG_POSITION, ARG_ZONE,
            ARG_NONE, ARG_NONE, ARG_NONE, ARG_NONE, ARG_NONE, ARG_COUNT,
            ARG_ROUTINE, ARG_NONE, ARG_AIM, ARG_POSITION, ARG_POSITION, ARG_NONE, ARG_NONE, ARG_NONE, ARG_NONE,
            ARG_NONE, ARG_NONE, ARG_NONE, ARG_POSITION, ARG_POSITION, ARG_NONE, ARG_NONE};

    /** {@code zone:} where a free kick is, in the kicking side's frame. */
    public static final List<String> ZONES = List.of("near", "mid", "own");
    public static final int ZONE_NEAR = 0, ZONE_MID = 1, ZONE_OWN = 2;
    /** {@code take:} whole restarts as the engine played them before trees (S2-03). */
    public static final List<String> ROUTINES = List.of("kickOff", "throwIn");
    public static final int ROUTINE_KICK_OFF = 0, ROUTINE_THROW_IN = 1;
    /** {@code kick:} the aims of a restart kick. */
    public static final List<String> AIMS = List.of("goalKick", "shot", "clear", "cross", "pass", "penalty");
    public static final int AIM_GOAL_KICK = 0, AIM_SHOT = 1, AIM_CLEAR = 2, AIM_CROSS = 3, AIM_PASS = 4,
            AIM_PENALTY = 5;
    /**
     * TAC66-12: the set-piece routines a tree's {@code when.routine} may name, per restart (the catalogue's step ids of
     * {@code corners}, {@code freeKicks}, {@code throwIns}); a tactic's routine knob is the index + 1 (0: base tree).
     */
    public static final List<String> CORNER_ROUTINES = List.of("nearPost", "farPost", "short", "edge");
    public static final List<String> FREE_KICK_ROUTINES = List.of("shoot", "cross", "workIt");
    public static final List<String> THROW_ROUTINES = List.of("long");
    /**
     * TAC66-27: the set-ups a defending side's corner tree may name ({@code when.routine} on the {@code against}
     * side; the catalogue's step ids of {@code cornerDefence}); a tactic's cornerDefence knob is the index + 1.
     */
    public static final List<String> CORNER_DEFENCES = List.of("zonal", "man");
    /** The most routines any restart has (TAC66-27: the edge-of-the-box corner is the fourth). */
    public static final int MAX_ROUTINES = 4;

    /**
     * TAC66-27: the routines a tree of restart {@code restart} on {@code side} ({@link BtTree#SIDE_FOR} or
     * {@code SIDE_AGAINST}) may name; empty for none.
     */
    public static List<String> routines(int restart, int side) {
        if (side == BtTree.SIDE_FOR) {
            return routines(restart);
        }
        return restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.CORNER_KICK.ordinal()
                ? CORNER_DEFENCES : List.of();
    }

    /** TAC66-12: the routines of a restart ({@code RestartType} ordinal); empty for one without routines. */
    public static List<String> routines(int restart) {
        if (restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.CORNER_KICK.ordinal()) {
            return CORNER_ROUTINES;
        }
        if (restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.FREE_KICK.ordinal()) {
            return FREE_KICK_ROUTINES;
        }
        if (restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.THROW_IN.ordinal()) {
            return THROW_ROUTINES;
        }
        return List.of();
    }

    /** {@code bouncesBelow:} a small count. */
    public static final List<String> COUNTS = List.of("0", "1", "2", "3", "4");

    private BtLeaves() {
    }

    /** The leaf id of a name, -1 unknown. */
    public static int id(String name) {
        int k = CONDITIONS.indexOf(name);
        if (k >= 0) {
            return k;
        }
        k = ACTIONS.indexOf(name);
        return k < 0 ? -1 : A0 + k;
    }

    public static boolean isCondition(int leaf) {
        return leaf >= 0 && leaf < A0;
    }

    public static String name(int leaf) {
        return leaf < A0 ? CONDITIONS.get(leaf) : ACTIONS.get(leaf - A0);
    }

    /** The argument kind of a leaf. */
    public static int argKind(int leaf) {
        return ARG[leaf];
    }

    /** The allowed values of a non-position argument for {@code leaf}. */
    public static List<String> argValues(int leaf) {
        switch (ARG[leaf]) {
            case ARG_COUNT:
                return COUNTS;
            case ARG_ZONE:
                return ZONES;
            case ARG_ROUTINE:
                return ROUTINES;
            case ARG_AIM:
                return AIMS;
            default:
                return List.of();
        }
    }

    /** The engine side of the leaves: one call per leaf evaluation. No allocation. */
    public interface Host {
        /**
         * Evaluates leaf {@code leaf} with argument {@code arg} (a position index of the tree, or an index into the
         * leaf's value list, -1 none) for AI player {@code agent}; returns {@link #RUNNING}, {@link #SUCCESS} or
         * {@link #FAILURE} (a condition never RUNNING).
         */
        int leaf(int leaf, int arg, int agent);
    }
}
