package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.FixtureClash;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;

/** FIX-R88 (R88-02, -03, -05, -06). */
class FixR88Tests extends BaseTest {

    @Test
    void aNeutralCupTieSellsToTheCrowdItWillHoldAndAnyOtherMatchKeepsItsSale() {
        Match cup = new Match();
        cup.setMatchType(Match.CUP_MATCH);
        cup.setVenue("ground");
        int perDay = MatchSimulator.neutralCupDailyFloor(cup, 20000);
        assertTrue(perDay * MatchSimulator.SELLING_DAYS >= 20000 * MatchSimulator.NEUTRAL_CUP_FLOOR);
        Match home = new Match();
        home.setMatchType(Match.CUP_MATCH);
        assertEquals(0, MatchSimulator.neutralCupDailyFloor(home, 20000));
    }

    @Test
    void qualifyingRoundsAreSingularOrPlural() {
        assertEquals("1 qualifying round", AuthorityManager.qualifyingPhrase(1));
        assertEquals("2 qualifying rounds", AuthorityManager.qualifyingPhrase(2));
    }

    @Test
    void theClashLetterRestsTheMenWhereThereAreNoSubstitutes() {
        EngineTestWorld world = new EngineTestWorld(application, 3);
        Match early = world.leagueMatch(world.club(0), world.club(1));
        early.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        assertFalse(FixtureClash.substitutes(world.game, early));
        Match next = world.leagueMatch(world.club(0), world.club(2));
        next.setMatchDateTime(early.getMatchDateTime().plusDays(2));
        String body = FixtureClash.letter(world.game, world.club(0), early, next).getPlainTextMessage();
        assertTrue(body.contains("rest the men"), body);
        assertFalse(body.contains("rotating"), body);
    }
}
