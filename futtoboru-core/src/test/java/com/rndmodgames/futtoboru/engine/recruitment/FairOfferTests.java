package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SIGN-UX-02: the fair offer is the engine's own price, and the likely-acceptance band is the real answer's own logic:
 * a "they take it" fee band is an accepted bid, a "refusal" one a refused bid; a "sure" terms band is an accepted
 * offer for every man and seed, a "refusal" one never is.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FairOfferTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);
    private static final LocalDateTime AUG = LocalDateTime.of(1888, 8, 1, 0, 0);
    private static final String[] CLUBS = { "preston-north-end", "bolton-wanderers", "everton", "aston-villa", "stoke" };

    // ------------------------------------------------------------------------------------------------ the fee

    private final SaveGame fee = new SaveGame();

    private Club club(String name, int level) {
        Club c = new Club();
        c.setId(fee.getIdAllocator().nextId());
        c.setDataId(name.toLowerCase());
        c.setName(name);
        Country england = new Country();
        england.setDataId("england");
        c.setCountry(england);
        c.setClubBalance(new BigDecimal("5000000"));
        League l = new League();
        l.setName("Football League First Division");
        l.setLevel(level);
        l.setLeagueClubs(new ArrayList<>(List.of(c)));
        c.setCurrentLeague(l);
        fee.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, float skill, int born) {
        Player p = new Player();
        p.setId(fee.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Alan");
        person.setLastname("Ball");
        person.setBirthDate(LocalDateTime.of(born, 5, 12, 0, 0));
        person.setCurrentClubId(at.getId());
        p.setPerson(person);
        p.setPosition(Position.values()[at.getPlayers().size() % (Position.LEFT_WING.ordinal() + 1)]); // every place of the side
        for (String a : new String[] { "Acceleration", "Speed", "Stamina", "Strength", "Passing", "Kicking",
                "Dribbling", "Tackling", "Heading", "Positioning", "Teamwork", "Determination", "FootballIq" }) {
            try {
                Player.class.getMethod("set" + a, Float.class).invoke(p, skill);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(a, e);
            }
        }
        at.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(fee.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(at.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(BigDecimal.valueOf(40));
        c.setSeason(1965);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    @Test
    void theFairFeeIsTheAskingPriceAndTheBandIsTheSellersHaggle() {
        Club everton = club("Everton", 1);
        Club leeds = club("Leeds United", 1);
        Player regular = null;
        for (int i = 0; i < 30; i++) {
            Player p = man(everton, 15f - i * 0.1f, 1938 + i % 4);
            if (i == 14) {
                regular = p;
            }
        }
        AskingPrice.Ask ask = AskingPrice.of(fee, everton, regular, OCT_1965);
        assertEquals(ask.pence(), FairOffer.fairFee(fee, everton, regular, OCT_1965), "the fair fee is his price");
        FairOffer.Read atPrice = FairOffer.feeRead(fee, leeds, everton, regular, ask.pence(), OCT_1965);
        assertEquals(FairOffer.Odds.SURE, atPrice.odds());
        assertTrue(atPrice.why().startsWith("Everton will take this fee: they rate him ") && atPrice.why().contains("star")
                && !atPrice.why().contains("signux02_"), atPrice.why());

        // over seeded offers (a share of the price, a seller short or flush), the band is the haggle's own answer
        int counters = 0;
        int refusals = 0;
        for (int share = 40; share <= 110; share += 5) {
            for (BigDecimal balance : new BigDecimal[] { new BigDecimal("1"), new BigDecimal("40000"),
                    new BigDecimal("900000000") }) {
                everton.setClubBalance(balance);
                int offer = (int) Math.max(240, Math.round(ask.pence() * share / 100.0 / 240) * 240);
                int[] counter = new int[1];
                OpenBid.Outcome real = OpenBid.haggle(ask.pence(), offer, OpenBid.mood(everton, ask.pence(), OCT_1965),
                        counter);
                FairOffer.Read read = FairOffer.feeRead(fee, leeds, everton, regular, offer, OCT_1965);
                FairOffer.Odds expect = real == OpenBid.Outcome.ACCEPTED ? FairOffer.Odds.SURE
                        : real == OpenBid.Outcome.COUNTER ? FairOffer.Odds.CLOSE : FairOffer.Odds.REFUSE;
                assertEquals(expect, read.odds(), share + "% against " + balance);
                counters += real == OpenBid.Outcome.COUNTER ? 1 : 0;
                refusals += real == OpenBid.Outcome.REFUSED ? 1 : 0;
            }
        }
        assertTrue(counters > 0 && refusals > 0, "the cases cover each answer");
        everton.setClubBalance(new BigDecimal("40000"));
        FairOffer.Read more = FairOffer.feeRead(fee, leeds, everton, regular, (int) (ask.pence() * 0.8 / 240) * 240,
                OCT_1965);
        if (more.odds() == FairOffer.Odds.CLOSE) {
            assertTrue(more.why().startsWith("Everton want more: they rate him "), more.why());
        }
    }

    // ------------------------------------------------------------------------------------------------ the terms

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

    private static List<Player> pool(SaveGame g, Club club, boolean amateurs) {
        List<Player> out = new ArrayList<>();
        for (Candidate c : CandidatePools.inRegion(g, CandidatePools.regionOf(club).dataId())) {
            Player p = c.getPlayer();
            boolean amateur = "amateur".equals(c.getSourceKind());
            if (amateur == amateurs && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && CandidatePools.age(p.getPerson(), AUG) >= Signings.MIN_AGE) {
                out.add(p);
            }
        }
        return out;
    }

    @Test
    void theFairWageIsTheEnginesPriceHeldToTheBandWithNoSilentRaise() {
        RandomSource root = RandomSource.seeded(3L);
        SaveGame g = world(3L);
        Club mine = g.getCurrentClub();
        CommitteeManager.ensure(g, mine, root);
        mine.getCommittee().setWageBandPence(2400);
        LocalDate day = AUG.toLocalDate();
        int seen = 0;
        for (Player p : pool(g, mine, false)) {
            ContractBand band = ContractManager.bandOf(g, mine, CandidatePools.poolSeason(g, day));
            int asking = Math.max(Signings.MIN_ASK_SHILLINGS, ContractBand.shillings(ContractTerms.askingWage(p, band, day)));
            int price = (int) Math.round(asking * Signings.standing(g, mine, CandidatePools.poolSeason(g, day))
                    * FairOffer.TYPICAL_GREED);
            int expect = Math.max(1, Math.min(price, 2400 / 12)); // the band: 2400 pence a week
            Offer o = Signings.draft(g, mine, p, AUG);
            Signings.setKind(o, true);
            FairOffer.fairTerms(g, mine, p, o, day);
            assertEquals(expect * 12, o.getWeeklyPence(), "his fair wage is the engine's price");
            assertEquals(com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.seasonsFor(mine, p, day),
                    FairOffer.fairSeasons(mine, p, day));
            seen++;
        }
        assertTrue(seen > 0);
    }

    @Test
    void theTermsBandNeverContradictsHisRealAnswer() {
        int sure = 0;
        int refuse = 0;
        int cases = 0;
        int likelyTaken = 0;
        int likely = 0;
        for (long seed = 1; seed <= 5; seed++) {
            RandomSource root = RandomSource.seeded(seed);
            SaveGame g = world(seed);
            Club mine = g.getCurrentClub();
            CommitteeManager.ensure(g, mine, root);
            mine.getCommittee().setWageBandPence(2400);
            LocalDate day = AUG.toLocalDate();
            List<Player> men = pool(g, mine, false);
            men.addAll(pool(g, mine, true));
            for (Player p : men.subList(0, Math.min(14, men.size()))) {
                for (int shillings : new int[] { 3, 8, 12, 16, 20, 26, 34, 45, 70 }) {
                    for (boolean pro : new boolean[] { true, false }) {
                        Offer o = Signings.draft(g, mine, p, AUG);
                        Signings.setKind(o, pro);
                        o.setWeeklyPence(shillings * 12);
                        if (!pro) {
                            o.setExpensesPence(shillings * 6);
                        }
                        FairOffer.Read read = FairOffer.termsRead(g, mine, p, o, day, root);
                        Signings.Answer real = Signings.decide(g, mine, o, p, day, root);
                        boolean taken = Offer.ACCEPTED.equals(real.status());
                        cases++;
                        assertNotNull(read.why());
                        if (read.odds() == FairOffer.Odds.SURE) {
                            sure++;
                            assertTrue(taken, "sure, yet " + real.status() + "/" + real.reason() + " for " + shillings
                                    + "s, pro " + pro + ", seed " + seed);
                        } else if (read.odds() == FairOffer.Odds.REFUSE) {
                            refuse++;
                            assertTrue(!taken, "refusal, yet taken at " + shillings + "s, pro " + pro + ", seed " + seed);
                        } else if (read.odds() == FairOffer.Odds.LIKELY) {
                            likely++;
                            likelyTaken += taken ? 1 : 0;
                        }
                    }
                }
            }
        }
        assertTrue(cases > 300 && sure > 0 && refuse > 0, "cases " + cases + ", sure " + sure + ", refuse " + refuse);
        assertTrue(likely == 0 || likelyTaken * 2 >= likely, "'probably yes' was taken " + likelyTaken + " of " + likely);
    }
}
