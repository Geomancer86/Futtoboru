package com.rndmodgames.futtoboru.tools;

import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.zip.Deflater;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.screens.MainGameScreen;
import com.rndmodgames.futtoboru.screens.NewCareerScreen;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * V-01: a dev-only screenshot tour (not a JUnit test, never run by {@code verify}). It starts the real game in an
 * LWJGL3 window with a fixed seed, sets up a new 1888-89 game through {@link NewGameFixture} (manager at Preston),
 * visits every screen, drill-down and dialog, and writes one PNG per stop: first at 1280x720 with UI scale 1x, then
 * at 2560x1440 with 2x (the 2x pass needs a monitor that can hold a 2560x1440 window, e.g. 2880x1800).
 *
 * <p>Saves and manager files go to a temporary folder ({@link SaveLoadSystem#setGameFolder}); the UI scale is set
 * in memory only, so the player's preferences and Documents are untouched.
 *
 * <p>Run: {@code tools/ui/screenshots.sh [outDir] [passes] [locale]} (see docs/BUILD.md), e.g.
 * {@code tools/ui/screenshots.sh target/screenshots 1x,2x en_US}.
 */
public final class ScreenshotTour extends Futtoboru {

    /** frames to wait after each action before the capture (dialog fades take 0.4 s) */
    private static final int SETTLE_FRAMES = 40;

    private static final long SEED = 1888L;

    private final File outDir;
    private final String[] passes;
    private final String locale;

    private final List<Step> steps = new ArrayList<>();
    private int stepIndex;
    private int wait;
    private String pendingCapture;
    private String passName = "";
    private int shotNumber;
    private int shots;
    private final List<String> problems = new ArrayList<>();
    /** set by a step that could not reach its stop: no capture of a blank or wrong panel (a PROBLEM line says why) */
    private boolean skipShot;

    private SaveGame game;

    /** one stop of the tour: {@code action} runs until it returns true, then {@code capture} (if any) is taken */
    private static final class Step {
        final String capture;
        final BooleanSupplier action;

        Step(String capture, BooleanSupplier action) {
            this.capture = capture;
            this.action = action;
        }
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "target/screenshots");
        String[] passes = (args.length > 1 ? args[1] : "1x,2x").split(",");
        String locale = args.length > 2 ? args[2] : "en_US";

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Futtoboru screenshot tour");
        config.setWindowedMode(1280, 720);
        config.useVsync(true);
        config.setForegroundFPS(60);

        ScreenshotTour tour = new ScreenshotTour(out, passes, locale);
        new Lwjgl3Application(tour, config);
        System.out.println("[tour] " + tour.shots + " screenshots in " + out.getAbsolutePath());
        for (String problem : tour.problems) {
            System.out.println("[tour] PROBLEM " + problem);
        }
        System.exit(tour.problems.isEmpty() ? 0 : 1);
    }

    private ScreenshotTour(File outDir, String[] passes, String locale) {
        super(SEED);
        this.outDir = outDir;
        this.passes = passes;
        this.locale = locale;
    }

    @Override
    public void create() {
        try {
            File folder = Files.createTempDirectory("futtoboru-tour").toFile();
            folder.deleteOnExit();
            SaveLoadSystem.setGameFolder(folder);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        super.create();
        // the default front-end theme with motion, not the saved preferences
        ShellOptions.setThemeId(ShellTheme.DEFAULT_ID);
        ShellOptions.setReducedMotion(false);
        // the tour's language, not the saved preference
        LanguageModLoader.setBundle(I18NBundle.createBundle(Gdx.files.internal("mods/language/BaseBundle"),
                new Locale(locale)));
        for (String pass : passes) {
            addPass(pass.trim());
        }
        steps.add(new Step(null, () -> {
            Gdx.app.exit();
            return true;
        }));
    }

    @Override
    public void render() {
        super.render();
        if (pendingCapture != null) {
            if (wait > 0) {
                wait--;
                return;
            }
            capture(pendingCapture);
            pendingCapture = null;
        }
        if (stepIndex >= steps.size()) {
            return;
        }
        Step step = steps.get(stepIndex);
        boolean done;
        try {
            done = step.action.getAsBoolean();
        } catch (Throwable t) {
            problems.add(passName + " step " + (step.capture != null ? step.capture : "#" + stepIndex) + ": " + t);
            t.printStackTrace();
            done = true;
            skipShot = false;
            if (step.capture != null) {
                stepIndex++;
                return; // no capture of a failed stop
            }
        }
        if (done) {
            stepIndex++;
            boolean skip = skipShot;
            skipShot = false;
            if (step.capture != null && !skip) {
                pendingCapture = step.capture;
                wait = SETTLE_FRAMES;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the tour

    private void addPass(String pass) {
        final boolean twoX = pass.startsWith("2");
        final int width = twoX ? 2560 : 1280;
        final int height = twoX ? 1440 : 720;

        once(null, () -> {
            passName = pass;
            shotNumber = 0;
            UiDialogs.closeOpen();
            UiScale.setSetting(twoX ? 2f : 1f);
            Gdx.graphics.setWindowedMode(width, height);
            changeScreen(MENU_SCREEN);
        });
        waitFrames(30);
        once(null, () -> {
            if (Gdx.graphics.getBackBufferWidth() != width || Gdx.graphics.getBackBufferHeight() != height) {
                problems.add(pass + ": window is " + Gdx.graphics.getBackBufferWidth() + "x"
                        + Gdx.graphics.getBackBufferHeight() + ", wanted " + width + "x" + height);
            }
            makeSaves();
            changeScreen(MENU_SCREEN);
        });

        // U-20b: the splash, the main menu in every front-end theme, its keys, the quit question and the credits
        once("splash", () -> changeScreen(SPLASH_SCREEN));
        for (String theme : ShellTheme.IDS) {
            once("menu-" + theme, () -> {
                ShellOptions.setThemeId(theme);
                changeScreen(MENU_SCREEN);
            });
        }
        once(null, () -> {
            ShellOptions.setThemeId(ShellTheme.DEFAULT_ID);
            changeScreen(MENU_SCREEN);
        });
        waitFrames(SETTLE_FRAMES);
        once("menu-focus-down", () -> pressKey(Keys.DOWN));
        once("menu-quit-confirm", this::pressEscape);
        once(null, () -> expect(UiDialogs.isOpen(), "Esc on the main menu did not ask to quit"));
        once(null, this::pressEscape);
        waitFrames(SETTLE_FRAMES);
        once(null, () -> expect(!UiDialogs.isOpen(), "Esc did not cancel the quit question"));
        once("credits", () -> changeScreen(CREDITS_SCREEN));
        if (!twoX) {
            // U-20b: the menu at 2560x1440 with UI scale 200%, drawn off screen (a monitor may not hold that window)
            once(null, () -> {
                UiScale.setSetting(2f);
                changeScreen(MENU_SCREEN);
            });
            waitFrames(SETTLE_FRAMES);
            once(null, () -> captureOffscreen("menu-pavilion-2560x1440", 2560, 1440));
            once(null, () -> {
                UiScale.setSetting(1f);
                changeScreen(MENU_SCREEN);
            });
        }

        // main menu and its screens
        once("menu", () -> changeScreen(MENU_SCREEN));
        once("menu-load-dialog", () -> UiDialogs.show(stage(), new LoadGameDialog(this)));
        once("menu-load-delete-confirm", () -> click(LanguageModLoader.getValue("load_delete")));
        // U-12: Esc on "Delete save?" is Cancel (the list comes back); Esc on the list closes it
        once(null, this::pressEscape);
        waitFrames(SETTLE_FRAMES);
        once(null, () -> expect(UiDialogs.isOpen() && UiDialogsCurrent.get() instanceof LoadGameDialog,
                "Esc on Delete save? did not bring the save list back"));
        once(null, this::pressEscape);
        waitFrames(SETTLE_FRAMES);
        once(null, () -> expect(!UiDialogs.isOpen(), "Esc did not close the load dialog"));
        once("settings", () -> {
            UiDialogs.closeOpen();
            changeScreen(SETTINGS_SCREEN);
        });
        // U-20d: the other tabs (a tab is built on the frame after the press)
        for (String tab : new String[] { "look", "gameplay", "match", "accessibility", "world", "language" }) {
            String tabKey = "settings_tab_" + tab;
            once(null, () -> click(LanguageModLoader.getValue(tabKey)));
            waitFrames(SETTLE_FRAMES);
            once("settings-" + tab, () -> { });
        }
        // U-20f: the New career wizard, one step after the other (a step is built on the frame after the call)
        once("new-career-season", () -> {
            prepareNewGame();
            changeScreen(NEW_GAME_SCREEN);
        });
        for (int step = 1; step < 4; step++) {
            final int index = step;
            once(null, () -> ((NewCareerScreen) getScreen()).showStep(index));
            waitFrames(SETTLE_FRAMES);
            once("new-career-" + new String[] { "season", "manager", "world", "start" }[index], () -> { });
        }

        // in game, manager at Preston
        once("game-home-start", () -> startGame(true));
        once("game-league-draw", () -> {
            playUntil(FuttoboruGameEngine.DRAW_ACTION, 60);
            topMenu().setMainContainerButton();
            openDraw();
        });
        once("game-league-draw-done", () -> clickShot(LanguageModLoader.getValue("draw_all")));
        // QOL2-U10: an exempt club (Preston) draws with the first round proper on 7 Jan (FIX-CUPDRAW): wait for its
        // letter (up to 300 days); no letter or no Draw All button = a PROBLEM line and no capture of a blank panel
        once("game-cup-draw", () -> {
            finishDraws();
            if (playUntilCupDraw(300)) {
                openDraw();
                if (getSession().navigation().current() != GameScreenId.CUP_DRAW) {
                    problems.add(passName + ": the cup draw screen did not open");
                    skipShot = true;
                }
            } else {
                problems.add(passName + ": no cup draw within 300 days");
                skipShot = true;
            }
        });
        once("game-cup-draw-done", () -> clickShot(LanguageModLoader.getValue("draw_all")));
        once("game-match-day-top-bar", () -> {
            finishDraws();
            playUntil(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, 200);
            refreshGameScreen();
        });
        // the instant result first: pressed, then waited for until the result screen is up and nothing reads "Working..."
        once("game-match-preview", () -> topMenu().matchPreview());
        untilShot("game-match-result", () -> topMenu().matchResult(), this::matchResultReady, 900);
        if (!"false".equals(System.getProperty("futtoboru.tour.watch"))) {
            // E-21f: the next match of the manager on the ECS engine (-Dfuttoboru.tour.watch=false leaves it out):
            // preview with its Watch button, the viewer with the ticker, its replay, the result after Skip
            once(null, () -> {
                getGameEngine().continueGame();
                playUntil(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, 40);
                refreshGameScreen();
                MatchEngines.select(MatchEngine.ECS);
            });
            once(null, () -> topMenu().matchPreview());
            once(null, () -> click(LanguageModLoader.getValue("follow_watch")));
            waitFrames(60);
            once(null, () -> {
                if (!hasField(getScreen(), "watch")) {
                    problems.add(passName + ": the match watch screen did not open");
                    return;
                }
                playWatched(30 * 60 * 30); // the first 30 minutes, to have a ticker
            });
            once("game-match-watch", () -> { });
            // E-21j: the replay of the next goal: played through the viewer (its ring records), 2 s past the goal
            once(null, () -> {
                Object watch = field(getScreen(), "watch");
                EcsMatchEngine.Live match = (EcsMatchEngine.Live) field(watch, "live");
                Object viewer = field(watch, "viewer");
                int goals = match.homeGoals() + match.awayGoals();
                for (int i = 0; i < 30 * 60 * 40 && !match.finished()
                        && match.homeGoals() + match.awayGoals() == goals; i++) {
                    invoke(viewer, "frame", 1.0 / 30);
                }
                for (int i = 0; i < 65 && !match.finished(); i++) {
                    invoke(viewer, "frame", 1.0 / 30);
                }
            });
            waitFrames(5);
            once(null, () -> {
                Object watch = field(getScreen(), "watch");
                if (!Boolean.TRUE.equals(invoke(watch, "replaying"))) {
                    invoke(watch, "toggleReplay");
                }
            });
            waitFrames(60);
            once("game-match-replay", () -> { });
            untilShot("game-match-watch-result", () -> invoke(field(getScreen(), "watch"), "skip"),
                    this::matchResultReady, 900);
            once(null, () -> MatchEngines.reset());
        }
        // a few weeks of play so tables, history and finances have rows
        repeat(() -> playDays(5, 40));
        once(null, this::refreshGameScreen);
        for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(true)) {
            once("game-" + entry.labelKey().replace('_', '-'), () -> menu().openMenuEntry(entry.screen()));
        }
        once(null, () -> menu().openMenuEntry(GameScreenId.MAIN_SQUAD));
        waitFrames(5);
        once(null, () -> hover(LanguageModLoader.getValue("squad_col_acceleration")));
        waitFrames(40);
        once("game-squad-tooltip", () -> {
        });
        once("game-squad-team-sheet", () -> menu().openTeamSheet());
        once("game-player-detail", () -> {
            menu().openMenuEntry(GameScreenId.MAIN_SQUAD);
            menu().setSelectedPlayer(game.getCurrentClub().getPlayers().get(0));
            menu().setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
        });
        // G-04: the retained list as it looks on 16 April (the date moved there for the picture, then back)
        java.time.LocalDateTime[] tourDate = new java.time.LocalDateTime[1];
        once("game-retained-list", () -> {
            tourDate[0] = game.getGameDate();
            game.setGameDate(java.time.LocalDateTime.of(1889, 4, 16, 4, 0));
            com.rndmodgames.futtoboru.engine.contracts.ContractManager contracts = getGameEngine().getContractManager();
            List<com.rndmodgames.futtoboru.data.PlayerContract> ending = contracts.endingContracts(game.getCurrentClub());
            contracts.retain(ending.get(0));
            contracts.changeOfferedWage(game.getCurrentClub(), ending.get(0), 3);
            contracts.release(ending.get(1));
            menu().setActiveMainScreen(GameScreenId.RETAINED_LIST);
        });
        once(null, () -> game.setGameDate(tourDate[0]));
        once("game-league-detail", () -> {
            menu().openMenuEntry(GameScreenId.COMPETITIONS);
            menu().setSelectedLeague(game.getMainAuthority().getLeagues().get(0));
            menu().setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
        });
        once("game-cup-detail", () -> {
            menu().openMenuEntry(GameScreenId.COMPETITIONS);
            menu().setSelectedCup(firstCup());
            menu().setActiveMainScreen(GameScreenId.CUP_DETAIL);
        });
        once("game-cup-playoffs", () -> menu().setActiveMainScreen(GameScreenId.CUP_PLAYOFFS));
        // QOL2-U10: the screens no menu entry reaches (shortlist, signing proposal, tactics, authorities, country,
        // another person, annual meeting, season page) and an opened inbox letter, then Continue
        once("game-shortlist", () -> {
            menu().openMenuEntry(GameScreenId.CANDIDATES);
            menu().setActiveMainScreen(GameScreenId.SHORTLIST);
        });
        once("game-signing-proposal", () -> {
            menu().openMenuEntry(GameScreenId.COMMITTEE);
            menu().setActiveMainScreen(GameScreenId.SIGNING_PROPOSAL);
        });
        once("game-tactics", () -> {
            menu().openMenuEntry(GameScreenId.MAIN_SQUAD);
            menu().openTeamSheet();
            menu().setActiveMainScreen(GameScreenId.TACTICS);
        });
        once("game-world-authorities", () -> {
            menu().openMenuEntry(GameScreenId.AUTHORITY);
            menu().setSelectedAuthority(null);
            menu().setActiveMainScreen(GameScreenId.AUTHORITIES);
        });
        once("game-country", () -> {
            menu().openMenuEntry(GameScreenId.HOME);
            menu().setSelectedCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
            menu().setActiveMainScreen(GameScreenId.COUNTRY);
        });
        once("game-person-other", () -> {
            menu().openMenuEntry(GameScreenId.HOME);
            for (com.rndmodgames.futtoboru.data.Person person : game.getAllPersons()) {
                if (person != null && person != game.getOwner()) {
                    menu().setSelectedPerson(person);
                    break;
                }
            }
            menu().setActiveMainScreen(GameScreenId.PERSON_DETAILS);
        });
        once("game-annual-meeting", () -> {
            menu().openMenuEntry(GameScreenId.HOME);
            menu().setActiveMainScreen(GameScreenId.ANNUAL_MEETING);
        });
        once("game-season-page", () -> {
            menu().openMenuEntry(GameScreenId.HISTORY);
            menu().openSeasonPage(null);
        });
        once("game-inbox-letter", () -> {
            menu().openMenuEntry(GameScreenId.INBOX);
            Object inbox = field(menu(), "inboxScreenTable");
            @SuppressWarnings("unchecked")
            List<Message> letters = (List<Message>) invoke(inbox, "shownLetters");
            if (letters == null || letters.isEmpty()) {
                problems.add(passName + ": no inbox letter to open");
                skipShot = true;
                return;
            }
            invoke(inbox, "openLetter", letters.get(0));
        });
        // Continue from the letter: the day is played, then the dialog it may stop on is closed
        once(null, () -> clickQuiet(LanguageModLoader.getValue("continue_game")));
        waitFrames(5);
        waitUntil(() -> findButton(stage().getRoot(), LanguageModLoader.getValue("working"), null) == null, 900);
        once(null, () -> {
            UiDialogs.closeOpen();
            refreshGameScreen();
        });
        once("game-toast-f12", () -> {
            menu().openMenuEntry(GameScreenId.HOME);
            ((MainGameScreen) getScreen()).toastShort(LanguageModLoader.getValue("screenshot_taken"));
        });
        once("game-save-dialog", () -> runOption("OPTION_SAVE"));
        once("game-save-overwrite-confirm", () -> {
            com.kotcrab.vis.ui.widget.VisTextField name = (com.kotcrab.vis.ui.widget.VisTextField) field(
                    UiDialogsCurrent.get(), "nameField");
            name.setText("Preston 1888");
            invoke(UiDialogsCurrent.get(), "attemptSave");
        });
        once("game-unsaved-progress", () -> {
            UiDialogs.closeOpen();
            runOption("OPTION_LOAD");
        });
        // U-12: Esc on a question is its Cancel and stops there: the screen behind (a drill-down) does not go Back
        once(null, () -> {
            UiDialogs.closeOpen();
            menu().openMenuEntry(GameScreenId.MAIN_SQUAD);
            menu().setSelectedPlayer(game.getCurrentClub().getPlayers().get(0));
            menu().setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            runOption("OPTION_LOAD");
        });
        waitFrames(SETTLE_FRAMES);
        once(null, () -> expect(UiDialogs.isOpen(), "no unsaved-progress question to try Esc on"));
        once(null, this::pressEscape);
        waitFrames(SETTLE_FRAMES);
        once(null, () -> {
            expect(!UiDialogs.isOpen(), "Esc did not close the unsaved-progress question");
            expect(getSession().navigation().current() == GameScreenId.PLAYER_DETAIL,
                    "Esc on a dialog also went Back (screen " + getSession().navigation().current() + ")");
            pressEscape(); // no dialog now: Esc is Back again, to the squad
        });
        waitFrames(5);
        once(null, () -> {
            expect(getSession().navigation().current() == GameScreenId.MAIN_SQUAD,
                    "Esc without a dialog did not go Back to the squad");
            menu().openMenuEntry(GameScreenId.HOME);
            runOption("OPTION_LOAD");
        });
        waitFrames(SETTLE_FRAMES);
        once("game-load-dialog", () -> click(LanguageModLoader.getValue("discard_progress")));
        // QOL2-U10: Settings by the name of its Options entry (the index drifted once: it opened the holiday dialog)
        once("game-settings", () -> {
            UiDialogs.closeOpen();
            runOption("OPTION_SETTINGS");
        });
        waitFrames(SETTLE_FRAMES);
        once(null, () -> expect(getScreen() instanceof com.rndmodgames.futtoboru.screens.SettingsScreen,
                "Options > Settings did not open the Settings screen (" + getScreen().getClass().getSimpleName() + ")"));
        // in game, without a club (job seeker)
        once(null, () -> startGame(false));
        for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(false)) {
            once("jobs-" + entry.labelKey().replace('_', '-'), () -> menu().openMenuEntry(entry.screen()));
        }
        once("jobs-club-detail", () -> {
            menu().openMenuEntry(GameScreenId.CLUB_BROWSER);
            menu().setSelectedClubForDetail(DatabaseLoader.getInstance().getClubByDataId("preston-north-end"));
            menu().setActiveMainScreen(GameScreenId.CLUB_DETAIL);
        });
        once("jobs-my-applications-offer", () -> {
            JobOpening opening = anyOpening();
            getJobManager().applyForJob(game.getOwner(), opening);
            JobOffer offer = getJobManager().makeOffer(opening, game.getOwner());
            if (offer == null) {
                problems.add(passName + ": no job offer could be made");
                skipShot = true;
                return;
            }
            menu().setCurrentNegotiationOffer(offer);
            menu().openMenuEntry(GameScreenId.MY_APPLICATIONS);
        });
        once("jobs-job-offer", () -> menu().setActiveMainScreen(GameScreenId.JOB_OFFER));
        once("jobs-negotiation", () -> menu().setActiveMainScreen(GameScreenId.NEGOTIATION));
    }

    /** an open job opening: one that takes applications, else one created for a vacant post, else one made up */
    private JobOpening anyOpening() {
        com.rndmodgames.futtoboru.engine.jobs.JobManager jobs = getJobManager();
        List<JobOpening> open = jobs.getAvailableJobs();
        if (!open.isEmpty()) {
            return open.get(0);
        }
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        for (Club club : game.getAllClubs()) {
            JobOpening created = club == null ? null : jobs.createJobOpening(club, secretary);
            if (created != null) {
                return created;
            }
        }
        // every post is filled: a made-up opening at the first club
        Club club = game.getAllClubs().get(0);
        JobOpening opening = new JobOpening(club, secretary, game.getGameDate());
        opening.setId(900000L);
        opening.setApplicationDeadline(game.getGameDate().plusDays(14));
        game.getActiveJobOpenings().add(opening);
        return opening;
    }

    /** a fresh new game: manager at Preston, or a retired player without a club */
    private void startGame(boolean manager) {
        UiDialogs.closeOpen();
        game = NewGameFixture.newGameInSession(this);
        game.getOwner().setBirthDate(java.time.LocalDateTime.of(1850, 6, 1, 0, 0)); // the fixture's owner has none
        if (!manager) {
            game.getOwner().setPrimaryProfession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.RETIRED_PLAYER));
            game.getOwner().setCurrentClubId(null);
        }
        // what NewCareerBuilder.start does after the fixture's part
        NewCareerBuilder.generateAttributesForAllPlayers(this, game);
        NewCareerBuilder.createInitialAttributeSnapshots(game);
        Message welcome = getGameEngine().getMessageManager().createWelcomeMessage(game.getOwner(),
                game.getOwner().getPrimaryProfession(), england().get(0), game.getCurrentClub(),
                game.getGameStartDate());
        if (welcome != null) {
            getGameEngine().getMessageManager().deliverMessage(welcome);
        }
        getSession().navigation().reset();
        changeScreen(GAME_SCREEN);
    }

    /** a new game screen after days were played outside it (the date widget only updates through Continue) */
    private void refreshGameScreen() {
        getSession().navigation().reset();
        changeScreen(GAME_SCREEN);
    }

    /** advances days (as Continue does) until the next action is {@code action} or {@code maxDays} passed */
    private void playUntil(int action, int maxDays) {
        for (int day = 0; day < maxDays; day++) {
            if (getGameEngine().getNextGameAction() == action) {
                return;
            }
            if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION) {
                finishDraws();
            } else if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                getGameEngine().getMatchResult();
            }
            getGameEngine().continueGame();
        }
        problems.add(passName + ": next action " + action + " not reached in " + maxDays + " days");
    }

    private boolean playUntilCupDraw(int maxDays) {
        for (int day = 0; day < maxDays; day++) {
            if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION) {
                deliverScheduledDraws();
                if (mandatoryDraw("CUP_DRAW") != null) {
                    return true;
                }
                finishDraws();
            } else if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                getGameEngine().getMatchResult();
            }
            getGameEngine().continueGame();
        }
        return false;
    }

    private int played;

    /** plays {@code perFrame} days a frame until {@code total} days were played (keeps the window responsive) */
    private boolean playDays(int perFrame, int total) {
        for (int i = 0; i < perFrame && played < total; i++, played++) {
            if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION) {
                finishDraws();
            } else if (getGameEngine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                getGameEngine().getMatchResult();
            }
            getGameEngine().continueGame();
        }
        if (played >= total) {
            played = 0;
            return true;
        }
        return false;
    }

    /** the INBOX -> DRAW button: delivers a scheduled draw at once, then opens its draw screen */
    private void openDraw() {
        deliverScheduledDraws();
        if (mandatoryDraw("CUP_DRAW") != null) {
            menu().setActiveMainScreen(GameScreenId.CUP_DRAW);
        } else {
            menu().setActiveMainScreen(GameScreenId.LEAGUE_DRAW);
        }
    }

    private void deliverScheduledDraws() {
        if (game.getScheduledMessages() != null) {
            for (Message m : new ArrayList<>(game.getScheduledMessages())) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                    getGameEngine().getMessageManager().deliverMessage(m);
                }
            }
        }
    }

    private Message mandatoryDraw(String type) {
        for (Message m : game.getAllMessages()) {
            if (Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())
                    && type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    /** marks every mandatory draw read, as the player does by finishing the draw screens */
    private void finishDraws() {
        deliverScheduledDraws();
        for (Message m : game.getAllMessages()) {
            if (Boolean.TRUE.equals(m.getIsMandatory())) {
                m.setIsRead(true);
            }
        }
    }

    /** a saved game, a second one, the autosave and an unreadable file, for the Load dialog */
    private void makeSaves() {
        try {
            SaveGame saved = NewGameFixture.newGameInSession(this);
            SaveLoadSystem.saveGame(saved, "Preston 1888");
            File second = SaveLoadSystem.saveGame(saved, "Second season try");
            Files.copy(second.toPath(), SaveLoadSystem.autosaveFile().toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            SaveLoadSystem.writeSaveFile(new File(second.getParentFile(), "broken.json"), "{ not a save");
        } catch (Exception e) {
            problems.add(passName + ": saves not made: " + e);
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void once(String capture, Runnable action) {
        steps.add(new Step(capture, () -> {
            action.run();
            return true;
        }));
    }

    private void repeat(BooleanSupplier action) {
        steps.add(new Step(null, action));
    }

    /**
     * a stop reached by {@code trigger}, then waited for: captured once {@code ready} says so (checked every frame),
     * else after {@code maxFrames} a PROBLEM line and no capture
     */
    private void untilShot(String capture, Runnable trigger, BooleanSupplier ready, int maxFrames) {
        boolean[] started = {false};
        int[] frames = {0};
        steps.add(new Step(capture, () -> {
            if (!started[0]) {
                started[0] = true;
                trigger.run();
                return false;
            }
            if (ready.getAsBoolean()) {
                return true;
            }
            if (++frames[0] > maxFrames) {
                problems.add(passName + ": stop " + capture + " not ready after " + maxFrames + " frames");
                skipShot = true;
                return true;
            }
            return false;
        }));
    }

    /** waits until {@code ready} (at most {@code maxFrames}; a PROBLEM line when it never is) */
    private void waitUntil(BooleanSupplier ready, int maxFrames) {
        int[] frames = {0};
        steps.add(new Step(null, () -> {
            if (ready.getAsBoolean()) {
                return true;
            }
            if (++frames[0] > maxFrames) {
                problems.add(passName + ": wait not over after " + maxFrames + " frames");
                return true;
            }
            return false;
        }));
    }

    /** the result screen is up, its minute ticker skipped, and no button reads "Working..." */
    private boolean matchResultReady() {
        if (getSession().navigation().current() != GameScreenId.MATCH_RESULT) {
            return false;
        }
        if (findButton(stage().getRoot(), LanguageModLoader.getValue("working"), null) != null) {
            return false;
        }
        return !menu().skipMatchTicker();
    }

    private void waitFrames(int frames) {
        int[] left = {frames};
        steps.add(new Step(null, () -> --left[0] <= 0));
    }

    private void capture(String name) {
        int w = Gdx.graphics.getBackBufferWidth();
        int h = Gdx.graphics.getBackBufferHeight();
        byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
        for (int i = 3; i < pixels.length; i += 4) {
            pixels[i] = (byte) 255;
        }
        Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        BufferUtils.copy(pixels, 0, pixmap.getPixels(), pixels.length);
        shotNumber++;
        File file = new File(new File(outDir, passName), String.format("%02d-%s.png", shotNumber, name));
        PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pixmap, Deflater.BEST_COMPRESSION, false);
        pixmap.dispose();
        shots++;
        System.out.println("[tour] " + file.getPath());
    }

    /** the current screen drawn at {@code w} x {@code h} into a frame buffer and written like a capture */
    private void captureOffscreen(String name, int w, int h) {
        com.badlogic.gdx.graphics.glutils.FrameBuffer fbo = new com.badlogic.gdx.graphics.glutils.FrameBuffer(
                Pixmap.Format.RGBA8888, w, h, false);
        Screen screen = getScreen();
        try {
            fbo.begin();
            screen.resize(w, h);
            screen.render(0f);
            byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
            fbo.end();
            for (int i = 3; i < pixels.length; i += 4) {
                pixels[i] = (byte) 255;
            }
            Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
            BufferUtils.copy(pixels, 0, pixmap.getPixels(), pixels.length);
            shotNumber++;
            File file = new File(new File(outDir, passName), String.format("%02d-%s.png", shotNumber, name));
            PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pixmap, Deflater.BEST_COMPRESSION, false);
            pixmap.dispose();
            shots++;
            System.out.println("[tour] " + file.getPath());
        } finally {
            fbo.dispose();
            screen.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
    }

    private List<Country> england() {
        List<Country> countries = new ArrayList<>();
        countries.add(DatabaseLoader.getInstance().getCountryByDataId("england"));
        return countries;
    }

    private Competition firstCup() {
        return game.getAllCups().get(0);
    }

    private MainMenuManager menu() {
        return getGameEngine().getMainMenuManager();
    }

    private MainGameMenuTable topMenu() {
        return menu().getTopMenu();
    }

    /** an Options entry by the name of its constant in the top bar (OPTION_SAVE, OPTION_LOAD, OPTION_SETTINGS) */
    private void runOption(String name) {
        int option = (Integer) staticField(MainGameMenuTable.class, name);
        invoke(topMenu(), "runOption", option, stage());
    }

    private static boolean hasField(Object target, String name) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                c.getDeclaredField(name);
                return true;
            } catch (NoSuchFieldException next) {
                // superclass
            }
        }
        return false;
    }

    /** E-21f: plays {@code ticks} ticks of the watched match at once (the tour's way to reach a minute) */
    private void playWatched(int ticks) {
        EcsMatchEngine.Live match = (EcsMatchEngine.Live) field(field(getScreen(), "watch"), "live");
        for (int i = 0; i < ticks && !match.finished(); i++) {
            match.tick();
        }
    }

    /** the current screen's stage */
    private Stage stage() {
        Screen screen = getScreen();
        for (Class<?> c = screen.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Stage.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        return (Stage) f.get(screen);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
        }
        throw new IllegalStateException("no stage on " + screen);
    }

    /** Esc through the screen's real input processor (stage first, then the screen's own keys) */
    private void pressEscape() {
        pressKey(Keys.ESCAPE);
    }

    /** a key through the screen's real input processor */
    private void pressKey(int key) {
        Gdx.input.getInputProcessor().keyDown(key);
        Gdx.input.getInputProcessor().keyUp(key);
    }

    /** a tour check: {@code problem} is reported (exit code 1) unless {@code ok} */
    private void expect(boolean ok, String problem) {
        if (!ok) {
            problems.add(passName + ": " + problem);
        }
    }

    /** clicks the last visible button reading {@code text} (dialogs are added last, so they win) */
    private void click(String text) {
        if (!clickQuiet(text)) {
            problems.add(passName + ": no button \"" + text + "\" to click");
        }
    }

    /** like {@link #click}, but a missing button also cancels the capture of this stop (a blank panel is no shot) */
    private void clickShot(String text) {
        if (!clickQuiet(text)) {
            problems.add(passName + ": no button \"" + text + "\" to click");
            skipShot = true;
        }
    }

    /** @return false when no visible button reads {@code text} */
    private boolean clickQuiet(String text) {
        Stage stage = stage();
        TextButton button = findButton(stage.getRoot(), text, null);
        if (button == null) {
            return false;
        }
        // QOL2 after-tour: a button below the fold (the preview's follow row) is scrolled into view first; a touch at
        // its clipped place hit nothing and the watch stops failed
        for (com.badlogic.gdx.scenes.scene2d.Actor a = button.getParent(); a != null; a = a.getParent()) {
            if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                com.badlogic.gdx.scenes.scene2d.ui.ScrollPane pane = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) a;
                Vector2 in = button.localToActorCoordinates(pane.getActor(), new Vector2());
                pane.scrollTo(in.x, in.y, button.getWidth(), button.getHeight());
                pane.updateVisualScroll();
                pane.invalidate();
                pane.validate();
            }
        }
        Vector2 at = button.localToStageCoordinates(new Vector2(button.getWidth() / 2f, button.getHeight() / 2f));
        stage.stageToScreenCoordinates(at);
        stage.touchDown((int) at.x, (int) at.y, 0, 0);
        stage.touchUp((int) at.x, (int) at.y, 0, 0);
        return true;
    }

    /** moves the mouse over the last visible label reading {@code text} (shows its tooltip) */
    private void hover(String text) {
        Stage stage = stage();
        Actor label = findActor(stage.getRoot(), text, null);
        if (label == null) {
            problems.add(passName + ": no label \"" + text + "\" to hover");
            return;
        }
        Vector2 at = label.localToStageCoordinates(new Vector2(label.getWidth() / 2f, label.getHeight() / 2f));
        stage.stageToScreenCoordinates(at);
        stage.mouseMoved((int) at.x, (int) at.y);
    }

    private static Actor findActor(Actor actor, String text, Actor found) {
        if (!actor.isVisible()) {
            return found;
        }
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Label
                && text.equals(((com.badlogic.gdx.scenes.scene2d.ui.Label) actor).getText().toString())) {
            found = actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                found = findActor(child, text, found);
            }
        }
        return found;
    }

    private static TextButton findButton(Actor actor, String text, TextButton found) {
        if (!actor.isVisible()) {
            return found;
        }
        if (actor instanceof TextButton && text.equals(((TextButton) actor).getText().toString())) {
            found = (TextButton) actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                found = findButton(child, text, found);
            }
        }
        return found;
    }

    /** the dialog open through {@link UiDialogs} */
    private static final class UiDialogsCurrent {
        static Object get() {
            return staticField(UiDialogs.class, "current");
        }
    }

    private static Object staticField(Class<?> type, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object field(Object target, String name) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException next) {
                // superclass
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("no field " + name + " on " + target.getClass());
    }

    private static Object invoke(Object target, String name, Object... args) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    try {
                        m.setAccessible(true);
                        return m.invoke(target, args);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(name + ": " + e.getCause(), e);
                    }
                }
            }
        }
        throw new IllegalStateException("no method " + name + " on " + target.getClass());
    }
}
