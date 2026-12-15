package com.rndmodgames.futtoboru.game;

import java.util.Locale;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.I18NBundleLoader;
import com.badlogic.gdx.utils.I18NBundle;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.ScriptsManager;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.save.SaveSlots;
import com.rndmodgames.futtoboru.screens.MainGameScreen;
import com.rndmodgames.futtoboru.screens.MenuScreen;
import com.rndmodgames.futtoboru.screens.NewCareerScreen;
import com.rndmodgames.futtoboru.screens.SettingsScreen;
import com.rndmodgames.futtoboru.screens.SplashScreen;
import com.rndmodgames.futtoboru.screens.CreditsScreen;
import com.rndmodgames.futtoboru.ui.shell.ScreenFade;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PersonGenerator;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.CrashGuard;
import com.rndmodgames.futtoboru.system.CrashReport;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Futtuboru v1
 * 
 * @author Geomancer86
 */
public class Futtoboru extends Game {

    // LibGDX 
    private Game instance;
    public AssetManager manager;
    public PreferencesManager preferences;
    
    /**
     * Game Screens
     *  TODO: proper loading screen
     *  TODO: other missing screens (compendium, etc)
     *  TODO: credits screen
     */
    public static final int SPLASH_SCREEN               = 1;
    
    // Main Menu
    public static final int MENU_SCREEN                 = 2;
    public static final int SETTINGS_SCREEN             = 3;
    public static final int MATCH_ENGINE_DEBUG_SCREEN    = 4; // retired (E-21m): number reserved, opens Home
    public static final int MATCH_ENGINE_SCREEN          = 5; // retired (E-21m): number reserved, opens Home
    public static final int CREDITS_SCREEN               = 6;
    public static final int HALL_SCREEN                  = 7; // SUCC-16: the Hall of the game
    
    // New career (U-20f: one wizard screen)
    public static final int NEW_GAME_SCREEN             = 10;
    
    // Simulation
    public static final int GAME_SCREEN                 = 100;
    public static final int GAME_ADD_PLAYER_SCREEN      = 101; // not implemented, not used
    
    /**
     * GRAPHIC SETTINGS 
     *      - Will be loaded from User Preferences File
     * 
     * NOTE: default values, user settings will be saved
     * 
     * TODO: reset to defaults
     * TODO: restart game functionality (might not be needed and not be possible)
     */
    public static String RESOLUTION = UiScale.DEFAULT_RESOLUTION; // D18: 1280x720 minimum and default
    public static boolean FULLSCREEN = false;                 // Working
    
    /**
     * DEBUGGING SETTINGS
     * 
     * TODO: set from game settings screen
     */
    public static boolean DEBUG_MODE = Boolean.getBoolean("futtoboru.dev"); // -Dfuttoboru.dev=true (debug run scripts)

    /** dev-only tools (Match Engine Debug) show only in dev mode (U-04a) */
    public static boolean isDevMode() {
        return DEBUG_MODE;
    }

    /** U-20d: Settings' Developer tab "Table outlines": every screen's tables drawn with their layout lines (session only) */
    public static boolean DEBUG_TABLES = false;
    public static int LIBGDX_LOG_LEVEL = Application.LOG_DEBUG;
    
    /**
     * Simulation/Save Game Instance
     */
    /** RF-01: the current game, its database, screen navigation and save marks, shared with the screens */
    private final GameSession session = new GameSession();
    private FuttoboruGameEngine gameEngine = null;
    private AuthorityManager authorityManager = null;
    private ScriptsManager scriptsManager = null;
    private PersonGenerator personGenerator = null;
    
    /**
     * Job System Managers (v1.0)
     */
    private ClubStaffManager clubStaffManager = null;
    private JobManager jobManager = null;

    /** Ground illustrations (U-11), loaded on first use and disposed with the game. */
    private final com.rndmodgames.futtoboru.ui.GroundArt groundArt = new com.rndmodgames.futtoboru.ui.GroundArt();
    
    /**
     * The one seeded random source of the game (P2-0). Game logic forks it ({@code random().fork("match:" + id)});
     * see {@link RandomSource}. Set {@value #SEED_PROPERTY} (e.g. {@code -Dfuttoboru.seed=1888}) to replay a run.
     */
    public static final String SEED_PROPERTY = "futtoboru.seed";
    private RandomSource random;
    /** S-01 (D25): the seed every new game uses (tests, replays), or null: each new game draws a fresh one. */
    private final Long forcedSeed;
    
    // main constructor: seed from -Dfuttoboru.seed (forced for every new game), else a fresh one per new game
    public Futtoboru() {
        this(Long.getLong(SEED_PROPERTY));
    }
    
