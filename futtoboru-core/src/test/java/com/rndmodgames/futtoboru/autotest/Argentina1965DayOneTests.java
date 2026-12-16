package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * PR-13 (Council FUT-05): the day-one facts of a headless 1965 Argentina career (Boca Juniors, Argentina ticked):
 * the AFA's four leagues each with their clubs and fixtures, a recruitment region for every Argentine club, agents
 * who write to them, no English cup entry, the Primera's opening date, the m$n book and the professional AFA.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class Argentina1965DayOneTests extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theAfaPyramidHasItsFourLeaguesWithTheirClubsAndFixtures() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        // the main authority also lists the regional Federacion Tucumana (D85 data); the AFA pyramid is the Primera A-D
        List<League> leagues = run.game.getMainAuthority().getLeagues().stream()
                .filter(l -> l.getName().startsWith("Argentine Primera")).toList();
        System.out.println("PR13 leagues: " + leagues.stream()
                .map(l -> l.getName() + "=" + l.getLeagueClubs().size()).toList());
        assertEquals(4, leagues.size(), "Primera A, B, C and D");
        List<Integer> sizes = leagues.stream().map(l -> l.getLeagueClubs().size()).sorted().toList();
        assertEquals(List.of(18, 18, 21, 23), sizes);
        League top = Leagues.of(run.game, run.game.getCurrentClub());
        assertNotNull(top);
        assertEquals(18, top.getLeagueClubs().size());
        assertEquals(1, Leagues.levelOf(run.game, top));
    }

    @Test
    void everyArgentineClubHasARegionAndAgentsWriteToIt() {
        List<String> noRegion = new ArrayList<>();
        List<String> noAgent = new ArrayList<>();
        for (Club c : run.game.getAllClubs()) {
            if (c.getCountry() == null || !"argentina".equals(c.getCountry().getDataId())) {
                continue;
            }
            if (CandidatePools.regionOf(run.game, c) == null) {
                noRegion.add(c.getDataId());
            }
            if (CandidateSources.agentsFor(run.game, c, run.game.getGameDate()).isEmpty()) {
                noAgent.add(c.getDataId());
            }
        }
        assertEquals(List.of(), noRegion, "Argentine clubs with no pool region");
        assertEquals(List.of(), noAgent, "Argentine clubs no agent writes to");
        assertFalse(CandidatePools.regions(run.game).isEmpty());
        for (var r : CandidatePools.regions(run.game)) {
            assertEquals("argentina", r.country(), "only Argentine regions are built: " + r.dataId());
        }
    }

    @Test
    void noArgentineClubIsInAnEnglishCup() {
        List<String> found = new ArrayList<>();
        for (Competition cup : run.game.getAllCups()) {
            if (cup == null || cup.getName() == null || !cup.getName().contains("FA Cup")) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                for (Long id : e.getParticipantClubsIds()) {
                    Club c = run.game.getClubById(id);
                    if (c != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                        found.add(e.getName() + ": " + c.getName());
                    }
                }
            }
        }
        assertEquals(List.of(), found);
    }

    @Test
    void thePrimeraOpensOnThe18thOfAprilAndTheBooksAreInPesosMonedaNacional() {
        assertEquals(LocalDate.of(1965, 1, 1), run.today());
        LocalDate first = null;
        League top = Leagues.of(run.game, run.game.getCurrentClub());
        for (Club c : top.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    if (first == null || d.isBefore(first)) {
                        first = d;
                    }
                }
            }
        }
        assertEquals(LocalDate.of(1965, 4, 18), first, "first Primera fixture");
        for (Club c : run.game.getAllClubs()) {
            if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                assertEquals("ars-mn", c.getBookCurrency(), c.getDataId());
            }
        }
    }

    @Test
    void theAfaIsProfessionalFor1965InEveryDivision() {
        for (Club c : run.game.getAllClubs()) {
            if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                assertFalse(Amateurism.strict(run.game, c, run.today()), c.getDataId() + " strictly amateur in 1965");
            }
        }
    }
}
