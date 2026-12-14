package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.kotcrab.vis.ui.util.ToastManager;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.watch.MatchWatchView;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.tools.SharingUtils;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Main Game Screen v1
 * 
 *  - Day of Week/Time of Day Widget
 *  - Continue Game Button
 *  - Settings Button
 *  
 *  - Main Game Area
 *      - Tab Panels for Main Game Screens
 *      - Active Main Game Screen
 *      
 *  - TODO/WIP:
 *  
 *      - Depending on the Player Role / Status / Team / Etc, the main screen buttons will be different, current model doesn't work
 * 
 * @author Geomancer86
 */
public class MainGameScreen implements Screen {

    Game game;
    Stage stage;
    SaveGame currentGame; // reference for easy access
    
    /**
     * Main Menu Manager
     */
    MainMenuManager menuManager;
    
    //
    private MainGameMenuTable mainGameMenu = null;
    private VisTable mainTable = null;
    
    //
    private ToastManager toastManager;
    
    //
    public MainGameScreen(Game parent) {
     
        this.game = parent;
            
        // set saved game for easier access
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        
        // Validate that a game is loaded
        if (this.currentGame == null) {
            Log.error(Log.UI_MENU, "MainGameScreen", "No game loaded! Cannot initialize MainGameScreen without a SaveGame.");
            throw new IllegalStateException("MainGameScreen requires a loaded SaveGame. Please start a new game or load an existing one.");
        }

        // PACE-2: compile the ECS engine in the background before the first match day of this session
        if (com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS.equals(
                com.rndmodgames.futtoboru.engine.simulation.MatchEngines.idFor(this.currentGame))) {
            com.rndmodgames.futtoboru.engine.simulation.EcsWarmUp.start();
        }

        //
        stage = new UiStage(UiScale.newViewport());

        // U-20h: the theme of the front end on the game too (its colours are read by the screens built below)
        skin = ShellSkin.acquire();
        skin.backdrop(stage);

        // Full Game Window
        gameWindowTable = new VisTable();
        gameWindowTable.setFillParent(true);
        gameWindowTable.pad(UiTheme.size("game.gap"));

        // Top Menu (save, load, settings, advance time): one panel across the top
        mainGameMenu = new MainGameMenuTable(game, stage, skin);
        if (!skin.isStock()) {
            mainGameMenu.setBackground(skin.card);
        }

        //
        gameWindowTable.add(mainGameMenu).colspan(2).growX().minWidth(UiTheme.space("none")).top() /* PT-FIX-SQUASH: the bar never widens the window's columns */.padBottom(UiTheme.size("game.gap"));
        gameWindowTable.row();

        // UX-01: the breadcrumb under the top bar: the last few pages, each one a click away
        breadcrumbBar = new com.rndmodgames.futtoboru.ui.BreadcrumbBar(i -> menuManager.goToCrumb(i));
        gameWindowTable.add(breadcrumbBar).colspan(2).growX().minWidth(UiTheme.space("none")).left()
                .padLeft(UiTheme.space("xs")).padBottom(UiTheme.size("game.gap"));
        gameWindowTable.row();

        // Takes care of Buttons Menu Dynamically
        mainTable = new VisTable(true);
        menuManager = new MainMenuManager(game, currentGame, mainTable, skin);
        
        // Set the reference to allow dynamic screen updates from the Game Engine after data changes
        FuttoboruGameEngine gameEngine = ((Futtoboru)game).getGameEngine();
        if (gameEngine != null) {
            gameEngine.setMainMenuManager(menuManager);
        } else {
            Log.error(Log.UI_MENU, "MainGameScreen", "GameEngine is null! Some features may not work correctly.");
        }
        
        /**
         * Set the reference to allow calling screen changes from the top menu
         * TODO: fix / decouple / couple the menu managers to avoid too much passing objects around
         */
        mainGameMenu.setMainMenuManager(menuManager);
        menuManager.setBreadcrumbBar(breadcrumbBar);

        // E-21f: the preview's Watch match opens the match screen over this one
        menuManager.setWatchLauncher(this::startWatch);
        menuManager.setSceneLauncher(this::startScenes);
        
        // Set the reference to allow MainMenuManager to refresh button state
        menuManager.setTopMenuTable(mainGameMenu);
        
        // U-20h: the menu as a sidebar on the left, the screen in one panel on the right
        sidebar = new VisTable();
        sidebar.top();
        if (!skin.isStock()) {
            sidebar.setBackground(skin.card);
        }
        // FIX-TOPBAR: the menu scrolls down when the window is short (960x540): its height no longer pushes the top bar
        // above the window's top edge
        com.badlogic.gdx.scenes.scene2d.ui.ScrollPane menuScroll = com.rndmodgames.futtoboru.ui.UiScroll.vertical(
                menuManager.getButtonsMenu());
        if (!skin.isStock()) {
            menuScroll.setStyle(skin.scrollBareStyle);
        }
        sidebar.add(menuScroll).top().grow().minWidth(skin.isStock() ? 0 : UiTheme.size("game.nav.w"));
        gameWindowTable.add(sidebar).top().fillY().padRight(UiTheme.size("game.gap"));

        VisScrollPane contentScroll = UiScale.newFitPane(mainTable); // U-21: the screen fits the panel, no sideways scroll (PT-A02)
        contentPanel = new VisTable();
        if (!skin.isStock()) {
            contentPanel.setBackground(skin.panel);
            contentScroll.setStyle(skin.scrollBareStyle);
        }
        contentPanel.add(contentScroll).grow();
        gameWindowTable.add(contentPanel).grow();
        mainGameMenu.setTickerHost(contentPanel); // CT-02: the Continue ticker covers the main area

        // Initialize Toast Manager
        toastManager = new ToastManager(stage);
        if (skin.isStock()) {
            toastManager.setScreenPadding((int) UiTheme.size("toast.padX"), (int) UiTheme.size("toast.padY")); // below the top menu
        } else {
            // U-20 polish: a small panel at the bottom right, over the content panel's corner, clear of the top bar
            toastManager.setAlignment(com.badlogic.gdx.utils.Align.bottomRight);
            int inset = (int) (UiTheme.size("game.gap") * 3);
            toastManager.setScreenPadding(inset, inset);
        }
        com.rndmodgames.futtoboru.tables.recruitment.SigningForm.setToaster(this::toastShort); // BUG-05
        com.rndmodgames.futtoboru.tables.recruitment.SigningForm.setOpener(
                com.rndmodgames.futtoboru.tables.widgets.MarkedText.via(menuManager)); // UXP-17
        mainGameMenu.setToaster(this::toastShort); // BUG-01: why a run stopped
        toastManager.toFront(); // TODO FIX: showing the toast in front/foreground is not priority as they are mostly for debug
        
        //
        stage.addActor(gameWindowTable);
        toastManager.toFront();
    }