    /** A game whose randomness is fully determined by {@code seed}; every new game of the session uses it again. */
    public Futtoboru(long seed) {
        this(Long.valueOf(seed));
    }
    
    private Futtoboru(Long forcedSeed) {
    
        // keep reference of the running instance
        instance = this;
        this.forcedSeed = forcedSeed;
        this.random = RandomSource.seeded(forcedSeed != null ? forcedSeed : RandomSource.newSeed());
    }
    
    /** @return true when the seed was forced ({@value #SEED_PROPERTY} or {@link #Futtoboru(long)}) */
    public boolean isSeedForced() {
        return forcedSeed != null;
    }
    
    /**
     * S-01 (D25): the root random source for a new game: the forced seed again, else a fresh seed (the new game's
     * save stores it, so a load replays it).
     *
     * @return the new game's seed
     */
    public long reseedForNewGame() {
        setSeed(forcedSeed != null ? forcedSeed : RandomSource.newSeed());
        Log.info(Log.SYSTEM_INIT, "Futtoboru", "New game seed " + getSeed() + (forcedSeed != null ? " (forced)" : ""));
        return getSeed();
    }
    
    /** The root random source; fork it, don't draw from it directly. */
    public RandomSource random() {
        return random;
    }
    
    /** The seed of the root random source (to be stored in the save game). */
    public long getSeed() {
        return random.getSeed();
    }
    
    /** Replaces the root random source, e.g. when a saved game is loaded: {@code setSeed(save.getSeed())}. */
    public void setSeed(long seed) {
        this.random = RandomSource.seeded(seed);
    }
    
    /** RF-01: what the screens share about the game being played (current game, database, navigation). */
    public GameSession getSession() {
        return session;
    }

    /** RF-01: the game's database (one object, rebuilt in place for a new or a loaded game). */
    public DatabaseLoader getDatabase() {
        return DatabaseLoader.getInstance();
    }

    /** The game's root source, or the database loader's when there is no game (headless tools and tests). */
    public static RandomSource randomOf(Futtoboru game) {
        if (game != null && game.random() != null) {
            return game.random();
        }
        return DatabaseLoader.getRandom();
    }
    
    /** L-01: a crash of a frame shows the error screen instead of closing the window. The launcher turns it on; tests leave it off. */
    public static boolean showErrorScreen;
    private final CrashGuard crashGuard = new CrashGuard();

    @Override
    public void render() {
        if (showErrorScreen) {
            crashGuard.run(this::renderFrame, this::crashed);
        } else {
            renderFrame();
        }
    }

    private void crashed(Throwable crash) {
        setScreen(com.rndmodgames.futtoboru.screens.ErrorScreen.after(crash, this));
    }

    /** @return the context a crash report states: build, seed, game date, current in-game screen */
    public CrashReport.Context crashContext() {
        String version = "unknown";
        String date = "no game";
        String screen = "unknown";
        try {
            version = com.rndmodgames.futtoboru.system.BuildInfo.getBuildInfoString();
        } catch (RuntimeException ignored) {
            // keep unknown
        }
        try {
            if (session.getGame() != null && session.getGame().getGameDate() != null) {
                date = String.valueOf(session.getGame().getGameDate());
            }
            screen = String.valueOf(session.navigation().current());
        } catch (RuntimeException ignored) {
            // keep what was read
        }
        return new CrashReport.Context(version, String.valueOf(getSeed()), date, screen);
    }

