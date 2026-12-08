package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * WATCH-QOL: "jump to the next incident" on the watch screen. An incident is a moment the secretary would not want to
 * miss: a goal, a disputed goal, an injury, a sending-off or a penalty kick. The screen runs the world ahead (the same
 * ticks, so the same match; {@link ClipPlayback#jumpToIncident}) until the log holds the next one, then shows its
 * lead-up. Pure, no Gdx.
 */
public final class NextIncident {

    private NextIncident() {
    }

    /** @return true for the event types the jump stops on */
    public static boolean isIncident(MatchEventType type) {
        if (type == null) {
            return false;
        }
        return switch (type) {
            case GOAL, DISPUTED_GOAL, INJURY, SENDING_OFF, PENALTY -> true;
            default -> false;
        };
    }

    /** @return the index of the first incident at or after {@code from} in the log, or -1 when there is none yet */
    public static int next(MatchEventLog log, int from) {
        if (log == null) {
            return -1;
        }
        for (int i = Math.max(0, from); i < log.size(); i++) {
            if (isIncident(log.type(i))) {
                return i;
            }
        }
        return -1;
    }

    /** MATCH-UX-3: the tick of the first incident after {@code afterTick}, or -1 when the log holds none yet */
    public static long nextTick(MatchEventLog log, long afterTick) {
        if (log == null) {
            return -1;
        }
        for (int i = 0; i < log.size(); i++) {
            if (log.tick(i) > afterTick && isIncident(log.type(i))) {
                return log.tick(i);
            }
        }
        return -1;
    }

    /**
     * Whether the button (key N) does anything now: while the match is played on screen or run on between two clips;
     * never over the pre-match scene, a skip, a replay or lead-in, an open panel or menu, or after full time.
     */
    public static boolean canJump(boolean introActive, boolean skipping, boolean over, boolean replaying,
            ClipPlayback.Phase phase, boolean overlayShown) {
        return !introActive && !skipping && !over && !replaying && !overlayShown && phase != ClipPlayback.Phase.LEAD_IN;
    }
}
