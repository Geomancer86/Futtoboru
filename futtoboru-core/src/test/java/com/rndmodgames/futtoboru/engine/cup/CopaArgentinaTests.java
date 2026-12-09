package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ARG67-19 (D85): the Copa Argentina of 1969 and 1970 on the cup machinery. 1965-68 and 1971-72 have no cup; 1969 is
 * 32 clubs (the Primera clubs less the Libertadores ones, Almagro, twelve invited interior clubs), two legs a round, and
 * crowns a winner; 1970 (Primera less the Libertadores clubs, Ferro Carril Oeste, thirteen invited clubs) stops after
 * the final's first leg and ends with no champion. An Argentine 1965 career jumped to the January of the year, the
 * previous year's Primera and Primera B tables as test code gives them (D17: no real result is read).
 */
@Tag("slow")
class CopaArgentinaTests extends BaseTest {

    private static final String CUP = "copa-argentina";
    private static final long SEED = 1969L;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** the world: Boca's 1965 career with the cup's year's January reached and last year's tables in the leagues */
    private static final class World {
        Futtoboru app;
        SaveGame game;
        Competition cup;
        League primera;
        League primeraB;
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }

    private static void finished(SaveGame game, League league, int year, List<Club> top) {
        List<LeagueStandingRow> table = new ArrayList<>();
        int position = 1;
        List<Club> order = new ArrayList<>(top);
        for (Club c : league.getLeagueClubs()) {
            if (!order.contains(c)) {
                order.add(c);
            }
        }
        for (Club c : order) {
            table.add(LeagueStandingRow.of(position++, c.getId(), 34, 0, 0, 0, 0, 0, 0));
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setId(game.getIdAllocator().nextId());
        e.setName(league.getName() + " " + year);
        e.setStartDate(LocalDateTime.of(year, 3, 1, 0, 0));
        e.setEndDate(LocalDateTime.of(year, 12, 20, 0, 0));
        e.setFinalStandings(table);
        league.getEditions().add(e);
    }

    private static World world(int year) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        World w = new World();
        w.app = new Futtoboru(SEED);
        w.app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        w.game = new NewCareerBuilder(w.app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .seed(SEED));
        w.game.setGameDate(LocalDateTime.of(1965, 4, 17, 20, 0));
        w.app.getScriptsManager().checkGameScripts();
        w.primera = Leagues.byDataId(w.game, "argentine-primera-division");
        w.primeraB = Leagues.byDataId(w.game, "argentine-primera-b");
        assertNotNull(w.primera);
        assertNotNull(w.primeraB);
        // last year's final tables: Estudiantes, Velez Sarsfield and River Plate on top of the Primera (the Libertadores
        // places), Almagro (1969) / Ferro Carril Oeste (1970) on top of the Primera B
        finished(w.game, w.primera, year - 1, List.of(club(w.game, "estudiantes-la-plata"),
                club(w.game, "velez-sarsfield"), club(w.game, "river-plate-buenos-aires")));
        finished(w.game, w.primeraB, year - 1, List.of(club(w.game, year == 1969 ? "club-almagro" : "ferro-carril-oeste")));
        // ARGD-09: the 1970 Libertadores reads the 1969 Nacional's champion and runner-up (the 1969 edition: the holders only)
        Competition nacional = DatabaseLoader.getInstance().getCompetitionByDataId("argentine-nacional").copyForGame();
        nacional.setEditions(new ArrayList<>());
        w.game.getAllLeagues().add(nacional);
        CompetitionEdition n = new CompetitionEdition();
        n.setId(w.game.getIdAllocator().nextId());
        n.setName("Nacional " + (year - 1));
        n.setStartDate(LocalDateTime.of(year - 1, 3, 1, 0, 0));
        n.setEndDate(LocalDateTime.of(year - 1, 12, 20, 0, 0));
        n.setChampionsId(club(w.game, "estudiantes-la-plata").getId());
        n.setRunnersUpId(club(w.game, "velez-sarsfield").getId());
        nacional.getEditions().add(n);
        return w;
    }

    private static void january(World w, int year) {
        LocalDate day = LocalDate.of(year, 1, 5);
        w.game.setGameDate(day.atTime(12, 0));
        ContinentalCups.daily(w.game, day, Futtoboru.randomOf(w.app)); // the Libertadores edition of the year
        NationalCups.join(w.game, DatabaseLoader.getInstance());
        w.cup = null;
        for (Competition c : w.game.getAllCups()) {
            if (c != null && CUP.equals(c.getDataId())) {
                w.cup = c;
            }
        }
        assertNotNull(w.cup, "the Copa Argentina joins a game with Argentina's clubs");
    }

