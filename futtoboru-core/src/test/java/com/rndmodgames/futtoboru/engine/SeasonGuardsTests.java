package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.PlayerContract;

/** SOAK-GUARDS: each season invariant of {@link SeasonGuards} on a small hand-built state. */
class SeasonGuardsTests {

    private static List<Club> clubs(int count, int inDebt) {
        List<Club> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Club c = new Club();
            c.setId((long) i);
            c.setName("Club " + i);
            c.setClubBalance(i < inDebt ? new BigDecimal("-10.00") : new BigDecimal("25.00"));
            out.add(c);
        }
        return out;
    }

    @Test
    void debtIsBoundedByTheSoakShare() {
        assertEquals(17, SeasonGuards.debtBound(35, 0.5), "Soak #134/#136: 18 of 35 broke the bound");
        assertNull(SeasonGuards.debtBroken(clubs(35, 17), 0.5));
        String broken = SeasonGuards.debtBroken(clubs(35, 18), 0.5);
        assertNotNull(broken);
        assertTrue(broken.startsWith("18 of 35"), broken);
        List<Club> withUnknown = clubs(4, 2);
        withUnknown.get(3).setClubBalance(null); // a club without books is not counted
        assertEquals(3, SeasonGuards.debt(withUnknown)[0]);
        assertNotNull(SeasonGuards.debtBroken(withUnknown, 0.5), "2 of 3 in debt is over half");
        assertNull(SeasonGuards.debtBroken(new ArrayList<>(), 0.5), "no clubs, nothing broken");
    }

    @Test
    void dismissalsAreBoundedByFiveOrAFifthOfTheCommittees() {
        assertEquals(5, SeasonGuards.dismissalBound(12, 5), "the 1888-89 floor");
        assertEquals(7, SeasonGuards.dismissalBound(35, 5), "a fifth, rounded up");
        List<Club> world = clubs(12, 0);
        for (int i = 0; i < 6; i++) {
            ClubCommittee committee = new ClubCommittee();
            committee.getDismissedIds().add(100L + i);
            world.get(i).setCommittee(committee);
        }
        assertEquals(6, SeasonGuards.committeeClubs(world));
        assertEquals(6, SeasonGuards.dismissals(world));
        assertNull(SeasonGuards.dismissalsBroken(world, 5, 5));
        String broken = SeasonGuards.dismissalsBroken(world, 6, 5);
        assertNotNull(broken, "six dismissals over the bound of five");
        assertTrue(broken.contains("bound 5"), broken);
    }

    private static Competition cup(String dataId, String name, LocalDateTime start, LocalDateTime end, Long winner,
            Long runnerUp) {
        Competition c = new Competition();
        c.setDataId(dataId);
        c.setName(name);
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(start);
        e.setEndDate(end);
        e.setChampionsId(winner);
        e.setRunnersUpId(runnerUp);
        c.getEditions().add(e);
        return c;
    }

    @Test
    void everyCupTheSeasonStartedHasAWinner() {
        LocalDateTime from = LocalDateTime.of(1889, 5, 1, 0, 0);
        LocalDateTime today = LocalDateTime.of(1890, 4, 27, 0, 0);
        Competition won = cup("fa-cup", "FA Cup", LocalDateTime.of(1889, 10, 5, 0, 0),
                LocalDateTime.of(1890, 3, 29, 0, 0), 1L, 2L);
        Competition before = cup("fa-cup-old", "Old Cup", LocalDateTime.of(1888, 10, 6, 0, 0), null, null, null);
        Competition later = cup("next", "Next Cup", LocalDateTime.of(1890, 10, 4, 0, 0), null, null, null);
        assertEquals(List.of(), SeasonGuards.cupsWithoutWinner(List.of(won, before, later), from, today),
                "editions outside the season are not judged");
        assertEquals(1, SeasonGuards.cupsStarted(List.of(won, before, later), from, today));

        Competition stuck = cup("fa-cup", "FA Cup", LocalDateTime.of(1889, 10, 5, 0, 0),
                LocalDateTime.of(1890, 3, 29, 0, 0), null, null); // Soak #134: a replayed final never decided
        assertEquals(List.of("FA Cup 1889-10-05: no winner"),
                SeasonGuards.cupsWithoutWinner(List.of(stuck), from, today));
        Competition noRunnerUp = cup("x", "X Cup", LocalDateTime.of(1889, 10, 5, 0, 0), null, 1L, null);
        assertEquals(1, SeasonGuards.cupsWithoutWinner(List.of(noRunnerUp), from, today).size());
    }

    @Test
    void aCharityCupStillWithinItsEditionIsExcused() {
        LocalDateTime from = LocalDateTime.of(1889, 5, 1, 0, 0);
        LocalDateTime today = LocalDateTime.of(1890, 4, 27, 0, 0);
        String charity = com.rndmodgames.futtoboru.engine.cup.CharityCups.PREFIX + "test";
        Competition running = cup(charity, "Charity Cup", LocalDateTime.of(1890, 4, 5, 0, 0),
                LocalDateTime.of(1890, 5, 17, 0, 0), null, null);
        assertTrue(SeasonGuards.stillRunningCharity(running, running.getEditions().get(0), today));
        assertEquals(List.of(), SeasonGuards.cupsWithoutWinner(List.of(running), from, today));
        Competition overdue = cup(charity, "Charity Cup", LocalDateTime.of(1890, 4, 5, 0, 0),
                LocalDateTime.of(1890, 4, 20, 0, 0), null, null);
        assertFalse(SeasonGuards.stillRunningCharity(overdue, overdue.getEditions().get(0), today));
        assertEquals(1, SeasonGuards.cupsWithoutWinner(List.of(overdue), from, today).size(), "stuck past its end");
    }

    private static Club squad(int... wageShillings) {
        Club c = new Club();
        c.setId(1L);
        c.setName("Derby County");
        for (int i = 0; i < wageShillings.length; i++) {
            PlayerContract k = new PlayerContract();
            k.setId(1000L + i);
            k.setPlayerId(100L + i);
            k.setClubId(1L);
            k.setContractType(ContractType.PROFESSIONAL);
            k.setWeeklyWage(ContractBand.ofShillings(wageShillings[i]));
            k.setIsActive(true);
            c.addPlayerContract(k);
        }
        return c;
    }

    @Test
    void everyClubStartsWithinItsMeans() {
        Club derby = squad(40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 48); // 22.40 a week
        // FIX-RED460: Derby started on a bill of 22.40 a week on means of 21.07
        String broken = SeasonGuards.overMeans(derby, new BigDecimal("21.07"));
        assertNotNull(broken);
        assertTrue(broken.contains("22.40") && broken.contains("21.07"), broken);
        assertNull(SeasonGuards.overMeans(derby, new BigDecimal("22.40")), "at the means");
        assertNull(SeasonGuards.overMeans(derby, new BigDecimal("22.00")), "over by the cut's rounding only");
        assertNull(SeasonGuards.overMeans(derby, null), "a club with no means (outside the League) has no cap");
        Club floor = squad(5, 5, 5, 5);
        assertNull(SeasonGuards.overMeans(floor, BigDecimal.ZERO), "every man at the lowest wage a cut leaves");
    }

    @Test
    void theMeansRuleReadsTheBillTheRoundingAndThePayFloor() {
        BigDecimal means = new BigDecimal("10.00");
        assertTrue(SeasonGuards.withinMeans(new BigDecimal("10.00"), means, 4, 4));
        assertTrue(SeasonGuards.withinMeans(new BigDecimal("10.20"), means, 4, 4), "4 men x one shilling");
        assertFalse(SeasonGuards.withinMeans(new BigDecimal("10.25"), means, 4, 4));
        assertTrue(SeasonGuards.withinMeans(new BigDecimal("50.00"), means, 4, 0), "nobody left to cut");
    }
}