    /** the game window: the top bar across, the menu on the left, the screen's panel (PT1-03: they fill the window) */
    private VisTable gameWindowTable;
    private VisTable sidebar;
    /** UX-01: the trail of pages under the top bar */
    private com.rndmodgames.futtoboru.ui.BreadcrumbBar breadcrumbBar;
    private VisTable contentPanel;

    /** CT-02 tests: the main area the Continue ticker covers */
    com.badlogic.gdx.scenes.scene2d.Actor contentPanel() {
        return contentPanel;
    }

    /** U-20h: the theme of the front end, held while the screen lives; a new theme or UI scale builds a new screen */
    private ShellSkin skin;
    
    @Override
    public void show() {
        
        // Multiplex Input Processors
        InputMultiplexer inputMultiplexer = new InputMultiplexer();
        
        // D31: after any click or key is handled, the Inbox badge counts again (answering a letter, reading one, a
        // friendly accepted or a man added all happen in a screen's listener); first, so the stage cannot swallow it
        inputMultiplexer.addProcessor(new InputAdapter() {
            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                Gdx.app.postRunnable(menuManager::refreshInboxBadge);
                return false;
            }

            @Override
            public boolean keyUp(int keycode) {
                Gdx.app.postRunnable(menuManager::refreshInboxBadge);
                return false;
            }

            /** PT1-07: the mouse's back button is Back on every in-game screen (as Esc), never under a dialog */
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (watch == null && com.rndmodgames.futtoboru.menu.BackInput.mouseGoesBack(button, isDialogOpen())) {
                    menuManager.goBack();
                    return true;
                }
                if (watch == null && com.rndmodgames.futtoboru.menu.BackInput.mouseGoesForward(button, isDialogOpen())) {
                    menuManager.goForward(); // UX-01
                    return true;
                }
                return false;
            }
        });

        // UI Stage Adapter
        inputMultiplexer.addProcessor(stage);
        
        // Add Custom Key Adapter
        InputAdapter keyboardKeysAdapter = new InputAdapter() {
            
            /**
             * WASD + Other Keys
             * 
             * TODO: customize key bindings on Settings
             */
            @Override
            public boolean keyDown(int keycode) {
                if (com.rndmodgames.futtoboru.dialogs.LoadGameDialog.isLoading()) {
                    return true; // PT1-13b: no key does anything while a save loads
                }
                switch (keycode) {
                
                /**
                 * F12 - SCREENSHOT / SCREEN CAPTURE
                 */ 
                case Keys.F12:
                    // Screenshot

                    // TODO: unhardcode screenshot folders
                    SharingUtils.screenshot();

                    // Toast TODO: add folder name to toast text
                    toastShort(LanguageModLoader.getValue("screenshot_taken"));

                    return true;

                /**
                 * F5 - QUICK SAVE (POL-13): the Save menu's path into the slot last used, refused with its why
                 */
                case Keys.F5:
                    quickSave();
                    return true;

                /**
                 * / - FIND (QOL-11): the stage has already taken the key when a text field has the focus
                 */
                case Keys.SLASH:
                    if (isDialogOpen()) {
                        return false;
                    }
                    mainGameMenu.focusFind();
                    return true;

                /**
                 * ESC - BACK (U-04b), unless a dialog is open: the dialog takes Esc as its Cancel / Close and stops it
                 * (UiDialogs, U-12), so it only gets here while a closing dialog fades out
                 */
                /**
                 * SPACE - the bar's main action (KEYS, DESK-01d): skips the result's minute ticker first, else
                 * Continue / Play match and continue / Match Result / the draw. Never while a text field has the
                 * keyboard or a dialog is open.
                 */
                case Keys.SPACE:
                    if (isDialogOpen() || isTyping()) {
                        return false;
                    }
                    if (menuManager.skipMatchTicker()) {
                        return true;
                    }
                    return mainGameMenu.pressPrimary();

                /**
                 * 1-9 - the left menu's entries in order (DESK-02), with the same guards as Space
                 */
                case Keys.NUM_1: case Keys.NUM_2: case Keys.NUM_3: case Keys.NUM_4: case Keys.NUM_5:
                case Keys.NUM_6: case Keys.NUM_7: case Keys.NUM_8: case Keys.NUM_9:
                    if (isDialogOpen() || isTyping() || mainGameMenu.isBusy()) {
                        return false;
                    }
                    return menuManager.openMenuEntryAt(keycode - Keys.NUM_0);

                case Keys.NUMPAD_1: case Keys.NUMPAD_2: case Keys.NUMPAD_3: case Keys.NUMPAD_4: case Keys.NUMPAD_5:
                case Keys.NUMPAD_6: case Keys.NUMPAD_7: case Keys.NUMPAD_8: case Keys.NUMPAD_9:
                    if (isDialogOpen() || isTyping() || mainGameMenu.isBusy()) {
                        return false;
                    }
                    return menuManager.openMenuEntryAt(keycode - Keys.NUMPAD_0);

                /**
                 * ENTER - the full-time panel's primary button (POL-27): back to the desk
                 */
                case Keys.ENTER:
                    if (isDialogOpen() || isTyping() || mainGameMenu.isBusy()) {
                        return false;
                    }
                    return menuManager.leaveMatchResult();

                case Keys.ESCAPE:
                    if (isDialogOpen()) {
                        return false;
                    }
                    return menuManager.goBack();

                /**
                 * ALT+LEFT / ALT+RIGHT - Back and Forward (UX-01), with the same guards as Space
                 */
                case Keys.LEFT: case Keys.RIGHT: {
                    boolean alt = Gdx.input.isKeyPressed(Keys.ALT_LEFT) || Gdx.input.isKeyPressed(Keys.ALT_RIGHT);
                    boolean modal = isDialogOpen();
                    boolean typing = isTyping();
                    if (com.rndmodgames.futtoboru.menu.BackInput.keyGoesBack(keycode, alt, modal, typing)) {
                        return menuManager.goBack();
                    }
                    if (com.rndmodgames.futtoboru.menu.BackInput.keyGoesForward(keycode, alt, modal, typing)) {
                        return menuManager.goForward();
                    }
                    return false;
                }

                default:
                    return false;
                }
            }
        };
        
        // Add the Keyboard Keys Adapter to Input Multiplexer
        inputMultiplexer.addProcessor(keyboardKeysAdapter);
        
        // Set multiplexer to take care of all input
        Gdx.input.setInputProcessor(inputMultiplexer);
    }

    @Override
    public void render(float delta) {

        // R-06c: a watched trial day takes the whole window until it is done
        if (scenes != null) {
            scenes.render(delta);
            if (!scenes.active()) {
                endScenes();
            }
            return;
        }

        // E-21f: a watched match takes the whole window until it ends
        if (watch != null) {
            watch.render(delta);
            if (!watch.active()) {
                endWatch();
            }
            return;
        }

        // PT1-03: a window maximized, restored or dragged whose size did not reach resize() still gets the layout
        // of its size (as MatchWatchView does, U-21)
        if (needsRefit(stage, Gdx.graphics.getWidth(), Gdx.graphics.getHeight())) {
            resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }

        // Clear blit
        UiTheme.clearScreen();

        // Draw
        stage.act();
        // U-20h: dialogs and content built or rebuilt this frame get the theme before they are drawn
        skin.dressDialogs(stage);
        skin.dressGame(stage.getRoot());
        stage.draw();
        rebuildIfStale();
    }

    /** The match screen of a watched match (E-21f), null while the game screen itself shows. */
    private MatchWatchView watch;
    private FuttoboruGameEngine.WatchSession watchSession;

    /** MD-01e: true while a watched match takes the window (the headless flow test). */
    boolean watching() {
        return watch != null;
    }

    private void startWatch(FuttoboruGameEngine.WatchSession session) {
        watchSession = session;
        watch = new MatchWatchView((Futtoboru) game, session, () -> { });
        Gdx.input.setInputProcessor(watch.input());
    }

    /** R-06c: the trial day in the scene viewer, null while the game screen itself shows. */
    private com.rndmodgames.futtoboru.match.watch.SceneWatchView scenes;

    /** R-06c: true while a trial day takes the window (tests). */
    boolean watchingScenes() {
        return scenes != null;
    }

    private void startScenes(com.rndmodgames.futtoboru.engine.recruitment.TrialDays.Session session) {
        com.rndmodgames.futtoboru.data.Club club = ((Futtoboru) game).getCurrentGame() == null ? null
                : ((Futtoboru) game).getCurrentGame().getClubById(session.day().getClub());
        com.rndmodgames.futtoboru.engine.random.RandomSource root = Futtoboru.randomOf((Futtoboru) game);
        var data = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData();
        // TS-03: the club's own ground (or a plain hired field) with the day's weather and the era look
        scenes = new com.rndmodgames.futtoboru.match.watch.SceneWatchView(session, root,
                club != null && club.getDataId() != null ? club.getDataId() : "preston-north-end",
                com.rndmodgames.futtoboru.match.watch.TrialGround.of(club, session.day().getDate(), root,
                        data == null ? null : data.era()));
        Gdx.input.setInputProcessor(scenes.input());
    }

    private void endScenes() {
        com.rndmodgames.futtoboru.match.watch.SceneWatchView ended = scenes;
        scenes = null;
        ended.dispose();
        show(); // the game screen's input again
        menuManager.updateDynamicComponents();
    }

    /** The watched match is over: record it, show its result and give the game screen its input back. */
    private void endWatch() {
        MatchWatchView ended = watch;
        FuttoboruGameEngine.WatchSession session = watchSession;
        watch = null;
        watchSession = null;
        ended.dispose();
        show(); // the game screen's input again
        menuManager.matchWatched(session);
        java.util.function.Consumer<com.rndmodgames.futtoboru.menu.MainMenuManager> link = ended.takePendingLink();
        if (link != null) { // UX-D9a: a name clicked on the full-time panel opens its page over the result
            link.accept(menuManager);
        }
    }

    @Override
    public void resize(int width, int height) {
        
        // Update viewport on resize to keep event coordinate for buttons/widgets
        UiScale.updateStageViewport(stage, width, height);
        if (watch != null) {
            watch.resize(width, height);
        }
        if (scenes != null) {
            scenes.resize(width, height);
        }
        // U-20h: a new UI scale (Auto follows the window) needs fonts and drawables made for it: the screen is built
        // again from the game session (the screen shown, its Back history and the game stay; a day being processed
        // keeps this screen until it is done)
        rebuildIfStale();
    }

    /**
     * PT1-03: true when the window is no longer the size the stage was laid out for, or the UI scale in use changed
     * (Auto follows the window); a zero size (minimized) never counts.
     */
    static boolean needsRefit(Stage stage, int width, int height) {
        if (width <= 0 || height <= 0) {
            return false;
        }
        com.badlogic.gdx.utils.viewport.Viewport viewport = stage.getViewport();
        if (viewport.getScreenWidth() != width || viewport.getScreenHeight() != height) {
            return true;
        }
        return viewport instanceof com.badlogic.gdx.utils.viewport.ScreenViewport
                && ((com.badlogic.gdx.utils.viewport.ScreenViewport) viewport).getUnitsPerPixel() != 1f / UiScale.currentScale();
    }

    /** PT1-03 tests: the stage and the parts of the game window */
    Stage stage() {
        return stage;
    }

    Actor[] windowParts() {
        return new Actor[] { gameWindowTable, mainGameMenu, sidebar, contentPanel };
    }

    /** PT1-03 tests: the skin is no longer the current theme's or UI scale's (the game builds a new screen) */
    boolean isStale() {
        return !ShellSkin.isCurrent(skin);
    }

    private boolean rebuildPosted;

    /** U-20h: builds a new game screen when the skin is no longer the current theme's or UI scale's */
    private void rebuildIfStale() {
        if (rebuildPosted || disposed || watch != null || scenes != null || ShellSkin.isCurrent(skin) || mainGameMenu.isBusy()) {
            return;
        }
        rebuildPosted = true;
        Gdx.app.postRunnable(() -> {
            if (!disposed && ((Futtoboru) game).getScreen() == this) {
                ((Futtoboru) game).changeScreen(Futtoboru.GAME_SCREEN);
            }
        });
    }

    @Override
    public void pause() {
        // TODO Auto-generated method stub
        
    }

    @Override
    public void resume() {
        // TODO Auto-generated method stub
        
    }

    @Override
    public void hide() {
        // Nothing keeps a hidden game screen (Settings, Load and Quit all build a new one), so free its stage and
        // SpriteBatch. Deferred to the next frame: hide() can run inside one of this stage's own listeners (Load).
        Gdx.app.postRunnable(this::dispose);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (watch != null) {
            watch.dispose();
            watch = null;
        }
        if (scenes != null) {
            scenes.dispose();
            scenes = null;
        }
        if (mainGameMenu != null) {
            mainGameMenu.release(); // FIX-HOME65-TABLE: no Continue worker or fail-safe outlives the screen
        }
        stage.dispose();
        ShellSkin.release(skin);
        skin = null;
    }

    private boolean disposed = false;
    
    /** @return true while a dialog (save, load, confirm) is on the stage */
    private boolean isDialogOpen() {
        if (UiDialogs.isOpenOn(stage)) {
            return true;
        }
        for (Actor actor : stage.getRoot().getChildren()) {
            if (actor instanceof Dialog && actor.isVisible()) {
                return true;
            }
        }
        return false;
    }

    /** POL-13: F5. Package-private for the tests. */
    void quickSave() {
        com.rndmodgames.futtoboru.system.SaveGame save = currentGame;
        String why = com.rndmodgames.futtoboru.menu.QuickSave.refusalKey(save, watch != null || scenes != null,
                isDialogOpen(), com.rndmodgames.futtoboru.menu.QuickSave.saving(),
                mainGameMenu.isBusy());
        if (why != null) {
            toastShort(com.rndmodgames.futtoboru.menu.QuickSave.refusalLine(why));
            return;
        }
        if (((Futtoboru) game).getGameEngine() != null) {
            ((Futtoboru) game).getGameEngine().settleInterval(); // as the Save menu does (MATCH-02)
        }
        com.rndmodgames.futtoboru.menu.QuickSave.run(((Futtoboru) game).getSession(), stage, this::toastShort);
    }

    /** @return true while a text field has the keyboard (Space is a character there) */
    private boolean isTyping() {
        Actor focus = stage.getKeyboardFocus();
        return focus instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField
                || focus instanceof com.kotcrab.vis.ui.widget.VisTextField;
    }

    // Toasts
    /**
     * Displays short toast
     */
    public void toastShort(String text) {

        if (skin != null && skin.toastStyle != null) {
            // U-20 polish: the theme's panel and small text instead of VisUI's grey box
            VisTable content = new VisTable();
            content.add(new com.badlogic.gdx.scenes.scene2d.ui.Label(text, skin.smallTextStyle)).left();
            toastManager.show(new com.kotcrab.vis.ui.widget.toast.Toast(skin.toastStyle, content), 5);
        } else {
            toastManager.show(text, 5);
        }
        
        //
        toastManager.toFront();
    }
}