package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import java.io.BufferedReader;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisSlider;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.audio.GameAudio;
import com.rndmodgames.futtoboru.audio.SoundLevels;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.foreign.DetailChanges;
import com.rndmodgames.futtoboru.engine.regen.RegenArchiveExport;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyMods;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;
import com.rndmodgames.futtoboru.system.newgame.RpgPicks;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.RealismPreset;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.tables.settings.DebugLoggingSettingsTable;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.match.ecs.view.LightMap;
import com.rndmodgames.futtoboru.ui.gfx.GfxFallback;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.MatchGraphics;
import com.rndmodgames.futtoboru.ui.gfx.QualityPick;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;
import com.rndmodgames.futtoboru.ui.shell.DisplayOptions;
import com.rndmodgames.futtoboru.ui.shell.Motion;
import com.rndmodgames.futtoboru.ui.shell.PendingSettings;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.Language;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Settings Screen v2 (U-20d)
 *
 * One window in the front-end theme with tabs: Display (window mode, resolution, interface size), Look &amp; sound
 * (theme, shown at once), Match (match engine, picture quality, effects, camera), Accessibility (text size, high
 * contrast, colour-blind-safe ratings, reduce motion), Gameplay (follow, figures, stop rules), Language and, only in dev mode
 * ({@link Futtoboru#isDevMode()}), Developer (debug logging, table outlines, the match engine debug screen). Each row:
 * the changed-from-default dot, the label, the control and a help line.
 *
 * <p>The controls change pending values only ({@link PendingSettings}); Apply puts them in use. A new window mode or
 * resolution asks "Keep this display mode?" and goes back to the previous one after {@link #KEEP_SECONDS} s unless
 * kept. Restore this tab shows the defaults of the tab (pending). Esc is Back and asks before dropping unapplied
 * changes; Q / E and Ctrl+Tab change the tab.
 *
 * <p>The main menu's Settings and the in-game Options (U-04d, Back returns to the game) open it.
 *
 * @author Geomancer86
 */
public class SettingsScreen implements Screen {

    /** seconds before a new display mode that was not kept is undone */
    static final int KEEP_SECONDS = 15;

    static final String TAB_DISPLAY = "display";
    static final String TAB_LOOK = "look";
    static final String TAB_GAMEPLAY = "gameplay";
    static final String TAB_MATCH = "match";
    static final String TAB_ACCESS = "accessibility";
    static final String TAB_LANGUAGE = "language";
    /** CRAM-WORLD: the read-only World tab (the options the career began with; no model rows, no controls) */
    static final String TAB_WORLD = "world";
    static final String TAB_DEVELOPER = "developer";

    static final String WINDOW = "window_mode";
    static final String RESOLUTION = "resolution";
    static final String UI_SCALE = "ui_scale";
    /** SET-QOL: VSync and the frame limit (Display), autosave (Gameplay) */
    static final String VSYNC = "vsync";
    static final String FRAME_LIMIT = "frame_limit";
    static final String AUTOSAVE = "autosave_mode";
    /** VH-2a: the content setting "Vices: shown / softened" */
    static final String VICE_MODE = "vice_mode";
    static final String THEME = "theme";
    static final String REDUCE_MOTION = "reduce_motion";
    /** CRAM-ACC: the Accessibility tab rows (reduce motion lives there too) */
    static final String TEXT_SIZE = "text_size";
    static final String HIGH_CONTRAST = "high_contrast";
    static final String COLOUR_BLIND = "colour_blind_safe";
    static final String LARGE_BALL = "large_ball";
    static final String MATCH_ENGINE = "match_engine";
    /** DESK-01d: "Show figures" and the stop rules ("stop_fixtures" ...) */
    static final String SHOW_FIGURES = "show_figures";
    /** CRAM-MONEY: pounds, shillings and pence or decimal */
    static final String MONEY_FORMAT = "money_format";
    /** FIN-WORDS: the £sd style (ledger or short) and the today's-value hover */
    static final String LSD_STYLE = "money_lsd_style";
    static final String TODAY_VALUE = "today_value";
    /** ARG-PLAY-4: the "(about £X)" line of a non-£ career */
    static final String POUND_LINE = "pound_line";
    /** QM-01: the quiet record marks (estimated, N of M from the record, generated, not confirmed) */
    static final String RECORD_MARKS = "record_marks";
    /** QOL-INBOX: other clubs' results in one weekly digest (on) or one letter each (off) */
    static final String RESULTS_DIGEST = "results_digest";
    static final String CONTINUE_FEED = "continue_feed";
    static final String FOLLOW_MODE = "follow_mode";
    static final String STOP_PREFIX = "stop_";
    private static final String SETTINGS_KEY_PREFIX = "settings_";
    /** PT1-06: the hover text of a stop rule ({@code settings_stop_fixtures_tip}) */
    static final String TIP_SUFFIX = "_tip";
    static final String LANGUAGE = "language";
    /** SND-10: the Look &amp; sound rows (sliders 0..100, previewed on the mixer while dragged, saved on Apply) */
    static final String SOUND_MUTE = "sound_mute";
    static final String SOUND_MASTER = "sound_master";
    static final String SOUND_CROWD = "sound_crowd";
    static final String SOUND_EFFECTS = "sound_effects";
    static final String SOUND_INTERFACE = "sound_interface";
    static final String SOUND_MUTE_UNFOCUSED = "sound_mute_unfocused";
    static final List<String> SOUND_KEYS = List.of(SOUND_MUTE, SOUND_MASTER, SOUND_CROWD, SOUND_EFFECTS,
            SOUND_INTERFACE, SOUND_MUTE_UNFOCUSED);
    static final String TABLE_OUTLINES = "table_outlines";

    static final String WINDOWED = "windowed";
    static final String FULLSCREEN = "fullscreen";

    private final Futtoboru game;
    private final Stage stage;
    private ShellSkin skin;
    private SoundTestPanel soundTest;

    /**
     * Screen that Back (and Esc) returns to: the main menu, or {@link Futtoboru#GAME_SCREEN} when opened from the
     * in-game Options (U-04d).
     */
    private final int returnScreen;

    /** Set once Back was taken, so a second click or Esc in the same frame does not open two screens. */
    private boolean leaving = false;

    private final PendingSettings model = new PendingSettings();
    private final List<String> tabs = new ArrayList<>();
    private int tab = 0;
    private final List<String> resolutions;

    // the widgets of the last build
    private final List<Actor> built = new ArrayList<>();
    private final Map<String, Image> dots = new HashMap<>();
    /** GFX-FALLBACK: the "Reduced" mark beside a Match switch (and the Lighting row), with its "why" tooltip */
    private final Map<String, Label> reducedMarks = new HashMap<>();
    private final Map<String, Tooltip> reducedTips = new HashMap<>();
    private static final String LIGHT_ROW = "gfx_light";
    private Label unsavedLabel;
    private Label suggestedLine;
    private TextButton applyButton;
    private TextButton restoreButton;
    private VisSelectBox<String> resolutionBox;
    private ShellChoice uiScaleChoice;
    private DebugLoggingSettingsTable debugLoggingSettings;

    // "Keep this display mode?"
    private PendingSettings.Countdown countdown;
    private VisDialog keepDialog;
    private Label keepText;
    private ShellSkin keepSkin;
    private String[] previousDisplay;

    /**
     * Settings Screen
     *
     * @param game the game
     */
    public SettingsScreen(Game game) {
        this(game, Futtoboru.MENU_SCREEN);
    }

    /**
     * Settings Screen opened from somewhere else than the main menu
     *
     * @param returnScreen a {@link Futtoboru} screen id
     */
    public SettingsScreen(Game game, int returnScreen) {

        this.game = (Futtoboru) game;
        this.returnScreen = returnScreen;
        this.stage = new UiStage(UiScale.newViewport());
        this.skin = ShellSkin.acquire();
        this.resolutions = availableResolutions();

        tabs.add(TAB_DISPLAY);
        tabs.add(TAB_LOOK);
        tabs.add(TAB_GAMEPLAY);
        tabs.add(TAB_MATCH);
        tabs.add(TAB_ACCESS);
        tabs.add(TAB_LANGUAGE);
        tabs.add(TAB_WORLD);
        if (Futtoboru.isDevMode()) {
            tabs.add(TAB_DEVELOPER);
        }
        loadModel();

        // Esc = Back, Q / E and Ctrl+Tab change the tab (not while a dialog is open: it has its own keys)
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (UiDialogs.isOpen()) {
                    return false;
                }
                boolean ctrl = Gdx.input != null
                        && (Gdx.input.isKeyPressed(Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Keys.CONTROL_RIGHT));
                boolean shift = Gdx.input != null
                        && (Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT));
                switch (keycode) {
                case Keys.ESCAPE:
                    goBack();
                    return true;
                case Keys.Q:
                    selectTab(PendingSettings.nextTab(tab, -1, tabs.size()));
                    return true;
                case Keys.E:
                    selectTab(PendingSettings.nextTab(tab, 1, tabs.size()));
                    return true;
                case Keys.TAB:
                    if (ctrl) {
                        selectTab(PendingSettings.nextTab(tab, shift ? -1 : 1, tabs.size()));
                        return true;
                    }
                    return false;
                default:
                    return false;
                }
            }
        });

        build();
    }

    /** a saved Match setting, null when none (or no preferences) */
    private String savedMatch(String id) {
        return game.preferences != null && game.preferences.prefs != null ? game.preferences.getMatchSetting(id) : null;
    }

    /** FULLSCREEN-2X: the default window mode is what a first run picks on this display (borderless at 2560x1440+) */
    private static String defaultWindowMode() {
        Graphics.DisplayMode mode = null;
        try {
            mode = Gdx.graphics != null ? Gdx.graphics.getDisplayMode() : null;
        } catch (RuntimeException headless) {
            mode = null;
        }
        return mode != null && DisplayOptions.fitsExactDouble(mode.width, mode.height) ? FULLSCREEN : WINDOWED;
    }

    /** the values in use now, and their defaults */
    private void loadModel() {
        PreferencesManager prefs = game.preferences;
        model.add(TAB_DISPLAY, WINDOW, defaultWindowMode(), Futtoboru.FULLSCREEN ? FULLSCREEN : WINDOWED);
        model.add(TAB_DISPLAY, RESOLUTION, PreferencesManager.DEFAULT_RESOLUTION, Futtoboru.RESOLUTION);
        model.add(TAB_DISPLAY, UI_SCALE, scaleValue(UiScale.AUTO), scaleValue(UiScale.getSetting()));
        boolean hasPrefs = prefs != null && prefs.prefs != null;
        model.add(TAB_DISPLAY, VSYNC, Boolean.toString(DisplayOptions.DEFAULT_VSYNC),
                Boolean.toString(hasPrefs ? prefs.getVSync() : DisplayOptions.DEFAULT_VSYNC));
        model.add(TAB_DISPLAY, FRAME_LIMIT, DisplayOptions.DEFAULT_FRAME_LIMIT,
                hasPrefs ? prefs.getFrameLimit() : DisplayOptions.DEFAULT_FRAME_LIMIT);
        model.add(TAB_LOOK, THEME, ShellTheme.DEFAULT_ID, prefs != null ? prefs.getUiTheme() : ShellOptions.themeId());
        SoundLevels sound = hasPrefs ? prefs.getSoundLevels() : SoundLevels.defaults();
        SoundLevels soundDefaults = SoundLevels.defaults();
        model.add(TAB_LOOK, SOUND_MUTE, Boolean.toString(soundDefaults.muted()), Boolean.toString(sound.muted()));
        model.add(TAB_LOOK, SOUND_MASTER, Integer.toString(soundDefaults.master()), Integer.toString(sound.master()));
        model.add(TAB_LOOK, SOUND_CROWD, Integer.toString(soundDefaults.crowd()), Integer.toString(sound.crowd()));
        model.add(TAB_LOOK, SOUND_EFFECTS, Integer.toString(soundDefaults.effects()),
                Integer.toString(sound.effects()));
        model.add(TAB_LOOK, SOUND_INTERFACE, Integer.toString(soundDefaults.ui()), Integer.toString(sound.ui()));
        model.add(TAB_LOOK, SOUND_MUTE_UNFOCUSED, Boolean.toString(soundDefaults.muteUnfocused()),
                Boolean.toString(sound.muteUnfocused()));
        model.add(TAB_MATCH, MATCH_ENGINE, MatchEngine.INSTANT, MatchEngines.selectedId());
        model.add(TAB_MATCH, MatchGraphics.QUALITY, MatchGraphics.AUTO,
                MatchGraphics.quality(savedMatch(MatchGraphics.QUALITY)));
        for (String id : MatchGraphics.SWITCHES) {
            model.add(TAB_MATCH, id, MatchGraphics.TRUE, Boolean.toString(MatchGraphics.on(savedMatch(id))));
        }
        model.add(TAB_MATCH, MatchGraphics.CAMERA, MatchGraphics.CLOSE,
                MatchGraphics.camera(savedMatch(MatchGraphics.CAMERA)));
        model.add(TAB_MATCH, MatchGraphics.PIXEL_SIZE, MatchGraphics.AUTO,
                MatchGraphics.pixelSize(savedMatch(MatchGraphics.PIXEL_SIZE)));
        model.add(TAB_ACCESS, TEXT_SIZE, AccessOptions.NORMAL, AccessOptions.textSize());
        model.add(TAB_ACCESS, HIGH_CONTRAST, Boolean.toString(false), Boolean.toString(AccessOptions.highContrast()));
        model.add(TAB_ACCESS, COLOUR_BLIND, Boolean.toString(false), Boolean.toString(AccessOptions.colourBlindSafe()));
        model.add(TAB_ACCESS, LARGE_BALL, Boolean.toString(false), Boolean.toString(AccessOptions.largeBall()));
        model.add(TAB_ACCESS, REDUCE_MOTION, Boolean.toString(false), Boolean.toString(ShellOptions.reducedMotion()));
        model.add(TAB_GAMEPLAY, FOLLOW_MODE, GameOptions.DEFAULT_FOLLOW_MODE.name(), GameOptions.followMode().name());
        model.add(TAB_GAMEPLAY, SHOW_FIGURES, GameOptions.DEFAULT_FIGURES_MODE.name(),
                GameOptions.figuresMode().name());
        model.add(TAB_GAMEPLAY, MONEY_FORMAT, GameOptions.DEFAULT_MONEY_FORMAT.name(), GameOptions.moneyFormat().name());
        model.add(TAB_GAMEPLAY, LSD_STYLE, GameOptions.DEFAULT_LSD_STYLE.name(), GameOptions.lsdStyle().name());
        model.add(TAB_GAMEPLAY, TODAY_VALUE, Boolean.toString(GameOptions.DEFAULT_TODAY_VALUE),
                Boolean.toString(GameOptions.todayValue()));
        model.add(TAB_GAMEPLAY, POUND_LINE, Boolean.toString(GameOptions.DEFAULT_POUND_LINE),
                Boolean.toString(GameOptions.poundLine()));
        model.add(TAB_GAMEPLAY, RECORD_MARKS, Boolean.toString(GameOptions.DEFAULT_RECORD_MARKS),
                Boolean.toString(GameOptions.recordMarks()));
        model.add(TAB_GAMEPLAY, RESULTS_DIGEST, Boolean.toString(GameOptions.DEFAULT_RESULTS_DIGEST),
                Boolean.toString(GameOptions.resultsDigest()));
        model.add(TAB_GAMEPLAY, CONTINUE_FEED, Boolean.toString(GameOptions.DEFAULT_CONTINUE_FEED),
                Boolean.toString(GameOptions.continueFeed()));
        model.add(TAB_GAMEPLAY, AUTOSAVE, GameOptions.DEFAULT_AUTOSAVE_MODE.name(), GameOptions.autosaveMode().name());
        model.add(TAB_GAMEPLAY, VICE_MODE, GameOptions.DEFAULT_VICE_MODE.name(), GameOptions.viceMode().name());
        for (GameOptions.StopRule rule : GameOptions.StopRule.values()) {
            model.add(TAB_GAMEPLAY, STOP_PREFIX + rule.id(), Boolean.toString(true),
                    Boolean.toString(GameOptions.stopsFor(rule)));
        }
        model.add(TAB_LANGUAGE, LANGUAGE, LanguageModLoader.ENGLISH_US.getId(),
                LanguageModLoader.getCurrentLanguage().getId());
        if (Futtoboru.isDevMode()) {
            model.add(TAB_DEVELOPER, TABLE_OUTLINES, Boolean.toString(false), Boolean.toString(Futtoboru.DEBUG_TABLES));
        }
    }

    // ------------------------------------------------------------------ the window

    /** builds the window with the current skin and the model (again after a tab, theme, scale or language change) */
    private void build() {

        for (Actor actor : built) {
            actor.remove();
        }
        built.clear();
        dots.clear();
        reducedMarks.clear();
        reducedTips.clear();
        resolutionBox = null;
        uiScaleChoice = null;
        debugLoggingSettings = null;

        built.add(skin.backdrop(stage));

        VisTable window = new VisTable();
        window.setBackground(skin.panel);
        window.top();

        // title and key hints
        VisTable header = new VisTable();
        header.add(new WrapLabel(text("settings"), skin.titleStyle)).left().expandX();
        header.add(new WrapLabel(text("settings_keys"), skin.smallDimStyle)).right().bottom();
        window.add(header).growX().padLeft(UiTheme.space("md")).padRight(UiTheme.space("md")).row();

        // tabs
        String[] tabLabels = new String[tabs.size()];
        for (int i = 0; i < tabLabels.length; i++) {
            String tabKey = "settings_tab_" + tabs.get(i); // settings_tab_display ... settings_tab_developer
            tabLabels[i] = LanguageModLoader.getValue(tabKey);
        }
        window.add(skin.tabs(tabLabels, tab, this::selectTab)).growX().padLeft(UiTheme.space("md"))
                .padTop(UiTheme.space("xs")).row();
        window.add(skin.divider()).growX().height(skin.hairline).row();

        // the rows of the tab
        VisTable pane = new VisTable();
        pane.top().left();
        pane.defaults().left().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs"));
        groupCard(pane, groupKey(tabs.get(tab)), groupKey(tabs.get(tab)) + "_why");
        buildTab(pane, tabs.get(tab));
        VisScrollPane scroll = new VisScrollPane(pane);
        scroll.setStyle(skin.scrollBareStyle);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        scroll.setOverscroll(false, false);
        window.add(scroll).grow().pad(UiTheme.space("sm"), UiTheme.space("md"), UiTheme.space("sm"), UiTheme.space("md"))
                .row();
        window.add(skin.divider()).growX().height(skin.hairline).row();

        // Restore this tab · N unsaved changes · Back · Apply
        restoreButton = skin.quiet(new VisTextButton(text("settings_restore_tab")));
        unsavedLabel = new WrapLabel("", skin.smallAccentStyle);
        VisTextButton back = new VisTextButton(text("back"));
        applyButton = skin.primary(new VisTextButton(text("settings_apply")));
        restoreButton.addListener(changed(this::restoreTab));
        back.addListener(changed(this::goBack));
        applyButton.addListener(changed(() -> Gdx.app.postRunnable(this::apply)));

        VisTable footer = new VisTable();
        footer.add(restoreButton).left();
        footer.add().expandX();
        footer.add(unsavedLabel).padRight(UiTheme.space("md"));
        footer.add(back).padRight(UiTheme.space("sm"));
        footer.add(applyButton);
        window.add(footer).growX().pad(UiTheme.space("sm"), UiTheme.space("md"), UiTheme.space("none"),
                UiTheme.space("md"));

        VisTable root = new VisTable();
        root.add(window).width(UiTheme.size("settings.w")).height(UiTheme.size("settings.h"));
        VisScrollPane overflow = UiScale.addOverflowScroll(stage, root);
        overflow.setStyle(skin.scrollBareStyle);
        built.add(overflow);
        // dialogs stay over the window
        overflow.setZIndex(1);

        skin.shell(root);
        skin.fadeIn(pane, Motion.FADE_MAX);
        refreshState();
        stage.setDebugAll(Futtoboru.DEBUG_TABLES);
    }

    /** UXP-25: the group a tab belongs to (Display and scale, Language, Game options) */
    static String groupKey(String tabName) {
        switch (tabName) {
        case TAB_DISPLAY:
        case TAB_LOOK:
        case TAB_ACCESS:
            return "settings_group_display";
        case TAB_LANGUAGE:
            return "settings_group_language";
        default:
            return "settings_group_game";
        }
    }

    /** UXP-25: a card with the group's name and one line on what it holds, at the head of a tab or a run of rows */
    private void groupCard(Table pane, String titleKey, String whyKey) {
        VisTable card = new VisTable();
        card.setName(titleKey);
        card.setBackground(skin.card);
        card.defaults().left();
        card.add(skin.heading(text(titleKey))).growX().row();
        Label why = new WrapLabel(text(whyKey), skin.smallDimStyle);
        why.setWrap(true);
        card.add(why).growX().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs"));
        pane.add(card).colspan(3).growX().padBottom(UiTheme.space("sm"));
        pane.row();
    }

    private void buildTab(Table pane, String name) {
        switch (name) {
        case TAB_DISPLAY:
            buildDisplay(pane);
            break;
        case TAB_LOOK:
            buildLook(pane);
            break;
        case TAB_GAMEPLAY:
            buildGameplay(pane);
            break;
        case TAB_MATCH:
            buildMatch(pane);
            break;
        case TAB_ACCESS:
            buildAccessibility(pane);
            break;
        case TAB_LANGUAGE:
            buildLanguage(pane);
            break;
        case TAB_WORLD:
            buildWorld(pane);
            break;
        default:
            buildDeveloper(pane);
            break;
        }
    }

    private void buildDisplay(Table pane) {

        ShellChoice window = skin.segmented(new String[] { text("window_mode_windowed"), text("window_mode_borderless") },
                FULLSCREEN.equals(model.get(WINDOW)) ? 1 : 0, i -> change(WINDOW, i == 1 ? FULLSCREEN : WINDOWED));
        row(pane, WINDOW, text("window_mode"), window, text("window_mode_help"));

        resolutionBox = new VisSelectBox<>();
        List<String> items = new ArrayList<>(resolutions);
        if (!items.contains(model.get(RESOLUTION))) {
            items.add(model.get(RESOLUTION));
        }
        resolutionBox.setItems(items.toArray(new String[0]));
        resolutionBox.setSelected(model.get(RESOLUTION));
        final VisSelectBox<String> box = resolutionBox;
        box.addListener(changed(() -> change(RESOLUTION, box.getSelected())));
        row(pane, RESOLUTION, text("resolution"), box, text("resolution_help"));
        pane.getCell(box).width(UiTheme.size("settings.select.w"));

        String[] scales = new String[UiScale.PRESET_SCALES.length + 1];
        scales[0] = autoScaleItem();
        for (int i = 0; i < UiScale.PRESET_SCALES.length; i++) {
            scales[i + 1] = UiScale.formatPercent(UiScale.PRESET_SCALES[i]);
        }
        uiScaleChoice = skin.segmented(scales, uiScaleIndex(Float.parseFloat(model.get(UI_SCALE))),
                i -> change(UI_SCALE, scaleValue(i <= 0 ? UiScale.AUTO : UiScale.PRESET_SCALES[i - 1])));
        row(pane, UI_SCALE, text("ui_scale"), uiScaleChoice, // UXP-21: the why of Auto, with what it picks now
                LanguageModLoader.format("uxp21_scale_why", UiScale.formatPercent(UiScale.currentAutoScale())));

        // SET-QOL: VSync and the frame limit (applied live)
        row(pane, VSYNC, text("settings_vsync"), toggle(VSYNC), text("settings_vsync_help"));
        String[] limits = new String[DisplayOptions.FRAME_LIMITS.size()];
        for (int i = 0; i < limits.length; i++) {
            String fps = DisplayOptions.FRAME_LIMITS.get(i);
            limits[i] = "0".equals(fps) ? text("settings_frame_limit_unlimited") : fps;
        }
        ShellChoice limit = skin.segmented(limits,
                Math.max(0, DisplayOptions.FRAME_LIMITS.indexOf(DisplayOptions.frameLimit(model.get(FRAME_LIMIT)))),
                i -> change(FRAME_LIMIT, DisplayOptions.FRAME_LIMITS.get(i)));
        row(pane, FRAME_LIMIT, text("settings_frame_limit"), limit, text("settings_frame_limit_help"));
    }

    private void buildLook(Table pane) {

        String[] themes = new String[ShellTheme.IDS.size()];
        for (int i = 0; i < themes.length; i++) {
            String themeKey = "ui_theme_" + ShellTheme.IDS.get(i); // ui_theme_pavilion ... ui_theme_classic
            themes[i] = LanguageModLoader.getValue(themeKey);
        }
        ShellChoice theme = skin.segmented(themes, Math.max(0, ShellTheme.IDS.indexOf(model.get(THEME))),
                i -> change(THEME, ShellTheme.IDS.get(i)));
        row(pane, THEME, text("ui_theme"), theme, text("ui_theme_help"));

        // SND-10: sound (the sliders keep their values while muted; the mixer follows them as they are dragged)
        row(pane, SOUND_MUTE, text("settings_sound_mute"), toggle(SOUND_MUTE), text("settings_sound_mute_help"));
        row(pane, SOUND_MASTER, text("settings_sound_master"), levelSlider(SOUND_MASTER),
                text("settings_sound_master_help"));
        row(pane, SOUND_CROWD, text("settings_sound_crowd"), levelSlider(SOUND_CROWD),
                text("settings_sound_crowd_help"));
        row(pane, SOUND_EFFECTS, text("settings_sound_effects"), levelSlider(SOUND_EFFECTS),
                text("settings_sound_effects_help"));
        row(pane, SOUND_INTERFACE, text("settings_sound_interface"), levelSlider(SOUND_INTERFACE),
                text("settings_sound_interface_help"));
        row(pane, SOUND_MUTE_UNFOCUSED, text("settings_sound_mute_unfocused"), toggle(SOUND_MUTE_UNFOCUSED),
                text("settings_sound_mute_unfocused_help"));
    }

    /** SND-10: a 0..100 slider with its value ("70%") beside it; each step is pending and previewed on the mixer */
    private Table levelSlider(final String key) {
        final VisSlider slider = new VisSlider(0, 100, 1, false);
        slider.setProgrammaticChangeEvents(false);
        slider.setValue(SoundLevels.level(model.get(key), 0));
        final Label value = new WrapLabel(LanguageModLoader.format("settings_sound_level_value",
                SoundLevels.level(model.get(key), 0)), skin.textStyle);
        slider.addListener(changed(() -> {
            int level = Math.round(slider.getValue());
            value.setText(LanguageModLoader.format("settings_sound_level_value", level));
            change(key, Integer.toString(level));
        }));
        slider.setName("sound-slider-" + key);
        Table cell = new Table();
        cell.add(slider).width(UiTheme.size("settings.select.w")).padRight(UiTheme.space("sm"));
        cell.add(value).width(UiTheme.size("settings.level.w")).left();
        return cell;
    }

    /** SND-10: the sound settings as the model holds them (pending ones included) */
    SoundLevels pendingSound() {
        return new SoundLevels(SoundLevels.level(model.get(SOUND_MASTER), 0),
                SoundLevels.level(model.get(SOUND_CROWD), 0), SoundLevels.level(model.get(SOUND_EFFECTS), 0),
                SoundLevels.level(model.get(SOUND_INTERFACE), 0), Boolean.parseBoolean(model.get(SOUND_MUTE)),
                Boolean.parseBoolean(model.get(SOUND_MUTE_UNFOCUSED)));
    }

    /** SND-10: the sound settings in use (what Apply saved last) */
    private SoundLevels savedSound() {
        return new SoundLevels(SoundLevels.level(model.saved(SOUND_MASTER), 0),
                SoundLevels.level(model.saved(SOUND_CROWD), 0), SoundLevels.level(model.saved(SOUND_EFFECTS), 0),
                SoundLevels.level(model.saved(SOUND_INTERFACE), 0), Boolean.parseBoolean(model.saved(SOUND_MUTE)),
                Boolean.parseBoolean(model.saved(SOUND_MUTE_UNFOCUSED)));
    }

    /** CRAM-ACC: text size, high contrast, colour-blind-safe ratings, reduce motion (moved here from Look & sound) */
    private void buildAccessibility(Table pane) {

        String[] sizes = { text("text_size_small"), text("text_size_normal"), text("text_size_large") };
        ShellChoice size = skin.segmented(sizes,
                Math.max(0, AccessOptions.TEXT_SIZES.indexOf(AccessOptions.normalize(model.get(TEXT_SIZE)))),
                i -> change(TEXT_SIZE, AccessOptions.TEXT_SIZES.get(i)));
        row(pane, TEXT_SIZE, text("text_size"), size, text("text_size_help"));
        row(pane, HIGH_CONTRAST, text("high_contrast"), toggle(HIGH_CONTRAST), text("high_contrast_help"));
        row(pane, COLOUR_BLIND, text("colour_blind_safe"), toggle(COLOUR_BLIND), text("colour_blind_safe_help"));
        row(pane, LARGE_BALL, text("large_ball"), toggle(LARGE_BALL), text("large_ball_help"));
        row(pane, REDUCE_MOTION, text("reduce_motion"), toggle(REDUCE_MOTION), text("reduce_motion_help"));
    }

    private void buildGameplay(Table pane) {

        // MD-01e: how the match is followed at kick-off (the hub offers the last choice first)
        GameOptions.FollowMode[] modes = GameOptions.FollowMode.values();
        String[] modeLabels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) {
            modeLabels[i] = text(modes[i].labelKey());
        }
        ShellChoice follow = skin.segmented(modeLabels, GameOptions.FollowMode.parse(model.get(FOLLOW_MODE)).ordinal(),
                i -> change(FOLLOW_MODE, modes[i].name()));
        row(pane, FOLLOW_MODE, text("settings_follow_mode"), follow, text("settings_follow_mode_help"));

        // DESK-01d: words by default, figures beside them when on (R-FUT-D19)
        GameOptions.FiguresMode[] figureModes = GameOptions.FiguresMode.values();
        String[] figureLabels = new String[figureModes.length];
        for (int i = 0; i < figureModes.length; i++) {
            figureLabels[i] = text(figureModes[i].labelKey());
        }
        ShellChoice figures = skin.segmented(figureLabels,
                GameOptions.FiguresMode.parse(model.get(SHOW_FIGURES)).ordinal(),
                i -> change(SHOW_FIGURES, figureModes[i].name()));
        row(pane, SHOW_FIGURES, text("settings_show_figures"), figures, text("settings_show_figures_help"));

        // CRAM-MONEY: how sums are written (display only; the books keep decimals)
        GameOptions.MoneyFormat[] moneyFormats = GameOptions.MoneyFormat.values();
        String[] moneyLabels = new String[moneyFormats.length];
        for (int i = 0; i < moneyFormats.length; i++) {
            moneyLabels[i] = text(moneyFormats[i].labelKey());
        }
        ShellChoice money = skin.segmented(moneyLabels, GameOptions.MoneyFormat.parse(model.get(MONEY_FORMAT)).ordinal(),
                i -> change(MONEY_FORMAT, moneyFormats[i].name()));
        row(pane, MONEY_FORMAT, text("settings_money_format"), money, text("settings_money_format_help"));

        // FIN-WORDS: under it, the £sd style ("£3 4s 6d" or "£3/4/6") and today's value on hover (an anachronism)
        GameOptions.LsdStyle[] styles = GameOptions.LsdStyle.values();
        String[] styleLabels = new String[styles.length];
        for (int i = 0; i < styles.length; i++) {
            styleLabels[i] = text(styles[i].labelKey());
        }
        ShellChoice style = skin.segmented(styleLabels, GameOptions.LsdStyle.parse(model.get(LSD_STYLE)).ordinal(),
                i -> change(LSD_STYLE, styles[i].name()));
        row(pane, LSD_STYLE, text("settings_money_lsd_style"), style, text("settings_money_lsd_style_help"));
        row(pane, TODAY_VALUE, text("settings_today_value"), toggle(TODAY_VALUE), text("settings_today_value_help"));
        // ARG-PLAY-4: "(about £X)" under sums in a peso (non-£) career
        row(pane, POUND_LINE, text("settings_pound_line"), toggle(POUND_LINE), text("settings_pound_line_help"));
        row(pane, RECORD_MARKS, text("settings_estimate_marks"), toggle(RECORD_MARKS), text("settings_estimate_marks_help")); // POL-24
        // QOL-INBOX: other grounds' results in one weekly "Back numbers" item, or one letter each as before
        row(pane, RESULTS_DIGEST, text("settings_results_digest"), toggle(RESULTS_DIGEST),
                text("settings_results_digest_help"));
        // CT-02: the running feed of the Continue ticker
        row(pane, CONTINUE_FEED, text("settings_continue_feed"), toggle(CONTINUE_FEED),
                text("settings_continue_feed_help"));
        // VH-2a: content setting, drink wording shown plainly or softened (the engine runs the same either way)
        GameOptions.ViceMode[] viceModes = GameOptions.ViceMode.values();
        String[] viceLabels = new String[viceModes.length];
        for (int i = 0; i < viceModes.length; i++) {
            viceLabels[i] = text(viceModes[i].labelKey());
        }
        ShellChoice vices = skin.segmented(viceLabels, GameOptions.ViceMode.parse(model.get(VICE_MODE)).ordinal(),
                i -> change(VICE_MODE, viceModes[i].name()));
        row(pane, VICE_MODE, text("settings_vices"), vices, text("settings_vices_help"));

        // DESK-01d: which new letters stop "Continue to next event"
        GameOptions.StopRule[] rules = GameOptions.StopRule.values();
        for (int i = 0; i < rules.length; i++) {
            String key = STOP_PREFIX + rules[i].id();
            String labelKey = SETTINGS_KEY_PREFIX + key; // settings_stop_fixtures ... settings_stop_injuries
            // PT1-06: each kind names its letters on hover (settings_stop_fixtures_tip ...)
            VisCheckBox box = UiTooltips.tip(toggleLabelled(key, text(labelKey)), labelKey + TIP_SUFFIX);
            row(pane, key, i == 0 ? text("settings_stop_title") : "", box,
                    i == rules.length - 1 ? text("settings_stop_help") : null);
        }

        // UXP-25: the Saves card closes the tab
        groupCard(pane, "settings_group_saves", "settings_group_saves_why");
        // SET-QOL: the game saves itself to the two rotating autosave slots (never over a named save)
        GameOptions.AutosaveMode[] autosaveModes = GameOptions.AutosaveMode.values();
        String[] autosaveLabels = new String[autosaveModes.length];
        for (int i = 0; i < autosaveModes.length; i++) {
            autosaveLabels[i] = text(autosaveModes[i].labelKey());
        }
        ShellChoice autosave = skin.segmented(autosaveLabels,
                GameOptions.AutosaveMode.parse(model.get(AUTOSAVE)).ordinal(),
                i -> change(AUTOSAVE, autosaveModes[i].name()));
        row(pane, AUTOSAVE, text("settings_autosave"), autosave, text("settings_autosave_help"));
    }

    /**
     * CRAM-WORLD: the options this career was created with, read-only (no model rows, so Apply and Restore ignore the
     * tab). Front-end: "start a career to see this". More world options (divergence, economy, institution backing)
     * are one {@link #worldRow} each.
     */
    private void buildWorld(Table pane) {

        SaveGame current = game.getCurrentGame();
        if (current == null) {
            Label none = new WrapLabel(text("settings_world_none"), skin.smallDimStyle);
            none.setWrap(true);
            pane.add(none).colspan(3).left().width(UiTheme.size("settings.help.w")).padTop(UiTheme.space("md"));
            pane.row();
            return;
        }
        Label intro = new WrapLabel(text("settings_world_intro"), skin.smallDimStyle);
        intro.setWrap(true);
        // UX-SWEEP: across the three columns (in the dot column alone it pushed the rows past the window)
        pane.add(intro).colspan(3).left().width(UiTheme.size("settings.help.w")).padBottom(UiTheme.space("sm"));
        pane.row();

        String began = current.getGameStartDate() != null ? GameFormat.longDate(current.getGameStartDate()) : "-";
        String help = LanguageModLoader.format("settings_world_set", began);
        Map<String, String> world = current.getWorld();

        // SET-PRESET: the Realism preset the world was made with
        RealismPreset preset = WorldOptions.preset(current);
        worldRow(pane, text("newgame_preset"), preset == null ? text("settings_world_unknown")
                : text(preset.labelKey()), help);
        String year = world.get(WorldOptions.START_SEASON);
        worldRow(pane, text("newcareer_sum_season"),
                year != null ? Season.label(Integer.parseInt(year)) : text("settings_world_unknown"), help);
        String engine = world.get(WorldOptions.MATCH_ENGINE);
        worldRow(pane, text("match_engine"), engine == null ? text("settings_world_unknown")
                : text(MatchEngine.ECS.equals(engine) ? "match_engine_new" : "match_engine_classic"), help);
        if (current.getSeed() != null) {
            // NG-WORLD (DIV-02): a seed typed at New Career says so
            String seed = Long.toString(current.getSeed());
            worldRow(pane, text("settings_world_seed"), WorldOptions.seedTyped(current)
                    ? LanguageModLoader.format("settings_world_seed_typed", seed) : seed, help);
        }
        String inflation = world.get(WorldOptions.INFLATION);
        worldRow(pane, text("inflation"), inflation == null ? text("settings_world_unknown")
                : text(Inflation.labelKey(inflation)), help);
        // W-01: the world setting, shown only when it is not Historical
        if (WorldOptions.worldMode(current).nonDefault()) {
            worldRow(pane, text("world_mode"), text(WorldOptions.worldMode(current).labelKey()), help);
        }
        // LD-02: the league detail (an older save reads as the historical world) and any hand changes
        worldRow(pane, text("league_detail_label"),
                com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords.presetWord(WorldOptions.leagueDetail(current)),
                help);
        java.util.Map<String, com.rndmodgames.futtoboru.system.newgame.Detail> detailOverrides =
                WorldOptions.leagueDetailOverrides(current);
        if (!detailOverrides.isEmpty()) {
            worldRow(pane, text("league_detail_overrides_label"),
                    com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords.overridesText(detailOverrides), help);
        }
        leagueDetailSection(pane, current);
        livingHistoryRows(pane, current, help);
        // TAC-13: the anachronism option (tactic steps outside their era), shown only when the career has it on
        if (WorldOptions.anachronism(current)) {
            worldRow(pane, text("newcareer_anachronism"), text("newcareer_anachronism_on"), help);
        }
        buildDifficulty(pane, current, help);
        // RG-7: the regen options, shown only when they differ from the default (on, Some)
        if (!WorldOptions.regens(current)) {
            worldRow(pane, text("regen_title"), text("regen_off"), help);
        } else if (WorldOptions.regenShare(current).nonDefault()) {
            worldRow(pane, text("regen_share"), text(WorldOptions.regenShare(current).labelKey()), help);
        }
        if (WorldOptions.regens(current) && WorldOptions.youthSourcedOnly(current)) { // RG-19
            worldRow(pane, text("rg19_youth_title"), text("rg19_youth_sourced"), help);
        }
        if (WorldOptions.regens(current) && !WorldOptions.regenArchives(current).isEmpty()) { // RG-11
            worldRow(pane, text("regen_archives"), String.join(", ", WorldOptions.regenArchives(current)), help);
        }
        if (!WorldOptions.hype(current)) { // RG-7b
            worldRow(pane, text("hype_title"), text("regen_off"), help);
        }
        regenExportRow(pane, current);
        // TODO(post-1.0): divergence, world source, institution backing (one worldRow each)
    }

    /**
     * RG-12 (D75, REGENS.md P4): "Export this world's archive": the men who retired in this career, with their fame, go
     * to an {@code archive.json} in the mod folder ({@link RegenArchiveExport}) that a later career can tick at New
     * Game. The line under the button says how many men it holds, then where it went (or that it failed).
     */
    private void regenExportRow(Table pane, SaveGame current) {
        int men = RegenArchiveExport.retirees(current).size();
        File mods = GameData.getModsFolder();
        VisTable control = new VisTable();
        VisTextButton export = new VisTextButton(text("rg12_export"));
        export.setName("rg12-export");
        export.setDisabled(men == 0 || mods == null);
        Label line = new WrapLabel(men == 0 ? text("rg12_none")
                : mods == null ? text("rg12_no_mods") : LanguageModLoader.format("rg12_count", Integer.toString(men)),
                skin.smallDimStyle);
        line.setName("rg12-export-line");
        line.setWrap(true);
        control.add(export).left().row();
        control.add(line).left().width(UiTheme.size("settings.help.w")).padTop(UiTheme.space("xs"));
        export.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (export.isDisabled()) {
                    return;
                }
                String began = current.getGameStartDate() != null ? GameFormat.longDate(current.getGameStartDate()) : "-";
                String club = current.getCurrentClub() != null ? current.getCurrentClub().getName() : "-";
                RegenArchiveExport.Result r = RegenArchiveExport.export(current, GameData.getModsFolder(),
                        LanguageModLoader.format("rg12_title", club, began),
                        LanguageModLoader.format("rg12_source", club, began));
                line.setText(r == null ? text("rg12_failed")
                        : LanguageModLoader.format("rg12_done", r.id(), Integer.toString(r.men())));
            }
        });
        row(pane, null, text("rg12_label"), control, text("rg12_help"));
    }

    /**
     * LD-11 (D73, LEAGUE_DETAIL section 3.4): "Leagues and detail", the one editable part of the World tab. One row per
     * league with its detail in words and stars and Lower / Raise (one step per press); a change waits for the
     * league's next season, said in the row's line, and every change asked or applied is a line of the ledger under
     * the rows. The player's own league never goes below Quick (his club must stay playable).
     */
    private void leagueDetailSection(Table pane, SaveGame current) {
        Label head = new WrapLabel(text("ld11_section"), skin.accentStyle);
        head.setWrap(true);
        pane.add(head).colspan(3).left().width(UiTheme.size("settings.help.w")).padTop(UiTheme.space("md"));
        pane.row();
        Label intro = new WrapLabel(text("ld11_intro"), skin.smallDimStyle);
        intro.setWrap(true);
        pane.add(intro).colspan(3).left().width(UiTheme.size("settings.help.w")).padBottom(UiTheme.space("sm"));
        pane.row();
        for (DetailChanges.Row r : DetailChanges.rows(current)) {
            Detail target = r.pending() != null ? Detail.parse(r.pending().getTo()) : r.detail();
            com.rndmodgames.futtoboru.data.League own = com.rndmodgames.futtoboru.engine.season.Leagues.byDataId(current,
                    r.league());
            boolean mine = own != null && current.getCurrentClub() != null
                    && com.rndmodgames.futtoboru.engine.season.Leagues.of(current, current.getCurrentClub()) == own;
            Detail down = DetailChanges.step(target, -1);
            Detail up = DetailChanges.step(target, 1);
            boolean floor = mine && (down == null || !down.canBePlayable());
            VisTable control = new VisTable();
            Label word = new WrapLabel(LeagueDetailWords.detailWithStars(r.detail()), skin.textStyle);
            word.setName("ld11-detail-" + r.league());
            word.setWrap(true);
            control.add(word).left().growX().padRight(UiTheme.space("sm"));
            control.add(detailButton(current, r.league(), "ld11_lower", "ld11-lower-", down, down == null || floor))
                    .padRight(UiTheme.space("xs"));
            control.add(detailButton(current, r.league(), "ld11_raise", "ld11-raise-", up, up == null));
            String line = r.pending() != null ? DetailChanges.pendingLine(r.pending())
                    : floor ? text("ld11_own_league") : text(r.detail().whyKey());
            row(pane, null, r.name(), control, line);
            if (r.pending() != null) {
                pane.getChildren().peek().setName("ld11-pending-" + r.league());
            }
        }
        List<DetailChange> ledger = current.getDetailLedger();
        List<String> lines = new ArrayList<>();
        for (int i = ledger.size() - 1; i >= 0; i--) { // newest first
            lines.add(DetailChanges.ledgerLine(ledger.get(i)));
        }
        Label book = new WrapLabel(lines.isEmpty() ? text("ld11_ledger_empty") : String.join("\n", lines),
                skin.textStyle);
        book.setName("ld11-ledger");
        book.setWrap(true);
        row(pane, null, text("ld11_ledger"), book, text("ld11_ledger_help"));
    }

    /** LD-11: a Lower / Raise button of a league row: asks for {@code to} from the league's next season, then rebuilds */
    private VisTextButton detailButton(SaveGame current, String league, String key, String namePrefix, Detail to,
            boolean off) {
        VisTextButton b = new VisTextButton(text(key));
        b.setName(namePrefix + league);
        b.setDisabled(off);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (off || to == null || current.getGameDate() == null) {
                    return;
                }
                DetailChanges.request(current, league, to, current.getGameDate().toLocalDate(),
                        DetailChange.BY_PLAYER);
                if (Gdx.app != null) {
                    Gdx.app.postRunnable(() -> {
                        if (!leaving) {
                            build();
                        }
                    });
                }
            }
        });
        return b;
    }

    /**
     * DIFF-01 (D67): the career's difficulty, read-only, with its modifier rows in words, the easiest level ever played
     * (when it differs) and "Make it easier": lowering only, never raising; it asks first and builds the tab again.
     */
    private void buildDifficulty(Table pane, SaveGame current, String help) {
        Difficulty level = DifficultyOptions.level(current);
        String shown = text(level.labelKey());
        if (level.subtitleKey() != null) {
            shown += " (" + text(level.subtitleKey()) + ")";
        }
        worldRow(pane, text("difficulty"), shown, help);
        Difficulty floor = DifficultyOptions.floor(current);
        if (floor != level) {
            worldRow(pane, text("settings_difficulty_floor"), text(floor.labelKey()), text("settings_difficulty_floor_help"));
        }
        if (DifficultyOptions.madeEasier(current)) {
            worldRow(pane, text("settings_difficulty_start"), text(DifficultyOptions.startLevel(current).labelKey()),
                    text("difficulty_made_easier"));
        }
        if (level == Difficulty.CUSTOM) {
            java.util.List<String> aids = RpgPicks.of(current); // DIFF-04
            if (!aids.isEmpty()) {
                worldRow(pane, text("rpg_picks_label"), RpgPicks.recordLine(aids), text("rpg_fixed_help"));
            }
            buildCustomRows(pane, current);
        } else {
            for (DifficultyMods.Row row : DifficultyMods.rows()) {
                String tag = row.labelAt(level);
                String value = DifficultyMods.words(row, level)
                        + (tag == null ? "" : " (" + text(DifficultyMods.labelKey(tag)) + ")");
                worldRow(pane, row.name(), value, row.description());
            }
        }
        Difficulty easier = level.oneEasier();
        VisTextButton ease = new VisTextButton(text("difficulty_make_easier"));
        ease.setName("difficulty-easier");
        ease.setDisabled(easier == null);
        ease.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (easier != null) {
                    confirmEasier(current, easier);
                }
            }
        });
        row(pane, null, text("difficulty_make_easier"), ease,
                easier == null ? text("difficulty_easiest") : text("difficulty_make_easier_help"));
    }

    /**
     * DIFF-03: a Custom career's rows with their values in words, the summary line and one "Easier" button per row that
     * is not at its Easy value (a row is only ever eased, D67); the tab is built again after a press.
     */
    private void buildCustomRows(Table pane, SaveGame current) {
        java.util.Map<String, Double> mods = DifficultyOptions.customMods(current);
        Label sum = new WrapLabel(DifficultyMods.summary(mods), skin.smallAccentStyle);
        sum.setName("difficulty-summary");
        sum.setWrap(true);
        row(pane, null, text("difficulty_custom"), sum, null);
        for (DifficultyMods.Row r : DifficultyMods.rows()) {
            double v = mods.getOrDefault(r.id(), r.normal());
            int idx = r.pickIndex(v);
            String tag = idx < r.normalIndex() ? "aid" : idx > r.normalIndex() ? "burden" : null;
            String value = DifficultyMods.words(r, r.picks()[idx])
                    + (tag == null ? "" : " (" + text(DifficultyMods.labelKey(tag)) + ")");
            VisTable control = new VisTable();
            control.add(new WrapLabel(value, skin.textStyle)).left().padRight(UiTheme.space("sm"));
            VisTextButton ease = new VisTextButton(text("difficulty_row_easier"));
            ease.setName("difficulty-row-easier-" + r.id());
            ease.setDisabled(idx <= 0);
            ease.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (DifficultyOptions.easeRow(current, r.id())) {
                        Gdx.app.postRunnable(() -> {
                            if (!leaving) {
                                build();
                            }
                        });
                    }
                }
            });
            control.add(ease);
            row(pane, null, r.name(), control, idx <= 0 ? r.description() + " " + text("difficulty_row_easiest")
                    : r.description());
        }
    }

    /** DIFF-01: asks, then lowers the career's difficulty (the floor keeps the easiest level ever played) */
    private void confirmEasier(SaveGame current, Difficulty easier) {
        skin.dialog(UiDialogs.confirm(stage, text("difficulty_make_easier"),
                LanguageModLoader.format("difficulty_make_easier_text", text(easier.labelKey())),
                new String[] { text("difficulty_make_easier_yes"), text("cancel") },
                new Boolean[] { Boolean.TRUE, Boolean.FALSE }, Boolean.FALSE, yes -> {
                    if (Boolean.TRUE.equals(yes) && DifficultyOptions.lowerTo(current, easier)) {
                        Gdx.app.postRunnable(() -> {
                            if (!leaving) {
                                build();
                            }
                        });
                    }
                }));
    }

    /**
     * W-12: the Living History options (era/livinghistory.json), read only: how fast pressure forms a motion, the vote
     * margins and how early a law may come. Fixed once the career starts; shown for a Living History career only.
     */
    private void livingHistoryRows(Table pane, SaveGame current, String help) {
        if (WorldOptions.worldMode(current) != com.rndmodgames.futtoboru.system.newgame.WorldMode.LIVING_HISTORY) {
            return;
        }
        com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants c = com.rndmodgames.futtoboru.engine.era.Meetings
                .data().constants();
        worldRow(pane, text("settings_lh_speed"), LanguageModLoader.format("settings_lh_speed_value", c.streakMonths(),
                c.streakWindowMonths(), c.streakWindow(), c.boundSeasons()), help);
        worldRow(pane, text("settings_lh_margins"), LanguageModLoader.format("settings_lh_margins_value",
                Math.round(c.voteBand() * 100), Math.round(c.narrowly() * 100)), help);
        worldRow(pane, text("settings_lh_leeway"), LanguageModLoader.format("settings_lh_leeway_value",
                c.boundSeasons(), c.lawsPerBodyYear()), help);
    }

    /** CRAM-WORLD: one static row of the World tab: label, value, "set when the career began" line */
    private void worldRow(Table pane, String label, String value, String help) {
        row(pane, null, label, new WrapLabel(value, skin.textStyle), help);
    }

    /** CRAM-MATCH-UI: the match engine and how the watched match looks (nothing here changes a result) */
    private void buildMatch(Table pane) {

        ShellChoice engine = skin.segmented(new String[] { text("match_engine_classic"), text("match_engine_new") },
                MatchEngine.ECS.equals(model.get(MATCH_ENGINE)) ? 1 : 0,
                i -> change(MATCH_ENGINE, i == 1 ? MatchEngine.ECS : MatchEngine.INSTANT));
        // -Dfuttoboru.match.engine set: the command line decides
        engine.setDisabled(MatchEngines.flagGiven());
        row(pane, MATCH_ENGINE, text("match_engine"), engine,
                MatchEngines.flagGiven() ? text("match_engine_locked") : text("match_engine_note"));

        ShellChoice quality = skin.segmented(new String[] { text("settings_match_auto"), text("settings_match_low"),
                text("settings_match_medium"), text("settings_match_high") },
                Math.max(0, MatchGraphics.QUALITY_CHOICES.indexOf(model.get(MatchGraphics.QUALITY))),
                i -> change(MatchGraphics.QUALITY, MatchGraphics.QUALITY_CHOICES.get(i)));
        row(pane, MatchGraphics.QUALITY, text("settings_match_quality"), quality, text("settings_match_quality_help"));
        buildSuggestion(pane);

        matchSwitch(pane, MatchGraphics.CROWD, "settings_match_gfx_crowd");
        matchSwitch(pane, MatchGraphics.WEATHER, "settings_match_gfx_weather");
        matchSwitch(pane, MatchGraphics.SHADOWS, "settings_match_gfx_shadows");
        matchSwitch(pane, MatchGraphics.MARKS, "settings_match_gfx_marks");
        matchSwitch(pane, MatchGraphics.BALL_AIDS, "settings_match_gfx_ball_aids");
        matchSwitch(pane, MatchGraphics.CARRIER_RING, "settings_match_gfx_carrier_ring");
        matchSwitch(pane, MatchGraphics.GROUND, "settings_match_gfx_ground");
        matchSwitch(pane, MatchGraphics.SHAKE, "settings_match_gfx_shake");
        matchSwitch(pane, MatchGraphics.PLATE, "settings_match_gfx_plate");
        // FUT-03 C-04 / GFX-FALLBACK: lighting has no switch; the row says whether it draws in full, and why not
        row(pane, null, text("settings_match_gfx_light"), reducedMark(LIGHT_ROW), null);
        refreshReduced();

        ShellChoice camera = skin.segmented(new String[] { text("settings_match_close"), text("settings_match_wide") },
                MatchGraphics.WIDE.equals(model.get(MatchGraphics.CAMERA)) ? 1 : 0,
                i -> change(MatchGraphics.CAMERA, MatchGraphics.CAMERA_CHOICES.get(i)));
        row(pane, MatchGraphics.CAMERA, text("settings_match_camera"), camera, text("settings_match_camera_help"));

        ShellChoice pixel = skin.segmented(new String[] { text("settings_match_auto"), "1x", "2x", "3x" },
                Math.max(0, MatchGraphics.PIXEL_CHOICES.indexOf(model.get(MatchGraphics.PIXEL_SIZE))),
                i -> change(MatchGraphics.PIXEL_SIZE, MatchGraphics.PIXEL_CHOICES.get(i)));
        row(pane, MatchGraphics.PIXEL_SIZE, text("settings_match_pixel"), pixel, text("settings_match_pixel_help"));

        // CRAM-AUDIO-TEST: audition the candidate samples with their animation (never switches match audio on)
        soundTest = new SoundTestPanel(skin);
        pane.add();
        pane.add(soundTest).colspan(2).left().padTop(UiTheme.space("md")).row();
    }

    /**
     * VIEW-QPICK: what the first-open benchmark measured ("Suggested: High (measured on this machine)", or that it has
     * not run yet) and a button to measure again at the next match. Auto uses it; a level the player picked wins.
     */
    private void buildSuggestion(Table pane) {
        Label line = new WrapLabel("", skin.textStyle);
        line.setName("match-suggested");
        line.setWrap(true);
        suggestedLine = line;
        VisTextButton again = new VisTextButton(text("settings_match_measure_again"));
        again.setName("match-remeasure");
        again.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                forgetSuggestion();
            }
        });
        Table control = new Table();
        control.add(line).left().width(UiTheme.size("settings.help.w")).row();
        control.add(again).left().padTop(UiTheme.space("xs"));
        row(pane, null, text("settings_match_suggested_label"), control, text("settings_match_suggested_help"));
        refreshSuggestion();
    }

    /** the stored suggestion, or "" for none */
    private String suggestion() {
        String stored = savedMatch(QualityPick.SUGGESTED);
        return QualityPick.valid(stored) ? stored : "";
    }

    private void refreshSuggestion() {
        if (suggestedLine == null) {
            return;
        }
        String level = suggestion();
        suggestedLine.setText(level.isEmpty() ? text("settings_match_suggested_none")
                : LanguageModLoader.format("settings_match_suggested", text(levelKey(level))));
    }

    private static String levelKey(String level) {
        switch (level) {
        case GraphicsQuality.LOW:
            return "settings_match_low";
        case GraphicsQuality.MEDIUM:
            return "settings_match_medium";
        case GraphicsQuality.ULTRA:
            return "settings_match_ultra";
        default:
            return "settings_match_high";
        }
    }

    /** "Measure again": drops the stored suggestion at once (it is not a pending setting); the next watched match measures */
    private void forgetSuggestion() {
        if (game.preferences != null && game.preferences.prefs != null) {
            game.preferences.updateMatchSetting(QualityPick.SUGGESTED, "");
        }
        refreshSuggestion();
        refreshReduced();
    }

    /** VIEW-QPICK test seam: the text of the suggestion line */
    String suggestedText() {
        return suggestedLine == null ? null : suggestedLine.getText().toString();
    }

    /** VIEW-QPICK test seam: presses "Measure again" */
    void measureAgain() {
        forgetSuggestion();
    }

    /** a Match switch row: the label key, and its help line under the key plus {@code _help} */
    private void matchSwitch(Table pane, String id, String labelKey) {
        Table control = new Table();
        control.add(toggle(id)).left();
        control.add(reducedMark(id)).left().padLeft(UiTheme.space("md"));
        row(pane, id, text(labelKey), control, text(labelKey + "_help"));
    }

    /** GFX-FALLBACK: an empty dim label with a tooltip, filled by {@link #refreshReduced()} */
    private Label reducedMark(String id) {
        Label mark = new WrapLabel("", skin.smallDimStyle);
        reducedMarks.put(id, mark);
        reducedTips.put(id, new Tooltip.Builder("").target(mark).build());
        return mark;
    }

    /**
     * GFX-FALLBACK: marks each Match switch that the next match will draw less than in full (the pending quality, the
     * renderer, the kill flag, a light map that could not be made) as "Reduced", the why on hover
     */
    private void refreshReduced() {
        if (reducedMarks.isEmpty()) {
            return;
        }
        GraphicsQuality quality = GraphicsQuality.load();
        String renderer = GfxFallback.glRenderer();
        String prefix = MatchGraphics.prefKey("");
        MatchGraphics.apply(quality, key -> QualityPick.SUGGESTED.equals(key.substring(prefix.length()))
                ? savedMatch(QualityPick.SUGGESTED) : model.get(key.substring(prefix.length())), renderer);
        boolean auto = MatchGraphics.AUTO.equals(model.get(MatchGraphics.QUALITY));
        // Settings offers up to High; -Dfuttoboru.gfx.quality=ultra reads as High in the tooltip
        String level = text(GraphicsQuality.LOW.equals(quality.quality()) ? "settings_match_low"
                : GraphicsQuality.MEDIUM.equals(quality.quality()) ? "settings_match_medium" : "settings_match_high");
        for (Map.Entry<String, Label> e : reducedMarks.entrySet()) {
            String id = e.getKey();
            String reason = LIGHT_ROW.equals(id) ? GfxFallback.lightReason(quality, LightMap.failed(), auto, renderer)
                    : GfxFallback.reason(quality, id, MatchGraphics.on(model.get(id)), auto, renderer);
            String shown;
            if (reason == null) {
                shown = LIGHT_ROW.equals(id) ? text("settings_match_full") : "";
            } else {
                shown = GfxFallback.LIGHT_FAILED.equals(reason) ? text("settings_match_light_unavailable")
                        : text("settings_match_reduced");
            }
            e.getValue().setText(shown);
            Tooltip tip = reducedTips.get(id);
            tip.setText(reason == null ? text("settings_match_full_tip")
                    : LanguageModLoader.format(reason, level));
        }
    }

    private void buildLanguage(Table pane) {

        final VisSelectBox<Language> box = new VisSelectBox<>();
        box.setItems(LanguageModLoader.getAllAvailableLanguages());
        for (Language language : LanguageModLoader.getAllAvailableLanguages()) {
            if (language.getId().equalsIgnoreCase(model.get(LANGUAGE))) {
                box.setSelected(language);
            }
        }
        box.addListener(changed(() -> {
            if (box.getSelected() != null) {
                change(LANGUAGE, box.getSelected().getId());
            }
        }));
        row(pane, LANGUAGE, text("language"), box, text("language_help"));
        pane.getCell(box).width(UiTheme.size("settings.select.w"));
        // MOD-01: where the player drops a language pack (the folder read at start)
        if (LanguageModLoader.loadedFolder() != null) {
            Label folder = new WrapLabel(LanguageModLoader.format("language_mods_folder",
                    LanguageModLoader.loadedFolder().getPath()), skin.smallDimStyle);
            folder.setWrap(true);
            pane.add();
            pane.add();
            pane.add(folder).width(UiTheme.size("settings.help.w")).padBottom(UiTheme.space("sm"));
            pane.row();
        }
    }

    private void buildDeveloper(Table pane) {

        row(pane, TABLE_OUTLINES, text("settings_table_outlines"), toggle(TABLE_OUTLINES),
                text("settings_table_outlines_help"));

        // debug logging: each switch is in use at once (a developer tool, not part of Apply)
        debugLoggingSettings = new DebugLoggingSettingsTable(game);
        pane.add();
        pane.add(debugLoggingSettings).colspan(2).left().padTop(UiTheme.space("md"));
        pane.row();
        Label loggingHelp = new WrapLabel(text("settings_debug_logging_help"), skin.smallDimStyle);
        loggingHelp.setWrap(true);
        pane.add();
        pane.add(loggingHelp).colspan(2).left().width(UiTheme.size("settings.help.w"));
        pane.row();
    }

    /** a row: the changed-from-default dot, the label, the control, and the help line under the control */
    private void row(Table pane, String key, String label, Actor control, String help) {
        Image dot = skin.dot();
        if (key != null) {
            dots.put(key, dot);
        } else {
            dot.setVisible(false);
        }
        pane.add(dot).width(UiTheme.size("settings.dot"));
        Label caption = new WrapLabel(label, skin.textStyle);
        caption.setWrap(true); // a long name (World tab rows) breaks into lines in its column
        pane.add(caption).width(UiTheme.size("settings.label.w")).padRight(UiTheme.space("sm")); // QOL2-U9
        pane.add(control).expandX();
        pane.row();
        if (help != null) {
            Label line = new WrapLabel(help, skin.smallDimStyle);
            line.setWrap(true);
            pane.add();
            pane.add();
            pane.add(line).width(UiTheme.size("settings.help.w")).padTop(UiTheme.space("none"))
                    .padBottom(UiTheme.space("sm"));
            pane.row();
        }
    }

    /** a switch for a true / false setting */
    /** DESK-01d: a toggle with its text beside the box (the stop rules share one label) */
    private VisCheckBox toggleLabelled(final String key, String label) {
        VisCheckBox box = toggle(key);
        box.setText(label);
        return box;
    }

    private VisCheckBox toggle(final String key) {
        final VisCheckBox box = new VisCheckBox("");
        box.setProgrammaticChangeEvents(false);
        box.setChecked(Boolean.parseBoolean(model.get(key)));
        box.addListener(changed(() -> change(key, Boolean.toString(box.isChecked()))));
        return box;
    }

    // ------------------------------------------------------------------ pending values

    /** a control changed: pending until Apply (the theme is shown at once) */
    private void change(String key, String value) {
        model.set(key, value);
        if (SOUND_KEYS.contains(key)) {
            pendingSound().applyTo(GameAudio.mixer()); // SND-10: heard at once, saved only on Apply
        }
        if (MatchGraphics.QUALITY.equals(key) || MatchGraphics.SWITCHES.contains(key)) {
            refreshReduced();
        }
        if (THEME.equals(key)) {
            previewTheme();
            return;
        }
        refreshState();
    }

    /** the theme shown is the pending one; the window is built again in it */
    private void previewTheme() {
        ShellOptions.setThemeId(model.get(THEME));
        if (!ShellSkin.isCurrent(skin)) {
            // after the press that asked for it is handled (it is a widget of the window built again)
            Gdx.app.postRunnable(this::reskin);
        } else {
            refreshState();
        }
    }

    private void reskin() {
        if (leaving || skin == null) {
            return;
        }
        if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
        }
        build();
    }

    /** the dots, the unsaved count, Apply and Restore this tab follow the model */
    private void refreshState() {
        for (Map.Entry<String, Image> e : dots.entrySet()) {
            e.getValue().setVisible(model.isChanged(e.getKey()));
        }
        int pending = model.pendingCount();
        unsavedLabel.setText(pending == 0 ? "" : pending == 1 ? text("settings_unsaved_one")
                : LanguageModLoader.format("settings_unsaved", pending));
        applyButton.setDisabled(pending == 0);
        restoreButton.setDisabled(!model.tabChanged(tabs.get(tab)));
        if (resolutionBox != null) {
            // the resolution is the size of the window: no use in fullscreen
            resolutionBox.setDisabled(FULLSCREEN.equals(model.get(WINDOW)));
        }
    }

    private void selectTab(int index) {
        if (index == tab || index < 0 || index >= tabs.size()) {
            return;
        }
        tab = index;
        Gdx.app.postRunnable(() -> {
            if (!leaving) {
                build();
            }
        });
    }

    /** TEST-01 screen sweep: the stage, the number of tabs, and a tab built at once (not posted) */
    Stage stage() {
        return stage;
    }

    /** GFX-FALLBACK test seam: picks a value as the player would (pending until Apply; nothing is saved) */
    void pick(String key, String value) {
        change(key, value);
    }

    /** GFX-FALLBACK test seam: the text of the "Reduced" mark of a Match switch ("gfx_light" for Lighting) */
    String reducedText(String id) {
        Label mark = reducedMarks.get(id);
        return mark == null ? null : mark.getText().toString();
    }

    /** GFX-FALLBACK test seam: the "why" tooltip of the same mark */
    String reducedWhy(String id) {
        Tooltip tip = reducedTips.get(id);
        Actor content = tip == null ? null : tip.getContent();
        return content instanceof Label label ? label.getText().toString() : null;
    }

    int tabIndex(String name) {
        return tabs.indexOf(name);
    }

    int tabCount() {
        return tabs.size();
    }

    void showTabNow(int index) {
        tab = index;
        build();
    }

    /** Restore this tab: its defaults are shown (pending, Apply puts them in use) */
    private void restoreTab() {
        model.restoreTab(tabs.get(tab));
        ShellOptions.setThemeId(model.get(THEME));
        pendingSound().applyTo(GameAudio.mixer()); // SND-10
        // the controls show the defaults: the window is built again (in the default theme, if that changed)
        Gdx.app.postRunnable(() -> {
            if (!leaving) {
                reskin();
            }
        });
    }

    /** Apply: every pending value is put in use; a new display mode asks to be kept */
    private void apply() {

        List<String> keys = model.pendingKeys();
        if (keys.isEmpty()) {
            return;
        }
        boolean display = keys.contains(WINDOW) || keys.contains(RESOLUTION);
        String[] previous = { model.saved(WINDOW), model.saved(RESOLUTION) };

        for (String key : keys) {
            if (!WINDOW.equals(key) && !RESOLUTION.equals(key)) {
                applySetting(key, model.get(key));
                model.commit(key);
            }
        }
        if (display) {
            applyDisplay(model.get(WINDOW), model.get(RESOLUTION));
            model.commit(WINDOW);
            model.commit(RESOLUTION);
        }
        Log.info(Log.SYSTEM_CONFIG, "Settings applied: " + keys);

        // labels in a new language, a new skin for a new scale or theme
        Gdx.app.postRunnable(() -> {
            if (leaving) {
                return;
            }
            reskin();
            if (display) {
                askKeepDisplay(previous);
            }
        });
    }

    private void applySetting(String key, String value) {
        switch (key) {
        case UI_SCALE:
            game.updateUiScale(Float.parseFloat(value));
            break;
        case THEME:
            game.preferences.updateUiTheme(value);
            break;
        case TEXT_SIZE:
            game.preferences.updateTextSize(value);
            break;
        case HIGH_CONTRAST:
            game.preferences.updateHighContrast(Boolean.parseBoolean(value));
            break;
        case COLOUR_BLIND:
            game.preferences.updateColourBlindSafe(Boolean.parseBoolean(value));
            break;
        case LARGE_BALL:
            game.preferences.updateLargeBall(Boolean.parseBoolean(value));
            break;
        case REDUCE_MOTION:
            game.preferences.updateReducedMotion(Boolean.parseBoolean(value));
            break;
        case MATCH_ENGINE:
            game.preferences.updateMatchEngine(value);
            Log.info(Log.SYSTEM_CONFIG, "Match engine setting " + value + " -> " + MatchEngines.selectedId());
            break;
        case MatchGraphics.QUALITY:
        case MatchGraphics.CAMERA:
        case MatchGraphics.PIXEL_SIZE:
            game.preferences.updateMatchSetting(key, value);
            break;
        case LANGUAGE:
            game.updateLanguage(value);
            break;
        case TABLE_OUTLINES:
            Futtoboru.DEBUG_TABLES = Boolean.parseBoolean(value);
            break;
        case SOUND_MUTE:
        case SOUND_MASTER:
        case SOUND_CROWD:
        case SOUND_EFFECTS:
        case SOUND_INTERFACE:
        case SOUND_MUTE_UNFOCUSED:
            // all six saved together, whichever changed (one settings path: SoundLevels)
            SoundLevels sound = pendingSound();
            if (game.preferences != null && game.preferences.prefs != null) {
                game.preferences.updateSoundLevels(sound);
            }
            sound.applyTo(GameAudio.mixer());
            break;
        case SHOW_FIGURES:
            game.preferences.updateFiguresMode(GameOptions.FiguresMode.parse(value));
            break;
        case MONEY_FORMAT:
            game.preferences.updateMoneyFormat(GameOptions.MoneyFormat.parse(value));
            break;
        case LSD_STYLE:
            game.preferences.updateLsdStyle(GameOptions.LsdStyle.parse(value));
            break;
        case TODAY_VALUE:
            game.preferences.updateTodayValue(Boolean.parseBoolean(value));
            break;
        case POUND_LINE:
            game.preferences.updatePoundLine(Boolean.parseBoolean(value));
            break;
        case RECORD_MARKS:
            game.preferences.updateRecordMarks(Boolean.parseBoolean(value));
            break;
        case CONTINUE_FEED:
            game.preferences.updateContinueFeed(Boolean.parseBoolean(value));
            break;
        case RESULTS_DIGEST:
            game.preferences.updateResultsDigest(Boolean.parseBoolean(value));
            break;
        case FOLLOW_MODE:
            game.preferences.updateFollowMode(GameOptions.FollowMode.parse(value));
            break;
        case AUTOSAVE:
            game.preferences.updateAutosaveMode(GameOptions.AutosaveMode.parse(value));
            break;
        case VICE_MODE:
            game.preferences.updateViceMode(GameOptions.ViceMode.parse(value));
            break;
        case VSYNC:
        case FRAME_LIMIT:
            // both saved and put in use together, whichever of the two changed
            game.preferences.updateFrameRate(Boolean.parseBoolean(model.get(VSYNC)), model.get(FRAME_LIMIT));
            break;
        default:
            if (MatchGraphics.SWITCHES.contains(key)) {
                game.preferences.updateMatchSetting(key, value);
                break;
            }
            for (GameOptions.StopRule rule : GameOptions.StopRule.values()) {
                if ((STOP_PREFIX + rule.id()).equals(key)) {
                    game.preferences.updateStopRule(rule, Boolean.parseBoolean(value));
                }
            }
            break;
        }
    }

    /** the window mode and resolution in use and saved (the resolution is the window size when windowed) */
    private void applyDisplay(String windowMode, String resolution) {
        Futtoboru.RESOLUTION = resolution;
        game.updateScreenResolution(resolution);
        Futtoboru.FULLSCREEN = FULLSCREEN.equals(windowMode);
        // FULLSCREEN-2X: the player's own pick; the launcher never picks by display size again
        if (game.preferences != null && game.preferences.prefs != null) {
            game.preferences.markWindowChosen();
        }
        game.setScreen();
    }

    /** "Keep this display mode?": Keep, or Revert (also Esc and the end of the countdown) */
    private void askKeepDisplay(String[] previous) {

        previousDisplay = previous;
        countdown = new PendingSettings.Countdown(KEEP_SECONDS);
        keepSkin = ShellSkin.acquire(); // its own: a new window size may change the screen's skin meanwhile

        keepDialog = new VisDialog(text("settings_keep_title"));
        keepText = new WrapLabel(LanguageModLoader.format("settings_keep_text", countdown.secondsLeft()), keepSkin.textStyle);
        keepText.setWrap(true);
        VisTextButton revert = new VisTextButton(text("settings_revert"));
        VisTextButton keep = keepSkin.primary(new VisTextButton(text("settings_keep")));
        revert.addListener(changed(this::revertDisplay));
        keep.addListener(changed(this::keepDisplay));

        VisTable content = new VisTable();
        content.add(keepText).width(UiTheme.size("settings.dialog.w")).colspan(3).padBottom(UiTheme.space("md")).row();
        content.add().expandX();
        content.add(revert).padRight(UiTheme.space("sm"));
        content.add(keep);
        keepDialog.getContentTable().add(content).grow();

        UiDialogs.closeOnEscape(keepDialog, this::revertDisplay);
        UiDialogs.show(stage, keepDialog);
        keepSkin.dialog(keepDialog);
    }

    private void keepDisplay() {
        closeKeepDialog();
    }

    private void revertDisplay() {
        if (previousDisplay == null) {
            return;
        }
        String[] previous = previousDisplay;
        closeKeepDialog();
        applyDisplay(previous[0], previous[1]);
        model.revert(WINDOW, previous[0]);
        model.revert(RESOLUTION, previous[1]);
        Gdx.app.postRunnable(() -> {
            if (!leaving) {
                reskin();
            }
        });
    }

    private void closeKeepDialog() {
        countdown = null;
        previousDisplay = null;
        if (keepDialog != null) {
            keepDialog.remove();
            keepDialog = null;
        }
        if (keepSkin != null) {
            ShellSkin.release(keepSkin);
            keepSkin = null;
        }
    }

    // ------------------------------------------------------------------ leaving

    /** Back (and Esc): asks first when changes were not applied */
    private void goBack() {
        leaveTo(returnScreen);
    }

    private void leaveTo(final int screen) {
        if (leaving) {
            return;
        }
        if (model.pendingCount() == 0) {
            leave(screen);
            return;
        }
        skin.dialog(UiDialogs.confirm(stage, text("settings_discard_title"),
                LanguageModLoader.format("settings_discard_text", model.pendingCount()),
                new String[] { text("settings_discard"), text("cancel") },
                new Boolean[] { Boolean.TRUE, Boolean.FALSE }, Boolean.FALSE, discard -> {
                    if (Boolean.TRUE.equals(discard)) {
                        model.discard();
                        leave(screen);
                    }
                }));
    }

    /** Leaves Settings for {@code screen} (after the current frame's input is handled); the theme in use is shown */
    private void leave(final int screen) {
        if (leaving) {
            return;
        }
        leaving = true;
        ShellOptions.setThemeId(model.saved(THEME));
        savedSound().applyTo(GameAudio.mixer()); // SND-10: an unapplied preview is not kept
        Gdx.app.postRunnable(() -> game.changeScreen(screen));
    }

    // ------------------------------------------------------------------ helpers

    /** the resolutions offered: mods/resolutions.txt, # for a comment, at least 1280x720 (D18) */
    private static List<String> availableResolutions() {
        List<String> out = new ArrayList<>();
        FileHandle resolutionsTxt = Gdx.files != null ? Gdx.files.internal("mods/resolutions.txt") : null;
        if (resolutionsTxt == null || !resolutionsTxt.exists()) {
            out.add(UiScale.DEFAULT_RESOLUTION);
            return out;
        }
        try (BufferedReader reader = new BufferedReader(resolutionsTxt.reader())) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String entry = line.trim();
                if (!entry.isEmpty() && !entry.startsWith("#") && UiScale.sanitizeResolution(entry).equals(entry)) {
                    out.add(entry);
                }
            }
        } catch (IOException e) {
            Log.warn(Log.SYSTEM_CONFIG, "resolutions.txt: " + e.getMessage());
        }
        if (out.isEmpty()) {
            out.add(UiScale.DEFAULT_RESOLUTION);
        }
        return out;
    }

    /** the model value of a UI scale setting: "0.0" (Auto), "1.0", "2.0" */
    static String scaleValue(float setting) {
        return Float.toString(UiScale.isAuto(setting) ? UiScale.AUTO : UiScale.normalize(setting));
    }

    /** "Auto (200%)": the Auto entry with the scale Auto picks for this monitor and window now */
    static String autoScaleItem() {
        return LanguageModLoader.getValue("ui_scale_auto") + " (" + UiScale.formatPercent(UiScale.currentAutoScale()) + ")";
    }

    /** the option of a stored setting: 0 = Auto, then {@link UiScale#PRESET_SCALES} */
    static int uiScaleIndex(float setting) {
        if (UiScale.isAuto(setting)) {
            return 0;
        }
        for (int i = 0; i < UiScale.PRESET_SCALES.length; i++) {
            if (UiScale.PRESET_SCALES[i] == UiScale.normalize(setting)) {
                return i + 1;
            }
        }
        return 0;
    }

    private static ChangeListener changed(final Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    // ------------------------------------------------------------------ Screen

    @Override
    public void show() {

        // Add input capabilities
        Gdx.input.setInputProcessor(stage);

        // Refresh debug logging settings to ensure UI matches current preferences
        if (debugLoggingSettings != null) {
            debugLoggingSettings.refreshSettings();
        }
    }

    @Override
    public void render(float delta) {

        UiTheme.clearScreen();

        if (countdown != null) {
            if (countdown.advance(delta)) {
                revertDisplay();
            } else if (keepText != null) {
                keepText.setText(LanguageModLoader.format("settings_keep_text", countdown.secondsLeft()));
            }
        }

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {

        // Update viewport on resize to keep event coordinate for buttons/widgets (and the UI scale, U-03a)
        UiScale.updateStageViewport(stage, width, height);

        // a new UI scale (Auto follows the window) or theme needs fonts and drawables made for it
        if (!ShellSkin.isCurrent(skin)) {
            reskin();
        } else if (uiScaleChoice != null) {
            // the window changed: Auto may pick another scale
            uiScaleChoice.setText(0, autoScaleItem());
        }
        if (keepDialog != null && keepDialog.hasParent()) {
            keepDialog.centerWindow();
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

        Log.info(Log.SYSTEM_CONFIG, "HIDE WAS CALLED ON SETTINGS SCREEN - DISPOSE");

        // Hide will be called after switching to a separate screen
        this.dispose();
    }

    @Override
    public void dispose() {
        closeKeepDialog();
        if (soundTest != null) {
            soundTest.disposeSounds();
        }
        stage.dispose();
        ShellSkin.release(skin);
        skin = null;
    }
}
