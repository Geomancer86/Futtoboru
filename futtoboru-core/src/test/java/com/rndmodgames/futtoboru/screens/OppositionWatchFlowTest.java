package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * OPP-WATCH (D46): on the real game screen, headless, on the v0.6.1 save: the hub's step 1 card offers to send a man
 * to watch Preston's opponent play first, with the fare; a press books it and the card says he is on his way; once
 * their match is played the card shows his line, with every text filled in and the eleven still rated.
 */
@Tag("slow")
class OppositionWatchFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        // POST-01: a forced seed, so a frozen or waterlogged ground never postpones a match at random (tests that sweep seeds call setSeed)
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = OppositionWatchFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();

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
    }

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    /** Preston's first match to come whose opponent plays a match before it (from the save's fixtures) */
    private static Match watchable(Club club, LocalDate today) {
        List<Match> ms = new ArrayList<>(club.getScheduledMatches());
        ms.removeIf(m -> m == null || m.getMatchDateTime() == null || m.getHomeClubId() == null
                || m.getAwayClubId() == null || Boolean.TRUE.equals(m.getIsPlayed()));
        ms.sort(Comparator.comparing(Match::getMatchDateTime));
        for (Match m : ms) {
            if (OppositionWatch.target(game, club, m, today) != null) {
                return m;
            }
        }
        return null;
    }

    @Test
    void sendAManFromTheOtherSideAndReadHisLine() {
        Club preston = game.getCurrentClub();
        LocalDate today = game.getGameDate().toLocalDate();
        Match match = watchable(preston, today);
        assertNotNull(match, "a later fixture whose opponent plays first");
        Club opp = OppositionWatch.opponentOf(game, preston, match);
        Match watched = OppositionWatch.target(game, preston, match, today);
        BigDecimal balance = preston.getClubBalance();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            press(find(screen, MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.OTHER_SIDE.name()));
            frame(screen);
            assertNotNull(find(screen, MatchPreviewScreenTable.OPPOSITION_NAME), "the card");
            String offer = lineText(screen);
            assertEquals(OppositionData.render(OppositionData.watchLine(
                    OppositionWatch.plan(game, preston, match, game.getGameDate(), application.random()), opp,
                    id -> game.getClubById(id) != null ? game.getClubById(id).getName() : null)), offer);
            assertTrue(offer.contains(game.getClubById(opp.getId().equals(watched.getHomeClubId())
                    ? watched.getAwayClubId() : watched.getHomeClubId()).getName()), "names their match: " + offer);
            Button send = find(screen, MatchPreviewScreenTable.WATCH_SEND_NAME + "0");
            assertNotNull(send, "a man to send");
            assertFalse(send.isDisabled());

            press(send);
            frame(screen);
            OppositionWatchTrip trip = OppositionWatch.tripFor(game, preston.getId(), match.getId());
            assertNotNull(trip, "he is sent");
            assertTrue(preston.getClubBalance().compareTo(balance) < 0, "the fare is paid");
            assertNotNull(find(screen, MatchPreviewScreenTable.OPPOSITION_NAME), "still on the card");
            assertNull(find(screen, MatchPreviewScreenTable.WATCH_SEND_NAME + "0"), "nobody more to send");
            assertTrue(lineText(screen).startsWith(LanguageModLoader.getValue("perceive_role_" + trip.getRole())),
                    "on his way: " + lineText(screen));

            // their match is played: he saw them; the card, opened again, shows his line
            TeamSheet sheet = new TeamSheet(opp.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
            for (int i = 0; i < 11; i++) {
                sheet.setPlayerId(i, opp.getPlayers().get(i).getId());
            }
            if (opp.getId().equals(watched.getHomeClubId())) {
                watched.setHomeSheet(sheet);
            } else {
                watched.setAwaySheet(sheet);
            }
            watched.setHomeGoals(1);
            watched.setAwayGoals(1);
            watched.setIsPlayed(true);
            OppositionWatch.resolve(game, game.getGameDate(), application.random());
            assertTrue(trip.isSeen());
            assertTrue(menu.goBack(), "Back closes the card");
            frame(screen);
            press(find(screen, MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.OTHER_SIDE.name()));
            frame(screen);
            String seen = lineText(screen);
            assertFalse(seen.contains("opp_") || seen.contains("{"), seen);
            assertTrue(seen.contains("\""), "his own words: " + seen);
            assertTrue(countStars((Group) find(screen, MatchPreviewScreenTable.OPPOSITION_NAME)) >= 11,
                    "their eleven still rated");
        } finally {
            game.getOppositionWatches().clear();
            preston.setClubBalance(balance);
            watched.setIsPlayed(null);
            watched.setHomeGoals(null);
            watched.setAwayGoals(null);
            screen.dispose();
        }
    }

    /**
     * Findability: on a match whose opponent plays nothing first (match day), the hub's step 1 points at a later
     * fixture a man can be sent ahead for, and the card lists the nearest such fixtures with a Send button each.
     */
    @Test
    void sendAheadFromTheListOfLaterFixtures() {
        Club preston = game.getCurrentClub();
        java.time.LocalDateTime kept = game.getGameDate();
        BigDecimal balance = preston.getClubBalance();
        Match match = null;
        List<Match> ms = new ArrayList<>(preston.getScheduledMatches());
        ms.removeIf(m -> m == null || m.getMatchDateTime() == null || m.getHomeClubId() == null
                || m.getAwayClubId() == null || Boolean.TRUE.equals(m.getIsPlayed()));
        ms.sort(Comparator.comparing(Match::getMatchDateTime));
        for (Match m : ms) {
            LocalDate day = m.getMatchDateTime().toLocalDate();
            if (OppositionWatch.target(game, preston, m, day) == null
                    && !OppositionWatch.options(game, preston, day, m, 3).isEmpty()) {
                match = m;
                break;
            }
        }
        assertNotNull(match, "a match with nothing to watch first, and later fixtures that have");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        List<OppositionWatch.Option> options = OppositionWatch.options(game, preston,
                game.getGameDate().toLocalDate(), match, 3);
        application.getSession().navigation().reset();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            VisLabel hint = find(screen, MatchPreviewScreenTable.WATCH_HINT_NAME);
            assertNotNull(hint, "the hub points at a trip to make");
            assertTrue(hint.getText().toString().contains(options.get(0).opponent().getName()),
                    hint.getText().toString());

            press(find(screen, MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.OTHER_SIDE.name()));
            frame(screen);
            assertEquals(LanguageModLoader.getValue("opp_watch_nothing"), lineText(screen), "this one: nothing");
            assertNull(find(screen, MatchPreviewScreenTable.WATCH_SEND_NAME + "0"));
            for (int i = 0; i < options.size(); i++) {
                VisLabel row = find(screen, MatchPreviewScreenTable.WATCH_OPTION_NAME + i);
                assertNotNull(row, "row " + i);
                String text = row.getText().toString();
                assertTrue(text.contains(options.get(i).opponent().getName()), text);
                assertFalse(text.contains("{") || text.contains("opp_"), text);
            }
            assertNull(find(screen, MatchPreviewScreenTable.WATCH_OPTION_NAME + options.size()), "three at most");

            press(find(screen, MatchPreviewScreenTable.WATCH_OPTION_SEND_NAME + "0"));
            frame(screen);
            OppositionWatchTrip trip = OppositionWatch.tripFor(game, preston.getId(), options.get(0).ours().getId());
            assertNotNull(trip, "sent ahead, through the same send");
            assertEquals(options.get(0).target().getId(), trip.getWatchedMatch());
            assertEquals(options.get(0).fare(), trip.getFarePence());
            assertEquals(0, balance.subtract(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(
                    trip.getFarePence())).compareTo(preston.getClubBalance()), "the fare is paid");
            assertNotNull(find(screen, MatchPreviewScreenTable.OPPOSITION_NAME), "still on the card");
            VisLabel first = find(screen, MatchPreviewScreenTable.WATCH_OPTION_NAME + "0");
            if (first != null) {
                assertFalse(first.getText().toString().equals(
                        OppositionData.render(OppositionData.optionLine(options.get(0), id -> game.getClubById(id)
                                .getName()))), "the fixture sent for leaves the list");
            }
        } finally {
            game.getOppositionWatches().clear();
            preston.setClubBalance(balance);
            game.setGameDate(kept);
            screen.dispose();
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Actor> T find(MainGameScreen screen, String name) {
        return (T) screen.stage().getRoot().findActor(name);
    }

    private static String lineText(MainGameScreen screen) {
        VisLabel l = find(screen, MatchPreviewScreenTable.WATCH_LINE_NAME);
        assertNotNull(l, "the watcher's line");
        return l.getText().toString();
    }

    private static int countStars(Group group) {
        List<Actor> all = new ArrayList<>();
        collect(group, all);
        int n = 0;
        for (Actor a : all) {
            if (a instanceof com.rndmodgames.futtoboru.tables.recruitment.StarRating) {
                n++;
            }
        }
        return n;
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group) {
                collect((Group) child, out);
            }
        }
    }

    private static void press(Button button) {
        assertNotNull(button);
        if (!button.isDisabled()) {
            button.fire(new ChangeEvent());
        }
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }
}
