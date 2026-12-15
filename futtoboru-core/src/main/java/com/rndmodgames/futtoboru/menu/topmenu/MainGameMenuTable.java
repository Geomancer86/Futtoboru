package com.rndmodgames.futtoboru.menu.topmenu;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Timer;
import com.kotcrab.vis.ui.widget.BusyBar;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.dialogs.SaveGameDialog;
import com.rndmodgames.futtoboru.engine.AutoAdvanceStop;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.messages.AwaySummary;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.UnsavedProgress;
import com.rndmodgames.futtoboru.screens.SettingsScreen;
import com.rndmodgames.futtoboru.tables.widgets.CurrentDateAndTimeWidget;
import com.rndmodgames.localization.LanguageModLoader;

import java.util.function.BooleanSupplier;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Top Game Menu Table
 * 
 * TODO:
 * 
 * @author Geomancer86
 */
public class MainGameMenuTable extends VisTable {

    //
    Game game;
    
    // Main Menu Manager reference to switch screens / etc
    private MainMenuManager mainMenuManager = null;
    
    /**
     * Dialogs
     */
    private SaveGameDialog saveGameDialog = null;
    private LoadGameDialog loadGameDialog = null;
    
    /**
     * Dynamic Main Game Menu table
     */
    private VisTable dynamicMainGameMenuTable = null;   
    
    /**
     * Screen Components
     */
    VisTable mainButtonContainer = new VisTable(true);
    VisTextButton continueGameButton = new VisTextButton(LanguageModLoader.getValue("continue_game"));
    /** Q-02: advances day by day until something needs the player; shows Stop while it runs */
    VisTextButton continueToEventButton = new VisTextButton(LanguageModLoader.getValue("continue_to_event"));
    VisTextButton matchPreviewButton = new VisTextButton(LanguageModLoader.getValue("match_preview"));
    VisTextButton matchResultButton = new VisTextButton(LanguageModLoader.getValue("match_result"));
    /** PT1-05: "Match preview" beside Match Result on match day, so the preview is reachable from any screen */
    VisTextButton previewAgainButton = new VisTextButton(LanguageModLoader.getValue("match_preview"));
    /** DESK-01d: match day in one press: the match is played, the day goes on and the result is told by the ticker */
    VisTextButton playAndContinueButton = new VisTextButton(LanguageModLoader.getValue("play_match_and_continue"));
    VisTextButton drawButton = new VisTextButton(LanguageModLoader.getValue("mandatory_draw"));  // Mandatory draw button
    private boolean drawButtonWired;
    /** NAT-19: the player's international is today: opens its match screen */
    VisTextButton nationalMatchButton = new VisTextButton(LanguageModLoader.getValue("nat19_topbar_button"));
    private boolean nationalMatchWired;
    /** FIX-SUCCESSION-CHOICE: opens the full-screen succession choice (or the career summary) */
    VisTextButton successionButton = new VisTextButton(LanguageModLoader.getValue("succession_topbar_button"));
    /** UX-01: returns to the page Back left (Alt+Right, the mouse's forward button) */
    VisTextButton forwardButton = new VisTextButton(LanguageModLoader.getValue("nav_forward"));
    VisTextButton backButton = new VisTextButton(LanguageModLoader.getValue("back"));  // U-04b: Back on drill-down screens (also Esc)
    BusyBar processingBusyBar = new BusyBar();  // Progress indicator during game processing
    
    /**
     * Busy from the moment a Continue click is accepted until the day advance has finished and the UI has been
     * refreshed (PT1-13: presses refused meanwhile, "Working..." after 150 ms, the ECS match outcomes off the render
     * thread). Only touched on the render thread (input, libGDX Timer tasks and act() all run there).
     */
    private final BusyWork busy = new BusyWork();
    /** CT-01: what the Continue in progress is doing; the engine's day loop posts to it, act() reads it. */
    private final com.rndmodgames.futtoboru.engine.ContinueProgress progress = new com.rndmodgames.futtoboru.engine.ContinueProgress();

    /** CT-02: the ticker panel over {@link #tickerHost} while a Continue runs (null otherwise) */
    private ContinueTickerPanel ticker;
    /** CT-02: the main area the ticker covers (the screen sets it) */
    private Actor tickerHost;
    /** CT-02: the target line of the run in progress */
    private String tickerTarget = "";
    /** CT-02: the sink's sequence number at the start of the run (the feed starts after it) */
    private long tickerFromSeq;

    /** CT-02: the main area the ticker panel sits over */
    public void setTickerHost(Actor host) {
        this.tickerHost = host;
    }

    /** CT-02: the ticker on show now, or null */
    public ContinueTickerPanel tickerPanel() {
        return ticker;
    }

    /** PT1-13: swallows every touch on the stage while busy, except the Stop of a "Continue to next event" run. */
    private final Actor inputShield = new Actor() {
        private final com.badlogic.gdx.math.Vector2 point = new com.badlogic.gdx.math.Vector2();

        @Override
        public Actor hit(float x, float y, boolean touchable) {
            if (autoAdvancing && continueToEventButton.getStage() != null) {
                localToStageCoordinates(point.set(x, y));
                continueToEventButton.stageToLocalCoordinates(point);
                if (continueToEventButton.hit(point.x, point.y, touchable) != null) {
                    return null; // the Stop button below the shield takes the press
                }
            }
            return this;
        }
    };

    /**
     * Fail-safe timeout in milliseconds
     * If processing takes longer than this, we assume it's stuck and reset the state
     */
    private static final long PROCESSING_FAILSAFE_TIMEOUT_MS = 15000; // 15 seconds
    
    /**
     * Timer task for failsafe reset
     */
    private Timer.Task failsafeTask = null;
    
    /**
     * The continue button's click listener (attached once, for the lifetime of the table)
     */
    private ContinueClickListener continueButtonListener = null;

    /** Q-02: "Continue to next event" is running (render thread only) */
    private boolean autoAdvancing = false;
    /** Q-02: Stop was pressed; the run ends after the day in progress */
    private boolean autoStopRequested = false;
    /** Q-02: important unread items and application answers present when the run started */
    private java.util.Set<Object> autoBaseline = null;
    private int autoDays = 0;
    /** Q-02: safety cap, a season is far shorter */
    private static final int AUTO_MAX_DAYS = 400;
    
    CurrentDateAndTimeWidget dateTimeWidget = null;
    
    /** U-20h: the theme the bar is drawn in */
    private final ShellSkin skin;

