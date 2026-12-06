package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TRF-04 (D73): multi-season engagements. The rule by year ({@code league.contractMaxYears}: 1 before 1946, then 3,
 * placeholder), the term on an offer and its expiry, the rollover keeping the men whose engagement runs on without a
 * retain or release decision (the player's club and an AI club alike), the AI's own terms, the save round trip (an
 * older save has one-season terms) and a career before 1946 untouched.
 */
class MultiSeasonEngagementTests extends BaseTest {

    private static final int SEASON = 1950;

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        ai = world.club(1);
        FollowAdviceTests.squad(world, mine, 14);
        FollowAdviceTests.squad(world, ai, 14);
        for (Club club : new Club[] { mine, ai }) {
            for (Player p : club.getPlayers()) {
                p.getPerson().setBirthDate(LocalDateTime.of(1926, 1, 1, 0, 0)); // 24 in 1950: nobody retires
            }
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    private void inSeason(int season) {
        world.game.setContractsSeason(season);
        world.game.setGameDate(LocalDateTime.of(season + 1, 4, 20, 12, 0));
        for (Club club : new Club[] { mine, ai }) {
            for (PlayerContract c : club.getPlayerContracts()) {
                c.setSeason(season);
                c.setLastSeason(null);
                c.setEndDate(ContractCalendar.seasonEnd(season));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the rule

    @Test
    void theRuleIsOneSeasonBefore1946AndUpToThreeAfter() {
        for (int season = 1888; season <= 1945; season++) {
            assertEquals(1, ContractYears.maxYears(season), season + ": one-season engagements");
        }
        for (int season = 1946; season <= 1966; season++) {
            assertEquals(3, ContractYears.maxYears(season), season + ": one to three seasons");
        }
        assertEquals(1, ContractYears.clamp(3, 1930), "a term asked for in 1930 is cut to a season");
        assertEquals(3, ContractYears.clamp(9, 1950));
        assertEquals(1, ContractYears.clamp(0, 1950), "never below a season");
        assertNull(ContractYears.lastSeason(1930, 3));
        assertNull(ContractYears.lastSeason(1950, 1));
        assertEquals(Integer.valueOf(1952), ContractYears.lastSeason(1950, 3));
    }

    // ------------------------------------------------------------------------------------- the offer and its expiry

    @Test
    void theSecretaryOffersOneToThreeYearsWhereTheRuleAllows() {
        inSeason(SEASON);
        PlayerContract c = first(mine);
        contracts.retain(c);
        assertEquals(1, c.getOfferedYears(), "a plain offer is one season");
        contracts.changeOfferedYears(mine, c, 1);
        assertEquals(2, c.getOfferedYears());
        contracts.changeOfferedYears(mine, c, 1);
        contracts.changeOfferedYears(mine, c, 1);
        assertEquals(3, c.getOfferedYears(), "never past the rule's three");
        contracts.changeOfferedYears(mine, c, -5);
        assertEquals(1, c.getOfferedYears(), "never below a season");
        assertTrue(ContractManager.offeredTerms(c).indexOf(',') < 0 || c.getOfferedYears() == 1);
    }

    @Test
    void beforeTheRuleTheOfferStaysOneSeason() {
        inSeason(1930);
        PlayerContract c = first(mine);
        contracts.retain(c);
        contracts.changeOfferedYears(mine, c, 2);
        assertEquals(1, c.getOfferedYears(), "1931-32: one season at most");
    }

    @Test
    void anAcceptedLongTermRunsToItsLastSeasonAndLeavesTheListUntilThen() {
        inSeason(SEASON);
        PlayerContract old = first(mine);
        ContractBand band = ContractBand.defaults().get(0);
        PlayerContract renewed = contracts.renew(old, band, SEASON + 1, LocalDateTime.of(SEASON + 1, 5, 1, 0, 0),
                ContractCalendar.seasonEnd(SEASON + 1), 3);
        assertEquals(Integer.valueOf(SEASON + 3), renewed.getLastSeason());
        assertEquals(SEASON + 3, renewed.expirySeason());
        assertTrue(renewed.runsOn());
        assertEquals(3, ContractYears.yearsLeft(renewed, SEASON + 1));
        assertEquals(1, ContractYears.yearsLeft(renewed, SEASON + 3), "the last year");
        mine.getPlayerContracts().set(mine.getPlayerContracts().indexOf(old), renewed);
        inSeasonKeep(SEASON + 1);
        assertFalse(contracts.endingContracts(mine).contains(renewed), "no retain or release decision this year");
        assertFalse(ContractManager.endingOf(mine, SEASON + 1).contains(renewed));
        renewed.setSeason(SEASON + 3);
        assertTrue(ContractManager.endingOf(mine, SEASON + 3).contains(renewed), "his last year: back on the list");
    }

    private void inSeasonKeep(int season) {
        world.game.setContractsSeason(season);
    }

    @Test
    void aTermOfOneSeasonSavesNothingExtra() {
        PlayerContract c = new PlayerContract();
        c.setSeason(1950);
        c.setOfferedYears(1);
        assertNull(c.getLastSeason());
        assertEquals(1950, c.expirySeason());
        assertFalse(c.runsOn());
        Offer o = new Offer();
        o.setYears(1);
        assertEquals(1, o.getYears());
        o.setYears(3);
        assertEquals(3, o.getYears());
    }

    @Test
    void aLongerTermWeighsForTheManAndIsNeverACause() {
        PlayerContract c = new PlayerContract();
        c.setOfferedYears(3);
        ContractTerms.Odds base = new ContractTerms.Odds(0.5, java.util.Map.of(), null);
        ContractTerms.Odds with = ContractTerms.withYears(base, c);
        assertEquals(0.5 + 2 * ContractYears.ACCEPT_PER_YEAR, with.chance(), 1e-9);
        assertEquals(ContractTerms.REFUSED_ELSEWHERE, with.cause(), "the term is no one's complaint");
        c.setOfferedYears(1);
        assertTrue(base == ContractTerms.withYears(base, c), "a season changes nothing");
    }

    @Test
    void letGoMidSeasonCostsTheSeasonsLeft() {
        inSeason(SEASON);
        PlayerContract c = first(mine);
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(ContractBand.ofShillings(40));
        c.setSummerWage(BigDecimal.ZERO);
        LocalDate day = LocalDate.of(SEASON, 11, 10);
        int oneSeason = MidSeasonRelease.payUpPence(c, day);
        c.setLastSeason(SEASON + 2);
        int threeSeasons = MidSeasonRelease.payUpPence(c, day);
        assertEquals(oneSeason + 2 * 40 * ContractCalendar.SEASON_WEEKS * 12, threeSeasons,
                "two more seasons of the wage are owed");
    }

    // ------------------------------------------------------------------------------------------------ rollover

    @Test
    void theRolloverKeepsTheMenWhoseEngagementRunsOnWithoutADecision() {
        inSeason(SEASON);
        List<PlayerContract> runners = firstThree(mine);
        for (PlayerContract c : runners) {
            c.setLastSeason(SEASON + 2);
            c.setWeeklyWage(ContractBand.ofShillings(77)); // above any cap: he keeps what he signed
        }
        List<Long> ids = runners.stream().map(PlayerContract::getPlayerId).toList();
        assertFalse(contracts.endingContracts(mine).containsAll(runners), "they are not on the retained list");
        int onList = contracts.endingContracts(mine).size();
        assertEquals(mine.getPlayerContracts().size() - 3, onList);
        contracts.rollover(SEASON, LocalDateTime.of(SEASON + 1, 5, 1, 4, 0));
        for (Long id : ids) {
            PlayerContract kept = mine.getContractForPlayer(id);
            assertTrue(kept != null, "still on the books: " + id);
            assertEquals(Integer.valueOf(SEASON + 1), kept.getSeason(), "the engagement moves into the new season");
            assertEquals(Integer.valueOf(SEASON + 2), kept.getLastSeason(), "his last season is kept");
            assertEquals(0, ContractBand.ofShillings(77).compareTo(kept.getWeeklyWage()), "his wage is as signed");
            assertNull(kept.getRetain(), "no retain mark");
            assertTrue(kept.runsOn());
        }
    }

    @Test
    void anAiClubKeepsItsUnexpiredMenToo() {
        inSeason(SEASON);
        List<PlayerContract> runners = firstThree(ai);
        for (PlayerContract c : runners) {
            c.setLastSeason(SEASON + 1);
        }
        List<Long> ids = runners.stream().map(PlayerContract::getPlayerId).toList();
        contracts.rollover(SEASON, LocalDateTime.of(SEASON + 1, 5, 1, 4, 0));
        for (Long id : ids) {
            PlayerContract kept = ai.getContractForPlayer(id);
            assertTrue(kept != null, "an AI club keeps him: " + id);
            assertEquals(Integer.valueOf(SEASON + 1), kept.getSeason());
            assertFalse(kept.runsOn(), "his last season: he is on its list next April");
        }
    }

    @Test
    void anAiClubRenewsItsYoungMenForThreeSeasonsAndItsOldMenForOne() {
        inSeason(SEASON);
        for (Club club : new Club[] { ai }) {
            for (Player p : club.getPlayers()) {
                p.getPerson().setBirthDate(LocalDateTime.of(1930, 1, 1, 0, 0)); // 21 in 1951
            }
        }
        Player old = ai.getPlayers().get(0);
        old.getPerson().setBirthDate(LocalDateTime.of(1912, 1, 1, 0, 0)); // 39
        Long oldId = old.getId();
        contracts.rollover(SEASON, LocalDateTime.of(SEASON + 1, 5, 1, 4, 0));
        int threes = 0;
        for (PlayerContract c : ai.getPlayerContracts()) {
            if (oldId.equals(c.getPlayerId())) {
                assertNull(c.getLastSeason(), "a man of 39 is engaged for one season");
            } else if (c.getLastSeason() != null) {
                assertEquals(Integer.valueOf(SEASON + 3), c.getLastSeason(), "a young man: three seasons from 1951-52");
                threes++;
            }
        }
        assertTrue(threes > 0, "the AI club gives young men longer terms");
    }

    @Test
    void theAiTermIsTheRuleOfAgeAndNeedsNoDraw() {
        Player p = ai.getPlayers().get(0);
        p.getPerson().setBirthDate(LocalDateTime.of(1930, 1, 1, 0, 0));
        assertEquals(3, ContractYears.aiYears(p, LocalDate.of(1951, 5, 1), 1951));
        p.getPerson().setBirthDate(LocalDateTime.of(1921, 1, 1, 0, 0));
        assertEquals(2, ContractYears.aiYears(p, LocalDate.of(1951, 5, 1), 1951));
        p.getPerson().setBirthDate(LocalDateTime.of(1908, 1, 1, 0, 0));
        assertEquals(1, ContractYears.aiYears(p, LocalDate.of(1951, 5, 1), 1951));
        p.getPerson().setBirthDate(LocalDateTime.of(1930, 1, 1, 0, 0));
        assertEquals(1, ContractYears.aiYears(p, LocalDate.of(1930, 5, 1), 1930), "1930: one season whatever his age");
    }

    @Test
    void aSigningOfferCarriesItsTermAndTheEngagementItsLastSeason() {
        Offer o = new Offer(mine.getId(), 1L, Offer.PROFESSIONAL);
        Signings.stepYears(o, 1, 1950);
        Signings.stepYears(o, 1, 1950);
        Signings.stepYears(o, 1, 1950);
        assertEquals(3, o.getYears());
        Offer early = new Offer(mine.getId(), 1L, Offer.PROFESSIONAL);
        Signings.stepYears(early, 2, 1900);
        assertEquals(1, early.getYears(), "no longer terms in 1900");
        Offer amateur = new Offer(mine.getId(), 1L, Offer.AMATEUR);
        Signings.stepYears(amateur, 2, 1950);
        assertEquals(1, amateur.getYears(), "an amateur has no term");
        assertTrue(Signings.terms(o).contains("3"), Signings.terms(o));
    }

    // ------------------------------------------------------------------------------------------------ saves

    @Test
    void theSaveRoundTripKeepsTheTermAndAnOlderSaveHasOneSeason() {
        inSeason(SEASON);
        PlayerContract c = first(mine);
        c.setLastSeason(SEASON + 2);
        c.setOfferedYears(2);
        PlayerContract plain = mine.getPlayerContracts().get(1);
        Long cId = c.getId();
        Long plainId = plain.getId();
        String text = SaveCodec.encode(world.game, "trf04", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), "loads: " + back);
        SaveGame loaded = back.getGame();
        PlayerContract a = find(loaded, cId);
        assertEquals(Integer.valueOf(SEASON + 2), a.getLastSeason());
        assertEquals(2, a.getOfferedYears());
        assertTrue(a.runsOn());
        PlayerContract b = find(loaded, plainId);
        assertNull(b.getLastSeason(), "a one-season term saves no field");
        assertEquals(1, b.getOfferedYears(), "an older save: one-year terms");
        assertEquals(b.getSeason().intValue(), b.expirySeason());
        assertFalse(b.runsOn());
        // the encoded text of a one-season career carries neither field (bit-identical saves before 1946)
        assertFalse(text.indexOf("\"lastSeason\":null") >= 0);
    }

    @Test
    void aCareerBefore1946SavesAndRollsOverWithoutAnyTermField() {
        world.game.setContractsSeason(1888);
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        contracts.rollover(1888, LocalDateTime.of(1889, 5, 1, 4, 0));
        for (Club club : new Club[] { mine, ai }) {
            for (PlayerContract c : club.getPlayerContracts()) {
                assertNull(c.getLastSeason(), "a one-season engagement in 1889-90");
                assertEquals(1, c.getOfferedYears());
                assertFalse(c.runsOn());
            }
        }
        String text = SaveCodec.encode(world.game, "pre1946", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertFalse(text.contains("lastSeason"), "no new field in a pre-1946 save");
        assertFalse(text.contains("offeredYears"), "no new field in a pre-1946 save");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static PlayerContract find(SaveGame g, Long id) {
        for (Club club : g.getAllClubs()) {
            for (PlayerContract c : club.getPlayerContracts()) {
                if (id.equals(c.getId())) {
                    return c;
                }
            }
        }
        throw new AssertionError("contract " + id + " not in the loaded save");
    }

    private static PlayerContract first(Club club) {
        return club.getPlayerContracts().get(0);
    }

    private static List<PlayerContract> firstThree(Club club) {
        return new java.util.ArrayList<>(club.getPlayerContracts().subList(0, 3));
    }
}
