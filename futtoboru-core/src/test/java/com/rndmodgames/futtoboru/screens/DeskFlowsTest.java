package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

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
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.FollowMode;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.CaptainOrders;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.result.MatchResultScreenTable;
import com.rndmodgames.futtoboru.tables.match.result.MinuteTicker;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TEST-02 (D46): end-to-end flows on the real game screen, headless at 1280x720, on the v0.6.1 autumn save, driving
 * the screens and the engine the way the player does. Each feature's own test covers its logic; these check the joins
 * between features: match day (hub, ticker, interval, result, save and load), the April retained list to the close
 * season, the letter tray across a save, and the lists' sort and filter across a screen change. Every flow asserts no
 * {@code Log.error} and nothing past the window's edge.
 */
@Tag("slow")
class DeskFlowsTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final float EPS = 1f;
    private static final int W = 1280;
    private static final int H = 720;

    private static Futtoboru application;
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

    private SaveGame game;
    private MainGameScreen screen;

    @BeforeAll
    static void setUp() throws IOException {
        // POST-01: a forced seed, so a frozen or waterlogged ground never postpones a match at random (tests that sweep seeds call setSeed)
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        try (InputStream raw = DeskFlowsTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        graphics.set(W, H);
        Log.addErrorListener(errorListener);
    }

    @AfterAll
    static void tearDown() {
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
        game = start(decode(saveText));
        synchronized (errors) {
            errors.clear();
        }
    }

    @AfterEach
    void closeTheScreen() {
        if (screen != null) {
            screen.dispose();
            screen = null;
        }
        MatchEngines.reset();
        GameOptions.reset();
    }

    // ============================================================================================ 1. match day

    /**
     * Continue to Preston's next match day; the hub's four steps (the other side, the sheet, the orders with a standing
     * order for the change of ends, the word to the men); Minute by minute; the ticker stops at 45' with the interval
     * panel and a hurt man's question; a word plays the second half; the result screen tells the half-time score, the
     * whistle block, the ratings in words and stars and no bare dash; save and load keep the record, words and orders.
     */
    @Test
    void matchDayFromTheHubToTheSaveAndBack() {
        Club preston = game.getCurrentClub();
        Match match = nextMatch(preston);
        assertNotNull(match, "Preston have a match to come");
        LocalDate matchDay = match.getMatchDateTime().toLocalDate();
        openScreen();
        int days = 0;
        while (game.getGameDate().toLocalDate().isBefore(matchDay)) {
            continueDay();
            assertTrue(++days < 30, "the match day comes");
        }
        assertEquals(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, engine().getNextGameAction(), "match day");
        assertFalse(Boolean.TRUE.equals(match.getIsPlayed()));
        noErrors("continuing to the match day");

        MainMenuManager menu = screen.menuManager;
        menu.openMenuEntry(GameScreenId.HOME);
        menu.showMatchPreview(match);
        frame();
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the hub");
        assertFits("the hub");

        // 1. the other side, and back by its bar
        press(step(MatchHub.Step.OTHER_SIDE));
        frame();
        assertNotNull(find(MatchPreviewScreenTable.OPPOSITION_NAME), "the opposition card");
        assertFits("the other side");
        press(find(MatchPreviewScreenTable.OPPOSITION_BACK_NAME));
        frame();

        // 2. the team sheet, and back by the bar: the committee's best eleven
        press(step(MatchHub.Step.TEAM_SHEET));
        frame();
        assertEquals(GameScreenId.MAIN_SQUAD, current(), "the team sheet");
        assertFits("the team sheet from the hub");
        TeamSheets.accept(preston, TeamSheets.bestSuggestion(preston));
        press(find(MainMenuManager.BACK_TO_MATCH_NAME));
        frame();
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), "back on the hub");

        // 3. the orders, with a standing order for the change of ends
        if (preston.getTeamSheet().getCaptainId() == null) {
            preston.getTeamSheet().setCaptainId(preston.getTeamSheet().selectedIds().get(0));
            menu.showMatchPreview(match);
            frame();
        }
        press(step(MatchHub.Step.CAPTAIN_ORDERS));
        frame();
        assertNotNull(find(MatchPreviewScreenTable.ORDERS_CARD_NAME), "the orders card");
        selectStanding(StandingOrder.BEHIND_ATTACK);
        frame();
        assertEquals(StandingOrder.BEHIND_ATTACK, preston.getTeamSheet().getStandingOrder(), "kept on the sheet");
        assertFits("the orders card");
        press(find(MatchPreviewScreenTable.ORDERS_CONFIRM_NAME));
        frame();
        assertTrue(CaptainOrders.confirmed(preston.getTeamSheet(), match), "the orders given");

        // 4. the word to the men
        press(step(MatchHub.Step.WORD_TO_MEN));
        frame();
        press(find(MatchPreviewScreenTable.WORD_CHOICE_NAME + DressingRoomWord.MORE));
        frame();
        assertEquals(DressingRoomWord.MORE, DressingRoomWord.wordOf(match, preston), "the word on the match");
        for (MatchHub.Step s : MatchHub.Step.values()) {
            if (!s.coming()) {
                assertEquals(LanguageModLoader.getValue("hub_state_done"), stateOf(s), s + " done");
            }
        }
        noErrors("the hub's four steps");

        // Minute by minute: the match waits at the change of ends
        press(find(MatchPreviewScreenTable.FOLLOW_NAME + FollowMode.TICKER.name()));
        frame();
        assertEquals(GameScreenId.MATCH_RESULT, current(), "the result screen with the ticker");
        assertEquals(match, engine().matchAtInterval(), "the match waits at the interval");
        assertFalse(preston.getPlayedMatches().contains(match), "not recorded before the word");
        boolean home = preston.getId().equals(match.getHomeClubId());
        MatchInjury hurt = engine().intervalHurt().isEmpty() ? setUpHurtMan(match, home)
                : engine().intervalHurt().get(0);
        assertFalse(engine().intervalHurt().isEmpty(), "a man hurt in the first half");
        MatchResultScreenTable result = resultTable();
        assertTrue(result.tickerRunning());
        assertFits("the ticker at kick-off");

        result.act(MinuteTicker.SECONDS); // the clock runs, and stops at the change of ends
        frame();
        assertTrue(result.atInterval(), "the ticker waits at 45'");
        Actor panel = find(MatchResultScreenTable.INTERVAL_PANEL_NAME);
        assertNotNull(panel, "the interval panel");
        assertFalse(text(panel).isEmpty(), "the panel speaks");
        for (HurtCall c : List.of(HurtCall.KEEP, HurtCall.WING, HurtCall.SHORT)) { // SUB-04: no substitute in 1888
            assertNotNull(find(MatchResultScreenTable.HURT_CALL_NAME + c.name()), "the hurt man's question: " + c);
        }
        assertFits("the interval panel");
        noErrors("to the interval");

        // a call and a word: the second half on them
        press(find(MatchResultScreenTable.HURT_CALL_NAME + HurtCall.SHORT.name()));
        frame();
        press(find(MatchResultScreenTable.INTERVAL_WORD_NAME + IntervalWord.ATTACK.name()));
        frame();
        assertNull(engine().matchAtInterval(), "the interval is over");
        assertTrue(preston.getPlayedMatches().contains(match), "recorded with the word");
        result = resultTable();
        result.act(MinuteTicker.SECONDS);
        frame();
        frame();
        assertFalse(result.tickerRunning(), "full time");

        // the result screen
        Group root = screen.stage().getRoot();
        String shown = text(root);
        long homeHalf = match.getHomeGoalMinutes().stream().filter(m -> m <= GoalMinutes.HALF).count();
        long awayHalf = match.getAwayGoalMinutes().stream().filter(m -> m <= GoalMinutes.HALF).count();
        String half = LanguageModLoader.format("match_half_time", homeHalf, awayHalf);
        assertTrue(shown.contains(half), "the half-time score " + half + ": " + shown);
        assertNotNull(find("result-whistle"), "the At the whistle block");
        List<StarRating> stars = collect(root, StarRating.class);
        assertTrue(stars.size() >= 22, "both elevens rated in stars: " + stars.size());
        Set<String> marks = new HashSet<>();
        for (PlayerDetailData.MarkWord w : PlayerDetailData.MarkWord.values()) {
            marks.add(LanguageModLoader.getValue(w.key()));
        }
        assertTrue(collect(root, Label.class).stream().anyMatch(l -> marks.contains(l.getText().toString().trim())),
                "the ratings in words");
        for (Label l : visible(root, Label.class)) {
            String t = l.getText().toString().trim();
            assertFalse(t.equals("—") || t.equals("-") || t.equals("–"), "a bare dash on the result");
        }
        assertFits("the result screen");
        noErrors("to full time");

        // save and load: the match record, the words and the orders survive
        String word = DressingRoomWord.wordOf(match, preston);
        String intervalWord = home ? match.getHomeIntervalWord() : match.getAwayIntervalWord();
        assertEquals(IntervalWord.ATTACK.name(), intervalWord);
        Integer homeGoals = match.getHomeGoals();
        Integer awayGoals = match.getAwayGoals();
        SaveGame loaded = saveAndLoad();
        Club again = loaded.getCurrentClub();
        Match kept = again.getPlayedMatches().stream().filter(m -> match.getId().equals(m.getId())).findFirst()
                .orElse(null);
        assertNotNull(kept, "the match in the played record after load");
        assertTrue(Boolean.TRUE.equals(kept.getIsPlayed()));
        assertEquals(homeGoals, kept.getHomeGoals());
        assertEquals(awayGoals, kept.getAwayGoals());
        assertEquals(word, DressingRoomWord.wordOf(kept, again), "the word to the men");
        assertEquals(intervalWord, home ? kept.getHomeIntervalWord() : kept.getAwayIntervalWord(), "the interval word");
        List<MatchInjury> hurtAfter = home ? kept.getHomeInjuries() : kept.getAwayInjuries();
        assertTrue(hurtAfter.stream().anyMatch(i -> hurt.getPersonId().equals(i.getPersonId())
                && HurtCall.SHORT.name().equals(i.getCall())), "the call on the hurt man");
        assertEquals(StandingOrder.BEHIND_ATTACK, again.getTeamSheet().getStandingOrder(), "the standing order");

        // and the loaded game shows the match again
        openScreen();
        screen.menuManager.showMatchResult(kept);
        frame();
        assertNotNull(find("result-whistle"), "the whistle block after load");
        assertFits("the result after load");
        noErrors("after load");
    }

    /** the hurt man's question when the seed gave none: a Preston man in the eleven a passenger from minute 20 */
    private MatchInjury setUpHurtMan(Match match, boolean home) {
        Club preston = game.getCurrentClub();
        Long playerId = preston.getTeamSheet().getPlayerId(2);
        Long personId = preston.getPlayers().stream().filter(p -> p.getId().equals(playerId)).findFirst()
                .orElseThrow().getPerson().getId();
        MatchInjury injury = new MatchInjury(personId, InjuryKind.PASSENGER, 20, null, 10);
        List<MatchInjury> list = home ? match.getHomeInjuries() : match.getAwayInjuries();
        list.add(injury);
        return injury;
    }

    // ===================================================================================== 2. the retained list

    /**
     * Played on to 16 April 1889: the retained list opens, the trainer's advice followed, the terms sent; the next day
     * the replies are in the rows and in the letter; on to May the settled summary and the close-season letter with
     * the men not retained elsewhere.
     */
    @Test
    void theRetainedListFromAprilToTheCloseSeason() {
        openScreen();
        int days = 0;
        while (game.getGameDate().toLocalDate().isBefore(LocalDate.of(1889, 4, 16))) {
            continueDay();
            assertTrue(++days < 250, "April comes");
        }
        noErrors("the season to April");
        assertTrue(letter(ContractManager.MESSAGE_RETAINED_LIST) != null, "the retained list letter");

        MainMenuManager menu = screen.menuManager;
        menu.openMenuEntry(GameScreenId.HOME);
        menu.setActiveMainScreen(GameScreenId.RETAINED_LIST);
        frame();
        assertEquals(GameScreenId.RETAINED_LIST, current());
        assertFits("the open retained list");
        press(find("follow-trainer"));
        frame();
        Club preston = game.getCurrentClub();
        ContractManager contracts = engine().getContractManager();
        List<PlayerContract> ending = contracts.endingContracts(preston);
        assertFalse(ending.isEmpty(), "engagements ending");
        for (PlayerContract c : ending) {
            assertNotNull(c.getRetain(), "the trainer's advice decides every man");
        }
        Button send = find("send");
        assertNotNull(send, "Send");
        press(send);
        frame();
        List<PlayerContract> sent = ending.stream().filter(c -> c.getOfferSentDate() != null).toList();
        assertFalse(sent.isEmpty(), "terms sent");
        assertFits("after Send");
        noErrors("the list sent");

        continueDay();
        menu.setActiveMainScreen(GameScreenId.RETAINED_LIST);
        frame();
        Message replies = letter(ContractManager.MESSAGE_REPLIES);
        assertNotNull(replies, "the replies letter");
        List<String> rows = new ArrayList<>();
        for (Label l : collect(screen.stage().getRoot(), Label.class)) {
            if ("row-state".equals(l.getName())) {
                rows.add(l.getText().toString());
            }
        }
        for (PlayerContract c : sent) {
            String line = ContractManager.replyLine(ContractManager.playerOf(preston, c), c);
            assertTrue(rows.contains(line), "the row gives his reply: " + line + " in " + rows);
            assertTrue(replies.getPlainTextMessage().contains(line), "and the letter");
        }
        assertFits("the replies");
        noErrors("the replies");

        days = 0;
        while (letter(ContractManager.MESSAGE_CLOSE_SEASON) == null) {
            continueDay();
            assertTrue(++days < 40, "the close season comes");
        }
        assertFalse(game.getGameDate().toLocalDate().isBefore(LocalDate.of(1889, 5, 1)), "from 1 May");
        menu.setActiveMainScreen(GameScreenId.RETAINED_LIST);
        frame();
        assertNotNull(find("settled-summary"), "the settled summary");
        assertFits("the settled summary");
        String body = letter(ContractManager.MESSAGE_CLOSE_SEASON).getPlainTextMessage();
        String template = LanguageModLoader.getValue("contracts_close_season_body");
        String elsewhere = template.substring(template.indexOf("{3}") + 3, template.indexOf("{4}")).trim();
        assertTrue(body.contains(elsewhere), "the close-season letter: " + elsewhere + " in " + body);
        noErrors("the close season");
    }

    // ============================================================================================= 3. letters

    /** The tray searched, a letter filed; saved and loaded it is still filed and the counts agree. */
    @Test
    void aFiledLetterStaysFiledAcrossASave() {
        openScreen();
        MainMenuManager menu = screen.menuManager;
        menu.openMenuEntry(GameScreenId.INBOX);
        frame();
        InboxScreenTable inbox = menu.getInboxScreenTable();
        List<Message> tray = inbox.shownLetters();
        assertTrue(tray.size() > 1, "letters in the tray");
        LocalDate today = game.getGameDate().toLocalDate();
        Message plain = tray.stream().filter(m -> InboxData.canFile(game, m, today) && m.getTitle() != null
                && !m.getTitle().isBlank()).findFirst().orElse(null);
        assertNotNull(plain, "a letter that can be filed");

        // search by a word of its title: the tray narrows to it
        String word = longestWord(plain.getTitle());
        inbox.setSearch(word);
        frame();
        assertTrue(inbox.shownLetters().contains(plain), "the search finds it");
        assertTrue(inbox.shownLetters().size() <= tray.size());
        assertFits("the tray searched");
        inbox.setSearch("");
        frame();

        int filedBefore = InboxData.filed(game.getAllMessages()).size();
        inbox.openLetter(plain);
        frame();
        assertFits("the letter open");
        press(find("inbox-file-away"));
        frame();
        assertTrue(InboxData.isFiled(plain));
        assertFalse(inbox.shownLetters().contains(plain), "out of the tray");
        int trayAfter = inbox.shownLetters().size();
        assertEquals(tray.size() - 1, trayAfter, "the tray one shorter");
        assertTrue(text((Group) find("inbox-filed")).contains(String.valueOf(filedBefore + 1)), "the Filed count");
        noErrors("filing");

        SaveGame loaded = saveAndLoad();
        Message again = loaded.getAllMessages().stream().filter(m -> plain.getId().equals(m.getId())).findFirst()
                .orElse(null);
        assertNotNull(again, "the letter after load");
        assertTrue(InboxData.isFiled(again), "still filed");
        openScreen();
        screen.menuManager.openMenuEntry(GameScreenId.INBOX);
        frame();
        InboxScreenTable after = screen.menuManager.getInboxScreenTable();
        assertEquals(trayAfter, after.shownLetters().size(), "the tray count after load");
        assertFalse(after.shownLetters().stream().anyMatch(m -> plain.getId().equals(m.getId())));
        assertTrue(text((Group) find("inbox-filed")).contains(String.valueOf(filedBefore + 1)),
                "the Filed count after load");
        after.showFiled(true);
        frame();
        assertTrue(after.shownLetters().stream().anyMatch(m -> plain.getId().equals(m.getId())), "in the Filed view");
        assertEquals(filedBefore + 1, after.shownLetters().size());
        assertFits("the Filed view after load");
        noErrors("the tray after load");
    }

    // =============================================================================================== 4. lists

    /** The job board, match history and gate book keep their sort and filter across a screen change and back. */
    @Test
    void theListsKeepTheirSortAndFilterAcrossAScreenChange() {
        openScreen();
        MainMenuManager menu = screen.menuManager;

        // match history: by opponent, home only
        menu.openMenuEntry(GameScreenId.MATCH_HISTORY);
        frame();
        click("sort-opponent");
        select("filter-history_filter_ground", 1);
        frame();
        List<String> history = texts("history-row");
        assertFalse(history.isEmpty(), "Preston's home matches");
        assertFits("match history sorted and filtered");
        awayAndBack(GameScreenId.MATCH_HISTORY);
        assertEquals(1, ((VisSelectBox<?>) find("filter-history_filter_ground")).getSelectedIndex(), "the filter");
        assertEquals(history, texts("history-row"), "the same rows in the same order");
        assertFits("match history again");

        // the gate book on the Schedule: the biggest gate first
        menu.openMenuEntry(GameScreenId.SCHEDULE);
        frame();
        click("sort-gate");
        frame();
        List<String> gates = texts("gate-line");
        assertFalse(gates.isEmpty(), "gates taken at Deepdale");
        assertFits("the gate book sorted");
        awayAndBack(GameScreenId.SCHEDULE);
        assertEquals(gates, texts("gate-line"), "the gate book's order");

        // the job board: by club, one division (the secretaries of the other clubs leave, so the board has posts)
        Profession secretary = application.getSession().database().getProfessionByDataId(Profession.SECRETARY);
        application.getJobManager().setStaffDeparturePerDay(0.0);
        for (Club club : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (club != game.getCurrentClub()) {
                application.getClubStaffManager().leavePost(club, secretary);
            }
        }
        application.getJobManager().updateJobOpenings();
        assertTrue(application.getJobManager().getAvailableJobs().size() > 2, "posts on the board");
        menu.openMenuEntry(GameScreenId.JOB_BOARD);
        frame();
        click("sort-club");
        VisSelectBox<?> division = find("filter-jobs_filter_division");
        assertNotNull(division);
        int pick = division.getItems().size > 1 ? 1 : 0;
        select("filter-jobs_filter_division", pick);
        frame();
        List<String> jobs = texts("job-row");
        assertFits("the job board sorted and filtered");
        awayAndBack(GameScreenId.JOB_BOARD);
        assertEquals(pick, ((VisSelectBox<?>) find("filter-jobs_filter_division")).getSelectedIndex(), "the filter");
        assertEquals(jobs, texts("job-row"), "the job board's rows");
        noErrors("the lists");
    }

    private void awayAndBack(GameScreenId list) {
        screen.menuManager.openMenuEntry(GameScreenId.HOME);
        frame();
        assertEquals(GameScreenId.HOME, current());
        screen.menuManager.openMenuEntry(list);
        frame();
        assertEquals(list, current());
    }

    // ============================================================================================ the helpers

    private static SaveGame decode(String text) {
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    private static SaveGame start(SaveGame g) {
        // E06-FLIP: the fixture switched to ECS on load (D53 C-6); pinned to the instant result, whose MATCH-02 stop at
        // the change of ends the match-day flow walks (the ECS engine plays off the render thread to the end)
        NewGameFixture.pinInstant(g);
        NewGameFixture.bind(application, g);
        application.getSession().navigation().reset();
        return g;
    }

    /** the save dialog's Save and the load dialog's Load: the game goes on from the loaded copy */
    private SaveGame saveAndLoad() {
        String text = SaveCodec.encode(game, "TEST-02", game.getGameDate());
        if (screen != null) {
            screen.dispose();
            screen = null;
        }
        game = start(decode(text));
        return game;
    }

    private void openScreen() {
        if (screen != null) {
            screen.dispose();
        }
        screen = new MainGameScreen(application);
        screen.resize(W, H);
        frame();
    }

    /** one press of Continue: the mandatory draws opened first, as the draw button does */
    private void continueDay() {
        for (Message m : new ArrayList<>(game.getScheduledMessages())) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                engine().getMessageManager().deliverMessage(m);
            }
        }
        for (Message m : game.getAllMessages()) {
            if (Boolean.TRUE.equals(m.getIsMandatory())) {
                m.setIsRead(true);
            }
        }
        if (engine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
            engine().getMatchResult(); // Play match and continue
        }
        engine().continueGame();
    }

    private static FuttoboruGameEngine engine() {
        return application.getGameEngine();
    }

    private Message letter(String type) {
        for (Message m : game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    private static Match nextMatch(Club club) {
        return club.getScheduledMatches().stream()
                .filter(m -> m != null && m.getMatchDateTime() != null && m.getHomeClubId() != null
                        && m.getAwayClubId() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElse(null);
    }

    private MatchResultScreenTable resultTable() {
        List<MatchResultScreenTable> found = collect(screen.stage().getRoot(), MatchResultScreenTable.class);
        assertEquals(1, found.size(), "the result screen on the stage");
        return found.get(0);
    }

    @SuppressWarnings("unchecked")
    private void selectStanding(StandingOrder order) {
        VisSelectBox<StandingOrder> box = find(MatchPreviewScreenTable.ORDERS_STANDING_NAME);
        assertNotNull(box, "the standing order box");
        box.setSelected(order);
    }

    private Button step(MatchHub.Step s) {
        Button b = find(MatchPreviewScreenTable.HUB_STEP_NAME + s.name());
        assertNotNull(b, "step " + s);
        return b;
    }

    private String stateOf(MatchHub.Step s) {
        Actor a = find(MatchPreviewScreenTable.HUB_STATE_NAME + s.name());
        assertNotNull(a, "state of " + s);
        return ((Label) a).getText().toString();
    }

    private static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    @SuppressWarnings("unchecked")
    private <T extends Actor> T find(String name) {
        return (T) screen.stage().getRoot().findActor(name);
    }

    /** a press as the player makes it: a disabled button does nothing */
    private static void press(Actor button) {
        assertNotNull(button, "the button");
        if (button instanceof Button && ((Button) button).isDisabled()) {
            fail("pressed a disabled button: " + button.getName());
        }
        button.fire(new ChangeEvent());
    }

    /** what a click on a sortable heading does: its click listener runs */
    private void click(String name) {
        Actor a = find(name);
        assertNotNull(a, name);
        for (EventListener l : a.getListeners()) {
            if (l instanceof ClickListener) {
                ((ClickListener) l).clicked(null, 0, 0);
                frame();
                return;
            }
        }
        fail(name + " has no click listener");
    }

    private void select(String name, int index) {
        VisSelectBox<?> box = find(name);
        assertNotNull(box, name);
        box.setSelectedIndex(index);
    }

    private List<String> texts(String name) {
        List<String> out = new ArrayList<>();
        for (Label l : visible(screen.stage().getRoot(), Label.class)) {
            if (name.equals(l.getName())) {
                out.add(l.getText().toString());
            }
        }
        return out;
    }

    private static String longestWord(String title) {
        String best = "";
        for (String w : title.split("[^\\p{L}]+")) {
            best = w.length() > best.length() ? w : best;
        }
        return best;
    }

    private void frame() {
        screen.render(1 / 60f);
    }

    private static void noErrors(String where) {
        synchronized (errors) {
            if (!errors.isEmpty()) {
                List<String> copy = new ArrayList<>(errors);
                errors.clear();
                fail(where + ": " + copy.size() + " Log.error(s):\n  " + String.join("\n  ", copy));
            }
        }
    }

    /** nothing visible past the window's left or right edge, and no scroll pane scrolls sideways */
    private void assertFits(String where) {
        Stage stage = screen.stage();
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
                findings.add(a.getClass().getSimpleName() + (a.getName() != null ? " #" + a.getName() : "") + " spans "
                        + Math.round(left) + ".." + Math.round(right) + " of " + Math.round(width)
                        + (a instanceof Label ? " \"" + ((Label) a).getText() + "\"" : ""));
            }
        }
        if (!findings.isEmpty()) {
            fail(where + ": wider than the window:\n  " + String.join("\n  ", findings));
        }
    }

    private static boolean insideScroll(Actor a) {
        for (Group p = a.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                return true;
            }
        }
        return false;
    }

    private static String text(Actor root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : visible(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    /** the visible actors of a type (a hidden parent hides its children) */
    private static <T> List<T> visible(Actor root, Class<T> type) {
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

    private static <T> List<T> collect(Actor root, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(root, type, out);
        return out;
    }

    private static <T> void collect(Actor a, Class<T> type, List<T> out) {
        if (type.isInstance(a)) {
            out.add(type.cast(a));
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, type, out);
            }
        }
    }
}
