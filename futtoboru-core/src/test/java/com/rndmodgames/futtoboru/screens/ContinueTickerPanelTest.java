package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.engine.ContinueProgress;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Kind;
import com.rndmodgames.futtoboru.menu.topmenu.ContinueTickerPanel;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/** CT-02 (D46): the Continue ticker panel over the main area at 1280x720 and 2560x1440, and its flow. */
@Tag("slow")
class ContinueTickerPanelTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    private ContinueProgress busyRun(ContinueProgress p) {
        p.beginRun(4);
        p.dayStarted(LocalDate.of(1888, 10, 18));
        p.fixturesPlanned("First Division", 6);
        for (int i = 0; i < 6; i++) {
            p.fixtureDone("First Division", "Preston North End", "Wolverhampton Wanderers", i, 1);
        }
        p.event(Kind.INJURY, 1, "");
        p.event(Kind.MESSAGES, 2, "");
        p.event(Kind.TRANSFER, 1, "Jack Gordon (Preston North End)");
        p.dayEnded();
        return p;
    }

    @Test
    void thePanelFitsOverTheMainAreaAtBothSizes() {
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            String where = size[0] + "x" + size[1];
            Actor host = screen.contentPanel();
            ContinueProgress p = new ContinueProgress();
            ContinueTickerPanel panel = new ContinueTickerPanel(ShellSkin.acquire(), p,
                    "To Sat 20 Mar: First Division, Everton (H)", 0);
            busyRun(p);
            stage().addActor(panel);
            panel.coverOf(host);
            for (int i = 0; i < 40; i++) {
                panel.update(0.1f);
            }
            panel.coverOf(host);
            panel.validate();
            Vector2 at = panel.localToStageCoordinates(new Vector2(0, 0));
            Vector2 hostAt = host.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(at.x >= hostAt.x - EPS && at.y >= hostAt.y - EPS
                    && at.x + panel.getWidth() <= hostAt.x + host.getWidth() + EPS
                    && at.y + panel.getHeight() <= hostAt.y + host.getHeight() + EPS,
                    where + ": the panel lies inside the main area: " + at + " " + panel.getWidth());
            List<String> texts = new ArrayList<>();
            ContinueTickerPanel.texts(panel, texts);
            assertTrue(texts.contains("To Sat 20 Mar: First Division, Everton (H)"), where + ": target line");
            for (String t : texts) {
                assertFalse(t.matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"), where + ": raw key " + t);
            }
            assertTrue(panel.feedLines().stream().anyMatch(l -> l.contains("Jack Gordon")), where + ": the signing");
            // every drawn child stays inside the panel (a feed row is never wider than the panel)
            for (Actor child : visibleChildren(panel)) {
                Vector2 c = child.localToStageCoordinates(new Vector2(0, 0));
                assertTrue(c.x >= at.x - EPS && c.x + child.getWidth() <= at.x + panel.getWidth() + EPS,
                        where + ": " + child.getClass().getSimpleName() + " spans " + c.x + ".." + (c.x + child.getWidth()));
            }
            assertTrue(panel.barValue() >= 0.5f, where + ": the bar follows the estimate");
            assertTrue(stage().hit(at.x + panel.getWidth() / 2f, at.y + panel.getHeight() / 2f, true) != panel,
                    where + ": the panel takes no touch");
            panel.remove();
        }
    }

    @Test
    void theFeedFillsAtAPaceAndSkipsToTheEndAndThePreferenceHidesIt() {
        openScreen(1280, 720);
        ContinueProgress p = new ContinueProgress();
        busyRun(p);
        p.beginRun(4); // a fresh run, nothing yet posted
        ContinueTickerPanel panel = new ContinueTickerPanel(ShellSkin.acquire(), p, "To the next event",
                p.snapshot().seq());
        stage().addActor(panel);
        panel.coverOf(screen.contentPanel());
        p.dayStarted(LocalDate.of(1888, 10, 19));
        for (int i = 0; i < 30; i++) {
            p.fixtureDone("First Division", "A", "B", 1, 1);
        }
        panel.update(1f / 60f);
        assertTrue(panel.feedLines().size() < 31, "a frame shows a few lines, not the day's lot");
        p.endRun();
        panel.update(1f / 60f);
        assertEquals(31, panel.feedLines().size(), "the end skips to the last line");

        ContinueTickerPanel hidden = new ContinueTickerPanel(ShellSkin.acquire(), p, "To the next event", 0);
        GameOptions.setContinueFeed(false);
        hidden.setFeedOn(GameOptions.continueFeed());
        hidden.update(1f);
        assertTrue(hidden.feedLines().isEmpty(), "the preference hides the feed");
        assertNotNull(hidden);
    }

    private static List<Actor> visibleChildren(Actor root) {
        List<Actor> out = new ArrayList<>();
        if (root instanceof com.badlogic.gdx.scenes.scene2d.Group g) {
            for (Actor a : g.getChildren()) {
                if (a.isVisible()) {
                    out.add(a);
                    out.addAll(visibleChildren(a));
                }
            }
        }
        return out;
    }
}
