package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** ECS-PEN-TAKER: the reporter names the man who steps up to the penalty kick and how it ended. */
class PenaltyFeedTest {

    private static final String[] SURNAMES = { "Ross", "Mills-Roberts", "Goodall", "Dewhurst" };

    private static Commentary commentary() {
        return new Commentary("Preston", "Aston Villa", ref -> SURNAMES[ref % SURNAMES.length]);
    }

    private static MatchEvent pen(long tick, int minute, Team side, int taker, int keeper, int result) {
        return new MatchEvent(tick, minute, MatchEventType.PENALTY, side, taker, keeper, 39.3, 0, result);
    }

    @Test
    void theTakerAndTheResultAreTold() {
        Commentary c = commentary();
        MatchEvent scored = pen(900, 30, Team.HOME, 0, -1, MatchEvent.PENALTY_SCORED);
        String s = c.line(scored);
        assertNotNull(s);
        assertTrue(s.contains("Ross") && s.contains("Preston"), s);
        assertEquals(MatchEventLevel.KEY, scored.level(), "a penalty kick shows in the key feed");
        assertEquals(MatchEvent.PENALTY_SCORED, scored.penaltyResult());

        String missed = c.line(pen(2000, 60, Team.AWAY, 18, -1, MatchEvent.PENALTY_MISSED));
        assertTrue(missed.contains("Goodall") && missed.contains("Aston Villa"), missed);
        assertFalse(missed.equals(s));
    }

    @Test
    void aSavedKickNamesTheKeeperAndTellsTheSaveOnce() {
        Commentary c = commentary();
        String saved = c.line(pen(1500, 50, Team.AWAY, 18, 1, MatchEvent.PENALTY_SAVED));
        assertTrue(saved.contains("Goodall") && saved.contains("Mills-Roberts"), saved);
        // the keeper's SAVE of the same tick is already in that line
        assertNull(c.line(new MatchEvent(1500, 50, MatchEventType.SAVE, Team.HOME, 1, 18, 0, 0, 0)));
        // a save at another time is told as before
        assertNotNull(c.line(new MatchEvent(1800, 55, MatchEventType.SAVE, Team.HOME, 1, 18, 0, 0, 0)));
    }

    @Test
    void theCodeIsAppendedNotRenumbered() {
        assertEquals(22, MatchEventType.PENALTY.code());
        assertEquals(MatchEventType.PENALTY, MatchEventType.ofCode(22));
        assertEquals(-1, new MatchEvent(1, 1, MatchEventType.GOAL, Team.HOME, 0, -1, 0, 0, 0).penaltyResult());
    }
}
