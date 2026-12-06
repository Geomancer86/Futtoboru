package com.rndmodgames.desktop;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.badlogic.gdx.utils.I18NBundle;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.watch.MatchWatchView;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.screens.MainGameScreen;
import com.rndmodgames.futtoboru.screens.MenuScreen;
import com.rndmodgames.futtoboru.screens.NewCareerScreen;
import com.rndmodgames.futtoboru.screens.SettingsScreen;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Q-01: the UI playthrough. Plays the real game in an LWJGL3 window as a player does, by clicking the screens'
 * buttons (labels from the bundles) and typing into their fields:
 * <ol>
 * <li>New Game, Create manager (typed), Start, Next, Retired Player (no club), Start game; every job-seeker menu
 * entry and drill-down; applies for manager jobs on the Job Board, My Applications, Continue until an offer, View
 * offer, Negotiate and Back, Accept: the club menu, every entry and drill-down; Options, Settings, Match engine
 * New (beta), Back; Continue (draws done on the draw screens) to the first match day; Match preview, Watch match,
 * Skip, Continue to the result; a few more days.</li>
 * <li>Options, Quit to menu (discard), New Game with the saved manager, Manager at Preston North End (the club box
 * must offer the country's clubs); every club menu entry; Classic engine; first match day, Match preview, Match
 * result, a few more days.</li>
 * </ol>
 * It fails (exit code 1, every problem listed) on any uncaught exception, any {@code Log.error}, a button that is
 * not there, or a screen that does not move on (a step over its frame budget). Saves and manager files go to a
 * temporary folder; the match engine preference is put back as it was.
 *
 * <p>ARG-PLAYTOUR: with {@code -Dfuttoboru.playthrough.startSeason=1893}, {@code .club=lomas-athletic} and/or
 * {@code .until=1894-01-05} it plays one career day by day instead ({@link #buildSeasonTourSteps}), with shots and a
 * {@code season-tour.txt} report in {@code .reportDir} (default {@code futtoboru-desktop/target/playthrough}).
 *
 * <p>Run: {@code tools/ui/playthrough.sh} / {@code .bat}; on Jenkins through {@code PlaythroughIT} ({@code -Psmoke}).
 */
public final class PlaythroughTour extends Futtoboru {

    static final String OK_LINE = "FUTTOBORU PLAYTHROUGH OK";
    static final String PROBLEM_PREFIX = "[playthrough] PROBLEM ";

    private static final long SEED = Long.getLong("futtoboru.playthrough.seed", 1888L);
    /** frames a plain step may take (60 fps: 10 s) */
    private static final int STEP_FRAMES = 600;
    /** frames after a click before the next look at the screen (dialog fades take 0.4 s) */
    private static final int SETTLE = 30;
    /** the whole run (a watchdog halts a run that hangs outside the render loop); a season tour sets it longer */
    private static final long TIMEOUT_MILLIS = Long.getLong("futtoboru.playthrough.timeoutMinutes", 25L) * 60 * 1000L;

    private final List<Step> steps = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private int stepIndex;
    private int stepFrames;
    private int cooldown;
    private String originalEngine;
    private String route = "";

    private static final class Step {
        final String name;
        final BooleanSupplier action;
        final int maxFrames;

        Step(String name, BooleanSupplier action, int maxFrames) {
            this.name = name;
            this.action = action;
            this.maxFrames = maxFrames;
        }
    }

    public static void main(String[] args) {
        // the real launcher reads the monitor's OS scale (200% on a HiDPI laptop = UI x2); the tour can do the same
        String scale = System.getProperty("futtoboru.playthrough.systemScale");
        if (scale != null) {
            com.rndmodgames.futtoboru.ui.UiScale.setSystemScale(Float.parseFloat(scale));
        }
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(TIMEOUT_MILLIS);
            } catch (InterruptedException e) {
                return;
            }
            System.out.println(PROBLEM_PREFIX + "timed out after " + TIMEOUT_MILLIS + " ms");
            Runtime.getRuntime().halt(SmokeRun.EXIT_TIMEOUT);
        }, "playthrough-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Futtoboru playthrough");
        config.setWindowedMode(1280, 720);
        config.useVsync(false);
        config.setForegroundFPS(60);
        config.setIdleFPS(60);

        PlaythroughTour tour = new PlaythroughTour();
        long start = System.currentTimeMillis();
        try {
            new Lwjgl3Application(tour, config);
        } catch (Throwable t) {
            int code = SmokeRun.exitCodeFor(t);
            if (code == SmokeRun.EXIT_NO_DISPLAY) {
                System.exit(code);
            }
            tour.problems.add("uncaught exception (outside the tour's steps): " + t);
            t.printStackTrace(System.out);
        }
        tour.restorePreferences();
        System.out.println("[playthrough] " + Math.min(tour.stepIndex, tour.steps.size()) + "/" + tour.steps.size() + " steps in "
                + (System.currentTimeMillis() - start) / 1000 + " s");
        for (String problem : tour.problems) {
            System.out.println(PROBLEM_PREFIX + problem);
        }
        if (tour.problems.isEmpty()) {
            System.out.println(OK_LINE);
        }
        System.exit(tour.problems.isEmpty() ? 0 : 1);
    }

    private PlaythroughTour() {
        super(SEED);
    }

    @Override
    public void create() {
        try {
            File folder = Files.createTempDirectory("futtoboru-playthrough").toFile();
            folder.deleteOnExit();
            SaveLoadSystem.setGameFolder(folder);
            String extra = System.getProperty("futtoboru.playthrough.managerFile");
            String loadSave = System.getProperty("futtoboru.playthrough.loadSave");
            if (loadSave != null) { // PT-E01: an older real save, loaded from the Load screen (it is the only one listed)
                File saves = SaveLoadSystem.getSavesFolder();
                saves.mkdirs();
                Files.copy(new File(loadSave).toPath(), new File(saves, "tour-save" + SaveLoadSystem.SAVE_EXTENSION).toPath());
            }
            if (extra != null) {
                File managers = new File(folder, "managers");
                managers.mkdirs();
                Files.copy(new File(extra).toPath(), new File(managers, new File(extra).getName()).toPath());
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        Log.addErrorListener((category, tag, message, error) -> problems.add(route + "Log.error [" + category
                + (tag != null ? "/" + tag : "") + "] " + message + (error != null ? " (" + error + ")" : "")));
        super.create();
        originalEngine = preferences.getMatchEngine();
        LanguageModLoader.setBundle(I18NBundle.createBundle(Gdx.files.internal("mods/language/BaseBundle"),
                new Locale(System.getProperty("futtoboru.playthrough.locale", "en_US"))));
        UiScale.setSetting(1f);
        Gdx.graphics.setWindowedMode(1280, 720);
        changeScreen(MENU_SCREEN); // built again in the tour's language
        buildSteps();
    }

    @Override
    public void render() {
        try {
            super.render();
        } catch (Throwable t) {
            problems.add(route + "uncaught exception in render (step " + currentStepName() + "): " + t);
            t.printStackTrace(System.out);
            abort();
            return;
        }
        if (stepIndex >= steps.size()) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        Step step = steps.get(stepIndex);
        boolean done;
        try {
            done = step.action.getAsBoolean();
        } catch (Throwable t) {
            problems.add(route + "step " + step.name + ": " + t);
            t.printStackTrace(System.out);
            abort();
            return;
        }
        if (done) {
            System.out.println("[playthrough] " + route + step.name);
            stepIndex++;
            stepFrames = 0;
        } else if (++stepFrames > step.maxFrames) {
            problems.add(route + "stuck at step " + step.name + " (screen " + screenName() + ")");
            abort();
        }
    }

    private void abort() {
        stepIndex = steps.size();
        restorePreferences();
        Gdx.app.exit();
    }

    private void restorePreferences() {
        if (originalEngine != null && preferences != null) {
            preferences.updateMatchEngine(originalEngine);
            originalEngine = null;
        }
    }

    // ------------------------------------------------------------------------------------------------ the playthrough

    private void buildSteps() {
        if (System.getProperty("futtoboru.playthrough.loadSave") != null) {
            buildLoadSaveSteps();
            return;
        }
        SeasonTourPlan plan = SeasonTourPlan.from(System.getProperties());
        if (plan != null) { // ARG-PLAYTOUR: a start season, a club, a season played day by day to a date
            buildSeasonTourSteps(plan);
            return;
        }
        // 1. a retired player without a club finds a manager's job
        act("route 1", () -> route = "[unemployed] ");
        waitFor("main menu", () -> getScreen() instanceof MenuScreen);
        settle();
        click("menu_new_career"); // U-20b: the main menu button
        waitFor("new career screen", () -> getScreen() instanceof NewCareerScreen);
        click("next"); // U-20f: 1 Season -> 2 Manager
        waitForStep(1);
        pressNamed("new-manager"); // "+ Create a new manager" (the form is open already without saved managers)
        act("type the manager", () -> {
            List<VisTextField> fields = new ArrayList<>();
            collect(stage().getRoot(), VisTextField.class, fields);
            expect(fields.size() >= 3, "the manager form has " + fields.size() + " text fields, wanted 3");
            type(fields.get(0), "Tom");
            type(fields.get(1), "Tour");
            type(fields.get(2), "01/06/1850");
        });
        click("create_manager"); // saved and selected
        click("next"); // 2 Manager -> 3 World
        waitForStep(2);
        click("next"); // 3 World -> 4 Your start
        waitForStep(3);
        selectProfession(System.getProperty("futtoboru.playthrough.profession", Profession.RETIRED_PLAYER));
        act("no club for a retired player", () -> expect(clubCards() == 0
                || System.getProperty("futtoboru.playthrough.profession") != null, "a retired player can pick a club"));
        click("newcareer_start");
        waitFor("in game", () -> getScreen() instanceof MainGameScreen);
        settle();
        act("the created manager", () -> expect("Tour".equals(game().getOwner().getLastname()),
                "the game started with manager " + game().getOwner().getLastname() + ", not the one just created"));
        act("no club check", () -> expect(game().getCurrentClub() == null, "the retired player has a club"));
        openEveryMenuEntry(false);
        click("club_browser");
        click("jobs_view");
        expectScreen(GameScreenId.CLUB_DETAIL);
        click("back");
        expectScreen(GameScreenId.CLUB_BROWSER);
        click("job_board");
        applyForManagerJobs(4);
        click("my_applications");
        expectScreen(GameScreenId.MY_APPLICATIONS);
        // from the club browser too: Apply opens the club, Apply there on its first open post
        click("club_browser");
        click("jobs_apply");
        expectScreen(GameScreenId.CLUB_DETAIL);
        step("apply on the club page", () -> {
            TextButton apply = findButton("club_apply");
            if (apply != null) {
                pressButton(apply);
            }
            return true;
        });
        settle();
        closeDialog();
        click("my_applications");
        expectScreen(GameScreenId.MY_APPLICATIONS);
        // days go by on My Applications (it updates every day), then the offer
        advanceDays(7);
        expectScreen(GameScreenId.MY_APPLICATIONS);
        click("home");
        advanceUntil("an offer", () -> !getJobManager().getPlayerOffers(game().getOwner()).isEmpty(), 120);
        click("my_applications");
        expectScreen(GameScreenId.MY_APPLICATIONS);
        click("jobs_view_offer");
        expectScreen(GameScreenId.JOB_OFFER);
        step("negotiate and back", () -> {
            if (findButton("jobs_negotiate") != null) {
                pressButton(findButton("jobs_negotiate"));
                expect(current() == GameScreenId.NEGOTIATION, "Negotiate did not open the negotiation");
                pressButton(findButton("back"));
                expect(current() == GameScreenId.JOB_OFFER, "Back from the negotiation went to " + current());
            }
            return true;
        });
        settle();
        click("jobs_accept");
        closeDialog();
        act("hired", () -> {
            expect(game().getCurrentClub() != null, "accepting the offer gave no club");
            expect(findButton("squad") != null, "no club menu after accepting the offer");
        });
        openEveryMenuEntry(true);
        chooseEngine(MatchEngine.ECS);
        advanceUntil("the first match day", () -> visible(topButton("matchPreviewButton")), 200);
        openDrillDowns();
        openEveryMenuEntry(true);
        waitFor("match day button", () -> visible(topButton("matchPreviewButton")));
        step("match preview", () -> pressButton(topButton("matchPreviewButton")));
        expectScreen(GameScreenId.MATCH_PREVIEW);
        click("watch_match");
        waitFor("the match viewer", () -> watchView() != null);
        settle();
        watchGoalReplay();
        step("skip to result", () -> {
            TextButton skip = findButton("watch_skip");
            if (skip != null && !skip.isDisabled()) {
                pressButton(skip);
            }
            return true;
        });
        settle();
        // Skip plays the rest and opens the result (or leaves Continue at full time)
        step("full time", () -> {
            if (watchView() == null) {
                return true;
            }
            TextButton cont = findButton("watch_continue");
            if (cont != null && visible(cont)) {
                pressButton(cont);
            }
            return false;
        }, 60 * 60);
        waitFor("the match result", () -> current() == GameScreenId.MATCH_RESULT && watchView() == null);
        settle();
        advanceDays(5);

        // 2. a manager picks his club on the new game screens
        act("route 2", () -> route = "[manager] ");
        act("quit to menu", () -> selectInBox(String.class, LanguageModLoader.getValue("quit_to_menu")::equals));
        settle();
        click("discard_progress");
        waitFor("main menu", () -> getScreen() instanceof MenuScreen);
        settle();
        newCareerToYourStart();
        selectProfession(Profession.MANAGER);
        act("clubs for a manager", () -> expect(clubCards() > 1, "a manager cannot pick a club (" + clubCards()
                + " club cards)"));
        pressNamed("club:preston-north-end");
        click("newcareer_start");
        waitFor("in game", () -> getScreen() instanceof MainGameScreen);
        settle();
        act("at Preston", () -> expect(game().getCurrentClub() != null
                && "preston-north-end".equals(game().getCurrentClub().getDataId()),
                "the manager is not at Preston: " + game().getCurrentClub()));
        openHomeCards();
        openEveryMenuEntry(true);
        chooseEngine(MatchEngine.INSTANT);
        continueToEvent();
        step("match preview", () -> pressButton(topButton("matchPreviewButton")));
        expectScreen(GameScreenId.MATCH_PREVIEW);
        step("match result", () -> pressButton(topButton("matchResultButton")));
        expectScreen(GameScreenId.MATCH_RESULT);
        advanceDays(5);

        // 3. a second new game in the same session, without a club: the job screens with the new game's data
        act("route 3", () -> route = "[second game, unemployed] ");
        act("quit to menu", () -> selectInBox(String.class, LanguageModLoader.getValue("quit_to_menu")::equals));
        settle();
        click("discard_progress");
        waitFor("main menu", () -> getScreen() instanceof MenuScreen);
        settle();
        newCareerToYourStart();
        selectProfession(Profession.AGENT);
        click("newcareer_start");
        waitFor("in game", () -> getScreen() instanceof MainGameScreen);
        settle();
        click("my_applications");
        expectScreen(GameScreenId.MY_APPLICATIONS);
        click("job_board");
        applyForManagerJobs(2);
        click("my_applications");
        expectScreen(GameScreenId.MY_APPLICATIONS);
        advanceDays(3);
        expectScreen(GameScreenId.MY_APPLICATIONS);
        act("done", this::abort);
    }

    /**
     * PT-E01 (-Dfuttoboru.playthrough.loadSave=file): load that save from the Load screen, then open every menu entry
     * and every Home card, as the producer did with a save from an earlier version.
     */
    private void buildLoadSaveSteps() {
        act("route load", () -> route = "[load save] ");
        waitFor("main menu", () -> getScreen() instanceof MenuScreen);
        settle();
        java.util.List<com.rndmodgames.futtoboru.system.save.SaveSummary> listed = SaveLoadSystem.listSaves();
        boolean manager = !listed.isEmpty() && listed.get(0).getClubDataId() != null;
        click("menu_load_game");
        click("load"); // the first (only) save is selected
        waitFor("in game", () -> getScreen() instanceof MainGameScreen);
        settle();
        openEveryMenuEntry(manager);
        if (manager) {
            openHomeCards();
        }
        act("done", this::abort);
    }

    // ------------------------------------------------------------------------------------------------ season tour

    /** letters a season tour opens and answers at most this often each (a recruitment letter has a button per man) */
    private static final int LETTER_ATTEMPTS = 6;
    /** the screens shot at the start, at each month start and at the end */
    private static final GameScreenId[] SHOT_SCREENS = { GameScreenId.HOME, GameScreenId.FINANCES,
            GameScreenId.AUTHORITY, GameScreenId.CANDIDATES, GameScreenId.INBOX, GameScreenId.LEAGUE_DETAIL };

    private SeasonTourPlan plan;
    private java.time.LocalDateTime tourStart;
    private java.time.LocalDate lastShots;
    private boolean watchedOnce;
    private int shotNumber;
    private final List<String> shotLabels = new ArrayList<>();
    private final java.util.Map<com.rndmodgames.futtoboru.data.Message, Integer> letterAttempts = new java.util.IdentityHashMap<>();
    private final java.util.Map<String, Integer> lettersAnswered = new java.util.HashMap<>();
    private final List<String> answerLines = new ArrayList<>();
    /** 0: no letter in hand; 1: the Inbox opened, the letter to select; 2: the letter shown, its first answer to press */
    private int letterPhase;
    private com.rndmodgames.futtoboru.data.Message letterInHand;

    /**
     * ARG-PLAYTOUR (D71 Q6): New career on the season card {@code startSeason}, a manager created, Manager at
     * {@code club}, then day by day with Continue to {@code until}: letters awaiting an answer (and the amateurismo
     * marron warnings) answered with their first option in the Inbox, each match day through Match preview and Match
     * result (the first match watched, skipped to the end). Shots of Home, Finances, Authorities, Candidates, Inbox and
     * the league table at the start, at each month start and at the end, and a text report, into {@code reportDir}.
     */
    private void buildSeasonTourSteps(SeasonTourPlan plan) {
        this.plan = plan;
        act("route season tour", () -> route = "[season tour " + (plan.startSeason != null ? plan.startSeason : "default")
                + (plan.club != null ? " " + plan.club : "") + "] ");
        waitFor("main menu", () -> getScreen() instanceof MenuScreen);
        settle();
        click("menu_new_career");
        waitFor("new career screen", () -> getScreen() instanceof NewCareerScreen);
        if (plan.startSeason != null) {
            pressNamed("season:" + plan.startSeason); // START-89: its world is built on the click
            waitFor("season " + plan.startSeason, () -> getScreen() instanceof NewCareerScreen
                    && stage().getRoot().findActor("step-0") != null, STEP_FRAMES * 6);
            settle();
        }
        click("next"); // 1 Season -> 2 Manager
        waitForStep(1);
        pressNamed("new-manager");
        act("type the manager", () -> {
            List<VisTextField> fields = new ArrayList<>();
            collect(stage().getRoot(), VisTextField.class, fields);
            expect(fields.size() >= 3, "the manager form has " + fields.size() + " text fields, wanted 3");
            type(fields.get(0), "Tom");
            type(fields.get(1), "Tour");
            type(fields.get(2), "01/06/1850");
        });
        click("create_manager");
        click("next"); // 2 Manager -> 3 World
        waitForStep(2);
        click("next"); // 3 World -> 4 Your start
        waitForStep(3);
        selectProfession(plan.club != null ? Profession.MANAGER
                : System.getProperty("futtoboru.playthrough.profession", Profession.MANAGER));
        if (plan.club != null) {
            pressNamed("club:" + plan.club);
        }
        click("newcareer_start");
        waitFor("in game", () -> getScreen() instanceof MainGameScreen, STEP_FRAMES * 12); // START-AUG: a close season
        settle();
        act("the start", () -> {
            if (plan.club != null) {
                expect(game().getCurrentClub() != null && plan.club.equals(game().getCurrentClub().getDataId()),
                        "the manager is not at " + plan.club + ": " + game().getCurrentClub());
            }
            tourStart = game().getGameDate();
            lastShots = tourStart.toLocalDate();
            System.out.println("[playthrough] " + route + "started " + tourStart.toLocalDate());
        });
        shots("start");
        addPlayStep();
    }

    /** one stretch of days: it ends at a month start (the shots, then the next stretch) or on the until day */
    private void addPlayStep() {
        step("play until " + (plan.until != null ? plan.until : "the start"), () -> {
            if (letterPhase != 0) {
                handLetter();
                return false;
            }
            if (watchView() != null) { // the one watched match: skip to the end, Continue at full time
                idleFrames = 0;
                TextButton skip = findButton("watch_skip");
                TextButton cont = findButton("watch_continue");
                if (cont != null && visible(cont)) {
                    pressButton(cont);
                    cooldown = SETTLE;
                } else if (skip != null && !skip.isDisabled()) {
                    pressButton(skip);
                    cooldown = SETTLE;
                }
                return false;
            }
            java.time.LocalDate today = game().getGameDate().toLocalDate();
            if (calm()) {
                if (SeasonTourPlan.reached(today, plan.until)) {
                    insertNext(() -> {
                        shots("end");
                        act("season tour report", this::writeSeasonReport);
                        act("done", this::abort);
                    });
                    return true;
                }
                if (SeasonTourPlan.newMonth(lastShots, today)) {
                    lastShots = today;
                    String label = java.time.YearMonth.from(today).toString();
                    insertNext(() -> {
                        shots(label);
                        addPlayStep();
                    });
                    return true;
                }
                com.rndmodgames.futtoboru.data.Message letter = letterToAnswer(today);
                if (letter != null) {
                    letterAttempts.merge(letter, 1, Integer::sum);
                    letterInHand = letter;
                    letterPhase = 1;
                    idleFrames = 0;
                    menu().openMenuEntry(GameScreenId.INBOX);
                    cooldown = SETTLE;
                    return false;
                }
            }
            if (!watchedOnce && current() == GameScreenId.MATCH_PREVIEW && !UiDialogs.isOpen()) {
                TextButton watch = findButton("watch_match");
                if (watch != null && !watch.isDisabled()) {
                    watchedOnce = true;
                    pressButton(watch);
                    cooldown = SETTLE;
                    return false;
                }
                watchedOnce = true; // no viewer offered (Classic/instant engine): the result path from now on
            }
            playOneAction();
            return false;
        }, 45 * 600);
    }

    /** nothing open, nothing being processed, no draw or match screen: the tour may leave the screen */
    private boolean calm() {
        if (UiDialogs.isOpen() || topMenu().isBusy() || watchView() != null || visible(topButton("drawButton"))) {
            return false;
        }
        GameScreenId screen = current();
        return screen != GameScreenId.LEAGUE_DRAW && screen != GameScreenId.CUP_DRAW
                && screen != GameScreenId.MATCH_PREVIEW;
    }

    /** a letter awaiting an answer (BUG-01 mark) or an unanswered amateurismo marron warning, not tried too often */
    private com.rndmodgames.futtoboru.data.Message letterToAnswer(java.time.LocalDate today) {
        List<com.rndmodgames.futtoboru.data.Message> all = game().getAllMessages();
        if (all == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Message m : new ArrayList<>(all)) {
            if (m == null || Boolean.TRUE.equals(m.getIsDeleted())) {
                continue;
            }
            int tried = letterAttempts.getOrDefault(m, 0);
            boolean marron = com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron.MSG_NOTICE
                    .equals(m.getMessageType()) && tried == 0;
            if (tried < LETTER_ATTEMPTS && (marron
                    || com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(game(), m, today))) {
                return m;
            }
        }
        return null;
    }

    /** the letter in hand: selected in the Inbox, then its first answer pressed (Mark as read when it has none) */
    private void handLetter() {
        idleFrames = 0;
        com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inbox = (com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable)
                findActor(stage().getRoot(), com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable.class);
        String type = letterInHand.getMessageType();
        if (inbox == null) {
            answerLines.add(game().getGameDate().toLocalDate() + " " + type + ": the Inbox did not open (" + screenName() + ")");
            letterPhase = 0;
            return;
        }
        if (letterPhase == 1) {
            inbox.selectMessage(letterInHand);
            letterPhase = 2;
            cooldown = SETTLE;
            return;
        }
        TextButton answer = firstAnswer(inbox);
        String line = game().getGameDate().toLocalDate() + " " + type + " \"" + letterInHand.getTitle() + "\": "
                + (answer != null ? answer.getText() : "no answer button");
        answerLines.add(line);
        System.out.println("[playthrough] " + route + "letter " + line);
        if (answer != null) {
            SeasonTourPlan.count(lettersAnswered, type);
            pressButton(answer);
        }
        letterPhase = 0;
        letterInHand = null;
        cooldown = SETTLE;
    }

    /** the first enabled answer button of the letter shown (not the delegation, file, read or related buttons) */
    private TextButton firstAnswer(com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inbox) {
        Group detail = (Group) field(inbox, "messageDetailTable");
        Actor delegation = detail.findActor(com.rndmodgames.futtoboru.tables.inbox.InboxDelegationActions.TABLE_NAME);
        List<TextButton> buttons = new ArrayList<>();
        collect(detail, TextButton.class, buttons);
        String read = LanguageModLoader.getValue("inbox_mark_read");
        String unread = LanguageModLoader.getValue("inbox_mark_unread");
        String back = LanguageModLoader.getValue("inbox_back_to_list");
        TextButton markRead = null;
        for (TextButton b : buttons) {
            String text = b.getText().toString();
            String name = b.getName() != null ? b.getName() : "";
            if (read.equals(text)) {
                markRead = b;
            }
            if (b.isDisabled() || (delegation != null && b.isDescendantOf(delegation)) || read.equals(text)
                    || unread.equals(text) || back.equals(text) || name.equals("inbox-action")
                    || name.equals("inbox-file-away") || name.equals("inbox-unfile")) {
                continue;
            }
            return b;
        }
        return markRead;
    }

    /** opens each shot screen from its menu entry (the league table from Competitions) and writes a PNG of it */
    private void shots(String label) {
        act("shots " + label, () -> shotLabels.add(label + " (" + game().getGameDate().toLocalDate() + ")"));
        for (GameScreenId screen : SHOT_SCREENS) {
            act("open " + screen, () -> {
                if (screen == GameScreenId.LEAGUE_DETAIL) {
                    menu().openMenuEntry(GameScreenId.COMPETITIONS);
                    com.rndmodgames.futtoboru.data.League league = playerLeague();
                    if (league != null) {
                        menu().setSelectedLeague(league);
                        menu().setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                    }
                } else {
                    menu().openMenuEntry(screen);
                }
            });
            settle();
            act("shot " + screen, () -> capture(label, current().name()));
        }
        act("home", () -> menu().openMenuEntry(GameScreenId.HOME));
        settle();
    }

    /** the league the player's club plays in (else the main authority's first) */
    private com.rndmodgames.futtoboru.data.League playerLeague() {
        com.rndmodgames.futtoboru.data.Club own = game().getCurrentClub();
        List<com.rndmodgames.futtoboru.data.League> leagues = game().getMainAuthority() != null
                ? game().getMainAuthority().getLeagues() : null;
        if (leagues == null || leagues.isEmpty()) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.League l : leagues) {
            if (own != null && l.getLeagueClubs() != null && l.getLeagueClubs().contains(own)) {
                return l;
            }
        }
        return leagues.get(0);
    }

    private void capture(String label, String screen) {
        int w = Gdx.graphics.getBackBufferWidth();
        int h = Gdx.graphics.getBackBufferHeight();
        byte[] pixels = com.badlogic.gdx.utils.ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
        for (int i = 3; i < pixels.length; i += 4) {
            pixels[i] = (byte) 255;
        }
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(w, h,
                com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        com.badlogic.gdx.utils.BufferUtils.copy(pixels, 0, pixmap.getPixels(), pixels.length);
        File file = new File(plan.reportDir, SeasonTourPlan.shotFile(++shotNumber, label, screen));
        file.getParentFile().mkdirs();
        com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pixmap,
                java.util.zip.Deflater.BEST_COMPRESSION, false);
        pixmap.dispose();
        System.out.println("[playthrough] " + route + "shot " + file.getPath());
    }

    /** dates, matches and results, the tables, the balance, letters by type, problems: season-tour.txt */
    private void writeSeasonReport() {
        SaveGame g = game();
        com.rndmodgames.futtoboru.data.Club own = g.getCurrentClub();
        StringBuilder r = new StringBuilder();
        String nl = System.lineSeparator();
        r.append("Futtoboru season tour (ARG-PLAYTOUR)").append(nl);
        r.append("season ").append(plan.startSeason != null ? plan.startSeason : "default").append(", club ")
                .append(plan.club != null ? plan.club : "-").append(", until ").append(plan.until).append(", seed ")
                .append(SEED).append(", engine ").append(MatchEngines.selectedId()).append(nl);
        r.append("started ").append(tourStart != null ? tourStart.toLocalDate() : "-").append(", reached ")
                .append(g.getGameDate().toLocalDate()).append(nl);
        r.append("shots: ").append(String.join(", ", shotLabels)).append(" (").append(shotNumber).append(" files in ")
                .append(new File(plan.reportDir).getAbsolutePath()).append(')').append(nl).append(nl);

        List<com.rndmodgames.futtoboru.data.Match> played = new ArrayList<>();
        if (own != null && own.getPlayedMatches() != null) {
            for (com.rndmodgames.futtoboru.data.Match m : own.getPlayedMatches()) {
                if (m.getMatchDateTime() != null && (tourStart == null || !m.getMatchDateTime().isBefore(tourStart))) {
                    played.add(m);
                }
            }
        }
        played.sort(java.util.Comparator.comparing(com.rndmodgames.futtoboru.data.Match::getMatchDateTime));
        r.append("matches played: ").append(played.size()).append(nl);
        for (com.rndmodgames.futtoboru.data.Match m : played) {
            Integer type = m.getMatchType();
            String kind = type == null ? "?" : type == com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH ? "league"
                    : type == com.rndmodgames.futtoboru.data.Match.CUP_MATCH ? "cup"
                    : type == com.rndmodgames.futtoboru.data.Match.FRIENDLY_MATCH ? "friendly" : "type " + type;
            r.append("  ").append(m.getMatchDateTime().toLocalDate()).append(' ').append(kind).append("  ")
                    .append(clubName(m.getHomeClubId())).append(' ').append(m.getHomeGoals()).append('-')
                    .append(m.getAwayGoals()).append(' ').append(clubName(m.getAwayClubId())).append(nl);
        }
        r.append(nl);

        for (com.rndmodgames.futtoboru.data.Competition c : g.getAllLeagues()) {
            if (c.getEditions() == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : c.getEditions()) {
                if (e.getFinalStandings() == null || e.getFinalStandings().isEmpty() || e.getStartDate() == null
                        || (tourStart != null && e.getStartDate().toLocalDate().isBefore(tourStart.toLocalDate().minusDays(1)))
                        || own == null || e.getParticipantClubsIds() == null || !e.getParticipantClubsIds().contains(own.getId())) {
                    continue;
                }
                r.append("final table ").append(e.getName()).append(nl);
                for (com.rndmodgames.futtoboru.data.LeagueStandingRow row : e.getFinalStandings()) {
                    r.append(String.format("  %2s %-36s P%-3s W%-3s D%-3s L%-3s %3s-%-3s %3s pts", row.getPosition(),
                            clubName(row.getClubId()), row.getPlayed(), row.getWon(), row.getDrawn(), row.getLost(),
                            row.getGoalsFor(), row.getGoalsAgainst(), row.getPoints())).append(nl);
                }
                if (e.getChampionsId() != null) {
                    r.append("  champions: ").append(clubName(e.getChampionsId())).append(nl);
                }
            }
        }
        com.rndmodgames.futtoboru.data.League league = playerLeague();
        if (league != null) {
            r.append("table now ").append(league.getName()).append(nl);
            for (com.rndmodgames.futtoboru.tables.competitions.LeagueTableData.Row row
                    : com.rndmodgames.futtoboru.tables.competitions.LeagueTableData.rows(league, own)) {
                r.append(String.format("  %2d %-36s P%-3d W%-3d D%-3d L%-3d %3d-%-3d %3d pts%s", row.position(),
                        row.club().getName(), row.played(), row.won(), row.drawn(), row.lost(), row.goalsFor(),
                        row.goalsAgainst(), row.points(), row.own() ? "  <" : "")).append(nl);
            }
        }
        r.append(nl);
        if (own != null) {
            r.append("balance: ").append(own.getClubBalance() != null
                    ? com.rndmodgames.localization.GameFormat.money(own.getClubBalance()) + " (" + own.getClubBalance() + ")"
                    : "-").append(nl);
        }

        java.util.Map<String, Integer> seen = new java.util.HashMap<>();
        if (g.getAllMessages() != null) {
            for (com.rndmodgames.futtoboru.data.Message m : g.getAllMessages()) {
                if (m != null && (tourStart == null || m.getMessageTime() == null || !m.getMessageTime().isBefore(tourStart))) {
                    SeasonTourPlan.count(seen, m.getMessageType());
                }
            }
        }
        r.append("letters seen by type: ").append(SeasonTourPlan.counts(seen)).append(nl);
        r.append("letters answered by type: ").append(SeasonTourPlan.counts(lettersAnswered)).append(nl);
        for (String line : answerLines) {
            r.append("  ").append(line).append(nl);
        }
        r.append(nl).append("problems (exceptions, Log.error): ").append(problems.size()).append(nl);
        for (String p : problems) {
            r.append("  ").append(p).append(nl);
        }
        File file = new File(plan.reportDir, "season-tour.txt");
        file.getParentFile().mkdirs();
        try {
            Files.write(file.toPath(), r.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            problems.add(route + "could not write " + file + ": " + e);
        }
        System.out.println(r);
        System.out.println("[playthrough] " + route + "report " + file.getAbsolutePath());
    }

    private String clubName(Long id) {
        com.rndmodgames.futtoboru.data.Club c = id == null ? null : game().getClubById(id);
        return c == null ? "#" + id : c.getName();
    }

    /** puts the steps {@code builder} adds right after the running step (a stretch of days decides what comes next) */
    private void insertNext(Runnable builder) {
        int from = steps.size();
        builder.run();
        List<Step> added = new ArrayList<>(steps.subList(from, steps.size()));
        steps.subList(from, steps.size()).clear();
        steps.addAll(stepIndex + 1, added);
    }

    /** clicks every left menu button of the job-seeker ({@code false}) or club ({@code true}) menu */
    private void openEveryMenuEntry(boolean manager) {
        act("menu " + (manager ? "club" : "job seeker"), () -> {
            for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(manager)) {
                expect(findButton(entry.labelKey()) != null, "no menu button " + entry.labelKey());
            }
        });
        for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(manager)) {
            click(entry.labelKey());
            expectScreen(entry.screen());
        }
    }

    /**
     * Every button on the Home dashboard cards, pressed first thing in a new game (the producer's crash, 2026-11-28:
     * a new game, then the first card button on Home). Each one must open its screen; then back to Home.
     */
    private void openHomeCards() {
        click("home");
        expectScreen(GameScreenId.HOME);
        act("home cards", () -> expect(!homeCardButtons().isEmpty(), "the Home dashboard has no buttons on " + screenName()));
        // the buttons are looked up when each step runs (steps run later, on the game's thread)
        for (int i = 0; i < MAX_HOME_CARDS; i++) {
            final int index = i;
            final boolean[] pressed = { false };
            step("home card " + (i + 1), () -> {
                java.util.List<TextButton> now = homeCardButtons();
                if (index >= now.size()) {
                    return true; // fewer cards: nothing to press
                }
                lastHomeCard = now.get(index).getText().toString();
                pressed[0] = true;
                return pressButton(now.get(index));
            });
            settle();
            act("home card " + (i + 1) + " opened", () -> expect(!pressed[0] || current() != GameScreenId.HOME,
                    "the Home card \"" + lastHomeCard + "\" did not open its screen"));
            click("home");
            expectScreen(GameScreenId.HOME);
        }
    }

    private static final int MAX_HOME_CARDS = 8;
    private String lastHomeCard = "";

    private java.util.List<TextButton> homeCardButtons() {
        java.util.List<TextButton> buttons = new java.util.ArrayList<>();
        collectButtons(findActor(stage().getRoot(), com.rndmodgames.futtoboru.tables.main.HomeScreenTable.class), buttons);
        return buttons;
    }

    private static Actor findActor(Actor actor, Class<?> type) {
        if (type.isInstance(actor)) {
            return actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                Actor found = findActor(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void collectButtons(Actor actor, java.util.List<TextButton> into) {
        if (actor == null || !actor.isVisible()) {
            return;
        }
        if (actor instanceof TextButton) {
            into.add((TextButton) actor);
            return;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collectButtons(child, into);
            }
        }
    }

    /** the club's drill-down pages (reached from inside the screens) */
    private void openDrillDowns() {
        drill(GameScreenId.MAIN_SQUAD, GameScreenId.PLAYER_DETAIL, () -> {
            menu().setSelectedPlayer(game().getCurrentClub().getPlayers().get(0));
            return true;
        });
        drill(GameScreenId.MAIN_SQUAD, GameScreenId.RETAINED_LIST, () -> true);
        act("team sheet", () -> {
            menu().openMenuEntry(GameScreenId.MAIN_SQUAD);
            menu().openTeamSheet();
        });
        settle();
        // leagues and cups exist from their draws on (the first match day can be an April friendly)
        drill(GameScreenId.COMPETITIONS, GameScreenId.LEAGUE_DETAIL, () -> {
            if (game().getMainAuthority().getLeagues().isEmpty()) {
                return false;
            }
            menu().setSelectedLeague(game().getMainAuthority().getLeagues().get(0));
            return true;
        });
        drill(GameScreenId.COMPETITIONS, GameScreenId.CUP_DETAIL, this::selectFirstCup);
        drill(GameScreenId.COMPETITIONS, GameScreenId.CUP_PLAYOFFS, this::selectFirstCup);
        click("home");
    }

    /** opens {@code page} from its menu entry; {@code select} picks what it shows (false: nothing yet, skipped) */
    private void drill(GameScreenId entry, GameScreenId page, BooleanSupplier select) {
        act("drill-down " + page, () -> {
            menu().openMenuEntry(entry);
            if (!select.getAsBoolean()) {
                System.out.println("[playthrough] " + route + page + " skipped: nothing to show yet");
                return;
            }
            menu().setActiveMainScreen(page);
            expect(current() == page, page + " shows " + current());
        });
        settle();
    }

    private boolean selectFirstCup() {
        if (game().getAllCups().isEmpty()) {
            return false;
        }
        menu().setSelectedCup(game().getAllCups().get(0));
        return true;
    }

    /** Job Board: Apply on up to {@code max} manager posts (the info dialog closed after each) */
    private void applyForManagerJobs(int max) {
        int[] applied = {0};
        step("apply for manager jobs", () -> {
            if (UiDialogs.isOpen()) {
                pressEscape();
                cooldown = SETTLE;
                return false;
            }
            String manager = getSession().database().getProfessionByDataId(Profession.MANAGER).getName();
            TextButton apply = applyButtonFor(manager);
            if (apply == null || applied[0] >= max) {
                expect(applied[0] > 0, "no manager job to apply for on the Job Board");
                return true;
            }
            pressButton(apply);
            applied[0]++;
            cooldown = SETTLE;
            return false;
        }, STEP_FRAMES * 3);
    }

    /** the Apply button on a Job Board row whose position reads {@code position} */
    private TextButton applyButtonFor(String position) {
        List<TextButton> buttons = new ArrayList<>();
        collect(stage().getRoot(), TextButton.class, buttons);
        String apply = LanguageModLoader.getValue("jobs_apply");
        for (TextButton button : buttons) {
            if (!apply.equals(button.getText().toString()) || !(button.getParent() instanceof com.badlogic.gdx.scenes.scene2d.ui.Table)) {
                continue;
            }
            com.badlogic.gdx.utils.SnapshotArray<Actor> row = button.getParent().getChildren();
            int at = row.indexOf(button, true);
            if (at >= 4 && row.get(at - 4) instanceof Label
                    && position.equals(((Label) row.get(at - 4)).getText().toString())) {
                return button;
            }
        }
        return null;
    }

    /** Options, Settings, the Gameplay tab, Match engine, Apply, Back to the game (U-20d) */
    private void chooseEngine(String engine) {
        act("options settings", () -> selectInBox(String.class, LanguageModLoader.getValue("settings")::equals));
        waitFor("settings screen", () -> getScreen() instanceof SettingsScreen);
        settle();
        click("settings_tab_gameplay");
        // the segment of the engine (pressing the one already checked changes nothing; Apply is then off), Apply
        click(MatchEngine.ECS.equals(engine) ? "match_engine_new" : "match_engine_classic");
        click("settings_apply");
        act("match engine " + engine, () -> expect(engine.equals(MatchEngines.selectedId()),
                "the match engine is " + MatchEngines.selectedId() + ", wanted " + engine));
        click("back");
        waitFor("back in game", () -> getScreen() instanceof MainGameScreen);
        settle();
    }

    /**
     * Plays on as the player does until {@code reached}: Continue in the top bar, the draw button and the draw
     * screen (Draw all, Continue), a match of the player's club through Match preview and Match result, dialogs
     * closed with Esc.
     */
    private void advanceUntil(String goal, BooleanSupplier reached, int maxDays) {
        java.time.LocalDateTime[] from = {null};
        step("play until " + goal, () -> {
            if (reached.getAsBoolean()) {
                return true;
            }
            if (from[0] == null) {
                from[0] = game().getGameDate();
            }
            if (java.time.Duration.between(from[0], game().getGameDate()).toDays() > maxDays) {
                problems.add(route + "not reached in " + maxDays + " days: " + goal + " (" + game().getGameDate() + ")");
                abort();
                return false;
            }
            playOneAction();
            return false;
        }, maxDays * 600);
    }

    /**
     * Q-02: the manager's way to the first match: "Continue to next event" in the top bar, once for each stop. It must
     * stop on the draw message (draw done on the draw screens), go on, and stop ON the match day before it is played.
     */
    private void continueToEvent() {
        java.time.LocalDateTime[] from = {null};
        int[] clicks = {0};
        int[] drawStops = {0};
        step("continue to the first match day", () -> {
            if (from[0] == null) {
                from[0] = game().getGameDate();
            }
            if (visible(topButton("matchPreviewButton"))) {
                long days = java.time.Duration.between(from[0], game().getGameDate()).toDays();
                expect(drawStops[0] >= 1, "Continue to next event never stopped on a draw message");
                expect(days > clicks[0] * 3L, "Continue to next event moved " + days + " days in " + clicks[0] + " clicks");
                return true;
            }
            if (java.time.Duration.between(from[0], game().getGameDate()).toDays() > 200 || clicks[0] > 40) {
                problems.add(route + "the first match day not reached by Continue to next event (" + game().getGameDate() + ")");
                abort();
                return false;
            }
            if (UiDialogs.isOpen()) {
                playOneClick();
                return false;
            }
            if (topMenu().isBusy()) {
                idleFrames = 0;
                return false;
            }
            GameScreenId screen = current();
            boolean drawScreen = screen == GameScreenId.LEAGUE_DRAW || screen == GameScreenId.CUP_DRAW;
            if (drawScreen || visible(topButton("drawButton"))) {
                if (visible(topButton("drawButton"))) {
                    drawStops[0]++;
                }
                playOneClick();
                return false;
            }
            Button more = topButton("continueToEventButton");
            if (visible(more) && !more.isDisabled()) {
                clicks[0]++;
                pressButton(more);
                cooldown = 10;
            }
            return false;
        }, 12000);
    }

    private void advanceDays(int count) {
        int[] days = {0};
        step("play " + count + " days", () -> {
            if (days[0] >= count) {
                return true;
            }
            if (playOneAction()) {
                days[0]++;
            }
            return false;
        }, count * 600);
    }

    private int idleFrames;
    private int clicksWithoutDay;
    private String lastClick = "-";

    /** one look at the screen and one click if something is to be done; true when that was Continue (a day) */
    private boolean playOneAction() {
        if (++idleFrames > 900) {
            problems.add(route + "nothing to click for 15 s on " + screenName() + " (" + game().getGameDate()
                    + "; dialog " + UiDialogs.isOpen() + ", processing " + topMenu().isBusy()
                    + ", top bar: continue " + visible(topButton("continueGameButton")) + " draw "
                    + visible(topButton("drawButton")) + " preview " + visible(topButton("matchPreviewButton"))
                    + " result " + visible(topButton("matchResultButton")) + ", next action "
                    + getGameEngine().getNextGameAction() + ")");
            abort();
            return false;
        }
        boolean day = playOneClick();
        if (day) {
            clicksWithoutDay = 0;
        } else if (idleFrames == 0 && ++clicksWithoutDay > 40) {
            problems.add(route + "40 clicks without a day going by on " + screenName() + " (" + game().getGameDate()
                    + ", last click " + lastClick + ", next action " + getGameEngine().getNextGameAction() + ")");
            abort();
        }
        return day;
    }

    private boolean playOneClick() {
        if (getScreen() instanceof MainGameScreen && watchView() != null) {
            return false;
        }
        if (UiDialogs.isOpen()) {
            pressEscape();
            cooldown = SETTLE;
            return false;
        }
        if (topMenu().isBusy()) {
            return false;
        }
        GameScreenId screen = current();
        if (screen == GameScreenId.LEAGUE_DRAW || screen == GameScreenId.CUP_DRAW) {
            TextButton drawAll = findContentButton("draw_all");
            TextButton next = drawAll != null ? drawAll : findContentButton("continue_game");
            if (next == null) {
                next = findContentButton("draw_generate");
            }
            if (next == null) {
                problems.add(route + "the draw screen " + screen + " has no Draw all / Continue");
                abort();
                return false;
            }
            pressButton(next);
            cooldown = 10;
            return false;
        }
        if (visible(topButton("drawButton"))) {
            pressButton(topButton("drawButton"));
            cooldown = 10;
            return false;
        }
        if (visible(topButton("matchPreviewButton"))) {
            pressButton(topButton("matchPreviewButton"));
            cooldown = 10;
            return false;
        }
        if (visible(topButton("matchResultButton"))) {
            pressButton(topButton("matchResultButton"));
            cooldown = 10;
            return false;
        }
        Button cont = topButton("continueGameButton");
        if (visible(cont) && !cont.isDisabled()) {
            pressButton(cont);
            cooldown = 3;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ step helpers

    private void step(String name, BooleanSupplier action) {
        step(name, action, STEP_FRAMES);
    }

    private void step(String name, BooleanSupplier action, int maxFrames) {
        steps.add(new Step(name, action, maxFrames));
    }

    private void act(String name, Runnable action) {
        step(name, () -> {
            action.run();
            return true;
        });
    }

    private void waitFor(String name, BooleanSupplier condition) {
        waitFor(name, condition, STEP_FRAMES * 2);
    }

    private void waitFor(String name, BooleanSupplier condition, int maxFrames) {
        step("wait " + name, condition, maxFrames);
    }

    /**
     * E-21j: plays the watched match fast until a goal has made its replay, lets the automatic one run, presses
     * Replay once and lets it end (a match without a goal in the time given just goes on).
     */
    private void watchGoalReplay() {
        act("fast forward", () -> ((MatchWatchView) watchView()).setSpeed(16));
        int[] left = {2400};
        boolean[] pressed = {false};
        step("a goal replay", () -> {
            MatchWatchView w = (MatchWatchView) watchView();
            if (w == null || w.finished() || --left[0] <= 0) {
                return true;
            }
            TextButton replay = findButton("watch_replay");
            if (replay != null && !replay.isDisabled() && !w.replaying()) {
                pressButton(replay);
                pressed[0] = true;
                return true;
            }
            return false;
        }, 2500);
        step("the replay ends", () -> {
            MatchWatchView w = (MatchWatchView) watchView();
            return !pressed[0] || w == null || !w.replaying();
        }, 3000);
        act("normal speed", () -> ((MatchWatchView) watchView()).setSpeed(1));
        act("replay result", () -> System.out.println("[playthrough] goal replay " + (pressed[0] ? "pressed" : "not offered (no goal)")));
    }

    private void settle() {
        int[] left = {SETTLE};
        step("settle", () -> --left[0] <= 0);
    }

    /** clicks the button labelled {@code key} (fails the run if there is none), then lets the screen settle */
    private void click(String key) {
        step("click " + key, () -> {
            TextButton button = findButton(key);
            if (button == null) {
                problems.add(route + "no button \"" + LanguageModLoader.getValue(key) + "\" on " + screenName());
                abort();
                return false;
            }
            pressButton(button);
            return true;
        });
        settle();
    }

    private void closeDialog() {
        step("close dialog", () -> {
            if (UiDialogs.isOpen()) {
                pressEscape();
            }
            return true;
        });
        settle();
    }

    private void expectScreen(GameScreenId screen) {
        act("on " + screen, () -> expect(current() == screen, "wanted " + screen + ", the game shows " + current()));
    }

    private void expect(boolean ok, String problem) {
        if (!ok) {
            problems.add(route + problem);
        }
    }

    private String currentStepName() {
        return stepIndex < steps.size() ? steps.get(stepIndex).name : "-";
    }

    private String screenName() {
        Screen screen = getScreen();
        String name = screen == null ? "none" : screen.getClass().getSimpleName();
        return screen instanceof MainGameScreen ? name + "/" + current() : name;
    }

    // ------------------------------------------------------------------------------------------------ game access

    private SaveGame game() {
        return getSession().getGame();
    }

    private MainMenuManager menu() {
        return getGameEngine().getMainMenuManager();
    }

    private MainGameMenuTable topMenu() {
        return menu().getTopMenu();
    }

    private GameScreenId current() {
        return getSession().navigation().current();
    }

    private Object watchView() {
        return getScreen() instanceof MainGameScreen ? field(getScreen(), "watch") : null;
    }

    private Button topButton(String name) {
        return (Button) field(topMenu(), name);
    }

    private static boolean visible(Actor actor) {
        if (actor == null || actor.getStage() == null) {
            return false;
        }
        for (Actor a = actor; a != null; a = a.getParent()) {
            if (!a.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /** U-20f: the background chip of a profession (its name from the bundles) */
    private void selectProfession(String dataId) {
        pressNamed("profession:" + dataId);
    }

    /** U-20f: main menu New career, then Next through Season, Manager (the newest saved) and World */
    private void newCareerToYourStart() {
        click("menu_new_career"); // U-20b: the main menu button
        waitFor("new career screen", () -> getScreen() instanceof NewCareerScreen);
        for (int step = 1; step <= 3; step++) {
            click("next");
            waitForStep(step);
        }
    }

    private void waitForStep(int step) {
        waitFor("new career step " + (step + 1), () -> getScreen() instanceof NewCareerScreen
                && ((NewCareerScreen) getScreen()).step() == step && stage().getRoot().findActor("step-" + step) != null);
    }

    /** the starting club cards on the screen */
    private int clubCards() {
        List<Actor> all = new ArrayList<>();
        collect(stage().getRoot(), Actor.class, all);
        int cards = 0;
        for (Actor a : all) {
            if (a.getName() != null && a.getName().startsWith("club:")) {
                cards++;
            }
        }
        return cards;
    }

    /** presses the actor named {@code name} (a card or chip of the New career screen) */
    private void pressNamed(String name) {
        step("press " + name, () -> {
            Actor actor = stage().getRoot().findActor(name);
            if (actor == null) {
                problems.add(route + "no \"" + name + "\" on " + screenName());
                abort();
                return false;
            }
            pressButton(actor);
            return true;
        });
        settle();
    }

    // ------------------------------------------------------------------------------------------------ UI input

    /** the stage taking the input: the match viewer's while it is on, else the screen's */
    private Stage stage() {
        Object watch = watchView();
        if (watch != null) {
            return (Stage) field(watch, "stage");
        }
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

    /** a click as the mouse does it: down and up on the button's centre (straight to the button when covered) */
    private boolean pressButton(Actor button) {
        if (button == null) {
            throw new IllegalStateException("no button to press on " + screenName());
        }
        idleFrames = 0;
        lastClick = button instanceof TextButton ? ((TextButton) button).getText().toString() : String.valueOf(button);
        Stage stage = button.getStage() != null ? button.getStage() : stage();
        Vector2 at = button.localToStageCoordinates(new Vector2(button.getWidth() / 2f, button.getHeight() / 2f));
        Actor hit = stage.hit(at.x, at.y, true);
        if (hit != null && hit.isDescendantOf(button)) {
            Vector2 screen = stage.stageToScreenCoordinates(new Vector2(at));
            // as a real mouse: it moves onto the button first (hover, enter events, tooltips), then presses
            stage.mouseMoved((int) screen.x - 3, (int) screen.y);
            stage.mouseMoved((int) screen.x, (int) screen.y);
            stage.touchDown((int) screen.x, (int) screen.y, 0, 0);
            stage.touchUp((int) screen.x, (int) screen.y, 0, 0);
        } else {
            // scrolled out of view or under another actor: the same events, sent to the button
            fire(button, InputEvent.Type.touchDown, at);
            fire(button, InputEvent.Type.touchUp, at);
        }
        return true;
    }

    private static void fire(Actor target, InputEvent.Type type, Vector2 stageAt) {
        InputEvent event = new InputEvent();
        event.setType(type);
        event.setStage(target.getStage());
        event.setStageX(stageAt.x);
        event.setStageY(stageAt.y);
        event.setPointer(0);
        event.setButton(0);
        target.fire(event);
    }

    private void pressEscape() {
        Gdx.input.getInputProcessor().keyDown(Keys.ESCAPE);
        Gdx.input.getInputProcessor().keyUp(Keys.ESCAPE);
    }

    /** focuses the field and types {@code text} key by key */
    private void type(VisTextField field, String text) {
        Stage stage = field.getStage();
        field.setText("");
        stage.setKeyboardFocus(field);
        for (char c : text.toCharArray()) {
            stage.keyTyped(c);
        }
    }

    /** picks the first item matching in the first select box holding items of {@code type} */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void selectInBox(Class<?> type, Predicate<Object> item) {
        List<SelectBox> boxes = new ArrayList<>();
        collect(stage().getRoot(), SelectBox.class, boxes);
        for (SelectBox box : boxes) {
            for (Object o : box.getItems()) {
                if (type.isInstance(o) && item.test(o)) {
                    box.setSelected(o);
                    return;
                }
            }
        }
        throw new IllegalStateException("no select box item of " + type.getSimpleName() + " to pick on " + screenName());
    }

    /** the last visible button labelled {@code key} (dialogs are added last, so they win) */
    private TextButton findButton(String key) {
        return findButton(stage().getRoot(), LanguageModLoader.getValue(key), null, null);
    }

    /** as {@link #findButton(String)} but not in the top bar (the draw screens have their own Continue) */
    private TextButton findContentButton(String key) {
        return findButton(stage().getRoot(), LanguageModLoader.getValue(key), null, topMenu());
    }

    private static TextButton findButton(Actor actor, String text, TextButton found, Actor skip) {
        if (!actor.isVisible() || actor == skip) {
            return found;
        }
        if (actor instanceof TextButton && text.equals(((TextButton) actor).getText().toString())) {
            found = (TextButton) actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                found = findButton(child, text, found, skip);
            }
        }
        return found;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> into) {
        if (!actor.isVisible()) {
            return;
        }
        if (type.isInstance(actor)) {
            into.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, into);
            }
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
}
