package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.dialogs.SaveGameDialog;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UX-SWEEP (D46): a headless walker over every player-facing screen on the v0.6.1 save (the in-game screens of
 * {@link ScreenSweepTest#targets}, the inbox tabs, the settings tabs, the main menu, the New Career steps, the Load and
 * Save dialogs) at 1280x720, 1920x1080 and 2560x1440 (UI scale Auto, a 100% monitor). On each it checks what a
 * playtester would see first:
 * <ol>
 * <li>no visible actor outside the window (a scroll pane's content is its own business), no label clipped by its box;</li>
 * <li>no two visible texts overlap (within one layer: a dialog over a screen is not an overlap);</li>
 * <li>every visible button has a size and a listener of the game's (or is disabled with a tooltip);</li>
 * <li>a scroll pane whose content is taller than itself scrolls.</li>
 * </ol>
 * Every finding is listed in one failure. A finding that is right by design goes into {@link #BY_DESIGN} with its
 * reason. ScreenSweepTest keeps the sideways, wiring and raw-key checks at its own sizes.
 */
@Tag("slow")
class UxWalkerTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final float EPS = 1f;
    /** texts overlapping by less than this (px, both ways) are glyph bearings, not a collision */
    private static final float OVERLAP = 2f;
    private static final int[][] SIZES = { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } };

    /** findings right by design, by a pattern the finding contains, each with its reason */
    static final Map<String, String> BY_DESIGN = Map.of(
            "ellipsised label [A-Za-z]+ \".*\" in VisTable VisTable VisTable MainGameMenuTable needs",
            "PT1-03: the top bar's club name ends in \"...\" at 1280 logical width (whole at 1920)",
            "ellipsised label [A-Za-z]+ \".*\" in VisTable VisTable MainGameMenuTable VisTable needs",
            "PT-FIX-SQUASH: the top bar's balance and next fixture give way first at 1280 logical width",
            "ellipsised label LinkLabel \".*\" in VisTable PlayersListTable AutoFocusScrollPane SquadScreenTable needs",
            "QOL2-U2: a long name in the squad list ends in \"...\" so the vs button keeps its column; the link opens the man",
            "ellipsised label LinkLabel \".*\" in VisTable VisTable AutoFocusScrollPane RetainedListScreenTable needs",
            "QOL2-U2: a long name in the retained list ends in \"...\" when UiFit shrinks the column; the link opens the man",
            "ellipsised label WrapLabel \".*\" in VisTable#cand-trainer ",
            "FIX-UXWALK: the trainer's word gives way to his stars in a narrow candidates column; whole on hover");

    @TempDir
    static Path folder;

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static int labelsChecked;
    private static int buttonsChecked;
    private static int panesChecked;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        String text;
        try (InputStream raw = UxWalkerTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();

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
        SaveLoadSystem.setGameFolder(folder.toFile());
        File f = SaveLoadSystem.saveFileFor("autumn");
        SaveLoadSystem.writeSaveFile(f, text);
    }

    @AfterAll
    static void tearDown() {
        SaveLoadSystem.setGameFolder(null);
        UiDialogs.closeOpen();
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void everyScreenFitsReadsAndWorksAtThreeSizes() {
        List<String> findings = new ArrayList<>();
        Set<String> walked = new LinkedHashSet<>();
        for (int[] size : SIZES) {
            graphics.set(size[0], size[1]);
            String config = size[0] + "x" + size[1];
            walkGame(config, size, findings, walked);
            walkSettings(config, size, findings, walked);
            walkMenu(config, size, findings, walked);
            walkNewCareer(config, size, findings, walked);
        }
        findings.removeIf(f -> BY_DESIGN.keySet().stream().anyMatch(p -> Pattern.compile(p).matcher(f).find()));
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s) on " + walked.size() + " views:\n  " + String.join("\n  ", findings));
        }
        assertTrue(labelsChecked > 5000 && buttonsChecked > 500 && panesChecked > 50, "the walk looked at too little: "
                + labelsChecked + " labels, " + buttonsChecked + " buttons, " + panesChecked + " scroll panes");
    }

    /** the checks catch each kind of problem and pass a clean stage */
    @Test
    void checksCatchEachKindOfProblem() {
        graphics.set(400, 300);
        Stage stage = new Stage(new com.badlogic.gdx.utils.viewport.ScreenViewport(),
                new com.badlogic.gdx.graphics.g2d.SpriteBatch());
        stage.getViewport().update(400, 300, true);
        com.kotcrab.vis.ui.widget.VisTable root = new com.kotcrab.vis.ui.widget.VisTable();
        root.setFillParent(true);
        stage.addActor(root);
        com.kotcrab.vis.ui.widget.VisTextButton wired = new com.kotcrab.vis.ui.widget.VisTextButton("Wired");
        wired.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                // the game's
            }
        });
        root.add(wired).row();
        root.add(new Label("A label", VisUI.getSkin())).row();
        settle(stage);
        List<String> findings = new ArrayList<>();
        check(stage, "good", findings);
        assertTrue(findings.isEmpty(), findings.toString());

        Label clipped = new Label("A very long label that cannot fit", VisUI.getSkin());
        root.add(clipped).width(40).row();
        Label a = new Label("Over", VisUI.getSkin());
        Label b = new Label("Lap", VisUI.getSkin());
        a.setBounds(10, 10, 60, 20);
        b.setBounds(20, 10, 60, 20);
        stage.addActor(a);
        stage.addActor(b);
        Label out = new Label("Gone", VisUI.getSkin());
        out.setBounds(390, 100, 60, 20);
        stage.addActor(out);
        com.kotcrab.vis.ui.widget.VisTextButton dead = new com.kotcrab.vis.ui.widget.VisTextButton("Dead");
        root.add(dead).row();
        com.badlogic.gdx.scenes.scene2d.ui.Widget fixed = new com.badlogic.gdx.scenes.scene2d.ui.Widget() {
            @Override
            public float getPrefWidth() {
                return 120f;
            }
        };
        root.add(fixed).width(30).row();
        com.kotcrab.vis.ui.widget.VisTable spill = new com.kotcrab.vis.ui.widget.VisTable();
        spill.setName("spill");
        spill.add().width(200);
        root.add(spill).width(50).row();
        com.kotcrab.vis.ui.widget.VisTable tall = new com.kotcrab.vis.ui.widget.VisTable();
        tall.add(new Label("tall", VisUI.getSkin())).height(500);
        ScrollPane stuck = new ScrollPane(tall);
        stuck.setScrollingDisabled(true, true);
        stuck.setBounds(200, 10, 100, 50);
        stage.addActor(stuck);
        settle(stage);
        check(stage, "bad", findings);
        String all = String.join("\n", findings);
        assertTrue(all.contains("(1) clipped label Label \"A very long"), all);
        assertTrue(all.contains("(2) overlap \"Over\" / \"Lap\""), all);
        assertTrue(all.contains("(1) outside the window") && all.contains("\"Gone\""), all);
        assertTrue(all.contains("(3) button does nothing: VisTextButton \"Dead\""), all);
        assertTrue(all.contains("(4) does not scroll"), all);
        assertTrue(all.contains("(1) content wider than its cell"), all);
        assertTrue(all.contains("(1) content wider than its cell: VisTable #spill"), all);
        stage.dispose();
    }

    // ------------------------------------------------------------------ the walk

    private static void walkGame(String config, int[] size, List<String> findings, Set<String> walked) {
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(size[0], size[1]);
            if (screen.isStale()) {
                screen.dispose();
                screen = new MainGameScreen(application);
                screen.resize(size[0], size[1]);
            }
            screen.render(1 / 60f);
            for (ScreenSweepTest.Target target : ScreenSweepTest.targets(game)) {
                String where = config + " " + target.name();
                walked.add(target.name());
                try {
                    target.open().accept(screen.menuManager);
                    screen.render(1 / 60f);
                    screen.render(1 / 60f);
                } catch (RuntimeException | AssertionError e) {
                    findings.add(where + ": could not open: " + e);
                    continue;
                } finally {
                    game.getAllMessages()
                            .removeIf(m -> m != null && m.getId() == null && "CUP_DRAW".equals(m.getMessageType()));
                }
                check(screen.stage(), where, findings);
                if (target.expected() == GameScreenId.INBOX && target.name().startsWith("menu")) {
                    walkInboxTabs(screen, where, findings, walked);
                }
            }
            // the in-game Load and Save dialogs over Home
            screen.menuManager.openMenuEntry(GameScreenId.HOME);
            screen.render(1 / 60f);
            walkDialog(screen, new LoadGameDialog(application), config + " load dialog", findings, walked);
            walkDialog(screen, new SaveGameDialog(application.getSession(), null), config + " save dialog", findings,
                    walked);
        } finally {
            UiDialogs.closeOpen();
            screen.dispose();
        }
    }

    private static void walkInboxTabs(MainGameScreen screen, String where, List<String> findings, Set<String> walked) {
        for (InboxData.Tab tab : InboxData.Tab.values()) {
            String text = LanguageModLoader.getValue(tab.key);
            Button button = buttonWithText(screen.stage().getRoot(), text);
            if (button == null) {
                findings.add(where + ": no inbox tab \"" + text + "\"");
                continue;
            }
            button.fire(new ChangeEvent());
            screen.render(1 / 60f);
            screen.render(1 / 60f);
            walked.add("inbox tab " + tab);
            check(screen.stage(), where + " tab " + tab, findings);
        }
        // DEL-01c: the secretary's-desk overview beside the tabs, then back to the tray
        Actor desk = screen.stage().getRoot().findActor("inbox-desk");
        if (!(desk instanceof Button)) {
            findings.add(where + ": no inbox desk view");
            return;
        }
        desk.fire(new ChangeEvent());
        screen.render(1 / 60f);
        screen.render(1 / 60f);
        walked.add("inbox desk");
        check(screen.stage(), where + " desk", findings);
        Actor deskAgain = screen.stage().getRoot().findActor("inbox-desk");
        if (deskAgain != null) {
            deskAgain.fire(new ChangeEvent());
            screen.render(1 / 60f);
        }
    }

    private static void walkDialog(MainGameScreen screen, com.kotcrab.vis.ui.widget.VisDialog dialog, String where,
            List<String> findings, Set<String> walked) {
        walked.add(where.substring(where.indexOf(' ') + 1));
        try {
            dialog.show(screen.stage());
            screen.render(1f);
            screen.render(1 / 60f);
            check(screen.stage(), where, findings);
        } catch (RuntimeException e) {
            findings.add(where + ": could not open: " + e);
        } finally {
            dialog.remove();
            UiDialogs.closeOpen();
        }
    }

    private static void walkSettings(String config, int[] size, List<String> findings, Set<String> walked) {
        SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
        try {
            settings.resize(size[0], size[1]);
            for (int tab = 0; tab < settings.tabCount(); tab++) {
                String where = config + " settings tab " + tab;
                walked.add("settings tab " + tab);
                settings.showTabNow(tab);
                settings.resize(size[0], size[1]);
                settings.render(1 / 60f);
                settings.render(1 / 60f);
                check(settings.stage(), where, findings);
            }
        } finally {
            settings.dispose();
        }
    }

    private static void walkMenu(String config, int[] size, List<String> findings, Set<String> walked) {
        MenuScreen menu = new MenuScreen(application);
        try {
            menu.show();
            menu.resize(size[0], size[1]);
            menu.render(1 / 60f);
            menu.render(1 / 60f);
            walked.add("main menu");
            check(stageOf(menu), config + " main menu", findings);
        } finally {
            menu.dispose();
        }
    }

    private static void walkNewCareer(String config, int[] size, List<String> findings, Set<String> walked) {
        NewCareerScreen career = new NewCareerScreen(application);
        try {
            career.resize(size[0], size[1]);
            for (int step = 0; step < NewCareerScreen.STEPS; step++) {
                career.buildStepNow(step, step == NewCareerScreen.MANAGER);
                career.resize(size[0], size[1]);
                settle(career.stage());
                walked.add("new career step " + step);
                check(career.stage(), config + " new career step " + step, findings);
            }
        } finally {
            career.dispose();
        }
    }

    private static Stage stageOf(Object screen) {
        try {
            Field f = screen.getClass().getDeclaredField("stage");
            f.setAccessible(true);
            return (Stage) f.get(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 6; i++) {
            stage.act(0f);
            validate(stage.getRoot());
        }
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

    private static Button buttonWithText(Actor root, String text) {
        List<Actor> all = new ArrayList<>();
        collectVisible(root, all);
        for (Actor a : all) {
            if (a instanceof Label && text.contentEquals(((Label) a).getText())) {
                for (Group p = a.getParent(); p != null; p = p.getParent()) {
                    if (p instanceof Button) {
                        return (Button) p;
                    }
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the checks

    /** a widget that draws at its own size and does not clip or shrink (a text, field, list or picture does) */
    private static boolean drawnAtSize(Actor actor) {
        return actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Widget && !(actor instanceof Label)
                && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField)
                && !(actor instanceof com.kotcrab.vis.ui.widget.VisTextField)
                && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Image)
                && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.SelectBox)
                && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.List);
    }

    /** a visible text's ink in stage coordinates, its layer (the window it sits in, or the stage) */
    private record Ink(Label label, Rectangle rect, Actor layer) {
    }

    static void check(Stage stage, String where, List<String> findings) {
        float w = stage.getWidth();
        float h = stage.getHeight();
        List<Actor> visible = new ArrayList<>();
        collectVisible(stage.getRoot(), visible);
        Set<String> seen = new LinkedHashSet<>();
        List<Ink> inks = new ArrayList<>();
        for (Actor actor : visible) {
            ScrollPane pane = scrollAbove(actor);
            // (1) outside the window
            if (pane == null && outside(actor, w, h) && !parentOutside(actor, w, h)) {
                Rectangle r = rect(actor);
                add(findings, seen, where + ": (1) outside the window (" + Math.round(r.x) + "," + Math.round(r.y)
                        + " " + Math.round(r.width) + "x" + Math.round(r.height) + " of " + Math.round(w) + "x"
                        + Math.round(h) + "): " + describe(actor));
            } else if (pane != null && !scrollsSideways(actor) && outsideX(actor, w) && !parentOutsideX(actor, w)) {
                // a pane that scrolls only up and down still shows its content's full width
                Rectangle r = rect(actor);
                add(findings, seen, where + ": (1) past the window's side (" + Math.round(r.x) + ".."
                        + Math.round(r.x + r.width) + " of " + Math.round(w) + "): " + describe(actor));
            }
            // (1) FIX-UXWALK: a widget drawn at its own size (a star rating) squeezed below it, or pushed out past the
            // right edge of the table it sits in (a cell squeezed under its content lays the content out past the cell)
            // FIX-SPILL: a nested table too (a card, a block), whose content's minimum is wider than the cell it got
            if ((drawnAtSize(actor) || actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Table)
                    && actor.getParent() instanceof com.badlogic.gdx.scenes.scene2d.ui.Table && actor.getWidth() > 0) {
                float min = ((Layout) actor).getMinWidth();
                float right = actor.getX() + actor.getWidth();
                if (min > actor.getWidth() + EPS || right > actor.getParent().getWidth() + EPS) {
                    add(findings, seen, where + ": (1) content wider than its cell: " + describe(actor)
                            + (min > actor.getWidth() + EPS
                                    ? " needs " + Math.round(min) + " of " + Math.round(actor.getWidth())
                                    : " reaches " + Math.round(right) + " of " + Math.round(actor.getParent().getWidth())));
                }
            }
            if (actor instanceof Label) {
                Label label = (Label) actor;
                if (label.getText().toString().isBlank() || label.getWidth() <= 0) {
                    continue;
                }
                labelsChecked++;
                if (!label.getWrap() && label.getPrefWidth() > label.getWidth() + EPS) {
                    add(findings, seen, where + ": (1) " + (ellipsis(label) ? "ellipsised" : "clipped") + " label "
                            + describe(label) + " needs " + Math.round(label.getPrefWidth()) + " of "
                            + Math.round(label.getWidth()));
                } else if (label.getWrap() && label.getPrefHeight() > label.getHeight() + EPS) {
                    add(findings, seen, where + ": (1) clipped label " + describe(label) + " (wrapped) needs height "
                            + Math.round(label.getPrefHeight()) + " of " + Math.round(label.getHeight()));
                }
                Rectangle ink = ink(label);
                if (pane != null) {
                    Rectangle view = rect(pane);
                    if (!ink.overlaps(view)) {
                        continue;
                    }
                    clip(ink, view);
                }
                inks.add(new Ink(label, ink, layerOf(label)));
            }
            // (3) buttons
            if (actor instanceof Button) {
                buttonsChecked++;
                Button button = (Button) actor;
                if (button.getWidth() <= 0 || button.getHeight() <= 0) {
                    add(findings, seen, where + ": (3) zero-sized button: " + describe(button));
                }
                // an untouchable button is a picture (a card's tick): the player cannot press it
                if (button.isTouchable() && !inWindow(button) && !hasGameListener(button) && !(button.isDisabled() && hasTooltip(button))) {
                    add(findings, seen, where + ": (3) button does nothing" + (button.isDisabled() ? " (disabled, no tooltip)" : "")
                            + ": " + describe(button));
                }
            }
            // (4) scroll panes
            if (actor instanceof ScrollPane && actor.getHeight() > 0) {
                panesChecked++;
                ScrollPane p = (ScrollPane) actor;
                // a pane that scrolls is fine whatever it holds; one that may not scroll must fit its content's
                // minimum (a nested pane below it scrolls instead, and a nested pane's minimum is nothing)
                if (p.isScrollingDisabledY() && p.getActor() instanceof Layout) {
                    float content = ((Layout) p.getActor()).getMinHeight();
                    if (content > p.getHeight() + EPS) {
                        add(findings, seen, where + ": (4) does not scroll: content " + Math.round(content) + " tall in "
                                + Math.round(p.getScrollHeight()) + ": " + describe(p.getActor()));
                    }
                }
            }
        }
        // (2) overlapping texts
        for (int i = 0; i < inks.size(); i++) {
            Ink a = inks.get(i);
            for (int j = i + 1; j < inks.size(); j++) {
                Ink b = inks.get(j);
                if (a.layer() != b.layer()) {
                    continue;
                }
                float dx = Math.min(a.rect().x + a.rect().width, b.rect().x + b.rect().width)
                        - Math.max(a.rect().x, b.rect().x);
                float dy = Math.min(a.rect().y + a.rect().height, b.rect().y + b.rect().height)
                        - Math.max(a.rect().y, b.rect().y);
                if (dx > OVERLAP && dy > OVERLAP) {
                    add(findings, seen, where + ": (2) overlap \"" + clip(a.label()) + "\" / \"" + clip(b.label())
                            + "\" by " + Math.round(dx) + "x" + Math.round(dy) + " in " + parents(a.label()));
                }
            }
        }
    }

    /** where the label's glyphs are drawn, after its alignment, in stage coordinates */
    private static Rectangle ink(Label label) {
        GlyphLayout layout = label.getGlyphLayout();
        float tw = Math.min(layout.width, label.getWidth());
        float th = Math.min(Math.max(layout.height, label.getStyle().font.getCapHeight()), label.getHeight());
        int align = label.getLabelAlign();
        int line = label.getLineAlign();
        float x;
        if ((line & Align.left) != 0 && (align & Align.left) != 0 || (line & Align.left) != 0 && !label.getWrap()) {
            x = 0;
        } else if ((line & Align.right) != 0) {
            x = label.getWidth() - tw;
        } else {
            x = (label.getWidth() - tw) / 2;
        }
        float y;
        if ((align & Align.top) != 0) {
            y = label.getHeight() - th;
        } else if ((align & Align.bottom) != 0) {
            y = 0;
        } else {
            y = (label.getHeight() - th) / 2;
        }
        Vector2 low = label.localToStageCoordinates(new Vector2(x, y));
        Vector2 high = label.localToStageCoordinates(new Vector2(x + tw, y + th));
        return new Rectangle(low.x, low.y, high.x - low.x, high.y - low.y);
    }

    private static void clip(Rectangle r, Rectangle view) {
        float x1 = Math.max(r.x, view.x);
        float y1 = Math.max(r.y, view.y);
        float x2 = Math.min(r.x + r.width, view.x + view.width);
        float y2 = Math.min(r.y + r.height, view.y + view.height);
        r.set(x1, y1, Math.max(0, x2 - x1), Math.max(0, y2 - y1));
    }

    private static Rectangle rect(Actor a) {
        Vector2 low = a.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = a.localToStageCoordinates(new Vector2(a.getWidth(), a.getHeight()));
        return new Rectangle(low.x, low.y, high.x - low.x, high.y - low.y);
    }

    private static boolean outside(Actor a, float w, float h) {
        if (a.getWidth() <= 0 || a.getHeight() <= 0) {
            return false;
        }
        Rectangle r = rect(a);
        return r.x < -EPS || r.y < -EPS || r.x + r.width > w + EPS || r.y + r.height > h + EPS;
    }

    private static boolean parentOutside(Actor a, float w, float h) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (outside(p, w, h)) {
                return true;
            }
        }
        return false;
    }

    private static boolean outsideX(Actor a, float w) {
        if (a.getWidth() <= 0 || a.getHeight() <= 0) {
            return false;
        }
        Rectangle r = rect(a);
        return r.x < -EPS || r.x + r.width > w + EPS;
    }

    private static boolean parentOutsideX(Actor a, float w) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (outsideX(p, w)) {
                return true;
            }
        }
        return false;
    }

    /** a scroll pane above that scrolls sideways (its content may be wider than the window) */
    private static boolean scrollsSideways(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane && !((ScrollPane) p).isScrollingDisabledX() && ((ScrollPane) p).getMaxX() > EPS) {
                return true;
            }
        }
        return false;
    }

    private static ScrollPane scrollAbove(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                return (ScrollPane) p;
            }
        }
        return null;
    }

    private static Actor layerOf(Actor a) {
        Actor layer = null;
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof Window) {
                layer = p;
            }
        }
        return layer;
    }

    private static boolean inWindow(Actor a) {
        return layerOf(a) != null;
    }

    private static boolean ellipsis(Label label) {
        try {
            Field f = Label.class.getDeclaredField("ellipsis");
            f.setAccessible(true);
            return f.get(label) != null;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static boolean hasGameListener(Actor actor) {
        for (EventListener l : actor.getListeners()) {
            if (isGame(l)) {
                return true;
            }
        }
        for (EventListener l : actor.getCaptureListeners()) {
            if (isGame(l)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isGame(EventListener listener) {
        String name = listener.getClass().getName();
        return !name.startsWith("com.badlogic.gdx.") && !name.startsWith("com.kotcrab.vis.ui.");
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener l : actor.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static void add(List<String> findings, Set<String> seen, String finding) {
        if (seen.add(finding)) {
            findings.add(finding);
        }
    }

    private static void collectVisible(Actor actor, List<Actor> out) {
        if (!actor.isVisible()) {
            return;
        }
        out.add(actor);
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collectVisible(child, out);
            }
        }
    }

    private static String clip(Label l) {
        String t = l.getText().toString().replace('\n', ' ');
        return t.length() > 40 ? t.substring(0, 40) + "..." : t;
    }

    private static String parents(Actor actor) {
        StringBuilder sb = new StringBuilder();
        Actor parent = actor.getParent();
        for (int i = 0; parent != null && i < 4; i++, parent = parent.getParent()) {
            sb.append(i > 0 ? " " : "").append(parent.getClass().getName().replaceFirst(".*\\.", ""));
            if (parent.getName() != null) {
                sb.append('#').append(parent.getName());
            }
        }
        return sb.toString();
    }

    private static String describe(Actor actor) {
        StringBuilder sb = new StringBuilder(actor.getClass().getSimpleName());
        String text = textOf(actor);
        if (text != null) {
            text = text.replace('\n', ' ');
            sb.append(" \"").append(text.length() > 50 ? text.substring(0, 50) + "..." : text).append('"');
        }
        if (actor.getName() != null) {
            sb.append(" #").append(actor.getName());
        }
        sb.append(" in ").append(parents(actor));
        return sb.toString();
    }

    private static String textOf(Actor actor) {
        if (actor instanceof Label) {
            return ((Label) actor).getText().toString();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                String text = textOf(child);
                if (text != null && !text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }
}
