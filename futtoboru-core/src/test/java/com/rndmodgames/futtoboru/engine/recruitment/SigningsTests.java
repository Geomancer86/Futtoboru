package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.GameInvariants;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * R-07 (design §6) on the shipped rules, hand-built clubs, no new game (fast tier): professional and amateur offers
 * sign, the committee votes a wage above its band, men refuse and ask for more, registration waits by the season's
 * rules (FA, residence until 1889, the League's 7 days from 1890) and keeps an unregistered man out of the side, AI
 * clubs sign from their lists, a rival's close-season approach meets a counter-offer or a consented move, the same
 * seed gives the same answers, and all of it survives a save.
 */
class SigningsTests extends BaseTest {

    private static final LocalDateTime AUG = LocalDateTime.of(1888, 8, 1, 0, 0);
    private static final String[] CLUBS = { "preston-north-end", "bolton-wanderers", "everton", "aston-villa",
            "stoke" };

    /** five clubs (the first the player's) and their pools on {@code day} */
    private static SaveGame world(long seed, LocalDateTime day) {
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
        g.setGameDate(day);
        Recruitment.afterDay(g, day, RandomSource.seeded(seed));
        return g;
    }

    /** runs R-07's days from the day after the game's date, {@code days} of them */
    private static void run(SaveGame g, int days, RandomSource root) {
        for (int i = 0; i < days; i++) {
            LocalDateTime d = g.getGameDate().plusDays(1);
            g.setGameDate(d);
            Signings.daily(g, d, root);
            GameInvariants.signingsAreSound(d.toString(), g);
        }
    }

    /** the first man of the club's own region (17 or older) that matches, in pool order */
    private static List<Player> men(SaveGame g, Club club, Predicate<Candidate> ok, int n) {
        String region = CandidatePools.regionOf(club).dataId();
        List<Player> out = new ArrayList<>();
        for (Candidate c : CandidatePools.inRegion(g, region)) {
            Player p = c.getPlayer();
            if (out.size() < n && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), g.getGameDate()) >= Signings.MIN_AGE
                    && Shortlists.entry(g, club.getId(), p.getId()) == null && ok.test(c)) {
                Shortlists.add(g, club, p, g.getGameDate());
                out.add(p);
            }
        }
        assertEquals(n, out.size(), "men found in " + region);
        return out;
    }

    private static boolean paid(Candidate c) {
        return !"amateur".equals(c.getSourceKind());
    }

    private static Club mine(SaveGame g, RandomSource root, int bandPence) {
        Club mine = g.getCurrentClub();
        CommitteeManager.ensure(g, mine, root);
        mine.getCommittee().setWageBandPence(bandPence);
        return mine;
    }

    private static Offer pro(SaveGame g, Club club, Player p, int shillings) {
        Offer o = Signings.draft(g, club, p, g.getGameDate());
        Signings.setKind(o, true);
        o.setWeeklyPence(shillings * 12);
        return o;
    }

    private static List<Message> letters(SaveGame g, String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : g.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    /** a squad man on a professional engagement for the season */
    private static Player squadMan(SaveGame g, Club club, String last, int shillings) {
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
        // RG-3a: a current game's man has his hidden ceiling (without one the load derives it: FIX-REDDEV)
        com.rndmodgames.futtoboru.engine.season.Ceiling.assignDerived(p, g.getGameDate().toLocalDate());
        club.getPlayers().add(p);
        PlayerContract c = new PlayerContract(p.getId(), club.getId(), ContractType.PROFESSIONAL);
        c.setId(g.getIdAllocator().nextId());
        c.setSeason(ContractCalendar.seasonOf(g.getGameDate().toLocalDate()));
        c.setStartDate(g.getGameDate());
        c.setEndDate(ContractCalendar.seasonEnd(c.getSeason()));
        c.setWeeklyWage(com.rndmodgames.futtoboru.data.ContractBand.ofShillings(shillings));
        club.addPlayerContract(c);
        return p;
    }

    /** a free agent with no late club (not of any district) */
    private static Player stranger(SaveGame g, String last) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Sandy");
        person.setLastname(last);
        person.setBirthDate(LocalDateTime.of(1866, 1, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(Position.values()[0]);
        com.rndmodgames.futtoboru.engine.season.Ceiling.assignDerived(p, g.getGameDate().toLocalDate()); // RG-3a
        g.getFreeAgents().add(p);
        return p;
    }

    @Test
    void aProfessionalOfferIsAnsweredByLetterAndHeSignsAndIsRegistered() {
        RandomSource root = RandomSource.seeded(7L);
        SaveGame g = world(7L, AUG);
        Club mine = mine(g, root, 2400);
        Player p = men(g, mine, SigningsTests::paid, 1).get(0);
        int want = Signings.wantedShillings(g, mine, p, AUG.toLocalDate(), root);
        Offer o = pro(g, mine, p, want + 2);
        o.setSummerPence(120);
        Signings.nextJob(o);
        o.setSigningOnPence(240);
        assertEquals(Signings.SENT, Signings.send(g, mine, o, AUG, root));
        assertEquals(Signings.WAITING, Signings.send(g, mine, pro(g, mine, p, want), AUG, root));
        BigDecimal before = mine.getClubBalance();

        while (o.isOpen()) {
            assertTrue(g.getGameDate().isBefore(AUG.plusDays(4)), "he answers in 1-3 days");
            run(g, 1, root);
        }
        assertEquals(o.getDue(), g.getGameDate());
        assertEquals(Offer.ACCEPTED, o.getStatus());
        assertTrue(mine.getPlayers().contains(p), "he joined the squad");
        assertNull(Perception.candidateOf(g, p), "he left the pools");
        assertNull(Shortlists.entry(g, mine.getId(), p.getId()), "he left the shortlist");
        PlayerContract c = mine.getContractForPlayer(p.getId());
        assertEquals(ContractType.PROFESSIONAL, c.getContractType());
        assertEquals(0, c.getWeeklyWage().compareTo(Shortlists.pounds((want + 2) * 12)));
        assertEquals(0, c.getSummerWage().compareTo(new BigDecimal("0.5")));
        assertEquals("mill", c.getJobFound());
        assertEquals(1888, c.getSeason());
        assertEquals(ContractCalendar.seasonEnd(1888), c.getEndDate());
        assertTrue(mine.getClubBalance().compareTo(before.subtract(BigDecimal.ONE)) <= 0, "signing-on booked");
        assertEquals(1, letters(g, Signings.MSG_OFFER).size());

        // a local man: the FA registration only, two days by post; not available until then
        Registration r = Registrations.pendingOf(g, p.getId());
        assertNotNull(r);
        assertFalse(r.isResidence());
        assertEquals(o.getDue().toLocalDate().plusDays(Registrations.FA_DAYS), r.getApproval().toLocalDate());
        assertFalse(TeamSheets.isAvailable(p), "unregistered, he cannot be picked");
        while (g.getGameDate().toLocalDate().isBefore(r.getApproval().toLocalDate())) {
            run(g, 1, root);
        }
        assertEquals(Registration.APPROVED, r.getStatus());
        assertTrue(TeamSheets.isAvailable(p), "registered, he may play");
    }

    @Test
    void amateursTakeExpensesAndAreRegisteredAtOnceButSignNoProfessionalForm() {
        RandomSource root = RandomSource.seeded(11L);
        SaveGame g = world(11L, AUG);
        Club mine = mine(g, root, 2400);
        List<Player> gents = men(g, mine, c -> "amateur".equals(c.getSourceKind()), 4);
        Player paid = men(g, mine, SigningsTests::paid, 1).get(0);
        // a gentleman signs no professional form, whatever the wage
        Offer big = pro(g, mine, gents.get(0), 100);
        big.setRound(1);
        assertEquals(Signings.REASON_GENTLEMAN, Signings.decide(g, mine, big, gents.get(0), AUG.toLocalDate(), root)
                .reason());
        for (Player p : gents) {
            Offer o = Signings.draft(g, mine, p, AUG);
            Signings.setKind(o, false);
            assertEquals(Signings.SENT, Signings.send(g, mine, o, AUG, root));
        }
        Offer am = Signings.draft(g, mine, paid, AUG);
        Signings.setKind(am, false);
        Signings.send(g, mine, am, AUG, root);
        run(g, 3, root);
        int signed = 0;
        for (Player p : gents) {
            Offer o = Signings.lastOffer(g, mine.getId(), p.getId());
            if (Offer.ACCEPTED.equals(o.getStatus())) {
                signed++;
                PlayerContract c = mine.getContractForPlayer(p.getId());
                assertTrue(c.isAmateur());
                assertEquals(0, c.getWeeklyWage().signum());
                assertTrue(c.getWeeklyExpenses().signum() > 0, "expenses only");
                assertNull(Registrations.pendingOf(g, p.getId()), "no registration wait for an amateur in 1888");
                assertTrue(TeamSheets.isAvailable(p));
            } else {
                assertEquals(Signings.REASON_FAR, o.getReason());
            }
        }
        assertTrue(signed >= 2, "amateurs near home take amateur terms: " + signed + " of " + gents.size());
        assertTrue(Set.of(Offer.ACCEPTED, Offer.REFUSED).contains(am.getStatus()));
        if (Offer.REFUSED.equals(am.getStatus())) {
            assertEquals(Signings.REASON_WANTS_WAGE, am.getReason());
        }
    }

    @Test
    void aWageAboveTheBandGoesToTheCommitteeVote() {
        RandomSource root = RandomSource.seeded(13L);
        SaveGame g = world(13L, AUG);
        Club mine = mine(g, root, 240);
        List<Player> two = men(g, mine, SigningsTests::paid, 2);
        Offer within = pro(g, mine, two.get(0), 15);
        assertEquals(Signings.SENT, Signings.send(g, mine, within, AUG, root));
        assertTrue(letters(g, Signings.MSG_VOTE).isEmpty(), "within the band: no vote");

        Offer above = pro(g, mine, two.get(1), 80);
        Committee.WageDecision vote = Committee.approveWage(mine, Shortlists.pounds(80 * 12));
        assertTrue(vote.voted());
        String result = Signings.send(g, mine, above, AUG, root);
        assertEquals(vote.approved() ? Signings.SENT : Signings.VOTED_DOWN, result);
        assertEquals(1, letters(g, Signings.MSG_VOTE).size(), "the vote by letter");
        if (!vote.approved()) {
            assertEquals(Offer.VOTED_DOWN, above.getStatus());
            assertNull(Signings.openOffer(g, mine.getId(), two.get(1).getId()));
        }
        // a committee that is near broke and doubts the secretary votes a huge wage down
        mine.getCommittee().setConfidence(0);
        mine.setClubBalance(new BigDecimal("-50"));
        Player third = men(g, mine, SigningsTests::paid, 1).get(0);
        assertEquals(Signings.VOTED_DOWN, Signings.send(g, mine, pro(g, mine, third, 200), AUG, root));
    }

    @Test
    void menRefuseWithAReasonAskForMoreAndTheYoungestMayNotSign() {
        RandomSource root = RandomSource.seeded(17L);
        SaveGame g = world(17L, AUG);
        Club mine = mine(g, root, 2400);
        List<Player> men = men(g, mine, SigningsTests::paid, 3);
        LocalDate day = AUG.toLocalDate();

        Offer low = pro(g, mine, men.get(0), 1);
        Signings.send(g, mine, low, AUG, root);
        int want = Signings.wantedShillings(g, mine, men.get(1), day, root);
        Offer near = pro(g, mine, men.get(1), (int) Math.floor(want * 0.85));
        Signings.send(g, mine, near, AUG, root);
        run(g, 3, root);
        assertEquals(Offer.REFUSED, low.getStatus());
        assertTrue(Set.of(Signings.REASON_WAGE, Signings.REASON_SMALL_CLUB).contains(low.getReason()), low.getReason());
        assertEquals(Offer.ASKED, near.getStatus());
        assertTrue(near.getAskedPence() > near.getWeeklyPence());
        assertEquals(1, letters(g, Signings.MSG_OFFER).stream().filter(m -> m.getPlainTextMessage()
                .contains(Signings.money(near.getAskedPence()))).count(), "his letter names his price");

        // what he asked, on the same terms: he signs
        Offer again = Signings.redraft(g, mine, men.get(1), near, g.getGameDate());
        assertEquals(near.getAskedPence().intValue(), again.getWeeklyPence());
        assertEquals(Signings.SENT, Signings.send(g, mine, again, g.getGameDate(), root));
        assertEquals(2, again.getRound());
        run(g, 3, root);
        assertEquals(Offer.ACCEPTED, again.getStatus());
        assertTrue(mine.getPlayers().contains(men.get(1)));

        // D28 Q9: no man under 17
        Player boy = men.get(2);
        boy.getPerson().setBirthDate(g.getGameDate().minusYears(16));
        assertEquals(Signings.TOO_YOUNG, Signings.send(g, mine, pro(g, mine, boy, 30), g.getGameDate(), root));
    }

    @Test
    void registrationWaitsFollowTheSeasonsRules() {
        RandomSource root = RandomSource.seeded(19L);
        // 1888: a stranger must take up residence (16 days, lodgings booked); a year later the rule is gone
        SaveGame g = world(19L, LocalDateTime.of(1888, 8, 20, 0, 0));
        Club bolton = g.getAllClubs().get(1);
        Player scot = stranger(g, "McLean");
        bolton.getPlayers().add(scot);
        BigDecimal before = bolton.getClubBalance();
        Registration r = Registrations.register(g, bolton, scot, true, null, g.getGameDate());
        assertTrue(r.isResidence());
        assertEquals(Registrations.FA_DAYS + Registrations.RESIDENCE_DAYS,
                java.time.temporal.ChronoUnit.DAYS.between(g.getGameDate(), r.getApproval()));
        assertEquals(0, before.subtract(bolton.getClubBalance()).compareTo(Shortlists.pounds(
                Registrations.RESIDENCE_COST_PENCE)));
        assertFalse(TeamSheets.isAvailable(scot));

        LocalDateTime later = LocalDateTime.of(1889, 8, 20, 0, 0);
        Player other = stranger(g, "Gow");
        bolton.getPlayers().add(other);
        Registration r2 = Registrations.register(g, bolton, other, true, null, later);
        assertFalse(r2.isResidence(), "the residence rule was dropped in 1889");
        assertEquals(later.plusDays(Registrations.FA_DAYS), r2.getApproval());

        // from September 1890 a League club's man waits the League's 7 days; a club outside it does not
        LocalDateTime sep90 = LocalDateTime.of(1890, 9, 15, 0, 0);
        Club preston = g.getAllClubs().get(0);
        Authority fa = new Authority();
        League league = new League();
        league.setLeagueClubs(new ArrayList<>(List.of(preston)));
        fa.getLeagues().add(league);
        g.setMainAuthority(fa);
        Player doig = stranger(g, "Doig");
        preston.getPlayers().add(doig);
        Registration r3 = Registrations.register(g, preston, doig, true, null, sep90);
        assertEquals(sep90.plusDays(7), r3.getApproval());
        Player amateur = stranger(g, "Smith");
        preston.getPlayers().add(amateur);
        assertEquals(sep90.plusDays(7), Registrations.register(g, preston, amateur, false, null, sep90).getApproval(),
                "the League's wait is for every man");
        Player outside = stranger(g, "Hay");
        bolton.getPlayers().add(outside);
        assertEquals(sep90.plusDays(Registrations.FA_DAYS),
                Registrations.register(g, bolton, outside, true, null, sep90).getApproval());

        // he cannot be picked until the day his registration has run; then he can
        g.setGameDate(sep90);
        for (int i = 1; i <= 7; i++) {
            LocalDateTime d = sep90.plusDays(i);
            Registrations.daily(g, d, root);
            assertEquals(i >= 7, TeamSheets.isAvailable(doig), "day " + i);
        }
        assertEquals(Registration.APPROVED, r3.getStatus());
        assertTrue(Registrations.scottishBan(LocalDate.of(1890, 1, 1)));
        assertFalse(Registrations.scottishBan(LocalDate.of(1893, 6, 1)));
    }

    @Test
    void aiClubsSignFromTheirListsTheSameWay() {
        RandomSource root = RandomSource.seeded(23L);
        SaveGame g = world(23L, LocalDateTime.of(1888, 7, 1, 0, 0));
        Club bolton = g.getAllClubs().get(1);
        List<Player> listed = men(g, bolton, SigningsTests::paid, 8);
        run(g, 56, root);
        int offers = 0;
        int signed = 0;
        for (Offer o : g.getOffers()) {
            if (!bolton.getId().equals(o.getClub())) {
                continue;
            }
            offers++;
            if (Offer.ACCEPTED.equals(o.getStatus())) {
                signed++;
                Player p = listed.stream().filter(x -> x.getId().equals(o.getPlayer())).findFirst().orElseThrow();
                assertTrue(bolton.getPlayers().contains(p));
                assertNotNull(bolton.getContractForPlayer(p.getId()));
                assertNull(Perception.candidateOf(g, p));
            }
        }
        assertTrue(offers >= 4, "an offer a Monday: " + offers);
        assertTrue(signed >= 1, "AI signings: " + signed);
        assertTrue(letters(g, Signings.MSG_OFFER).isEmpty(), "no letters for an AI club's offers");
    }

    @Test
    void aRivalsCloseSeasonApproachMeetsACounterOfferOrAConsentedMove() {
        RandomSource root = RandomSource.seeded(29L);
        SaveGame g = world(29L, LocalDateTime.of(1888, 6, 4, 0, 0));
        Club mine = mine(g, root, 2400);
        Club bolton = g.getAllClubs().get(1);
        assertTrue(Poaching.season(LocalDate.of(1888, 6, 4)));
        assertFalse(Poaching.season(LocalDate.of(1888, 10, 1)), "not in the playing season");
        assertFalse(Poaching.season(LocalDate.of(1894, 6, 4)), "not under retain and transfer");
        Player kept = squadMan(g, mine, "Ross", 40);
        Player lost = squadMan(g, mine, "Dewhurst", 30);

        Approach a = Poaching.make(g, bolton, mine, kept, 50 * 12, g.getGameDate());
        Message news = letters(g, Poaching.MSG_APPROACH).get(0);
        assertEquals(a, Poaching.ofLetter(g, news.getId()));
        assertEquals(Signings.SENT, Poaching.counter(g, a, 52 * 12, g.getGameDate()));
        Approach b = Poaching.make(g, bolton, mine, lost, 45 * 12, g.getGameDate());
        Poaching.letGo(b);
        assertEquals(0.1, Poaching.goes(a, 40 * 12), 1e-9);
        assertEquals(1.0, Poaching.goes(b, 30 * 12), 1e-9);

        BigDecimal balance = mine.getClubBalance();
        run(g, Poaching.ANSWER_DAYS, root);
        assertFalse(a.isOpen());
        if (Approach.STAYED.equals(a.getStatus())) {
            assertEquals(0, mine.getContractForPlayer(kept.getId()).getWeeklyWage()
                    .compareTo(Shortlists.pounds(52 * 12)), "he stays on the counter-offer");
        }
        assertEquals(Approach.LEFT, b.getStatus());
        // a second registration in the season: he plays for us until the FA Council decides
        Registration r = Registrations.pendingOf(g, lost.getId());
        assertNotNull(r);
        assertTrue(r.isConsent());
        assertEquals(mine.getId(), r.getFromClub());
        assertTrue(mine.getPlayers().contains(lost));
        assertTrue(TeamSheets.isAvailable(lost));
        run(g, Registrations.COUNCIL_DAYS, root);
        assertFalse(r.isPending());
        if (Registration.APPROVED.equals(r.getStatus())) {
            assertTrue(bolton.getPlayers().contains(lost));
            assertFalse(mine.getPlayers().contains(lost));
            assertNull(mine.getContractForPlayer(lost.getId()));
            assertEquals(0, bolton.getContractForPlayer(lost.getId()).getWeeklyWage()
                    .compareTo(Shortlists.pounds(45 * 12)));
            assertEquals(0, mine.getClubBalance().subtract(balance).compareTo(Shortlists.pounds(
                    Registrations.retainingFeePence(LocalDate.of(1888, 6, 1)))), "the retaining fees repaid");
            assertTrue(mine.getExpensesHistory().stream().anyMatch(e -> Shortlists.ONE_OFF.equals(e.getPeriodType())
                    && e.getOtherIncome().signum() > 0), "the fees are in the books");
        } else {
            assertTrue(mine.getPlayers().contains(lost));
        }
        assertFalse(letters(g, Registrations.MSG_COUNCIL).isEmpty());
        assertEquals(2, letters(g, Poaching.MSG_OUTCOME).size());
    }

    /**
     * S-02 regression: a man signed in the game's first month (1888-89 starts on 1 April 1888 with 1888 engagements,
     * before the engagements' calendar turns on 1 May) is engaged and registered for the game's season, not 1887 (the
     * bot seasons found AI squad men with no running engagement, and 1887 engagements left after the rollover).
     */
    @Test
    void aManSignedInTheFirstMonthIsEngagedForTheGamesSeason() {
        RandomSource root = RandomSource.seeded(41L);
        LocalDateTime april = LocalDateTime.of(1888, 4, 2, 0, 0);
        SaveGame g = world(41L, april);
        g.setContractsSeason(1888);
        Club mine = mine(g, root, 2400);
        Player p = men(g, mine, c -> true, 1).get(0);
        Offer o = Signings.draft(g, mine, p, april);
        assertEquals(Signings.SENT, Signings.send(g, mine, o, april, root));
        Signings.sign(g, mine, o, p, april, root);
        PlayerContract c = mine.getContractForPlayer(p.getId());
        assertEquals(1888, c.getSeason());
        assertEquals(ContractCalendar.seasonEnd(1888), c.getEndDate());
        for (Registration r : g.getRegistrations()) {
            if (p.getId().equals(r.getPlayer())) {
                assertEquals(1888, r.getSeason().intValue());
            }
        }
    }

    /**
     * S-02 regression: an AI club offers a professional wage, or approaches the player's man, only within its band
     * and with a season of the wage in hand (small clubs took League men at League wages and fell into debt).
     */
    @Test
    void aiClubsOnlyOfferWagesTheyCanPay() {
        SaveGame g = world(47L, AUG);
        Club rival = g.getAllClubs().get(1);
        com.rndmodgames.futtoboru.data.ContractBand band =
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.bandOf(g, rival, 1888);
        int cap = (int) Math.floor(com.rndmodgames.futtoboru.data.ContractBand.shillings(band.getSeasonWageMax())
                * Signings.AI_STRETCH);
        rival.setClubBalance(new BigDecimal("300"));
        assertTrue(Signings.affords(rival, 10 * 12));
        assertTrue(Poaching.canPay(g, rival, Math.min(10, cap), AUG.toLocalDate()));
        assertFalse(Poaching.canPay(g, rival, cap + 1, AUG.toLocalDate()), "over its band");
        rival.setClubBalance(new BigDecimal("5"));
        assertFalse(Signings.affords(rival, 10 * 12), "10s a week for a season is more than £5");
        assertFalse(Poaching.canPay(g, rival, Math.min(10, cap), AUG.toLocalDate()), "no money in hand");
    }

    /** S-02: a one-off income is booked once and explained by its record (not an expense). */
    @Test
    void aOneOffIncomeIsInTheBooks() {
        SaveGame g = world(43L, AUG);
        Club mine = g.getCurrentClub();
        BigDecimal before = mine.getClubBalance();
        Shortlists.receive(mine, 420, AUG);
        assertEquals(0, mine.getClubBalance().subtract(before).compareTo(new BigDecimal("1.75")));
        com.rndmodgames.futtoboru.data.ClubExpenses e = mine.getExpensesHistory()
                .get(mine.getExpensesHistory().size() - 1);
        assertEquals(Shortlists.ONE_OFF, e.getPeriodType());
        assertEquals(0, e.getOtherIncome().compareTo(new BigDecimal("1.75")));
        assertEquals(0, e.getTotalExpenses().signum(), "income, not an expense");
    }

    /** a short scenario: offers to three men, an approach; its trace */
    private static String scenario(long seed) {
        RandomSource root = RandomSource.seeded(seed);
        SaveGame g = world(seed, LocalDateTime.of(1888, 6, 4, 0, 0));
        Club mine = mine(g, root, 2400);
        StringBuilder b = new StringBuilder();
        for (Player p : men(g, mine, SigningsTests::paid, 3)) {
            Signings.send(g, mine, pro(g, mine, p, 30), g.getGameDate(), root);
        }
        Player ours = squadMan(g, mine, "Holt", 40);
        Poaching.letGo(Poaching.make(g, g.getAllClubs().get(2), mine, ours, 55 * 12, g.getGameDate()));
        run(g, 20, root);
        for (Offer o : g.getOffers()) {
            b.append(o).append(' ').append(o.getReason()).append(' ').append(o.getAskedPence()).append(' ')
                    .append(o.getDue()).append('\n');
        }
        for (Registration r : g.getRegistrations()) {
            b.append(r).append('\n');
        }
        for (Approach a : g.getApproaches()) {
            b.append(a).append('\n');
        }
        return b.toString();
    }

    @Test
    void theSameSeedGivesTheSameAnswers() {
        String one = scenario(31L);
        assertEquals(one, scenario(31L));
        assertTrue(one.contains("Offer["), one);
    }

    @Test
    void offersRegistrationsAndApproachesSurviveASave() {
        RandomSource root = RandomSource.seeded(37L);
        SaveGame g = world(37L, AUG);
        Club mine = mine(g, root, 2400);
        List<Player> men = men(g, mine, SigningsTests::paid, 2);
        Player p = men.get(0);
        Offer o = pro(g, mine, p, Signings.wantedShillings(g, mine, p, AUG.toLocalDate(), root) + 3);
        Signings.nextJob(o);
        Signings.send(g, mine, o, AUG, root);
        Signings.send(g, mine, pro(g, mine, men.get(1), 2), AUG, root);
        Player ours = squadMan(g, mine, "Goodall", 40);
        Approach a = Poaching.make(g, g.getAllClubs().get(1), mine, ours, 50 * 12, AUG);
        Poaching.counter(g, a, 54 * 12, AUG);
        run(g, 3, root);
        assertNotNull(p.getRegistrationDue(), "pending at the save");

        // the test world is built by hand: give it what a real career holds (ceilings, a regen pool), so the load,
        // which back-fills only what an older save lacks, has nothing to add
        com.rndmodgames.futtoboru.engine.season.Ceiling.backfill(g);
        if (g.getRegenProfiles() == null) {
            g.setRegenProfiles(new java.util.ArrayList<>());
        }
        LocalDateTime at = LocalDateTime.of(2026, 11, 28, 12, 0);
        String text = SaveCodec.encode(g, "R-07", at);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame copy = loaded.getGame();
        assertEquals(g.getOffers().toString(), copy.getOffers().toString());
        assertEquals(g.getRegistrations().toString(), copy.getRegistrations().toString());
        assertEquals(g.getApproaches().toString(), copy.getApproaches().toString());
        assertEquals(54 * 12, copy.getApproaches().get(0).getCounterPence().intValue());
        Club mineCopy = copy.getClubById(mine.getId());
        Player pCopy = Registrations.findMan(copy, p.getId());
        assertEquals(p.getRegistrationDue(), pCopy.getRegistrationDue());
        assertFalse(TeamSheets.isAvailable(pCopy));
        assertEquals("mill", mineCopy.getContractForPlayer(p.getId()).getJobFound());
        assertEquals(text, SaveCodec.encode(copy, "R-07", at), "a second save is the same text");
    }

    @Test
    void aCounterTheCommitteeVotesDownIsSentAtTheBandInstead() {
        RandomSource root = RandomSource.seeded(31L);
        SaveGame g = world(31L, LocalDateTime.of(1888, 6, 4, 0, 0));
        Club mine = mine(g, root, 2400);
        Club bolton = g.getAllClubs().get(1);
        Player kept = squadMan(g, mine, "Ross", 20);
        Approach a = Poaching.make(g, bolton, mine, kept, 50 * 12, g.getGameDate());
        assertNull(a.getCounterPence());
        String result = Poaching.counter(g, a, 2400 * 20, g.getGameDate());
        assertTrue(Signings.SENT_BAND.equals(result) || Signings.SENT.equals(result), result);
        assertNotNull(a.getCounterPence(), "the counter-offer is in the approach");
        assertTrue(a.getCounterPence() > 20 * 12, "he is offered more than he earns");
        assertFalse(a.isReleased());
    }

    /**
     * PT4-FIX: PT-FIX-RECRUIT's bug (a counter above what the committee will pay was voted down and changed nothing,
     * the button "did nothing"): across many seeds a refused counter is always re-sent at the band (SENT_BAND, the
     * band stored, not released); never VOTED_DOWN with an empty counter while the band is above his wage.
     */
    @Test
    void aVotedDownCounterIsAlwaysReSentAtTheBandForAnyClubHumanOrAi() {
        int band = 2400;
        int sentBand = 0;
        for (long seed = 1; seed <= 12; seed++) {
            for (boolean human : new boolean[] { true, false }) {
                RandomSource root = RandomSource.seeded(seed);
                SaveGame g = world(seed, LocalDateTime.of(1888, 6, 4, 0, 0));
                Club mine = mine(g, root, band);
                Club own = mine;
                if (!human) {
                    own = g.getAllClubs().get(2);
                    CommitteeManager.ensure(g, own, root);
                    own.getCommittee().setWageBandPence(band);
                }
                Club bolton = g.getAllClubs().get(1);
                Player kept = squadMan(g, own, "Ross", 20);
                Approach a = Poaching.make(g, bolton, own, kept, 50 * 12, g.getGameDate());
                int before = letters(g, Signings.MSG_VOTE).size();
                String result = Poaching.counter(g, a, band * 20, g.getGameDate());
                String why = "seed " + seed + (human ? " human " : " AI ") + result;
                assertNotEquals(Signings.GONE, result, why);
                assertNotNull(a.getCounterPence(), "a counter-offer is always in the approach: " + why);
                assertTrue(a.getCounterPence() > 20 * 12, "he is offered more than he earns: " + why);
                assertFalse(a.isReleased(), why);
                if (Signings.SENT_BAND.equals(result)) {
                    sentBand++;
                    assertEquals(band, a.getCounterPence().intValue(), "re-sent at the band: " + why);
                } else {
                    assertEquals(Signings.SENT, result, why);
                    assertEquals(band * 20, a.getCounterPence().intValue(), why);
                }
                // the vote letter goes to the human secretary only
                assertEquals(before + (human ? 1 : 0), letters(g, Signings.MSG_VOTE).size(), why);
            }
        }
        assertTrue(sentBand >= 12, "a stretch the committee refuses is the usual case: " + sentBand);
    }
}
