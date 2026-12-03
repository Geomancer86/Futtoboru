package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Advert;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AIP-02 (D31): AI clubs sign like a secretary, through the player's paths: a club with its numbers signs a man its
 * judges rate above the weakest regular of his line; terms it can only make amateur go to a man who would take them;
 * half a wage (semi-professional) when only that is in hand; a list with nobody worth an offer brings an advert.
 * Hand-built clubs, no new game (fast tier).
 */
class AiSigningStrengthTests extends BaseTest {

    private static final LocalDateTime MON = LocalDateTime.of(1888, 8, 6, 0, 0); // a Monday

    private static SaveGame world() {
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
        Recruitment.afterDay(g, MON, RandomSource.seeded(5L));
        return g;
    }

    private static Player man(SaveGame g, Position pos) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Jack");
        person.setLastname("No" + p.getId());
        person.setBirthDate(LocalDateTime.of(1862, 1, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(pos);
        return p;
    }

    /** a 2-3-5 of eleven plus spare men; ability by the map (the judges' estimate stands in) */
    private static Club squad(SaveGame g, Club club, Map<Long, Double> ability, double... perMan) {
        Position[] eleven = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
        for (int i = 0; i < perMan.length; i++) {
            Player p = man(g, eleven[i % eleven.length]);
            club.getPlayers().add(p);
            ability.put(p.getId(), perMan[i]);
        }
        return club;
    }

    @Test
    void theWeakestRegularIsTheLastOfEachLinesPlaces() {
        SaveGame g = world();
        Map<Long, Double> ability = new HashMap<>();
        Club club = squad(g, g.getAllClubs().get(1), ability,
                0.5, 0.6, 0.4, 0.5, 0.5, 0.3, 0.6, 0.6, 0.6, 0.6, 0.2, // the eleven
                0.45, 0.35, 0.55); // a keeper and two full-backs to spare
        Map<Position.Line, Double> weakest = Signings.weakestRegulars(club, p -> ability.get(p.getId()));
        assertEquals(0.5, weakest.get(Position.Line.GOAL), 1e-9, "the better of two keepers plays");
        assertEquals(0.55, weakest.get(Position.Line.BACK), 1e-9, "second of four backs (0.6, 0.4, 0.35, 0.55)");
        assertEquals(0.3, weakest.get(Position.Line.HALF), 1e-9, "third of three halves (0.5, 0.5, 0.3)");
        assertEquals(0.2, weakest.get(Position.Line.FORWARD), 1e-9);
        assertEquals(Position.Line.FORWARD, Signings.weakestLine(weakest), "the weakest regular is a forward");

        Map<Long, Double> few = new HashMap<>();
        Club short1 = squad(g, new Club(), few, 0.9, 0.9); // a keeper and one back
        Map<Position.Line, Double> w2 = Signings.weakestRegulars(short1, p -> few.get(p.getId()));
        assertNull(w2.get(Position.Line.BACK), "a line it cannot fill has no weakest regular: anyone strengthens it");
        assertEquals(Position.Line.BACK, Signings.weakestLine(w2), "the first line it cannot fill");
    }

    @Test
    void toStrengthenOnlyAManRatedAboveTheWeakestRegularOfHisLineIsAsked() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        Map<Long, Double> ability = new HashMap<>();
        squad(g, club, ability, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.4, 0.5, 0.5, 0.5, 0.5);
        Player better = man(g, Position.CENTRE_FORWARD);
        Player worse = man(g, Position.LEFT_WING);
        Player keeper = man(g, Position.GOALKEEPER);
        Player refused = man(g, Position.INSIDE_LEFT);
        ability.put(better.getId(), 0.45);
        ability.put(worse.getId(), 0.405); // above the weakest forward (0.4) but within the margin
        ability.put(keeper.getId(), 0.48); // not above the keeper who plays (0.5)
        ability.put(refused.getId(), 0.7);
        for (Player p : List.of(better, worse, keeper, refused)) {
            g.getFreeAgents().add(p);
            Shortlists.add(g, club, p, MON);
        }
        Offer no = new Offer(club.getId(), refused.getId(), Offer.PROFESSIONAL);
        no.setStatus(Offer.REFUSED);
        g.getOffers().add(no);
        ToDoubleFunction<Player> judges = p -> ability.get(p.getId());
        List<Player> ranked = Signings.ranked(g, club, judges, Signings.weakestRegulars(club, judges), MON);
        assertEquals(List.of(better), ranked, "only the forward who is better than the weakest forward");
        List<Player> fill = Signings.ranked(g, club, judges, null, MON);
        assertEquals(List.of(keeper, better, worse), fill, "to fill: every man still to be asked, best first");
    }

