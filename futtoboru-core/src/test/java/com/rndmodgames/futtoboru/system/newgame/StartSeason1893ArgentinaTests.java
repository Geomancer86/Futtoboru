package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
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

/**
 * PACK-AR93 (PACKS_ROADMAP item 3, D43 calendar-year seasons): New Game offers Argentina 1893 (the {@code season-1893}
 * start pack). A career started there has the five clubs of the Argentine Association Football League, each able to
 * field eleven (generated fill, D65), its league fixtures from the pack's country calendar (opens on or after Sunday
 * 23 April 1893), and the season plays through to December with the 1893 table in the history screens as played.
 */
@Tag("slow")
class StartSeason1893ArgentinaTests extends BaseTest {

    private static final long SEED = 1893L;
    private static final String SEASON = "1893";
    private static final String EDITION = "argentine-primera-division-1893";

    static List<String> startable;
    static LocalDateTime gameStart;
    static List<String> members = new ArrayList<>();
    static Map<String, Integer> shortSquads = new LinkedHashMap<>();
    static LocalDateTime firstLeagueMatch;
    static int leagueMatchesPlayed;
    static int finalRows;
    static String champion;
    static HistoryEntry played1893;
    static LocalDateTime reached;
    static String edition1894;
    static LocalDateTime first1894;
    static int played1894;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, SEASON + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(SEASON, db.getStartSeason(), "the world is built for " + SEASON);
        startable = new ArrayList<>(db.getGameData().startableSeasons());
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        gameStart = game.getGameStartDate();
        CompetitionEdition edition = null;
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (EDITION.equals(e.getDataId())) {
                    edition = e;
                }
            }
        }
        assertNotNull(edition, EDITION + " is in the career");
        java.util.Set<Long> ids = new java.util.HashSet<>(edition.getParticipantClubsIds());
        for (Long id : edition.getParticipantClubsIds()) {
            Club club = game.getClubById(id);
            members.add(club == null ? "#" + id : club.getDataId());
            if (club == null || club.getPlayers().size() < 11) {
                shortSquads.put(club == null ? "#" + id : club.getDataId(), club == null ? 0 : club.getPlayers().size());
            }
        }

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1894, 5, 15);
        for (int step = 0; step < 700 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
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
            if (firstLeagueMatch == null) {
                firstLeagueMatch = firstLeagueMatch(game, ids);
            }
        }
        reached = game.getGameDate();
        for (Club c : game.getAllClubs()) {
            if (ids.contains(c.getId())) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && c.getId().equals(m.getHomeClubId())) {
                        if (m.getMatchDateTime().getYear() == 1893) {
                            leagueMatchesPlayed++;
                        } else {
                            played1894++;
                        }
                    }
                }
                for (Match m : c.getScheduledMatches()) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && m.getMatchDateTime().getYear() == 1894
                            && (first1894 == null || m.getMatchDateTime().isBefore(first1894))) {
                        first1894 = m.getMatchDateTime();
                    }
                }
                for (Match m : c.getPlayedMatches()) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && m.getMatchDateTime().getYear() == 1894
                            && (first1894 == null || m.getMatchDateTime().isBefore(first1894))) {
                        first1894 = m.getMatchDateTime();
                    }
                }
            }
        }
        for (com.rndmodgames.futtoboru.data.League l : game.getMainAuthority().getLeagues()) {
            if ("argentina".equals(l.getCountryDataId())) {
                for (CompetitionEdition e : l.getEditions()) {
                    if (e != edition && e.getName() != null && e.getName().contains("1894")) {
                        edition1894 = e.getName();
                    }
                }
            }
        }
        finalRows = edition.getFinalStandings().size();
        champion = edition.getChampionsId() == null ? null : game.getClubById(edition.getChampionsId()).getDataId();
        for (HistoryEntry e : HistoryProvider.forGame(game, db.getGameData())) {
            if (SEASON.equals(e.season) && e.source == HistoryEntry.Source.PLAYED && !e.cup) {
                played1893 = e;
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static LocalDateTime firstLeagueMatch(SaveGame game, java.util.Set<Long> ids) {
        LocalDateTime first = null;
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && ids.contains(m.getHomeClubId())
                            && (first == null || m.getMatchDateTime().isBefore(first))) {
                        first = m.getMatchDateTime();
                    }
                }
            }
        }
        return first;
    }

    @Test
    void newGameOffersArgentina1893() {
        assertTrue(startable.contains(SEASON), "startable: " + startable);
        assertEquals(LocalDateTime.of(1893, 1, 1, 4, 0), gameStart);
    }

    @Test
    void theFiveClubsOf1893FieldEleven() {
        assertEquals(List.of("lomas-athletic", "flores-athletic", "quilmes-club", "buenos-aires-english-high-school",
                "buenos-aires-and-rosario-railway"), members);
        assertTrue(shortSquads.isEmpty(), "short in 1893: " + shortSquads);
    }

    @Test
    void theLeagueOpensOnTheCountryCalendar() {
        assertNotNull(firstLeagueMatch, "1893 league fixtures");
        assertTrue(!firstLeagueMatch.toLocalDate().isBefore(LocalDate.of(1893, 4, 23)),
                "not before 23 April 1893: " + firstLeagueMatch);
        assertTrue(firstLeagueMatch.toLocalDate().isBefore(LocalDate.of(1893, 5, 1)), "opens in April: " + firstLeagueMatch);
    }

    @Test
    void theSeasonPlaysThroughToHistory() {
        assertTrue(!reached.toLocalDate().isBefore(LocalDate.of(1894, 5, 15)), "the year played through: " + reached);
        assertTrue(leagueMatchesPlayed >= 20, "league matches played: " + leagueMatchesPlayed);
        assertEquals(5, finalRows, "the 1893 final table");
        assertNotNull(champion, "1893 champions");
        assertNotNull(played1893, "1893 in the history screens as played");
        assertEquals(1893, played1893.startYear);
        assertEquals(5, played1893.table.size());
    }

    @Test
    void theNextCalendarYearOpensInApril() {
        assertNotNull(edition1894, "the 1894 season is drawn at the calendar-year rollover");
        assertNotNull(first1894, "1894 league fixtures");
        assertTrue(!first1894.toLocalDate().isBefore(LocalDate.of(1894, 4, 23)), "not before 23 April 1894: " + first1894);
        assertTrue(played1894 > 0, "the 1894 season is being played by mid-May");
    }
}
