package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-7 (D71 Q1): New Game offers Argentina 1891 (the {@code season-1891} start pack): the first league, Alexander
 * Lamont's Argentine Association Football League, five clubs, one season. A career started there has the five clubs,
 * each with sixteen men or more and no wages (the body is strictly amateur); the 1891 league plays to its end; the
 * body was dissolved, so on 1 January 1892 the league lapses (a letter says why) and no 1892 season is drawn, the
 * clubs play friendlies; on 21 February 1893 the 1893 league is founded by its data (LeagueFoundingDay) with the five
 * founders of the 1893 pack, their own men, and its 1893 season opens on Argentina's calendar.
 */
@Tag("slow")
class StartSeason1891ArgentinaTests extends BaseTest {

    private static final long SEED = 1891L;
    private static final String SEASON = "1891";
    private static final String EDITION = "argentine-first-league-1891";
    private static final List<String> FOUNDERS_1893 = List.of("lomas-athletic", "flores-athletic", "quilmes-club",
            "buenos-aires-english-high-school", "buenos-aires-and-rosario-railway");

    static List<String> startable;
    static LocalDateTime gameStart;
    static List<String> members = new ArrayList<>();
    static Map<String, Integer> squads = new LinkedHashMap<>();
    static Map<String, String> paid = new LinkedHashMap<>();
    static Map<String, Boolean> strict = new LinkedHashMap<>();
    static LocalDateTime firstLeagueMatch;
    static int leagueMatches1891;
    static int finalRows;
    static String champion;
    static boolean lapsed;
    static Integer lapsedYear;
    static boolean dissolvedLetter;
    static int leagueMatches1892;
    static int friendlies1892;
    static String foundedLeague;
    static LocalDate foundedLetterDay;
    static List<String> founders1893 = new ArrayList<>();
    static Map<String, Integer> founderSquads = new LinkedHashMap<>();
    static LocalDateTime first1893;
    static int leagueMatches1893;
    static LocalDateTime reached;
    static boolean worldHadLomasBeforeFounding;
    // FIX-ARG-DOUBLE: the 1893 league is founded once, plays once a day per club, and no league is left empty
    static List<String> liveLeagues1893 = new ArrayList<>();
    static List<String> doubled1893 = new ArrayList<>();
    static int foundedLetters;
    static final List<String> noClubsErrors = new ArrayList<>();
    static final com.rndmodgames.futtoboru.system.Log.ErrorListener LISTENER = (category, tag, message, error) -> {
        if (message != null && message.contains("has no clubs")) {
            noClubsErrors.add(message);
        }
    };

