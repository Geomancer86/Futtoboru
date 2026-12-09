package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-COMPANION-SEASON (D31): in an Argentina 1965 career (1 January 1965) with England and Scotland ticked, the
 * British countries join on their own pack's season start (1965-66: 1 April 1965). Before it their clubs play nothing
 * (the producer's playtest had an "FA Cup 1964-65" open its qualifying rounds in January 1965); from it the 1965-66
 * leagues and cups run on their own calendar, AI clubs alike. An England 1965-66 start is unchanged.
 */
@Tag("slow")
class FixCompanionSeasonTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final LocalDate JOINS = LocalDate.of(1965, 4, 1); // season-1965-66 `start`

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru app;

    private static SaveGame start(String seasonId, String home, String clubId, List<String> countryIds) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        assertNotNull(season);
        Country country = db.getCountryByDataId(home);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(country);
        List<Country> selected = new ArrayList<>();
        for (String id : countryIds) {
            selected.add(db.getCountryByDataId(id));
        }
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(country)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .seed(SEED));
    }

    private static boolean british(Club c) {
        return c != null && c.getCountry() != null
                && ("england".equals(c.getCountry().getDataId()) || "scotland".equals(c.getCountry().getDataId()));
    }

    private static Competition cup(SaveGame game, String dataId) {
        for (Competition c : game.getAllCups()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    /** a British competitive match (league or cup) known today, or null */
    private static Match britishCompetitive(SaveGame game) {
        for (Club c : game.getAllClubs()) {
            if (!british(c)) {
                continue;
            }
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m != null && m.getMatchType() != null && m.getMatchType() != Match.FRIENDLY_MATCH) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    @Test
    void britainJoinsOnItsOwnSeasonDayThenPlaysItsNineteenSixtyFiveSixtySix() {
        SaveGame game = start("1965", "argentina", "boca-juniors", List.of("argentina", "england", "scotland"));
        assertEquals(LocalDate.of(1965, 1, 1), game.getGameDate().toLocalDate());
        assertTrue(game.getAllClubs().stream().anyMatch(c -> "liverpool".equals(c.getDataId())),
                "the British clubs are in the world from day one");
        assertNull(cup(game, "fa-cup"), "no FA Cup before England's 1965-66 season");
        assertNull(Leagues.byDataId(game, "football-league"), "no First Division before its season");

        LocalDateTime day = game.getGameDate();
        LocalDate end = LocalDate.of(1965, 9, 30);
        while (day.toLocalDate().isBefore(end)) {
            day = day.plusDays(1);
            game.setGameDate(day);
            app.getScriptsManager().checkGameScripts();
            app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
            if (day.toLocalDate().isBefore(JOINS)) {
                Match m = britishCompetitive(game);
                assertNull(m, day.toLocalDate() + ": a British match before the season day: " + m);
                assertNull(cup(game, "fa-cup"), day.toLocalDate() + ": an FA Cup before the season day");
            }
            for (Competition c : game.getAllCups()) {
                for (CompetitionEdition e : c.getEditions()) {
                    assertFalse(e.getName() != null && e.getName().contains("1964-65") && c.getCountryId() != null
                            && !"argentina".equals(countryOf(c)), day.toLocalDate() + ": " + e.getName());
                }
            }
        }

        Competition fa = cup(game, "fa-cup");
        assertNotNull(fa, "the FA Cup on its 1965-66 calendar");
        CompetitionEdition edition = fa.getEditions().stream()
                .filter(e -> e.getStartDate() != null).findFirst().orElse(null);
        assertNotNull(edition);
        assertEquals("1965-66 FA Cup", edition.getName());
        assertTrue(edition.getParticipantClubsIds().size() > 100, "its entrants: " + edition.getParticipantClubsIds());

        League first = Leagues.byDataId(game, "football-league");
        assertNotNull(first, "the First Division exists from its season");
        assertEquals(22, first.getLeagueClubs().size());
        LocalDate opening = null;
        for (Club c : first.getLeagueClubs()) { // AI clubs alike
            LocalDate own = null;
            for (List<Match> list : List.of(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                        LocalDate d = m.getMatchDateTime().toLocalDate();
                        own = own == null || d.isBefore(own) ? d : own;
                    }
                }
            }
            assertNotNull(own, c.getDataId() + " has First Division fixtures");
            opening = opening == null || own.isBefore(opening) ? own : opening;
        }
        assertFalse(opening.isBefore(LocalDate.of(1965, 8, 1)), "the 1965-66 calendar, not 1964-65: " + opening);
        assertNotNull(Leagues.byDataId(game, "scottish-league"), "Scotland's league from its season too");
    }

    private static String countryOf(Competition c) {
        for (Country k : DatabaseLoader.getInstance().getCountries()) {
            if (k.getId() != null && k.getId().equals(c.getCountryId())) {
                return k.getDataId();
            }
        }
        return null;
    }

    @Test
    void englandNineteenSixtyFiveStartKeepsItsCupsOnDayOne() {
        SaveGame game = start("1965-66", "england", "liverpool", List.of("england"));
        assertNotNull(cup(game, "fa-cup"), "an England 1965-66 start lists the FA Cup from its first day");
        assertNotNull(Leagues.byDataId(game, "football-league"), "and its League");
    }
}
