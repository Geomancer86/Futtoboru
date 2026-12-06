package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * RULE-WAGE (D61): the League's maximum wage read by date ({@code league.maxWagePerWeek}: none before 1901-02, £4,
 * then £5 / £9 / £8), cut into a League club's band, the retained-list terms, the rollover's renewals (every club),
 * signing offers and raises; nothing moves before 1901 (the same band object, no cap anywhere).
 */
class WageCapTests extends BaseTest {

    private static final BigDecimal FOUR = ContractBand.ofShillings(80);

    private EngineTestWorld world;
    private Club mine;
    private Club other;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        other = new Club("Southern side"); // in no league: no cap binds it
        other.setId(world.game.getIdAllocator().nextId());
        world.game.getAllClubs().add(other);
        FollowAdviceTests.squad(world, mine, 12);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    @Test
    void theCapIsReadByDateFromTheEraEvents() {
        for (int season = 1888; season <= 1900; season++) {
            assertNull(WageCap.forSeason(season), season + ": no maximum wage before 1901-02");
        }
        assertEquals(0, FOUR.compareTo(WageCap.forSeason(1901)), "1901-02: £4");
        assertEquals(0, FOUR.compareTo(WageCap.forSeason(1909)));
        assertEquals(0, ContractBand.ofShillings(100).compareTo(WageCap.forSeason(1910)), "1910-11: £5");
        assertEquals(0, ContractBand.ofShillings(180).compareTo(WageCap.forSeason(1920)), "1920-21: £9");
        assertEquals(0, ContractBand.ofShillings(160).compareTo(WageCap.forSeason(1922)), "1922-23: £8");
    }

    @Test
    void theCapsFrom1922To1960AreUnchangedAndAbolitionIn1961LeavesNoCap() {
        // TRF-01: £8 through the inter-war years; the post-war steps (placeholder) end at £20; 0 from 1961 = no cap
        for (int season = 1922; season <= 1945; season++) {
            assertEquals(0, ContractBand.ofShillings(160).compareTo(WageCap.forSeason(season)), season + ": £8");
        }
        for (int season = 1946; season <= 1960; season++) {
            assertTrue(WageCap.forSeason(season) != null, season + ": still capped");
        }
        assertEquals(0, ContractBand.ofShillings(400).compareTo(WageCap.forSeason(1960)), "1960-61: £20");
        for (int season = 1961; season <= 1966; season++) {
            assertNull(WageCap.forSeason(season), season + ": the maximum wage is abolished");
        }
        assertNull(WageCap.forClub(world.game, mine, 1965), "a 1965 League club has no wage cap");
        assertNull(WageCap.forStanding(ContractBand.LEAGUE, 1965));
        ContractBand rich = ContractBand.defaults().get(0).cappedAt(ContractBand.ofShillings(5000));
        rich.setSeasonWageMax(ContractBand.ofShillings(2000));
        assertSame(rich, WageCap.capped(rich, WageCap.forStanding(ContractBand.LEAGUE, 1965)), "a £100 band stands");
    }

    @Test
    void onlyLeagueClubsAreBound() {
        assertEquals(0, FOUR.compareTo(WageCap.forClub(world.game, mine, 1901)));
        assertNull(WageCap.forClub(world.game, other, 1901), "a club outside the League pays what it likes");
        assertNull(WageCap.forClub(world.game, mine, 1900));
    }

    @Test
    void nothingMovesBefore1901TheBandIsTheSameObject() {
        // the 1888-92 seeded results stay: before 1901 every band, asking wage and offer is untouched
        for (int season = 1888; season <= 1900; season++) {
            ContractBand data = ContractBand.forStanding(DatabaseLoader.getInstance().getContractBands(season),
                    mine.getDataId(), ContractBand.LEAGUE);
            assertSame(data, WageCap.capped(data, WageCap.forStanding(ContractBand.LEAGUE, season)),
                    season + ": the very same band");
            assertEquals(0, data.getSeasonWageMax().compareTo(
                    ContractManager.bandOf(world.game, mine, season).getSeasonWageMax()), season + ": same top wage");
            assertNull(WageCap.forClub(world.game, mine, season));
            assertNull(Signings.wageCap(world.game, mine, LocalDate.of(season, 10, 1)));
        }
        PlayerContract c = contractAt(ContractBand.ofShillings(150));
        ContractManager.capOffer(c, WageCap.forClub(world.game, mine, 1899));
        assertEquals(0, ContractBand.ofShillings(150).compareTo(c.getOfferedWage()), "no cap, no cut");
    }