    @BeforeAll
    static void start() {
        com.rndmodgames.futtoboru.system.Log.addErrorListener(LISTENER);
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
                .club(db.getClubByDataId("st-andrews-athletic-ar")).seed(SEED));
        gameStart = game.getGameStartDate();
        CompetitionEdition edition = null;
        League league1891 = null;
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (EDITION.equals(e.getDataId())) {
                    edition = e;
                }
            }
        }
        assertNotNull(edition, EDITION + " is in the career");
        Set<Long> ids = new java.util.HashSet<>(edition.getParticipantClubsIds());
        LocalDate day = gameStart.toLocalDate();
        for (Long id : edition.getParticipantClubsIds()) {
            Club club = game.getClubById(id);
            members.add(club.getDataId());
            squads.put(club.getDataId(), club.getPlayers().size());
            strict.put(club.getDataId(), Amateurism.strict(game, club, day));
            for (PlayerContract pc : club.getPlayerContracts()) {
                if (pc.getWeeklyWage() != null && pc.getWeeklyWage().signum() > 0) {
                    paid.put(club.getDataId(), String.valueOf(pc.getWeeklyWage()));
                }
            }
        }
        worldHadLomasBeforeFounding = has(game, "lomas-athletic");

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1893, 6, 1);
        for (int step = 0; step < 2500 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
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
                firstLeagueMatch = firstLeagueMatch(game, ids, 1891);
            }
            if (game.getGameDate().toLocalDate().isBefore(LocalDate.of(1893, 2, 21))
                    && has(game, "lomas-athletic")) {
                worldHadLomasBeforeFounding = true;
            }
        }
        reached = game.getGameDate();
        for (League l : game.getMainAuthority().getLeagues()) {
            if ("argentine-first-league".equals(l.getDataId())) {
                league1891 = l;
            }
        }
        assertNotNull(league1891, "the 1891 league is in the career");
        lapsed = league1891.isLapsed();
        lapsedYear = league1891.getLapsedYear();
        finalRows = edition.getFinalStandings().size();
        champion = edition.getChampionsId() == null ? null : game.getClubById(edition.getChampionsId()).getDataId();
        Set<Long> seen = new java.util.HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c.getCountry() == null || !"argentina".equals(c.getCountry().getDataId())) {
                continue; // the Scottish and Irish Leagues play in the world too (AI only)
            }
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() == null || !seen.add(m.getId())) {
                    continue;
                }
                int year = m.getMatchDateTime().getYear();
                if (m.getMatchType() == Match.LEAGUE_MATCH) {
                    if (year == 1891) {
                        leagueMatches1891++;
                    } else if (year == 1892) {
                        leagueMatches1892++;
                    } else if (year == 1893) {
                        leagueMatches1893++;
                    }
                } else if (year == 1892 && m.getMatchType() == Match.FRIENDLY_MATCH) {
                    friendlies1892++;
                }
            }
        }
        for (Message m : game.getAllMessages()) {
            if (m == null) {
                continue;
            }
            if (AuthorityManager.MSG_LEAGUE_DISSOLVED.equals(m.getMessageType())) {
                dissolvedLetter = true;
            }
        }
        for (League l : game.getMainAuthority().getLeagues()) {
            if ("argentine-primera-division".equals(l.getDataId())) {
                foundedLeague = l.getName();
                CompetitionEdition first = l.getEditions().get(0);
                for (Long id : first.getParticipantClubsIds()) {
                    Club club = game.getClubById(id);
                    founders1893.add(club.getDataId());
                    founderSquads.put(club.getDataId(), club.getPlayers().size());
                }
                first1893 = firstLeagueMatch(game, new java.util.HashSet<>(first.getParticipantClubsIds()), 1893);
            }
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && LeagueFoundingDay.MSG_FOUNDED.equals(m.getMessageType()) && m.getMessageTime() != null) {
                foundedLetterDay = m.getMessageTime().toLocalDate();
                if (m.getTitle() != null && m.getTitle().contains("Argentine")) {
                    foundedLetters++;
                }
            }
        }
        liveLeagues1893 = ArgentinaOneLeagueTests.argentineLeagues(game);
        ArgentinaOneLeagueTests.leagueMatchesPerClubDay(game, doubled1893);
    }

    @AfterAll
    static void finish() {
        com.rndmodgames.futtoboru.system.Log.removeErrorListener(LISTENER);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static boolean has(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return true;
            }
        }
        return false;
    }

    private static LocalDateTime firstLeagueMatch(SaveGame game, Set<Long> ids, int year) {
        LocalDateTime first = null;
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && ids.contains(m.getHomeClubId()) && m.getMatchDateTime().getYear() == year
                            && (first == null || m.getMatchDateTime().isBefore(first))) {
                        first = m.getMatchDateTime();
                    }
                }
            }
        }
        return first;
    }

    @Test
    void newGameOffersArgentina1891() {
        assertTrue(startable.contains(SEASON), "startable: " + startable);
        assertEquals(LocalDateTime.of(1891, 1, 1, 4, 0), gameStart);
    }

    @Test
    void theFiveClubsOf1891HaveSixteenMenAndNoWages() {
        assertEquals(List.of("st-andrews-athletic-ar", "old-caledonians", "buenos-aires-and-rosario-railway",
                "buenos-aires-football-club", "belgrano-football-club"), members);
        for (Map.Entry<String, Integer> e : squads.entrySet()) {
            assertTrue(e.getValue() >= 16, e.getKey() + " has " + e.getValue() + " men");
        }
        assertTrue(paid.isEmpty(), "amateur clubs pay no wage: " + paid);
        assertFalse(strict.containsValue(false), "the 1891 body is strictly amateur: " + strict);
        assertFalse(worldHadLomasBeforeFounding, "the 1893 founders enter with their league, not before");
    }

    @Test
    void the1891LeaguePlaysToItsEnd() {
        assertNotNull(firstLeagueMatch, "1891 league fixtures");
        assertFalse(firstLeagueMatch.toLocalDate().isBefore(LocalDate.of(1891, 4, 12)),
                "not before 12 April 1891: " + firstLeagueMatch);
        assertEquals(20, leagueMatches1891, "a double round robin of five clubs");
        assertEquals(5, finalRows, "the 1891 final table");
        assertNotNull(champion, "1891 champions");
    }

    @Test
    void in1892TheLeagueLapsedAndTheClubsPlayFriendlies() {
        assertTrue(lapsed, "the 1891 league lapses with its dissolved body");
        assertEquals(1892, lapsedYear);
        assertTrue(dissolvedLetter, "the inbox says why there is no championship");
        assertEquals(0, leagueMatches1892, "no league in 1892");
        assertTrue(friendlies1892 > 0, "friendlies in 1892");
    }

    @Test
    void the1893LeagueIsFoundedOnItsDayWithItsFounders() {
        assertTrue(!reached.toLocalDate().isBefore(LocalDate.of(1893, 6, 1)), "played to June 1893: " + reached);
        assertNotNull(foundedLeague, "the 1893 league is in the career");
        assertEquals(LocalDate.of(1893, 2, 21), foundedLetterDay, "founded on 21 February 1893");
        assertEquals(new TreeSet<>(FOUNDERS_1893), new TreeSet<>(founders1893));
        for (Map.Entry<String, Integer> e : founderSquads.entrySet()) {
            assertTrue(e.getValue() >= 11, e.getKey() + " has " + e.getValue() + " men");
        }
        assertNotNull(first1893, "1893 league fixtures");
        assertFalse(first1893.toLocalDate().isBefore(LocalDate.of(1893, 4, 23)), "not before 23 April: " + first1893);
        assertTrue(leagueMatches1893 > 0, "the 1893 season is being played by June");
    }

    @Test
    void oneArgentineLeagueFromTheFoundingDayIntoJune1893() {
        assertEquals(1, liveLeagues1893.size(), "Argentine leagues in play, June 1893: " + liveLeagues1893);
        assertEquals(1, foundedLetters, "the 1893 league is founded once");
        assertTrue(doubled1893.isEmpty(), "two league matches a day: " + doubled1893);
        assertTrue(noClubsErrors.isEmpty(), "a league without clubs: " + noClubsErrors);
    }
}
