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
        // FIX-RED: day one, before the committee's first day: the offer over the club's means went to an automatic
        // 0-1 "vote" of no committee; now the club's seeded committee is made and votes
        assertNotNull(club.getCommittee(), "the committee that voted on his wage");
        org.junit.jupiter.api.Assertions.assertFalse(club.getCommittee().getMembers().isEmpty());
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

    /** AGM-01c: the bot settles its annual meeting the turn it reads the letter: terms accepted when offered. */
    @Test
    void theBotSettlesItsAnnualMeeting() {
        PlayerBot bot = PlayerBot.newGame(1888L, new PlayerBot.Strategy());
        SaveGame g = bot.game();
        Club club = g.getCurrentClub();
        if (club.getCommittee() == null) {
            club.setCommittee(new com.rndmodgames.futtoboru.data.ClubCommittee());
        }
        club.getCommittee().setSecretaryId(g.getOwner().getId());
        club.getCommittee().setConfidence(60);
        var r = com.rndmodgames.futtoboru.engine.season.AnnualMeeting.build(club, club.getCommittee(), null, null, null,
                1888, g.getGameDate().minusDays(300), g.getGameDate());
        org.junit.jupiter.api.Assertions.assertTrue(r.isReengaged());
        g.getAnnualMeetings().add(r);
        com.rndmodgames.futtoboru.data.Message m = new com.rndmodgames.futtoboru.data.Message();
        m.setMessageType(com.rndmodgames.futtoboru.engine.season.AnnualMeeting.MSG_MEETING);
        m.setTitle("AGM");
        m.setPlainTextMessage("AGM");
        m.setIsRead(false);
        m.setIsDeleted(false);
        bot.engine().getMessageManager().deliverMessage(m);

        bot.readInbox();
        org.junit.jupiter.api.Assertions.assertTrue(r.isDecided());
        org.junit.jupiter.api.Assertions.assertTrue(r.isAccepted());
        org.junit.jupiter.api.Assertions.assertTrue(m.getIsRead());
    }
}
