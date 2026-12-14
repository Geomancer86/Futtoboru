package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.match.watch.TickerReplay;

/** FIX-ENG65C: crowds follow the sale's aim and the visitor; asks follow a man's own wage; the ticker names the kind */
class FixEng65cTests extends BaseTest {

    /** ENG65C-03: a League match aims at what the day's sale brings, not 0.75 of the ground times that share again */
    @Test
    void aLeagueMatchAimsAtTheSalesOwnCrowd() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        home.getStadium().setCapacity(40_000);
        Match m = world.leagueMatch(home, world.club(1));
        m.setMatchDateTime(LocalDateTime.of(1965, 10, 16, 15, 0));
        int aim = MatchSimulator.expectedGate(world.game, m, home);
        double sale = LeagueGate.expectedSale(40_000) * LeagueGate.crowdFactor(world.game, m);
        assertTrue(Math.abs(aim - sale) <= 1, "aim " + aim + " v sale " + sale);
        assertTrue(aim < 0.75 * 40_000 * LeagueGate.crowdFactor(world.game, m), "aim " + aim);
    }

    /** ENG65C-03: the week's sale of a League match comes to its aim, not 1.3 times it (the floor raised every day's least) */
    @Test
    void aLeagueSaleComesToItsAim() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        home.getStadium().setCapacity(40_000);
        home.setClubBalance(BigDecimal.ZERO);
        world.club(1).setClubBalance(BigDecimal.ZERO);
        Match m = world.leagueMatch(home, world.club(1));
        LocalDateTime when = LocalDateTime.of(1965, 10, 16, 15, 0);
        m.setMatchDateTime(when);
        int aim = MatchSimulator.expectedGate(world.game, m, home);
        for (int d = 7; d >= 0; d--) {
            world.game.setGameDate(when.minusDays(d).withHour(0));
            new com.rndmodgames.futtoboru.engine.temporal.MatchScheduler(application).checkClubSheduledMatches(home);
        }
        assertTrue(m.getAttendance() >= aim * 0.9 && m.getAttendance() <= aim * 1.1, "sold " + m.getAttendance() + " of " + aim);
    }

    /** ENG65C-03: a bigger visitor adds a share of the gap, held to a cap; a smaller one takes some away, to a floor */
    @Test
    void theVisitorPullsAShareOfTheGapHeldToItsBounds() {
        assertEquals(1.0, LeagueGate.pullOf(20_000, 20_000), 1e-9);
        assertEquals(1 + LeagueGate.VISITOR_PULL, LeagueGate.pullOf(15_000, 30_000), 1e-9);
        assertEquals(LeagueGate.PULL_MAX, LeagueGate.pullOf(10_000, 100_000), 1e-9);
        double small = LeagueGate.pullOf(40_000, 1_000);
        assertTrue(small < 1.0 && small >= LeagueGate.PULL_MIN, "a small visitor " + small);
    }

    /** ENG65C-05: a man asks no more than MAX_OWN_ASK of his wage unless his standing rose (the papers' hype) */
    @Test
    void aMansAskFollowsHisOwnWage() {
        Club club = new Club();
        club.setId(1L);
        Player p = new Player();
        p.setId(7L);
        PlayerContract c = new PlayerContract(7L, 1L, 2);
        c.setWeeklyWage(new BigDecimal("0.50")); // 10s a week: every band's ask is far above it
        c.setIsActive(true);
        club.addPlayerContract(c);
        ContractBand band = ContractBand.defaults().get(0);
        LocalDate day = LocalDate.of(1965, 10, 2);
        assertTrue(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.askingWage(p, band, day)
                .compareTo(new BigDecimal("0.75")) > 0, "the band asks more than 1.5x");
        assertEquals(0, new BigDecimal("0.75").compareTo(StartingTerms.askNear(club, p, band, day)));
        p.setHypeAsk(1.0);
        assertTrue(StartingTerms.askNear(club, p, band, day).compareTo(new BigDecimal("0.75")) > 0, "his standing rose");
    }

    /** ENG65C-08: the review ticker names a league match, a cup tie and a friendly, not DOMESTIC for all */
    @Test
    void theTickerNamesTheMatchKind() {
        Match m = new Match();
        m.setMatchType(Match.CUP_MATCH);
        assertEquals("CUP", TickerReplay.label(m));
        m.setMatchType(Match.FRIENDLY_MATCH);
        assertEquals("FRIENDLY", TickerReplay.label(m));
        m.setMatchType(Match.LEAGUE_MATCH);
        assertEquals("LEAGUE", TickerReplay.label(m));
    }
}
