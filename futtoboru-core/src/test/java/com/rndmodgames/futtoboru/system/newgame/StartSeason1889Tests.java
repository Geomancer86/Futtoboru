package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * START-89 (producer 4 Dec, SEASON_PACKS.md D-2 B for 1889-90): New Game offers 1889-90 next to 1888-89 (the
 * {@code season-1889-90} pack's {@code startSeasons}), and a career started there as Preston plays like an 1888-89
 * start: a game date in 1889, the 12 League members of 1889-90, 132 League fixtures from the first Saturday of the
 * pack's calendar, every club able to field eleven men, 1888-89 (champion Preston) as finished history, and a save
 * that loads back into the 1889-90 world.
 */
@Tag("slow")
class StartSeason1889Tests extends BaseTest {

    private static final long SEED = 1889L;
    private static final String SEASON = "1889-90";

    static Futtoboru app;
    static SaveGame game;
    static Map<Long, Match> league = new LinkedHashMap<>();

    @BeforeAll
    static void startAndPlayToTheFixtures() {
        app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1889-90 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(SEASON, db.getStartSeason(), "the world is built for 1889-90");
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("preston-north-end")).seed(SEED));
        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 400 && league.isEmpty(); step++) {
            readDraws();
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            collectLeague();
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static void readDraws() {
        for (Message m : game.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                m.setIsRead(true);
                m.setIsMandatory(false);
            }
        }
    }

    private static void collectLeague() {
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                        league.put(m.getId(), m);
                    }
                }
            }
        }
    }

    @Test
    void newGameOffersBothStartSeasons() {
        List<String> ids = new ArrayList<>();
        for (String id : DatabaseLoader.getInstance().getGameData().startableSeasons()) {
            ids.add(id);
        }
        assertEquals(List.of("1888-89", SEASON, "1890-91", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26", "1965-66", "1893", "1891", "1965", "1890"), ids); // PACK-92, PACK-98, PACK-05, PACK-19, PACK-25, PACK-AR93
    }

    @Test
    void theCareerStartsIn1889AtPreston() {
        assertEquals(LocalDateTime.of(1889, 4, 1, 4, 0), game.getGameStartDate());
        assertNotNull(game.getCurrentClub());
        assertEquals("preston-north-end", game.getCurrentClub().getDataId());
        assertEquals("1889", game.getWorld().get(WorldOptions.START_SEASON));
    }

    @Test
    void theLeagueHasTwelveClubsAnd132FixturesFromSeptember1889() {
        CompetitionEdition edition = null;
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (("football-league-" + SEASON).equals(e.getDataId())) {
                    edition = e;
                }
            }
        }
        assertNotNull(edition, "the 1889-90 League edition is the start edition");
        assertEquals(12, edition.getParticipantClubsIds().size());
        assertEquals(132, league.size(), "12 clubs, double round robin");
        LocalDateTime first = null;
        for (Match m : league.values()) {
            first = first == null || m.getMatchDateTime().isBefore(first) ? m.getMatchDateTime() : first;
        }
        assertEquals(1889, first.getYear());
        assertEquals(DayOfWeek.SATURDAY, first.getDayOfWeek());
        assertEquals(7, first.getDayOfMonth(), "the pack's calendar: on or after 7 September");
    }

    @Test
    void everyClubFieldsEleven() {
        for (Club c : game.getAllClubs()) {
            assertTrue(c.getPlayers().size() >= 11, c.getDataId() + " has " + c.getPlayers().size() + " men");
        }
    }

    @Test
    void the1888_89SeasonIsHistoryWithPrestonChampions() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        HistoryEntry champions = null;
        for (HistoryEntry e : HistoryProvider.winners(HistoryProvider.forGame(game, data))) {
            if ("1888-89".equals(e.season) && !e.cup) {
                champions = e;
            }
        }
        assertNotNull(champions, "1888-89 League shown as history");
        assertEquals(HistoryEntry.Source.REFERENCE, champions.source);
        assertEquals("Preston North End", champions.winner);
    }

    @Test
    void aSaveLoadsBackIntoThe1889World() {
        String text = SaveCodec.encode(game, "start-89", game.getGameDate());
        DatabaseLoader.chooseStartSeason(null); // as after a restart: the save says which season to build
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), "loaded: " + loaded);
        assertEquals(SEASON, DatabaseLoader.getInstance().getStartSeason());
        assertNotNull(DatabaseLoader.getInstance().getSeasonByDataId(SEASON));
        assertNull(DatabaseLoader.getInstance().getSeasonByDataId("1888-89"), "1888-89 is history, not start state");
    }
}
