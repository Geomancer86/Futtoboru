package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;

/** NATARG-20: the friendly guarantee's log line names each club's sum in the club's own money. */
class FixNatArgGuaranteeTests extends BaseTest {

    @Test
    void theLogLineUsesTheClubsCurrencyNotPounds() {
        Club home = new Club("Talleres");
        home.setBookCurrency("ars");
        Club away = new Club("Belgrano");
        away.setBookCurrency("ars");
        Match match = new Match();
        match.setId(7L);
        String line = FriendlyGuarantee.logLine(match, home, away, new BigDecimal("12000.00"), new BigDecimal("12000.00"));
        assertTrue(line.contains(BookMoney.text(home, new BigDecimal("12000.00"))), "the club's own text: " + line);
        assertTrue(line.contains("Talleres pay") && line.contains("Belgrano"), line);
    }
}
