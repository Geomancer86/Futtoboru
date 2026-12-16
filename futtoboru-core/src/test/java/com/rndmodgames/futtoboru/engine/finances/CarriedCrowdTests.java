package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CAL-GATE88-B (D31): a club's own League crowd is carried across the season turn: the 1888-89 founders' fitted crowds
 * stand in 1889-90 (whose row carries crowds, no curve), moved by the season's place, a title and the level; no ~2x
 * cliff back to the ground's share.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class CarriedCrowdTests extends BaseTest {

    static final LocalDate IN_1888 = LocalDate.of(1888, 10, 6);
    static final LocalDate IN_1889 = LocalDate.of(1889, 10, 5);

    SaveGame game;
    League league;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        // the League is formed by the season's scripts some days in
        for (int i = 0; i < 400 && Leagues.of(game, game.getCurrentClub()) == null; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts();
        }
        league = Leagues.of(game, game.getCurrentClub());
        assertNotNull(league);
    }

    /** the crowd a home League match is sold on: the club's own crowd (never above the ground), else the ground's share */
    static double expected(SaveGame game, Club c, LocalDate day) {
        int cap = c.getStadium().getCapacity();
        double own = CarriedCrowd.of(game, c, ClubEconomies.of(game, c, day),
                Leagues.effectiveLevelOf(game, Leagues.of(game, c)));
        return own > 0 ? Math.min(cap, own) : LeagueGate.expectedSale(cap);
    }

    private Club club(String id) {
        return league.getLeagueClubs().stream().filter(c -> id.equals(c.getDataId())).findFirst().orElseThrow();
    }

    /** the 1888-89 table as a finished edition: Preston champions, Stoke last, the rest in list order */
    private void finishSeason() {
        List<Club> order = new ArrayList<>(league.getLeagueClubs());
        Club preston = club("preston-north-end");
        Club stoke = club("stoke");
        order.remove(preston);
        order.remove(stoke);
        order.add(0, preston);
        order.add(stoke);
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            rows.add(LeagueStandingRow.of(i + 1, order.get(i)));
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(IN_1888.minusWeeks(4).atTime(15, 0));
        e.setFinalStandings(rows);
        e.setChampionsId(preston.getId());
        if (league.getEditions() == null) {
            league.setEditions(new ArrayList<>());
        }
        league.getEditions().add(e);
    }

    @Test
    void theFoundersCrowdsCrossTheSeasonTurnWithoutACliff() {
        // the 1889-90 row is the one read in 1889 (no curve of its own, crowds carried)
        assertNotSame(DatabaseLoader.getInstance().getEconomies(1888), DatabaseLoader.getInstance().getEconomies(1889));
        Map<Club, Double> before = new LinkedHashMap<>();
        for (Club c : league.getLeagueClubs()) {
            assertNotNull(c.getLeagueCrowdAverage(), c.getDataId() + " has its fitted crowd");
            before.put(c, expected(game, c, IN_1888));
        }
        finishSeason();
        CarriedCrowd.rollover(game, 1888, List.of());
        StringBuilder why = new StringBuilder();
        for (Map.Entry<Club, Double> e : before.entrySet()) {
            double after = expected(game, e.getKey(), IN_1889);
            double ratio = after / e.getValue();
            why.append(e.getKey().getDataId()).append(String.format(" %.0f->%.0f; ", e.getValue(), after));
            assertTrue(Math.abs(ratio - 1) < 0.25, "expected crowd moves under 25% at the turn: " + why);
        }
        Club preston = club("preston-north-end");
        Club stoke = club("stoke");
        assertTrue(expected(game, preston, IN_1889) > before.get(preston), "the champions draw more: " + why);
        assertTrue(expected(game, stoke, IN_1889) < before.get(stoke), "the bottom club draws less: " + why);
        assertEquals(1, stoke.getLeagueCrowdLevel(), "carried at the level it played");
    }

    @Test
    void aRelegationTakesALevelStepAndANewcomerStartsFromItsLeague() {
        Club stoke = club("stoke");
        stoke.setLeagueCrowdLevel(1);
        ClubEconomy e89 = ClubEconomies.of(game, stoke, IN_1889);
        assertTrue(e89.carriesCrowd(), "1889-90 carries the clubs' crowds");
        double top = e89.leagueCrowdOf(stoke, 1);
        assertEquals(top * ClubEconomy.CARRIED_LEVEL_STEP, e89.leagueCrowdOf(stoke, 2), 1e-6, "relegated: a level step down");

        Club newcomer = game.getAllClubs().stream()
                .filter(c -> Leagues.of(game, c) == null && c.getStadium() != null && c.getStadium().getCapacity() != null
                        && c.getStadium().getCapacity() > 0)
                .findFirst().orElseThrow();
        Leagues.join(game, league, newcomer);
        double start = CarriedCrowd.newcomer(game, newcomer);
        List<Double> founders = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != newcomer) {
                founders.add((double) c.getLeagueCrowdAverage());
            }
        }
        founders.sort(Double::compare);
        double middle = (founders.get(5) + founders.get(6)) / 2;
        assertTrue(start > 0 && start <= middle, "a newcomer starts at or below the League's middle crowd: " + start);
        // an elected club takes the League band at the vote (the test joins it by hand, so the League row is named)
        assertEquals(start, CarriedCrowd.of(game, newcomer, ClubEconomies.ofSeason(newcomer, 1889, "league"), 1), 1e-6);
    }

    @Test
    void aSeasonsMoveFollowsPlaceAndTitleWithinItsBand() {
        assertTrue(CarriedCrowd.moved(5000, 1, 12, true, 1.5) > CarriedCrowd.moved(5000, 1, 12, false, 0));
        assertTrue(CarriedCrowd.moved(5000, 12, 12, false, -3) < 5000);
        assertEquals(5000 * CarriedCrowd.MOVE_MAX, CarriedCrowd.moved(5000, 1, 12, true, 50), 1e-6);
        assertEquals(5000 * CarriedCrowd.MOVE_MIN, CarriedCrowd.moved(5000, 12, 12, false, -50), 1e-6);
    }
}
