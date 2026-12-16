package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-D-ARG-FIX (D88 + D85): Argentina's 1965-72 fixtures, competitions, manager rows and the 1966 tour window as data. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class ArgentinaNationalDataTests extends BaseTest {

    private static GameData DATA = GameData.loadDefault();

    private static List<CallUps.Fixture> argentina(int year, String competition) {
        return CallUps.from(DATA).stream()
                .filter(f -> f.date().getYear() == year && (f.home().equals("argentina") || f.away().equals("argentina")))
                .filter(f -> competition == null || f.competition().equals(competition)).toList();
    }

    @Test
    void nineteenSixtySixHasThePolandFriendlyAndTheItalyTourGame() {
        List<CallUps.Fixture> all = argentina(1966, null);
        assertTrue(all.stream().anyMatch(f -> f.date().equals(LocalDate.of(1966, 6, 11)) && f.away().equals("poland")
                || f.date().equals(LocalDate.of(1966, 6, 11)) && f.home().equals("poland")), "Poland, 11 Jun");
        assertTrue(all.stream().anyMatch(f -> f.date().equals(LocalDate.of(1966, 6, 22)) && f.home().equals("italy")), "Italy, 22 Jun");
    }

    @Test
    void theWorldCupGamesStayInTheTournamentFileNotDoubled() {
        assertTrue(argentina(1966, "Jules Rimet Cup 1966").isEmpty());
        long wc = DATA.records("tournament_fixture", null).stream()
                .filter(r -> "argentina".equals(r.str("home")) || "argentina".equals(r.str("away"))).count();
        assertTrue(wc >= 3, "Argentina's group games are tournament fixtures: " + wc);
    }

    @Test
    void nineteenSixtySevenHasTheFiveSudamericanoMatchesInMontevideo() {
        List<CallUps.Fixture> s = argentina(1967, "Campeonato Sudamericano 1967");
        assertEquals(5, s.size());
        assertEquals(LocalDate.of(1967, 1, 18), s.get(0).date());
        assertEquals(LocalDate.of(1967, 2, 2), s.get(4).date());
        assertTrue(s.stream().allMatch(f -> f.venue().endsWith("Montevideo")));
    }

    @Test
    void nineteenSixtyNineHasTheFourWorldCupQualifiers() {
        assertEquals(4, argentina(1969, "1970 World Cup qualifying").size());
    }

    @Test
    void theTwoDisputedAugust1968GamesAreNotFixtures() {
        assertTrue(argentina(1968, null).stream().noneMatch(f -> f.date().getMonthValue() == 8 && f.date().getDayOfMonth() < 20),
                "7 and 11 Aug 1968 stay out (RSSSF official list v Brazil, unofficial list v state selects)");
    }

    @Test
    void noFixtureCarriesAScore() {
        assertTrue(DATA.records("international_match", null).stream().noneMatch(r -> r.str("score") != null && r.str("id", "").startsWith("intl-arg-")));
    }

    @Test
    void theSudamericanoAndQualifiersAreCompetitionsWithAPeriodName() {
        NationalData n = NationalData.of(DATA);
        assertNotNull(n.competition("campeonato-sudamericano-1967"));
        assertNotNull(n.competition("world-cup-1970-qualifying-conmebol"));
        assertNotNull(n.competition("copa-julio-argentino-roca"));
        assertEquals("Campeonato Sudamericano 1967", n.competition("campeonato-sudamericano-1967").nameOn(LocalDate.of(1967, 1, 18)));
    }

    @Test
    void argentinasManagerIn1966IsLorenzoAndTheRowsAreCommitteeManager() {
        NationalData n = NationalData.of(DATA);
        assertEquals("committee-manager", n.selection("argentina", LocalDate.of(1966, 6, 11)).mode());
        SaveGame g = new SaveGame();
        g.setSeed(13L);
        assertEquals("Juan Carlos Lorenzo", NationalManagers.ensure(g, n, "argentina", LocalDate.of(1966, 6, 11)).fullName());
    }

    @Test
    void theEuropeTourWindowRunsFromTwelveToThirtyJune() {
        NationalData n = NationalData.of(DATA);
        String body = "argentine-association-football-league";
        assertTrue(n.windows(body, LocalDate.of(1966, 6, 25)).stream().anyMatch(w -> w.id().equals("win-afa-1966-europe-tour")));
        assertTrue(n.windows(body, LocalDate.of(1966, 6, 29)).stream().anyMatch(w -> w.id().equals("win-afa-1966-europe-tour")), "Krems, 29 Jun");
        assertTrue(n.windows(body, LocalDate.of(1966, 5, 20)).stream().noneMatch(w -> w.id().equals("win-afa-1966-europe-tour")));
    }
}
