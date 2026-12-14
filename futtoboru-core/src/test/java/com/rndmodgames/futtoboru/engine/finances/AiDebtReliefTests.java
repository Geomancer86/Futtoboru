package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-ARGM-08 (D31): an AI member club in debt spends less beyond wages and its members' appeal pays some back */
class AiDebtReliefTests extends BaseTest {

    private static Club club(SaveGame g, long balance, int socios) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setName("C" + c.getId());
        c.setClubBalance(BigDecimal.valueOf(balance));
        ClubMembership m = new ClubMembership();
        m.setSocios(socios);
        c.setMembership(m);
        g.getAllClubs().add(c);
        return c;
    }

    private static void manage(SaveGame g, Club c) {
        Person p = new Person();
        p.setCurrentClubId(c.getId());
        g.setOwner(p);
    }

    @Test
    void anAiMemberClubInDebtKeepsHalfItsOtherSpendingAndTheOthersKeepAll() {
        SaveGame g = new SaveGame();
        Club debt = club(g, -1000, 500);
        Club fine = club(g, 1000, 500);
        Club mine = club(g, -1000, 500);
        Club noMembers = club(g, -1000, 0);
        manage(g, mine);
        assertEquals(0, BigDecimal.valueOf(AiDebtRelief.SPEND_FACTOR).compareTo(AiDebtRelief.spendFactor(g, debt)));
        assertEquals(BigDecimal.ONE, AiDebtRelief.spendFactor(g, fine));
        assertEquals(BigDecimal.ONE, AiDebtRelief.spendFactor(g, mine));
        // ENG65C-06: a club without members in debt trims as well (no appeal)
        assertEquals(0, BigDecimal.valueOf(AiDebtRelief.SPEND_FACTOR).compareTo(AiDebtRelief.spendFactor(g, noMembers)));
        assertFalse(AiDebtRelief.appeal(g, noMembers, LocalDateTime.of(1967, 5, 1, 0, 0)));
    }

    @Test
    void theMembersAppealPaysAShareOfTheDebtBackOnTheFirstMonday() {
        SaveGame g = new SaveGame();
        Club debt = club(g, -1000, 500);
        Club mine = club(g, -1000, 500);
        manage(g, mine);
        assertTrue(AiDebtRelief.appeal(g, debt, LocalDateTime.of(1967, 5, 1, 0, 0)));
        assertEquals(0, new BigDecimal("-960.00").compareTo(debt.getClubBalance()));
        assertFalse(AiDebtRelief.appeal(g, mine, LocalDateTime.of(1967, 5, 1, 0, 0)));
        assertEquals(0, new BigDecimal("-1000").compareTo(mine.getClubBalance()));
        assertEquals(0, AiDebtRelief.daily(g, java.time.LocalDate.of(1967, 5, 9))); // not a first Monday
    }

    /** FIX-ARGM-08: the static contract calendar is England's in a class that did not set one, whatever ran before */
    @Test
    void aClassStartsOnEnglandsContractCalendar() {
        assertFalse(ContractCalendar.isCalendarYear());
    }
}