    /**
     * U-20h: the top bar on a panel: Back, the club badge and name on the left; the date (heading font), the Options box
     * and the one action button (the primary) with the busy bar under it on the right.
     */
    public MainGameMenuTable(Game game, Stage stage, ShellSkin skin) {

        super(true);
        pad(UiTheme.space("xs"));

        //
        this.game = game;
        this.skin = skin;
        
        /**
         * Open Options Drop Down Menu Button/SelectBox -
         */
        final VisSelectBox<String> gameSettingsSelectBox = new VisSelectBox<>();
        
        gameSettingsSelectBox.setItems(LanguageModLoader.getValue("options"),
                                       LanguageModLoader.getValue("save_game"),
                                       LanguageModLoader.getValue("load_game"),
                                       LanguageModLoader.getValue("holiday_option"), // S2-HOLIDAY
                                       LanguageModLoader.getValue("settings"),
                                       LanguageModLoader.getValue("quit_to_menu"),
                                       LanguageModLoader.getValue("quit_to_desktop"));
        
        gameSettingsSelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {

                int selectedOptionIndex = gameSettingsSelectBox.getSelectedIndex();

                /**
                 * Clear the selection first: the box keeps showing "Options" whatever was picked
                 */
                gameSettingsSelectBox.setSelectedIndex(OPTION_NONE);

                runOption(selectedOptionIndex, stage);
            }
        });
        
        /**
         * Current Date & Time Widget
         */
        dateTimeWidget = new CurrentDateAndTimeWidget(game);

        /**
         * Continue Game Button
         * 
         * One listener, attached once and kept. It fires only on a completed click (press and release
         * over the button, so dragging away cancels), ignores clicks while a day advance is in progress
         * or the button is disabled, and swallows the second click of a double-click (P2-1).
         * See ContinueClickListener.
         */
        continueButtonListener = new ContinueClickListener(
                () -> busy.busy() || continueGameButton.isDisabled(),
                this::startContinueGame);
        continueGameButton.addListener(continueButtonListener);
        continueToEventButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (autoAdvancing) {
                    autoStopRequested = true;
                    continueToEventButton.setDisabled(true);
                    Log.info(Log.UI_MENU, "MainGameMenuTable", "Continue to next event: Stop requested");
                } else if (!busy.busy() && !continueToEventButton.isDisabled() && !continueGameButton.isDisabled()) {
                    startAutoAdvance();
                }
            }
        });
        
        /**
         * Match Preview Button
         */
        matchPreviewButton.addCaptureListener(new InputListener() {

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {

                //
                matchPreview();
            }
        });
        // PT1-05: on match day, after the preview, the preview stays one click away beside Match Result
        previewAgainButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                matchPreview();
            }
        });

        playAndContinueButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                playMatchAndContinue();
            }
        });

        /**
         * Match Result Button
         */
        matchResultButton.addCaptureListener(new InputListener() {

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {

                //
                matchResult();
            }
        });
        
        moreButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                showMoreMenu();
            }
        });
        // dynamic main button
        setMainContainerButton();
        
        // dynamic menu table
        dynamicMainGameMenuTable = new VisTable(true);

        // Back: shown while the menu manager has a screen to go back to
        backButton.setVisible(false);
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (mainMenuManager != null) {
                    mainMenuManager.goBack();
                }
            }
        });
        // U-20 polish: the club block first, so its left edge stays put; Back comes after it when there is a screen to
        // go back to (it used to sit in front, its space kept while hidden, which indented the club)
        dynamicMainGameMenuTable.add(clubIdentity()).left();
        dynamicMainGameMenuTable.add(backButton).left().padLeft(UiTheme.space("md"));
        // UX-01: Forward beside Back, shown while Back has left a page to return to
        forwardButton.setVisible(false);
        forwardButton.setName("nav-forward");
        backButton.setName("nav-back");
        forwardButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (mainMenuManager != null) {
                    mainMenuManager.goForward();
                }
            }
        });
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(backButton, "nav_back_tip");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(forwardButton, "nav_forward_tip");
        forwardCell = dynamicMainGameMenuTable.add(forwardButton).left();
        setForwardButtonVisible(false);

        add(dynamicMainGameMenuTable).expandX().left();
        
        // Settings SelectBox & Continue Game Button
        VisTable rightMenu = new VisTable(true);
        
        // Container for button and progress bar (stacked vertically)
        VisTable buttonAndProgressContainer = new VisTable(true);
        // PT-E06: the busy bar overlays the bottom edge of the buttons, so it adds no height: the row stays level
        com.badlogic.gdx.scenes.scene2d.ui.Stack buttonStack = new com.badlogic.gdx.scenes.scene2d.ui.Stack();
        buttonStack.add(mainButtonContainer);
        buttonAndProgressContainer.add(buttonStack).center().row();
        
        // Add BusyBar directly below button (hidden by default)
        if (!skin.isStock()) {
            processingBusyBar = new BusyBar(skin.busyBarStyle); // U-20 polish: a thin accent segment
        }
        processingBusyBar.setVisible(false);
        processingBusyBar.setWidth(UiTheme.size("busybar.w"));
        com.badlogic.gdx.scenes.scene2d.ui.Container<BusyBar> busyBarBox = new com.badlogic.gdx.scenes.scene2d.ui.Container<>(processingBusyBar);
        busyBarBox.fillX();
        busyBarBox.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        buttonAndProgressContainer.add(busyBarBox).growX().height(UiTheme.size("busybar.h")); // QOL2-U1: below the text, not through it
        
        refreshFacts();
        rightMenu.add(facts).right().center().padRight(UiTheme.space("md"));
        findBox = new com.rndmodgames.futtoboru.tables.main.FindBox((Futtoboru) game, stage, () -> mainMenuManager);
        rightMenu.add(findBox).right().center().padRight(UiTheme.space("md"));
        rightMenu.add(dateTimeWidget).right().center().padRight(UiTheme.space("md"));
        rightMenu.add(gameSettingsSelectBox).right().center();
        rightMenu.add(buttonAndProgressContainer).right().center();

        //
        add(rightMenu).expandX().right();

        // POL-26: why Continue stopped, one line under the bar's right half; a click opens its item
        row();
        stopLine.setAlignment(com.badlogic.gdx.utils.Align.right);
        stopLine.setEllipsis(true);
        stopLine.setColor(UiTheme.color("state.warning"));
        stopLine.setName("stop-line");
        stopLine.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                openStopItem();
            }
        });
        stopCell = add(stopLine).colspan(2).growX().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero).right()
                .height(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
        stopLine.setVisible(false);

        // U-20h: the ranks of the bar's buttons (the walker gives every other widget the theme)
        dateTimeWidget.dress(skin);
        skin.quiet(backButton);
        skin.quiet(forwardButton);
        // QOL2-U1: every action button has the same bordered look (plain), whichever is the primary one
        skin.dressGame(this);
    }

    /** QOL-11: the Find box (the key / focuses it) */
    private com.rndmodgames.futtoboru.tables.main.FindBox findBox;

    /** QOL-11: put the cursor in the Find box */
    public void focusFind() {
        findBox.focus();
    }

    /** U-20h: the club's badge (initials) and name, the owner under it; the owner alone without a club */
    private Table clubIdentity() {
        refreshIdentity();
        return identity;
    }

    private final VisTable identity = new VisTable();

    /** U-20h: the badge and name again (a new post, a dismissal) */
    public void refreshIdentity() {
        identity.clearChildren();
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save != null ? save.getCurrentClub() : null;
        String owner = save != null ? fullName(save.getOwner()) : null; // U-20 polish: "Test Manager", not "Test"
        String title = club != null && club.getName() != null ? club.getName() : owner;
        if (title == null) {
            return;
        }
        float size = UiTheme.size("game.badge");
        identity.add(skin.badge(com.rndmodgames.futtoboru.screens.MenuScreen.initials(title), skin.headingStyle, size))
                .size(size).padRight(UiTheme.space("sm"));
        VisTable names = new VisTable();
        names.defaults().left();
        // PT1-03: a long club name ends in "..." before the top bar runs past the window at 1280x720
        Label titleLabel = new WrapLabel(title, skin.headingTextStyle);
        titleLabel.setEllipsis(true);
        names.add(titleLabel).minWidth(UiTheme.size("col.short")).growX().row();
        ownerLabel = null;
        if (club != null && owner != null) {
            ownerLabel = new WrapLabel(ownerLine(owner, com.rndmodgames.futtoboru.engine.club.RoleTitles.shownFor(save,
                    club, save.getOwner())), skin.smallDimStyle);
            ownerLabel.setName("topbar-owner");
            ownerLabel.setEllipsis(true);
            names.add(ownerLabel).minWidth(UiTheme.size("col.short")).growX().row();
        }
        identity.add(names).left().growX();
    }

    /** MGR-03: the owner's line under the club, his name and his post by the club's rung today */
    private Label ownerLabel;

    /** MGR-03 (D73): "Test Manager, Secretary-manager": the owner and the title of his club's rung */
    public static String ownerLine(String owner, String title) {
        return title == null || title.isEmpty() ? owner : LanguageModLoader.format("topbar_owner_title", owner, title);
    }

    /** MGR-03: the owner line again after a day (his club may have reached a new rung) */
    private void refreshOwnerLine() {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save != null ? save.getCurrentClub() : null;
        String owner = save != null ? fullName(save.getOwner()) : null;
        if (ownerLabel != null && club != null && owner != null) {
            String line = ownerLine(owner,
                    com.rndmodgames.futtoboru.engine.club.RoleTitles.shownFor(save, club, save.getOwner()));
            if (!line.contentEquals(ownerLabel.getText())) {
                ownerLabel.setText(line);
            }
        }
    }

    /** DESK-02: the balance and the next fixture, the two facts looked up most often */
    private final VisTable facts = new VisTable();
    private final Label balanceLabel = new com.kotcrab.vis.ui.widget.VisLabel("");
    private final Label fixtureLabel = new com.kotcrab.vis.ui.widget.VisLabel("");

    /** QOL2-U1 tests: the balance line and the next-fixture line */
    public Label balanceLine() {
        return balanceLabel;
    }

    public Label fixtureLine() {
        return fixtureLabel;
    }

    /** DESK-02: the balance and "Sat 15 Sep v Accrington (H)" again (after each day, a match, a new post) */
    public void refreshFacts() {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save != null ? save.getCurrentClub() : null;
        if (facts.getChildren().size == 0) {
            facts.defaults().right();
            fixtureLabel.setAlignment(com.badlogic.gdx.utils.Align.right);
            balanceLabel.setAlignment(com.badlogic.gdx.utils.Align.right);
            // PT1-03: full width when the window has room, narrower (long names end in "...") before the top bar
            // runs past the window at 1280x720
            // PT-FIX-SQUASH: on a match day the bar's buttons are wider (Preview + Play and continue); the facts give
            // way first, or the bar asked for more than the window and pushed the whole screen out of it
            // QOL2-U1: the balance and the date never truncate: the cell is as wide as its text; the club name gives way first
            facts.add(balanceLabel).right().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.prefWidth).row();
            facts.add(fixtureLabel).right().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.prefWidth);
        }
        facts.setVisible(club != null);
        if (club == null) {
            return;
        }
        java.math.BigDecimal balance = club.getClubBalance();
        balanceLabel.setText(LanguageModLoader.format("topbar_balance",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, balance))); // ECO-06: the books, in the club's own money
        balanceLabel.setColor(UiTheme.color(balance != null && balance.signum() < 0 ? "state.negative" : "text.primary"));
        com.rndmodgames.futtoboru.tables.main.HomeDashboard.Fixture next =
                com.rndmodgames.futtoboru.tables.main.HomeDashboard.nextFixture(save, club, save.getGameDate());
        String fixture;
        if (next == null) {
            fixture = LanguageModLoader.getValue("topbar_no_fixture");
        } else {
            String opponent = next.opponent() != null ? barName(next.opponent())
                    : LanguageModLoader.getValue("dashboard_opponent_tbd");
            fixture = LanguageModLoader.format("topbar_next_fixture",
                    com.rndmodgames.localization.GameFormat.date(next.date(), "topbar_date_pattern"), opponent,
                    LanguageModLoader.getValue(next.home() ? "topbar_home" : "topbar_away"));
        }
        fixtureLabel.setText(fixture);
        fixtureLabel.setColor(UiTheme.color(next != null && next.daysUntil() <= 1 ? "state.warning" : "text.secondary"));
    }

    /** FIX-ARG-MATCHDAY: the longest opponent name the next-fixture fact shows whole */
    static final int FIXTURE_NAME_MAX = 20;

    /**
     * FIX-ARG-MATCHDAY: the opponent as the top bar's fact names it: whole up to {@link #FIXTURE_NAME_MAX} letters,
     * else cut at a word and ended with "...". "Buenos Aires English High School" pushed Match Preview off the bar on
     * match day (into the "..." menu, where the season tour never looks), so the run stood still.
     */
    static String barName(String name) {
        if (name == null || name.length() <= FIXTURE_NAME_MAX) {
            return name;
        }
        int cut = FIXTURE_NAME_MAX;
        if (name.charAt(cut) != ' ') {
            int space = name.lastIndexOf(' ', cut);
            if (space > FIXTURE_NAME_MAX / 2) {
                cut = space;
            }
        }
        return name.substring(0, cut).trim() + "...";
    }

    /** the person's first and last name, or null */
    static String fullName(com.rndmodgames.futtoboru.data.Person person) {
        if (person == null) {
            return null;
        }
        String name = ((person.getName() != null ? person.getName() : "") + " "
                + (person.getLastname() != null ? person.getLastname() : "")).trim();
        return name.isEmpty() ? null : name;
    }

    /**
     * FIX-HOME65-TABLE: the screen that owns this bar is disposed: the fail-safe timer is cancelled and the day's
     * worker thread stops, so nothing of this bar runs on after it (a later screen, or a later test in the same JVM).
     */
    public void release() {
        if (failsafeTask != null) {
            failsafeTask.cancel();
            failsafeTask = null;
        }
        busy.shutdown();
        autoAdvancing = false;
        autoStopRequested = false;
    }

    /** U-20h: true while a day is processed (the screen is not rebuilt meanwhile) */
    public boolean isBusy() {
        return busy.busy() || autoAdvancing || com.rndmodgames.futtoboru.system.save.SaveJob.worldFrozen();
    }
    
    /** Options select box entries, in the order they are listed (U-04d). */
    static final int OPTION_NONE = 0;
    static final int OPTION_SAVE = 1;
    static final int OPTION_LOAD = 2;
    /** S2-HOLIDAY: "Let the committee run the club..." */
    static final int OPTION_HOLIDAY = 3;
    static final int OPTION_SETTINGS = 4;
    static final int OPTION_QUIT_TO_MENU = 5;
    static final int OPTION_QUIT_TO_DESKTOP = 6;

    /**
     * Runs one Options entry (U-04d): Save and Settings at once; Load and both Quits first ask what to do with
     * unsaved progress (see {@link #confirmUnsavedProgress}).
     */
    private void runOption(int option, Stage stage) {

        Futtoboru futtoboru = (Futtoboru) game;

        switch (option) {

        case OPTION_SAVE:
            showSaveDialog(stage, null);
            break;

        case OPTION_LOAD:
            confirmUnsavedProgress(stage, () -> {
                if (loadGameDialog == null) {
                    loadGameDialog = new LoadGameDialog(game);
                }
                UiDialogs.show(stage, loadGameDialog);
            });
            break;

        case OPTION_HOLIDAY:
            openHoliday(stage);
            break;

        case OPTION_SETTINGS:
            // the game stays in memory; Settings' Back (or Esc) returns to this game on the same screen
            Gdx.app.postRunnable(() -> futtoboru.setScreen(new SettingsScreen(game, Futtoboru.GAME_SCREEN)));
            break;

        case OPTION_QUIT_TO_MENU:
            confirmUnsavedProgress(stage, () -> Gdx.app.postRunnable(() -> futtoboru.changeScreen(Futtoboru.MENU_SCREEN)));
            break;

        case OPTION_QUIT_TO_DESKTOP:
            confirmUnsavedProgress(stage, () -> Gdx.app.exit());
            break;

        default:
            // OPTION_NONE: the "Options" title itself
            break;
        }
    }

    /**
     * S2-HOLIDAY: the "Let the committee run the club until..." dialog; Hand over starts the holiday, played day by day
     * under a progress dialog (Stop / Esc between days). At the end the inbox opens on the summary letter.
     */
    private void openHoliday(Stage stage) {
        Futtoboru futtoboru = (Futtoboru) game;
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        if (busy.busy() || autoAdvancing || save == null || save.getCurrentClub() == null || save.getGameDate() == null) {
            return;
        }
        // ARG-PLAY-8 (D71 Q5): the jump ahead to the next milestone (a league's founding, the first League match)
        com.rndmodgames.futtoboru.system.DatabaseLoader db = futtoboru.getSession().database();
        com.rndmodgames.futtoboru.engine.holiday.Milestones.Milestone milestone = db == null ? null
                : com.rndmodgames.futtoboru.engine.holiday.Milestones.next(save, db.getFoundedLeagues(),
                        db::getCompetitionByDataId, save.getGameDate().toLocalDate());
        UiDialogs.show(stage, new CommitteeHolidayDialog(save.getGameDate().toLocalDate(), milestone, (until, picked) -> {
            if (busy.busy() || !beginBusy()) {
                return;
            }
            com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday holiday = futtoboru.getGameEngine()
                    .startHoliday(until, picked);
            continueGameButton.setDisabled(true);
            setMainContainerButton();
            inputShield.remove(); // the progress dialog is modal and keeps its Stop
            UiDialogs.show(stage, new CommitteeHolidayProgress(holiday, save, this::holidayDone));
        }));
    }

    /** S2-HOLIDAY: back from the holiday: the bar refreshed, the inbox open on the summary letter. */
    private void holidayDone(com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday holiday) {
        dateTimeWidget.updateDynamicComponents();
        resetProcessingState("Committee holiday over: " + holiday.end());
        if (mainMenuManager == null) {
            return;
        }
        mainMenuManager.updateDynamicComponents();
        mainMenuManager.setActiveMainScreen(GameScreenId.INBOX);
        com.rndmodgames.futtoboru.data.Message letter = holiday.letter();
        if (letter != null) {
            Timer.schedule(new Timer.Task() { // after the inbox has been shown, as the draw letter does
                @Override
                public void run() {
                    com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inbox = mainMenuManager.getInboxScreenTable();
                    if (inbox != null) {
                        inbox.selectMessage(letter);
                    }
                }
            }, 0.1f);
        }
    }

    /** Shows the P2-5 save dialog; {@code afterSave} runs once after a successful save. */
    private void showSaveDialog(Stage stage, Runnable afterSave) {
        // MATCH-02: a match waiting at the interval is recorded on its standing order before it is saved
        if (((Futtoboru) game).getGameEngine() != null) {
            ((Futtoboru) game).getGameEngine().settleInterval();
        }
        if (saveGameDialog == null) {
            /**
             * Pass the reference to the Continue Game button so we can enable that after saving the game once
             */
            saveGameDialog = new SaveGameDialog(((Futtoboru) (game)).getSession(), continueGameButton);
        }
        saveGameDialog.showThen(stage, afterSave);
    }

    /**
     * Runs {@code action} at once when the game has no unsaved progress. Otherwise asks first:
     * Save First (save dialog, then the action), Don't Save (the action), or Cancel.
     */
    private void confirmUnsavedProgress(Stage stage, Runnable action) {

        if (!((Futtoboru) game).getSession().progress().isUnsaved(((Futtoboru) game).getSession().getGame())) {
            action.run();
            return;
        }

        UiDialogs.confirm(stage,
                LanguageModLoader.getValue("unsaved_progress"),
                LanguageModLoader.getValue("unsaved_progress_text"),
                new String[] { LanguageModLoader.getValue("save_first"),
                               LanguageModLoader.getValue("discard_progress"),
                               LanguageModLoader.getValue("cancel") },
                new Integer[] { CONFIRM_SAVE_FIRST, CONFIRM_DISCARD, CONFIRM_CANCEL },
                CONFIRM_CANCEL, // Esc = Cancel, never Do Not Save
                result -> {
                    if (result == CONFIRM_SAVE_FIRST) {
                        showSaveDialog(stage, action);
                    } else if (result == CONFIRM_DISCARD) {
                        action.run();
                    }
                });
    }

    private static final int CONFIRM_SAVE_FIRST = 1;
    private static final int CONFIRM_DISCARD = 2;
    private static final int CONFIRM_CANCEL = 3;

    /**
     * Sets the Main Button depending on the state of the game
     */
    public void setMainContainerButton() {

        // get next action from game engine
        refreshFacts(); // DESK-02: a day, a match or a draw may change the balance or the next fixture
        refreshOwnerLine(); // MGR-03: a day may bring his club to a new rung
        refreshStopLine(); // POL-26
        int nextGameAction = ((Futtoboru)(game)).getGameEngine().getNextGameAction();
        
        Log.info(Log.UI_MENU, "SETTING NEXT GAME ACTION BUTTON: " + nextGameAction);
        
        shown.clear();
        
        switch(nextGameAction) {
        
        //
        case FuttoboruGameEngine.CONTINUE_GAME_ACTION:
            
            // Set continue game button
            // Preserve disabled state if processing
            if (busy.busy()) {
                continueGameButton.setDisabled(true);
            } else {
                continueGameButton.setDisabled(false);
            }
            continueToEventButton.setText(autoAdvancing ? LanguageModLoader.getValue("continue_to_event_stop") : LanguageModLoader.getValue("continue_to_event"));
            continueToEventButton.setDisabled(autoAdvancing ? autoStopRequested : busy.busy());
            setActions(continueGameButton, continueGameButton, continueToEventButton);

            break;

        case FuttoboruGameEngine.MATCH_PREVIEW_ACTION:

            // Set match preview button
            playAndContinueButton.setDisabled(busy.busy());
            setActions(playAndContinueButton, matchPreviewButton, playAndContinueButton);
            
            break;
            
        case FuttoboruGameEngine.DRAW_ACTION:
            
            // Set draw button (mandatory - blocks time advancement)
            // Button text: "INBOX -> DRAW"
            drawButton.setDisabled(false);  // Enable button
            
            // Q-01: one ChangeListener (the screen harness's assertButtonsListen sees it; the old capture listener
            // worked but looked unwired); added once
            if (!drawButtonWired) {
                drawButtonWired = true;
                drawButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        openMandatoryDraw();
                    }
                });
            }

            setActions(drawButton, drawButton);
            
            break;
            
        case FuttoboruGameEngine.NATIONAL_MATCH_ACTION:
            // NAT-19: the player's international is today; Continue waits until it is played
            if (!nationalMatchWired) {
                nationalMatchWired = true;
                nationalMatchButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (mainMenuManager != null) {
                            mainMenuManager.openNationalMatch();
                        }
                    }
                });
            }
            setActions(nationalMatchButton, nationalMatchButton);
            break;

        case FuttoboruGameEngine.SUCCESSION_ACTION:
            // FIX-SUCCESSION-CHOICE: the player's man is going; nothing moves on until he chooses
            if (successionButton.getListeners().size <= 1) {
                successionButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        openSuccessionChoice();
                    }
                });
            }
            setActions(successionButton, successionButton);
            openSuccessionChoice();
            break;

        default:
            Log.warn(Log.UI_MENU, "GAME ACTION " + nextGameAction + " NOT IMPLEMENTED!");
            rebuildActions();
        }
    }

    /**
     * FIX-SUCCESSION-CHOICE: the full-screen choice over the whole stage (once): carry on as one of the committee's
     * men, or end the career on its summary. Opened by itself when the engine waits on it.
     */
    public void openSuccessionChoice() {
        Stage stage = getStage();
        if (stage == null || stage.getRoot().findActor(
                com.rndmodgames.futtoboru.tables.person.SuccessionChoiceScreen.NAME) != null) {
            return;
        }
        Futtoboru futtoboru = (Futtoboru) game;
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        if (save == null || save.getSuccession() == null) {
            return;
        }
        stage.addActor(new com.rndmodgames.futtoboru.tables.person.SuccessionChoiceScreen(save, futtoboru.random(),
                futtoboru.getGameEngine().getMessageManager(), () -> {
                    if (mainMenuManager != null) {
                        mainMenuManager.openDesk();
                    }
                    setMainContainerButton();
                }, () -> confirmUnsavedProgress(stage,
                        () -> Gdx.app.postRunnable(() -> futtoboru.changeScreen(Futtoboru.MENU_SCREEN)))));
    }

    /** Q-01 / PT1-08: "Make the draw" (the bar's one main button, or Space): opens the draw, or makes it there. */
    private void openMandatoryDraw() {
        Log.info(Log.UI_MENU, "MainGameMenuTable: INBOX -> DRAW button clicked");

        // PT1-08: one main button: on the draw screen it makes the whole draw; once the draw is shown the button is
        // Continue again (the draw screens mark the letter done)
        if (mainMenuManager != null && mainMenuManager.drawAllOnScreen()) {
            return;
        }
        
        if (mainMenuManager != null) {
            // Find the mandatory draw message and navigate to draw screen
            // Check both getAllMessages() (already delivered) and scheduledMessages (not yet delivered)
            com.rndmodgames.futtoboru.system.SaveGame currentGame = 
                ((Futtoboru)(game)).getSession().getGame();
            
            com.rndmodgames.futtoboru.data.Message messageToProcess = null;
            java.time.LocalDateTime currentDate = currentGame != null ? currentGame.getGameDate() : null;
            
            // First check getAllMessages() for already delivered messages
            if (currentGame != null && currentGame.getAllMessages() != null) {
                for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
                    if (message != null) {
                        boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                        boolean isUnread = message.getIsRead() == null || !message.getIsRead();
                        String messageType = message.getMessageType();
                        
                        if (isMandatory && isUnread && 
                            messageType != null && 
                            (messageType.equals("LEAGUE_DRAW") || 
                             messageType.equals("CUP_DRAW") ||
                             messageType.equals("FIXTURE_DRAW"))) {
                            messageToProcess = message;
                            Log.info(Log.UI_MENU, "MainGameMenuTable: Found mandatory draw message in getAllMessages: " + message.getTitle());
                            break;
                        }
                    }
                }
            }
            
            // If not found in getAllMessages(), check scheduledMessages for ANY mandatory draw messages
            // When user clicks INBOX->DRAW button, we deliver the message regardless of scheduled date
            // This allows the user to perform the draw even if the message was scheduled for a future date
            if (messageToProcess == null && currentGame != null && currentGame.getScheduledMessages() != null) {
                for (com.rndmodgames.futtoboru.data.Message message : currentGame.getScheduledMessages()) {
                    if (message != null) {
                        boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                        String messageType = message.getMessageType();
                        
                        // Deliver ANY mandatory draw message when button is clicked, regardless of scheduled date
                        // This ensures the user can access the draw screen when the button is shown
                        if (isMandatory && 
                            messageType != null && 
                            (messageType.equals("LEAGUE_DRAW") || 
                             messageType.equals("CUP_DRAW") ||
                             messageType.equals("FIXTURE_DRAW"))) {
                            // Message is scheduled but not yet delivered - deliver it now so user can access draw screen
                            if (((Futtoboru)(game)).getGameEngine() != null &&
                                ((Futtoboru)(game)).getGameEngine().getMessageManager() != null) {
                                Log.info(Log.UI_MENU, "MainGameMenuTable: Found scheduled mandatory draw message, delivering: " + message.getTitle() + 
                                    " (scheduled: " + message.getScheduledDate() + ", current: " + currentDate + ")");
                                ((Futtoboru)(game)).getGameEngine().getMessageManager().deliverMessage(message);
                                messageToProcess = message;
                                break;
                            }
                        }
                    }
                }
            }
            
            // Process the message if found
            if (messageToProcess != null) {
                String messageType = messageToProcess.getMessageType();
                
                Log.info(Log.UI_MENU, "MainGameMenuTable: Found mandatory draw message: " + messageToProcess.getTitle());
                
                // Handle CUP_DRAW separately
                if ("CUP_DRAW".equals(messageType)) {
                    Log.info(Log.UI_MENU, "MainGameMenuTable: Found mandatory cup draw message");
                    mainMenuManager.setActiveMainScreen(GameScreenId.CUP_DRAW);
                    return;
                }
                
                // Handle LEAGUE_DRAW and FIXTURE_DRAW
                if ("LEAGUE_DRAW".equals(messageType) || "FIXTURE_DRAW".equals(messageType)) {
                    // Get league ID from actionData
                    if (messageToProcess.getActionData() instanceof Long) {
                        Long leagueId = (Long) messageToProcess.getActionData();
                        Log.info(Log.UI_MENU, "MainGameMenuTable: League ID from actionData: " + leagueId);
                        
                        // Find league in SaveGame
                        com.rndmodgames.futtoboru.data.League league = null;
                        if (currentGame != null && currentGame.getMainAuthority() != null && 
                            currentGame.getMainAuthority().getLeagues() != null) {
                            for (com.rndmodgames.futtoboru.data.League l : 
                                 currentGame.getMainAuthority().getLeagues()) {
                                if (l != null && l.getId() != null && l.getId().equals(leagueId)) {
                                    league = l;
                                    Log.info(Log.UI_MENU, "MainGameMenuTable: Found league: " + league.getName());
                                    break;
                                }
                            }
                        }
                        
                        if (league != null) {
                            // Set selected league and navigate directly to draw screen
                            mainMenuManager.setSelectedLeague(league);
                            mainMenuManager.setActiveMainScreen(GameScreenId.LEAGUE_DRAW);
                            Log.info(Log.UI_MENU, "MainGameMenuTable: Navigating directly to league draw screen");
                            return;
                        } else {
                            Log.warn(Log.UI_MENU, "MainGameMenuTable: ERROR - League not found, falling back to inbox");
                            // Fallback: navigate to inbox and select message
                            mainMenuManager.setActiveMainScreen(GameScreenId.INBOX);
                            com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
                                @Override
                                public void run() {
                                    com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inboxTable = 
                                        mainMenuManager.getInboxScreenTable();
                                    if (inboxTable != null) {
                                        inboxTable.selectMessageByType(messageType);
                                    }
                                }
                            }, 0.1f);
                            return;
                        }
                    } else {
                        Log.warn(Log.UI_MENU, "MainGameMenuTable: ERROR - actionData is not a Long, falling back to inbox");
                        // Fallback: navigate to inbox and select message
                        mainMenuManager.setActiveMainScreen(GameScreenId.INBOX);
                        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
                            @Override
                            public void run() {
                                com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inboxTable = 
                                    mainMenuManager.getInboxScreenTable();
                                if (inboxTable != null) {
                                    inboxTable.selectMessageByType(messageType);
                                }
                            }
                        }, 0.1f);
                        return;
                    }
                }
            }
            
            // No mandatory draw message found: the button was stale (PT-B01); show the real action
            Log.warn(Log.UI_MENU, "MainGameMenuTable: No mandatory draw message found, refreshing the button");
            ((Futtoboru)(game)).getGameEngine().drawStillPending();
            setMainContainerButton();
        } else {
            Log.error(Log.UI_MENU, "MainGameMenuTable: ERROR - mainMenuManager is null");
        }
    }
    
    /**
     * 
     */
    public void matchResult() {
       
        //
        Log.info(Log.UI_MENU, "LOADING MATCH RESULT SCREEN!");

        if (groundCallFirst()) {
            return;
        }
        // MD-01e: the remembered way to follow the match; Watch opens the match screen (recorded when it ends)
        if (watchInstead()) {
            return;
        }
        if (!beginBusy()) {
            return; // PT1-13: a match or a day is already being played
        }
        matchResultButton.setDisabled(true);
        startFailsafeTimer();
        // MATCH-02: followed minute by minute, the match stops at the change of ends for the secretary's word
        playPlayerMatch(followMode() == GameOptions.FollowMode.TICKER, () -> {
            matchResultButton.setDisabled(false);
            // CMP-01 / MD-01e: minute by minute (one press skips to the report), or the report at once
            showPlayedMatch();
            resetProcessingState("Match result");
            setActions(continueGameButton, continueGameButton);
        });
    }

    /**
     * MD-01e: the way a one-press play follows the match: the remembered choice, minute by minute when that is Watch
     * and the match cannot be watched.
     */
    private GameOptions.FollowMode followMode() {
        return GameOptions.followModeFor(GameOptions.followMode(),
                mainMenuManager != null && mainMenuManager.canWatchMatch());
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 11): a frozen or flooded morning's ground call still unanswered comes before the
     * match: the letter opens in the inbox with a toast and the match is not played (it used to be played as "play" and
     * the letter read afterwards). @return true when the letter was shown instead
     */
    private boolean groundCallFirst() {
        com.rndmodgames.futtoboru.data.Message call = ((Futtoboru) game).getGameEngine().openGroundCall();
        if (call == null) {
            return false;
        }
        Log.info(Log.UI_MENU, "MainGameMenuTable", "Match held: the ground call waits on an answer");
        showStop(new AutoAdvanceStop(AutoAdvanceStop.Kind.REPLY_NEEDED, call));
        return true;
    }

    /** MD-01e: Watch remembered and possible: the match screen opens; @return true when it did */
    private boolean watchInstead() {
        if (followMode() != GameOptions.FollowMode.WATCH || busy.busy() || autoAdvancing) {
            return false;
        }
        Log.info(Log.UI_MENU, "MainGameMenuTable", "Watch match (remembered way to follow)");
        return mainMenuManager.watchMatch();
    }

    /** MD-01e: the match just played, told minute by minute or straight to the report */
    private void showPlayedMatch() {
        if (mainMenuManager == null) {
            return;
        }
        if (followMode() == GameOptions.FollowMode.RESULT) {
            mainMenuManager.showLatestMatchResult();
        } else {
            mainMenuManager.showLatestMatchResultWithTicker();
        }
    }

    /**
     * PT1-13: plays the player's match (busy already begun): readied on the render thread, its outcome computed off
     * it on the ECS engine (seconds), applied on the render thread; then {@code then}. Same result either way.
     */
    private void playPlayerMatch(Runnable then) {
        playPlayerMatch(false, then);
    }

    /**
     * @param toInterval MATCH-02: the instant result stops at the change of ends (written, recorded at the word or when
     *                   left); the ECS engine plays to the end as before
     */
    private void playPlayerMatch(boolean toInterval, Runnable then) {
        FuttoboruGameEngine engine = ((Futtoboru) game).getGameEngine();
        FuttoboruGameEngine.PlayerMatch match;
        try {
            match = engine.startMatchResult();
        } catch (RuntimeException e) {
            Log.error(Log.UI_MENU, "MainGameMenuTable", "Error readying the match", e);
            resetProcessingState("Error readying the match");
            return;
        }
        if (match == null) {
            then.run();
            return;
        }
        if (!match.slow()) {
            if (toInterval) {
                engine.playToInterval(match, GameOptions.askAtStops()); // SUB-INSTANT-STOP
            } else {
                engine.finishMatchResult(match, match.compute());
            }
            then.run();
            return;
        }
        busy.offThread(match::compute, outcome -> {
            engine.finishMatchResult(match, outcome);
            then.run();
        }, error -> {
            Log.error(Log.UI_MENU, "MainGameMenuTable", "Error playing the match", error);
            resetProcessingState("Error playing the match");
        });
    }

    /** Shows the result of the match just played (simulated or watched, E-21f) and offers Continue. */
    public void matchResultShown() {

        // the match just played (not one opened earlier from Match History, G-03)
        mainMenuManager.showLatestMatchResult();
        
        setActions(continueGameButton, continueGameButton);
        
        // TODO: after a match the continue game button should take the player back to a screen
    }
    
    /**
     * 
     */
    public void matchPreview() {
        
        //
        Log.info(Log.UI_MENU, "LOADING MATCH PREVIEW SCREEN!");
        
        mainMenuManager.setActiveMainScreen(GameScreenId.MATCH_PREVIEW);
        
        // PT1-05: Match Result is the main action now; "Match preview" stays beside it, so leaving the preview for
        // the team sheet, the squad or any menu never loses the way back before the match is played
        setActions(matchResultButton, previewAgainButton, matchResultButton);
    }
    
    /**
     * DESK-01d: "Play match and continue": the player's match is played (instant result), the day is advanced as
     * Continue does, then the result screen tells the match the remembered way (MD-01e: minute by minute, CMP-01, or
     * the report at once); with Watch remembered and possible, the match screen opens instead.
     */
    public void playMatchAndContinue() {
        if (busy.busy() || autoAdvancing || playAndContinueButton.isDisabled()) {
            return;
        }
        if (groundCallFirst()) {
            return;
        }
        if (watchInstead()) { // MD-01e: watched, the day goes on with Continue after the result
            return;
        }
        if (!beginBusy()) {
            return;
        }
        Log.info(Log.UI_MENU, "MainGameMenuTable", "Play match and continue");
        playAndContinueButton.setDisabled(true);
        continueGameButton.setDisabled(true);
        startFailsafeTimer();
        java.util.function.BooleanSupplier afterDay = () -> {
            showPlayedMatch();
            return false;
        };
        FuttoboruGameEngine engine = ((Futtoboru) game).getGameEngine();
        FuttoboruGameEngine.PlayerMatch match;
        try {
            match = engine.startMatchResult();
        } catch (RuntimeException e) {
            Log.error(Log.UI_MENU, "MainGameMenuTable", "Error readying the match", e);
            resetProcessingState("Error readying the match");
            return;
        }
        if (match == null || !match.slow()) {
            if (match != null) {
                engine.finishMatchResult(match, match.compute());
            }
            continueGame(afterDay);
            return;
        }
        if (!engine.canShareDay(match)) { // a cup tie or a letter due today: the match first, off the render thread
            busy.offThread(match::compute, outcome -> {
                engine.finishMatchResult(match, outcome);
                continueGame(afterDay);
            }, error -> {
                Log.error(Log.UI_MENU, "MainGameMenuTable", "Error playing the match", error);
                resetProcessingState("Error playing the match");
            });
            return;
        }
        // PERF-2: on the ECS engine the match is computed with the day's other matches, off the render thread
        continueGame(match, afterDay);
    }

    /**
     * KEYS: Space presses the bar's main action: Continue, "Play match and continue" on match day, Match Result after
     * the preview, or the mandatory draw. Nothing while a day is processed.
     *
     * @return true when an action was started
     */
    public boolean pressPrimary() {
        if (isBusy()) {
            return false;
        }
        if (contains(continueGameButton)) {
            if (continueGameButton.isDisabled()) {
                return false;
            }
            startContinueGame();
            return true;
        }
        if (contains(playAndContinueButton)) {
            playMatchAndContinue();
            return true;
        }
        if (contains(matchResultButton)) {
            matchResult();
            return true;
        }
        if (contains(drawButton)) {
            openMandatoryDraw();
            return true;
        }
        if (contains(successionButton)) {
            openSuccessionChoice();
            return true;
        }
        if (contains(nationalMatchButton)) { // NAT-19
            mainMenuManager.openNationalMatch();
            return true;
        }
        return false;
    }

    private boolean contains(Actor button) {
        return button instanceof VisTextButton && shown.contains((VisTextButton) button, true);
    }

    // ---------------------------------------------------------------------------- QOL2-U1: the action buttons

    /** the bar's actions in display order, and the one that stays when the bar is short (the rest go to the "..." menu) */
    private final com.badlogic.gdx.utils.Array<VisTextButton> shown = new com.badlogic.gdx.utils.Array<>();
    private VisTextButton primaryAction;
    private boolean overflowed;
    private final VisTextButton moreButton = new VisTextButton(LanguageModLoader.getValue("topbar_more"));

    /** the bar's actions now: {@code primary} is the one kept when the bar has no room for all of them */
    private void setActions(VisTextButton primary, VisTextButton... all) {
        shown.clear();
        for (VisTextButton b : all) {
            shown.add(b);
        }
        primaryAction = primary;
        rebuildActions();
    }

    private void rebuildActions() {
        mainButtonContainer.clear();
        if (!overflowed || shown.size <= 1) {
            for (VisTextButton b : shown) {
                mainButtonContainer.add(b).growY();
            }
        } else if (autoAdvancing) {
            mainButtonContainer.add(continueToEventButton).growY(); // the Stop of a run stays in reach
        } else {
            mainButtonContainer.add(primaryAction).growY();
            mainButtonContainer.add(moreButton).growY();
        }
        invalidateHierarchy();
    }

    /**
     * FIX-TOPBAR: how far the bar gives way when it is short of room, in the order fixed by the PM. The balance, the
     * next fixture, Forward and the primary action never shrink; first the Find box collapses to a search icon, then
     * the date takes its short form, then the secondary actions go into the "..." menu.
     */
    static final int ROOM_FULL = 0;
    static final int ROOM_FIND_ICON = 1;
    static final int ROOM_SHORT_DATE = 2;
    static final int ROOM_OVERFLOW = 3;
    private int room = ROOM_FULL;

    /** the step the bar is at now (tests) */
    public int room() {
        return room;
    }

    /** the first step at which the bar fits its width, from the bar's minimum width as laid out now */
    int roomNeeded() {
        if (getWidth() <= 0f) {
            return ROOM_FULL;
        }
        float findSaving = findBox.compactSaving();
        float dateSaving = dateTimeWidget.shortSaving();
        float buttonsNow = mainButtonContainer.getMinWidth();
        // the bar without its actions, with the Find field and the usual date
        float rest = getMinWidth() - buttonsNow + (findBox.isCompact() ? findSaving : 0f)
                + (dateTimeWidget.isShortForm() ? dateSaving : 0f);
        float all = 0f;
        for (VisTextButton b : shown) {
            all += b.getPrefWidth() + UiTheme.space("sm");
        }
        float few = all;
        if (shown.size > 1) {
            if (overflowed) {
                few = buttonsNow;
            } else if (autoAdvancing) {
                few = continueToEventButton.getPrefWidth() + UiTheme.space("sm");
            } else {
                few = primaryAction.getPrefWidth() + moreButton.getPrefWidth() + 2 * UiTheme.space("sm");
            }
        }
        float width = getWidth() + 0.5f;
        if (rest + all <= width) {
            return ROOM_FULL;
        }
        if (rest - findSaving + all <= width) {
            return ROOM_FIND_ICON;
        }
        if (rest - findSaving - dateSaving + all <= width || few >= all) {
            return ROOM_SHORT_DATE;
        }
        return ROOM_OVERFLOW;
    }

    @Override
    public void layout() {
        int need = roomNeeded();
        if (need != room) {
            room = need;
            findBox.setCompact(need >= ROOM_FIND_ICON);
            dateTimeWidget.setShortForm(need >= ROOM_SHORT_DATE);
        }
        boolean over = need >= ROOM_OVERFLOW && shown.size > 1;
        if (over != overflowed) {
            overflowed = over;
            rebuildActions();
        }
        super.layout();
    }

    /** the Find box of the bar (tests) */
    public com.rndmodgames.futtoboru.tables.main.FindBox findBox() {
        return findBox;
    }

    /** the "..." menu: every action but the primary one */
    private void showMoreMenu() {
        com.kotcrab.vis.ui.widget.PopupMenu menu = new com.kotcrab.vis.ui.widget.PopupMenu();
        for (VisTextButton b : shown) {
            if (b == primaryAction) {
                continue;
            }
            com.kotcrab.vis.ui.widget.MenuItem item = new com.kotcrab.vis.ui.widget.MenuItem(b.getText().toString());
            item.setDisabled(b.isDisabled());
            item.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    runSecondary(b);
                }
            });
            menu.addItem(item);
        }
        if (getStage() != null) {
            com.badlogic.gdx.math.Vector2 at = moreButton.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0));
            menu.showMenu(getStage(), at.x, at.y);
        }
    }

    private void runSecondary(VisTextButton b) {
        if (b == continueToEventButton) {
            if (!busy.busy() && !continueToEventButton.isDisabled() && !continueGameButton.isDisabled()) {
                startAutoAdvance();
            }
        } else if (b == matchPreviewButton || b == previewAgainButton) {
            matchPreview();
        }
    }

    /**
     * Called by the continue button listener for an accepted click: marks the advance as in progress
     * (later clicks are ignored until resetProcessingState()) and starts it.
     */
    /** UXP-09: Home's primary button: the same day advance as the Continue button; false while one runs or the button is off */
    public boolean continueOneDay() {
        if (busy.busy() || continueGameButton.isDisabled()) {
            return false;
        }
        // FH-LITE-ENG-a (D31): on a match morning (or a draw, a succession) the day does not simply advance: Home's
        // button used to play the club's match with no hub and no team sheet check
        if (!isContinueNow()) {
            return false;
        }
        startContinueGame();
        return true;
    }

    /** FH-LITE-ENG-a: true when the next action is a plain day (no match to preview, draw or succession first) */
    public boolean isContinueNow() {
        return ((Futtoboru) game).getGameEngine().getNextGameAction() == FuttoboruGameEngine.CONTINUE_GAME_ACTION;
    }

    /** FH-LITE-ENG-a: true when the club's match is today and its hub is the next thing to open */
    public boolean isMatchDayNow() {
        return ((Futtoboru) game).getGameEngine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION;
    }

    private void startContinueGame() {
        if (!beginBusy()) {
            return;
        }
        clearStopLine();
        continueGameButton.setDisabled(true);
        startFailsafeTimer();
        // POL-26: a single day that brings something new says so too (a letter to answer, the match day), no toast
        final java.util.Set<Object> before = ((Futtoboru) game).getGameEngine().attentionSnapshot();
        continueGame(() -> {
            try {
                AutoAdvanceStop stop = ((Futtoboru) game).getGameEngine().autoAdvanceStopReason(before);
                if (stop != null) {
                    setStopLine(stop);
                }
            } catch (RuntimeException e) {
                Log.warn(Log.UI_MENU, "MainGameMenuTable", "stop line: " + e.getMessage());
            }
            return false;
        });
    }

    /**
     * Continue game - advances time by one day.
     * The busy state is begun by startContinueGame(); the indicator shows after 150 ms (act()).
     */
    private void continueGame() {
        continueGame(null);
    }

    /**
     * @param afterDay runs on the render thread after the day and the date widget are done; returns true when it
     *                 took over (the next day started), false to finish normally
     */
    private void continueGame(java.util.function.BooleanSupplier afterDay) {
        continueGame(null, afterDay);
    }

    /**
     * @param player PERF-2: the player's match readied by "Play match and continue" (ECS engine), played with the
     *               day ({@link FuttoboruGameEngine#startDay(FuttoboruGameEngine.PlayerMatch)}); null: none
     */
    private void continueGame(FuttoboruGameEngine.PlayerMatch player, java.util.function.BooleanSupplier afterDay) {

        Log.info(Log.UI_MENU, "MainGameMenuTable", "Starting game engine processing...");

        // One frame first, so the disabled button is drawn. PT1-13: the day's first part runs on the render thread;
        // the ECS engine's match outcomes (seconds) on the worker while the window repaints (act() polls), the rest
        // of the day back on the render thread. The game state only changes on the render thread.
        Timer.schedule(new Timer.Task() {
            @Override
            public void run() {
                if (com.rndmodgames.futtoboru.system.save.SaveJob.worldFrozen()) {
                    // FIX-SAVE-HANG-a: an autosave of the day before is still being written; the day waits for it
                    // while the window draws the save's progress (the engine would block the render thread)
                    continueGame(player, afterDay);
                    return;
                }
                FuttoboruGameEngine engine = ((Futtoboru) game).getGameEngine();
                FuttoboruGameEngine.DayAdvance day;
                try {
                    day = engine.startDay(player);
                } catch (Throwable t) {
                    Log.error(Log.UI_MENU, "MainGameMenuTable", "CRITICAL ERROR in continueGame()", t);
                    dayDone(afterDay);
                    return;
                }
                if (!day.needsCompute()) {
                    finishDay(engine, day, java.util.List.of(), afterDay);
                    return;
                }
                busy.offThread(day::compute, outcomes -> finishDay(engine, day, outcomes, afterDay), error -> {
                    Log.error(Log.UI_MENU, "MainGameMenuTable", "CRITICAL ERROR computing the day's matches", error);
                    resetProcessingState("Error during processing: " + error.getMessage());
                });
            }
        }, 0.05f);
    }

    private void finishDay(FuttoboruGameEngine engine, FuttoboruGameEngine.DayAdvance day,
            java.util.List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes,
            java.util.function.BooleanSupplier afterDay) {
        try {
            engine.finishDay(day, outcomes);
        } catch (Throwable t) {
            Log.error(Log.UI_MENU, "MainGameMenuTable", "CRITICAL ERROR in continueGame()", t);
        }
        dayDone(afterDay);
    }

    /** After the engine's day (render thread): the date widget, the screen, the next day of a run or the reset. */
    private void dayDone(java.util.function.BooleanSupplier afterDay) {
        try {
            dateTimeWidget.updateDynamicComponents();
            com.rndmodgames.futtoboru.menu.ScreenNavigation navigation = ((Futtoboru) game).getSession().navigation();
            if (navigation.current() == GameScreenId.MATCH_RESULT) {
                mainMenuManager.setActiveMainScreen(navigation.takeBeforeMatch());
            }
            // Q-02: the next day of a "Continue to next event" run
            if (afterDay != null && afterDay.getAsBoolean()) {
                return;
            }
            resetProcessingState("Processing complete");
        } catch (Exception e) {
            Log.error(Log.UI_MENU, "MainGameMenuTable", "Error during continueGame() timer execution", e);
            resetProcessingState("Error during processing: " + e.getMessage());
        }
    }

    /** PT1-13: accepts the press and raises the input shield; false while a press is already being processed. */
    private boolean beginBusy() {
        if (com.rndmodgames.futtoboru.system.save.SaveJob.worldFrozen()) {
            return false; // FIX-SAVE-HANG-a: nothing changes the game while a save is written
        }
        if (!busy.begin(com.badlogic.gdx.utils.TimeUtils.millis())) {
            return false;
        }
        // CT-02: the target is the club's next fixture; a run to the next event estimates its bar by the days to it
        com.rndmodgames.futtoboru.tables.main.HomeDashboard.Fixture target = nextTarget();
        tickerTarget = ContinueFeedLines.target(target);
        progress.beginRun(autoAdvancing ? (target == null ? 0 : (int) Math.max(1, target.daysUntil())) : 1);
        tickerFromSeq = progress.snapshot().seq();
        if (game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null) {
            ((Futtoboru) game).getGameEngine().setProgress(progress);
        }
        Stage stage = getStage();
        if (stage != null) {
            stage.addActor(inputShield);
        }
        return true;
    }

    /** CT-02: the club's next fixture, from the game date (null when there is none or no game). */
    private com.rndmodgames.futtoboru.tables.main.HomeDashboard.Fixture nextTarget() {
        if (!(game instanceof Futtoboru)) {
            return null;
        }
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save != null ? save.getCurrentClub() : null;
        return club == null ? null
                : com.rndmodgames.futtoboru.tables.main.HomeDashboard.nextFixture(save, club, save.getGameDate());
    }

    /** CT-02: the ticker panel follows the busy indicator: up with it, over the main area, fed every frame; gone after. */
    private void updateTicker(boolean show, float delta) {
        Stage stage = getStage();
        if (!show || stage == null || tickerHost == null || skin == null) {
            removeTicker();
            return;
        }
        if (ticker == null) {
            ticker = new ContinueTickerPanel(skin, progress, tickerTarget, tickerFromSeq);
            stage.addActor(ticker);
        }
        ticker.setFeedOn(com.rndmodgames.futtoboru.system.GameOptions.continueFeed());
        ticker.coverOf(tickerHost);
        ticker.update(delta);
    }

    private void removeTicker() {
        if (ticker != null) {
            ticker.remove();
            ticker = null;
        }
    }

    /**
     * PT1-13: every frame, the worker's finished match outcomes are taken back (the day goes on here), and past
     * 150 ms the main button reads "Working..." and the busy bar runs; both clear when the Continue is over.
     */
    @Override
    public void act(float delta) {
        super.act(delta);
        busy.poll();
        // FIX-SAVE-HANG-a: an autosave the day started shows its progress while the world waits for it
        com.rndmodgames.futtoboru.ui.SaveProgressOverlay.showRunning(getStage());
        boolean show = busy.indicatorShown(com.badlogic.gdx.utils.TimeUtils.millis());
        if (processingBusyBar.isVisible() != show) {
            processingBusyBar.setVisible(show);
        }
        // CT-01: the busy bar says what is happening (from the sink, read on this thread), "Working..." before the first post
        String line = show ? ContinueLine.of(progress.snapshot()) : "";
        showWorking(continueGameButton, "continue_game", show, line);
        showWorking(playAndContinueButton, "play_match_and_continue", show, line);
        showWorking(matchResultButton, "match_result", show, line);
        updateTicker(show, delta);
    }

    private void showWorking(VisTextButton button, String key, boolean show, String line) {
        String idle = LanguageModLoader.getValue(key);
        String working = LanguageModLoader.getValue("working");
        String text = idle;
        if (show && contains(button)) {
            // CT-01: the line never makes the button wider than its idle or "Working..." text, so the bar's layout holds
            text = line.isEmpty() ? working : fit(button.getStyle().font, line,
                    Math.max(width(button.getStyle().font, idle), width(button.getStyle().font, working)));
        }
        if (!text.contentEquals(button.getText())) {
            button.setText(text);
        }
    }

    private static float width(com.badlogic.gdx.graphics.g2d.BitmapFont font, String text) {
        return new com.badlogic.gdx.graphics.g2d.GlyphLayout(font, text).width;
    }

    /** {@code text} cut with an ellipsis to fit {@code max} wide in {@code font}. */
    static String fit(com.badlogic.gdx.graphics.g2d.BitmapFont font, String text, float max) {
        if (width(font, text) <= max) {
            return text;
        }
        String s = text;
        while (s.length() > 1 && width(font, s + "...") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s.stripTrailing() + "...";
    }

    /** Q-02: starts a "Continue to next event" run: the same one-day Continue path, repeated until something needs the player. */
    private void startAutoAdvance() {
        autoAdvancing = true;
        autoStopRequested = false;
        autoDays = 0;
        clearStopLine();
        autoBaseline = ((Futtoboru) game).getGameEngine().attentionSnapshot();
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        awayStart = save != null && save.getGameDate() != null ? AwaySummary.start(save) : null; // DESK-01c
        if (!beginBusy()) {
            autoAdvancing = false;
            return;
        }
        continueGameButton.setDisabled(true);
        Log.info(Log.UI_MENU, "MainGameMenuTable", "Continue to next event: started");
        setMainContainerButton();
        startFailsafeTimer();
        continueGame(this::nextAutoDay);
    }

    /** Q-02: after each day of a run; true when another day was started. */
    private boolean nextAutoDay() {
        autoDays++;
        AutoAdvanceStop stop;
        if (autoStopRequested) {
            stop = AutoAdvanceStop.of(AutoAdvanceStop.Kind.PLAYER);
        } else if (autoDays >= AUTO_MAX_DAYS) {
            stop = AutoAdvanceStop.of(AutoAdvanceStop.Kind.DAY_CAP);
        } else {
            stop = ((Futtoboru) game).getGameEngine().autoAdvanceStopReason(autoBaseline);
        }
        if (stop != null) {
            Log.info(Log.UI_MENU, "MainGameMenuTable", "Continue to next event: stopped after " + autoDays + " days (" + stop.kind() + ")");
            autoAdvancing = false;
            autoStopRequested = false;
            autoBaseline = null;
            showStop(stop);
            return false;
        }
        startFailsafeTimer(); // each day gets the full fail-safe window
        continueGame(this::nextAutoDay);
        return true;
    }

    /** BUG-01: shows the game screen's toasts (set by MainGameScreen); null in tests. */
    private java.util.function.Consumer<String> toaster;

    public void setToaster(java.util.function.Consumer<String> toaster) {
        this.toaster = toaster;
    }

    /** DESK-01c: the game when the run started, for "While you were away". */
    private AwaySummary.Start awayStart;

    /**
     * BUG-01: the run's stop in a toast; a letter that needs an answer opens in the inbox. DESK-01c: a run of more
     * than one day ends with the "While you were away" note instead, its last line the stop.
     */
    private void showStop(AutoAdvanceStop stop) {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        AwaySummary away = awayStart != null && save != null ? AwaySummary.of(save, awayStart, stop.text()) : null;
        awayStart = null;
        if (away != null && away.days > 1 && getStage() != null) {
            UiDialogs.info(getStage(), AwaySummary.title(), String.join("\n", away.lines()));
        } else if (toaster != null) {
            toaster.accept(stop.text());
        }
        setStopLine(stop); // POL-26: the reason stays on the bar, one click from its item
        if (stop.kind() == AutoAdvanceStop.Kind.REPLY_NEEDED && stop.letter() != null) {
            openLetter(stop.letter());
        }
    }

    /** the inbox with {@code letter} selected */
    private void openLetter(com.rndmodgames.futtoboru.data.Message letter) {
        if (mainMenuManager == null) {
            return;
        }
        mainMenuManager.setActiveMainScreen(GameScreenId.INBOX);
        Timer.schedule(new Timer.Task() { // after the inbox has been shown, as the draw letter does
            @Override
            public void run() {
                com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inbox = mainMenuManager.getInboxScreenTable();
                if (inbox != null) {
                    inbox.selectMessage(letter);
                }
            }
        }, 0.1f);
    }

    // ---------------------------------------------------------------------------- POL-26: the stop line

    /** the line under the bar's buttons: why Continue stopped; a click opens the item (hidden when empty) */
    private final VisLabel stopLine = new WrapLabel();
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisLabel> stopCell;
    private AutoAdvanceStop shownStop;

    /** POL-26: shows why Continue stopped, in the stop's words, as a line that opens its item. */
    public void setStopLine(AutoAdvanceStop stop) {
        if (stop == null || stop.kind() == AutoAdvanceStop.Kind.PLAYER || stop.kind() == AutoAdvanceStop.Kind.DAY_CAP) {
            clearStopLine();
            return;
        }
        shownStop = stop;
        stopLine.setText(stop.text());
        stopLine.setVisible(true);
        stopCell.height(com.badlogic.gdx.scenes.scene2d.ui.Value.prefHeight);
        invalidateHierarchy();
    }

    /** POL-26: the stop line goes (a new run starts, or the item was dealt with). */
    public void clearStopLine() {
        shownStop = null;
        stopLine.setText("");
        stopLine.setVisible(false);
        if (stopCell != null) {
            stopCell.height(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
        }
        invalidateHierarchy();
    }

    /** the stop line's words, or null when none shows (tests) */
    public String stopLineText() {
        return shownStop == null ? null : stopLine.getText().toString();
    }

    /** the stop line actor (tests) */
    public Actor stopLineActor() {
        return stopLine;
    }

    /** POL-26: a click on the stop line: the letter in the inbox, the match preview, the draw. */
    public void openStopItem() {
        AutoAdvanceStop stop = shownStop;
        if (stop == null || busy.busy() || autoAdvancing || mainMenuManager == null) {
            return;
        }
        if (stop.letter() != null) {
            openLetter(stop.letter());
        } else if (stop.kind() == AutoAdvanceStop.Kind.MATCH_DAY) {
            matchPreview();
        } else if (stop.kind() == AutoAdvanceStop.Kind.SHEET_UNPICKED) {
            mainMenuManager.openTeamSheet(); // POL-26b
        } else if (stop.kind() == AutoAdvanceStop.Kind.NATIONAL_MATCH) {
            mainMenuManager.openNationalMatch(); // NAT-19
        } else if (stop.kind() == AutoAdvanceStop.Kind.NATIONAL_SHEET) {
            mainMenuManager.setActiveMainScreen(GameScreenId.NATIONAL_POOL); // NAT-19
        } else if (stop.kind() == AutoAdvanceStop.Kind.DRAW || stop.kind() == AutoAdvanceStop.Kind.SUCCESSION) {
            pressPrimary();
        }
    }

    /** the line goes once what it names is dealt with: an answered or read letter, a draw seen, a match played */
    private void refreshStopLine() {
        if (shownStop == null) {
            return;
        }
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Message letter = shownStop.letter();
        boolean over;
        if (save == null) {
            over = true;
        } else if (letter != null) {
            over = Boolean.TRUE.equals(letter.getIsDeleted()) || (shownStop.kind() == AutoAdvanceStop.Kind.REPLY_NEEDED
                    ? save.getGameDate() == null || !com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(save,
                            letter, save.getGameDate().toLocalDate())
                    : Boolean.TRUE.equals(letter.getIsRead()));
        } else {
            int next = ((Futtoboru) game).getGameEngine().getNextGameAction();
            over = shownStop.kind() == AutoAdvanceStop.Kind.DRAW ? next != FuttoboruGameEngine.DRAW_ACTION
                    : shownStop.kind() == AutoAdvanceStop.Kind.SUCCESSION ? next != FuttoboruGameEngine.SUCCESSION_ACTION
                    : shownStop.kind() == AutoAdvanceStop.Kind.SHEET_UNPICKED ? next != FuttoboruGameEngine.CONTINUE_GAME_ACTION
                    : shownStop.kind() == AutoAdvanceStop.Kind.NATIONAL_SHEET ? next != FuttoboruGameEngine.CONTINUE_GAME_ACTION
                    : shownStop.kind() == AutoAdvanceStop.Kind.NATIONAL_MATCH ? next != FuttoboruGameEngine.NATIONAL_MATCH_ACTION
                    : shownStop.kind() == AutoAdvanceStop.Kind.MATCH_DAY && next == FuttoboruGameEngine.CONTINUE_GAME_ACTION;
        }
        if (over) {
            clearStopLine();
        }
    }

    /**
     * Starts a fail-safe timer to reset the button state if processing takes too long
     */
    private void startFailsafeTimer() {
        if (failsafeTask != null) {
            failsafeTask.cancel();
        }
        
        failsafeTask = new Timer.Task() {
            @Override
            public void run() {
                if (busy.working() || com.rndmodgames.futtoboru.system.save.SaveJob.worldFrozen()) {
                    // PT1-13: the worker is still playing the matches (or writing a save); the window is alive
                    startFailsafeTimer();
                } else if (busy.busy()) {
                    Log.error(Log.UI_MENU, "MainGameMenuTable", "FAIL-SAFE TRIGGERED: Processing took too long (" + PROCESSING_FAILSAFE_TIMEOUT_MS + "ms). Resetting state.");
                    Gdx.app.postRunnable(() -> resetProcessingState("Fail-safe timeout"));
                }
            }
        };
        
        Timer.schedule(failsafeTask, PROCESSING_FAILSAFE_TIMEOUT_MS / 1000f);
    }

    /**
     * Resets the processing state and re-enables the UI
     * This is the single place where the busy state ends
*/
    private void resetProcessingState(String reason) {
        if (!busy.busy()) return;

        Log.info(Log.UI_MENU, "MainGameMenuTable", "Resetting processing state. Reason: " + reason);

        busy.end();
        progress.endRun();
        removeTicker();
        inputShield.remove();
        autoAdvancing = false;
        autoStopRequested = false;

        if (failsafeTask != null) {
            failsafeTask.cancel();
            failsafeTask = null;
        }

        // Hide progress indicator
        processingBusyBar.setVisible(false);

        // Refresh main container (this will re-add and enable the correct button)
        setMainContainerButton();

        // Explicitly ensure the continue button is enabled if it's the current action
        if (continueGameButton != null) {
            continueGameButton.setDisabled(false);
        }
    }

    /** Shows the Back button when there is a screen to go back to (called by the menu manager). */
    public void setBackButtonVisible(boolean visible) {
        backButton.setVisible(visible);
    }

    /** UX-01: shows or hides the Forward button */
    public void setForwardButtonVisible(boolean visible) {
        forwardButton.setVisible(visible);
        if (forwardCell != null) { // a hidden Forward keeps no room in the bar (it is narrow at 1280)
            // FIX-TOPBAR: shown, Forward never shrinks (its minimum is its whole width; the Find box and the date give way)
            com.badlogic.gdx.scenes.scene2d.ui.Value w = visible ? com.badlogic.gdx.scenes.scene2d.ui.Value.prefWidth
                    : com.badlogic.gdx.scenes.scene2d.ui.Value.zero;
            forwardCell.width(w).minWidth(w)
                    .padLeft(visible ? UiTheme.space("xs") : 0f);
            dynamicMainGameMenuTable.invalidateHierarchy();
        }
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisTextButton> forwardCell;

    public MainMenuManager getMainMenuManager() {
        return mainMenuManager;
    }

    public void setMainMenuManager(MainMenuManager mainMenuManager) {
        this.mainMenuManager = mainMenuManager;
    }

    /**
     * Click listener for the Continue button (P2-1: Continue sometimes advanced two days).
     *
     * Root cause of P2-1: the old listener guarded with an in-progress flag plus a 200 ms cooldown
     * measured from the first press. A day advance is short (0.05 s Timer delay + ~50 ms engine work,
     * then one frame to reset the flag), so when the second press of a double-click arrives (usually
     * 200-400 ms after the first) the flag is already cleared and the cooldown has run out: the second
     * click is not a re-entrant call the flag could catch, it is a fresh click that starts a second
     * advance.
     *
     * Fix: a double-click counts as one Continue. libGDX's ClickListener counts consecutive taps
     * (tapCountInterval, 0.4 s by default, measured between releases); a click with tap count > 1 is
     * the tail of a multi-click and is ignored, then the count is reset so a third quick click is a new
     * Continue (deliberate fast clicking still advances, one day per click pair). Clicks are also
     * ignored while {@code blocked} is true (advance in progress or button disabled).
     */
    static class ContinueClickListener extends ClickListener {

        private final BooleanSupplier blocked;
        private final Runnable onContinue;

        ContinueClickListener(BooleanSupplier blocked, Runnable onContinue) {
            this.blocked = blocked;
            this.onContinue = onContinue;
        }

        @Override
        public void clicked(InputEvent event, float x, float y) {

            if (getTapCount() > 1) {
                // second click of a double-click: swallow it and start counting afresh
                setTapCount(0);
                return;
            }

            if (blocked.getAsBoolean()) {
                return;
            }

            onContinue.run();
        }
    }
}