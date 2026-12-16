package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** DESK-01c: the "While you were away" note: days, three results, two letters, a balance change and the stop. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class AwaySummaryTests extends BaseTest {

    @Test
    void threeResultsTwoLettersAndABalanceChange() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> !c.getId().equals(club.getId())).findFirst().orElseThrow();
        club.setClubBalance(new BigDecimal("100.00"));
        AwaySummary.Start start = AwaySummary.start(game);

        for (int i = 0; i < 3; i++) {
            Match m = new Match();
            m.setId(game.getIdAllocator().nextId());
            m.setHomeClubId(i == 1 ? other.getId() : club.getId());
            m.setAwayClubId(i == 1 ? club.getId() : other.getId());
            m.setHomeGoals(i + 1);
            m.setAwayGoals(0);
            club.getPlayedMatches().add(m);
        }
        for (String title : List.of("first letter", "second letter")) {
            Message m = new Message();
            m.setTitle(title);
            m.setMessageType("TEST_AWAY");
            m.setIsRead(false);
            m.setIsDeleted(false);
            application.getGameEngine().getMessageManager().deliverMessage(m);
        }
        club.setClubBalance(new BigDecimal("87.50"));
        game.setGameDate(game.getGameDate().plusDays(12));

        AwaySummary s = AwaySummary.of(game, start, "Stopped: test");
        assertEquals(12, s.days);
        assertEquals(3, s.results.size());
        assertEquals(LanguageModLoader.format("away_summary_result", club.getName(), 1, 0, other.getName()),
                s.results.get(0));
        assertEquals(LanguageModLoader.format("away_summary_result", other.getName(), 2, 0, club.getName()),
                s.results.get(1));
        assertEquals(List.of("first letter", "second letter"), s.letters);
        assertEquals(0, new BigDecimal("-12.50").compareTo(s.balanceChange));

        List<String> lines = s.lines();
        assertEquals(LanguageModLoader.format("away_summary_days", 12, GameFormat.mediumDate(s.to)), lines.get(0));
        assertTrue(lines.contains(LanguageModLoader.format("away_summary_letters", 2, "first letter; second letter")),
                lines.toString());
        assertTrue(lines.contains(LanguageModLoader.format("away_summary_balance_down", Money.format(new BigDecimal(
                "12.50")), Money.format(new BigDecimal("87.50")))), lines.toString());
        assertEquals("Stopped: test", lines.get(lines.size() - 1));
    }

    @Test
    void aQuietRunSaysNoMatchAndNoBalanceLineAfterLeavingTheClub() {
        SaveGame game = NewGameFixture.newGame(application);
        AwaySummary.Start start = AwaySummary.start(game);
        game.setGameDate(game.getGameDate().plusDays(3));
        AwaySummary quiet = AwaySummary.of(game, start, null);
        assertTrue(quiet.lines().contains(LanguageModLoader.getValue("away_summary_no_results")));
        assertTrue(quiet.letters.isEmpty());
        assertEquals(0, BigDecimal.ZERO.compareTo(quiet.balanceChange));

        AwaySummary.Start elsewhere = new AwaySummary.Start(start.date(), -1L, start.balance(), start.letters(),
                start.played());
        assertNull(AwaySummary.of(game, elsewhere, null).balanceChange);
    }
}
