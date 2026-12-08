package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;

/**
 * FIX-WAGEBAND65 (D31): the committee's expectations letter printed its weekly wage band (already in the club's money,
 * m$n for Boca 1965) through the pound formatter, which turned it into m$n a second time: a week's band of
 * $22,470,540.96 m$n against a balance of $11,646,000. The line now reads the band in the club's money as it is.
 */
@Tag("slow")
class WageBand65Tests extends BaseTest {

    @Test
    void boca1965BandIsAWeekNotTheBalance() {
        check(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false),
                LocalDate.of(1965, 4, 10), "m$n");
    }

    @Test
    void liverpool1965BandStaysInProportion() {
        check(Career1965.start(), LocalDate.of(1965, 8, 10), "£");
    }

    @Test
    void stAndrews1891BandReadsInItsMoney() {
        check(Career1965.start("1891", "argentina", "st-andrews-athletic-ar", List.of("argentina"), false,
                LocalDateTime.of(1855, 1, 1, 0, 0)), LocalDate.of(1891, 4, 20), null);
    }

    private static void check(Career1965 run, LocalDate to, String mark) {
        try {
            run.playTo(to);
            Club own = run.game.getCurrentClub();
            assertNotNull(own.getCommittee(), "the committee has met");
            BigDecimal band = Committee.bandWeekly(own);
            BigDecimal balance = own.getClubBalance();
            String shown = BookMoney.text(own, band);
            String line = CommitteeManager.expectationLines(run.game, own.getCommittee(), own).stream()
                    .filter(l -> l.contains("weekly wage")).findFirst().orElse("");
            System.out.println("WAGEBAND65 " + own.getName() + " band " + shown + " balance "
                    + BookMoney.text(own, balance) + " | " + line);
            assertTrue(line.contains(shown), "the letter shows the band in the club's money: " + line + " / " + shown);
            if (mark != null) {
                assertTrue(shown.contains(mark), shown);
            }
            if (balance.signum() > 0) {
                assertTrue(band.multiply(BigDecimal.TEN).compareTo(balance) < 0,
                        "a week's band " + shown + " is a small part of the balance " + balance);
            }
        } finally {
            Career1965.finish();
        }
    }
}
