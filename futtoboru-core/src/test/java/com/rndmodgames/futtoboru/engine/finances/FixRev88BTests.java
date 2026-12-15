package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-REV88-B: committee words on the Finances page, the guarantee above the gate, the live away take. */
class FixRev88BTests extends BaseTest {

    private Match friendly(EngineTestWorld world, Club home, Club away, String gate) {
        Match match = world.leagueMatch(home, away);
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        match.setMatchRevenue(new BigDecimal(gate));
        match.setAttendance(800);
        match.setFriendlyTerms(new FriendlyTerms(60, 0)); // 60s = 3 pounds against a gate of 1.51
        return match;
    }

    @Test
    void committeeWordsHaveNoChairmanOrDirectors() {
        for (String key : new String[] { "finances_transfer_budget_line_committee", "finances_ask_ground_committee",
                "finances_ask_money_yes_committee", "finances_ask_money_no_committee",
                "finances_ask_ground_yes_committee", "finances_ask_ground_no_committee" }) {
            assertTrue(LanguageModLoader.hasValue(key), key);
            String text = LanguageModLoader.getValue(key).toLowerCase();
            assertFalse(text.contains("chairman") || text.contains("director") || text.contains("board"), text);
        }
    }

    @Test
    void awayTakeIsTheExpectedGuaranteeWhileTheMatchIsOnThenTheBookedOne() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setClubBalance(BigDecimal.TEN);
        away.setClubBalance(BigDecimal.TEN);
        Match match = friendly(world, home, away, "1.51");
        GateFacts.Facts live = GateFacts.of(world.game, away, home, match, null, away);
        assertEquals(0, BookMoney.toBooks(away, new BigDecimal("3.00")).compareTo(live.take()), "the guarantee, not nothing");
        FriendlyGuarantee.book(world.game, match, home, away);
        assertEquals(0, new BigDecimal("3.00").compareTo(match.getGuarantee()));
    }

    @Test
    void theLetterNamesWhoBoreTheLossWhenTheGuaranteeTopsTheGate() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        Match match = friendly(world, home, away, "1.51");
        match.setHomeGoals(1);
        match.setAwayGoals(0);
        match.setGuarantee(new BigDecimal("3.00"));
        String text = new MessageManager(application).createMatchResultMessage(match, home, away).getPlainTextMessage();
        assertTrue(text.contains(home.getName() + " paid the rest"), text);
    }
}
