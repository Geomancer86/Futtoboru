package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * MONEY-EVENTS: a dated club money event moves the balance on its day for an AI club and the player's club (a letter
 * for the player only), a loan is repaid by its terms on each anniversary, and the ledger survives a save. Fictional
 * rows only: no real event is data yet.
 */
class MoneyEventsTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private Club ai;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        ai = ContractManager.uniqueClubs(game).stream().filter(c -> c != mine).findFirst().orElseThrow();
        mine.setClubBalance(new BigDecimal("1000"));
        ai.setClubBalance(new BigDecimal("1000"));
    }

    private static MoneyEvents.Row row(String id, Club club, LocalDate day, String amount, String kind,
            String perSeason, int years) {
        return new MoneyEvents.Row(id, club.getDataId(), day, new BigDecimal(amount), kind, null,
                perSeason != null ? new BigDecimal(perSeason) : null, years, "towards the test works", "placeholder");
    }

    @Test
    void aGrantReachesAnAiClubAndThePlayersClubOnItsDay() {
        LocalDate day = LocalDate.of(1966, 8, 4);
        List<MoneyEvents.Row> rows = List.of(row("t-grant-me", mine, day, "250", "grant", null, 0),
                row("t-grant-ai", ai, day, "100", "grant", null, 0));
        List<Message> letters = new ArrayList<>();

        assertEquals(0, MoneyEvents.daily(game, day.minusDays(1), rows, letters::add));
        assertEquals(new BigDecimal("1000"), mine.getClubBalance());

        assertEquals(2, MoneyEvents.daily(game, day, rows, letters::add));
        assertEquals(0, new BigDecimal("1250").compareTo(mine.getClubBalance()));
        assertEquals(0, new BigDecimal("1100").compareTo(ai.getClubBalance()));
        assertEquals(1, letters.size(), "only the player's club gets a letter");
        assertTrue(letters.get(0).getPlainTextMessage().contains("towards the test works"));
        assertEquals(0, new BigDecimal("250").compareTo(MoneyEvents.receivedSince(mine, null)));

        assertEquals(0, MoneyEvents.daily(game, day, rows, letters::add), "a day books once");
        assertEquals(0, new BigDecimal("1250").compareTo(mine.getClubBalance()));
    }

    @Test
    void aLoanIsRepaidByItsTermsEachAnniversaryUntilClear() {
        LocalDate day = LocalDate.of(1966, 8, 4);
        List<MoneyEvents.Row> rows = List.of(row("t-loan", ai, day, "300", "loan", "100", 3));
        MoneyEvents.daily(game, day, rows, null);
        assertEquals(0, new BigDecimal("1300").compareTo(ai.getClubBalance()));
        assertEquals(0, new BigDecimal("300").compareTo(MoneyEvents.owed(ai)));
        assertEquals(0, BigDecimal.ZERO.compareTo(MoneyEvents.receivedSince(ai, null)), "a loan is debt, not income");

        for (int year = 1967; year <= 1970; year++) {
            MoneyEvents.daily(game, LocalDate.of(year, 8, 4), rows, null);
        }
        assertEquals(0, new BigDecimal("1000").compareTo(ai.getClubBalance()), "three repayments of 100, no fourth");
        assertEquals(0, BigDecimal.ZERO.compareTo(MoneyEvents.owed(ai)));
        assertEquals(0, new BigDecimal("300").compareTo(MoneyEvents.repaidSince(ai, null)));
    }

    @Test
    void theLedgerSurvivesASaveRoundTripAndAnOldSaveHasNone() {
        LocalDate day = LocalDate.of(1966, 8, 4);
        MoneyEvents.daily(game, day, List.of(row("t-loan2", mine, day, "300", "loan", "100", 3)), null);
        assertEquals(1, mine.getMoneyEvents().size());

        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "MONEY-EVENTS", game.getGameDate()));
        assertTrue(result.isLoaded(), result.toString());
        Club reloaded = result.getGame().getCurrentClub();
        assertEquals(1, reloaded.getMoneyEvents().size());
        assertEquals(0, new BigDecimal("300").compareTo(MoneyEvents.owed(reloaded)));
        assertEquals("t-loan2", reloaded.getMoneyEvents().get(0).getEventId());

        assertTrue(new Club().getMoneyEvents().isEmpty(), "a club with no ledger reads as empty");
    }
}
