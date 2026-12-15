package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;

/**
 * FIX-ENG65M (REV-ENG65-MONEY cards ENG65M-01..03): an England 1965-66 start as Lincoln City (seeded, instant result),
 * read on day one. The ask band of a pack-paid club reaches its best-paid man and agrees with the committee's
 * alone-limit; a Fourth Division man's renewal ask sits near his wage; a pack-bill club opens within its means.
 */
@Tag("slow")
class FixEng65MoneyTest {

    private static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965-66", "england", "lincoln-city", List.of("england", "scotland"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static Club club(String dataId) {
        return run.game.getAllClubs().stream().filter(c -> dataId.equals(c.getDataId())).findFirst().orElseThrow();
    }

    /** ENG65M-01: Liverpool's ask band tops at its best-paid man, the committee's band at the same wage */
    @Test
    void askBandReachesTheGoingWageAndAgreesWithTheCommittee() {
        Club liverpool = club("liverpool");
        int season = ContractCalendar.seasonOf(run.today());
        ContractBand band = ContractManager.bandOf(run.game, liverpool, season + 1);
        BigDecimal going = StartingTerms.goingWage(liverpool);
        assertNotNull(going);
        assertTrue(going.compareTo(new BigDecimal("100")) > 0, "the pack pays above the leading band's 100: " + going);
        assertEquals(0, going.compareTo(band.getSeasonWageMax()), "ask band top " + band.getSeasonWageMax());
        BigDecimal committee = Committee.bandWeekly(liverpool);
        assertTrue(committee.subtract(band.getSeasonWageMax()).abs().compareTo(BigDecimal.ONE) <= 0,
                "one band for asks and committee: " + committee + " v " + band.getSeasonWageMax());
    }

    /** ENG65M-02: a Lincoln man's renewal ask sits near his wage (median 0.7-1.5 of it) */
    @Test
    void fourthDivisionRenewalAsksSitNearTheWage() {
        Club lincoln = run.game.getCurrentClub();
        LocalDate day = run.today();
        int season = ContractCalendar.seasonOf(day);
        ContractBand mb = StartingTerms.meansBand(run.game, lincoln, ContractManager.bandOf(run.game, lincoln, season + 1),
                season + 1, day);
        List<Double> ratios = new ArrayList<>();
        for (Player p : lincoln.getPlayers()) {
            PlayerContract c = lincoln.getContractForPlayer(p.getId());
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0) {
                ratios.add(ContractTerms.askingWage(p, mb, day).doubleValue() / c.getWeeklyWage().doubleValue());
            }
        }
        ratios.sort(null);
        double median = ratios.get(ratios.size() / 2);
        assertTrue(median >= 0.7 && median <= 1.5, "median ask/wage " + median + " " + ratios);
    }

    /** ENG65M-03: the pack-bill clubs open within their means (was 60 of 297 over, Lincoln 500 on 274) */
    @Test
    void packBillClubsOpenWithinTheirMeans() {
        LocalDate day = run.today();
        int season = ContractCalendar.seasonOf(day);
        Club lincoln = run.game.getCurrentClub();
        BigDecimal means = StartingTerms.engagingMeans(run.game, lincoln, season, day);
        assertTrue(ContractTerms.wageBill(lincoln, false).compareTo(means) <= 0,
                "Lincoln bill " + ContractTerms.wageBill(lincoln, false) + " means " + means);
        int n = 0;
        List<String> over = new ArrayList<>();
        for (Club c : run.game.getAllClubs()) {
            if (c.getPlayers() == null || c.getPlayers().isEmpty() || StartingTerms.goingWage(c) == null) {
                continue;
            }
            n++;
            BigDecimal m = StartingTerms.engagingMeans(run.game, c, season, day);
            if (m != null && ContractTerms.wageBill(c, false).compareTo(m) > 0) {
                over.add(c.getDataId() + " " + ContractTerms.wageBill(c, false) + "/" + m);
            }
        }
        assertTrue(n > 50, "pack clubs read: " + n);
        assertTrue(over.size() <= n / 20, over.size() + " of " + n + " over means: " + over);
    }

    /** FIX-JUJ-C: with the ask cap at 1.0 of the means (was 2.0) a renewal ask does not fall far below the wage the man has */
    @Test
    void renewalAsksDoNotFallFarBelowCurrentWages() {
        LocalDate day = run.today();
        int season = ContractCalendar.seasonOf(day);
        for (String id : List.of("liverpool", "lincoln-city")) {
            Club c = club(id);
            ContractBand mb = StartingTerms.meansBand(run.game, c, ContractManager.bandOf(run.game, c, season + 1),
                    season + 1, day);
            List<Double> ratios = new ArrayList<>();
            List<Double> raw = new ArrayList<>();
            ContractBand plain = ContractManager.bandOf(run.game, c, season + 1);
            for (Player p : c.getPlayers()) {
                PlayerContract k = c.getContractForPlayer(p.getId());
                if (k != null && !k.isAmateur() && k.getWeeklyWage() != null && k.getWeeklyWage().signum() > 0) {
                    raw.add(ContractTerms.askingWage(p, plain, day).doubleValue() / k.getWeeklyWage().doubleValue());
                    ratios.add(ContractTerms.askingWage(p, mb, day).doubleValue() / k.getWeeklyWage().doubleValue());
                }
            }
            raw.sort(null);
            ratios.sort(null);
            assertTrue(ratios.get(ratios.size() / 2) >= 0.75, id + " median ask/wage " + ratios);
        }
    }
}
