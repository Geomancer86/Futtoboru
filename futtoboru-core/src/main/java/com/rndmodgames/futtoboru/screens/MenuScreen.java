package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.components.SocialNetworkLinksComponent;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.ArchiveLine;
import com.rndmodgames.futtoboru.history.HistoryFacts;
import com.rndmodgames.futtoboru.system.BuildInfo;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.save.SaveSlots;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20b: the main menu (docs/design/FRONTEND_MENUS.md section 3.2), drawn by the front-end {@link ShellSkin}.
 *
 * <ul>
 * <li>Backdrop: the theme backdrop, a ground picture (H-02 art, tinted to dusk) behind a side veil and a vignette.</li>
 * <li>Left: the FUTTOBORU wordmark, an accent rule, the subtitle, and one button column grouped by spacing:
 * Continue (the latest save, hidden without one) / New career / Load game | Settings / Credits | Quit to desktop;
 * dev mode adds Match engine debug in its own group.</li>
 * <li>Right: the "Last career" card of the latest save and a "From the archive" line from the club histories.</li>
 * <li>Footer: game version and build ({@link BuildInfo}), key hints, three quiet links.</li>
 * <li>Keys: Up/Down move the focus (shown on the button), Enter opens, Esc asks to quit.</li>
 * </ul>
 */
public class MenuScreen implements Screen {


    /** picks the archive line: one per launch of the game */
    private static final long LAUNCH = System.currentTimeMillis() / 1000L;

    private final Futtoboru game;
    private final Stage stage;
    private ShellSkin skin;

    /** Load Game Dialog */
    private LoadGameDialog loadGameDialog = null;

    /** the buttons of the column in focus order, and what each one does */
    private final List<Button> buttons = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private int focused = -1;

    private final SaveSummary latest;
    /** MENU-ERA: the picture and caption of the era of the Continue save (else the newest start season) */
    private final MenuEra.Look look;
    private final ArchiveLine archive;

