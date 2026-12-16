package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;

/** BUG-08: the weekly judgement reads the club's debt level directly, for every club (no listener). */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class CommitteeDebtTests extends BaseTest {

    private SaveGame game;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private int week(Club club) {
        ClubCommittee c = new ClubCommittee();
        c.setKeepBalancePositive(false);
        LocalDateTime from = game.getGameDate();
        return CommitteeManager.weeklyDelta(club, CommitteeManager.leagueOf(game, club), c, from, from.plusDays(7),
                new HashMap<>());
    }

    private void debt(Club club, long owed, long facility) {
        Budget b = new Budget();
        b.setFacilityLimit(BigDecimal.valueOf(facility));
        club.setBudget(b);
        club.setClubBalance(BigDecimal.valueOf(-owed));
    }

    @Test
    void debtLevelThreeLowersConfidenceThatWeekForAnyClub() {
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (!c.getId().equals(mine.getId())) {
                other = c;
            }
        }
        for (Club club : new Club[] { mine, other }) {
            debt(club, 0, 1000);
            int clear = week(club);
            debt(club, 1500, 1000);
            assertEquals(3, BudgetManager.debtLevel(club));
            assertTrue(week(club) < clear, club.getName() + ": level 3 costs confidence");
            debt(club, 600, 1000);
            assertEquals(2, BudgetManager.debtLevel(club));
            assertEquals(1, CommitteeManager.debtWeight(club));
        }
    }

    @Test
    void theOverdraftIsCountedOnceAWeek() {
        // FIX-AGM: a club that promised to stay in credit and sits in the red zone lost 1 + 1 a week (broken promise
        // plus BUG-08's debt level); the same overdraft now costs the larger of the two
        Club club = game.getCurrentClub();
        ClubCommittee c = new ClubCommittee();
        c.setKeepBalancePositive(true);
        LocalDateTime inSeason = LocalDateTime.of(1888, 11, 3, 12, 0);
        debt(club, 600, 1000);
        assertEquals(2, BudgetManager.debtLevel(club));
        assertEquals(1, CommitteeManager.balanceWeight(club, c, inSeason));
        debt(club, 1500, 1000);
        assertEquals(2, CommitteeManager.balanceWeight(club, c, inSeason));
        debt(club, 10, 1000);
        assertEquals(1, CommitteeManager.balanceWeight(club, c, inSeason), "the broken promise alone");
        debt(club, 0, 1000);
        assertEquals(0, CommitteeManager.balanceWeight(club, c, inSeason));
    }

    @Test
    void theCloseSeasonOverdraftIsExpectedButNotADebtOverTheLimit() {
        Club club = game.getCurrentClub();
        ClubCommittee c = new ClubCommittee();
        c.setKeepBalancePositive(true);
        LocalDateTime summer = LocalDateTime.of(1888, 7, 4, 12, 0); // before the League's opening Saturday
        debt(club, 600, 1000);
        assertEquals(0, CommitteeManager.balanceWeight(club, c, summer));
        debt(club, 1500, 1000);
        assertEquals(2, CommitteeManager.balanceWeight(club, c, summer));
    }

    @Test
    void aSecretaryJustEngagedIsNotJudgedOnTheSeason() {
        ClubCommittee c = new ClubCommittee();
        LocalDateTime review = LocalDateTime.of(1889, 4, 24, 12, 0);
        c.setSecretarySince(review.minusDays(13));
        assertTrue(CommitteeManager.newMan(c, review));
        c.setSecretarySince(review.minusDays(120)); // DISMISS-1891: hired mid-season, judged on his own weeks only
        assertTrue(CommitteeManager.newMan(c, review));
        c.setSecretarySince(review.minusDays(CommitteeManager.NEW_MAN_DAYS + 1));
        assertFalse(CommitteeManager.newMan(c, review));
        c.setSecretarySince(null);
        assertFalse(CommitteeManager.newMan(c, review));
    }
}
