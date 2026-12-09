package com.rndmodgames.futtoboru.match.ecs.ai.plan;

import java.util.List;

/**
 * The GOAP world symbols and actions of the match (B-06H S3-02, MATCH_AI_HYBRID 6). Fixed order: the action order is
 * the planner's tie order. The goal is {@link #CHANCE}: the move came off, a cross or cut-back into the goalmouth, a
 * ball played to a man facing upfield, or a one-two returned.
 *
 * <p>The four producer plans fall out of the set: receive-turn-pass ({@link #RECEIVE_ON_TURN} or {@link #TURN}, then
 * {@link #PASS_TO_FEET}), one-two ({@link #GIVE_AND_GO}, the partner's {@link #RETURN_PASS}), channel run then cross
 * ({@link #CARRY_CHANNEL}, {@link #CROSS}), carry to the line then cut back ({@link #CARRY_CHANNEL}/{@link #CARRY_TO_LINE},
 * {@link #CUT_BACK}). A brain profile's {@code plans} list vetoes the actions of the plans it does not allow
 * ({@link #allowedMask}). {@link #SHOOT} is not planned: the shot is utility's, and it always breaks a plan.
 */
public final class FootballActions {

    // ---- symbols (bits of the world state) --------------------------------------------------------------------------
    public static final int HAS_BALL = 0, BALL_COMING = 1, FACING_UPFIELD = 2, UNDER_PRESSURE = 3, SPACE_AHEAD = 4,
            MATE_SHORT_OPEN = 5, MATE_RETURN_READY = 6, IN_CHANNEL = 7, NEAR_BYLINE = 8, CROSS_TARGET = 9,
            CUTBACK_MATE = 10, PASSED = 11, RETURNED = 12, CHANCE = 13;
    public static final List<String> SYMBOLS = List.of("HAS_BALL", "BALL_COMING", "FACING_UPFIELD", "UNDER_PRESSURE",
            "SPACE_AHEAD", "MATE_SHORT_OPEN", "MATE_RETURN_READY", "IN_CHANNEL", "NEAR_BYLINE", "CROSS_TARGET",
            "CUTBACK_MATE", "PASSED", "RETURNED", "CHANCE");

    // ---- actions (order = tie order) --------------------------------------------------------------------------------
    public static final int RECEIVE_ON_TURN = 0, RECEIVE_SAFE = 1, TURN = 2, PASS_TO_FEET = 3, GIVE_AND_GO = 4,
            RETURN_PASS = 5, CARRY_CHANNEL = 6, CARRY_TO_LINE = 7, CROSS = 8, CUT_BACK = 9, SHOOT = 10;
    public static final List<String> ACTIONS = List.of("RECEIVE_ON_TURN", "RECEIVE_SAFE", "TURN", "PASS_TO_FEET",
            "GIVE_AND_GO", "RETURN_PASS", "CARRY_CHANNEL", "CARRY_TO_LINE", "CROSS", "CUT_BACK", "SHOOT");
    public static final int COUNT = 11;

    /** The goal of every plan. */
    public static final long GOAL = bit(CHANCE);

    static final long[] PRE = new long[COUNT];
    static final long[] NEG = new long[COUNT];
    static final long[] ADD = new long[COUNT];
    static final long[] DEL = new long[COUNT];

    static {
        def(RECEIVE_ON_TURN, bits(BALL_COMING), bits(UNDER_PRESSURE, HAS_BALL), bits(HAS_BALL, FACING_UPFIELD),
                bits(BALL_COMING));
        def(RECEIVE_SAFE, bits(BALL_COMING), bits(HAS_BALL), bits(HAS_BALL), bits(BALL_COMING));
        def(TURN, bits(HAS_BALL), bits(UNDER_PRESSURE, FACING_UPFIELD), bits(FACING_UPFIELD), 0);
        def(PASS_TO_FEET, bits(HAS_BALL, FACING_UPFIELD, MATE_SHORT_OPEN), 0, bits(PASSED, CHANCE), bits(HAS_BALL));
        def(GIVE_AND_GO, bits(HAS_BALL, MATE_RETURN_READY), 0, bits(PASSED), bits(HAS_BALL));
        def(RETURN_PASS, bits(PASSED), bits(HAS_BALL, RETURNED), bits(RETURNED, HAS_BALL, SPACE_AHEAD, CHANCE), 0);
        def(CARRY_CHANNEL, bits(HAS_BALL, SPACE_AHEAD), bits(IN_CHANNEL), bits(IN_CHANNEL), 0);
        def(CARRY_TO_LINE, bits(HAS_BALL, IN_CHANNEL), bits(NEAR_BYLINE), bits(NEAR_BYLINE), 0);
        def(CROSS, bits(HAS_BALL, IN_CHANNEL, CROSS_TARGET), 0, bits(CHANCE), bits(HAS_BALL));
        def(CUT_BACK, bits(HAS_BALL, NEAR_BYLINE, CUTBACK_MATE), 0, bits(CHANCE), bits(HAS_BALL));
        // SHOOT never applies to a plan (an impossible precondition): the shot is utility's own
        def(SHOOT, bits(HAS_BALL), bits(HAS_BALL), bits(CHANCE), bits(HAS_BALL));
    }