    /**
     * One lean day: the date moves on, the authority opens, draws and progresses the cup, and the cup's ties that are
     * due are played by test code (first legs 2-0, every later match 0-0: the first leg's home club wins), then
     * advanced as the result recorder does. No league, friendly or letter runs: the cup machinery alone.
     */
    private static void day(World w) {
        LocalDateTime now = w.game.getGameDate().plusDays(1);
        w.game.setGameDate(now);
        w.app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        CompetitionEdition e = edition(w.cup);
        if (e == null) {
            return;
        }
        for (int pass = 0; pass < 4; pass++) { // a second leg or a replay made by a result is due the same day
            List<Match> due = new ArrayList<>();
            Set<Long> seen = new HashSet<>();
            for (Club c : w.game.getAllClubs()) {
                for (Match m : c.getScheduledMatches()) {
                    if (m != null && e.getId().equals(m.getCompetitionEditionId()) && !Boolean.TRUE.equals(m.getIsPlayed())
                            && m.getHomeClubId() != null && m.getAwayClubId() != null && m.getMatchDateTime() != null
                            && !m.getMatchDateTime().isAfter(now) && seen.add(m.getId())) {
                        due.add(m);
                    }
                }
            }
            due.sort(java.util.Comparator.comparing(Match::getMatchDateTime));
            if (due.isEmpty()) {
                return;
            }
            for (Match m : due) {
                boolean later = m.getBracketPath() != null && (m.getBracketPath().endsWith("L2")
                        || m.getBracketPath().endsWith("R"));
                m.setHomeGoals(later ? 0 : 2);
                m.setAwayGoals(0);
                m.setIsPlayed(true);
                for (Long id : List.of(m.getHomeClubId(), m.getAwayClubId())) {
                    Club c = w.game.getClubById(id);
                    c.getScheduledMatches().remove(m);
                    c.getPlayedMatches().add(m);
                }
                new CupBracketManager(w.game, w.app).advanceWinner(m);
            }
        }
    }

    private static CompetitionEdition edition(Competition cup) {
        return cup.getEditions().isEmpty() ? null : cup.getEditions().get(cup.getEditions().size() - 1);
    }

    private static Set<String> dataIds(SaveGame game, List<Long> ids) {
        Set<String> out = new HashSet<>();
        for (Long id : ids) {
            out.add(game.getClubById(id).getDataId());
        }
        return out;
    }

    /** the clubs of the game's Libertadores edition of the year (the 1968 and 1969 tables' top two) play no Copa Argentina */
    private static void assertLibertadoresOut(World w, Set<String> in, int year) {
        CompetitionEdition lib = ContinentalCups.edition(w.game, "copa-libertadores", String.valueOf(year));
        assertNotNull(lib, "the Libertadores edition of " + year);
        Set<String> argentine = new HashSet<>();
        for (String id : dataIds(w.game, lib.getParticipantClubsIds())) {
            if (w.primera.getLeagueClubs().stream().anyMatch(c -> id.equals(c.getDataId()))) {
                argentine.add(id);
            }
        }
        // ARGD-09: 1969 holds the holders only (none in a world with no earlier edition), 1970 the Nacional's two
        assertEquals(year == 1969 ? Set.<String>of() : Set.of("estudiantes-la-plata", "velez-sarsfield"), argentine,
                "Libertadores: " + argentine);
        for (String out : argentine) {
            assertFalse(in.contains(out), "a Libertadores club stays out: " + out);
        }
        assertTrue(in.contains("river-plate-buenos-aires") != argentine.contains("river-plate-buenos-aires"),
                "a Primera club the Libertadores does not hold plays");
    }

    private static final List<String> INVITED_1969 = List.of("all-boys-santa-rosa", "altos-hornos-zapla",
            "americo-tesorieri-catamarca", "club-atletico-tucuman", "club-atletico-central-norte-salta",
            "godoy-cruz-antonio-tomba", "guarani-antonio-franco-posadas", "lipton-corrientes", "los-andes-san-juan",
            "sarmiento-santiago-del-estero", "sportivo-belgrano-san-francisco", "sporting-punta-alta");
    private static final List<String> INVITED_1970 = List.of("all-boys-santa-rosa", "atenas-santo-tome",
            "argentinos-del-norte-tucuman", "bartolome-mitre-posadas", "club-atletico-central-norte-salta",
            "central-norte-argentino-chaco", "colon-juniors-san-juan", "instituto-atletico-central-cordoba",
            "juventud-unida-san-luis", "club-atletico-mitre-santiago-del-estero", "atletico-palmira-mendoza",
            "quilmes-mar-del-plata", "rosario-puerto-belgrano");

