package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;

/** BUG-08: the weekly judgement reads the club's debt level directly, for every club (no listener). */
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
}