    // create
    @Override
    public void create() {

        CrashReport.setContextSupplier(this::crashContext);
        
        // Game initialization logging
        Log.info(Log.SYSTEM_INIT, "========================================");
        Log.info(Log.SYSTEM_INIT, "FUTTOBORU GAME CREATE() CALLED");
        Log.info(Log.SYSTEM_INIT, "========================================");
        
        // Create Asset Manager
        manager = new AssetManager();
        
        /**
         * Create User Preferences Manager
         */
        preferences = new PreferencesManager();
        
        /**
         * Restore Prefered Locale from User Properties
         */
        Locale locale = preferences.getSavedLocale();
        // MOD-01: the player's language packs first, so a saved pack id loads its base language's bundle
        loadLanguageMods();
        String savedLanguage = locale.toString();
        locale = new Locale(LanguageModLoader.bundleIdFor(savedLanguage));
        manager.load("mods/language/BaseBundle", I18NBundle.class, new I18NBundleLoader.I18NBundleParameter(locale));
        
        /**
         * Check for Saved Settings
         */
        FULLSCREEN = preferences.getFullscreen();
        
        // at least 1280x720; a missing or old sub-720p value becomes the default (D18)
        RESOLUTION = preferences.getResolution();

        // U-03a: Auto (default), 100% or 200%; every UI stage reads it through UiScale
        UiScale.setSetting(preferences.getUiScale());

        // U-20a: the front-end theme and reduced motion
        ShellOptions.load(preferences);
        com.rndmodgames.futtoboru.system.GameOptions.load(preferences); // DESK-01d
        // U-20h: the semantic colours (UiTheme.color) in the shade of the front-end theme (none for classic)
        com.rndmodgames.futtoboru.ui.UiTheme.setColorOverride(com.rndmodgames.futtoboru.ui.shell.ThemeTokens::current);

        // U-13: the saved match engine (the -Dfuttoboru.match.engine flag still wins)
        com.rndmodgames.futtoboru.engine.simulation.MatchEngines.applyPreference(preferences.getMatchEngine());
        // SND-10: the game's mixer starts at the saved sound settings (mute, master, buses, mute when unfocused)
        com.rndmodgames.futtoboru.audio.GameAudio.start(preferences.getSoundLevels());
        // PT-C02c: words by default, figures beside them when "Show figures" is on (R-FUT-D19)

        // The desktop launcher already opened the window from the same preferences; this only changes the mode
        // when it differs (no startup double resize)
        setScreen();
        
        // Load VisUI NOTE: this fails during unit tests because "com.badlogic.gdx.Gdx.gl" is null
        if (com.badlogic.gdx.Gdx.gl != null) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
        }
        com.rndmodgames.futtoboru.ui.UiTheme.loadDefault(); // U-01a: theme tokens (no GL needed); fails fast if ui/theme.json is invalid
        
        // 
        manager.finishLoading();
        
        /**
         * TODO: load debug setting from saved user preferences / settings screen
         */
        Gdx.app.setLogLevel(LIBGDX_LOG_LEVEL);
        
        // 
        LanguageModLoader.setBundle(manager.get("mods/language/BaseBundle", I18NBundle.class), savedLanguage);
        
        /**
         * Preload the Database
         */
        DatabaseLoader.setRandom(random.fork("database"));

