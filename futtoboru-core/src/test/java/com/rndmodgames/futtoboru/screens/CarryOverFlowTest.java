package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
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
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * CARRY-89b, headless: New Game > 1889-90 > "Carry on my 1888-89 career" > the v0.6.1 autumn save (in a temp saves
 * folder) > the game screen in 1889-90 as Preston, with the save's men, the 1888-89 League in History as the save
 * played it (the committee finished it), and a save of the carried career that loads back into the 1889-90 world.
 */
@Tag("slow")
class CarryOverFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;
    private static File folder;
    private static File previousFolder;
    private static String saveText;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        try (InputStream raw = CarryOverFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                saveText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        previousFolder = SaveLoadSystem.getGameFolder();
        folder = Files.createTempDirectory("futtoboru-carry").toFile();
        SaveLoadSystem.setGameFolder(folder);
        File saves = SaveLoadSystem.getSavesFolder();
        assertTrue(saves.mkdirs() || saves.isDirectory());
        Files.write(new File(saves, "autumn" + SaveLoadSystem.SAVE_EXTENSION).toPath(),
                saveText.getBytes(StandardCharsets.UTF_8));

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
    static void tearDown() throws IOException {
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
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> method.getReturnType() == boolean.class ? false
                        : method.getReturnType() == int.class ? 0 : method.getReturnType() == float.class ? 0f : null);
        return new Stage(new ScreenViewport(), batch);
    }

    private static String man(Player p) {
        return p.getPerson().getName() + " " + p.getPerson().getLastname() + " " + p.getPerson().getBirthDate();
    }

    private static String clubKey(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null && c.getDataId() != null ? c.getDataId() : String.valueOf(id);
    }

    private static String result(SaveGame game, Match m) {
        return m.getMatchDateTime().toLocalDate() + " " + clubKey(game, m.getHomeClubId()) + " " + m.getHomeGoals()
                + "-" + m.getAwayGoals() + " " + clubKey(game, m.getAwayClubId());
    }

    @Test
    void carryOnFromNewGameOpensThe1889GameAsPrestonWithTheSavesMenAndPlayedHistory() {
        // what the save holds
        LoadResult before = SaveCodec.decode(saveText);
        assertTrue(before.isLoaded(), before.toString());
        SaveGame save = before.getGame();
        Club savedClub = save.getCurrentClub();
        assertEquals("preston-north-end", savedClub.getDataId());
        Set<String> savedMen = new TreeSet<>();
        for (Player p : savedClub.getPlayers()) {
            savedMen.add(man(p));
        }
        Set<String> savedResults = new TreeSet<>();
        for (Match m : savedClub.getPlayedMatches()) {
            if (m.getHomeGoals() != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                savedResults.add(result(save, m));
            }
        }
        assertFalse(savedResults.isEmpty(), "the autumn save has played League matches");

        // New Game > the 1889-90 card offers both starts and says what a carry-on keeps
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        int index = -1;
        for (int i = 0; i < screen.seasonOptions().size(); i++) {
            if ("1889-90".equals(screen.seasonOptions().get(i).season().getDataId())) {
                index = i;
            }
        }
        assertTrue(index > 0, "1889-90 is offered after 1888-89");
        screen.pickSeasonAt(index);
        screen.buildStepNow(NewCareerScreen.SEASON, false);
        Group card1889 = screen.stage().getRoot().findActor("season-details"); // FIX-SEASON-YEARS
        assertNotNull(card1889.findActor("carry-on"), "Carry on my 1888-89 career");
        assertNotNull(card1889.findActor("carry-fresh"), "Fresh start");
        assertNotNull(card1889.findActor("carry-why"), "the why line");
        screen.pickSeasonAt(0);
        screen.buildStepNow(NewCareerScreen.SEASON, false);
        assertNull(((Group) screen.stage().getRoot().findActor("season-details")).findActor("carry-on"),
                "1888-89 has nothing to carry on");

        // Carry on > the picker lists the 1888-89 save > pick it > Carry on
        CarryOverSavePicker picker = screen.carryOnPicker(index, stage());
        screen.dispose();
        assertEquals(1, picker.saves().size(), "the one 1888-89 save");
        assertEquals("Preston North End", picker.saves().get(0).getClub());
        picker.pick(0);
        assertTrue(picker.carryOnNow(), "the carry-on went through");

        // the game screen in 1889-90 as Preston
        assertTrue(application.getScreen() instanceof MainGameScreen, "game screen: " + application.getScreen());
        SaveGame game = application.getSession().getGame();
        assertNotNull(game);
        assertEquals("1889-90", DatabaseLoader.getInstance().getStartSeason(), "the 1889-90 world");
        assertEquals(LocalDate.of(1889, 4, 1), game.getGameDate().toLocalDate());
        Club club = game.getCurrentClub();
        assertNotNull(club);
        assertEquals("preston-north-end", club.getDataId());
        Set<String> men = new TreeSet<>();
        for (Player p : club.getPlayers()) {
            men.add(man(p));
            assertEquals(club.getId(), p.getPerson().getCurrentClubId(), man(p));
        }
        // the save's men, no others (a man whose engagement ended at the rollover the committee played to may leave);
        // FIX-CARRYOVER: a squad left short at that rollover is filled by the committee (BUG-12, the "Came in" line of
        // the holiday letter), and those men are the club's too. Never a man of the new season's own squad.
        Set<String> committeeMen = new TreeSet<>();
        for (Player p : club.getPlayers()) {
            if (picker.carried().seasonEndSignings().contains(p.getPerson().getId())) {
                committeeMen.add(man(p));
            }
        }
        Set<String> strangers = new TreeSet<>(men);
        strangers.removeAll(savedMen);
        assertEquals(committeeMen, strangers, "only the save's men and the committee's season-end signings: " + men);
        assertTrue(picker.carried().releasedToFreeAgents().stream()
                .noneMatch(id -> club.getPlayers().stream().anyMatch(p -> id.equals(p.getId()))),
                "no man of the new season's own squad stays");
        assertTrue(men.size() >= 11, "an eleven of the save's men: " + men);
        assertEquals(save.getOwner().getLastname(), game.getOwner().getLastname(), "the save's secretary");

        // the 1888-89 League in History is the season as played: the save's results, finished by the committee
        Set<String> carriedResults = new TreeSet<>();
        int won = 0;
        int drawn = 0;
        int lost = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m.getHomeGoals() == null || m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH
                    || !m.getMatchDateTime().isBefore(LocalDateTime.of(1889, 5, 1, 0, 0))) {
                continue;
            }
            carriedResults.add(result(game, m));
            boolean home = club.getId().equals(m.getHomeClubId());
            int ours = home ? m.getHomeGoals() : m.getAwayGoals();
            int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
            won += ours > theirs ? 1 : 0;
            drawn += ours == theirs ? 1 : 0;
            lost += ours < theirs ? 1 : 0;
        }
        assertTrue(carriedResults.containsAll(savedResults), "the save's results are kept: " + savedResults);
        HistoryEntry league = null;
        for (HistoryEntry e : HistoryProvider.forGame(game, DatabaseLoader.getInstance().getGameData())) {
            if ("1888-89".equals(e.season) && !e.cup) {
                assertEquals(HistoryEntry.Source.PLAYED, e.source, "1888-89 as played, not the real table");
                league = e;
            }
        }
        assertNotNull(league, "1888-89 League in History");
        assertEquals(12, league.table.size());
        HistoryEntry.TableRow preston = null;
        for (HistoryEntry.TableRow row : league.table) {
            assertEquals(22, row.played, row.club + " played the whole season");
            if ("Preston North End".equals(row.club)) {
                preston = row;
            }
        }
        assertNotNull(preston);
        assertEquals(List.of(won, drawn, lost), List.of(preston.won, preston.drawn, preston.lost),
                "Preston's line is the matches the save played");

        // the new season runs from its own start: Preston's 1889-90 League fixtures from September 1889
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine engine = application.getGameEngine();
        engine.getAutosave().setEnabled(false);
        Match first = null;
        for (int step = 0; step < 300 && first == null; step++) {
            for (com.rndmodgames.futtoboru.data.Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            for (Match m : club.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && (first == null || m.getMatchDateTime().isBefore(first.getMatchDateTime()))) {
                    first = m;
                }
            }
        }
        assertNotNull(first, "1889-90 League fixtures for Preston");
        assertEquals(LocalDate.of(1889, 9, 7), first.getMatchDateTime().toLocalDate(), "the pack's first Saturday");
        int leagues1888 = 0;
        for (HistoryEntry e : HistoryProvider.forGame(game, DatabaseLoader.getInstance().getGameData())) {
            if ("1888-89".equals(e.season) && !e.cup) {
                assertEquals(HistoryEntry.Source.PLAYED, e.source);
                leagues1888++;
            }
        }
        assertEquals(1, leagues1888, "1888-89 League once, as played, after the new League is founded");

        // a save of the carried career loads back into the 1889-90 world
        LoadResult again = SaveCodec.decode(SaveCodec.encode(game, "carried", LocalDateTime.of(2026, 12, 4, 12, 0)));
        assertTrue(again.isLoaded(), again.toString());
        assertEquals("1889-90", DatabaseLoader.getInstance().getStartSeason(), "reloaded into 1889-90");
        assertEquals("preston-north-end", again.getGame().getCurrentClub().getDataId());
        assertEquals(club.getPlayers().size(), again.getGame().getCurrentClub().getPlayers().size());
    }

    @Test
    void aSaveThatWillNotLoadSaysWhyAndNeverCrashes() throws IOException {
        File broken = new File(folder, "broken" + SaveLoadSystem.SAVE_EXTENSION);
        Files.write(broken.toPath(), "not a save".getBytes(StandardCharsets.UTF_8));
        NewCareerBuilder builder = new NewCareerBuilder(application);
        com.rndmodgames.futtoboru.data.Season target = new com.rndmodgames.futtoboru.data.Season();
        target.setDataId("1889-90");
        target.setStartDate(LocalDateTime.of(1889, 4, 1, 4, 0));
        NewCareerBuilder.CarryOnException e = assertThrows(NewCareerBuilder.CarryOnException.class,
                () -> builder.carryOn(broken, target));
        assertEquals(NewCareerBuilder.CARRY_ERROR_LOAD, e.key());
        String message = CarryOverSavePicker.message(e);
        assertTrue(message.contains("broken.json"), message);
        assertFalse(message.contains("{0}"), message);
    }
}
