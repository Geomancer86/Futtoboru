package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TRF-04 (D73, TRANSFERS_ABROAD 4): engagements run more than one season once the club's market row allows it
 * ({@code contractYears}); before that every engagement is one season, as it always was. A man with seasons left is
 * not on the retained list and the 1 May rollover carries him on; a renewal runs for the era's term (an AI club's
 * alike, D31) or the seasons the secretary offered; a save keeps the term and an older save loads with one season.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class EngagementTermTests extends BaseTest {

    private EngineTestWorld world;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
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

    // --------------------------------------------------------------------------------------------- length by era

    @Test
    void aMansTermFollowsHisAgeInsideTheErasLimit() {
        assertEquals(1, EngagementTerm.seasonsFor(22, 1), "one-season era: always one");
        assertEquals(3, EngagementTerm.seasonsFor(22, 3));
        assertEquals(3, EngagementTerm.seasonsFor(28, 3));
        assertEquals(2, EngagementTerm.seasonsFor(EngagementTerm.SHORTER_FROM_AGE, 3));
        assertEquals(1, EngagementTerm.seasonsFor(EngagementTerm.ONE_SEASON_FROM_AGE, 3));
        assertEquals(2, EngagementTerm.seasonsFor(20, 2));
    }

    @Test
    void theErasLongestTermComesFromTheMarketRow() {
        assertEquals(1, EngagementTerm.maxSeasons(mine, LocalDate.of(1889, 5, 1)), "1888-89: one season");
        assertEquals(1, EngagementTerm.maxSeasons(mine, LocalDate.of(1962, 8, 1)), "before Eastham: one season");
        assertEquals(3, EngagementTerm.maxSeasons(mine, LocalDate.of(1964, 5, 1)), "after Eastham: up to three");
        assertEquals(3, TransferMarkets.at("italy", LocalDate.of(1965, 8, 1)).maxSeasons());
        assertEquals(1, TransferMarkets.at("argentina", LocalDate.of(1935, 8, 1)).maxSeasons());
        Player p = mine.getPlayers().get(0);
        assertEquals(1, EngagementTerm.seasonsFor(mine, p, LocalDate.of(1889, 5, 1)));
    }

    @Test
    void aOneSeasonTermWritesNothing() {
        PlayerContract c = mine.getPlayerContracts().get(0);
        EngagementTerm.apply(c, 1);
        assertEquals(1, c.getTermSeasons());
        assertEquals(c.getSeason(), c.getLastSeason());
        assertTrue(c.endsWith(1888));
        assertEquals(1, c.seasonsLeft(1888));
        EngagementTerm.apply(c, 3);
        assertEquals(3, c.getTermSeasons());
        assertEquals(Integer.valueOf(1890), c.getLastSeason());
        assertEquals(3, c.seasonsLeft(1888));
        assertFalse(c.endsWith(1888));
    }

    // ---------------------------------------------------------------------------------------------------- expiry

    @Test
    void aManWithSeasonsLeftIsNotOnTheListAndTheRolloverCarriesHimOn() {
        PlayerContract mineLong = professional(mine);
        PlayerContract aiLong = professional(ai);
        mineLong.setLastSeason(1890);
        mineLong.setTermSeasons(3);
        aiLong.setLastSeason(1889);
        aiLong.setTermSeasons(2);
        assertFalse(ContractManager.endingOf(mine, 1888).contains(mineLong));
        assertFalse(ContractManager.endingOf(ai, 1888).contains(aiLong));
        assertEquals(23, ContractManager.endingOf(mine, 1888).size());
        world.game.setContractsSeason(1888);
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        assertFalse(world.engine.getContractManager().endingContracts(mine).contains(mineLong), "not on the list");

        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        world.game.setGameDate(may);
        world.engine.getContractManager().afterDay(may);
        assertEquals(Integer.valueOf(1889), world.game.getContractsSeason());
        assertSame(mineLong, contractOf(mine, mineLong.getPlayerId()), "the same engagement, carried on");
        assertSame(aiLong, contractOf(ai, aiLong.getPlayerId()), "an AI club's alike");
        assertEquals(Integer.valueOf(1889), mineLong.getSeason());
        assertEquals(ContractCalendar.seasonEnd(mine, 1889), mineLong.getEndDate());
        assertNull(mineLong.getRetain());
        assertEquals(2, mineLong.seasonsLeft(1889));
        assertTrue(aiLong.endsWith(1889), "the AI man's last season");
        assertTrue(ContractManager.endingOf(ai, 1889).contains(aiLong), "so he is on the next list");
        assertFalse(ContractManager.endingOf(mine, 1889).contains(mineLong));

        assertEquals(1, ContractManager.carryOn(mine, 1889));
        assertEquals(Integer.valueOf(1890), mineLong.getSeason());
        assertTrue(ContractManager.endingOf(mine, 1890).contains(mineLong), "his last season ends at the rollover");
    }

    // ---------------------------------------------------------------------------------------------- AI renewal

    @Test
    void aRenewalInTheMultiSeasonEraRunsForTheErasTermForEveryClub() {
        to1964(mine);
        to1964(ai);
        world.game.setContractsSeason(1964);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        ContractManager m = world.engine.getContractManager();
        List<PlayerContract> ending = m.endingContracts(mine);
        assertEquals(24, ending.size());
        PlayerContract chosen = null;
        for (PlayerContract c : ending) {
            if (!c.isAmateur()) {
                chosen = c;
                break;
            }
        }
        assertNotNull(chosen);
        m.offerAsking(mine, chosen);
        int era = EngagementTerm.offered(chosen, mine, ContractManager.playerOf(mine, chosen),
                LocalDate.of(1965, 4, 20));
        m.changeOfferedSeasons(mine, chosen, -1);
        assertEquals(Integer.valueOf(era - 1), chosen.getOfferedSeasons(), "the secretary shortens the term");
        m.changeOfferedSeasons(mine, chosen, 9);
        assertEquals(Integer.valueOf(3), chosen.getOfferedSeasons(), "never past the era's three seasons");
        m.changeOfferedSeasons(mine, chosen, -1);
        long chosenMan = chosen.getPlayerId();

        LocalDateTime may = LocalDateTime.of(1965, 5, 1, 4, 0);
        world.game.setGameDate(may);
        m.afterDay(may);
        PlayerContract renewed = contractOf(mine, chosenMan);
        if (renewed != null && renewed != chosen) { // he may still decline: the term is only checked when he signed
            assertEquals(2, renewed.getTermSeasons(), "the seasons the secretary offered");
            assertEquals(Integer.valueOf(1966), renewed.getLastSeason());
        }

        int multi = 0;
        for (PlayerContract c : ai.getPlayerContracts()) {
            if (c.getSeason() == null || c.getSeason() != 1965) {
                continue;
            }
            Player p = ContractManager.playerOf(ai, c);
            LocalDate signed = c.getStartDate().toLocalDate();
            int expected = c.isAmateur() ? 1 : EngagementTerm.seasonsFor(ContractTerms.age(p, signed), 3);
            if (c.getTermSeasons() > 1) {
                multi++;
            }
            assertEquals(expected, c.getTermSeasons(), "AI term for age " + ContractTerms.age(p, signed));
            assertEquals(Integer.valueOf(1965 + c.getTermSeasons() - 1), c.getLastSeason());
        }
        assertTrue(multi > 0, "the AI club renews men for more than one season");
    }

    // ------------------------------------------------------------------------------------------------------ save

    @Test
    void aSaveKeepsTheTermAndAnOlderSaveLoadsWithOneSeason() {
        PlayerContract c = professional(mine);
        c.setLastSeason(1890);
        c.setTermSeasons(3);
        c.setOfferedSeasons(2);
        LocalDateTime at = LocalDateTime.of(2026, 12, 6, 12, 0);
        String text = SaveCodec.encode(world.game, "TRF-04", at);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        PlayerContract back = loaded.getGame().getClubById(mine.getId()).getContractForPlayer(c.getPlayerId());
        assertEquals(Integer.valueOf(1890), back.getLastSeason());
        assertEquals(3, back.getTermSeasons());
        assertEquals(Integer.valueOf(2), back.getOfferedSeasons());
        assertTrue(SaveCodec.encode(loaded.getGame(), "TRF-04", at).contains("\"termSeasons\": 3"), "and saved again");

        // a save made before TRF-04 has none of the fields: every engagement loads as one season
        String old = text.replaceAll(",?\\s*\"(lastSeason|termSeasons|offeredSeasons)\"\\s*:\\s*\\d+", "");
        assertFalse(old.contains("termSeasons"));
        LoadResult older = SaveCodec.decode(old);
        assertTrue(older.isLoaded(), older.toString());
        for (Club club : older.getGame().getAllClubs()) {
            for (PlayerContract k : club.getPlayerContracts()) {
                assertEquals(1, k.getTermSeasons());
                assertEquals(k.getSeason(), k.getLastSeason());
                assertTrue(k.endsWith(k.getSeason()));
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------- helpers

    private static PlayerContract professional(Club club) {
        for (PlayerContract c : club.getPlayerContracts()) {
            if (!c.isAmateur()) {
                return c;
            }
        }
        throw new IllegalStateException("no professional");
    }

    private static PlayerContract contractOf(Club club, Long playerId) {
        return club.getContractForPlayer(playerId);
    }

    /** The squad moved to 1964-65: engagements of that season, men born 1936 to 1945 (prime to young) */
    private void to1964(Club club) {
        List<Player> men = new ArrayList<>(club.getPlayers());
        for (int i = 0; i < men.size(); i++) {
            men.get(i).getPerson().setBirthDate(LocalDateTime.of(1936 + i % 10, 1 + i % 12, 1, 0, 0));
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            c.setSeason(1964);
            c.setStartDate(LocalDateTime.of(1964, 5, 1, 4, 0));
            c.setEndDate(ContractCalendar.seasonEnd(club, 1964));
        }
    }
}