    /**
     * Main Menu Screen
     *
     * @param parent the game
     */
    public MenuScreen(com.badlogic.gdx.Game parent) {

        this.game = (Futtoboru) parent;
        this.stage = new UiStage(UiScale.newViewport());
        this.latest = SaveSlots.latest();
        this.look = latest != null ? MenuEra.forSave(latest) : MenuEra.forNewestStart(newestStart());
        this.archive = archiveLine();
        this.skin = ShellSkin.acquire();

        // Up/Down move the focus, Enter opens, Esc asks to quit (not while a dialog is open: it has its own keys)
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (LoadGameDialog.isLoading()) {
                    return true; // PT1-13b: no key does anything while a save loads
                }
                if (UiDialogs.isOpen() || hasDialog()) {
                    return false;
                }
                switch (keycode) {
                case Keys.UP:
                    moveFocus(-1);
                    return true;
                case Keys.DOWN:
                case Keys.TAB:
                    moveFocus(1);
                    return true;
                case Keys.ENTER:
                case Keys.NUMPAD_ENTER:
                case Keys.SPACE:
                    activate(focused);
                    return true;
                case Keys.ESCAPE:
                    confirmQuit();
                    return true;
                default:
                    return false;
                }
            }
        });

        build();
    }

    /** builds the whole menu with the current skin (again after a theme or UI scale change) */
    private void build() {

        // keep the key listener (the first listener of the stage) and the dialog, if one is open
        stage.getRoot().clearChildren();
        buttons.clear();
        actions.clear();
        focused = -1;

        skin.backdrop(stage);
        addGround();

        VisTable root = new VisTable();
        root.add(leftColumn()).top().left().expandY().padLeft(UiTheme.size("menu.margin.x"))
                .padTop(UiTheme.size("menu.margin.top"));
        root.add().expandX();
        root.add(rightColumn()).top().right().width(UiTheme.size("menu.card.w"))
                .padRight(UiTheme.size("menu.margin.x")).padTop(UiTheme.size("menu.margin.top"));
        root.row();
        root.add(footer()).colspan(3).growX().bottom();

        VisScrollPane scroll = UiScale.addOverflowScroll(stage, root);
        scroll.setStyle(skin.scrollBareStyle);

        skin.shell(root);
        skin.fadeIn(root, com.rndmodgames.futtoboru.ui.shell.Motion.FADE_MAX);
        setFocus(0);
    }

    // ------------------------------------------------------------------ the pieces

    /** the ground picture tinted to dusk, the veil that keeps the left column readable and the vignette */
    private void addGround() {
        if (skin.pictureTint != null) {
            Texture ground = game.getGroundArt().texture(look.ground(), false);
            if (ground != null) {
                Image picture = new Image(ground);
                picture.setScaling(Scaling.fill);
                picture.setColor(skin.pictureTint);
                fill(picture);
            }
            fill(new Image(skin.sideVeil, Scaling.stretch));
            fill(new Image(skin.vignette, Scaling.stretch));
        }
    }

    private void fill(Image image) {
        image.setFillParent(true);
        image.setTouchable(Touchable.disabled);
        stage.addActor(image);
    }

    private Table leftColumn() {

        VisTable column = new VisTable();
        column.defaults().left();

        // the wordmark, the accent rule and the subtitle
        column.add(skin.spaced(text("menu_wordmark"), skin.displayStyle, UiTheme.size("menu.wordmark.gap"))).row();
        column.add(skin.rule()).width(UiTheme.size("menu.column.w")).height(UiTheme.size("menu.rule.h"))
                .padTop(UiTheme.space("xs")).row();
        float width = UiTheme.size("menu.column.w");
        column.add(new WrapLabel(text(look.caption()), skin.headingDimStyle)).padTop(UiTheme.space("sm")).row();
        // UXP-25: one line on what the game is, in the era's voice
        Label tagline = new WrapLabel(text(look.tagline()), skin.dimStyle);
        tagline.setName("menu-tagline");
        tagline.setWrap(true);
        column.add(tagline).width(width).padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xl")).row();
        float gap = UiTheme.size("menu.button.gap");
        float group = UiTheme.size("menu.group.gap");

        // group 1: the primary (Continue the newest save, else Start a career), then the quiet New career and Load game
        if (latest != null) {
            column.add(item(continueButton(), this::continueGame)).width(width).padBottom(gap).row();
            column.add(item(skin.quiet(new VisTextButton(text("menu_new_career"))), this::newCareer)).width(width)
                    .padBottom(gap).row();
        } else {
            TextButton start = skin.primary(new VisTextButton(text("uxp21_load_new_career"))); // no save: start one
            start.setName("menu-start-career");
            column.add(item(start, this::newCareer)).width(width).padBottom(gap).row();
        }
        column.add(item(skin.quiet(new VisTextButton(text("menu_load_game"))), this::openLoad)).width(width)
                .padBottom(group).row();

        // group 2: Settings, Credits
        column.add(item(skin.quiet(new VisTextButton(text("settings"))),
                () -> game.changeScreen(Futtoboru.SETTINGS_SCREEN))).width(width).padBottom(gap).row();
        column.add(item(skin.quiet(new VisTextButton(text("menu_hall"))), () -> game.changeScreen(Futtoboru.HALL_SCREEN)))
                .width(width).padBottom(gap).row();
        column.add(item(skin.quiet(new VisTextButton(text("menu_credits"))),
                () -> game.changeScreen(Futtoboru.CREDITS_SCREEN)))
                .width(width).padBottom(group).row();

        // group 3: Quit to desktop (asks first)
        column.add(item(skin.quiet(new VisTextButton(text("menu_quit"))), this::confirmQuit)).width(width).row();

        // L-01: a crash file from an earlier session is announced once (kept through the U-20 rework)
        java.io.File crashFolder = com.rndmodgames.futtoboru.system.LogFile.folder();
        java.io.File crash = com.rndmodgames.futtoboru.system.CrashReport.pending(crashFolder);
        if (crash != null) {
            com.kotcrab.vis.ui.widget.VisLabel crashLabel = new com.kotcrab.vis.ui.widget.VisLabel(
                    text("last_session_crashed").replace("{0}", crash.getAbsolutePath()));
            crashLabel.setWrap(true);
            crashLabel.setColor(UiTheme.color("text.secondary"));
            column.add(crashLabel).width(width).padTop(UiTheme.space("sm")).row();
            com.rndmodgames.futtoboru.system.CrashReport.markSeen(crashFolder, crash);
        }

        return column;
    }

    /** Continue: the primary button with the latest save's name and game date under it */
    private Button continueButton() {

        Button button = new Button(skin.primaryStyle);
        // UXP-25: "Continue at Preston", the game date and the post under it
        String club = latest.getClub() != null && !latest.getClub().isEmpty() ? latest.getClub() : text("menu_no_club");
        Label title = new WrapLabel(LanguageModLoader.format("uxp21_continue_club", club), skin.onAccentStyle);
        title.setName("menu-continue-title");
        title.setEllipsis(true);
        String who = LoadGameDialog.managerAndRole(latest);
        StringBuilder detail = new StringBuilder();
        if (latest.getGameDate() != null) {
            detail.append(GameFormat.mediumDate(latest.getGameDate()));
        }
        if (who != null && !who.isEmpty()) {
            detail.append(detail.length() > 0 ? " · " : "").append(who);
        }
        Label sub = new WrapLabel(detail.length() > 0 ? detail.toString() : latest.getName(), skin.onAccentSmallStyle);
        sub.setName("menu-continue-sub");
        sub.setEllipsis(true);

        button.add(title).left().growX().minWidth(UiTheme.space("none")).row();
        button.add(sub).left().growX().minWidth(UiTheme.space("none"));
        return button;
    }

    /** a column button: left-aligned text, hover moves the focus to it */
    private Button item(final Button button, Runnable action) {

        if (button instanceof TextButton) {
            ((TextButton) button).getLabel().setAlignment(Align.left);
        }
        final int index = buttons.size();
        buttons.add(button);
        actions.add(action);

        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                activate(index);
            }
        });
        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1) {
                    setFocus(index);
                }
            }
        });
        return button;
    }

    private Table rightColumn() {

        VisTable column = new VisTable();
        column.defaults().growX().left();

        if (latest != null) {
            VisTable card = new VisTable();
            card.setBackground(skin.card);
            card.defaults().left();
            card.add(skin.heading(text("menu_last_career"))).growX().colspan(2).padBottom(UiTheme.space("md")).row();

            String club = latest.getClub();
            float size = UiTheme.size("menu.badge");
            Table badge = skin.badge(initials(club != null ? club : latest.getManager()), skin.headingStyle, size);
            card.add(badge).size(size).padRight(UiTheme.space("md"));

            VisTable who = new VisTable();
            who.defaults().left();
            Label clubLabel = new WrapLabel(club != null && !club.isEmpty() ? club : text("menu_no_club"), skin.headingTextStyle);
            clubLabel.setWrap(true);
            who.add(clubLabel).growX().row();
            if (latest.getManager() != null) {
                who.add(new WrapLabel(latest.getManager(), skin.dimStyle)).row();
            }
            card.add(who).growX().row();

            if (latest.getGameDate() != null) {
                card.add(new WrapLabel(GameFormat.longDate(latest.getGameDate()), skin.textStyle)).colspan(2)
                        .padTop(UiTheme.space("md")).row();
            }
            Label slot = new WrapLabel(LanguageModLoader.format("menu_saved_slot", latest.getName()), skin.smallDimStyle);
            slot.setEllipsis(true);
            card.add(slot).colspan(2).growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs")).row();

            column.add(card).padBottom(UiTheme.space("lg")).row();
        }

        if (archive != null) {
            VisTable from = new VisTable();
            from.defaults().left().growX();
            from.add(skin.heading(text("menu_archive"))).padBottom(UiTheme.space("sm")).row();
            from.add(new WrapLabel(archive.club + " · " + archive.year, skin.accentStyle)).padBottom(UiTheme.space("xxs"))
                    .row();
            Label line = new WrapLabel(archive.text, skin.dimStyle);
            line.setWrap(true);
            // FIX-SPILL: the column is menu.card.w wide and pads this block by xs each side, so the line takes the rest
            from.add(line).width(UiTheme.size("menu.card.w") - 2 * UiTheme.space("xs"))
                    .minWidth(WrapLabel.narrowest()).row();
            column.add(from).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs")).row();
        }

        return column;
    }

    private Table footer() {

        VisTable footer = new VisTable();
        footer.pad(UiTheme.space("md"), UiTheme.size("menu.margin.x"), UiTheme.space("md"), UiTheme.size("menu.margin.x"));

        footer.add(new WrapLabel(versionLine(), skin.smallDimStyle)).left();
        footer.add(new WrapLabel(text("menu_keys"), skin.smallDimStyle)).expandX().center();

        VisTable links = new VisTable();
        for (LinkLabel link : SocialNetworkLinksComponent.quietLinks()) {
            links.add(link).padLeft(UiTheme.space("md"));
        }
        footer.add(links).right();
        return footer;
    }

    // ------------------------------------------------------------------ focus and actions

    private void moveFocus(int step) {
        if (buttons.isEmpty()) {
            return;
        }
        int next = focused < 0 ? 0 : Math.floorMod(focused + step, buttons.size());
        setFocus(next);
    }

    private void setFocus(int index) {
        if (index < 0 || index >= buttons.size()) {
            return;
        }
        if (focused >= 0 && focused < buttons.size()) {
            skin.focus(buttons.get(focused), false);
        }
        focused = index;
        skin.focus(buttons.get(focused), true);
    }

    private void activate(int index) {
        if (index >= 0 && index < actions.size()) {
            actions.get(index).run();
        }
    }

    /** the start date of the newest start season, null when the data cannot say yet */
    private java.time.LocalDateTime newestStart() {
        try {
            java.util.List<com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption> all = new com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder(
                    game).seasons();
            return all.isEmpty() ? null : all.get(all.size() - 1).startDate();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void continueGame() {
        if (latest != null) {
            LoadGameDialog.loadAndStart(game, stage, latest);
        }
    }

    private void newCareer() {
        // P2-10: fresh database objects, not the ones a game played or loaded before changed
        // FIX-LOADING: "Building the world..." is drawn first, then the rebuild runs in steps
        // LOAD-H3: the build steps off the render thread; the menu is held (not drawn, no input) until the world is built
        com.rndmodgames.futtoboru.ui.LoadingOverlay.runHeld(game, stage.getBatch(), "load_building_world",
                game.newGameSteps(null, true, null, true), () -> game.changeScreen(Futtoboru.NEW_GAME_SCREEN));
    }

    private void openLoad() {
        if (loadGameDialog == null) {
            loadGameDialog = new LoadGameDialog(game);
        }
        loadGameDialog.show(stage);
    }

    /** Quit to desktop asks first; Esc on the question is Cancel */
    private void confirmQuit() {
        skin.dialog(UiDialogs.confirm(stage, text("quit_confirm_title"), text("quit_confirm_text"),
                new String[] { text("menu_quit"), text("cancel") },
                new Boolean[] { Boolean.TRUE, Boolean.FALSE }, Boolean.FALSE, quit -> {
                    if (Boolean.TRUE.equals(quit)) {
                        Gdx.app.exit();
                    }
                }));
    }

    /** a dialog shown on the stage without UiDialogs (the load list) */
    private boolean hasDialog() {
        for (Actor actor : stage.getRoot().getChildren()) {
            if (actor instanceof com.kotcrab.vis.ui.widget.VisDialog && actor.isVisible()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ helpers

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /**
     * The game version and build ({@link BuildInfo}, from build.properties written by the build scripts); a run
     * without build.properties (an IDE or a test run) shows the version only, never "build 0 / unknown".
     */
    static String versionLine() {
        String build = BuildInfo.getBuildNumber();
        String commit = BuildInfo.getCommitHash();
        boolean known = build != null && !"0".equals(build) && commit != null && !"unknown".equals(commit);
        return known ? LanguageModLoader.format("menu_version", BuildInfo.getVersion(), build, commit)
                : LanguageModLoader.format("menu_version_short", BuildInfo.getVersion());
    }

    /** "PNE" for Preston North End: the first letters of up to three words */
    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String word : name.trim().split("\\s+")) {
            if (!word.isEmpty() && Character.isLetter(word.charAt(0)) && sb.length() < 3) {
                sb.append(word.charAt(0));
            }
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }

    /** the archive line of this launch, in the game language; null when the data has none */
    private static ArchiveLine archiveLine() {
        try {
            String lang = HistoryFacts.dataLanguage(LanguageModLoader.getCurrentLanguage().getId());
            return ArchiveLine.pick(DatabaseLoader.getInstance().getGameData(), lang, LAUNCH);
        } catch (RuntimeException e) {
            Log.warn(Log.UI_MENU, "no archive line: " + e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------ Screen

    @Override
    public void show() {
        // Add input capabilities
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        UiTheme.clearScreen();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        // Update viewport on resize to keep event coordinate for buttons/widgets
        UiScale.updateStageViewport(stage, width, height);
        // U-20a: a new UI scale (Auto follows the window) or theme needs fonts and drawables made for it
        if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
            build();
        }
    }

    @Override
    public void pause() {
        // nothing to pause
    }

    @Override
    public void resume() {
        // nothing to resume
    }

    @Override
    public void hide() {
        Log.info(Log.UI_MENU, "HIDE WAS CALLED ON MENU SCREEN - DISPOSE");
        // Hide will be called after switching to a separate screen
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        ShellSkin.release(skin);
        skin = null;
    }
}
