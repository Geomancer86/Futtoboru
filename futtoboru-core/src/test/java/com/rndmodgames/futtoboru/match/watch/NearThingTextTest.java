package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.GoalMoment;
import com.rndmodgames.localization.LanguageModLoader;

/** EV-POST: the feed and the ticker say the woodwork, near misses and big saves; the ground roars at them. */
class NearThingTextTest {

    private static final String[] NAMES = { "Ross", "Goodall", "Dewhurst", "Drummond" };
    private static final MatchEventLog LOG = new MatchEventLog(30, 45, 0, 0);

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int other, double x, int data) {
        return new MatchEvent(minute * 1800L, minute, type, side, actor, other, x, 0, data);
    }

    private static String line(MatchEvent e) {
        String text = new Commentary("Preston", "Aston Villa", ref -> NAMES[ref % NAMES.length]).line(e);
        assertNotNull(text, e.toString());
        assertFalse(text.contains("watch_cm_") || text.contains("{"), text);
        return text;
    }

    @Test
    void theReporterSaysTheWoodworkTheNearMissAndTheBigSave() {
        String bar = line(ev(10, MatchEventType.WOODWORK, Team.HOME, 0, -1, 50, MatchEvent.WOODWORK_BAR));
        assertTrue(bar.contains("Ross") && (bar.contains("bar") || bar.contains("crossbar")), bar);
        String post = line(ev(11, MatchEventType.WOODWORK, Team.HOME, 0, -1, 50, 1));
        assertTrue(post.contains("Ross") && (post.contains("post") || post.contains("upright")), post);
        String side = line(ev(12, MatchEventType.WOODWORK, Team.AWAY, -1, 1, -50, MatchEvent.WOODWORK_BAR));
        assertTrue(side.contains("Aston Villa"), "a defender touched it last, the side is named: " + side);
        String wide = line(ev(13, MatchEventType.NEAR_MISS, Team.HOME, 2, -1, 50, 40 << 1));
        assertTrue(wide.contains("Dewhurst"), wide);
        String over = line(ev(14, MatchEventType.NEAR_MISS, Team.HOME, 2, -1, 50, MatchEvent.MISS_OVER | (30 << 1)));
        assertTrue(over.contains("Dewhurst") && !over.equals(wide), over);
        String big = line(ev(15, MatchEventType.SAVE, Team.AWAY, 1, 0, 50, 5 | MatchEvent.BIG_SAVE));
        assertTrue(big.contains("Goodall") && big.contains("Ross"), big);
        assertTrue(MatchTickerText.emphasised(ev(10, MatchEventType.WOODWORK, Team.HOME, 0, -1, 50, 2)));
        MatchTickerText ticker = new MatchTickerText("Preston", "Aston Villa", ref -> NAMES[ref % NAMES.length]);
        assertTrue(ticker.shows(ev(13, MatchEventType.NEAR_MISS, Team.HOME, 2, -1, 50, 40 << 1)),
                "a near miss shows at the default (extended) level");
    }

    @Test
    void theGroundGroansAtANearThing() {
        LiveVoices v = new LiveVoices("match:near", Team.HOME, null, "Preston", ref -> NAMES[ref % NAMES.length],
                LOG::minuteOf, LanguageModLoader::getValue);
        List<LiveVoices.Line> woodwork = v.event(ev(20, MatchEventType.WOODWORK, Team.HOME, 0, -1, 50, 2));
        assertEquals(1, woodwork.size());
        assertEquals(Voice.CROWD, woodwork.get(0).voice());
        assertFalse(woodwork.get(0).text().contains("voices_"), woodwork.get(0).text());
        assertEquals(1, v.event(ev(21, MatchEventType.WOODWORK, Team.AWAY, 1, -1, -50, 0)).size(), "always");
        assertTrue(v.event(ev(22, MatchEventType.NEAR_MISS, Team.HOME, 2, -1, 50, 20)).isEmpty(), "too soon");
        assertEquals(1, v.event(ev(27, MatchEventType.SAVE, Team.AWAY, 1, 0, 50, MatchEvent.BIG_SAVE)).size());
        assertTrue(v.event(ev(40, MatchEventType.SAVE, Team.AWAY, 1, 0, 50, 5)).isEmpty(), "an ordinary save");
    }

    @Test
    void theAttackingEndRoarsAndFades() {
        GoalMoment m = new GoalMoment();
        assertFalse(m.onEvent(ev(20, MatchEventType.WOODWORK, Team.HOME, 0, -1, 50, 2), 10.0, null));
        assertEquals(Team.HOME, m.roarSide());
        assertEquals(0, m.bannerAlpha(10.5), 0, "no GOAL banner");
        assertTrue(m.roar(50, 10.5) > 0.3, "loud at that end");
        assertTrue(m.roar(50, 10.5) > m.roar(20, 10.5), "loudest at the goal");
        assertEquals(0, m.roar(-50, 10.5), 0, "silent at the far end");
        assertEquals(0, m.roar(50, 10.0 + GoalMoment.ROAR_S), 0, "and over in a few seconds");
        // a big save: the shooting side's people roar
        m.onEvent(ev(30, MatchEventType.SAVE, Team.AWAY, 1, 0, 50, MatchEvent.BIG_SAVE), 20.0, null);
        assertEquals(Team.HOME, m.roarSide());
        // an ordinary save starts nothing
        m.onEvent(ev(31, MatchEventType.SAVE, Team.HOME, 1, 0, -50, 5), 40.0, null);
        assertEquals(0, m.roar(-50, 40.5), 0);
    }
}
