package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.GameInvariants;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.AnnualMeetingPage;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ROLL-FLOW (Season 2.5, S4): the headless stand-in for playtest sitting 4, which has never been played by hand. On
 * the real game screen at 1280x720, as the player presses Continue:
 * <ol>
 * <li>the v0.6.1 autumn save is played from October 1888 through Preston's last League match, the April retained
 * list (the trainer's advice, Send), the final table, re-election, the annual meeting (three answers, Accept), the
 * 1 May rollover and the close season, to Preston's first League match of 1889-90, saved and loaded (a Save Game on
 * 30 April 1889 is kept for the next walk);</li>
 * <li>the carried career (CARRY-89: New Game 1889-90, "Carry on my 1888-89 career" from that April save) is played
 * from April 1889 through the 1889-90 season, the 1890 meeting and rollover to its first League match of 1890-91,
 * played on the season-1890-91 pack's calendar, wage bands and money, with the Irish League founded (CARRY-90).</li>
 * </ol>
 * At each day: no {@code Log.error}, no exception, a way forward (INV-01), the player's next fixture and match preview
 * are his own club's. Every letter of a new kind and every letter of the season's end is opened in the Inbox, its
 * button pressed, and the screen checked with {@link ScreenSweepTest#check} (nothing past the edge, no dead button, no
 * raw key or "null"); the season-end screens are swept at each milestone. Across each rollover: the balance carries
 * over, the squad's engagements roll, the table starts at nought and the History keeps the season.
 */
