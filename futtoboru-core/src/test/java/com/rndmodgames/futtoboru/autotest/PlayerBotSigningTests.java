package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * S-02: the bot's signing step (R-07, the Shortlist's Offer and SigningForm's Send): the man listed longest gets an
 * offer, one open at a time; refused, he leaves the list.
 */
class PlayerBotSigningTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theBotOffersTheManListedLongestOneAtATime() {
        PlayerBot bot = PlayerBot.newGame(1888L, new PlayerBot.Strategy());
        SaveGame g = bot.game();
        Club club = g.getCurrentClub();
        com.rndmodgames.futtoboru.engine.recruitment.Recruitment.afterDay(g, g.getGameDate(), bot.app.random());
        Player first = null;
        Player second = null;
        for (Candidate c : CandidatePools.inRegion(g, CandidatePools.regionOf(club).dataId())) {
            Player p = c.getPlayer();
            if (p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), g.getGameDate()) >= Signings.MIN_AGE) {
                if (first == null) {
                    first = p;
                } else if (second == null) {
                    second = p;
                }
            }
        }
        assertNotNull(second, "two men in the club's region");
        Shortlists.add(g, club, first, g.getGameDate());
        Shortlists.add(g, club, second, g.getGameDate());

        bot.sign(club);
        Offer o = Signings.openOffer(g, club.getId(), first.getId());
        assertNotNull(o, "the man listed longest gets the offer");
        assertEquals(1, bot.actions.offersMade);
        bot.sign(club);
        assertNull(Signings.openOffer(g, club.getId(), second.getId()), "one offer open at a time");

        o.setStatus(Offer.REFUSED);
        bot.sign(club);
        assertEquals(1, bot.actions.refusals);
        org.junit.jupiter.api.Assertions.assertFalse(Shortlists.entry(g, club.getId(), first.getId()).isListed(),
                "refused, he is removed");
        assertNull(Signings.openOffer(g, club.getId(), second.getId()), "the next offer waits for its day");
    }
}
