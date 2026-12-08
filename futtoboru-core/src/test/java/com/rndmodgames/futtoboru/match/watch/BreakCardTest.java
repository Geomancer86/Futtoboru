package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** MATCH-UX-8: the compact half-time / full-time card's content: scorers with minutes, six key stats. */
class BreakCardTest extends BaseTest {

    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false
                        : method.getReturnType() == int.class ? (Object) 0 : method.getReturnType() == float.class
                                ? (Object) 0f : method.getReturnType() == long.class ? (Object) 0L : null);
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    @Test
    void sixKeyStatsOfACountedMatch() {
        MatchStats stats = MatchStats.decode(MatchStatsTableLayoutTest.COUNTED);
        List<Row> rows = BreakStats.rowsFor(stats, 1965);
        assertEquals(6, rows.size());
        assertEquals(Row.POSSESSION, rows.get(0));
        assertTrue(rows.contains(Row.SHOTS) && rows.contains(Row.ON_TARGET));
        BreakStats card = new BreakStats(stats, 1965, "text.primary", "text.secondary");
        card.pack();
        assertTrue(card.getWidth() > 0 && card.getHeight() > 0);
    }

    @Test
    void anInstantResultHasNoKeyStatsNeverDashes() {
        assertTrue(BreakStats.rowsFor(MatchStats.instant(2, 1), 1965).isEmpty());
    }

    @Test
    void scorersCarryTheirMinutes() {
        MatchEventLog log = new MatchEventLog(10, 45, 0, 0);
        log.add(600, MatchEventType.GOAL, Team.HOME.ordinal(), MatchEvent.ref(0, 9), -1, 0, 0, 0);
        List<FullTimeSummary.Scorer> scorers = FullTimeSummary.scorersOf(log, ref -> "Goodall");
        assertEquals(1, scorers.size());
        assertEquals("Goodall", scorers.get(0).name());
        assertTrue(scorers.get(0).minute() > 0);
    }
}
