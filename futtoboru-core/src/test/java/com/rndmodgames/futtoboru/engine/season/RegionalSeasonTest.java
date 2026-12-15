package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.foreign.LeagueDepth;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ARG67-04: a headless world of the fictional Testland ({@code src/test/resources/regional/data}, the DC-01 pack plus
 * two regional bodies) plays its regional pyramids: the North League (its four clubs have squads) as a full league on
 * its federation's own April-June calendar, its AI matches on the instant result, to the end of its season; the South
 * League (no squads) names only, a seeded table. A save of the plain Testland pack (no regional data) gains the North
 * League on load, and a world with no regional data is left exactly as it was.
 */
@Tag("slow") // a Testland career played to midsummer, ~20 s
class RegionalSeasonTest {

    private static final long SEED = 1904L;
    private static final String SEASON = "1900";
    private static final String NORTH = "testland-north-league";
    private static final String SOUTH = "testland-south-league";
    private static final String BODY = "testland-north-fa";
    /** the federation's calendar opens on the first Saturday on or after 1 April 1900 */
    private static final LocalDate OPENING = LocalDate.of(1900, 4, 7);

    @AfterEach
    void reset() {
        GameData.setModsFolder(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aFullRegionalLeaguePlaysItsSeasonOnItsBodysCalendarAndANamesOnlyOneHasASeededTable() throws Exception {
        Futtoboru app = world("regional/data");
        SaveGame game = start(app);
        League north = Leagues.byDataId(game, NORTH);
        assertNotNull(north, "the North League is a league of the world");
        assertEquals(4, north.getLeagueClubs().size());
        assertEquals(BODY, north.getCalendarBody(), "on its federation's own calendar");
        assertEquals("testland-north", Leagues.pyramidOf(game, north));
        assertNull(Leagues.byDataId(game, SOUTH), "the South League lists no club with a squad: names only");
        for (String c : List.of("testland-moss", "testland-nash", "testland-orme", "testland-pike")) {
            assertNull(ClubArrivals.inGame(game, c), c + " is a name, not a club of the world");
        }
        assertEquals("testland-pyramid", Pyramids.ofCountry("testland"), "the country's pyramid is its national one");
        assertEquals(LeagueDepth.QUICK, LeagueDepth.of(NORTH, 1900), "AI matches on the instant result");
        assertEquals(LeagueDepth.FULL, LeagueDepth.of("testland-league", 1900));
        assertEquals(OPENING, firstFixture(north), "the first North fixture is on the federation's opening");
        assertTrue(firstFixture(Leagues.byDataId(game, "testland-league")).isBefore(OPENING),
                "the national league keeps the country's March opening");

        List<RegionalLeagues.Row> south = RegionalLeagues.namesOnlyTable(game, SOUTH, 1900);
        assertEquals(4, south.size());
        assertEquals(south, RegionalLeagues.namesOnlyTable(game, SOUTH, 1900), "seeded: the same table twice");
        assertEquals(List.of(), RegionalLeagues.namesOnlyTable(game, NORTH, 1900), "a held league has its own table");

        FuttoboruGameEngine engine = app.getGameEngine();
        while (!allPlayed(north) && game.getGameDate().toLocalDate().isBefore(LocalDate.of(1900, 7, 15))) {
            playDay(game, engine);
        }
        assertTrue(allPlayed(north), "every North club played its six matches by " + game.getGameDate());
        LocalDate last = null;
        for (Club c : north.getLeagueClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (isLeague(m) && (last == null || m.getMatchDateTime().toLocalDate().isAfter(last))) {
                    last = m.getMatchDateTime().toLocalDate();
                }
            }
        }
        assertTrue(!last.isAfter(LocalDate.of(1900, 6, 30)), "the season ends inside the federation's calendar: " + last);
    }

    @Test
    void anOlderSaveGainsItsRegionalLeagueOnLoad() throws Exception {
        Futtoboru app = world("testland/data");
        SaveGame old = start(app);
        assertNull(Leagues.byDataId(old, NORTH));
        String text = SaveCodec.encode(old, "before ARG67-04", old.getGameDate());
        app.getGameEngine().getAutosave().setEnabled(false);
        app.awaitAutosave();

        useMods("regional/data"); // the same pack, a later version with the regional pyramids
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        SaveGame game = r.getGame();
        for (String c : List.of("testland-ivy", "testland-jarrow", "testland-kirk", "testland-lowe")) {
            Club club = ClubArrivals.inGame(game, c);
            assertNotNull(club, c + " arrives");
            assertTrue(club.getPlayers().size() >= 11, c + " has a side: " + club.getPlayers().size());
        }
        assertNull(ClubArrivals.inGame(game, "testland-moss"), "the South League stays names only");
        assertEquals(1, waiting(game), "one creation script, for the North League");

        app.startLoadedGame(game);
        app.getScriptsManager().checkGameScripts();
        League north = Leagues.byDataId(game, NORTH);
        assertNotNull(north, "the North League is made on load day");
        assertEquals(4, north.getLeagueClubs().size());
        assertEquals(BODY, north.getCalendarBody());
        assertEquals(OPENING, firstFixture(north), "its season is the federation's 1900 season (not yet opened)");

        // loading it again changes nothing (the load stays idempotent)
        String again = SaveCodec.encode(game, "after", game.getGameDate());
        app.getGameEngine().getAutosave().setEnabled(false);
        app.awaitAutosave();
        LoadResult twice = SaveCodec.decode(again);
        assertTrue(twice.isLoaded(), twice.toString());
        assertEquals(0, waiting(twice.getGame()));
        assertNotNull(Leagues.byDataId(twice.getGame(), NORTH));
    }

    @Test
    void aLeagueThatExistsIsNeverReseededFromTheEdition() throws Exception {
        Futtoboru app = world("testland/data");
        SaveGame old = start(app);
        String text = SaveCodec.encode(old, "before ARG67-04", old.getGameDate());
        app.getGameEngine().getAutosave().setEnabled(false);
        app.awaitAutosave();
        useMods("regional/data");
        SaveGame game = SaveCodec.decode(text).getGame();
        app.startLoadedGame(game);
        app.getScriptsManager().checkGameScripts();
        League north = Leagues.byDataId(game, NORTH);
        assertNotNull(north);
        north.getLeagueClubs().remove(north.getLeagueClubs().size() - 1); // the league's own membership moved on
        int members = north.getLeagueClubs().size();
        // a division whose league exists (the player's, or any) is skipped: membership follows play, not the edition
        assertEquals(0, RegionalLeagues.joinOnLoad(game, DatabaseLoader.getInstance(), RandomSource.seeded(SEED)));
        assertEquals(members, Leagues.byDataId(game, NORTH).getLeagueClubs().size());
    }

    @Test
    void withoutRegionalDataNothingChanges() throws Exception {
        Futtoboru app = world("testland/data");
        SaveGame game = start(app);
        LocalDateTime at = game.getGameDate();
        String before = SaveCodec.encode(game, "plain", at);
        // the shipped core holds other countries' regional leagues (Argentina's, ARG67-07): none is this country's
        assertEquals(List.of(), RegionalLeagues.divisions(DatabaseLoader.getInstance().getGameData()).stream()
                .filter(d -> "testland".equals(d.country())).toList());
        assertEquals(0, RegionalLeagues.joinOnLoad(game, DatabaseLoader.getInstance(), RandomSource.seeded(SEED)));
        assertEquals(before, SaveCodec.encode(game, "plain", at), "the save is byte-identical");
        for (League l : Leagues.all(game)) {
            assertNull(l.getCalendarBody(), l.getName());
        }
        app.getGameEngine().getAutosave().setEnabled(false);
        app.awaitAutosave();
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static void useMods(String folder) throws Exception {
        GameData.setModsFolder(new File(RegionalSeasonTest.class.getClassLoader().getResource(folder).toURI()));
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru world(String folder) throws Exception {
        useMods(folder);
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        return app;
    }

    private static SaveGame start(Futtoboru app) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(SEASON);
        Country home = db.getCountryByDataId("testland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(home);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(List.of(home)).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("testland-ashby"))
                .ecsEngine(false).seed(SEED));
    }

    private static int waiting(SaveGame game) {
        int n = 0;
        for (BasicScript s : game.getGameScripts()) {
            if (s.getScriptType() != null && s.getScriptType() == BasicScript.LEAGUE_CREATION_SCRIPT
                    && !Boolean.TRUE.equals(s.getIsExecuted())) {
                n++;
            }
        }
        return n;
    }

    private static boolean isLeague(Match m) {
        return m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH;
    }

    private static LocalDate firstFixture(League league) {
        TreeSet<LocalDate> days = new TreeSet<>();
        for (Club c : league.getLeagueClubs()) {
            List<Match> all = new ArrayList<>(c.getScheduledMatches());
            all.addAll(c.getPlayedMatches());
            for (Match m : all) {
                if (isLeague(m) && m.getMatchDateTime() != null) {
                    days.add(m.getMatchDateTime().toLocalDate());
                }
            }
        }
        return days.isEmpty() ? null : days.first();
    }

    private static boolean allPlayed(League league) {
        for (Club c : league.getLeagueClubs()) {
            if (c.getPlayedMatches().stream().filter(RegionalSeasonTest::isLeague).count() < 6) {
                return false;
            }
        }
        return true;
    }

    private static void playDay(SaveGame game, FuttoboruGameEngine engine) {
        LocalDate before = game.getGameDate().toLocalDate();
        for (int press = 0; press < 8; press++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (game.getGameDate().toLocalDate().isAfter(before)) {
                return;
            }
        }
        throw new IllegalStateException(before + ": the day did not move");
    }
}
