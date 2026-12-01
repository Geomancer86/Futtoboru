package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** R-07w: the player takes back an open offer; the man is then free; old saves and the status text still read. */
class OfferWithdrawTests extends BaseTest {

    private static final LocalDateTime AUG = LocalDateTime.of(1888, 8, 1, 0, 0);

    private static SaveGame world(long seed) {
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
        g.setGameDate(AUG);
        Recruitment.afterDay(g, AUG, RandomSource.seeded(seed));
        return g;
    }

    private static Player listed(SaveGame g, Club club) {
        String region = CandidatePools.regionOf(club).dataId();
        for (Candidate c : CandidatePools.inRegion(g, region)) {
            Player p = c.getPlayer();
            if (!"amateur".equals(c.getSourceKind()) && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), AUG) >= Signings.MIN_AGE) {
                Shortlists.add(g, club, p, AUG);
                return p;
            }
        }
        throw new AssertionError("no man in " + region);
    }

    private static Offer terms(SaveGame g, Club club, Player p) {
        Offer o = Signings.draft(g, club, p, AUG);
        Signings.setKind(o, true);
        o.setWeeklyPence(10 * 12);
        return o;
    }

    private static Club mine(SaveGame g, RandomSource root) {
        Club mine = g.getCurrentClub();
        CommitteeManager.ensure(g, mine, root);
        mine.getCommittee().setWageBandPence(2400);
        return mine;
    }

    @Test
    void anOpenOfferIsWithdrawnAndTheManIsFree() {
        RandomSource root = RandomSource.seeded(5L);
        SaveGame g = world(5L);
        Club mine = mine(g, root);
        Player p = listed(g, mine);
        Offer o = terms(g, mine, p);
        assertEquals(Signings.SENT, Signings.send(g, mine, o, AUG, root));
        assertNotNull(Signings.openOffer(g, mine.getId(), p.getId()));

        assertTrue(Signings.withdraw(g, mine, p.getId()));
        assertEquals(Offer.WITHDRAWN, o.getStatus());
        assertFalse(o.isOpen());
        assertNull(Signings.openOffer(g, mine.getId(), p.getId()));
        assertFalse(Signings.withdraw(g, mine, p.getId()), "nothing open to take back twice");

        for (int i = 1; i <= 4; i++) {
            LocalDateTime d = AUG.plusDays(i);
            g.setGameDate(d);
            Signings.daily(g, d, root);
        }
        assertEquals(Offer.WITHDRAWN, o.getStatus(), "he never answers a withdrawn offer");
        assertFalse(mine.getPlayers().contains(p));
        assertTrue(g.getAllMessages().stream().noneMatch(m -> Signings.MSG_OFFER.equals(m.getMessageType())));

        // free: the club may put new terms (round 2), and he is still in the pool
        assertNotNull(Perception.candidateOf(g, p));
        assertEquals(Signings.SENT, Signings.send(g, mine, terms(g, mine, p), g.getGameDate(), root));
        assertEquals(2, Signings.lastOffer(g, mine.getId(), p.getId()).getRound());
    }

    @Test
    void anAnsweredOfferCannotBeWithdrawn() {
        SaveGame g = world(6L);
        Club mine = g.getCurrentClub();
        Player p = listed(g, mine);
        Offer o = terms(g, mine, p);
        o.setStatus(Offer.ASKED);
        o.setClub(mine.getId());
        g.getOffers().add(o);
        assertFalse(Signings.withdraw(g, mine, p.getId()));
        assertEquals(Offer.ASKED, o.getStatus());
    }

    @Test
    void theStatusTextAndASaveCarryWithdrawn() {
        RandomSource root = RandomSource.seeded(7L);
        SaveGame g = world(7L);
        Club mine = mine(g, root);
        Player p = listed(g, mine);
        Offer o = terms(g, mine, p);
        Signings.send(g, mine, o, AUG, root);
        Signings.withdraw(g, mine, p.getId());
        assertFalse(Signings.status(o).isEmpty());

        LocalDateTime at = LocalDateTime.of(2026, 12, 1, 12, 0);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "R-07w", at));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(Offer.WITHDRAWN, loaded.getGame().getOffers().get(0).getStatus());

        Offer old = new Offer(mine.getId(), p.getId(), Offer.PROFESSIONAL);
        old.setStatus(null); // an old save without a status reads as sent, never as withdrawn
        assertEquals(Offer.SENT, old.getStatus());
    }
}
