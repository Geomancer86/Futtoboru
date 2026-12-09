package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.OrderState;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;

/** D-12: how one order button reads, from the engine's read-only order state (pure view logic). */
final class OrdersMarks {

    /** IN_FORCE: applied at a dead ball; WAITING: given, takes effect at the next restart; OFF: not chosen. */
    enum Mark { OFF, IN_FORCE, WAITING }

    private OrdersMarks() {
    }

    static Mark mark(OrderState s, MatchCommand.Kind kind, int arg) {
        int now;
        int pending;
        switch (kind) {
            case SHAPE -> {
                now = s.shape();
                pending = s.pendingShape();
            }
            case STYLE -> {
                now = s.style();
                pending = s.pendingStyle();
            }
            case INSTRUCTION -> {
                now = s.instruction();
                pending = s.pendingInstruction();
            }
            default -> {
                return Mark.OFF;
            }
        }
        if (pending >= 0 && pending != now) {
            return pending == arg ? Mark.WAITING : now == arg ? Mark.IN_FORCE : Mark.OFF;
        }
        return now == arg ? Mark.IN_FORCE : Mark.OFF;
    }

    /**
     * The order note's key: in force, noted for the next stoppage, or (B-19 V9, an era whose bench may change shape and
     * style only at the interval) a shape or style waiting for the interval.
     */
    static String noteKey(OrderState s, boolean intervalOnly) {
        if (!anyWaiting(s)) {
            return "watch_order_in_force";
        }
        boolean shapeOrStyle = (s.pendingShape() >= 0 && s.pendingShape() != s.shape())
                || (s.pendingStyle() >= 0 && s.pendingStyle() != s.style());
        return intervalOnly && shapeOrStyle ? "watch_order_interval" : "watch_order_noted";
    }

    static boolean anyWaiting(OrderState s) {
        return (s.pendingShape() >= 0 && s.pendingShape() != s.shape())
                || (s.pendingStyle() >= 0 && s.pendingStyle() != s.style())
                || (s.pendingInstruction() >= 0 && s.pendingInstruction() != s.instruction());
    }
}