        // Script Manager, Person Generator, Authority Manager and Game Engine
        // U-20b: the splash (wordmark fade, skippable) then the main menu
        // FIX-LOADING: with a window the splash comes first and builds the database in steps, a time budget per frame,
        // with a progress bar; NOTE: without one ("com.badlogic.gdx.Gdx.gl" is null: unit tests) it loads at once
        if (com.badlogic.gdx.Gdx.gl != null) {
            // LOAD-H1: the build steps run off the render thread (nothing reads the database before the menu opens)
            startupLoad = DatabaseLoader.loadSteps(true).add("load_step_engine", this::createEngine);
            changeScreen(SPLASH_SCREEN);
        } else {
            DatabaseLoader.getInstance();
            createEngine();
        }
    }

    /** FIX-LOADING: what the splash still has to load (the database, the engine managers); null when nothing. */
    private LoadProgress startupLoad;

    /** FIX-LOADING: the splash's load steps, handed over once (null = already loaded or no window) */
    public LoadProgress takeStartupLoad() {
        LoadProgress steps = startupLoad;
        startupLoad = null;
        return steps;
    }
    
    /** The engine managers of a game: none of them keeps anything of a previous game. */
    private void createEngine() {
        this.scriptsManager = new ScriptsManager(this);
        this.setPersonGenerator(new PersonGenerator(this));
        this.authorityManager = new AuthorityManager(this);
        this.setGameEngine(new FuttoboruGameEngine(this, scriptsManager, authorityManager));
        this.jobManager = null;
        this.clubStaffManager = null;
    }

    /**
     * Before the New Game screens (P2-10): a game played or loaded earlier in this session changed the database's
     * clubs, people, competitions, editions, tables and balances (the game plays with those objects). This drops the
     * current game, rebuilds every database object fresh from the game data already read (same runtime ids: data
     * records keep their {@code ids.json} number and derived ids are handed out the same way on every build) and
     * makes new engine managers, so the new game starts from the data as it is in gamedata. S-01 (D25): the new
     * game gets a fresh seed unless one is forced ({@link #reseedForNewGame()}).
     */
    public void prepareNewGame() {
        newGameSteps(null, true, null).runAll();
    }

    /**
     * FIX-LOADING: {@link #prepareNewGame} as steps (the new world, the database, the engine managers) that a loading
     * overlay runs a time budget per frame. {@code chooseSeason}: also pick {@code startSeason} (null = the default).
     */
    public LoadProgress newGameSteps(Long worldSeed, boolean chooseSeason, String startSeason) {
        return newGameSteps(worldSeed, chooseSeason, startSeason, false);
    }

    /**
     * LOAD-H3: {@link #newGameSteps(Long, boolean, String)}; with {@code offRender} the database build steps run off
     * the render thread (one after the other, the same code and so the same {@code random.fork} order), as the splash
     * does. Only behind a held screen ({@link #holdScreen}: New Career, a season pick), which reads nothing meanwhile.
     * The world step (the seed, the dropped game) and the engine step stay on the calling thread.
     */
    public LoadProgress newGameSteps(Long worldSeed, boolean chooseSeason, String startSeason, boolean offRender) {
        LoadProgress steps = new LoadProgress();
        steps.add("load_step_world", () -> {
            if (chooseSeason) {
                DatabaseLoader.chooseStartSeason(startSeason); // START-89: New Game opens on the default start season
            }
            Log.info(Log.SYSTEM_INIT, "Futtoboru", "New game: rebuilding the database from game data");
            awaitAutosave();
            session.setGame(null);
            com.rndmodgames.futtoboru.engine.era.EraRules.useGame(null);
            if (worldSeed != null) {
                setSeed(worldSeed);
                Log.info(Log.SYSTEM_INIT, "Futtoboru", "New game seed " + worldSeed + " (chosen)");
            } else {
                reseedForNewGame();
            }
            DatabaseLoader.setRandom(random.fork("database"));
        });
        // the loader's steps read the season and the random source when they run, not now
        steps.addAll(DatabaseLoader.loadSteps(offRender));
        steps.add("load_step_engine", this::createEngine);
        return steps;
    }

    /**
     * START-89: {@link #prepareNewGame(Long)} with the database built for a start season ({@code pack.json}
     * {@code startSeasons} id; null = the default), as New Game's season step picks it.
     */
    public void prepareNewGame(Long worldSeed, String startSeason) {
        newGameSteps(worldSeed, true, startSeason).runAll();
    }

    /**
     * NG-WORLD (DIV-02): {@link #prepareNewGame()} with the world seed the player typed or rolled on New Career
     * ({@code null} = the session's usual seed: the forced one, else a fresh one). The same seed and the same choices
     * make the same world.
     */
    public void prepareNewGame(Long worldSeed) {
        newGameSteps(worldSeed, false, null).runAll();
    }

    /**
     * Manage the Active Screen
     *
     * NOTE: each screen handles if dispose() itself at the end
     * 
     * @param screen
     */
    public void changeScreen(int screen) {
        
        switch(screen) {
        
        case SPLASH_SCREEN:
            this.setScreen(new SplashScreen(this));
            break;

        case CREDITS_SCREEN:
            this.setScreen(new CreditsScreen(this));
            break;

        case HALL_SCREEN:
            this.setScreen(new com.rndmodgames.futtoboru.screens.HallScreen(this));
            break;

        case MENU_SCREEN:
            awaitAutosave(); // Quit to menu: the running autosave of the game left is finished first (U-06)
            this.setScreen(new MenuScreen(this));
            break;
            
        case NEW_GAME_SCREEN:
            this.setScreen(new NewCareerScreen(this));
            break;
            
        case GAME_ADD_PLAYER_SCREEN:
            
            break;
            
        case GAME_SCREEN:
            Log.info(Log.SYSTEM_INIT, "Futtoboru", "Changing to GAME_SCREEN...");
            Log.info(Log.SYSTEM_INIT, "Futtoboru", "Current game: " + (session.getGame() != null ? "exists" : "NULL"));
            Log.info(Log.SYSTEM_INIT, "Futtoboru", "Game engine: " + (gameEngine != null ? "exists" : "NULL"));
            try {
                this.setScreen(new MainGameScreen(this));
                Log.info(Log.SYSTEM_INIT, "Futtoboru", "GAME_SCREEN created successfully");
            } catch (Exception e) {
                Log.error(Log.SYSTEM_INIT, "Futtoboru", "ERROR creating GAME_SCREEN!", e);
                Log.error(Log.SYSTEM_INIT, "Futtoboru", "Exception: " + e.getClass().getName());
                Log.error(Log.SYSTEM_INIT, "Futtoboru", "Message: " + e.getMessage());
                Log.error(Log.SYSTEM_INIT, e);
                // Don't rethrow - keep the current screen
                Log.error(Log.SYSTEM_INIT, "Futtoboru", "Failed to create GAME_SCREEN. Staying on current screen.");
            }
            break;
            
        case SETTINGS_SCREEN:
            this.setScreen(new SettingsScreen(this));
            break;
            
        default:
            // a retired id (4, 5) or one an old save stored: the main menu, never a blank screen (log once per id)
            if (unknownScreensLogged.add(screen)) {
                Log.info(Log.UI_MENU, "SCREEN NOT SET UP: " + screen + ", showing the main menu");
            }
            changeScreen(MENU_SCREEN);
            break;
        }
    }

    private final java.util.Set<Integer> unknownScreensLogged = new java.util.HashSet<>();

    /** True for the ids {@link #changeScreen(int)} builds a screen for; every other id opens the main menu. */
    public static boolean isLiveScreen(int screen) {
        switch (screen) {
        case SPLASH_SCREEN: case CREDITS_SCREEN: case HALL_SCREEN: case MENU_SCREEN: case NEW_GAME_SCREEN:
        case GAME_ADD_PLAYER_SCREEN: case GAME_SCREEN: case SETTINGS_SCREEN:
            return true;
        default:
            return false;
        }
    }
    
    /**
     * Utility method used to update Screen Resolution
     */
    public void updateScreenResolution(String resolution) {

        preferences.updateScreenResolution(resolution);
    }
    
    /**
     * U-03a: saves the UI scale ({@link UiScale#AUTO}, 1 or 2) and applies it to the current screen's stage at once;
     * screens opened later build their stages with it.
     */
    public void updateUiScale(float scale) {

        UiScale.setSetting(scale);
        preferences.updateUiScale(UiScale.getSetting());
        Log.info(Log.SYSTEM_CONFIG, "UI scale " + (UiScale.isAuto(UiScale.getSetting()) ? "Auto" : UiScale.formatPercent(UiScale.getSetting()))
                + " -> " + UiScale.formatPercent(UiScale.currentScale()));

        if (screen != null && Gdx.graphics != null) {
            screen.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
    }

    /**
     * U-12: switches the game language ({@code en_US}, {@code en_UK}, {@code sp_SP}, {@code sp_LA}): saves it and loads
     * its bundle at once, so labels, dates and numbers of every screen built from now on use it (the caller rebuilds
     * the screen it is on). Letters already in the inbox keep the language they were written in.
     */
    public void updateLanguage(String languageId) {

        Locale locale = new Locale(languageId);
        if (preferences != null) {
            preferences.saveLocale(locale);
        }
        // MOD-01: a language pack loads its base language's bundle under its own keys
        Locale bundleLocale = new Locale(LanguageModLoader.bundleIdFor(languageId));
        LanguageModLoader.setBundle(I18NBundle.createBundle(Gdx.files.internal("mods/language/BaseBundle"), bundleLocale),
                languageId);
        Log.info(Log.SYSTEM_CONFIG, "language " + languageId + " (dates and numbers: " + com.rndmodgames.localization.GameFormat.locale() + ")");
    }

    /**
     * MOD-01: loads the player's language packs from {@code <game folder>/mods/language}. Test runs (in-memory
     * preferences) never read the machine's folder.
     */
    private static void loadLanguageMods() {
        if (PreferencesManager.inMemory()) {
            return;
        }
        LanguageModLoader.loadMods(LanguageModLoader.modsFolder(com.rndmodgames.futtoboru.system.SaveLoadSystem.getGameFolder()));
        // MOD-01b: the data packs in <game folder>/mods/data load after core when the database is first built
        com.rndmodgames.futtoboru.system.data.GameData.setModsFolder(com.rndmodgames.futtoboru.system.data.GameData
                .modsFolder(com.rndmodgames.futtoboru.system.SaveLoadSystem.getGameFolder()));
    }

    /**
     * Utility method used to toggle Fullscreen and Windowed Mode
     */
    public void toggleFullscreen() {

        FULLSCREEN = !FULLSCREEN;
        
        setScreen();
    }
    
    /**
     * Utility method to set Fullscreen or Windowed depending on settings
     */
    public void setScreen() {
        
        if (FULLSCREEN){

            // FULLSCREEN-2X: borderless at the display's size (2560x1440 keeps an exact 2x interface)
            com.rndmodgames.futtoboru.ui.shell.DisplayOptions.applyBorderless(Gdx.graphics);
        } else {

            // The selected resolution (at least 1280x720), with the window's frame back
            int[] size = UiScale.windowSize(Futtoboru.RESOLUTION);
            Gdx.graphics.setUndecorated(false);

            // Resize on this Screen updates the Viewport (for event coordinates)
            //  and is called automatically; skipped when the window already has this size
            if (Gdx.graphics.isFullscreen() || Gdx.graphics.getWidth() != size[0] || Gdx.graphics.getHeight() != size[1]) {
                Gdx.graphics.setWindowedMode(size[0], size[1]);
            }
        }
        
        preferences.updateFullScreen(FULLSCREEN);
    }
    
    /**
     * Utility method used to change windows screen or fullscreen modes
     * 
     * NOTE: automatically called by parents
     */
    public void resize(int width, int height) {
        
        if (held != null) {
            held.resize(width, height); // LOAD-H1: the held screen is resized when it comes back
            resizedWhileHeld = true;
            return;
        }
        this.screen.resize(width, height);
    }

    // ------------------------------------------------------------------ U-20a: the screen fade

    /** the one fade of a screen change, drawn over the screen at the end of each frame */
    private final ScreenFade fade = new ScreenFade();
    private final Matrix4 fadeProjection = new Matrix4();
    private ShapeRenderer fadeShape;
    private Color fadeColor;
    private final java.nio.IntBuffer savedViewport = com.badlogic.gdx.utils.BufferUtils.newIntBuffer(16);

    /** U-20a: the fade of the screen changes (tests, the screenshot tour) */
    public ScreenFade fade() {
        return fade;
    }

    /**
     * U-20a: the new screen is shown at once; a veil in the theme background starts opaque and fades over the
     * {@link com.rndmodgames.futtoboru.ui.shell.Motion} duration (none with reduced motion or in a theme without
     * motion), blocking presses until it is gone.
     */
    @Override
    public void setScreen(Screen next) {
        super.setScreen(next);
        ShellTheme theme = ShellTheme.current();
        fadeColor = theme.background;
        fade.start(ScreenFade.seconds(theme.motionFast, ShellOptions.reducedMotion()));
        fadeInput();
        if (DEBUG_TABLES && Gdx.input != null
                && ScreenFade.unwrap(Gdx.input.getInputProcessor()) instanceof com.badlogic.gdx.scenes.scene2d.Stage) {
            ((com.badlogic.gdx.scenes.scene2d.Stage) ScreenFade.unwrap(Gdx.input.getInputProcessor())).setDebugAll(true);
        }
    }

    /** U-20: the screen, then the fade veil over it (run inside the L-01 crash guard) */
    private void renderFrame() {
        if (held != null) {
            // LOAD-H1: a save is loading on its worker: the screen (which may read the database) is not drawn
            renderHeld(Gdx.graphics != null ? Gdx.graphics.getDeltaTime() : 0f);
        } else {
            super.render();
            com.rndmodgames.futtoboru.screens.ErrorChoices.frameSurvived();
        }
        drawFade();
    }

    // ------------------------------------------------------------------ LOAD-H1: a save loads off the render thread

    /** the view drawn instead of the screen while a save loads (null: none) and the input it took over */
    private volatile Screen held;
    private InputProcessor heldInput;
    private boolean resizedWhileHeld;

    /**
     * LOAD-H1: from now until {@link #releaseScreen()}, {@code view} is drawn and takes the input instead of the
     * current screen, which is neither drawn nor acted: the database it reads is rebuilt on the load worker meanwhile.
     */
    public void holdScreen(Screen view) {
        synchronized (heldLock) {
            if (held != null) {
                releaseHeld();
            }
            heldInput = Gdx.input != null ? Gdx.input.getInputProcessor() : null;
            resizedWhileHeld = false;
            held = view;
            view.show();
            if (Gdx.graphics != null) {
                view.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
        }
    }

    /** LOAD-H1: the screen is drawn again and gets its input back; the held view is disposed */
    public void releaseScreen() {
        synchronized (heldLock) {
            releaseHeld();
        }
    }

    private void releaseHeld() {
        Screen view = held;
        if (view == null) {
            return;
        }
        held = null;
        view.hide();
        view.dispose();
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(heldInput);
        }
        heldInput = null;
        if (resizedWhileHeld && screen != null && Gdx.graphics != null) {
            screen.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
    }

    /** LOAD-H3: one thread at a time draws (and so polls) the held view, or releases it */
    private final Object heldLock = new Object();

    /**
     * LOAD-H3: draws the held view once, if there is one (the render loop each frame; a headless test that drives a
     * held build to its end); false when no view is held.
     */
    public boolean renderHeld(float delta) {
        synchronized (heldLock) {
            Screen view = held;
            if (view == null) {
                return false;
            }
            view.render(delta);
            return true;
        }
    }

    /**
     * LOAD-H3: a held loading view's frame work without its draw (headless tests on a stub batch); false when no view
     * is held
     */
    public boolean pollHeld() {
        synchronized (heldLock) {
            Screen view = held;
            if (view == null) {
                return false;
            }
            if (view instanceof com.rndmodgames.futtoboru.screens.SaveLoadingView loading) {
                loading.poll();
            }
            return true;
        }
    }

    /** LOAD-H3: the view drawn instead of the screen (null: none) */
    public Screen heldView() {
        return held;
    }

    /** LOAD-H1: true while a save loads and its view is drawn instead of the screen */
    public boolean isScreenHeld() {
        return held != null;
    }

    /** the blocker in place while the veil fades, the screen's own processor back after it */
    private void fadeInput() {
        if (Gdx.input == null) {
            return;
        }
        InputProcessor current = Gdx.input.getInputProcessor();
        InputProcessor wanted = fade.input(current);
        if (wanted != current) {
            Gdx.input.setInputProcessor(wanted);
        }
    }

    /** one frame of the veil, over the whole window, after the screen drew (nothing made per frame) */
    private void drawFade() {
        fade.advance(Gdx.graphics != null ? Gdx.graphics.getDeltaTime() : 0f);
        float alpha = fade.alpha();
        if (alpha > 0f && Gdx.gl != null && fadeColor != null) {
            if (fadeShape == null) {
                fadeShape = new ShapeRenderer();
            }
            int width = Gdx.graphics.getBackBufferWidth();
            int height = Gdx.graphics.getBackBufferHeight();
            // the screen's own viewport (a letterboxed one too) is put back after the veil
            Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, savedViewport);
            Gdx.gl.glViewport(0, 0, width, height);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            fadeShape.setProjectionMatrix(fadeProjection.setToOrtho2D(0, 0, width, height));
            fadeShape.begin(ShapeRenderer.ShapeType.Filled);
            fadeShape.setColor(fadeColor.r, fadeColor.g, fadeColor.b, alpha);
            fadeShape.rect(0, 0, width, height);
            fadeShape.end();
            Gdx.gl.glViewport(savedViewport.get(0), savedViewport.get(1), savedViewport.get(2), savedViewport.get(3));
        }
        fadeInput();
    }

    /**
     * Dispose elements after closing
     */
    @Override
    public void dispose () {

        // window close and Quit to desktop (Gdx.app.exit) both end here: never exit mid-autosave (U-06)
        awaitAutosave();
        com.rndmodgames.futtoboru.audio.GameAudio.stop(); // SND-10
        groundArt.dispose();
        if (fadeShape != null) {
            fadeShape.dispose();
        }
        VisUI.dispose();
    }

    /**
     * Waits (at most {@link SaveSlots#QUIT_WAIT_MILLIS}) for an autosave that is still being written (U-06): called
     * before quitting to the menu or the desktop, closing the window and starting a new game.
     *
     * @return false when the write was still running after the wait
     */
    public boolean awaitAutosave() {
        // FIX-SAVE-HANG-a: a save on the save worker (named or autosave) is finished first, never cut off half way
        boolean idle = com.rndmodgames.futtoboru.system.save.SaveJob
                .awaitIdle(com.rndmodgames.futtoboru.system.save.SaveJob.DAY_WAIT_MILLIS);
        return idle && (gameEngine == null
                || SaveSlots.awaitAutosave(gameEngine.getAutosave(), SaveSlots.QUIT_WAIT_MILLIS));
    }

    /**
     *
     */
    public SaveGame getCurrentGame() {
        return session.getGame();
    }

    private SaveGame countryGame;
    private Long countryClubId;
    private String countryOf;

    /** GP-15: the data id of the country of the club the player holds now (cached by game and club id) */
    private String careerCountry() {
        SaveGame game = session.getGame();
        Long clubId = game == null || game.getOwner() == null ? null : game.getOwner().getCurrentClubId();
        if (game != countryGame || !java.util.Objects.equals(clubId, countryClubId)) {
            countryGame = game;
            countryClubId = clubId;
            com.rndmodgames.futtoboru.data.Club club = clubId == null ? null : game.getClubById(clubId);
            countryOf = com.rndmodgames.futtoboru.engine.country.CountryContext.of(club);
        }
        // NATARG-11: a desk-only national manager (no club) reads his side's country's words
        return countryOf != null || game == null ? countryOf
                : com.rndmodgames.futtoboru.engine.internationals.NationalJob.country(game);
    }

    /** REV65-07: the rung of the club the player holds now ("manager"), null on the base rung (1888 words stay) */
    private String careerRung() {
        SaveGame game = session.getGame();
        Long clubId = game == null || game.getOwner() == null ? null : game.getOwner().getCurrentClubId();
        com.rndmodgames.futtoboru.data.Club club = clubId == null ? null : game.getClubById(clubId);
        String rung = com.rndmodgames.futtoboru.engine.club.RoleTitles.rungOf(game, club);
        return com.rndmodgames.futtoboru.engine.club.ClubRoles.BASE.equals(rung) ? null : rung;
    }

    public void setCurrentGame(SaveGame currentGame) {
        session.setGame(currentGame);
        // W-03: the era rules follow this game's own schedule (none in Historical)
        com.rndmodgames.futtoboru.engine.era.EraRules.useGame(currentGame);
        // ARG-PLAY-4: money shows in the career country's own currency (pesos m$n in Argentina)
        com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(currentGame);
        // GP-15: the career country's own words (key@country overrides), read from the club he holds now
        com.rndmodgames.localization.LanguageModLoader.useCountrySource(this::careerCountry);
        com.rndmodgames.localization.LanguageModLoader.useRungSource(this::careerRung);
        // the game keeps the seed its database and play are drawn from, so a save can restore it (P2-5)
        if (currentGame != null && currentGame.getSeed() == null) {
            currentGame.setSeed(getSeed());
        }
    }

    /**
     * Makes a loaded game the current one (P2-5): the job managers are rebuilt so none keeps the previous game.
     * The database lookups were already bound to the loaded game by the load.
     */
    public void startLoadedGame(SaveGame loaded) {
        if (loaded.getSeed() != null) {
            setSeed(loaded.getSeed());
            DatabaseLoader.setRandom(random.fork("database"));
        }
        setCurrentGame(loaded);
        // FIX-RED2: an older save's club without a committee gets the one its first day would have made
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensureAll(loaded, randomOf(this));
        // TAC-10: a career from before the ledger gets one from the matches that still hold their sheets
        com.rndmodgames.futtoboru.engine.report.TacticLedger.backfill(loaded, randomOf(this));
        // TAC-11: an AI club without an identity (an older save) gets its usual way of playing (no dice)
        com.rndmodgames.futtoboru.engine.team.AiTactics.ensureAll(loaded);
        // D60 P6: an older save's clubs get the stature their standing signals give today (null in the save)
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(loaded,
                DatabaseLoader.getInstance().getGameData());
        // GP-09a: an older save's clubs get a chairman and an AI manager trait
        com.rndmodgames.futtoboru.engine.club.BoardTraits.ensureAll(loaded,
                DatabaseLoader.getInstance().getGameData(), randomOf(this));
        this.jobManager = null;
        this.clubStaffManager = null;
        initializeJobSystem();
    }

    public ScriptsManager getScriptsManager() {
        return scriptsManager;
    }

    public void setScriptsManager(ScriptsManager scriptsManager) {
        this.scriptsManager = scriptsManager;
    }

    public PersonGenerator getPersonGenerator() {
        return personGenerator;
    }

    public void setPersonGenerator(PersonGenerator personGenerator) {
        this.personGenerator = personGenerator;
    }

    public FuttoboruGameEngine getGameEngine() {
        return gameEngine;
    }

    public void setGameEngine(FuttoboruGameEngine gameEngine) {
        this.gameEngine = gameEngine;
    }
    
    /**
     * Initialize Job System (v1.0)
     * 
     * Called when a game is loaded or started to initialize job system managers.
     * This must be called after currentGame is set.
     */
    public void initializeJobSystem() {
        if (session.getGame() == null) {
            Log.error(Log.SYSTEM_INIT, "Futtoboru", "Cannot initialize job system: currentGame is null");
            return;
        }
        
        // Initialize Club Staff Manager
        if (clubStaffManager == null) {
            clubStaffManager = new ClubStaffManager(this);
        }
        
        // Initialize Job Manager
        if (jobManager == null) {
            jobManager = new JobManager(this, clubStaffManager);
        }
        
        Log.info(Log.SYSTEM_INIT, "Futtoboru", "Job system initialized");
    }
    
    /**
     * Get Club Staff Manager
     */
    public ClubStaffManager getClubStaffManager() {
        return clubStaffManager;
    }
    
    /**
     * Get Job Manager
     */
    /** Ground pictures (U-11): {@code art/grounds/<id>.png}, Nearest filter, whole-number scale. */
    public com.rndmodgames.futtoboru.ui.GroundArt getGroundArt() {
        return groundArt;
    }

    public JobManager getJobManager() {
        return jobManager;
    }
}