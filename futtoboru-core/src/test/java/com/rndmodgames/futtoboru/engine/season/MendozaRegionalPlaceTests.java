package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.cup.RouteGoal;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG67-22 (D85, RB3-ARG-PLAZAS): the Liga Mendocina's place in the Torneo Regional 1967 is its previous year's
 * champion ({@code LEAGUE_PLACE}, season previous, group B): whichever club won the 1966 table enters, an AI club like
 * any other; a world with no 1966 table sends history's champion; the New Career line names the liga and the road on.
 */
@org.junit.jupiter.api.Tag("slow")
class MendozaRegionalPlaceTests extends BaseTest {

    private static final String REGIONAL = "argentine-torneo-regional";
    private static final String LIGA = "liga-mendocina-primera";
    private static final String SAN_MARTIN = "club-atletico-san-martin-mendoza";
    private static final String GODOY_CRUZ = "godoy-cruz-antonio-tomba";

    /** a world whose only table is the Liga's 1966 one */
    private record World(List<Long> table1966) implements Qualification.Outcomes {
        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> seasonTable(String competition, String pyramid, int level, int seasonYear) {
            return LIGA.equals(competition) && seasonYear == 1966 ? table1966 : List.of();
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return Set.of();
        }

        @Override
        public Long club(String dataId) {
            var c = DatabaseLoader.getInstance().getClubByDataId(dataId);
            return c != null ? c.getId() : null;
        }

        @Override
        public String town(Long club) {
            return null;
        }
    }

    private static Long id(String dataId) {
        return DatabaseLoader.getInstance().getClubByDataId(dataId).getId();
    }

    private static Qualification.Rule regional1967() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
        Qualification.Rule r = Qualification.at(REGIONAL, 1967);
        assertNotNull(r, "the Regional 1967 row");
        return r;
    }

    @Test
    void theLigaChampionOfTheSeasonBeforeEntersGroupBAnAiClubAlike() {
        Qualification.Rule r = regional1967();
        Qualification.Edge edge = r.edges(Qualification.LEAGUE_PLACE).stream()
                .filter(e -> LIGA.equals(e.competition())).findFirst().orElse(null);
        assertNotNull(edge, "a LEAGUE_PLACE edge reads the Liga Mendocina");
        assertEquals(Qualification.PREVIOUS, edge.season());
        assertEquals("GB", edge.stage());
        assertFalse(RouteGoal.enteredBy(List.of(r), SAN_MARTIN).contains(REGIONAL), "San Martin is no longer invited");

        World godoy = new World(List.of(id(GODOY_CRUZ), id(SAN_MARTIN)));
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        Map<String, List<Long>> groups = SplitYear.regionalGroups(r, 1967, godoy::club, godoy, picks);
        assertTrue(groups.get("GB").contains(id(GODOY_CRUZ)), "the 1966 champion (an AI club) enters group B");
        assertFalse(picks.containsKey(id(SAN_MARTIN)), "the runner-up does not");

        World none = new World(List.of());
        Map<Long, Qualification.Edge> history = new LinkedHashMap<>();
        Map<String, List<Long>> held = SplitYear.regionalGroups(r, 1967, none::club, none, history);
        assertTrue(held.get("GB").contains(id(SAN_MARTIN)), "no 1966 table: history's champion San Martin enters");
        assertEquals(Qualification.LEAGUE_PLACE, history.get(id(SAN_MARTIN)).source());
    }

    @Test
    void theBoardSetsNoGoalOnAPlayedSeasonButTheExplainerNamesTheLiga() {
        Qualification.Rule r = regional1967();
        RouteGoal.Goal board = RouteGoal.pick(List.of(r), GODOY_CRUZ, LIGA, Set.of(), null);
        assertNull(board, "the 1966 table is played: no objective for 1967");
        RouteGoal.Goal road = RouteGoal.pick(List.of(r), GODOY_CRUZ, LIGA, Set.of(), null, true);
        assertNotNull(road);
        assertEquals(LIGA, road.via());
        assertTrue(road.previousSeason());

        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        NewCareerBuilder builder = new NewCareerBuilder(app);
        DatabaseLoader db = DatabaseLoader.getInstance();
        String line = builder.routeLine(choices(db, SAN_MARTIN));
        assertNotNull(line, "a Mendoza club has a road");
        String liga = db.getCompetitionByDataId(LIGA).getName();
        String regional = db.getCompetitionByDataId(REGIONAL).getName();
        assertTrue(line.contains(LanguageModLoader.format("newcareer_route_win_previous", liga)), line);
        assertTrue(line.contains(regional) && line.contains("Nacional"), line);
        System.out.println("ARG67-22 route line: " + line);
    }

    private static NewCareerChoices choices(DatabaseLoader db, String club) {
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(java.time.LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        return new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(club)).seed(1967L);
    }
}
