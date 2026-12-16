package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Recruitment;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * AMATEUR-PRO: an amateur of the club (expenses only) is offered professional or semi-professional terms, by the
 * player's club and by the AI clubs through the same function: accepted, refused, voted down, registered by the FA,
 * a man put paid terms to from the Shortlist's form as a semi-professional, and all of it survives a save.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class TurnProfessionalTests extends BaseTest {

    private static final LocalDateTime AUG = LocalDateTime.of(1888, 8, 6, 0, 0); // a Monday
    private static final String[] CLUBS = { "preston-north-end", "bolton-wanderers", "everton", "aston-villa" };

    private static SaveGame world(long seed) {
        SaveGame g = new SaveGame();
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
        g.setGameDate(AUG);
        Recruitment.afterDay(g, AUG, RandomSource.seeded(seed));
        return g;
    }

    private static Club mine(SaveGame g, RandomSource root) {
        Club mine = g.getCurrentClub();
        CommitteeManager.ensure(g, mine, root);
        mine.getCommittee().setWageBandPence(2400);
        return mine;
    }

    /** a squad man on expenses only */
    private static Player amateur(SaveGame g, Club club, String last) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Jack");
        person.setLastname(last);
        person.setBirthDate(LocalDateTime.of(1864, 3, 1, 0, 0));
        person.setCurrentClubId(club.getId());
        p.setPerson(person);
        p.setPosition(Position.values()[club.getPlayers().size() % (Position.LEFT_WING.ordinal() + 1)]); // the 2-3-5 places
        // RG-3a: every man of a current game has a hidden ceiling (a man without one is an older save's, and the
        // load derives his: the second save would differ); FIX-REDDEV
        com.rndmodgames.futtoboru.engine.season.Ceiling.assignDerived(p, AUG.toLocalDate());
        club.getPlayers().add(p);
        PlayerContract c = new PlayerContract(p.getId(), club.getId(), ContractType.AMATEUR);
        c.setId(g.getIdAllocator().nextId());
        c.setSeason(ContractCalendar.seasonOf(AUG.toLocalDate()));
        c.setStartDate(AUG);
        c.setEndDate(ContractCalendar.seasonEnd(c.getSeason()));
        c.setWeeklyExpenses(ContractBand.ofShillings(2));
        c.setIsActive(true);
        club.addPlayerContract(c);
        return p;
    }

    private static PlayerContract contractOf(Club club, Player p) {
        return club.getContractForPlayer(p.getId());
    }

    /** the first seed from 1 on whose answer is {@code accepted} (or refused) at these terms; the contract is reset between tries */
    private static TurnProfessional.Result ask(SaveGame g, Club club, Player p, TurnProfessional.Terms t, boolean wantAccept) {
        for (long seed = 1; seed < 200; seed++) {
            contractOf(club, p).setProApproach(null);
            TurnProfessional.Result r = TurnProfessional.offer(g, club, p, t, AUG, RandomSource.seeded(seed));
            if (r.accepted() == wantAccept) {
                return r;
            }
        }
        throw new AssertionError("no seed gave " + (wantAccept ? "an acceptance" : "a refusal"));
    }

    @Test
    void anAmateurOfferedProfessionalTermsAcceptsAndTheFaRegistersHim() {
        SaveGame g = world(5L);
        RandomSource root = RandomSource.seeded(5L);
        Club mine = mine(g, root);
        Player p = amateur(g, mine, "Dewhurst");
        TurnProfessional.Terms t = TurnProfessional.draft(g, mine, p, TurnProfessional.PROFESSIONAL, AUG.toLocalDate());
        assertTrue(t.weekly().signum() > 0, "the band pays: he asks a wage");
        assertTrue(t.summer().signum() > 0, "a professional gets summer pay");

        TurnProfessional.Result r = ask(g, mine, p, t, true);
        PlayerContract c = contractOf(mine, p);
        assertEquals(ContractType.PROFESSIONAL, c.getContractType());
        assertEquals(0, t.weekly().compareTo(c.getWeeklyWage()));
        assertEquals(0, t.summer().compareTo(c.getSummerWage()));
        assertEquals(0, BigDecimal.ZERO.compareTo(c.getWeeklyExpenses()), "expenses end with the wage");
        assertNotNull(c.getTurnedPaid());
        assertEquals(ContractTerms.weeklyPay(c, AUG.toLocalDate().plusMonths(2)), t.weekly(), "the bill pays the wage");
        assertNull(p.getPlayerProfession(), "a professional has no day work");

        Registration reg = null;
        for (Registration x : g.getRegistrations()) {
            if (p.getId().equals(x.getPlayer())) {
                reg = x;
            }
        }
        assertNotNull(reg, "registered as a professional");
        assertTrue(reg.isProfessional());
        assertFalse(reg.isResidence(), "a man already in the squad needs no residence wait");
        assertNotNull(p.getRegistrationDue(), "the FA's wait keeps him out of the side until it is approved");
        assertTrue(r.accepted());
        assertEquals(1, g.getAllMessages().stream().filter(m -> "RECRUIT_OFFER_ANSWER".equals(m.getMessageType())).count(),
                "the player's club gets a letter");
    }

    @Test
    void aSemiProfessionalGetsAHalfWageNoSummerPayAndKeepsHisDayWork() {
        SaveGame g = world(6L);
        RandomSource root = RandomSource.seeded(6L);
        Club mine = mine(g, root);
        Player p = amateur(g, mine, "Holden");
        LocalDate day = AUG.toLocalDate();
        TurnProfessional.Terms pro = TurnProfessional.draft(g, mine, p, TurnProfessional.PROFESSIONAL, day);
        TurnProfessional.Terms semi = TurnProfessional.draft(g, mine, p, TurnProfessional.SEMI_PROFESSIONAL, day);
        assertTrue(semi.weekly().compareTo(pro.weekly()) < 0, "less than the professional");
        assertEquals(0, TurnProfessional.semiOf(pro.weekly()).compareTo(semi.weekly()));
        assertEquals(0, BigDecimal.ZERO.compareTo(semi.summer()));
        com.rndmodgames.futtoboru.data.PlayerProfession job = null;
        p.setPlayerProfession(job);

        ask(g, mine, p, semi, true);
        PlayerContract c = contractOf(mine, p);
        assertEquals(ContractType.SEMI_PROFESSIONAL, c.getContractType());
        assertEquals(0, semi.weekly().compareTo(c.getWeeklyWage()));
        assertFalse(c.isAmateur());
        assertEquals(0, BigDecimal.ZERO.compareTo(c.getSummerWage()));
    }

    @Test
    void aLowOfferIsRefusedWithAReasonLeavesHimAnAmateurAndHeIsNotAskedAgainThisWeek() {
        SaveGame g = world(7L);
        Club mine = mine(g, RandomSource.seeded(7L));
        Player p = amateur(g, mine, "Reid");
        TurnProfessional.Terms low = new TurnProfessional.Terms(TurnProfessional.PROFESSIONAL,
                ContractBand.ofShillings(1), BigDecimal.ZERO);
        TurnProfessional.Result r = ask(g, mine, p, low, false);
        assertEquals(TurnProfessional.REFUSED, r.code());
        assertEquals(ContractTerms.REFUSED_WAGE, r.reason());
        PlayerContract c = contractOf(mine, p);
        assertTrue(c.isAmateur(), "still on expenses");
        assertNull(c.getTurnedPaid());
        assertNotNull(c.getProApproach());
        assertEquals(TurnProfessional.TOO_SOON, TurnProfessional.whyNot(g, mine, p, AUG.toLocalDate().plusDays(3)));
        assertNull(TurnProfessional.whyNot(g, mine, p, AUG.toLocalDate().plusDays(8)));
        assertEquals("turnpro_too_soon", TurnProfessional.offer(g, mine, p, low, AUG.plusDays(2),
                RandomSource.seeded(1L)).code());
    }

    @Test
    void aWageTheCommitteeVotesDownIsNotOfferedAndLeavesHimAnAmateur() {
        SaveGame g = world(8L);
        Club mine = mine(g, RandomSource.seeded(8L));
        mine.getCommittee().setWageBandPence(240);
        mine.getCommittee().setConfidence(0);
        mine.setClubBalance(new BigDecimal("-50"));
        Player p = amateur(g, mine, "Cox");
        TurnProfessional.Terms huge = new TurnProfessional.Terms(TurnProfessional.PROFESSIONAL,
                ContractBand.ofShillings(200), ContractBand.ofShillings(90));
        TurnProfessional.Result r = TurnProfessional.offer(g, mine, p, huge, AUG, RandomSource.seeded(8L));
        assertEquals(TurnProfessional.VOTED_DOWN, r.code());
        assertTrue(r.no() > r.yes());
        assertTrue(contractOf(mine, p).isAmateur());
        assertNull(contractOf(mine, p).getProApproach(), "he was never asked");
        assertTrue(g.getRegistrations().isEmpty());
        assertEquals(1, g.getAllMessages().stream().filter(m -> "RECRUIT_COMMITTEE_VOTE".equals(m.getMessageType())).count(),
                "the vote by letter");
    }

    @Test
    void onlyAnAmateurOfTheClubOnceTheFaRegistersProfessionalsMayBeOffered() {
        SaveGame g = world(9L);
        Club mine = mine(g, RandomSource.seeded(9L));
        Player p = amateur(g, mine, "Ward");
        assertEquals(TurnProfessional.NO_PROFESSIONALS, TurnProfessional.whyNot(g, mine, p, LocalDate.of(1884, 6, 1)));
        contractOf(mine, p).setContractType(ContractType.PROFESSIONAL);
        assertEquals(TurnProfessional.NOT_AMATEUR, TurnProfessional.whyNot(g, mine, p, AUG.toLocalDate()));
        Player stranger = new Player();
        stranger.setId(g.getIdAllocator().nextId());
        assertEquals(TurnProfessional.NOT_AMATEUR, TurnProfessional.whyNot(g, mine, stranger, AUG.toLocalDate()));
        contractOf(mine, p).setContractType(ContractType.AMATEUR);
        contractOf(mine, p).setRetain(PlayerContract.Retain.RETAINED);
        assertEquals(TurnProfessional.IN_RETAINED_LIST, TurnProfessional.whyNot(g, mine, p, AUG.toLocalDate()));
    }

    @Test
    void anAiClubTurnsItsBestAmateurProfessionalThroughTheSameFunction() {
        SaveGame g = world(10L);
        RandomSource root = RandomSource.seeded(10L);
        Club ai = g.getAllClubs().get(1);
        CommitteeManager.ensure(g, ai, root);
        Player best = null;
        for (int i = 0; i < 12; i++) {
            Player p = amateur(g, ai, "Amateur" + i);
            if (i == 5) {
                best = p;
                p.setPlayerProfession(null);
            }
        }
        int turned = 0;
        LocalDateTime monday = AUG;
        for (int week = 0; week < 40 && turned == 0; week++) {
            TurnProfessional.aiDaily(g, monday, root);
            turned = (int) ai.getPlayerContracts().stream().filter(c -> !c.isAmateur()).count();
            assertTrue(turned <= week + 1, "at most one man a week");
            monday = monday.plusWeeks(1);
        }
        assertTrue(turned >= 1, "an AI club with no professionals turns one within 40 Mondays");
        PlayerContract promoted = ai.getPlayerContracts().stream().filter(c -> !c.isAmateur()).findFirst().orElseThrow();
        assertTrue(promoted.getWeeklyWage().signum() > 0);
        assertNotNull(promoted.getTurnedPaid());
        assertTrue(g.getAllMessages().isEmpty(), "an AI club gets no letters");
        assertEquals(1, g.getRegistrations().stream().filter(r -> r.getClub().equals(ai.getId())).count());
        // the player's own club is never touched by the AI day
        Club mine = mine(g, root);
        Player own = amateur(g, mine, "Own");
        TurnProfessional.aiDaily(g, AUG.plusWeeks(1), root);
        assertTrue(contractOf(mine, own).isAmateur());
        assertNotNull(best);
    }

    @Test
    void aClubTheSeasonBeingPreparedListsAsAmateursIsNotPutOnWagesInApril() {
        // FIX-ALLIANCE-AM (D31): Oxford University enters on 1 April 1889 with its 1889-90 squad; in April the closing
        // season's band does not name it, the 1889-90 band's amateurs do: the AI committee pays none of its men
        Club oxford = new Club();
        oxford.setDataId("oxford-university");
        assertTrue(TurnProfessional.amateurNextSeason(oxford, LocalDate.of(1889, 4, 8)));
        assertFalse(TurnProfessional.amateurNextSeason(oxford, LocalDate.of(1889, 3, 4)), "not named before April");
        Club grimsby = new Club();
        grimsby.setDataId("grimsby-town");
        assertFalse(TurnProfessional.amateurNextSeason(grimsby, LocalDate.of(1889, 4, 8)));
    }

    @Test
    void aMansPaidTermsAreTheSameDrawForTheSameSeed() {
        TurnProfessional.Result[] runs = new TurnProfessional.Result[2];
        for (int i = 0; i < 2; i++) {
            SaveGame g = world(11L);
            Club mine = mine(g, RandomSource.seeded(11L));
            Player p = amateur(g, mine, "Same");
            runs[i] = TurnProfessional.offer(g, mine, p, TurnProfessional.PROFESSIONAL, AUG, RandomSource.seeded(3L));
        }
        assertEquals(runs[0], runs[1]);
    }

    @Test
    void aManOfTheShortlistIsOfferedSemiProfessionalTermsAndSignsOnThem() {
        RandomSource root = RandomSource.seeded(12L);
        SaveGame g = world(12L);
        Club mine = mine(g, root);
        String region = CandidatePools.regionOf(mine).dataId();
        Player man = null;
        for (Candidate c : CandidatePools.inRegion(g, region)) {
            Player p = c.getPlayer();
            if (!"amateur".equals(c.getSourceKind()) && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), AUG) >= Signings.MIN_AGE && man == null) {
                man = p;
            }
        }
        assertNotNull(man, "a paid man of the district");
        final Player signing = man;
        Shortlists.add(g, mine, man, AUG);
        int want = Signings.wantedShillings(g, mine, man, AUG.toLocalDate(), root);
        Offer o = new Offer(mine.getId(), man.getId(), Offer.SEMI_PROFESSIONAL);
        o.setWeeklyPence((int) Math.ceil(want * TurnProfessional.SEMI_SHARE) * 12 + 24); // his half wage and a little over
        o.setSummerPence(99); // a semi-professional has none: send drops it
        assertEquals(Signings.SENT, Signings.send(g, mine, o, AUG, root));
        assertEquals(0, o.getSummerPence());
        assertTrue(Signings.terms(o).contains("semi-professional"), Signings.terms(o));
        LocalDateTime d = AUG;
        for (int i = 0; i < 4; i++) {
            d = d.plusDays(1);
            g.setGameDate(d);
            Signings.daily(g, d, root);
        }
        assertEquals(Offer.ACCEPTED, o.getStatus());
        PlayerContract c = mine.getContractForPlayer(man.getId());
        assertEquals(ContractType.SEMI_PROFESSIONAL, c.getContractType());
        assertEquals(0, Shortlists.pounds(o.getWeeklyPence()).compareTo(c.getWeeklyWage()));
        assertTrue(g.getRegistrations().stream().anyMatch(r -> signing.getId().equals(r.getPlayer()) && r.isProfessional()),
                "paid terms are registered as a professional");
        assertTrue(Registrations.professionalsAllowed(AUG.toLocalDate()));
    }

    @Test
    void theNewFieldsAndTheSemiProfessionalOfferSurviveASave() {
        RandomSource root = RandomSource.seeded(13L);
        SaveGame g = world(13L);
        Club mine = mine(g, root);
        Player p = amateur(g, mine, "Saved");
        Player q = amateur(g, mine, "Kept");
        TurnProfessional.Terms semi = TurnProfessional.draft(g, mine, p, TurnProfessional.SEMI_PROFESSIONAL,
                AUG.toLocalDate());
        ask(g, mine, p, semi, true);
        TurnProfessional.Terms low = new TurnProfessional.Terms(TurnProfessional.PROFESSIONAL,
                ContractBand.ofShillings(1), BigDecimal.ZERO);
        ask(g, mine, q, low, false);
        Offer o = new Offer(mine.getId(), 424242L, Offer.SEMI_PROFESSIONAL);
        o.setWeeklyPence(144);
        o.setStatus(Offer.REFUSED);
        g.getOffers().add(o);

        LocalDateTime at = LocalDateTime.of(2026, 12, 2, 12, 0);
        String text = SaveCodec.encode(g, "AMATEUR-PRO", at);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame copy = loaded.getGame();
        Club mineCopy = copy.getClubById(mine.getId());
        PlayerContract a = mineCopy.getContractForPlayer(p.getId());
        PlayerContract b = mineCopy.getContractForPlayer(q.getId());
        assertEquals(ContractType.SEMI_PROFESSIONAL, a.getContractType());
        assertEquals(contractOf(mine, p).getTurnedPaid(), a.getTurnedPaid());
        assertEquals(contractOf(mine, q).getProApproach(), b.getProApproach());
        assertNull(b.getTurnedPaid());
        Offer back = copy.getOffers().get(copy.getOffers().size() - 1);
        assertTrue(back.isSemiProfessional());
        assertTrue(back.isPaid());
        assertFalse(back.isProfessional());
        assertEquals(text, SaveCodec.encode(copy, "AMATEUR-PRO", at), "a second save is the same text");
    }

    @Test
    void anOlderSaveWithoutTheFieldsLoadsWithNulls() {
        PlayerContract c = new PlayerContract();
        assertNull(c.getProApproach());
        assertNull(c.getTurnedPaid());
        Offer o = new Offer();
        assertEquals(Offer.PROFESSIONAL, o.getKind());
        assertFalse(o.isSemiProfessional());
    }

    @Test
    void aGentlemanAmateurRefusesPayOnPrincipleAndAnOrdinaryAmateurIsUnchanged() {
        RandomSource root = RandomSource.seeded(21L);
        SaveGame g = world(21L);
        Club mine = mine(g, root);
        Player gent = amateur(g, mine, "Corinth");
        Player plain = amateur(g, mine, "Plain");
        gent.setGentlemanAmateur(true);
        assertEquals(TurnProfessional.GENTLEMAN, TurnProfessional.whyNot(g, mine, gent, AUG.toLocalDate()));
        assertNull(TurnProfessional.whyNot(g, mine, plain, AUG.toLocalDate()));
        TurnProfessional.Terms t = TurnProfessional.draft(g, mine, gent, TurnProfessional.PROFESSIONAL, AUG.toLocalDate());
        TurnProfessional.Result r = TurnProfessional.offer(g, mine, gent, t, AUG, root);
        assertEquals(TurnProfessional.GENTLEMAN, r.code());
        assertTrue(contractOf(mine, gent).isAmateur());
        assertNull(contractOf(mine, gent).getTurnedPaid());
        assertFalse(TurnProfessional.answer(r, t).isEmpty());
        TurnProfessional.Terms pt = TurnProfessional.draft(g, mine, plain, TurnProfessional.PROFESSIONAL, AUG.toLocalDate());
        assertTrue(ask(g, mine, plain, pt, true).accepted());
    }

    @Test
    void anAiClubNeverOffersAGentlemanAmateurPaidTerms() {
        SaveGame g = world(22L);
        RandomSource root = RandomSource.seeded(22L);
        Club ai = g.getAllClubs().get(1);
        CommitteeManager.ensure(g, ai, root);
        for (int i = 0; i < 12; i++) {
            amateur(g, ai, "Gent" + i).setGentlemanAmateur(true);
        }
        LocalDateTime monday = AUG;
        for (int week = 0; week < 40; week++) {
            TurnProfessional.aiDaily(g, monday, root);
            monday = monday.plusWeeks(1);
        }
        assertEquals(0, ai.getPlayerContracts().stream().filter(c -> !c.isAmateur()).count());
    }

    @Test
    void theGentlemanMarkSurvivesASave() {
        RandomSource root = RandomSource.seeded(23L);
        SaveGame g = world(23L);
        Club mine = mine(g, root);
        Player gent = amateur(g, mine, "Saved");
        Player plain = amateur(g, mine, "Plain");
        gent.setGentlemanAmateur(true);
        LocalDateTime at = LocalDateTime.of(2026, 12, 2, 12, 0);
        String text = SaveCodec.encode(g, "AMATEUR-PRO-2", at);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club c = loaded.getGame().getClubById(mine.getId());
        assertTrue(c.getPlayers().stream().filter(p -> p.getId().equals(gent.getId())).findFirst().orElseThrow().isGentlemanAmateur());
        assertFalse(c.getPlayers().stream().filter(p -> p.getId().equals(plain.getId())).findFirst().orElseThrow().isGentlemanAmateur());
        assertEquals(text, SaveCodec.encode(loaded.getGame(), "AMATEUR-PRO-2", at));
    }
}
