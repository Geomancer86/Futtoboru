package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ARG-RULES: a club's pase (market system PASE, from the data) bars a free signing of its man, the AI's clubs too. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class PaseTests extends BaseTest {

    private static final LocalDate PROFESSIONAL = LocalDate.of(1935, 6, 1);

    private SaveGame game;
    private Club mine;
    private Club seller;
    private Club otherAi;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        List<Club> ai = ContractManager.uniqueClubs(game).stream()
                .filter(c -> c != mine && !c.getPlayers().isEmpty()).toList();
        seller = ai.get(0);
        otherAi = ai.get(1);
        Country arg = new Country();
        arg.setDataId("argentina");
        seller.setCountry(arg);
        otherAi.setCountry(arg);
        mine.setCountry(arg);
    }

    @Test
    void aPaseHeldManCannotSignElsewhereWithoutASale() {
        Player man = seller.getPlayers().get(0);
        assertTrue(Pase.holds(game, seller, PROFESSIONAL), "market-argentina-1934 is PASE");
        assertTrue(Pase.blocks(game, seller, mine, man, PROFESSIONAL), "the player's club");
        assertTrue(Pase.blocks(game, seller, otherAi, man, PROFESSIONAL), "an AI club, the same call");
        assertFalse(Pase.blocks(game, seller, seller, man, PROFESSIONAL), "his own club");
        assertFalse(Pase.holds(game, seller, LocalDate.of(1925, 6, 1)), "strictly amateur then: no pase");
    }

    @Test
    void aManOfAFreeMarketIsNotBlocked() {
        Player man = seller.getPlayers().get(0);
        Country england = new Country();
        england.setDataId("england");
        seller.setCountry(england);
        assertFalse(Pase.blocks(game, seller, mine, man, PROFESSIONAL));
    }

    @Test
    void theWhyLineNamesThePaseAndSendRefusesAnAiOfferToo() {
        Player man = seller.getPlayers().get(0);
        assertEquals(Signings.WHY_PASE, Signings.whyNot(game, mine, man, PROFESSIONAL));
        assertTrue(Signings.gateRefuses(game, otherAi, man, PROFESSIONAL));
    }
}
