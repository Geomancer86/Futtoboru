package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;

/**
 * ENG65C-01b-B (D31): every 1965-66 First Division ground carries a value (placeholder), so an AI club pays ground
 * upkeep near Liverpool's scale, not the 1888 default's third of it.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class Eng65GroundValueTests extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aFirstDivisionGroundPaysUpkeepNearLiverpoolsScale() {
        Career1965 run = Career1965.start();
        LocalDate day = LocalDate.of(1965, 9, 6);
        BigDecimal mine = upkeep(run, run.game.getCurrentClub(), day);
        assertTrue(mine.signum() > 0, "Liverpool pays upkeep: " + mine);
        int n = 0;
        for (Competition c : run.game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (!"football-league-1965-66".equals(e.getDataId())) {
                    continue;
                }
                for (Long id : e.getParticipantClubsIds()) {
                    Club club = run.game.getClubById(id);
                    assertNotNull(club.getStadium(), club.getName());
                    assertTrue(club.getStadium().getValue().signum() > 0, club.getName() + " ground has a value");
                    BigDecimal u = upkeep(run, club, day);
                    assertTrue(u.compareTo(mine.multiply(new BigDecimal("0.25"))) > 0
                            && u.compareTo(mine.multiply(BigDecimal.valueOf(4))) < 0,
                            club.getName() + " upkeep " + u + " v Liverpool " + mine);
                    n++;
                }
            }
        }
        assertTrue(n >= 20, "the First Division was found: " + n);
    }

    private static BigDecimal upkeep(Career1965 run, Club club, LocalDate day) {
        ClubExpenses e = new ExpenseCalculator(run.app).calculateWeeklyExpenses(club, day.atStartOfDay());
        return e.getStadiumMaintenance().add(e.getPitchMaintenance());
    }
}
