package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;

/**
 * ECO-SCO65 (D80): a Scottish League club of 1965-66 reads the Scottish economy row (country scotland, dated data),
 * not the generic `other` row; Celtic and a Second Division club open with a wage bill within their means.
 */
@Tag("slow")
class EcoSco65Test {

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

    private static ClubEconomy economy(Club c, int season) {
        return ClubEconomies.ofSeason(c, season, ContractManager.standingOf(run.game, c, season));
    }

    @Test
    void scottishClubsReadTheScottishRowAndEnglishOnesDoNot() {
        int season = ContractCalendar.seasonOf(run.today()) + 1; // the start is April 1965: the 1965-66 rows open in July
        for (String id : List.of("celtic", "brechin-city")) {
            ClubEconomy e = economy(club(id), season);
            assertEquals("scotland", e.getCountry(), id);
            assertEquals(42.0, e.admissionPence(com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH), id);
            assertTrue(e.leagueCrowd(new BigDecimal("28200"), 1) > 0, id + " has a crowd curve");
        }
        ClubEconomy english = economy(club("lincoln-city"), season);
        assertNull(english.getCountry());
        assertEquals(48.0, english.admissionPence(com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH));
    }

    @Test
    void celticAndASecondDivisionClubOpenWithinTheirMeans() {
        LocalDate day = run.today();
        int season = ContractCalendar.seasonOf(day);
        for (String id : List.of("celtic", "brechin-city")) {
            Club c = club(id);
            BigDecimal means = StartingTerms.engagingMeans(run.game, c, season, day);
            BigDecimal bill = ContractTerms.wageBill(c, false);
            assertNotNull(means, id);
            assertTrue(bill.compareTo(means) <= 0, id + " bill " + bill + " v means " + means);
        }
    }
}
