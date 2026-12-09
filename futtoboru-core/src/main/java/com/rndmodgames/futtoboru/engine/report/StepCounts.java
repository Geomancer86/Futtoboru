package com.rndmodgames.futtoboru.engine.report;

import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * TAC66-18 (D84 Q-10): what an ECS match counted for each instruction a side had on its sheet, read from the stored
 * event log (no engine change, no draw): the press's balls won in the other half, offsides won by the trap, shots
 * within a few seconds of winning the ball (the counter), shots from a corner or a free kick the routine names.
 * Data only: nothing feeds back into a match. An instant match has no log, so no counts (its records keep matches,
 * points and goals).
 */
public final class StepCounts {

    /** placeholder (D30): seconds after winning the ball (or a dead ball won) within which a shot counts to the step */
    public static final int WINDOW_S = 10;

    private enum Kind { PRESS, TRAP, COUNTER, CORNERS, FREE_KICKS }

    private StepCounts() {
    }

    /** True when the engine can count this step. */
    public static boolean counted(String setting, String step) {
        return kind(setting, step) != null;
    }

    private static Kind kind(String setting, String step) {
        if (setting == null || step == null) {
            return null;
        }
        switch (setting) {
            case "closing":
                return step.equals("pressHigh") ? Kind.PRESS : null;
            case "backs":
                return step.equals("offsideTrap") ? Kind.TRAP : null;
            case "transition":
                return step.equals("counter") ? Kind.COUNTER : null;
            case "corners":
                return step.equals("asTaker") ? null : Kind.CORNERS;
            case "freeKicks":
                return step.equals("asTaker") ? null : Kind.FREE_KICKS;
            default:
                return null;
        }
    }

    /**
     * The counts of one side of {@code match}, by {@code setting:step} ref, for each counted step on its sheet; empty
     * for an instant match, a neutral sheet, or no log.
     */
    public static Map<String, Integer> of(Match match, MatchEventLog log, boolean home) {
        Map<String, Integer> out = new LinkedHashMap<>();
        TeamSheet sheet = match == null ? null : home ? match.getHomeSheet() : match.getAwaySheet();
        if (sheet == null || sheet.getTactic() == null || log == null || log.size() == 0) {
            return out;
        }
        int side = home ? 0 : 1;
        long window = (long) WINDOW_S * log.tickHz();
        for (Map.Entry<String, String> e : sheet.getTactic().getSettings().entrySet()) {
            Kind k = kind(e.getKey(), e.getValue());
            if (k != null) {
                out.put(e.getKey() + ":" + e.getValue(), count(log, k, side, window));
            }
        }
        return out;
    }

    private static int count(MatchEventLog log, Kind k, int side, long window) {
        int n = 0;
        long since = Long.MIN_VALUE / 2; // the tick of the last ball won / corner / free kick of the side
        for (MatchEvent e : log.events()) {
            if (e.type() == null) {
                continue;
            }
            int s = e.side() == null ? -1 : e.side().ordinal();
            MatchEventType t = e.type();
            switch (k) {
                case PRESS:
                    // the ball taken off a dribbler in the other half (home attacks east)
                    if (t == MatchEventType.CHARGE && s == side && e.chargeKind() == MatchEvent.BALL_WON
                            && (side == 0 ? e.x() > 0 : e.x() < 0)) {
                        n++;
                    }
                    break;
                case TRAP:
                    // an offside appeal upheld for this side: the other side was caught
                    if (t == MatchEventType.OFFSIDE_APPEAL && s == side && e.given()) {
                        n++;
                    }
                    break;
                case COUNTER:
                    if (t == MatchEventType.CHARGE && s == side && e.chargeKind() == MatchEvent.BALL_WON) {
                        since = e.tick();
                    } else if (t == MatchEventType.SHOT && s == side && e.tick() - since <= window) {
                        n++;
                        since = Long.MIN_VALUE / 2;
                    }
                    break;
                case CORNERS:
                case FREE_KICKS:
                    MatchEventType start = k == Kind.CORNERS ? MatchEventType.CORNER : MatchEventType.FREE_KICK;
                    if (t == start && s == side) {
                        since = e.tick();
                    } else if (t == MatchEventType.SHOT && s == side && e.tick() - since <= window) {
                        n++;
                        since = Long.MIN_VALUE / 2;
                    }
                    break;
                default:
                    break;
            }
        }
        return n;
    }
}
