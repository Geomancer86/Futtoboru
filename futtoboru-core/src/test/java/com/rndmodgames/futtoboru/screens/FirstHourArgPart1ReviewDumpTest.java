package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.result.MatchResultScreenTable;
import com.rndmodgames.futtoboru.tables.squad.SquadScreenTable;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FH-LITE-ARG (FUT-07 card 28): the Argentine twin of the English first hour, headless through the REAL widgets: main menu,
 * New Career (Argentina 1967, Racing Club), the start step's route line, the desk, the letters, the Squad and Team sheet,
 * Continue to the match hub of the opening Metropolitano day, Play match (default mode, skipped to full time), the report,
 * back to the desk and Continue one day. Every screen is also checked for pounds, English-only period words and raw ids,
 * and money must read in pesos (m$n). Written to target/first-hour-arg/part1.txt; each finding is a D31 bug.
 */
@ReviewDump
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FirstHourArgPart1ReviewDumpTest {

    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static final List<String> errors = new ArrayList<>();
    private static final Log.ErrorListener listener = (category, tag, message, error) -> {
        synchronized (errors) {
            errors.add(category + " " + (tag == null ? "" : tag + " ") + message + (error == null ? "" : " (" + error + ")"));
        }
    };

    private static Futtoboru app;
    private static Graphics previousGraphics;
    private static GL20 previousGl;
    private static boolean loadedVisUi;

    private final List<String[]> rows = new ArrayList<>();
    private final List<String> findings = new ArrayList<>();
    private int clicks;
    private long stepStart;
    private String step;

    @BeforeAll
    static void setUp() throws Exception {
        ScreenSweepTest.loadBundle();
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(1965L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(app, config);
        BaseTest.awaitHeadlessCreate();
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
        graphics.set(1280, 720);
        Path old = Path.of("target", "first-hour-arg", "game-folder"); // a clean folder: no profile, no save
        if (Files.exists(old)) {
            try (var walk = Files.walk(old)) {
                walk.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
            }
        }
        Path folder = Files.createDirectories(Path.of("target", "first-hour-arg", "game-folder"));
        SaveLoadSystem.setGameFolder(folder.toFile()); // no save: the menu offers "Start a career"
        Log.addErrorListener(listener);
    }

    @AfterAll
    static void tearDown() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    @Order(1)
    void firstHourPartOne() throws Exception {
        try {
            run();
            if (findings.isEmpty()) {
                runPartTwo();
            }
        } finally {
            write("part1.txt");
        }
        assertTrue(findings.isEmpty(), findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
    }

    // ------------------------------------------------------------------ the script

    private void run() throws Exception {
        // 1. main menu
        begin("1 main menu");
        onGdx(() -> {
            app.setScreen(new MenuScreen(app));
            return null;
        });
        settle();
        Button start = named("menu-start-career");
        expectButton(start, "Start a career on the menu");
        screenNotBlank("main menu");
        click(start);
        waitFor("New Career screen", 120, () -> app.getScreen() instanceof NewCareerScreen && !app.isScreenHeld());
        end();

        // 2. season step
        NewCareerScreen career = (NewCareerScreen) app.getScreen();
        begin("2 season step: Argentina 1967");
        settle();
        waitFor("step 0", 20, () -> find("step-0") != null);
        screenNotBlank("season step");
        Actor row = find("season:1967");
        if (row == null) {
            finding("the season step has no 1967 row");
            return;
        }
        click((Button) row);
        waitFor("1967 world built", 600, () -> !app.isScreenHeld() && career.choices().season() != null
                && "1967".equals(career.choices().season().getDataId()));
        settle();
        if (!"argentina".equals(career.choices().startingCountry().getDataId())) {
            finding("1967 does not start in Argentina: " + career.choices().startingCountry().getDataId());
        }
        clickNext("Next to the manager");
        waitFor("step 1", 30, () -> find("step-1") != null);
        end();

        // 3. manager step
        begin("3 manager step");
        settle();
        screenNotBlank("manager step");
        List<VisTextField> fields = new ArrayList<>();
        onGdx(() -> {
            collect(career.stage().getRoot(), VisTextField.class, fields);
            return null;
        });
        if (fields.size() < 2) {
            finding("the manager form has " + fields.size() + " text fields, wanted a first and a last name");
            return;
        }
        onGdx(() -> {
            fields.get(0).setText("Test");
            fields.get(1).setText("Manager");
            return null;
        });
        clickNext("Next to the world");
        waitFor("step 2 (a manager form with a mistake stays on step 1)", 30, () -> find("step-2") != null);
        end();

        // 4. world step
        begin("4 world step");
        settle();
        screenNotBlank("world step");
        clickNext("Next to the start");
        waitFor("step 3", 30, () -> find("step-3") != null);
        end();

        // 5. start step, Racing Club, the route line, start the career
        begin("5 start step: Racing Club, Start the career");
        settle();
        screenNotBlank("start step");
        Actor racing = onGdx(() -> {
            List<Button> cards = new ArrayList<>();
            collect(career.stage().getRoot(), Button.class, cards);
            for (Button c : cards) {
                if (c.getName() != null && c.getName().startsWith("club:") && c.getName().endsWith("racing-club-avellaneda")) {
                    return c;
                }
            }
            return null;
        });
        if (racing == null) {
            finding("the start step has no Racing Club card");
            return;
        }
        click((Button) racing);
        settle();
        Actor route = find("start-route-line");
        if (route == null || textOf(route).isBlank()) {
            note("no route line for Racing Club (a Primera club: the line is for clubs outside the first league)");
        } else {
            note("route line: " + textOf(route));
            rawIds("the route line", textOf(route));
        }
        checkWords("start step", screenText());
        TextButton go = buttonWithText(LanguageModLoader.getValue("uxp21_start_career"));
        expectButton(go, "Start the career");
        click(go);
        waitFor("the game screen", 900, () -> app.getScreen() instanceof MainGameScreen && !app.isScreenHeld());
        careerStarted = true;
        end();

        // 6. the desk: home and its first thing to do
        MainGameScreen screen = (MainGameScreen) app.getScreen();
        SaveGame game = app.getSession().getGame();
        begin("6 home desk");
        settle();
        screenNotBlank("home");
        if (!game.getCurrentClub().getDataId().endsWith("racing-club-avellaneda")) {
            finding("the career is not Racing Club: " + game.getCurrentClub().getDataId());
        }
        expectPrimary(screen);
        end();

        // 7. the letters, the first reply on each
        begin("7 letters on the desk");
        answerLetters(screen, game);
        end();

        // 8. squad and team sheet
        begin("8 squad and team sheet");
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.MAIN_SQUAD);
            return null;
        });
        settle();
        screenNotBlank("squad");
        nameTheEleven(screen);
        end();

        // 9. day by day to the first League match hub
        begin("9 continue to the first match");
        note("career opens on " + game.getGameDate() + ", Racing matches played " + playedCount(game));
        for (var pm : game.getCurrentClub().getPlayedMatches()) {
            note("  played: " + pm.getMatchDateTime() + " " + pm.getCompetitionId() + " " + pm.getHomeClubId() + " "
                    + pm.getHomeGoals() + "-" + pm.getAwayGoals() + " " + pm.getAwayClubId() + " friendly="
                    + com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.isFriendly(pm));
        }
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.HOME);
            return null;
        });
        settle();
        boolean hub = false;
        for (int day = 0; day < 60 && !hub; day++) {
            hub = onGdx(() -> app.getSession().navigation().current() == GameScreenId.MATCH_PREVIEW);
            if (hub) {
                break;
            }
            Button go2 = named("uxp09.primary");
            if (go2 == null) {
                finding("day " + day + ": the desk has no primary button (not on Home: "
                        + onGdx(() -> app.getSession().navigation().current()) + ")");
                break;
            }
            String label = go2.getChildren().size > 0 ? textOf(go2) : "";
            String whyText = textOf(find("uxp09.why"));
            if (whyText.isBlank()) {
                finding("day " + day + ": the desk's primary button \"" + label + "\" has no why line");
            }
            if (label.equals(LanguageModLoader.getValue("fhlite_go_match"))) {
                click(go2); // match morning: the desk opens the hub, it does not play the match unseen
                settle();
                note("day " + day + ": \"" + label + "\" on " + game.getGameDate() + " opened "
                        + app.getSession().navigation().current());
                break;
            }
            if (!label.startsWith(LanguageModLoader.getValue("uxp09_go_continue").replace("{0}", ""))) {
                note("day " + day + ": desk asks \"" + label + "\" (" + whyText + ")");
                if (label.startsWith(LanguageModLoader.getValue("uxp09_go_letter").replace("{0}", ""))) {
                    int before = findings.size();
                    answerLetters(screen, game);
                    if (findings.size() > before) {
                        break; // a letter this script cannot answer: reported once, the walk stops
                    }
                } else if (label.equals(LanguageModLoader.getValue("uxp09_go_sheet"))) {
                    click(go2); // the desk's own button opens the Squad
                    settle();
                    nameTheEleven(screen);
                } else {
                    finding("day " + day + ": the desk asks something this script does not answer: \"" + label + "\"");
                    break;
                }
                onGdx(() -> {
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    return null;
                });
                settle();
                continue;
            }
            java.time.LocalDateTime before = game.getGameDate();
            int playedBefore = playedCount(game);
            click(go2);
            waitFor("the day to pass", 400, () -> !game.getGameDate().equals(before)
                    || app.getSession().navigation().current() == GameScreenId.MATCH_PREVIEW);
            settle();
            note("day " + day + ": \"" + label + "\" " + before + " -> " + game.getGameDate() + ", screen "
                    + app.getSession().navigation().current() + ", Racing matches played " + playedBefore + " -> "
                    + playedCount(game));
            if (app.getSession().navigation().current() != GameScreenId.MATCH_PREVIEW) {
                onGdx(() -> {
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    return null;
                });
                settle();
            }
        }
        end();

        begin("10 the match hub before kick-off");
        settle();
        if (!onGdx(() -> app.getSession().navigation().current() == GameScreenId.MATCH_PREVIEW)) {
            finding("the first League match hub was not reached in 60 days; on "
                    + onGdx(() -> app.getSession().navigation().current()) + " on " + game.getGameDate());
        } else {
            screenNotBlank("match hub");
            Button play = named(MatchPreviewScreenTable.FOLLOW_NAME + "RESULT");
            expectButton(play, "Play match on the hub");
            for (var s : com.rndmodgames.futtoboru.tables.match.preview.MatchHub.Step.values()) {
                if (find(MatchPreviewScreenTable.HUB_STEP_NAME + s.name()) == null) {
                    finding("the hub has no step " + s);
                }
            }
            note("hub reached on " + game.getGameDate().toLocalDate());
        }
        end();
        synchronized (errors) {
            for (String e : errors) {
                finding("error logged: " + e);
            }
            errors.clear();
        }
    }


    // ------------------------------------------------------------------ part two (FH-LITE-ENG-b)

    /** words that must never reach a player's eye: a literal null, an unfilled {0}, a bundle key or a data id */
    private static final java.util.regex.Pattern RAW = java.util.regex.Pattern.compile(
            "\\bnull\\b|\\{\\d\\}|\\b[a-z][a-z0-9]*(?:_[a-z0-9]+){2,}\\b|\\b(?:club|player|match|comp|msg):[a-z0-9_-]+\\b");

    private boolean pesosSeen;
    private boolean careerStarted;

    /** pounds and England-only period words on an Argentine 1967 screen; notes the first m$n it sees */
    private void checkWords(String what, String text) {
        if (text.contains("m$n")) {
            pesosSeen = true;
        }
        // ARG-PLAY-4's faint "(about £98)" reference line under the sums that matter is a setting, not a pound price
        text = text.replaceAll("\\(about \u00a3[\\d,.]+\\)", "");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "\\u00a3|\\bpounds?\\b|\\bsterling\\b|Premier League|\\bFA Cup\\b|Football League|Division One|\\bshillings?\\b|\\bTwitter\\b|\\bSky Sports\\b").matcher(text);
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        while (m.find()) {
            seen.add(m.group());
        }
        if (!seen.isEmpty()) {
            finding(what + " shows words that are wrong for Argentina 1967: " + seen);
        }
        rawIds(what, text);
    }

    private void rawIds(String what, String text) {
        var m = RAW.matcher(text);
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        while (m.find()) {
            seen.add(m.group());
        }
        if (!seen.isEmpty()) {
            finding(what + " shows raw text: " + seen);
        }
    }

    private String screenText() throws Exception {
        return onGdx(() -> {
            List<Label> labels = new ArrayList<>();
            collect(stage().getRoot(), Label.class, labels);
            StringBuilder sb = new StringBuilder();
            for (Label l : labels) {
                if (visible(l) && !l.getText().toString().isBlank()) {
                    sb.append(l.getText()).append('\n');
                }
            }
            return sb.toString();
        });
    }

    private void runPartTwo() throws Exception {
        if (!(app.getScreen() instanceof MainGameScreen screen) || app.getSession() == null) {
            finding("part two needs part one's career on the game screen");
            return;
        }
        SaveGame game = app.getSession().getGame();
        synchronized (errors) {
            errors.clear();
        }
        begin("11 the hub: Play match");
        if (!onGdx(() -> app.getSession().navigation().current() == GameScreenId.MATCH_PREVIEW)) {
            onGdx(() -> {
                screen.menuManager.openMenuEntry(GameScreenId.MATCH_PREVIEW);
                return null;
            });
            settle();
        }
        screenNotBlank("match hub");
        rawIds("the match hub", screenText());
        int playedBefore = playedCount(game);
        java.time.LocalDate matchDay = game.getGameDate().toLocalDate();
        note("hub on " + matchDay + " (" + matchDay.getDayOfWeek() + ")");
        Button play = null;
        for (var mode : com.rndmodgames.futtoboru.system.GameOptions.FollowMode.values()) {
            Button b = named(MatchPreviewScreenTable.FOLLOW_NAME + mode.name());
            note("hub follow button " + mode + ": " + (b == null ? "absent" : (b.isDisabled() ? "disabled" : "enabled")
                    + " \"" + textOf(b) + "\""));
        }
        // the first of the follow buttons is the primary one: what the hub offers by default
        java.util.List<TextButton> all = new ArrayList<>();
        onGdx(() -> {
            collect(stage().getRoot(), TextButton.class, all);
            return null;
        });
        for (TextButton b : all) {
            if (b.getName() != null && b.getName().startsWith(MatchPreviewScreenTable.FOLLOW_NAME) && visible(b)
                    && !b.isDisabled()) {
                play = b;
                break;
            }
        }
        expectButton(play, "a follow-the-match button on the hub");
        if (play == null) {
            end();
            return;
        }
        note("pressing " + play.getName() + " \"" + textOf(play) + "\"");
        click(play);
        end();

        begin("12 the match: skip to full time");
        long deadline = System.nanoTime() + 300_000_000_000L;
        boolean report = false;
        while (System.nanoTime() < deadline && !report) {
            Thread.sleep(100);
            Actor nextBtn = find(MatchResultScreenTable.NEXT_NAME);
            report = nextBtn != null && onGdx(() -> visible(nextBtn));
            if (!report && app.getScreen() instanceof MainGameScreen) {
                TextButton skip = buttonWithText(LanguageModLoader.getValue("ticker_skip"));
                if (skip != null && !skip.isDisabled()) {
                    click(skip);
                    settle();
                }
                // a stop asking for a word (ground call, interval, substitution): press its first enabled button
                Button word = named(MatchResultScreenTable.INTERVAL_WORD_NAME + "KEEP");
                if (word != null && !word.isDisabled()) {
                    note("interval word pressed: " + describe(word));
                    click(word);
                    settle();
                }
            } else if (!report && !(app.getScreen() instanceof MainGameScreen)) {
                note("a watch screen is up: " + app.getScreen().getClass().getSimpleName());
                finding("the hub opened " + app.getScreen().getClass().getSimpleName()
                        + " (a watched match): this script only skips the ticker");
                return;
            }
        }
        if (!report) {
            finding("no full-time report within 300 s; screen " + onGdx(() -> app.getSession().navigation().current()));
            note("screen text then: " + screenText().replace('\n', '|'));
            return;
        }
        settle();
        end();

        begin("13 the result report");
        screenNotBlank("result report");
        String text = screenText();
        rawIds("the result report", text);
        if (playedCount(game) != playedBefore + 1) {
            finding("Racing's played matches went " + playedBefore + " -> " + playedCount(game));
        }
        if (!java.util.regex.Pattern.compile("\\b\\d+\\s*[-\u2013:]\\s*\\d+\\b").matcher(text).find()
                && find("result-scoreboard") == null) {
            finding("the report shows no score");
        }
        Actor board = find("result-scoreboard");
        note("scoreboard: " + textOf(board).replace('\n', ' '));
        Actor why = find("result-why");
        if (why == null || textOf(why).isBlank()) {
            finding("the report has no why line (result-why)");
        } else {
            note("why: " + textOf(why));
        }
        note("REPORT TEXT: " + text.replace('\n', '|'));
        expectButton(named(MatchResultScreenTable.NEXT_NAME), "Back to the desk on the report");
        click(named(MatchResultScreenTable.NEXT_NAME));
        settle();
        end();

        begin("14 back on the desk");
        screenNotBlank("home after the match");
        rawIds("home after the match", screenText());
        if (app.getSession().navigation().current() != GameScreenId.HOME) {
            finding("Back to the desk led to " + app.getSession().navigation().current());
        }
        expectPrimary(screen);
        // what the player reads after the match: the inbox papers of the day
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.INBOX);
            return null;
        });
        settle();
        screenNotBlank("inbox after the match");
        List<Message> mine = onGdx(() -> new ArrayList<>(game.getAllMessages()));
        for (Message m : mine) {
            if (m.getMessageTime() != null && !m.getMessageTime().toLocalDate().isBefore(matchDay)) {
                String body = m.getPlainTextMessage() == null ? "" : m.getPlainTextMessage();
                note("LETTER " + m.getMessageTime().toLocalDate() + " " + m.getMessageType() + " \"" + m.getTitle() + "\": "
                        + body.replace('\n', ' '));
                rawIds("letter \"" + m.getTitle() + "\"", m.getTitle() + "\n" + body);
            }
        }
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.HOME);
            return null;
        });
        settle();
        end();

        begin("15 Continue to the next day");
        for (int day = 0; day < 8 && game.getGameDate().toLocalDate().equals(matchDay); day++) {
            Button go = named("uxp09.primary");
            if (go == null) {
                finding("day " + day + ": the desk has no primary button (on "
                        + onGdx(() -> app.getSession().navigation().current()) + ")");
                break;
            }
            String label = textOf(go);
            String whyText = textOf(find("uxp09.why"));
            if (whyText.isBlank()) {
                finding("day " + day + ": the primary button \"" + label + "\" has no why line");
            }
            rawIds("the desk on " + game.getGameDate().toLocalDate(), screenText());
            if (label.startsWith(LanguageModLoader.getValue("uxp09_go_letter").replace("{0}", ""))) {
                note("day " + day + ": desk asks \"" + label + "\" (" + whyText + ")");
                int before = findings.size();
                answerLetters(screen, game);
                if (findings.size() > before) {
                    break;
                }
                continue;
            }
            if (label.equals(LanguageModLoader.getValue("uxp09_go_sheet"))) {
                note("day " + day + ": desk asks the team sheet (" + whyText + ")");
                click(go);
                settle();
                nameTheEleven(screen);
                onGdx(() -> {
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    return null;
                });
                settle();
                continue;
            }
            if (!label.startsWith(LanguageModLoader.getValue("uxp09_go_continue").replace("{0}", ""))) {
                finding("day " + day + ": the desk asks something this script does not answer: \"" + label + "\" ("
                        + whyText + ")");
                break;
            }
            java.time.LocalDateTime before = game.getGameDate();
            click(go);
            waitFor("the day to pass", 400, () -> !game.getGameDate().equals(before));
            settle();
            note("day " + day + ": \"" + label + "\" " + before.toLocalDate() + " -> " + game.getGameDate().toLocalDate()
                    + ", screen " + app.getSession().navigation().current() + " (why: " + whyText + ")");
            screenNotBlank("desk on " + game.getGameDate().toLocalDate());
            if (app.getSession().navigation().current() != GameScreenId.HOME) {
                onGdx(() -> {
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    return null;
                });
                settle();
            }
        }
        if (game.getGameDate().toLocalDate().equals(matchDay)) {
            finding("the next day was not reached: stopped on " + game.getGameDate());
        } else {
            note("next day reached: " + game.getGameDate().toLocalDate());
        }
        end();
        begin("16 finances in pesos");
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.FINANCES);
            return null;
        });
        settle();
        screenNotBlank("finances");
        note("FINANCES TEXT: " + screenText().replace('\n', '|'));
        if (!pesosSeen) {
            finding("no screen of the first hour showed money in pesos (m$n)");
        }
        end();

        synchronized (errors) {
            for (String e : errors) {
                finding("error logged: " + e);
            }
            errors.clear();
        }
    }


    /** Squad, Pick the side, the primary "Name the eleven" button, Accept; every step asserted */
    private void nameTheEleven(MainGameScreen screen) throws Exception {
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.MAIN_SQUAD);
            return null;
        });
        settle();
        screenNotBlank("squad");
        Button pick = named(SquadScreenTable.PICK_SIDE);
        expectButton(pick, "Pick the side on the squad screen");
        click(pick);
        settle();
        screenNotBlank("team sheet");
        Actor why = find(TeamSheetEditor.PRIMARY_WHY_NAME);
        if (why == null) {
            finding("team sheet: no why line (" + TeamSheetEditor.PRIMARY_WHY_NAME + ")");
        }
        Button primary = named(TeamSheetEditor.PRIMARY_NAME);
        if (primary == null) {
            // no match fixed yet: the sheet says so in the why line; try the trainer's best eleven button instead
            finding("team sheet: no 'Name the eleven for ...' button, why line reads: " + textOf(why));
        } else {
            expectButton(primary, "Name the eleven");
            click(primary);
            settle();
            Button accept = dialogButton(LanguageModLoader.getValue("team_sheet_accept"));
            if (accept != null) {
                click(accept);
                settle();
            } else {
                note("the trainer's eleven needed no change (no Accept dialog)");
            }
        }
        if (why != null) {
            note("sheet why line after: " + textOf(find(TeamSheetEditor.PRIMARY_WHY_NAME)));
        }
    }

    /** answers the letters the desk asks for, each by the first button of its reply (what "answered" means: ReplyMarks) */
    private void answerLetters(MainGameScreen screen, SaveGame game) throws Exception {
        List<String> stuck = new ArrayList<>();
        for (int round = 0; round < 40; round++) {
            List<Message> due = onGdx(() -> InboxData.toAnswer(game, game.getAllMessages(), game.getGameDate().toLocalDate()));
            due.removeIf(m -> stuck.contains(id(m)));
            if (due.isEmpty()) {
                break;
            }
            Message letter = due.get(0);
            onGdx(() -> {
                screen.menuManager.openMenuEntry(GameScreenId.INBOX);
                screen.menuManager.getInboxScreenTable().selectMessage(letter);
                return null;
            });
            settle();
            screenNotBlank("letter " + id(letter));
            boolean answered = false;
            for (int attempt = 0; attempt < 4 && !answered; attempt++) {
                List<Button> options = onGdx(() -> replyButtons(screen));
                if (options.isEmpty()) {
                    break;
                }
                if (attempt == 0) {
                    note("letter " + id(letter) + " reply buttons: " + describeAll(options));
                }
                click(options.get(Math.min(attempt, options.size() - 1)));
                settle();
                answered = !onGdx(() -> ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));
                if (!answered) {
                    onGdx(() -> {
                        screen.menuManager.getInboxScreenTable().selectMessage(letter);
                        return null;
                    });
                    settle();
                }
            }
            if (!answered) {
                stuck.add(id(letter));
                finding("letter " + id(letter) + " still waits for an answer after its first reply buttons were pressed");
            } else {
                note("answered " + id(letter));
            }
        }
        onGdx(() -> {
            screen.menuManager.openMenuEntry(GameScreenId.HOME);
            return null;
        });
        settle();
    }

    private static int playedCount(SaveGame game) {
        var played = game.getCurrentClub().getPlayedMatches();
        return played == null ? 0 : played.size();
    }

    private static String id(Message m) {
        return m.getMessageType() + ":" + m.getTitle();
    }

    /** the enabled text buttons inside the open letter that are not the inbox's own chrome */
    private List<Button> replyButtons(MainGameScreen screen) {
        List<Button> out = new ArrayList<>();
        Group inbox = screen.menuManager.getInboxScreenTable();
        List<Button> all = new ArrayList<>();
        collect(inbox, Button.class, all);
        for (Button b : all) {
            if (!visible(b) || b.isDisabled() || !(b instanceof TextButton)) {
                continue;
            }
            String name = b.getName();
            if (name != null && (name.startsWith("inbox-") || name.startsWith("letter-"))) {
                continue;
            }
            String text = ((TextButton) b).getText().toString();
            if (text.isBlank() || text.equals(LanguageModLoader.getValue("back"))) {
                continue;
            }
            out.add(b);
        }
        // the named ones (the letter's own: "treat-12:REST") before the unnamed chrome
        out.sort((x, y) -> Boolean.compare(y.getName() != null, x.getName() != null));
        return out;
    }

    private static String describeAll(List<Button> buttons) {
        StringBuilder sb = new StringBuilder();
        for (Button b : buttons) {
            sb.append('[').append(b.getName()).append(" \"").append(textOf(b)).append("\"] ");
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ steps, clicks, timing

    private void begin(String name) {
        step = name;
        clicks = 0;
        stepStart = System.nanoTime();
    }

    private void end() {
        double seconds = (System.nanoTime() - stepStart) / 1e9;
        rows.add(new String[] { step, Integer.toString(clicks), String.format("%.1f", seconds) });
        // FIX-FH-ENG: a "missing bundle key" info line is a finding too (text the player would see as a raw key)
        com.rndmodgames.localization.LanguageModLoader.drainMissingKeys()
                .forEach((k, n) -> finding("missing bundle key: " + k + " (" + n + "x)"));
        synchronized (errors) {
            for (String e : errors) {
                finding("error logged: " + e);
            }
            errors.clear();
        }
    }

    private final List<String> notes = new ArrayList<>();

    private void note(String text) {
        notes.add(step + ": " + text);
    }

    private void finding(String text) {
        findings.add(step + ": " + text);
    }

    private void click(Button button) throws Exception {
        if (button == null) {
            return;
        }
        if (button.isDisabled()) {
            finding("button is disabled: " + describe(button));
            return;
        }
        clicks++;
        onGdx(() -> {
            button.fire(new ChangeEvent());
            return null;
        });
    }

    private void clickNext(String what) throws Exception {
        TextButton next = buttonWithText(LanguageModLoader.getValue("next"));
        expectButton(next, what);
        click(next);
    }

    private void expectButton(Button b, String what) {
        if (b == null) {
            finding("missing button: " + what);
        } else if (b.isDisabled()) {
            finding("button is disabled: " + what);
        } else if (!visible(b)) {
            finding("button is hidden: " + what);
        }
    }

    private void expectPrimary(MainGameScreen screen) {
        Button primary = named("uxp09.primary");
        expectButton(primary, "the desk's primary button");
        if (find("uxp09.why") == null || textOf(find("uxp09.why")).isBlank()) {
            finding("the desk's primary button has no why line");
        }
    }

    private void screenNotBlank(String what) throws Exception {
        int texts = onGdx(() -> {
            List<Label> labels = new ArrayList<>();
            collect(stage().getRoot(), Label.class, labels);
            int n = 0;
            for (Label l : labels) {
                if (visible(l) && l.getText().length() > 0 && !l.getText().toString().isBlank()) {
                    n++;
                }
            }
            return n;
        });
        if (texts < 5) {
            finding(what + " looks blank: " + texts + " visible texts");
        }
        if (careerStarted) {
            checkWords(what, screenText()); // the season list before the career names every era on purpose
        }
    }

    // ------------------------------------------------------------------ plumbing

    private com.badlogic.gdx.scenes.scene2d.Stage stage() {
        com.badlogic.gdx.Screen s = app.getScreen();
        if (s instanceof MainGameScreen g) {
            return g.stage();
        }
        if (s instanceof NewCareerScreen n) {
            return n.stage();
        }
        try {
            java.lang.reflect.Field f = s.getClass().getDeclaredField("stage");
            f.setAccessible(true);
            return (com.badlogic.gdx.scenes.scene2d.Stage) f.get(s);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Actor find(String name) {
        try {
            return onGdx(() -> stage().getRoot().findActor(name));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Button named(String name) {
        Actor a = find(name);
        return a instanceof Button b ? b : null;
    }

    private TextButton buttonWithText(String text) {
        try {
            return onGdx(() -> {
                List<TextButton> all = new ArrayList<>();
                collect(stage().getRoot(), TextButton.class, all);
                for (TextButton b : all) {
                    if (visible(b) && text.contentEquals(b.getText())) {
                        return b;
                    }
                }
                return null;
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Button dialogButton(String text) {
        return buttonWithText(text);
    }

    private static String textOf(Actor a) {
        if (a == null) {
            return "";
        }
        if (a instanceof Label l) {
            return l.getText().toString();
        }
        List<Label> labels = new ArrayList<>();
        collect(a, Label.class, labels);
        StringBuilder sb = new StringBuilder();
        for (Label l : labels) {
            sb.append(l.getText()).append(' ');
        }
        return sb.toString().trim();
    }

    private static String describe(Actor a) {
        return a.getClass().getSimpleName() + " \"" + textOf(a) + "\" name=" + a.getName();
    }

    private static boolean visible(Actor a) {
        for (Actor p = a; p != null; p = p.getParent()) {
            if (!p.isVisible()) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <T> void collect(Actor actor, Class<T> type, List<? super T> out) {
        if (type.isInstance(actor)) {
            ((List<T>) out).add((T) actor);
        }
        if (actor instanceof Group g) {
            for (Actor child : g.getChildren()) {
                collect(child, type, out);
            }
        }
    }

    /** runs on the application's render thread (the screens' own) and waits for it */
    private static <T> T onGdx(Supplier<T> work) throws Exception {
        Object[] result = new Object[2];
        CountDownLatch done = new CountDownLatch(1);
        Gdx.app.postRunnable(() -> {
            try {
                result[0] = work.get();
            } catch (Throwable t) {
                result[1] = t;
            } finally {
                done.countDown();
            }
        });
        if (!done.await(120, TimeUnit.SECONDS)) {
            for (var e : Thread.getAllStackTraces().entrySet()) {
                if (e.getKey().getName().contains("Headless")) {
                    System.out.println("STUCK THREAD " + e.getKey().getName());
                    for (StackTraceElement f : e.getValue()) {
                        System.out.println("    at " + f);
                    }
                }
            }
            throw new IllegalStateException("the render thread did not run the step in 120 s");
        }
        if (result[1] instanceof Exception e) {
            throw e;
        }
        if (result[1] instanceof Error e) {
            throw e;
        }
        @SuppressWarnings("unchecked")
        T value = (T) result[0];
        return value;
    }

    /** two rendered frames, so layouts and posted rebuilds have run */
    private static void settle() throws Exception {
        Thread.sleep(150);
        onGdx(() -> null);
        Thread.sleep(100);
        onGdx(() -> null);
    }

    private void waitFor(String what, int seconds, Supplier<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(condition.get())) { // off the render thread: it may be busy building a world
                return;
            }
            Thread.sleep(50);
        }
        finding("timed out after " + seconds + " s waiting for " + what);
        throw new IllegalStateException("stopped: " + what);
    }

    private void write(String fileName) throws Exception {
        StringBuilder out = new StringBuilder();
        out.append(String.format("%-48s %7s %9s%n", "step", "clicks", "seconds"));
        int total = 0;
        double seconds = 0;
        for (String[] r : rows) {
            out.append(String.format("%-48s %7s %9s%n", r[0], r[1], r[2]));
            total += Integer.parseInt(r[1]);
            seconds += Double.parseDouble(r[2]);
        }
        out.append(String.format("%-48s %7d %9.1f%n", "total", total, seconds));
        out.append("\nnotes\n");
        for (String n : notes) {
            out.append("  ").append(n).append('\n');
        }
        out.append("\nfindings: ").append(findings.size()).append('\n');
        for (String f : findings) {
            out.append("  ").append(f).append('\n');
        }
        System.out.println(out);
        Path file = Path.of("target", "first-hour-arg", fileName);
        Files.createDirectories(file.getParent());
        DumpStamp.write(file, out.toString());
        SaveGame played = app.getSession() == null ? null : app.getSession().getGame();
        if (played != null) {
            com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(played, "FirstHourArg", Path.of("target", "review-letters"));
        }
    }
}