    @Test
    void aBandAboveTheCapIsCutAndOneBelowIsLeftAlone() {
        ContractBand rich = ContractBand.defaults().get(0).cappedAt(ContractBand.ofShillings(500)); // a copy
        rich.setSeasonWageMin(ContractBand.ofShillings(60));
        rich.setSeasonWageMax(ContractBand.ofShillings(140));
        ContractBand capped = WageCap.capped(rich, FOUR);
        assertNotEquals(rich, capped);
        assertEquals(0, FOUR.compareTo(capped.getSeasonWageMax()));
        assertEquals(0, ContractBand.ofShillings(60).compareTo(capped.getSeasonWageMin()));
        assertEquals(0, ContractBand.ofShillings(140).compareTo(rich.getSeasonWageMax()), "the data band is untouched");
        ContractBand poor = ContractBand.defaults().get(0); // 50s top
        assertSame(poor, WageCap.capped(poor, FOUR));
    }

    @Test
    void theRetainedListOfferStopsAtTheCap() {
        world.game.setContractsSeason(1900);
        world.game.setGameDate(LocalDateTime.of(1901, 4, 20, 12, 0));
        for (PlayerContract c : mine.getPlayerContracts()) {
            c.setSeason(1900);
            c.setEndDate(ContractCalendar.seasonEnd(1900));
        }
        PlayerContract c = mine.getPlayerContracts().get(0);
        c.setWeeklyWage(ContractBand.ofShillings(100)); // £5 a week, paid before the rule
        ContractManager contracts = world.engine.getContractManager();
        contracts.retain(c);
        assertEquals(0, FOUR.compareTo(c.getOfferedWage()), "his terms for 1901-02 are cut to £4");
        contracts.changeOfferedWage(mine, c, 5);
        assertEquals(0, FOUR.compareTo(c.getOfferedWage()), "a raise past the maximum is refused");
        contracts.changeOfferedWage(mine, c, -10);
        assertEquals(0, ContractBand.ofShillings(70).compareTo(c.getOfferedWage()), "below it is free");
        assertEquals(0, ContractBand.ofShillings(100).compareTo(c.getWeeklyWage()),
                "the man keeps his present wage to the end of his engagement");
    }

    @Test
    void theRolloverCutsEveryClubsRenewalToTheCap() {
        // the AI's choice (its committee's offer) goes through the same renewal as the player's
        ContractManager contracts = world.engine.getContractManager();
        ContractBand league = ContractBand.defaults().get(0);
        PlayerContract old = contractAt(ContractBand.ofShillings(130));
        old.setOfferedSummerWage(ContractBand.ofShillings(90));
        PlayerContract renewed = contracts.renew(old, league, 1901, LocalDateTime.of(1901, 5, 1, 0, 0));
        assertEquals(0, FOUR.compareTo(renewed.getWeeklyWage()));
        assertTrue(renewed.getSummerWage().compareTo(FOUR) <= 0);
        PlayerContract before = contracts.renew(old, league, 1900, LocalDateTime.of(1900, 5, 1, 0, 0));
        assertEquals(0, ContractBand.ofShillings(130).compareTo(before.getWeeklyWage()), "1900-01: no cap");
        ContractBand otherBand = ContractBand.defaults().get(1);
        PlayerContract south = contracts.renew(old, otherBand, 1901, LocalDateTime.of(1901, 5, 1, 0, 0));
        assertEquals(0, ContractBand.ofShillings(130).compareTo(south.getWeeklyWage()), "outside the League: no cap");
    }

    @Test
    void aRaisePastTheCapIsRefusedWithTheRuleForEveryClub() {
        Player man = mine.getPlayers().get(0);
        PlayerContract c = mine.getContractForPlayer(man.getId());
        c.setContractType(com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
        c.setWeeklyWage(FOUR);
        LocalDate oct1902 = LocalDate.of(1902, 10, 1);
        world.game.setGameDate(oct1902.atStartOfDay());
        assertEquals(BetterTerms.OVER_CAP, BetterTerms.whyNot(world.game, mine, man, oct1902));
        assertEquals(BetterTerms.OVER_CAP, BetterTerms.raise(world.game, mine, man, oct1902.atStartOfDay()));
        assertEquals(0, FOUR.compareTo(c.getWeeklyWage()), "nothing changed");
        LocalDate oct1895 = LocalDate.of(1895, 10, 1);
        assertNull(BetterTerms.whyNot(world.game, mine, man, oct1895), "before 1901 he may be raised");
    }

    private PlayerContract contractAt(BigDecimal offered) {
        PlayerContract c = new PlayerContract();
        c.setContractType(com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
        c.setWeeklyWage(offered);
        c.setOfferedWage(offered);
        c.setSummerWage(BigDecimal.ZERO);
        return c;
    }
}
