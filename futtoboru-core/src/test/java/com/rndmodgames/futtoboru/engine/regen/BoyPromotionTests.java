package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Recruitment;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-17 (REGENS.md section 12, P5 youth): a boy of the list at 17 comes to the pools as the same man; the clubs that
 * followed him see him with a smaller sigma and a small interest bonus through the path the player and the AI share; the
 * schoolmaster bonus shifts his choice toward the club that wrote; a boy nobody followed may sign for an AI club of his
 * district; the same seed gives the same result; the candidate survives a save.
 */
class BoyPromotionTests extends BaseTest {

    private static final int POOL = 400;
    private static final LocalDateTime MAY_1892 = LocalDateTime.of(1892, 5, 1, 0, 0);
    private static final String[] CLUBS = { "preston-north-end", "bolton-wanderers", "everton", "aston-villa", "stoke" };

    private static RegenProfile template(String id, String dataId) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template " + id);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1880);
        r.setPosition(Position.RIGHT_WING.name());
        TreeMap<String, Double> shape = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            shape.put(attrs[i], (double) ((i * 7) % 11 - 5));
        }
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId(dataId);
        return r;
    }

    /** five clubs (the first the player's), a regen pool of templates, the pools of {@code day} */
    private static SaveGame world(long seed, LocalDateTime day) {
        SaveGame g = new SaveGame();
        List<RegenProfile> pool = new ArrayList<>();
        for (int i = 0; i < POOL; i++) {
            pool.add(template("A:old-" + i, "old-" + i));
        }
        g.setRegenProfiles(pool);
        for (String id : CLUBS) {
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
        g.setGameDate(day);
        Recruitment.afterDay(g, day, RandomSource.seeded(seed));
        return g;
    }

    private static Regens.Door door(SaveGame g) {
        return new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.DEFAULT);
    }

    private static PoolRegion region(String id) {
        return new PoolRegion(id, 1L, id, "england", "england-other", List.of(), List.of(), 300, 1, List.of(), List.of(),
                List.of(), new TreeMap<>(), new PoolRegion.Upbringing("x", new TreeMap<>(), 0.0), List.of());
    }

    private static Boy boy(SaveGame g, PoolRegion region, long seed, int age) {
        Boy b = door(g).boy(g, region.country(), region.area(), 1892, MAY_1892, RandomSource.seeded(seed));
        assertNotNull(b);
        while (b.getAge() < age) {
            Regens.growBoy(b);
        }
        return b;
    }

    private static Candidate candidateOf(SaveGame g, Player p) {
        return Perception.candidateOf(g, p);
    }

    // ------------------------------------------------------------------------------------------------ the same man

    @Test
    void aBoyAt17IsTheSameManInThePoolWithAFollowedSinceYear() {
        SaveGame g = world(1L, MAY_1892);
        List<PoolRegion> regions = List.of(region("sheffield"));
        for (RegenProfile r : g.getRegenProfiles()) {
            r.setLastRegenSeason(null);
        }
        YouthIntake.intake(g, MAY_1892, RandomSource.seeded(4L), regions, List.of(), door(g), YouthIntake.entries(), false);
        List<Boy> first = new ArrayList<>(g.getBoys());
        assertTrue(first.size() > 3);
        List<Player> men = new ArrayList<>();
        List<String> regenOf = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (Boy b : first) {
            men.add(b.getPlayer());
            regenOf.add(b.getPlayer().getPerson().getRegenOf());
            ids.add(b.getId());
            assertNull(candidateOf(g, b.getPlayer()), "a boy is no candidate");
        }
        for (int year = 1893; year <= 1896; year++) {
            for (RegenProfile r : g.getRegenProfiles()) {
                r.setLastRegenSeason(null);
            }
            YouthIntake.intake(g, LocalDateTime.of(year, 5, 1, 0, 0), RandomSource.seeded(4L), regions, List.of(),
                    door(g), YouthIntake.entries(), false);
        }
        for (int i = 0; i < first.size(); i++) {
            Boy b = first.get(i);
            assertFalse(g.getBoys().contains(b), "off the youth list once 17");
            Candidate c = candidateOf(g, men.get(i));
            assertNotNull(c, "a candidate: " + ids.get(i));
            assertSame(men.get(i), c.getPlayer(), "the same man, not re-rolled");
            assertEquals(ids.get(i), c.getPlayer().getId(), "ids continuous");
            assertEquals(ids.get(i), c.getPlayer().getPerson().getId());
            assertEquals(regenOf.get(i), c.getPlayer().getPerson().getRegenOf(), "regenOf kept");
            assertEquals(1892, c.getFollowedSince());
            assertTrue(CandidatePools.age(c.getPlayer().getPerson(), MAY_1892.plusYears(4)) >= CandidatePools.MIN_AGE);
            assertEquals(1, g.getCandidates().stream().filter(x -> x.getPlayer() == c.getPlayer()).count());
        }
    }

    // ------------------------------------------------------------------------------------------------ sigma, interest

    @Test
    void followersSeeHimWithASmallerSigmaAndAnInterestBonusOnTheSamePathPlayerAndAiShare() {
        SaveGame g = HypeTests.world(false);
        Club a = g.getAllClubs().get(0);
        Club b = g.getAllClubs().get(1);
        Player man = a.getPlayers().get(0);
        Candidate c = new Candidate();
        c.setPlayer(man);
        c.setRegion("x");
        c.setFollowedBy(new ArrayList<>(List.of(a.getId())));
        c.setFollowedSince(1890);
        g.getCandidates().add(c);

        Observers.Observer oa = Observers.committee(a).get(0);
        Observers.Observer ob = Observers.committee(b).get(0);
        float followed = Perception.minutes(g, oa, man, c);
        Candidate plain = new Candidate();
        plain.setPlayer(man);
        float other = Perception.minutes(g, oa, man, plain);
        assertEquals(Perception.FOLLOWED_MINUTES, followed - other, 1e-4, "the follower has seen more of him");
        double sf = Perception.sigma(Perception.skill(oa.judgement(), Perception.Group.TECHNICAL),
                Perception.Group.TECHNICAL, false, followed);
        double so = Perception.sigma(Perception.skill(ob.judgement(), Perception.Group.TECHNICAL),
                Perception.Group.TECHNICAL, false, Perception.minutes(g, ob, man, c));
        assertTrue(sf < Perception.sigma(Perception.skill(oa.judgement(), Perception.Group.TECHNICAL),
                Perception.Group.TECHNICAL, false, other), "smaller sigma than unfollowed with the same judge");
        assertTrue(so >= 0);
        assertEquals(Integer.valueOf(1890), BoyPromotion.followedSince(c, a));
        assertNull(BoyPromotion.followedSince(c, b));

        // interest: the club that followed him adds the term, the other none; player's path = the AI path (D31)
        assertEquals(BoyPromotion.FOLLOW_INTEREST, BoyPromotion.interest(c, a), 1e-12);
        assertEquals(0, BoyPromotion.interest(c, b), 1e-12);
        RandomSource root = RandomSource.seeded(3L);
        double ai = HypeEffects.withTalk(g, a, p -> 0.5, root).applyAsDouble(man) - 0.5;
        assertEquals(BoyPromotion.FOLLOW_INTEREST, ai, 1e-9, "the AI path adds the interest");
        double player = CandidateOpinions.talk(g, a, man, c, root);
        assertEquals(ai * 20.0, player, 1e-9, "the secretary's ranking adds the same, on the attribute scale");
        assertEquals(0, HypeEffects.withTalk(g, b, p -> 0.5, root).applyAsDouble(man) - 0.5, 1e-9);
    }

    // ------------------------------------------------------------------------------------------------ the choice

    @Test
    void theSchoolmasterBonusShiftsHisChoiceTowardTheClubThatWrote() {
        SaveGame g = world(21L, LocalDateTime.of(1888, 8, 1, 0, 0));
        Club mine = g.getCurrentClub();
        Candidate target = null;
        for (Candidate c : CandidatePools.inRegion(g, CandidatePools.regionOf(mine).dataId())) {
            Player p = c.getPlayer();
            if (!"amateur".equals(c.getSourceKind()) && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), g.getGameDate()) >= Signings.MIN_AGE
                    && !com.rndmodgames.futtoboru.engine.recruitment.Registrations.isScottish(g, p)
                    && !Signings.gentleman(g, p)) {
                target = c;
                break;
            }
        }
        assertNotNull(target);
        Player man = target.getPlayer();
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, mine, RandomSource.seeded(1L));
        mine.getCommittee().setWageBandPence(2400);
        int with = 0;
        int without = 0;
        for (int seed = 0; seed < 300; seed++) {
            RandomSource root = RandomSource.seeded(1000L + seed);
            Offer o = Signings.draft(g, mine, man, g.getGameDate());
            Signings.setKind(o, true);
            o.setRound(1);
            int want = Signings.wantedShillings(g, mine, man, g.getGameDate().toLocalDate(), root);
            o.setWeeklyPence((int) Math.round(want * 12 * 0.93));
            target.setBonusClub(null);
            target.setSchoolmasterBonus(0);
            boolean base = Offer.ACCEPTED.equals(
                    Signings.decide(g, mine, o, man, g.getGameDate().toLocalDate(), root).status());
            target.setBonusClub(mine.getId());
            target.setSchoolmasterBonus(0.12);
            boolean bonus = Offer.ACCEPTED.equals(
                    Signings.decide(g, mine, o, man, g.getGameDate().toLocalDate(), root).status());
            assertTrue(bonus || !base, "the bonus never turns a yes into a no (seed " + seed + ")");
            without += base ? 1 : 0;
            with += bonus ? 1 : 0;
        }
        assertTrue(with > without + 30, "the letter shifts the choice: " + without + " -> " + with);
        // another club's offer gets no bonus
        Club other = g.getAllClubs().get(1);
        assertEquals(0, BoyPromotion.bonus(target, other), 1e-12);
        assertEquals(0.12, BoyPromotion.bonus(target, mine), 1e-12);
    }

    // ------------------------------------------------------------------------------------------------ the AI take

    @Test
    void anUnfollowedBoyMayGoToTheNearestAiClubAndAFollowedOneNever() {
        SaveGame g = world(5L, MAY_1892);
        Club mine = g.getCurrentClub();
        List<Club> clubs = new ArrayList<>(g.getAllClubs());
        PoolRegion region = CandidatePools.regionOf(clubs.get(1));
        assertNotNull(region);
        int taken = 0;
        int cands = 0;
        for (int i = 0; i < 80; i++) {
            Boy b = boy(g, region, 100 + i, 17);
            BoyPromotion.Result r = BoyPromotion.promote(g, MAY_1892, RandomSource.seeded(9L), List.of(b),
                    List.of(region), clubs, c -> true);
            taken += r.taken();
            cands += r.candidates();
            Candidate c = candidateOf(g, b.getPlayer());
            if (r.taken() == 1) {
                assertNull(c, "taken: no candidate");
                Club at = null;
                for (Club club : clubs) {
                    if (club.getPlayers().contains(b.getPlayer())) {
                        at = club;
                    }
                }
                assertNotNull(at, "he signed for a club");
                assertTrue(at != mine, "an AI club, not the player's");
                assertEquals(region.dataId(), CandidatePools.homeRegionOf(at).dataId(), "of his own district");
            } else {
                assertNotNull(c, "an ordinary candidate");
            }
        }
        assertTrue(taken > 0 && cands > 0, "some are taken, some stay: " + taken + "/" + cands);
        assertTrue(taken < 40, "about a quarter, never all: " + taken);

        int before = g.getCandidates().size();
        for (int i = 0; i < 60; i++) {
            Boy b = boy(g, region, 500 + i, 17);
            b.getFollowedBy().add(clubs.get(2).getId());
            BoyPromotion.Result r = BoyPromotion.promote(g, MAY_1892, RandomSource.seeded(9L), List.of(b),
                    List.of(region), clubs, c -> true);
            assertEquals(0, r.taken(), "a followed boy is never swept off to the nearest club");
            assertEquals(1, r.candidates());
        }
        assertEquals(before + 60, g.getCandidates().size());
    }

    @Test
    void theWriterOfTheLetterKeepsTheBonusOnTheCandidateAndOthersDoNot() {
        SaveGame g = world(5L, MAY_1892);
        Club mine = g.getCurrentClub();
        PoolRegion region = CandidatePools.regionOf(g.getAllClubs().get(1));
        Boy b = boy(g, region, 7L, 17);
        BoyWatch.writeToSchoolmaster(mine, b, RandomSource.seeded(2L));
        double bonus = b.getSchoolmasterBonus();
        assertTrue(bonus > 0);
        BoyPromotion.promote(g, MAY_1892, RandomSource.seeded(9L), List.of(b), List.of(region), g.getAllClubs(), c -> true);
        Candidate c = candidateOf(g, b.getPlayer());
        assertNotNull(c);
        assertEquals(bonus, BoyPromotion.bonus(c, mine), 1e-12);
        assertEquals(Integer.valueOf(1892), BoyPromotion.followedSince(c, mine));
        Boy kept = boy(g, region, 8L, 17);
        BoyWatch.keepAnEye(mine, kept);
        BoyPromotion.promote(g, MAY_1892, RandomSource.seeded(9L), List.of(kept), List.of(region), g.getAllClubs(), c2 -> true);
        assertEquals(0, BoyPromotion.bonus(candidateOf(g, kept.getPlayer()), mine), 1e-12, "an eye is no letter");
    }

    // ------------------------------------------------------------------------------------------------ determinism, save

    private static List<String> run(long seed) {
        SaveGame g = world(seed, MAY_1892);
        List<PoolRegion> regions = List.of(region("sheffield"));
        for (int year = 1892; year <= 1896; year++) {
            for (RegenProfile r : g.getRegenProfiles()) {
                r.setLastRegenSeason(null);
            }
            YouthIntake.intake(g, LocalDateTime.of(year, 5, 1, 0, 0), RandomSource.seeded(seed), regions,
                    g.getAllClubs(), door(g), YouthIntake.entries(), false);
        }
        List<String> out = new ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            if (c.getFollowedSince() != null) {
                out.add(c.getPlayer().getId() + ":" + c.getPlayer().getPerson().getName() + ":" + c.getFollowedSince()
                        + ":" + c.getFollowedBy());
            }
        }
        for (Club club : g.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p.getPerson() != null && p.getPerson().getRegenOf() != null) {
                    out.add("club:" + club.getId() + ":" + p.getId());
                }
            }
        }
        return out;
    }

    @Test
    void theSameSeedPromotesTheSameBoys() {
        List<String> a = run(31L);
        assertTrue(a.size() > 3, "boys were promoted: " + a.size());
        assertEquals(a, run(31L));
        assertFalse(a.equals(run(32L)), "another seed, other boys");
    }

    @Test
    void thePromotedCandidateSurvivesASave() {
        SaveGame g = world(5L, MAY_1892);
        Club mine = g.getCurrentClub();
        PoolRegion region = CandidatePools.regionOf(g.getAllClubs().get(1));
        Boy b = boy(g, region, 7L, 17);
        BoyWatch.writeToSchoolmaster(mine, b, RandomSource.seeded(2L));
        Long id = b.getId();
        BoyPromotion.promote(g, MAY_1892, RandomSource.seeded(9L), List.of(b), List.of(region), g.getAllClubs(), c -> true);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "RG-17", MAY_1892));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Candidate back = null;
        for (Candidate c : loaded.getGame().getCandidates()) {
            if (c.getPlayer() != null && id.equals(c.getPlayer().getId())) {
                back = c;
            }
        }
        assertNotNull(back);
        assertEquals(List.of(mine.getId()), back.getFollowedBy());
        assertEquals(Integer.valueOf(1892), back.getFollowedSince());
        assertEquals(mine.getId(), back.getBonusClub());
        assertEquals(b.getSchoolmasterBonus(), back.getSchoolmasterBonus(), 1e-12);
    }
}
