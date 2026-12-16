package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;

/**
 * TRF-05 (D73, TRANSFERS_ABROAD 5.2): after the Eastham judgment ({@code RETAIN_1963} from 4 July 1963) a retained
 * man is offered terms no worse than his present ones, a man neither retained nor listed is free, and a listed man
 * stays on his terms, may appeal, and a seeded tribunal fixes his fee. Every club alike (D31); before 1963 nothing
 * changes.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class EasthamTests extends BaseTest {

    private EngineTestWorld world;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1963L);
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        ai = world.club(1);
        FollowAdviceTests.squad(world, mine, 24);
        FollowAdviceTests.squad(world, ai, 24);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    // ------------------------------------------------------------------------------------------------- the rule

    @Test
    void theMarketRowCarriesTheRuleFromTheJudgmentDay() {
        assertEquals("RETAIN_1893", TransferMarkets.defaultMarket(LocalDate.of(1963, 7, 3)).system());
        assertEquals(Eastham.SYSTEM, TransferMarkets.defaultMarket(LocalDate.of(1963, 7, 4)).system());
        assertTrue(TransferMarkets.defaultMarket(LocalDate.of(1963, 7, 4)).holdingSystem());
        assertFalse(Eastham.system(mine, LocalDate.of(1888, 9, 1)));
    }

    @Test
    void theNoWorseCheckComparesWageAndSummerPay() {
        PlayerContract c = new PlayerContract();
        c.setWeeklyWage(new BigDecimal("20.00"));
        c.setSummerWage(new BigDecimal("15.00"));
        assertTrue(Eastham.noWorse(c), "no offer yet: his present terms");
        c.setOfferedWage(new BigDecimal("25.00"));
        c.setOfferedSummerWage(new BigDecimal("15.00"));
        assertTrue(Eastham.noWorse(c));
        c.setOfferedWage(new BigDecimal("19.00"));
        assertFalse(Eastham.noWorse(c), "a lower wage is worse");
        c.setOfferedWage(new BigDecimal("30.00"));
        c.setOfferedSummerWage(BigDecimal.ZERO);
        assertFalse(Eastham.noWorse(c), "no summer pay is worse, whatever the wage");

        assertTrue(Eastham.floor(c));
        assertEquals(new BigDecimal("30.00"), c.getOfferedWage(), "a better wage stays");
        assertEquals(new BigDecimal("15.00"), c.getOfferedSummerWage(), "the summer pay is lifted");
        assertTrue(Eastham.noWorse(c));
        assertFalse(Eastham.floor(c), "nothing more to lift");
    }

    @Test
    void theTribunalFeeIsSeededAndInsideItsBand() {
        PlayerContract c = new PlayerContract();
        c.setPlayerId(77L);
        c.setListedFeePence(1000 * 240);
        c.setAppealHearing(LocalDateTime.of(1964, 5, 20, 12, 0));
        int fee = Eastham.tribunalFeePence(c, RandomSource.seeded(5L));
        assertEquals(fee, Eastham.tribunalFeePence(c, RandomSource.seeded(5L)), "the same seed, the same fee");
        assertEquals(0, fee % 240, "whole pounds");
        assertTrue(fee >= Eastham.TRIBUNAL_MIN * 1000 * 240 - 240 && fee <= Eastham.TRIBUNAL_MAX * 1000 * 240 + 240,
                "fee " + fee);
        boolean differs = false;
        for (long seed = 1; seed < 20 && !differs; seed++) {
            differs = Eastham.tribunalFeePence(c, RandomSource.seeded(seed)) != fee;
        }
        assertTrue(differs, "the draw moves the fee");
    }

    // ---------------------------------------------------------------------------------------- 1962 against 1964

    @Test
    void before1963TheOldRuleStandsAndAfterItTheNewOne() {
        toSeason(mine, 1962);
        toSeason(ai, 1962);
        assertFalse(Eastham.atRollover(world.game, mine, 1962), "1 May 1963: before the judgment");
        assertTrue(Eastham.atRollover(world.game, mine, 1964), "1 May 1965: after it");

        world.game.setContractsSeason(1962);
        world.game.setGameDate(LocalDateTime.of(1963, 4, 20, 12, 0));
        ContractManager m = world.engine.getContractManager();
        assertFalse(m.eastham(mine));
        PlayerContract c = professional(m.endingContracts(mine));
        assertFalse(m.list(mine, c), "no transfer list before Eastham");
        assertFalse(c.isTransferListed());
        assertFalse(RetainedTerms.actions(c, 0, m.eastham(mine)).contains(RetainedTerms.Action.LIST));
        m.retain(c);
        m.changeOfferedWage(mine, c, -5);
        assertTrue(c.getOfferedWage().compareTo(c.getWeeklyWage()) < 0, "1962: worse terms may be offered");

        Map<Long, BigDecimal> aiWages = wages(ai);
        LocalDateTime may = LocalDateTime.of(1963, 5, 1, 4, 0);
        world.game.setGameDate(may);
        m.afterDay(may);
        assertEquals(Integer.valueOf(1963), world.game.getContractsSeason());
        for (PlayerContract k : ai.getPlayerContracts()) {
            assertFalse(k.isOpenToOffers() && k.getListedFeePence() != null, "no AI club lists a man before Eastham");
        }
        assertTrue(aiWages.size() > 0);

        // 1964-65: the list of April 1965 is settled under the new rule
        toSeason(mine, 1964);
        toSeason(ai, 1964);
        world.game.setContractsSeason(1964);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        assertTrue(m.eastham(mine));
        PlayerContract d = professional(m.endingContracts(mine));
        m.retain(d);
        m.changeOfferedWage(mine, d, -5);
        assertTrue(Eastham.noWorse(d), "1964: never below his present terms");
        assertEquals(0, d.getOfferedWage().compareTo(d.getWeeklyWage()));
        assertFalse(RetainedTerms.actions(d, 0, true).contains(RetainedTerms.Action.LIST),
                "a drafted man is not offered the list (withdraw first)");
        m.withdraw(d);
        assertTrue(RetainedTerms.actions(d, 0, m.eastham(mine)).contains(RetainedTerms.Action.LIST));
    }

    @Test
    void after1963ARetainedManIsNoWorseOffAndTheUnlistedGoFreeForEveryClub() {
        toSeason(mine, 1964);
        toSeason(ai, 1964);
        world.game.setContractsSeason(1964);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        ContractManager m = world.engine.getContractManager();
        List<PlayerContract> ending = m.endingContracts(mine);
        List<PlayerContract> pros = new ArrayList<>();
        for (PlayerContract c : ending) {
            if (!c.isAmateur()) {
                pros.add(c);
            }
        }
        PlayerContract freed = pros.get(0);
        PlayerContract listed = pros.get(1);
        long freedMan = freed.getPlayerId();
        long listedMan = listed.getPlayerId();
        BigDecimal listedWage = listed.getWeeklyWage();
        m.release(freed);
        assertTrue(m.list(mine, listed));
        assertEquals(RetainedTerms.RowState.LISTED, RetainedTerms.stateOf(listed));
        assertNotNull(listed.getListedFeePence());
        assertEquals(Eastham.askingFeePence(mine, listed, LocalDate.of(1965, 4, 20)), listed.getListedFeePence());
        m.sendTerms(mine);
        assertNull(listed.getOfferSentDate(), "nothing is sent to a listed man");
        for (PlayerContract c : pros.subList(2, pros.size())) {
            m.release(c); // the rest go too: the AI side below is what is checked for terms
        }
        Map<Long, BigDecimal> aiWages = wages(ai);

        LocalDateTime may = LocalDateTime.of(1965, 5, 1, 4, 0);
        world.game.setGameDate(may);
        m.afterDay(may);

        assertNull(mine.getContractForPlayer(freedMan), "neither retained nor listed: he left");
        assertTrue(world.game.getFreeAgents().stream().anyMatch(p -> p.getId() != null && p.getId() == freedMan),
                "and he is free");
        PlayerContract held = mine.getContractForPlayer(listedMan);
        assertNotNull(held, "the listed man is held");
        assertEquals(Integer.valueOf(1965), held.getSeason());
        assertEquals(0, held.getWeeklyWage().compareTo(listedWage), "on his present wage");
        assertTrue(held.isOpenToOffers(), "open to offers");
        assertNotNull(held.getListedFeePence());

        int aiRenewed = 0;
        int aiListed = 0;
        for (PlayerContract k : ai.getPlayerContracts()) {
            BigDecimal before = aiWages.get(k.getPlayerId());
            if (before == null || k.getSeason() == null || k.getSeason() != 1965 || k.isAmateur()) {
                continue;
            }
            aiRenewed++;
            assertTrue(k.getWeeklyWage().compareTo(before) >= 0, "AI terms no worse for " + k.getPlayerId());
            if (k.getListedFeePence() != null) {
                aiListed++;
                assertTrue(k.isOpenToOffers());
            }
        }
        assertTrue(aiRenewed > 0, "the AI club kept men");
        // an AI club lists the young men it lets go (the squad's ages decide whether any; checked by the rule)
        for (PlayerContract k : ai.getPlayerContracts()) {
            if (k.getListedFeePence() != null) {
                Player p = ContractManager.playerOf(ai, k);
                assertTrue(ContractTerms.age(p, LocalDate.of(1965, 5, 1)) <= Eastham.AI_LIST_UNDER_AGE);
            }
        }

    }

    @Test
    void anAppealIsHeardOnItsDayAndTheTribunalFixesTheFee() {
        toSeason(mine, 1964);
        world.game.setContractsSeason(1964);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        ContractManager m = world.engine.getContractManager();
        // list professionals until one appeals (the draw is seeded per man)
        List<Long> listedMen = new ArrayList<>();
        for (PlayerContract c : m.endingContracts(mine)) {
            if (!c.isAmateur() && m.list(mine, c)) {
                listedMen.add(c.getPlayerId());
            }
        }
        assertTrue(listedMen.size() > 4);
        LocalDateTime may = LocalDateTime.of(1965, 5, 1, 4, 0);
        world.game.setGameDate(may);
        m.afterDay(may);

        PlayerContract appealing = null;
        for (Long man : listedMen) {
            PlayerContract k = mine.getContractForPlayer(man);
            if (k != null && k.getAppealHearing() != null) {
                appealing = k;
                break;
            }
        }
        assertNotNull(appealing, "with this many listed men one appeals");
        LocalDate hearing = appealing.getAppealHearing().toLocalDate();
        assertFalse(hearing.isBefore(LocalDate.of(1965, 5, 1).plusDays(Eastham.HEARING_MIN_DAYS)));
        assertFalse(hearing.isAfter(LocalDate.of(1965, 5, 1)
                .plusDays(Eastham.HEARING_MIN_DAYS + Eastham.HEARING_SPAN_DAYS)));

        m.afterDay(hearing.minusDays(1).atTime(4, 0));
        assertNull(appealing.getTribunalFeePence(), "not before its day");
        int expected = Eastham.tribunalFeePence(appealing,
                com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application));
        m.afterDay(hearing.atTime(4, 0));
        assertEquals(Integer.valueOf(expected), appealing.getTribunalFeePence(), "the seeded tribunal fee");
        assertTrue(world.game.getAllMessages().stream()
                .anyMatch(msg -> ContractManager.MESSAGE_TRIBUNAL.equals(msg.getMessageType())),
                "the club gets the letter");
    }

    // ---------------------------------------------------------------------------------------------------- helpers

    private static PlayerContract professional(List<PlayerContract> list) {
        for (PlayerContract c : list) {
            if (!c.isAmateur()) {
                return c;
            }
        }
        throw new IllegalStateException("no professional");
    }

    private static Map<Long, BigDecimal> wages(Club club) {
        Map<Long, BigDecimal> out = new HashMap<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (!c.isAmateur()) {
                out.put(c.getPlayerId(), c.getWeeklyWage());
            }
        }
        return out;
    }

    /** The squad moved to {@code season}: engagements of that season, men aged 20 to 32, paid at least £20 a week */
    private void toSeason(Club club, int season) {
        List<Player> men = new ArrayList<>(club.getPlayers());
        for (int i = 0; i < men.size(); i++) {
            men.get(i).getPerson().setBirthDate(LocalDateTime.of(season - 20 - i % 13, 1 + i % 12, 1, 0, 0));
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            c.setSeason(season);
            c.setLastSeason(null);
            c.setTermSeasons(null);
            c.setStartDate(LocalDateTime.of(season, 5, 1, 4, 0));
            c.setEndDate(ContractCalendar.seasonEnd(club, season));
            c.clearRetainedList();
            if (!c.isAmateur()) {
                c.setWeeklyWage(ContractBand.ofShillings(400 + (int) (c.getPlayerId() % 7) * 20));
            }
        }
    }
}