    @Test
    void amateurTermsGoToAManWhoWouldTakeThem() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        String region = CandidatePools.regionOf(club).dataId();
        Player wantsWages = null;
        Player gentleman = null;
        for (Candidate c : CandidatePools.inRegion(g, region)) {
            Player p = c.getPlayer();
            if (p.getPerson() == null || p.getPerson().getBirthDate() == null) {
                continue;
            }
            if ("amateur".equals(c.getSourceKind())) {
                gentleman = gentleman == null ? p : gentleman;
            } else if (CandidatePools.age(p.getPerson(), MON) >= 22) {
                wantsWages = wantsWages == null ? p : wantsWages;
            }
        }
        assertNotNull(wantsWages);
        assertNotNull(gentleman);
        assertFalse(Signings.takesAmateurTerms(g, club, wantsWages, MON), "a grown man of the pools wants wages");
        assertTrue(Signings.takesAmateurTerms(g, club, gentleman, MON), "an amateur at heart plays for expenses");
        assertEquals(gentleman, Signings.amateurChoice(g, club, wantsWages, List.of(wantsWages, gentleman), MON));
        assertEquals(gentleman, Signings.amateurChoice(g, club, gentleman, List.of(wantsWages, gentleman), MON));
        assertEquals(wantsWages, Signings.amateurChoice(g, club, wantsWages, List.of(wantsWages), MON),
                "nobody else: the best is asked all the same");
    }

    @Test
    void halfAWageIsOfferedWhenOnlyHalfIsInHand() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        int wants = 30;
        club.setClubBalance(Signings.needed(club, Shortlists.pounds(15 * 12)));
        assertFalse(Signings.affords(club, wants * 12), "a full wage is not in hand");
        assertEquals(15, Signings.semiInHand(club, wants), "half of it is");
        club.setClubBalance(BigDecimal.ZERO);
        assertEquals(0, Signings.semiInHand(club, wants), "nothing in hand: no wage at all");
    }

    @Test
    void anAiClubSignsThroughTheSemiProfessionalTermsTheMoneyAllows() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        String region = CandidatePools.regionOf(club).dataId();
        Player target = null;
        for (Candidate c : CandidatePools.inRegion(g, region)) {
            Player p = c.getPlayer();
            if (!"amateur".equals(c.getSourceKind()) && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), MON) >= 22) {
                target = p;
                break;
            }
        }
        assertNotNull(target);
        Shortlists.add(g, club, target, MON);
        // he asked 24s. a week before: the club follows his ask, but has only half of it in hand
        Offer asked = new Offer(club.getId(), target.getId(), Offer.PROFESSIONAL);
        asked.setStatus(Offer.ASKED);
        asked.setAskedPence(24 * 12);
        asked.setRound(1);
        asked.setMade(MON.minusDays(7));
        g.getOffers().add(asked);
        club.setClubBalance(Signings.needed(club, Shortlists.pounds(12 * 12)));
        RandomSource root = RandomSource.seeded(9L);
        for (Observers.Observer ob : ClubJudges.of(g, club, root).observers()) {
            Perception.watch(g, ob.key(), target, WatchTrips.MINUTES); // seen already: no trip, no trial
        }
        Signings.aiOffers(g, MON, root);
        Offer o = Signings.lastOffer(g, club.getId(), target.getId());
        assertTrue(o != asked, "terms were put to him");
        assertTrue(o.isSemiProfessional(), "semi-professional, not amateur: " + o.getKind());
        assertEquals(12 * 12, o.getWeeklyPence(), "half of what he asked");
        assertEquals(0, o.getSummerPence(), "no summer pay on semi-professional terms");
    }

    @Test
    void aClubWithNobodyWorthAnOfferAdvertisesAtMostOnceAMonth() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        RandomSource root = RandomSource.seeded(11L);
        Advert a = CandidateSources.aiAdvertFor(g, club, Position.Line.HALF, MON, root);
        assertNotNull(a, "an advert for a half-back");
        assertEquals(Position.Line.HALF.name(), a.getWanted());
        assertNull(CandidateSources.aiAdvertFor(g, club, null, MON.plusDays(14), root), "not again within the month");
        assertNotNull(CandidateSources.aiAdvertFor(g, club, null,
                MON.plusDays(CandidateSources.AI_ADVERT_EVERY_DAYS), root), "a month on, again");
        club.setClubBalance(new BigDecimal("0.01"));
        assertNull(CandidateSources.aiAdvertFor(g, club, null, MON.plusDays(80), root), "the price is not in hand (no advert on the bank's facility)");
    }

    @Test
    void aClubInDebtOnlyFillsItNeverStrengthens() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        Map<Long, Double> ability = new HashMap<>();
        squad(g, club, ability, new double[18]); // its eighteen: full, so it would only strengthen
        Player star = man(g, Position.CENTRE_FORWARD);
        g.getFreeAgents().add(star);
        Shortlists.add(g, club, star, MON);
        club.setClubBalance(new BigDecimal("-50"));
        assertFalse(Signings.inCredit(club));
        Signings.aiOffers(g, MON, RandomSource.seeded(3L));
        assertNull(Signings.lastOffer(g, club.getId(), star.getId()), "no terms from a club in debt");
        assertTrue(g.getWatchTrips().isEmpty(), "nor a trip to look for one");
        club.setClubBalance(new BigDecimal("50"));
        assertTrue(Signings.inCredit(club));
    }

    @Test
    void theSeasonsSigningsAreCountedWithTheCloseSeasonBeforeIt() {
        SaveGame g = world();
        Club club = g.getAllClubs().get(1);
        for (LocalDateTime made : new LocalDateTime[] { LocalDateTime.of(1888, 9, 3, 0, 0),
                LocalDateTime.of(1889, 3, 4, 0, 0), LocalDateTime.of(1889, 5, 20, 0, 0) }) {
            Offer o = new Offer(club.getId(), 1L, Offer.AMATEUR);
            o.setStatus(Offer.ACCEPTED);
            o.setMade(made);
            g.getOffers().add(o);
        }
        Offer refused = new Offer(club.getId(), 2L, Offer.AMATEUR);
        refused.setStatus(Offer.REFUSED);
        refused.setMade(LocalDateTime.of(1888, 10, 1, 0, 0));
        g.getOffers().add(refused);
        assertEquals(2, Signings.signedThisSeason(g, club, 1888));
        assertEquals(1, Signings.signedThisSeason(g, club, 1889), "May 1889 is the 1889-90 close season");
    }
}
