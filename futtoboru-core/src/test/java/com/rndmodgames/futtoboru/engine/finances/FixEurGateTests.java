package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.temporal.MatchScheduler;

/** FIX-EURGATE: a continental home tie books about the price a head of its recorded crowd */
class FixEurGateTests extends BaseTest {

    @Test
    void aContinentalHomeTieSellsItsCrowdAtNoLessThanTheLeaguePricePerTicket() {
        double[] perTicket = new double[2];
        for (boolean continental : new boolean[] { false, true }) {
            EngineTestWorld world = new EngineTestWorld(application, 2);
            Club home = world.club(0);
            Club away = world.club(1);
            home.getStadium().setCapacity(40_000);
            home.setClubBalance(java.math.BigDecimal.ZERO);
            away.setClubBalance(java.math.BigDecimal.ZERO);
            Match m = world.leagueMatch(home, away);
            if (continental) {
                Competition ec = new Competition();
                ec.setId(world.game.getIdAllocator().nextId());
                ec.setDataId("european-cup");
                ec.setName("European Champion Clubs' Cup");
                ec.setKind(CompetitionKind.CONTINENTAL);
                world.game.setAllCups(new ArrayList<>(List.of(ec)));
                m.setMatchType(Match.CUP_MATCH);
                m.setCompetitionKind(CompetitionKind.CONTINENTAL);
                m.setCompetitionId(ec.getId());
                m.setRound(2);
                m.setBracketPath("2-1");
            }
            LocalDateTime when = LocalDateTime.of(1965, 10, 20, 19, 30);
            m.setMatchDateTime(when);
            int expected = MatchSimulator.expectedGate(world.game, m, home);
            for (int d = 7; d >= 0; d--) {
                world.game.setGameDate(when.minusDays(d).withHour(12));
                new MatchScheduler(application).checkClubSheduledMatches(home);
            }
            org.junit.jupiter.api.Assertions.assertTrue(m.getAttendance() >= expected, "sold " + m.getAttendance() + " of " + expected);
            perTicket[continental ? 1 : 0] = m.getMatchRevenue().doubleValue() / m.getAttendance();
        }
        org.junit.jupiter.api.Assertions.assertTrue(perTicket[1] >= perTicket[0], "continental " + perTicket[1] + " v league " + perTicket[0]);
    }
}
