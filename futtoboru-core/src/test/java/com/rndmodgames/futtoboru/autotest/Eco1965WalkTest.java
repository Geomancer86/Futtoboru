package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;

/**
 * ECO65-WALK (D31): a 1965-66 English club's money is the 1965 money, not 1888 leftovers. One Division 1 and one
 * Division 4 club of the 1965-66 pack (opening balance on 1 April 1965, the week's bill on 6 September 1965, the first
 * home League gate) each land in a plausible 1965 band in pounds. Every band is a placeholder (D30): wide enough for
 * the unsourced figures, tight enough to catch an 1888 value (a Div 1 wage bill of 1888 was about 40 pounds a week,
 * a gate 100 pounds, a balance a few hundred).
 */
@Tag("slow")
class Eco1965WalkTest extends BaseTest {

    // placeholder bands (D30), pounds
    static final double D1_BALANCE_MIN = 5_000, D1_BALANCE_MAX = 2_000_000;
    static final double D4_BALANCE_MIN = 500, D4_BALANCE_MAX = 200_000;
    static final double D1_WEEKLY_WAGES_MIN = 800, D1_WEEKLY_WAGES_MAX = 15_000;
    static final double D4_WEEKLY_WAGES_MIN = 300, D4_WEEKLY_WAGES_MAX = 4_000;
    static final double D1_GATE_MIN = 1_500, D1_GATE_MAX = 40_000;
    static final double D4_GATE_MIN = 300, D4_GATE_MAX = 6_000;

    static Career1965 run;
    static Club div1;
    static Club div4;
    static BigDecimal div1Opening;
    static BigDecimal div4Opening;

    private static Club firstOf(String editionDataId) {
        for (Competition c : run.game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (editionDataId.equals(e.getDataId())) {
                    return run.game.getClubById(e.getParticipantClubsIds().get(0));
                }
            }
        }
        return null;
    }

    @BeforeAll
    static void play() {
        run = Career1965.start();
        div1 = run.game.getCurrentClub();
        div4 = firstOf("football-league-fourth-1965-66");
        div1Opening = div1.getClubBalance();
        div4Opening = div4.getClubBalance();
        run.playTo(LocalDate.of(1965, 9, 12));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static void inBand(String what, BigDecimal v, double min, double max) {
        assertNotNull(v, what);
        System.out.println("ECO65-WALK " + what + " = " + v);
        assertTrue(v.doubleValue() >= min && v.doubleValue() <= max, what + " " + v + " outside " + min + ".." + max);
    }

    private static BigDecimal wages(Club c) {
        ClubExpenses e = new ExpenseCalculator(run.app).calculateWeeklyExpenses(c,
                LocalDate.of(1965, 9, 6).atStartOfDay());
        System.out.println("ECO65-WALK " + c.getName() + " week: " + e.getTotalExpenses() + " (players "
                + e.getPlayerWages() + ", staff " + e.getStaffWages() + ", secretary " + e.getSecretaryWage() + ")");
        return e.getPlayerWages().add(e.getStaffWages()).add(e.getSecretaryWage());
    }

    private static BigDecimal firstHomeGate(Club c) {
        List<Match> played = new ArrayList<>(c.getPlayedMatches());
        for (Match m : played) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                    && c.getId().equals(m.getHomeClubId())) {
                for (MatchIncome i : c.getMatchIncomes()) {
                    if (m.getId().equals(i.getMatchId())) {
                        System.out.println("ECO65-WALK " + c.getName() + " " + m.getMatchDateTime().toLocalDate()
                                + " attendance " + i.getAttendance() + " of "
                                + (c.getStadium() != null ? c.getStadium().getCapacity() : null) + ", tickets "
                                + i.getTicketRevenue());
                        return i.getTicketRevenue();
                    }
                }
            }
        }
        return null;
    }

    @Test
    void theRunWasClean() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
    }

    @Test
    void openingBalances() {
        inBand("Div1 opening balance", div1Opening, D1_BALANCE_MIN, D1_BALANCE_MAX);
        inBand("Div4 opening balance", div4Opening, D4_BALANCE_MIN, D4_BALANCE_MAX);
    }

    @Test
    void weeklyWageBills() {
        inBand("Div1 weekly wage bill", wages(div1), D1_WEEKLY_WAGES_MIN, D1_WEEKLY_WAGES_MAX);
        inBand("Div4 weekly wage bill", wages(div4), D4_WEEKLY_WAGES_MIN, D4_WEEKLY_WAGES_MAX);
    }

    /** ECO65-PH2: each club books its own members' money (squad {@code subscriptions}), not the 500-pound league row */
    @Test
    void membersMoneyIsTheClubsOwn() {
        inBand("Div1 members' money a year", div1.getSubscriptions(), 20_000, 150_000);
        inBand("Div4 members' money a year", div4.getSubscriptions(), 2_000, 40_000);
        BigDecimal week = new ExpenseCalculator(run.app).calculateWeeklyExpenses(div1,
                LocalDate.of(1965, 9, 6).atStartOfDay()).getSubscriptions();
        inBand("Div1 week's members' money", week, 20_000 / 52.0, 150_000 / 52.0);
    }

    /** ECO65-PH3: a club pays a foreign visitor its own division's guarantee: above Exeter's printed 650 pounds in Div 1, below it in Div 4 */
    @Test
    void foreignFriendlyGuaranteeScalesByDivision() {
        inBand("Div1 foreign guarantee (pounds)", div1.getForeignGuarantee().divide(BigDecimal.valueOf(20)), 651, 5_000);
        inBand("Div4 foreign guarantee (pounds)", div4.getForeignGuarantee().divide(BigDecimal.valueOf(20)), 50, 649);
    }

    @Test
    void aHomeGateDay() {
        inBand("Div1 first home gate", firstHomeGate(div1), D1_GATE_MIN, D1_GATE_MAX);
        inBand("Div4 first home gate", firstHomeGate(div4), D4_GATE_MIN, D4_GATE_MAX);
    }
}
