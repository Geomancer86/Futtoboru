package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.cup.ContinentalCups;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.tables.person.SecretaryProfileCard;

/**
 * REV65-03/04/08 (D31): a 1965 manager's club pages read his title and the rung's audience words, and a background
 * club of the world keeps its books at the season's scale.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class Rev6508Tests extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aManagersClubReadsManagerAndTheManagerRungWords() {
        Career1965 run = Career1965.start();
        Club club = run.game.getCurrentClub();
        assertEquals("Manager", RoleTitles.shown(run.game, club), "England 1965 is on the manager rung");
        assertEquals("sp_title_mgr", SecretaryProfileCard.rungKey(run.game, club, "sp_title"));
        assertEquals("sp_aud_peers_mgr", SecretaryProfileCard.rungKey(run.game, club, "sp_aud_peers"));
    }

    @Test
    void aNationalManagerWithoutAClubReadsManagerWords() {
        Career1965 run = Career1965.start();
        com.rndmodgames.futtoboru.engine.internationals.NationalJob.appoint(run.game, "scotland",
                run.game.getGameDate().toLocalDate(), true, null);
        assertEquals("sp_title_mgr", SecretaryProfileCard.rungKey(run.game, null, "sp_title"));
    }

    @Test
    void aBackgroundClubPaysAndKeepsItsBooksAtTheSeasonsScale() {
        Career1965 run = Career1965.start();
        LocalDate day = LocalDate.of(1965, 9, 6);
        Club c = ContinentalCups.foreignClub(run.game, "european-cup-norway", "Champions of Norway", day,
                RandomSource.seeded(1L));
        ContinentalCups.ensureSquad(run.game, c, day, RandomSource.seeded(1L));
        ClubExpenses foreign = new ExpenseCalculator(run.app).calculateWeeklyExpenses(c, day.atStartOfDay());
        ClubExpenses own = new ExpenseCalculator(run.app).calculateWeeklyExpenses(run.game.getCurrentClub(),
                day.atStartOfDay());
        assertTrue(foreign.getPlayerWages().compareTo(own.getPlayerWages().divide(BigDecimal.TEN)) > 0,
                "its men are paid about as the world's men are: " + foreign.getPlayerWages() + " vs "
                        + own.getPlayerWages());
        assertTrue(c.getClubBalance().compareTo(foreign.getTotalExpenses().multiply(BigDecimal.valueOf(26))) > 0,
                "a season of its bill in the bank: " + c.getClubBalance());
    }
}
