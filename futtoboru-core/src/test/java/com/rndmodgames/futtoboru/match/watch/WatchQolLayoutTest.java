package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WATCH-QOL, headless: the new parts of the watch screen at 1280x720 and 2560x1440 (UI scale 1 and 2). The replay and
 * "next incident" row and the keys line fit the ticker column in every bundle; the engine note fits under the clock;
 * the men's count with the half-time talk stays inside the window over the pitch; every new text and tooltip is in
 * the four bundles.
 */
class WatchQolLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static final String[] BUNDLES = { "en_uk", "en_us", "sp_la", "sp_sp" };
    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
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
    void everyNewTextAndTooltipIsInTheFourBundles() throws IOException {
        List<String> keys = new ArrayList<>(List.of("watch_next", "watch_engine_note", "watch_engine_tip",
                "uxd9a_keys_hint", "watch_men_none", "watch_tip_pause", "watch_tip_replay", "watch_tip_next",
                "watch_tip_stats", "watch_tip_labels", "watch_tip_panels", "watch_tip_skip", "watch_tip_men",
                MatchWatchView.menButtonKey(true), MatchWatchView.menButtonKey(false), MatchWatchView.speedTipKey(1),
                MatchWatchView.speedTipKey(2), MatchWatchView.speedTipKey(4)));
        for (MatchEventLevel level : MatchEventLevel.values()) {
            keys.add(MatchWatchView.feedTipKey(level));
        }
        for (String key : keys) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
        assertEquals("watch_tip_feed_key", MatchWatchView.feedTipKey(MatchEventLevel.KEY));
        assertFalse(MatchWatchView.speedTipKey(1).equals(MatchWatchView.speedTipKey(4)));
        assertFalse(MatchWatchView.menButtonKey(true).equals(MatchWatchView.menButtonKey(false)));
    }

    /** The replay and "next incident" buttons share a row of the column without cutting their words, in every bundle. */
    @Test
    void theControlsRowAndTheKeysLineFitTheColumn() throws IOException {
        for (float[] size : SIZES) {
            for (String bundle : BUNDLES) {
                Properties words = bundle(bundle);
                Stage stage = stage(size);
                try {
                    float columnW = UiTheme.size("ticker.w") - 2 * UiTheme.space("sm") - 2 * UiTheme.space("xs");
                    VisTable controls = new VisTable(true);
                    controls.add(new VisTextButton(words.getProperty("watch_pause"))).growX();
                    for (String s : new String[] { "1x", "2x", "4x" }) {
                        controls.add(new VisTextButton(s));
                    }
                    controls.row();
                    VisTextButton replay = new VisTextButton(words.getProperty("watch_replay_skip"));
                    VisTextButton next = new VisTextButton(words.getProperty("watch_next"));
                    controls.add(replay).colspan(2).growX();
                    controls.add(next).colspan(2).growX().row();
                    VisLabel hint = MatchWatchView.dressKeysHint(new VisLabel(), "ticker.ink.soft");
                    hint.setText(words.getProperty("uxd9a_keys_hint"));
                    controls.add(hint).colspan(4).growX();
                    VisTable column = new VisTable();
                    VisLabel note = MatchWatchView.dressEngineNote(new VisLabel(), "ticker.ink.soft");
                    note.setText(words.getProperty("watch_engine_note"));
                    column.add(note).center().row();
                    column.add(controls).width(columnW);
                    stage.addActor(column);
                    settle(stage, column);
                    String where = (int) size[0] + "x" + (int) size[1] + " " + bundle;
                    float[] c = bounds(controls);
                    for (VisTextButton b : new VisTextButton[] { replay, next }) {
                        float[] r = bounds(b);
                        assertTrue(r[0] >= c[0] - EPS && r[2] <= c[2] + EPS, where + ": button past the column");
                        float text = b.getLabel().getPrefWidth();
                        assertTrue(text <= b.getWidth() + EPS, where + ": '" + b.getText() + "' cut, " + text + " > "
                                + b.getWidth());
                    }
                    float[] r = bounds(replay);
                    float[] n = bounds(next);
                    assertTrue(r[2] <= n[0] + EPS, where + ": replay over next");
                    float[] h = bounds(hint);
                    assertTrue(h[0] >= c[0] - EPS && h[2] <= c[2] + EPS, where + ": keys line past the column");
                    assertTrue(hint.getPrefHeight() < 4 * hint.getStyle().font.getLineHeight(), where
                            + ": keys line more than three lines");
                    assertTrue(note.getPrefWidth() <= UiTheme.size("ticker.w"), where + ": engine note too wide");
                    assertTrue(note.getListeners().size > 0, "the engine note carries its why");
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    /** The men's count, with the half-time talk under it, stays inside the window over the pitch; long lists scroll. */
    @Test
    void theMensCountStaysInTheWindowOverThePitch() {
        PlayerMatchStats men = PlayerMatchStats.fromEvents(everyManShot());
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                VisTable panel = new VisTable();
                panel.pad(UiTheme.space("md"));
                WatchMenTable table = new WatchMenTable(men, "Preston North End Football and Athletic Club",
                        "Wolverhampton Wanderers Football Club", ref -> "Ross-" + ref, "ticker.ink", "ticker.ink.soft");
                table.pack();
                VisScrollPane pane = new VisScrollPane(table);
                pane.setScrollingDisabled(true, false);
                float worldH = stage.getHeight();
                float paneH = MatchWatchView.menPaneHeight(worldH, table.getPrefHeight(), true);
                panel.add(pane).width(table.getPrefWidth() + UiTheme.space("md")).height(paneH).row();
                panel.add(new VisTextButton(LanguageModLoader.getValue("watch_men_sides"))).growX().row();
                // the half-time talk: three rows of buttons and a note (as tall as MatchWatchView.teamTalks)
                for (int i = 0; i < 4; i++) {
                    panel.add(new VisTextButton(LanguageModLoader.getValue("watch_talk_none"))).growX().row();
                }
                panel.add(new VisTextButton(LanguageModLoader.getValue("watch_second_half"))).growX();
                stage.addActor(panel);
                settle(stage, panel);
                panel.setPosition(MatchWatchView.scoreboardX(stage.getWidth(), panel.getWidth()),
                        worldH / 2f - panel.getHeight() / 2f);
                String where = (int) size[0] + "x" + (int) size[1];
                assertTrue(table.getPrefHeight() > paneH, where + ": 22 men scroll rather than overflow");
                assertTrue(panel.getHeight() <= worldH + EPS, where + ": panel " + panel.getHeight() + " > " + worldH);
                assertTrue(panel.getWidth() <= MatchWatchView.pitchWidth(stage.getWidth()) + EPS,
                        where + ": panel wider than the pitch");
                List<Label> rows = new ArrayList<>();
                collect(table, rows, WatchMenTable.ROW_NAME);
                assertEquals(22, rows.size(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void onlyTheMenWithACountAreListed() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(10, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        log.add(20, MatchEventType.SAVE, 1, MatchEvent.ref(1, 0), MatchEvent.ref(0, 9), 0, 0, 0);
        log.add(30, MatchEventType.FOUL, 1, MatchEvent.ref(1, 4), MatchEvent.ref(0, 9), 0, 0,
                MatchEvent.appeal(1, 1, false, -1, true, 1)); // given
        PlayerMatchStats men = PlayerMatchStats.fromEvents(log);
        List<PlayerMatchStats.Count> columns = WatchMenTable.columns(men);
        assertEquals(List.of(9), WatchMenTable.listed(men, true, columns));
        assertEquals(List.of(0, 4), WatchMenTable.listed(men, false, columns));
        assertEquals("1", WatchMenTable.cell(men, false, 0, PlayerMatchStats.Count.SAVES));
        assertTrue(WatchMenTable.legend(columns).contains(LanguageModLoader.getValue("men_col_shots")));
        WatchMenTable empty = new WatchMenTable(PlayerMatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0)), "A",
                "B", ref -> "X", "ticker.ink", "ticker.ink.soft");
        assertNotNull(empty.findActor(WatchMenTable.NONE_NAME), "an empty count says so");
    }

    @Test
    void theMensListLeavesRoomForTheTalk() {
        assertEquals(100f, MatchWatchView.menPaneHeight(720, 100, true), 0f, "short lists keep their height");
        assertEquals(720 * 0.32f, MatchWatchView.menPaneHeight(720, 900, true), 0.01f);
        assertEquals(360f, MatchWatchView.menPaneHeight(720, 900, false), 0.01f);
        assertEquals(0f, MatchWatchView.menPaneHeight(0, 900, false), 0f);
    }

    /** a shot by each of the 22 men */
    private static MatchEventLog everyManShot() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        long t = 1;
        for (int side = 0; side < 2; side++) {
            for (int slot = 0; slot < 11; slot++) {
                log.add(t++, MatchEventType.SHOT, side, MatchEvent.ref(side, slot), -1, 0, 0, 0);
            }
        }
        return log;
    }

    private static Properties bundle(String locale) throws IOException {
        Properties p = new Properties();
        String path = "mods/language/BaseBundle_" + locale + ".properties";
        try (InputStream in = WatchQolLayoutTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport vp = (ScreenViewport) stage.getViewport();
        vp.setUnitsPerPixel(1f / size[2]);
        vp.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static void settle(Stage stage, VisTable root) {
        for (int i = 0; i < 4; i++) {
            root.pack();
            validate(stage.getRoot());
        }
    }

    private static void collect(Actor a, List<Label> out, String name) {
        if (a instanceof Label && name.equals(a.getName())) {
            out.add((Label) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out, name);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }
}
