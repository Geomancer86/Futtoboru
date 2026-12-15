package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;

/**
 * ECO-ARG-MEANS (D85, D31): an Argentine club opens on a wage bill within its committee's means, so a normal signing
 * passes the vote. Before it the means reckoned the gates at the raw economy price (4d, about m$n 11 in 1967) while
 * the gate charged the dated table's m$n 80: Boca opened on m$n 653k a week against means of 351k and every new wage,
 * the player's and the AI's, was refused. Books level, at the start of the 1967 and 1965 careers.
 */
@Tag("slow")
class EcoArgMeansTests {

    private static final List<String> CLUBS_1967 = List.of("boca-juniors", "river-plate-buenos-aires",
            "racing-club-avellaneda", "club-atletico-lanus", "club-atletico-atlanta", "flandria-1965");

    @Test
    void the1967ClubsOpenWithinTheirMeansAndANormalSigningPasses() {
        Career1965 run = Career1965.start("1967", "argentina", "boca-juniors", List.of("argentina"), false);
        try {
            check(run, CLUBS_1967);
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void the1965MidClubsOpenWithinTheirMeans() {
        Career1965 run = Career1965.start("1965", "argentina", "club-atletico-lanus", List.of("argentina"), false);
        try {
            check(run, List.of("boca-juniors", "club-atletico-lanus", "club-atletico-atlanta"));
        } finally {
            Career1965.finish();
        }
    }

    private static void check(Career1965 run, List<String> ids) {
        LocalDate day = run.game.getGameDate().toLocalDate();
        int season = ContractCalendar.seasonOf(day);
        for (String id : ids) {
            Club c = run.game.getAllClubs().stream().filter(x -> id.equals(x.getDataId())).findFirst().orElse(null);
            assertNotNull(c, id);
            BigDecimal bill = ContractTerms.wageBill(c, false);
            BigDecimal means = StartingTerms.engagingMeans(run.game, c, season, day);
            assertNotNull(means, id + " has means");
            assertTrue(bill.compareTo(means) <= 0, id + ": bill " + bill + " within means " + means);
            // a normal signing: a man at the club's average paid wage
            int paid = 0;
            BigDecimal sum = BigDecimal.ZERO;
            for (PlayerContract k : c.getPlayerContracts()) {
                if (k != null && !k.isAmateur() && k.getWeeklyWage() != null && k.getWeeklyWage().signum() > 0) {
                    paid++;
                    sum = sum.add(k.getWeeklyWage());
                }
            }
            assertTrue(paid > 0, id + " pays its men");
            BigDecimal wage = sum.divide(BigDecimal.valueOf(paid), 2, RoundingMode.HALF_UP);
            assertTrue(Committee.previewSigning(run.game, c, wage).approved(),
                    id + ": a man at the average wage " + wage + " passes (bill " + bill + ", means " + means + ")");
        }
    }
}