@Tag("slow")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeasonEndFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int W = 1280;
    private static final int H = 720;

    private static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static String saveText;
    private static File folder;
    private static File previousFolder;

    private static final List<String> errors = new ArrayList<>();
    private static final Log.ErrorListener errorListener = (category, tag, message, error) -> {
        synchronized (errors) {
            errors.add(category + " " + (tag == null ? "" : tag + " ") + message
                    + (error == null ? "" : " (" + error + ")"));
        }
    };

    private SaveGame game;
    private MainGameScreen screen;
    /** letters already opened (by id), and the kinds seen */
    private final Set<Long> opened = new HashSet<>();
    private final Set<String> kinds = new HashSet<>();
    /** the kinds of letter delivered since the start of the season's end */
    private final Set<String> delivered = new HashSet<>();
    /** where to Save Game on 30 April (null: no save) */
    private File carrySave;
    /** every finding of the screen checks, reported together at the end of a walk */
    private final List<String> findings = new ArrayList<>();

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        try (InputStream raw = SeasonEndFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                saveText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        previousFolder = SaveLoadSystem.getGameFolder();
        folder = Files.createTempDirectory("futtoboru-rollflow").toFile();
        SaveLoadSystem.setGameFolder(folder);
        File saves = SaveLoadSystem.getSavesFolder();
        assertTrue(saves.mkdirs() || saves.isDirectory());
        Files.write(new File(saves, "autumn" + SaveLoadSystem.SAVE_EXTENSION).toPath(),
                saveText.getBytes(StandardCharsets.UTF_8));
        ScreenSweepTest.loadBundle();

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
    static void tearDown() throws IOException {
        Log.removeErrorListener(errorListener);
        if (application.getGameEngine() != null) {
            application.getGameEngine().getAutosave().setEnabled(false);
        }
        application.awaitAutosave();
        SaveLoadSystem.setGameFolder(previousFolder);
        try (Stream<java.nio.file.Path> walk = Files.walk(folder.toPath())) {
            walk.sorted(Comparator.reverseOrder()).map(java.nio.file.Path::toFile).forEach(File::delete);
        }
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        MatchEngines.reset();
        GameOptions.reset();
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @AfterEach
    void closeTheScreen() {
        if (screen != null) {
            screen.dispose();
            screen = null;
        }
    }

    // ============================================================================ 1. 1888-89 into 1889-90

    @Test
    @Order(1)
    void theFirstSeasonEndsAndTheSecondStartsClean() {
        MatchEngines.select(MatchEngine.INSTANT);
        GameOptions.reset();
        game = decode(saveText);
        NewGameFixture.pinInstant(game);
        bind(game);
        openScreen();
        engine().getAutosave().setEnabled(false);
        Club club = game.getCurrentClub();
        sweep("autumn 1888");
        carrySave = aprilSave();
        seasonEnd(club, 1888);
        saveAndLoad(club);
        reportFindings();
    }

    /** the save written on 30 April 1889 by the first walk (the second carries it on) */
    private static File aprilSave() {
        return new File(SaveLoadSystem.getSavesFolder(), "april" + SaveLoadSystem.SAVE_EXTENSION);
    }

    // ================================================== 2. the carried career (CARRY-89) into 1890-91

    @Test
    @Order(2)
    void theCarriedCareerPlaysThroughThe1890Rollover() {
        MatchEngines.select(MatchEngine.INSTANT);
        GameOptions.reset();
        application.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(application);
        Season target = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1889-90".equals(o.season().getDataId())) {
                target = o.season();
            }
        }
        assertNotNull(target, "1889-90 is offered");
        // the season played to its last day by the first walk (else the autumn save, which the committee finishes:
        // minutes of matches)
        File played = aprilSave().isFile() ? aprilSave()
                : new File(SaveLoadSystem.getSavesFolder(), "autumn" + SaveLoadSystem.SAVE_EXTENSION);
        builder.carryOn(played, target);
        game = application.getSession().getGame();
        assertNotNull(game, "the carried career");
        NewGameFixture.pinInstant(game);
        assertNotNull(engine(), "the carried career's engine");
        engine().getAutosave().setEnabled(false);
        openScreen();
        noErrors("the carry-on");
        Club club = game.getCurrentClub();
        assertEquals("preston-north-end", club.getDataId(), "the carried club");
        assertEquals(LocalDate.of(1889, 4, 1), game.getGameDate().toLocalDate(), "the carried start");
        sweep("the carried career, April 1889");
        // the save's season was closed before the carry: the carried men are engaged for 1889-90 from the start
        assertEquals(1889, engine().getContractManager().runningSeason(game), "the carried engagements' season");
        GameInvariants.contracts("the carried start", game, 1889);
        seasonEnd(club, 1889);
        season1890(club);
        saveAndLoad(club);
        reportFindings();
    }

    /** CARRY-90: the carried career's 1890-91 is the season-1890-91 pack's (calendar, wages, money, Irish League) */
    private void season1890(Club club) {
        LocalDate first = firstLeagueMatch(club, 1890);
        assertNotNull(first, "the first League match of 1890-91");
        assertFalse(first.isBefore(LocalDate.of(1890, 9, 6)), "1890-91 opens on the pack's 6 September: " + first);
        assertEquals(100, com.rndmodgames.futtoboru.data.ContractBand.shillings(
                ContractManager.bandOf(game, club, 1890).getSeasonWageMax()), "the pack's 1890-91 League top wage");
        assertEquals(6, com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(game, club,
                game.getGameDate().toLocalDate()).getLeagueAdmissionPence(), "the pack's 1890-91 League admission");
        League irish = com.rndmodgames.futtoboru.engine.season.Leagues.byDataId(game, "irish-league");
        assertNotNull(irish, "the Irish League was founded in the carried career");
        assertEquals(8, irish.getLeagueClubs().size(), "the Irish League's eight founders");
    }

    // ========================================================================== one season's end

    /**
     * Sitting 4 for the season starting in {@code year}: the last League match, the retained list, the final table,
     * re-election and the annual meeting, the 1 May rollover, the close season and the next season's first League
     * match. A carried career starts in April: the part already behind it is skipped.
     */
    private void seasonEnd(Club club, int year) {
        delivered.clear();
        String name = club.getName();
        LocalDate lastLeague = lastLeagueMatch(club, year);
        if (lastLeague == null) { // a carried career starts in April, before the season's fixtures are made
            walkTo(LocalDate.of(year, 9, 1));
            sweep("September " + year);
            lastLeague = lastLeagueMatch(club, year);
        }
        assertNotNull(lastLeague, "the last League match of " + label(year));
        if (game.getGameDate().toLocalDate().isBefore(lastLeague)) {
            walkTo(lastLeague.plusDays(1));
            sweep("after the last League match of " + label(year));
        }

        // the retained list (April)
        walkTo(LocalDate.of(year + 1, 4, 16));
        retainedList();

        // to 30 April: the balance and the men who accepted before the rollover
        walkTo(LocalDate.of(year + 1, 4, 30));
        sweep("30 April " + (year + 1));
        assertEquals(year, engine().getContractManager().runningSeason(game), label(year) + " runs to 30 April");
        if (carrySave != null) { // Save Game on the season's last day: the save the next walk carries on from
            // FIX-1890: the v0.6.1 fixture ticks England only and a carried career keeps the save's countries; since
            // DC-03c a league is founded only where its country is ticked, so the career CARRY-90 walks into 1890-91
            // is one that ticked Ireland too (the Irish League of 1890 is founded in it)
            com.rndmodgames.futtoboru.data.Country ireland = application.getSession().database()
                    .getCountryByDataId("ireland");
            assertNotNull(ireland, "Ireland in the 1888-89 world");
            boolean ticked = game.getSelectedCountries().stream().anyMatch(c -> "ireland".equals(c.getDataId()));
            if (!ticked) {
                game.getSelectedCountries().add(ireland);
            }
            try {
                Files.write(carrySave.toPath(), SaveCodec.encode(game, "ROLL-FLOW april", game.getGameDate())
                        .getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new AssertionError("the April save", e);
            } finally {
                if (!ticked) {
                    game.getSelectedCountries().remove(ireland);
                }
            }
            carrySave = null;
        }
        BigDecimal before = club.getClubBalance();
        Set<Long> retained = retainedMen(club);
        walkTo(LocalDate.of(year + 1, 5, 2));
        rolledOver("1 May " + (year + 1), club, before, year + 1, retained);
        sweep("after the " + (year + 1) + " rollover");

        // the close season to the first League match of the new season
        walkTo(LocalDate.of(year + 1, 8, 1));
        sweep("August " + (year + 1));
        LocalDate first = firstLeagueMatch(club, year + 1);
        assertNotNull(first, name + "'s " + label(year + 1) + " League fixtures by August");
        walkTo(first);
        newSeasonTable(club, year + 1, 0);
        assertTrue(club.getPlayers().size() >= 11, name + " has an eleven for its first " + label(year + 1)
                + " League match: " + club.getPlayers().size());
        sweep("the first match day of " + label(year + 1));
        walkTo(first.plusDays(1));
        newSeasonTable(club, year + 1, 1);
        historyKeeps(label(year), name);
        for (String kind : List.of("REELECTION_CALL", "REELECTION_MEETING", "COMMITTEE_REVIEW", "SEASON_SUMMARY",
                AnnualMeeting.MSG_MEETING, ContractManager.MESSAGE_RETAINED_LIST, ContractManager.MESSAGE_CLOSE_SEASON)) {
            assertTrue(delivered.contains(kind), label(year) + ": the letter " + kind + " came: " + delivered);
        }
        assertFalse(delivered.contains(AnnualMeeting.MSG_SILENCE), label(year)
                + ": the meeting was answered, not taken as silence");
    }

    private static String label(int year) {
        return Season.label(year);
    }


    // ============================================================================== the walk, day by day

    /** Continue, day by day, to {@code day}: each day checked, each new letter opened */
    private void walkTo(LocalDate day) {
        int guard = 0;
        while (game.getGameDate().toLocalDate().isBefore(day)) {
            continueDay();
            assertTrue(++guard < 400, "the walk reaches " + day);
        }
    }

    private void continueDay() {
        LocalDate today = game.getGameDate().toLocalDate();
        String where = today.toString();
        // the mandatory draws: delivered and opened, as the draw button does
        for (Message m : new ArrayList<>(game.getScheduledMessages())) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory())
                    && (m.getScheduledDate() == null || !m.getScheduledDate().toLocalDate().isAfter(today))) {
                engine().getMessageManager().deliverMessage(m);
            }
        }
        letters(where);
        for (Message m : game.getAllMessages()) {
            if (Boolean.TRUE.equals(m.getIsMandatory())) {
                m.setIsRead(true);
            }
        }
        GameInvariants.wayForward(where, game, GameInvariants.Stop.of(engine(), game));
        if (engine().getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
            ownFixture(where);
            engine().getMatchResult(); // Play match and continue
        }
        engine().continueGame();
        frame();
        noErrors(where);
        LocalDate now = game.getGameDate().toLocalDate();
        assertEquals(today.plusDays(1), now, "one Continue, one day (" + where + ")");
        GameInvariants.noDeadEnd(now.toString(), game, engine().getNextGameAction());
        GameInvariants.oneClubPerMan(now.toString(), game);
        GameInvariants.oneLeaguePerClub(now.toString(), game);
        ownFixture(now.toString());
        if (now.getDayOfWeek() == java.time.DayOfWeek.MONDAY) {
            GameInvariants.tables(now.toString(), game);
            GameInvariants.contracts(now.toString(), game, engine().getContractManager().runningSeason(game));
        }
        if (now.getMonthValue() == 9 && now.getDayOfMonth() == 1) {
            GameInvariants.reElectionFillsPlaces(now.toString(), game);
        }
    }

    /** the letters delivered since the last look: each new kind, and every letter from April to September */
    private void letters(String where) {
        Club club = game.getCurrentClub();
        for (Message m : new ArrayList<>(game.getAllMessages())) {
            if (m == null || m.getId() == null || Boolean.TRUE.equals(m.getIsDeleted()) || !opened.add(m.getId())) {
                continue;
            }
            String kind = String.valueOf(m.getMessageType());
            int month = game.getGameDate().getMonthValue();
            boolean seasonEnd = month >= 4 && month <= 9;
            letterText(where, m, club);
            delivered.add(kind);
            if (!kinds.add(kind) && !seasonEnd) {
                continue;
            }
            openLetter(where, m);
        }
    }

    /** a letter's words: no placeholder left, no "null" */
    private static void letterText(String where, Message m, Club club) {
        String text = m.getTitle() + "\n" + m.getPlainTextMessage();
        assertFalse(text.matches("(?s).*\\{\\d\\}.*"), where + " a placeholder left in " + m.getMessageType() + ": "
                + text);
        assertFalse(text.matches("(?s).*(^|\\W)null(\\W|$).*"), where + " \"null\" in " + m.getMessageType() + ": "
                + text);
    }

    /** the letter opened in the Inbox, and its button pressed (a draw's button is the draw screen) */
    private void openLetter(String where, Message m) {
        String w = where + " letter " + m.getMessageType() + " \"" + m.getTitle() + "\"";
        MainMenuManager menu = screen.menuManager;
        menu.openMenuEntry(GameScreenId.INBOX);
        frame();
        menu.getInboxScreenTable().openLetter(m);
        frame();
        check(w);
        Actor action = find("inbox-action");
        if (m.getActionScreen() != null && m.getActionScreen() != GameScreenId.NONE) {
            assertNotNull(action, w + ": the letter links to " + m.getActionScreen() + " but has no button");
            press(action);
            frame();
            frame();
            assertNotNull(current(), w + ": the button opens a screen");
            check(w + " -> " + current());
            if (AnnualMeeting.MSG_MEETING.equals(m.getMessageType())) {
                annualMeeting(w);
            }
        }
        menu.openMenuEntry(GameScreenId.HOME);
        frame();
    }

    /** the player's next fixture and the match preview are his club's (FIX-CLUBMSG's class) */
    private void ownFixture(String where) {
        Club club = game.getCurrentClub();
        assertNotNull(club, where + " the player has his club");
        HomeDashboard.Fixture f = HomeDashboard.nextFixture(game, club, game.getGameDate());
        if (f != null) {
            assertFalse(club.getName().equals(f.opponent()), where + " the next fixture is against his own club");
        }
        Match preview = MatchPreviewData.previewMatch(club, game.getGameDate().toLocalDate(), null);
        if (preview != null && preview.getHomeClubId() != null && preview.getAwayClubId() != null) {
            assertTrue(club.getId().equals(preview.getHomeClubId()) || club.getId().equals(preview.getAwayClubId()),
                    where + " the match preview shows a match " + club.getName() + " is not in: "
                            + GameInvariants.class.getSimpleName());
        }
    }

    // ======================================================================== the season-end screens

    /** the April retained list: the trainer's advice followed, the terms sent */
    private void retainedList() {
        MainMenuManager menu = screen.menuManager;
        menu.setActiveMainScreen(GameScreenId.RETAINED_LIST);
        frame();
        assertEquals(GameScreenId.RETAINED_LIST, current());
        check("the retained list");
        Actor follow = find("follow-trainer");
        if (follow != null) {
            press(follow);
            frame();
        }
        Button send = find("send");
        if (send != null && !send.isDisabled()) {
            press(send);
            frame();
        }
        check("the retained list sent");
        noErrors("the retained list");
    }

    /** the members' meeting: Accept waits for the three answers; answered and accepted, the page is settled */
    private void annualMeeting(String where) {
        assertEquals(GameScreenId.ANNUAL_MEETING, current(), where + ": the meeting's page");
        Club club = game.getCurrentClub();
        AnnualMeetingPage page = AnnualMeetingPage.of(game, club);
        assertNotNull(page, where + ": the meeting has a page");
        assertFalse(page.settled, where + ": not settled before the answers");
        VisTextButton accept = button(LanguageModLoader.getValue("agm_screen_accept"));
        assertNotNull(accept, where + ": Accept the terms");
        assertTrue(accept.isDisabled(), where + ": Accept waits for the three answers");
        List<VisTextButton> first = buttons(LanguageModLoader.getValue(AnnualMeetingPage.answerKey(0)));
        assertEquals(page.questions.size(), first.size(), where + ": an answer for each question");
        for (VisTextButton b : first) {
            b.setChecked(true); // the toggle's click
            frame();
        }
        assertFalse(accept.isDisabled(), where + ": Accept once all are answered");
        press(accept);
        frame();
        assertTrue(AnnualMeetingPage.of(game, club).settled, where + ": settled by Accept");
        check(where + " settled");
        VisTextButton seasonPage = button(LanguageModLoader.getValue("season_page_open"));
        assertNotNull(seasonPage, where + ": the season page from the settled meeting");
        press(seasonPage);
        frame();
        assertEquals(GameScreenId.SEASON_PAGE, current(), where + ": the season page");
        check(where + " the season page");
    }

    private VisTextButton button(String label) {
        List<VisTextButton> all = buttons(label);
        return all.isEmpty() ? null : all.get(0);
    }

    private List<VisTextButton> buttons(String label) {
        List<VisTextButton> out = new ArrayList<>();
        collect(screen.stage().getRoot(), VisTextButton.class, out);
        out.removeIf(b -> !b.isVisible() || !label.equals(b.getText().toString()));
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

    /** the men who accepted the club's terms for next season (they must still be in the squad after 1 May) */
    private Set<Long> retainedMen(Club club) {
        Set<Long> out = new HashSet<>();
        for (PlayerContract c : engine().getContractManager().endingContracts(club)) {
            if (c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
                out.add(c.getPlayerId());
            }
        }
        return out;
    }

    /** across the rollover: the season moved, the balance carried, every man left in the squad engaged */
    private void rolledOver(String where, Club club, BigDecimal before, int season, Set<Long> retained) {
        assertEquals(season, engine().getContractManager().runningSeason(game), where + ": the new season runs");
        BigDecimal after = club.getClubBalance();
        assertNotNull(after, where + ": a balance");
        // the rollover keeps the books: no reset to a start balance, no jump of more than a season's prize money
        assertTrue(after.subtract(before).abs().compareTo(new BigDecimal("600")) < 0,
                where + ": the balance carries over (" + before + " -> " + after + ")");
        GameInvariants.contracts(where, game, season);
        Set<Long> squad = new HashSet<>();
        for (Player p : club.getPlayers()) {
            squad.add(p.getId());
            assertEquals(club.getId(), p.getPerson().getCurrentClubId(), where + ": " + p.getPerson().getLastname()
                    + " is the club's");
        }
        // short of men after the retained list: the committee proposes signings at once (signed by the deadline)
        assertTrue(squad.size() >= 11 || delivered.contains(ContractManager.MESSAGE_SIGNING_PROPOSAL),
                where + ": " + squad.size() + " men left and no signings proposed");
        assertFalse(retained.isEmpty(), where + ": men accepted the club's terms");
        for (Long id : retained) {
            assertTrue(squad.contains(id), where + ": man " + id + " accepted his terms but left the club");
        }
    }

    /** the new season's live table: the league of the season, every row at {@code played} or less, nought before */
    private void newSeasonTable(Club club, int season, int maxPlayed) {
        League league = CommitteeManager.leagueOf(game, club);
        assertNotNull(league, "the league of " + club.getName());
        for (Club c : league.getLeagueClubs()) {
            int p = c.getMatchesPlayed() == null ? 0 : c.getMatchesPlayed();
            assertTrue(p <= maxPlayed, label(season) + " " + c.getName() + " has played " + p
                    + " (last season's table carried over?)");
        }
        GameInvariants.tables("the " + label(season) + " table", game);
    }

    /** the History keeps the season as played, with the player's club in its table */
    private void historyKeeps(String season, String clubName) {
        HistoryEntry league = null;
        for (HistoryEntry e : HistoryProvider.forGame(game, application.getSession().database().getGameData())) {
            if (season.equals(e.season) && !e.cup) {
                league = e;
            }
        }
        assertNotNull(league, season + " League in History");
        assertTrue(league.table.stream().anyMatch(r -> clubName.equals(r.club)), clubName + " in the " + season
                + " table");
        screen.menuManager.openMenuEntry(GameScreenId.HISTORY);
        frame();
        check("History with " + season);
    }

    /** the season-end screens at a milestone */
    private void sweep(String where) {
        MainMenuManager menu = screen.menuManager;
        Club club = game.getCurrentClub();
        List<GameScreenId> menuScreens = List.of(GameScreenId.HOME, GameScreenId.INBOX, GameScreenId.MAIN_SQUAD,
                GameScreenId.SCHEDULE, GameScreenId.COMPETITIONS, GameScreenId.HISTORY, GameScreenId.FINANCES,
                GameScreenId.CLUB_INFO, GameScreenId.REGISTRATIONS);
        for (GameScreenId id : menuScreens) {
            menu.openMenuEntry(id);
            frame();
            check(where + " " + id);
        }
        League league = CommitteeManager.leagueOf(game, club);
        if (league != null) {
            menu.setSelectedLeague(league);
            menu.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
            frame();
            check(where + " the table");
        }
        for (GameScreenId id : List.of(GameScreenId.RETAINED_LIST, GameScreenId.ANNUAL_MEETING,
                GameScreenId.SEASON_PAGE)) {
            menu.setActiveMainScreen(id);
            frame();
            check(where + " " + id);
        }
        menu.openMenuEntry(GameScreenId.HOME);
        frame();
        noErrors(where + " sweep");
    }

    private void saveAndLoad(Club club) {
        String clubData = club.getDataId();
        BigDecimal balance = club.getClubBalance();
        int squad = club.getPlayers().size();
        LocalDateTime date = game.getGameDate();
        String text = SaveCodec.encode(game, "ROLL-FLOW", date);
        screen.dispose();
        screen = null;
        game = decode(text);
        bind(game);
        Club again = game.getCurrentClub();
        assertEquals(clubData, again.getDataId(), "the club after load");
        assertEquals(date, game.getGameDate(), "the date after load");
        assertEquals(0, balance.compareTo(again.getClubBalance()), "the balance after load");
        assertEquals(squad, again.getPlayers().size(), "the squad after load");
        openScreen();
        sweep("after load");
    }

    // ============================================================================================ helpers

    private void reportFindings() {
        if (!findings.isEmpty()) {
            fail(findings.size() + " screen finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private void check(String where) {
        List<String> found = new ArrayList<>();
        ScreenSweepTest.check(screen.stage(), where, found);
        for (String f : found) {
            if (!findings.contains(f)) {
                findings.add(f);
            }
        }
        noErrors(where);
    }

    /** the club's last League match of the football year starting in {@code year} (scheduled or played) */
    private static LocalDate lastLeagueMatch(Club club, int year) {
        LocalDate last = null;
        for (Match m : allMatches(club)) {
            if (isLeague(m) && ContractCalendar.seasonOf(m.getMatchDateTime().toLocalDate()) == year
                    && (last == null || m.getMatchDateTime().toLocalDate().isAfter(last))) {
                last = m.getMatchDateTime().toLocalDate();
            }
        }
        return last;
    }

    private static LocalDate firstLeagueMatch(Club club, int year) {
        LocalDate first = null;
        for (Match m : allMatches(club)) {
            if (isLeague(m) && ContractCalendar.seasonOf(m.getMatchDateTime().toLocalDate()) == year
                    && (first == null || m.getMatchDateTime().toLocalDate().isBefore(first))) {
                first = m.getMatchDateTime().toLocalDate();
            }
        }
        return first;
    }

    private static boolean isLeague(Match m) {
        return m != null && m.getMatchDateTime() != null && m.getMatchType() != null
                && m.getMatchType() == Match.LEAGUE_MATCH;
    }

    private static List<Match> allMatches(Club club) {
        List<Match> all = new ArrayList<>(club.getScheduledMatches());
        all.addAll(club.getPlayedMatches());
        return all;
    }

    private static SaveGame decode(String text) {
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    private static void bind(SaveGame g) {
        NewGameFixture.bind(application, g);
        application.getSession().navigation().reset();
    }

    private void openScreen() {
        if (screen != null) {
            screen.dispose();
        }
        screen = new MainGameScreen(application);
        screen.resize(W, H);
        frame();
    }

    private static FuttoboruGameEngine engine() {
        return application.getGameEngine();
    }

    private static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    @SuppressWarnings("unchecked")
    private <T extends Actor> T find(String name) {
        return (T) screen.stage().getRoot().findActor(name);
    }

    private static void press(Actor button) {
        assertNotNull(button, "the button");
        if (button instanceof Button && ((Button) button).isDisabled()) {
            fail("pressed a disabled button: " + button.getName());
        }
        button.fire(new ChangeEvent());
    }

    private void frame() {
        if (screen != null) {
            screen.render(1 / 60f);
        }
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
}
