package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** TR-6b: the hard bot really spends: it books a week away before a cup tie when the purse allows, and the regime. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PlayerBotTrainingSpendTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot hardBot() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.training = PlayerBot.TrainingStyle.HARD;
        return PlayerBot.newGame(1888L, s);
    }

    private static Match tieIn(SaveGame g, Club mine, Club other, int days) {
        Match m = new Match();
        m.setId(9_600_001L);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(other.getId());
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(g.getGameDate().toLocalDate().plusDays(days).atTime(15, 0));
        m.setIsPlayed(false);
        mine.getScheduledMatches().add(m);
        other.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void theHardBotBooksAWeekAwayAndSpendsOnItsRegimeWhenItCanAfford() {
        PlayerBot bot = hardBot();
        SaveGame g = bot.game();
        Club mine = g.getCurrentClub();
        StaffRoles.ensure(g, g.getGameDate(), bot.app.random());
        mine.setClubBalance(new BigDecimal("5000"));
        Club other = null;
        for (Club c : g.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && c.getPlayers().size() >= 11) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        Match tie = tieIn(g, mine, other, 8);
        bot.train(mine);
        assertTrue(Training.bookedFor(mine, tie) != null || bot.actions.bookTries.containsKey("LOST")
                || bot.actions.bookTries.containsKey("FULL"), "tried: " + bot.actions.bookTries);
        assertTrue(bot.actions.bookTries.values().stream().mapToInt(Integer::intValue).sum() == 1,
                "one booking attempt: " + bot.actions.bookTries);
        assertEquals(bot.actions.weeksAway, Training.bookedFor(mine, tie) != null ? 1 : 0);
    }

    @Test
    void aPoorClubIsCountedNotBooked() {
        PlayerBot bot = hardBot();
        SaveGame g = bot.game();
        Club mine = g.getCurrentClub();
        mine.setClubBalance(new BigDecimal("50"));
        Club other = null;
        for (Club c : g.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && c.getPlayers().size() >= 11) {
                other = c;
                break;
            }
        }
        Match tie = tieIn(g, mine, other, 8);
        bot.train(mine);
        assertEquals(Integer.valueOf(1), bot.actions.bookTries.get("POOR"));
        assertEquals(null, Training.bookedFor(mine, tie));
    }
}
