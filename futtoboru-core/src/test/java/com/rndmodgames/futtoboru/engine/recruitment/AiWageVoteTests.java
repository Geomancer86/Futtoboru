package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * R-07w (D31): an AI secretary lives by the player's wage rule: a wage above the committee's band goes to its vote
 * (no letter), within it needs none; an AI club does not leave terms lying (stale ones are withdrawn).
 */
class AiWageVoteTests extends BaseTest {

    private static final LocalDateTime MON = LocalDateTime.of(1888, 8, 6, 0, 0); // a Monday

    private static SaveGame world(RandomSource root) {
        SaveGame g = new SaveGame();
        for (String id : new String[] { "preston-north-end", "bolton-wanderers" }) {
            Club c = new Club();
            c.setId(g.getIdAllocator().nextId());
            c.setDataId(id);
            c.setName(id);
            c.setClubBalance(new BigDecimal("300"));
            g.getAllClubs().add(c);
        }
        Person owner = new Person();
        owner.setName("Will");
        owner.setLastname("Sudell");
        g.assignId(owner);
        owner.setCurrentClubId(g.getAllClubs().get(0).getId());
        g.setOwner(owner);
        g.setGameDate(MON);
        Recruitment.afterDay(g, MON, root);
        return g;
    }

    private static Player listed(SaveGame g, Club club) {
        for (Candidate c : CandidatePools.inRegion(g, CandidatePools.regionOf(club).dataId())) {
            Player p = c.getPlayer();
            if (!"amateur".equals(c.getSourceKind()) && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), MON) >= Signings.MIN_AGE
                    && Shortlists.entry(g, club.getId(), p.getId()) == null) {
                Shortlists.add(g, club, p, MON);
                return p;
            }
        }
        throw new AssertionError("no man");
    }

    private static Offer pro(SaveGame g, Club club, Player p, int shillings) {
        Offer o = Signings.draft(g, club, p, MON);
        Signings.setKind(o, true);
        o.setWeeklyPence(shillings * 12);
        return o;
    }

    @Test
    void anAiWageAboveTheBandIsVotedLikeThePlayersAndWithinItNeedsNoVote() {
        RandomSource root = RandomSource.seeded(11L);
        SaveGame g = world(root);
        Club ai = g.getAllClubs().get(1);
        CommitteeManager.ensure(g, ai, root);
        ai.getCommittee().setWageBandPence(30 * 12);
        Player a = listed(g, ai);

        Committee.WageDecision above = Committee.approveWage(ai, Shortlists.pounds(60 * 12));
        assertTrue(above.voted());
        Offer high = pro(g, ai, a, 60);
        assertEquals(above.approved() ? Signings.SENT : Signings.VOTED_DOWN, Signings.send(g, ai, high, MON, root));
        assertEquals(above.approved() ? Offer.SENT : Offer.VOTED_DOWN, high.getStatus());
        assertTrue(g.getAllMessages().stream().noneMatch(m -> Signings.MSG_VOTE.equals(m.getMessageType())),
                "an AI vote writes no letter");

        assertFalse(Committee.approveWage(ai, Shortlists.pounds(25 * 12)).voted());
        Player b = listed(g, ai);
        assertEquals(Signings.SENT, Signings.send(g, ai, pro(g, ai, b, 25), MON, root), "within the band: no vote");
    }

    @Test
    void aMenTheCommitteeRefusedIsNotOfferedAgainAndStaleOffersAreWithdrawn() {
        RandomSource root = RandomSource.seeded(12L);
        SaveGame g = world(root);
        Club ai = g.getAllClubs().get(1);
        Club mine = g.getCurrentClub();
        Player a = listed(g, ai);
        Player m = listed(g, mine);

        Offer down = new Offer(ai.getId(), a.getId(), Offer.PROFESSIONAL);
        down.setStatus(Offer.VOTED_DOWN);
        down.setMade(MON);
        g.getOffers().add(down);
        Signings.aiOffers(g, MON.plusDays(7), root);
        assertEquals(1, g.getOffers().stream().filter(o -> a.getId().equals(o.getPlayer())).count(),
                "no second offer to a man the committee would not pay");

        Offer stale = new Offer(ai.getId(), a.getId(), Offer.PROFESSIONAL);
        stale.setMade(MON);
        stale.setDue(MON.plusDays(2));
        Offer fresh = new Offer(ai.getId(), m.getId(), Offer.PROFESSIONAL);
        fresh.setStatus(Offer.ASKED);
        fresh.setMade(MON.plusDays(10));
        Offer players = new Offer(mine.getId(), m.getId(), Offer.PROFESSIONAL);
        players.setMade(MON);
        players.setDue(MON.plusDays(2));
        g.getOffers().add(stale);
        g.getOffers().add(fresh);
        g.getOffers().add(players);
        Signings.withdrawStale(g, MON.plusDays(Signings.AI_STALE_DAYS));
        assertEquals(Offer.WITHDRAWN, stale.getStatus());
        assertEquals(Offer.ASKED, fresh.getStatus(), "not yet stale");
        assertEquals(Offer.SENT, players.getStatus(), "the player's own offers are his to withdraw");
    }
}
