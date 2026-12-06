package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-STOKE: Stoke started 1888-89 with 32 paid engagements (reserves and two lent Preston men included) on a
 * 5,000 ground and ended the season about GBP 1,400 in debt. A club's starting engagements now fit its means.
 */
class StartingTermsTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Club club(int men, int capacity, int wageShillings) {
        Club c = new Club();
        c.setId(1L);
        c.setDataId("test");
        Stadium s = new Stadium();
        s.setCapacity(capacity);
        c.setStadium(s);
        for (int i = 0; i < men; i++) {
            Player p = new Player();
            p.setId(100L + i);
            Person person = new Person();
            person.setId(100L + i);
            person.setBirthDate(LocalDateTime.of(1864, 1, 1, 0, 0));
            p.setPerson(person);
            c.getPlayers().add(p);
            PlayerContract k = new PlayerContract();
            k.setId(1000L + i);
            k.setPlayerId(p.getId());
            k.setClubId(1L);
            k.setContractType(ContractType.PROFESSIONAL);
            k.setWeeklyWage(ContractBand.ofShillings(wageShillings));
            k.setSummerWage(ContractBand.ofShillings(10));
            k.setIsActive(true);
            c.addPlayerContract(k);
        }
        return c;
    }

    /** the 1888-89 League admission (economy.json) */
    private static ClubEconomy fourPence() {
        ClubEconomy e = ClubEconomy.defaults(ContractBand.LEAGUE);
        e.setLeagueAdmissionPence(4);
        return e;
    }

    private static int professionals(Club c) {
        int n = 0;
        for (PlayerContract k : c.getPlayerContracts()) {
            if (!k.isAmateur()) {
                n++;
            }
        }
        return n;
    }

    @Test
    void menBeyondTheSquadSizeAreReservesOnExpenses() {
        ContractBand league = ContractBand.defaults().get(0);
        Club c = club(league.getSquadSize() + 6, 20000, 30);
        StartingTerms.fit(c, league, fourPence(), 11);
        assertEquals(league.getSquadSize(), professionals(c));
        for (PlayerContract k : c.getPlayerContracts()) {
            if (k.isAmateur()) {
                assertEquals(0, k.getWeeklyWage().signum());
                assertEquals(0, league.getAmateurExpenses().compareTo(k.getWeeklyExpenses()));
            } else {
                assertEquals(0, ContractBand.ofShillings(30).compareTo(k.getWeeklyWage()), "a big ground pays in full");
            }
        }
    }

    @Test
    void aSmallGroundCutsItsWagesToItsMeans() {
        ContractBand league = ContractBand.defaults().get(0);
        ClubEconomy economy = fourPence();
        Club c = club(18, 5000, 40);
        BigDecimal means = StartingTerms.weeklyMeans(5000, economy, 11);
        BigDecimal bill = StartingTerms.fit(c, league, economy, 11);
        // whole shillings round each wage, so a few shillings over at most
        assertTrue(bill.compareTo(means.add(new BigDecimal("1"))) <= 0, "bill " + bill + " means " + means);
        for (PlayerContract k : c.getPlayerContracts()) {
            assertTrue(ContractBand.shillings(k.getWeeklyWage()) >= StartingTerms.MIN_WAGE_SHILLINGS);
            assertTrue(k.getSummerWage().compareTo(k.getWeeklyWage()) < 0);
        }
    }

    /** FIX-AIDEBT2: the means are what the gate counts after GRD-02's leakage, not what was paid; worse gatemen, less */
    @Test
    void meansPlanOnTheCountedGate() {
        ClubEconomy economy = fourPence();
        Club c = club(18, 5000, 40);
        BigDecimal paid = StartingTerms.weeklyMeans(5000, economy, 11);
        BigDecimal unnamed = StartingTerms.weeklyMeans(c, 5000, economy, 11);
        double leak = com.rndmodgames.futtoboru.engine.grounds.GateLeakage.expectedShare(c, 3750);
        assertTrue(leak > 0.05 && leak < 0.25, "an open ground and middling gatemen lose some: " + leak);
        assertTrue(unnamed.compareTo(paid) < 0, "counted " + unnamed + " below paid " + paid);
        com.rndmodgames.futtoboru.data.ClubCommittee committee = new com.rndmodgames.futtoboru.data.ClubCommittee();
        c.setCommittee(committee);
        committee.setGatemenHonesty(90);
        BigDecimal honest = StartingTerms.weeklyMeans(c, 5000, economy, 11);
        committee.setGatemenHonesty(20);
        BigDecimal crooked = StartingTerms.weeklyMeans(c, 5000, economy, 11);
        assertTrue(crooked.compareTo(unnamed) < 0 && unnamed.compareTo(honest) < 0,
                "crooked " + crooked + " < unnamed " + unnamed + " < honest " + honest);
        // the wages fitted at the start of the game stay within the counted means
        Club d = club(18, 5000, 40);
        BigDecimal bill = StartingTerms.fit(d, ContractBand.defaults().get(0), economy, 11);
        assertTrue(bill.compareTo(StartingTerms.weeklyMeans(d, 5000, economy, 11).add(BigDecimal.ONE)) <= 0,
                "bill " + bill);
    }

    /** FIX-AIDEBT3: a committee plans its wages on what is left after the year's rent and the trainer's methods */
    @Test
    void meansPlanAfterTheRentAndTheTrainersMethods() {
        ClubEconomy economy = fourPence();
        Club c = club(18, 5000, 40);
        c.getStadium().setOwned(true);
        BigDecimal owner = StartingTerms.weeklyMeans(c, 5000, economy, 11);
        assertEquals(0, StartingTerms.yearlyCharges(c).signum(), "an owner without methods pays nothing first");
        c.getStadium().setOwned(false);
        c.getStadium().setAnnualRent(BigDecimal.valueOf(70));
        BigDecimal tenant = StartingTerms.weeklyMeans(c, 5000, economy, 11);
        // 60 % of the GBP 70 a year less, over the 35 playing weeks: GBP 1.20 a week
        assertEquals(1.20, owner.subtract(tenant).doubleValue(), 0.011, owner + " v " + tenant);
        assertTrue(com.rndmodgames.futtoboru.engine.training.TrainingMethods.set(c, "turkish-baths", 1888));
        int week = com.rndmodgames.futtoboru.engine.training.TrainingMethods.weekCostPence(c, 1888);
        assertTrue(week > 0, "the baths cost something");
        assertEquals(0, StartingTerms.yearlyCharges(c).compareTo(BigDecimal.valueOf(70)
                .add(BigDecimal.valueOf(week * 52L).divide(BigDecimal.valueOf(240), 4, java.math.RoundingMode.HALF_UP))));
        assertTrue(StartingTerms.weeklyMeans(c, 5000, economy, 11).compareTo(tenant) < 0, "the baths come off too");
        // the wages fitted at the start stay within those means
        Club d = club(18, 5000, 40);
        d.getStadium().setAnnualRent(BigDecimal.valueOf(70));
        BigDecimal bill = StartingTerms.fit(d, ContractBand.defaults().get(0), economy, 11);
        assertTrue(bill.compareTo(StartingTerms.weeklyMeans(d, 5000, economy, 11).add(BigDecimal.ONE)) <= 0,
                "bill " + bill);
    }

    @Test
    void aClubOutsideTheLeagueKeepsItsWages() {
        ContractBand other = ContractBand.defaults().get(1);
        Club c = club(12, 1000, 20);
        StartingTerms.fit(c, other, ClubEconomy.defaults(ContractBand.OTHER), 0);
        for (PlayerContract k : c.getPlayerContracts()) {
            assertEquals(0, ContractBand.ofShillings(20).compareTo(k.getWeeklyWage()));
        }
    }

    @Test
    void stokeStartsWithAWageBillItsGroundCanCarry() {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1888L));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club stoke = db.getClubByDataId("stoke");
        ContractBand band = ContractBand.forClub(db.getContractBands(1888), "stoke", true);
        assertEquals(32, stoke.getPlayers().size(), "the sourced squad stays whole");
        assertTrue(professionals(stoke) <= band.getSquadSize(), professionals(stoke) + " professionals");
        BigDecimal means = StartingTerms.weeklyMeans(stoke.getStadium().getCapacity(),
                ClubEconomy.forStanding(db.getEconomies(1888), ContractBand.LEAGUE), 11);
        BigDecimal bill = ContractTerms.wageBill(stoke, false);
        // was GBP 34.45 a week (32 paid men): 35 weeks of it took more than twice the club's gates
        assertTrue(bill.compareTo(means.add(new BigDecimal("2"))) <= 0, "Stoke's bill " + bill + ", means " + means);
    }

    /** FIX-DEBT: a club outside the League (no ground means) is held to what its books carry; none without books */
    @Test
    void engagingMeansAreTheBooksWhenTheGroundSetsNone() {
        Club c = club(12, 3000, 10);
        java.time.LocalDate may = com.rndmodgames.futtoboru.engine.finances.ClubBooksTests.MAY_DAY;
        assertEquals(null, StartingTerms.engagingMeans(null, c, 1889, may));
        com.rndmodgames.futtoboru.engine.finances.ClubBooksTests.booked(c, 0, -60, 6, 0);
        c.setClubBalance(new BigDecimal("-60"));
        BigDecimal books = com.rndmodgames.futtoboru.engine.finances.ClubBooks.means(c, may);
        assertEquals(0, books.compareTo(StartingTerms.engagingMeans(null, c, 1889, may)));
        assertTrue(books.compareTo(new BigDecimal("6")) < 0, "a loss and a debt: less than last year's 6: " + books);
    }
    /** FIX-LINDEBT: a club outside the leagues plans on the gates it took; with none yet, on the ground's capacity rule */
    @Test
    void aClubOutsideTheLeaguesPlansOnItsOwnGates() {
        ClubEconomy economy = fourPence();
        java.time.LocalDate day = java.time.LocalDate.of(1890, 11, 3);
        Club c = club(0, 2000, 40);
        assertEquals(0, StartingTerms.weeklyMeans(c, 2000, economy, StartingTerms.OPEN_HOME_GAMES)
                .compareTo(StartingTerms.openMeansOf(c, economy, day)), "no gates yet: the capacity rule");
        for (int i = 0; i < 5; i++) { // five poor home gates in the last year
            com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
            m.setHomeClubId(c.getId());
            m.setIsPlayed(true);
            m.setMatchDateTime(day.minusDays(10L * (i + 1)).atStartOfDay());
            m.setMatchRevenue(new BigDecimal("1.50"));
            c.getPlayedMatches().add(m);
        }
        BigDecimal real = StartingTerms.openMeansOf(c, economy, day);
        assertTrue(real.compareTo(StartingTerms.openMeansOf(club(0, 2000, 40), economy, day)) < 0,
                "poor real gates plan less than the 75% capacity rule: " + real);
        assertEquals(0, StartingTerms.meansOf(new BigDecimal("1.5"), 5, economy, StartingTerms.yearlyCharges(c))
                .compareTo(real), "the means are the year's real gates");
    }
}
