package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.PreferencesManager;
import com.rndmodgames.MemoryPreferences;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.watch.StatPanelLayout.Panel;

/** STAT-WIDGETS: the saved layout of the match-stat panels, its clamping, and the marks of the men panel. */
class StatPanelLayoutTest {

    @Test
    void defaultsStartHiddenAtTheEdgesNotTheMiddle() {
        StatPanelLayout l = new StatPanelLayout();
        assertFalse(l.isShown(Panel.POSSESSION)); // MATCH-UX-6: the strip carries the numbers; panels are opt-in
        assertFalse(l.isShown(Panel.SHOTS));
        assertFalse(l.isShown(Panel.MEN));
        for (Panel p : Panel.values()) {
            float f = l.fractionX(p);
            assertTrue(f == 0f || f == 1f, p + " starts on a side edge, clear of the ball area");
        }
    }

    @Test
    void positionsAreClampedInsideTheArea() {
        StatPanelLayout l = new StatPanelLayout();
        l.moveTo(Panel.SHOTS, -500f, 9999f, 200f, 100f, 800f, 600f);
        assertEquals(0f, l.x(Panel.SHOTS, 200f, 800f), 0f);
        assertEquals(500f, l.yFromTop(Panel.SHOTS, 100f, 600f), 0f);
        l.moveTo(Panel.SHOTS, 9999f, -3f, 200f, 100f, 800f, 600f);
        assertEquals(600f, l.x(Panel.SHOTS, 200f, 800f), 0f);
        assertEquals(0f, l.yFromTop(Panel.SHOTS, 100f, 600f), 0f);
        // a panel wider than the area sits at 0 and never goes negative
        assertEquals(0f, l.x(Panel.SHOTS, 900f, 800f), 0f);
    }

    @Test
    void encodeDecodeRoundTripsAndDamageFallsBackToDefaults() {
        StatPanelLayout l = new StatPanelLayout();
        l.setShown(Panel.MEN, true);
        l.setShown(Panel.POSSESSION, false);
        l.moveTo(Panel.FOULS, 100f, 50f, 100f, 100f, 500f, 400f);
        StatPanelLayout back = StatPanelLayout.decode(l.encode());
        assertEquals(l.encode(), back.encode());
        assertTrue(back.isShown(Panel.MEN));
        assertFalse(back.isShown(Panel.POSSESSION));
        assertEquals(0.25f, back.fractionX(Panel.FOULS), 1e-3f);
        assertEquals(new StatPanelLayout().encode(), StatPanelLayout.decode(null).encode());
        assertEquals(new StatPanelLayout().encode(), StatPanelLayout.decode("junk;a:b").encode());
        StatPanelLayout odd = StatPanelLayout.decode("shots:1:x:0.5;fouls:1:7:-3");
        assertEquals(1f, odd.fractionY(Panel.SHOTS) < 0.5f ? 1f : 0f, 0f, "bad number keeps SHOTS' default");
        assertEquals(1f, odd.fractionX(Panel.FOULS), 0f, "out-of-range fractions are clamped");
        assertEquals(0f, odd.fractionY(Panel.FOULS), 0f);
    }

    @Test
    void resetGoesBackToTheDefaults() {
        StatPanelLayout l = new StatPanelLayout();
        l.setShown(Panel.MEN, true);
        l.moveTo(Panel.SHOTS, 10f, 10f, 10f, 10f, 100f, 100f);
        l.reset();
        assertEquals(new StatPanelLayout().encode(), l.encode());
    }

    @Test
    void layoutIsKeptInThePreferencesNotTheSave() {
        MemoryPreferences memory = new MemoryPreferences();
        PreferencesManager prefs = new PreferencesManager(memory);
        StatPanelLayout l = new StatPanelLayout();
        l.setShown(Panel.SET_PIECES, true);
        l.moveTo(Panel.SET_PIECES, 30f, 40f, 100f, 100f, 400f, 300f);
        prefs.updateStatPanels(l);
        assertEquals(l.encode(), new PreferencesManager(memory).getStatPanels().encode());
        assertEquals(new StatPanelLayout().encode(), new PreferencesManager(new MemoryPreferences()).getStatPanels().encode());
    }

    @Test
    void marksReadTheEventLogAndStayOnTheFiveWordScale() {
        MatchEventLog log = new MatchEventLog(30, 45, 0, 0);
        assertTrue(MatchMarks.of(log, 0).isEmpty(), "no mark before a touch");
        log.add(10, MatchEventType.GOAL, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        log.add(20, MatchEventType.FOUL, 0, MatchEvent.ref(0, 4), MatchEvent.ref(1, 2), 0, 0, 0);
        log.add(30, MatchEventType.SHOT, 1, MatchEvent.ref(1, 8), -1, 0, 0, 0);
        List<MatchMarks.Mark> home = MatchMarks.of(log, 0);
        assertEquals(2, home.size());
        MatchMarks.Mark scorer = home.stream().filter(m -> MatchEvent.refSlot(m.ref()) == 9).findFirst().orElseThrow();
        MatchMarks.Mark fouler = home.stream().filter(m -> MatchEvent.refSlot(m.ref()) == 4).findFirst().orElseThrow();
        assertTrue(scorer.band() > fouler.band());
        assertTrue(scorer.band() >= 1 && scorer.band() <= 5 && fouler.band() >= 1);
        assertTrue(scorer.stars().seen());
        assertEquals(1, MatchMarks.of(log, 1).size());
    }
}