    @Test
    void theDataHasNoCupBeforeOrAfterAndTheAbandonedEditionOf1970() {
        World w = world(1969);
        Competition data = DatabaseLoader.getInstance().getCompetitionByDataId(CUP);
        assertNotNull(data);
        assertTrue(NationalCups.ownCalendar(data), "on Argentina's calendar");
        for (int y = 1965; y <= 1968; y++) {
            assertFalse(NationalCups.opens(data, y), "no Copa Argentina in " + y);
        }
        assertTrue(NationalCups.opens(data, 1969));
        assertTrue(NationalCups.opens(data, 1970));
        assertFalse(NationalCups.suspended(data, 1969));
        assertFalse(NationalCups.suspended(data, 1970));
        assertTrue(NationalCups.suspended(data, 1971));
        assertTrue(NationalCups.suspended(data, 1972));
        assertNull(NationalCups.abandonedAfter(data, 1969, "final-first-leg"));
        assertNotNull(NationalCups.abandonedAfter(data, 1970, "final-first-leg"));
        assertNotNull(w.game);
    }

    @Test
    void in1969TheThirtyTwoPlayTwoLeggedTiesAndBocaOrAnotherClubWinsTheCup() {
        World w = world(1969);
        january(w, 1969);
        // the cup opens on its calendar's day and the entry is made by rule
        LocalDate last = LocalDate.of(1969, 8, 5);
        while (w.game.getGameDate().toLocalDate().isBefore(last)
                && (edition(w.cup) == null || edition(w.cup).getChampionsId() == null)) {
            day(w);
        }
        CompetitionEdition e = edition(w.cup);
        assertNotNull(e, "the 1969 edition");
        assertEquals(32, e.getParticipantClubsIds().size(), "32 clubs");
        Set<String> in = dataIds(w.game, e.getParticipantClubsIds());
        assertTrue(in.containsAll(INVITED_1969), "the twelve invited interior clubs: " + in);
        assertTrue(in.contains("club-almagro"), "Almagro, the Primera B champion");
        assertLibertadoresOut(w, in, 1969);
        // two legs: every first-round tie has a second leg
        int legTwo = 0;
        for (Club c : w.game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (e.getId().equals(m.getCompetitionEditionId()) && m.getBracketPath() != null
                        && m.getBracketPath().endsWith("L2")) {
                    legTwo++;
                }
            }
        }
        assertTrue(legTwo >= 16, "second legs were played: " + legTwo);
        assertNotNull(e.getChampionsId(), "the cup crowns a winner");
        assertFalse(e.isAbandoned());
    }

    @Test
    void in1970TheFinalStopsAfterTheFirstLegAndThereIsNoChampion() {
        World w = world(1970);
        january(w, 1970);
        LocalDate last = LocalDate.of(1970, 8, 20);
        while (w.game.getGameDate().toLocalDate().isBefore(last)) {
            day(w);
        }
        CompetitionEdition e = edition(w.cup);
        assertNotNull(e, "the 1970 edition");
        assertEquals(32, e.getParticipantClubsIds().size());
        Set<String> in = dataIds(w.game, e.getParticipantClubsIds());
        assertTrue(in.containsAll(INVITED_1970), "the thirteen invited provincial clubs: " + in);
        assertTrue(in.contains("ferro-carril-oeste"), "Ferro Carril Oeste (Primera B)");
        assertLibertadoresOut(w, in, 1970);
        assertTrue(e.isAbandoned(), "the edition is abandoned");
        assertNull(e.getChampionsId(), "no champion");
        int finalLegs = 0;
        for (Club c : w.game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (e.getId().equals(m.getCompetitionEditionId()) && m.getRound() != null && m.getRound() == 5) {
                    finalLegs++;
                }
            }
            for (Match m : c.getScheduledMatches()) {
                assertFalse(e.getId().equals(m.getCompetitionEditionId()) && m.getRound() != null && m.getRound() == 5
                        && !Boolean.TRUE.equals(m.getIsPlayed()), "no return leg is scheduled");
            }
        }
        assertEquals(2, finalLegs, "the final's first leg only (two clubs, one match each side's record)");
    }
}
