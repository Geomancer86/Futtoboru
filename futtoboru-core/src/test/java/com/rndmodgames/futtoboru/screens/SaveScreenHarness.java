package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3b (D46): the shared set-up of the headless screen tests on the v0.6.1 autumn save (Preston, 18 October 1888):
 * the real {@link MainGameScreen} built with a no-op GL at 1280x720, a frame, the menu opening a screen,
 * presses as the player makes them, and the two checks every screen test makes (no {@code Log.error}; nothing visible
 * past the window's side, no scroll pane scrolling sideways).
 */
abstract class SaveScreenHarness {

    static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    static final float EPS = 1f;
    /** the window sizes every screen is built at (the game shell itself needs 1280 wide: 960x540 overflows its own menu column) */
    static final int[][] SIZES = { { 1280, 720 } };

    static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static String saveText;

    private static final List<String> errors = new ArrayList<>();
    private static final Log.ErrorListener errorListener = (category, tag, message, error) -> {
        synchronized (errors) {
            errors.add(category + " " + (tag == null ? "" : tag + " ") + message
                    + (error == null ? "" : " (" + error + ")"));
        }
    };

    SaveGame game;
    MainGameScreen screen;

    @BeforeAll
    static void setUpHarness() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        headless = new HarnessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        headless.testThreadOwnsFrames();
        try (InputStream raw = SaveScreenHarness.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                saveText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(SIZES[0][0], SIZES[0][1]);
        Log.addErrorListener(errorListener);
        // FIX-SAVE-HANG-a: the screens never read (or write) the player's Documents saves: the menu's Continue row
        // and the load list are the same on every machine
        harnessFolder = java.nio.file.Files.createTempDirectory("futtoboru-screens").toFile();
        com.rndmodgames.futtoboru.system.SaveLoadSystem.setGameFolder(harnessFolder);
    }

    private static HarnessApplication headless;

    /**
     * FIX-HOME65-TABLE: the headless application whose posted runnables (libGDX timer tasks: Home's letter opening
     * the Inbox, the Continue's day) run on the test thread, at each frame the harness draws, as the game runs them on
     * its render thread. On the application's own loop thread they built widgets while the test thread built others:
     * scene2d's shared pools and the fonts' glyph layouts were corrupted (an exception killed that thread, and later
     * classes in the same JVM failed in {@code Table.obtainCell}).
     */
    static final class HarnessApplication extends BaseTest.Headless {
        /** set once create() is over (its own posted runnable ran on the loop thread) */
        volatile boolean onTestThread;
        private final LoopGate gate;

        HarnessApplication(Futtoboru listener, HeadlessApplicationConfiguration config) {
            this(new LoopGate(listener), config);
        }

        private HarnessApplication(LoopGate gate, HeadlessApplicationConfiguration config) {
            super(gate, config);
            this.gate = gate;
        }

        /** from now on the test thread draws every frame and runs every posted runnable; the loop only idles */
        void testThreadOwnsFrames() {
            onTestThread = true;
            gate.loopRenders = false;
        }

        @Override
        public boolean executeRunnables() {
            if (onTestThread && Thread.currentThread() == mainLoopThread) {
                return false; // the test thread runs them (drain)
            }
            return super.executeRunnables();
        }

        /** runs the runnables posted so far, on the calling (test) thread */
        void drain() {
            super.executeRunnables();
        }
    }

    /**
     * FIX-1211a (LoadingScreenTests flake): the application listener as the loop thread sees it. Once the test thread
     * owns the frames the loop no longer renders the game: it drew a held loading view on its own (the frames are
     * serialised by the held lock, so the loop's frame could be the one that finished the New Career build), and it
     * released the held view ({@code isScreenHeld} false) a moment before its {@code then} set the New Career screen,
     * so the test thread, seeing the view gone, read the screen while it was still null ("New Career opens: null").
     * Every frame of a harness test is now drawn on the test thread, in order, as the game draws them on its one render
     * thread.
     */
    static final class LoopGate implements com.badlogic.gdx.ApplicationListener {
        private final Futtoboru game;
        volatile boolean loopRenders = true;

        LoopGate(Futtoboru game) {
            this.game = game;
        }

        @Override
        public void create() {
            game.create();
        }

        @Override
        public void resize(int width, int height) {
            game.resize(width, height);
        }

        @Override
        public void render() {
            if (loopRenders) {
                game.render();
            }
        }

        @Override
        public void pause() {
            game.pause();
        }

        @Override
        public void resume() {
            game.resume();
        }

        @Override
        public void dispose() {
            game.dispose();
        }
    }

    /** the posted runnables (timer tasks) due now run on the test thread */
    static void drainRunnables() {
        if (headless != null) {
            headless.drain();
        }
    }

    /** the game folder of the screen tests (a temporary folder) */
    static java.io.File harnessFolder;

    @AfterAll
    static void tearDownHarness() {
        com.rndmodgames.futtoboru.system.SaveLoadSystem.setGameFolder(null);
        Log.removeErrorListener(errorListener);
        MatchEngines.reset();
        GameOptions.reset();
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @BeforeEach
    void loadTheSave() {
        MatchEngines.select(MatchEngine.INSTANT);
        GameOptions.reset();
        LoadResult result = SaveCodec.decode(saveText);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        synchronized (errors) {
            errors.clear();
        }
    }

    @AfterEach
    void closeTheScreen() {
        UiDialogs.closeOpen();
        if (screen != null) {
            awaitIdle(); // FIX-HOME65-TABLE: a pressed Continue finishes before the screen (and its worker) goes
            screen.dispose();
            screen = null;
        }
        MatchEngines.reset();
        GameOptions.reset();
    }

    /**
     * FIX-HOME65-TABLE: draws frames until the top bar's Continue (its timer task, the worker, the day's end) is over,
     * so no day runs on into the next test of the same JVM. False on a timeout.
     */
    boolean awaitIdle() {
        if (screen == null || screen.menuManager == null || screen.menuManager.getTopMenu() == null) {
            return true;
        }
        com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable top = screen.menuManager.getTopMenu();
        long until = System.currentTimeMillis() + 60_000;
        while (top.isBusy() && System.currentTimeMillis() < until) {
            screen.render(1 / 30f);
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return !top.isBusy();
    }

    // ------------------------------------------------------------------------------------------------ driving

    /** the game screen built fresh at a window size */
    void openScreen(int width, int height) {
        if (screen != null) {
            screen.dispose();
        }
        graphics.set(width, height);
        screen = new MainGameScreen(application) {
            @Override
            public void render(float delta) {
                drainRunnables(); // FIX-HOME65-TABLE: timer tasks run on this thread, before the frame
                super.render(delta);
            }
        };
        screen.resize(width, height);
        frame();
    }

    /** the menu opens a screen, frames are drawn */
    void open(GameScreenId id) {
        screen.menuManager.openMenuEntry(id);
        frame();
        assertEquals(id, current(), "the screen opened");
    }

    void frame() {
        screen.render(1 / 60f);
        screen.render(1 / 60f);
    }

    static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    static FuttoboruGameEngine engine() {
        return application.getGameEngine();
    }

    Stage stage() {
        return screen.stage();
    }

    @SuppressWarnings("unchecked")
    <T extends Actor> T find(String name) {
        return (T) stage().getRoot().findActor(name);
    }

    /** a press as the player makes it: a disabled button does nothing */
    static void press(Actor button) {
        assertNotNull(button, "the button");
        if (button instanceof Button && ((Button) button).isDisabled()) {
            fail("pressed a disabled button: " + describe(button));
        }
        button.fire(new ChangeEvent());
    }

    /** press, then draw (a full second of stage time: a closing dialog's fade is over and it is gone) */
    void pressAndFrame(Actor button) {
        boolean inDialog = inWindow(button);
        press(button);
        if (inDialog) { // a dialog's answer: the game closes it with the click, a fired change does not
            UiDialogs.closeOpen();
        }
        screen.render(1f);
        frame();
    }

    /** the visible text button whose label is the bundle text of {@code key} (the last one drawn, a dialog's), or null */
    TextButton button(String key) {
        List<TextButton> all = buttons(LanguageModLoader.getValue(key));
        return all.isEmpty() ? null : all.get(all.size() - 1);
    }

    /** every visible text button whose label is exactly {@code text} */
    List<TextButton> buttons(String text) {
        List<TextButton> out = new ArrayList<>();
        for (TextButton b : visible(stage().getRoot(), TextButton.class)) {
            if (text.contentEquals(b.getText())) {
                out.add(b);
            }
        }
        return out;
    }

    /** the first visible text button whose label starts with {@code prefix}, or null */
    TextButton buttonStarting(String prefix) {
        for (TextButton b : visible(stage().getRoot(), TextButton.class)) {
            if (b.getText().toString().startsWith(prefix)) {
                return b;
            }
        }
        return null;
    }

    /** the question on the stage is answered yes (its button's bundle key) */
    void answerYes(String yesKey) {
        TextButton yes = button(yesKey);
        assertNotNull(yes, "the question has its '" + LanguageModLoader.getValue(yesKey) + "' button: "
                + text(stage().getRoot()));
        pressAndFrame(yes);
    }

    boolean dialogOpen() {
        return UiDialogs.isOpenOn(stage());
    }

    // ------------------------------------------------------------------------------------------------ checks

    static void noErrors(String where) {
        synchronized (errors) {
            if (!errors.isEmpty()) {
                List<String> copy = new ArrayList<>(errors);
                errors.clear();
                fail(where + ": " + copy.size() + " Log.error(s):\n  " + String.join("\n  ", copy));
            }
        }
    }

    /** nothing visible past the window's left or right edge, and no scroll pane scrolls sideways */
    void assertFits(String where) {
        Stage stage = stage();
        float width = stage.getWidth();
        List<String> findings = new ArrayList<>();
        for (Actor a : visible(stage.getRoot(), Actor.class)) {
            if (a instanceof ScrollPane && ((ScrollPane) a).getMaxX() > EPS
                    && !ScreenSweepTest.SIDEWAYS_BY_DESIGN.containsKey(
                            ((ScrollPane) a).getActor().getClass().getSimpleName())) {
                findings.add("scrolls sideways by " + Math.round(((ScrollPane) a).getMaxX()) + ": "
                        + ((ScrollPane) a).getActor().getClass().getSimpleName());
            }
            if (a.getWidth() <= 0 || a.getHeight() <= 0 || insideScroll(a)) {
                continue;
            }
            float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
            float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
            if (left < -EPS || right > width + EPS) {
                findings.add(describe(a) + " spans " + Math.round(left) + ".." + Math.round(right) + " of "
                        + Math.round(width));
            }
        }
        findings.addAll(clippedByPanes(stage.getRoot()));
        if (!findings.isEmpty()) {
            fail(where + ": wider than the window:\n  " + String.join("\n  ", findings));
        }
    }

    /**
     * FIX-FITPANE (D31): what a pane that never scrolls sideways clips. The game's content panel is a fit pane
     * ({@code UiScale.newFitPane}: both directions off) and a screen's own list pane scrolls only down; either gives its
     * content exactly its own width, so a screen whose minimum width is larger runs past the pane's right edge and is
     * cut off, not past the window (the check above never saw it: it skips everything inside a pane). One finding a
     * pane: its content's minimum width against the pane's, and the actor reaching furthest past its edge. A pane that
     * does scroll sideways is the check above's (and {@code SIDEWAYS_BY_DESIGN}'s) business: what lies inside one is
     * left alone.
     */
    static List<String> clippedByPanes(Actor root) {
        List<String> findings = new ArrayList<>();
        for (ScrollPane pane : visible(root, ScrollPane.class)) {
            if (!pane.isScrollingDisabledX() || pane.getWidth() <= 0 || pane.getActor() == null
                    || !pane.getActor().isVisible()) {
                continue;
            }
            float left = pane.localToStageCoordinates(new Vector2(0, 0)).x;
            float inset = pane.getStyle() != null && pane.getStyle().background != null
                    ? pane.getStyle().background.getLeftWidth() : 0f;
            float area = pane.getScrollWidth() > 0 ? pane.getScrollWidth() : pane.getWidth();
            float clipLeft = left + inset;
            float clipRight = clipLeft + area;
            Actor worst = null;
            float worstOver = EPS;
            for (Actor a : visible(pane.getActor(), Actor.class)) {
                if (a.getWidth() <= 0 || a.getHeight() <= 0 || nearestPane(a) != pane) {
                    continue;
                }
                float l = a.localToStageCoordinates(new Vector2(0, 0)).x;
                float r = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
                float over = Math.max(r - clipRight, clipLeft - l);
                if (over > worstOver) {
                    worstOver = over;
                    worst = a;
                }
            }
            float minWidth = pane.getActor() instanceof Layout ? ((Layout) pane.getActor()).getMinWidth() : 0f;
            if (worst != null || minWidth > area + EPS) {
                findings.add((pane.isScrollingDisabledY() ? "fit pane" : "list pane") + " clips "
                        + pane.getActor().getClass().getSimpleName() + ": wants at least " + Math.round(minWidth)
                        + " of " + Math.round(area)
                        + (worst == null ? "" : "; " + describe(worst) + " runs " + Math.round(worstOver) + " past"
                                + " (in " + ancestry(worst, pane) + ")")
                        + "; widest: " + widestMin(pane.getActor()));
            }
        }
        return findings;
    }

    /** the chain of children with the largest minimum width below {@code actor}: where a too-wide screen's width comes from */
    static String widestMin(Actor actor) {
        StringBuilder sb = new StringBuilder();
        Actor at = actor;
        for (int depth = 0; depth < 14 && at instanceof Group && !(at instanceof ScrollPane); depth++) {
            Actor widest = null;
            float most = -1f;
            for (Actor child : ((Group) at).getChildren()) {
                float w = child instanceof Layout ? ((Layout) child).getMinWidth() : child.getWidth();
                if (child.isVisible() && w > most) {
                    most = w;
                    widest = child;
                }
            }
            if (widest == null) {
                break;
            }
            at = widest;
            String what = describe(at);
            sb.append(depth > 0 ? " > " : "").append(what.length() > 60 ? what.substring(0, 60) + "...'" : what)
                    .append(' ').append(Math.round(most));
        }
        return sb.toString();
    }

    /** up to four parents of {@code a} below {@code pane}, nearest first, each with its width */
    private static String ancestry(Actor a, ScrollPane pane) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Group p = a.getParent(); p != null && p != pane && n < 4; p = p.getParent(), n++) {
            sb.append(n > 0 ? " < " : "").append(describe(p)).append(' ').append(Math.round(p.getWidth()));
        }
        return sb.toString();
    }

    /** the nearest scroll pane above {@code a}, or null */
    private static ScrollPane nearestPane(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                return (ScrollPane) p;
            }
        }
        return null;
    }

    /** the common end of a screen check: fits, no error, every enabled button listens */
    void assertSound(String where) {
        assertFits(where);
        assertButtonsListen(where);
        noErrors(where);
    }

    /** every visible, enabled push button has a listener of the game's */
    void assertButtonsListen(String where) {
        for (Button b : visible(stage().getRoot(), Button.class)) {
            // a VisCheckBox is a TextButton, not a CheckBox: it ticks by itself (as ScreenSweepTest skips it)
            if (b.isDisabled() || b instanceof CheckBox || b instanceof com.kotcrab.vis.ui.widget.VisCheckBox
                    || inWindow(b)) {
                continue;
            }
            boolean listens = false;
            for (EventListener l : b.getListeners()) {
                listens |= l instanceof ChangeListener;
            }
            if (!listens && !hasGameClickListener(b)) {
                fail(where + ": a button with no listener: " + describe(b));
            }
        }
    }

    private static boolean inWindow(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof com.badlogic.gdx.scenes.scene2d.ui.Window) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasGameClickListener(Button b) {
        for (EventListener l : b.getListeners()) {
            String name = l.getClass().getName();
            if (!name.startsWith("com.kotcrab") && !name.startsWith("com.badlogic")) {
                return true;
            }
        }
        return false;
    }

    static boolean insideScroll(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                return true;
            }
        }
        return false;
    }

    static String describe(Actor a) {
        if (a instanceof TextButton) {
            return "button '" + ((TextButton) a).getText() + "'";
        }
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " #" + a.getName() : "");
    }

    /** the visible labels and button labels, one a line */
    static String text(Actor root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : visible(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        for (TextButton b : visible(root, TextButton.class)) {
            sb.append('[').append(b.getText()).append("]\n");
        }
        return sb.toString();
    }

    /** the visible actors of a type (a hidden parent hides its children) */
    static <T> List<T> visible(Actor root, Class<T> type) {
        List<T> out = new ArrayList<>();
        visible(root, type, out);
        return out;
    }

    private static <T> void visible(Actor a, Class<T> type, List<T> out) {
        if (!a.isVisible()) {
            return;
        }
        if (type.isInstance(a)) {
            out.add(type.cast(a));
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                visible(c, type, out);
            }
        }
    }
}