    // ---- plans (brains.json names, BrainProfile.PLANS order) --------------------------------------------------------
    public static final int PLAN_NONE = 0, PLAN_RECEIVE_TURN_PASS = 1, PLAN_ONE_TWO = 2, PLAN_CHANNEL_CROSS = 3,
            PLAN_CARRY_CUTBACK = 4;
    /** Actions each plan uses, by plan id (index 0: none). */
    private static final long[] PLAN_ACTIONS = {0, bits(RECEIVE_ON_TURN, RECEIVE_SAFE, TURN, PASS_TO_FEET),
        bits(RECEIVE_SAFE, GIVE_AND_GO, RETURN_PASS), bits(CARRY_CHANNEL, CROSS),
        bits(CARRY_CHANNEL, CARRY_TO_LINE, CUT_BACK)};
    /** Plan names as {@code brains.json} spells them, by plan id - 1. */
    public static final List<String> PLAN_NAMES = List.of("receive-turn-pass", "one-two", "channel-run-cross",
            "carry-cutback");

    private FootballActions() {
    }

    public static long bit(int symbol) {
        return 1L << symbol;
    }

    static long bits(int... symbols) {
        long b = 0;
        for (int s : symbols) {
            b |= 1L << s;
        }
        return b;
    }

    private static void def(int k, long pre, long neg, long add, long del) {
        PRE[k] = pre;
        NEG[k] = neg;
        ADD[k] = add;
        DEL[k] = del;
    }

    public static boolean has(long state, int symbol) {
        return (state >>> symbol & 1L) != 0;
    }

    /** The actions a profile allowing these plans may use (by {@link #PLAN_NAMES}); unknown names are ignored. */
    public static long allowedMask(List<String> plans) {
        long m = 0;
        for (int k = 0; k < PLAN_NAMES.size(); k++) {
            if (plans.contains(PLAN_NAMES.get(k))) {
                m |= PLAN_ACTIONS[k + 1];
            }
        }
        return m;
    }

    /** The plan a sequence of steps makes (the first distinctive action decides), {@link #PLAN_NONE} for none. */
    public static int planOf(int[] steps, int length) {
        for (int k = 0; k < length; k++) {
            switch (steps[k]) {
                case GIVE_AND_GO, RETURN_PASS:
                    return PLAN_ONE_TWO;
                case CUT_BACK, CARRY_TO_LINE:
                    return PLAN_CARRY_CUTBACK;
                case CROSS:
                    return PLAN_CHANNEL_CROSS;
                case PASS_TO_FEET:
                    return PLAN_RECEIVE_TURN_PASS;
                default:
                    break;
            }
        }
        return PLAN_NONE;
    }

    /** Whether a step is played by the partner, not the planner. */
    public static boolean partnerStep(int action) {
        return action == RETURN_PASS;
    }

    /** Whether a step needs a partner (a mate who takes part): the pass to feet, the give-and-go, the cut-back. */
    public static boolean needsPartner(int action) {
        return action == PASS_TO_FEET || action == GIVE_AND_GO || action == CUT_BACK;
    }

    /**
     * The world state from sensed facts (S3-02, from the planning man's beliefs; the caller measures them). Every
     * argument is one symbol, in symbol order.
     */
    public static long state(boolean hasBall, boolean ballComing, boolean facingUpfield, boolean underPressure,
            boolean spaceAhead, boolean mateShortOpen, boolean mateReturnReady, boolean inChannel, boolean nearByline,
            boolean crossTarget, boolean cutbackMate) {
        long s = 0;
        s |= hasBall ? bit(HAS_BALL) : 0;
        s |= ballComing ? bit(BALL_COMING) : 0;
        s |= facingUpfield ? bit(FACING_UPFIELD) : 0;
        s |= underPressure ? bit(UNDER_PRESSURE) : 0;
        s |= spaceAhead ? bit(SPACE_AHEAD) : 0;
        s |= mateShortOpen ? bit(MATE_SHORT_OPEN) : 0;
        s |= mateReturnReady ? bit(MATE_RETURN_READY) : 0;
        s |= inChannel ? bit(IN_CHANNEL) : 0;
        s |= nearByline ? bit(NEAR_BYLINE) : 0;
        s |= crossTarget ? bit(CROSS_TARGET) : 0;
        s |= cutbackMate ? bit(CUTBACK_MATE) : 0;
        return s;
    }

    /**
     * Whether step {@code action} has come off in the sensed state {@code s} (its own effects show): a carry reached
     * its channel or line, a turn faces upfield, a receive has the ball. Kicks come off when played (the caller).
     */
    public static boolean cameOff(int action, long s) {
        return switch (action) {
            case RECEIVE_ON_TURN, RECEIVE_SAFE -> has(s, HAS_BALL);
            case TURN -> has(s, FACING_UPFIELD);
            case CARRY_CHANNEL -> has(s, IN_CHANNEL);
            case CARRY_TO_LINE -> has(s, NEAR_BYLINE);
            default -> false;
        };
    }
}
