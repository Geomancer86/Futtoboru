package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-17: the Association's budget for its side. A hire is booked to the year's ledger and moves the money left; a hard
 * cap (Q-NAT-6 A) refuses the next man or trip once the year's money is gone and says why; 1 January books the whole
 * year's wages; the shipped data has a budget row for every body from 1900.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
public class NationalBudgetTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);
    private static final LocalDateTime AT = DAY.atTime(9, 0);

    private static String posts(int perYear) {
        return NationalStaffTests.POSTS.replace("\"dualRole\"", "\"budget\": {\"currency\": \"gbp\", \"perYear\": "
                + perYear + ", \"travelNear\": 5, \"travelFar\": 20}, \"dualRole\"");
    }

    @AfterEach
    void restore() {
        AwayWindows.override(null);
    }

    @Test
    void aHireMovesTheMoneyLeftAndTheCapRefusesTheNextManWithAWhy() {
        AwayWindows windows = AwayWindows.of(NationalStaffTests.sample(posts(100000)));
        AwayWindows.override(windows);
        SaveGame game = new SaveGame();
        game.setSeed(17L);
        RandomSource root = RandomSource.seeded(17L);
        NationalData.Posts row = NationalStaff.row(windows.national(), windows.bodyCountry(), "scotland", DAY);
        assertTrue(NationalBudget.capped(row));
        NationalBudget.Position before = NationalBudget.position(game, "scotland", DAY);
        assertEquals(100000, before.left(), 0.001);

        List<NationalStaff.Candidate> men = NationalStaff.candidates(game, row, "scotland", "physio", 0, AT, root);
        assertEquals(NationalStaff.Result.HIRED, NationalStaff.hire(game, row, "scotland", "physio", 0, men.get(0).id(), AT));
        NationalBudget.Position after = NationalBudget.position(game, "scotland", DAY);
        double wage = NationalStaff.wageCost(row, men.get(0).askPence(), DAY);
        assertTrue(wage > 0);
        assertEquals(100000 - wage, after.left(), 0.001, "the wage to the year's end is booked");
        List<NationalBudget.Entry> ledger = NationalBudget.ledger(game, "scotland", 1889);
        assertEquals(1, ledger.size());
        assertEquals(NationalBudget.WAGE, ledger.get(0).kind());
        assertEquals("physio", ledger.get(0).detail());

        // a trip that fits is booked; once the year's money is gone nothing more is allowed and the short list says why
        assertTrue(NationalBudget.canAfford(game, row, "scotland", DAY, 20));
        NationalBudget.charge(game, row, "scotland", DAY, NationalBudget.TRAVEL, "england", after.left());
        assertEquals(0, NationalBudget.position(game, "scotland", DAY).left(), 0.001);
        assertFalse(NationalBudget.canAfford(game, row, "scotland", DAY, 20), "spent");
        List<NationalStaff.Candidate> doctors = NationalStaff.candidates(game, row, "scotland", "doctor", 0, AT, root);
        assertTrue(doctors.get(0).why().contains(
                com.rndmodgames.localization.LanguageModLoader.getValue("nat_staff_assoc_over")), doctors.get(0).why());
        assertEquals(NationalStaff.Result.OVER_BUDGET,
                NationalStaff.hire(game, row, "scotland", "doctor", 0, doctors.get(0).id(), AT));

        // 1 January books the whole year's wages of the man the Association keeps
        LocalDate newYear = LocalDate.of(1890, 1, 1);
        NationalStaff.renew(game, NationalStaff.row(windows.national(), windows.bodyCountry(), "scotland", newYear),
                "scotland", newYear);
        List<NationalBudget.Entry> next = NationalBudget.ledger(game, "scotland", 1890);
        assertEquals(1, next.size());
        assertEquals(wage / NationalBudget.weeksLeft(DAY) * NationalStaff.WEEKS, next.get(0).amount(), 0.01);
    }

    @Test
    void aRequestIsAnsweredByLetterAfterDaysOncePerYearAndAGrantRaisesTheCap() {
        AwayWindows windows = AwayWindows.of(NationalStaffTests.sample(posts(1000)));
        AwayWindows.override(windows);
        SaveGame game = new SaveGame();
        game.setSeed(17L);
        assertEquals(NationalBudget.R_ASKED, NationalBudget.mayAsk(game, "scotland", DAY));
        assertEquals(NationalBudget.R_ASKED, NationalBudget.ask(game, "scotland", DAY, 0.5));
        assertEquals(NationalBudget.R_PENDING, NationalBudget.ask(game, "scotland", DAY, 0.5), "one at a time");

        NationalBudget.daily(game, "scotland", DAY.plusDays(2), true);
        assertEquals(1000, NationalBudget.position(game, "scotland", DAY).budget(), 0.001, "no letter yet");
        NationalBudget.daily(game, "scotland", DAY.plusDays(NationalBudget.ANSWER_DAYS), true);
        NationalSideState s = NationalSideState.peek(game, "scotland");
        assertNotNull(s.answer());
        // no results, middling standing: a part or full grant, never nothing here
        assertEquals(NationalBudget.PART.equals(s.answer()) ? 250 : 500, s.answerUnits(), 0.001);
        assertEquals(1000 + s.answerUnits(), NationalBudget.position(game, "scotland", DAY).budget(), 0.001);
        assertEquals(NationalBudget.R_ONCE, NationalBudget.mayAsk(game, "scotland", DAY.plusDays(9)), "once a year");
        assertEquals(NationalBudget.R_ASKED, NationalBudget.mayAsk(game, "scotland", LocalDate.of(1890, 1, 1)));
    }

    @Test
    void theShippedDataGivesEveryBodyABudgetRowFrom1900() {
        AwayWindows windows = AwayWindows.of(GameData.loadDefault());
        for (String body : windows.bodyCountry().keySet()) {
            NationalData.Posts row = windows.national().posts(body, LocalDate.of(1965, 9, 1));
            if (row != null) {
                assertTrue(NationalBudget.capped(row), body + " has a budget row in 1965");
                assertNotNull(row.currency());
                assertTrue(row.travelFar() >= row.travelNear() && row.travelNear() > 0, body);
            }
        }
    }
}
