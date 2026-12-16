package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ENG65-POOLS: the 1888 England career is unchanged by the 1960s UK regions: the same 13 British regions and the same
 * seeded men (a fingerprint of every candidate's region, name, birth country and birthday, pinned on the code before
 * the change).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class EnglandPools1888PinTests extends BaseTest {

    private static final List<String> BRITISH = List.of("lancashire", "liverpool", "birmingham", "derby-nottingham",
            "stoke", "sheffield", "lincolnshire", "north-east", "london", "scotland-west", "scotland-east",
            "north-wales", "ulster");
    private static final Set<String> HOME_NATIONS = Set.of("england", "scotland", "wales", "ireland");

    @BeforeAll
    static void load() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterAll
    static void reset() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void the1888EnglandCareerBuildsTheSameThirteenRegionsAndTheSameMen() {
        LocalDateTime may1888 = LocalDateTime.of(1888, 5, 1, 0, 0);
        SaveGame game = new SaveGame();
        CandidatePools.build(game, 1888, may1888, RandomSource.seeded(1888));
        List<String> ids = new ArrayList<>();
        for (PoolRegion r : CandidatePools.regions(game)) {
            ids.add(r.dataId());
        }
        assertEquals(BRITISH, ids);
        StringBuilder sb = new StringBuilder();
        for (Candidate c : game.getCandidates()) {
            Person p = c.getPlayer().getPerson();
            sb.append(c.getRegion()).append('|').append(p.getName()).append(' ').append(p.getLastname()).append('|')
                    .append(p.getCountry() == null ? "-" : p.getCountry().getDataId()).append('|')
                    .append(p.getBirthDate()).append('\n');
            // FIX-DEV2: no later era's or other country's men leak into the 1888 British pools
            assertTrue(p.getCountry() == null || HOME_NATIONS.contains(p.getCountry().getDataId()),
                    "a home-nations man: " + p.getCountry());
            assertTrue(p.getBirthDate() != null && p.getBirthDate().getYear() < 1873,
                    "born before 1873: " + p.getName() + " " + p.getLastname() + " " + p.getBirthDate());
        }
        assertEquals(PIN_COUNT, game.getCandidates().size());
        assertEquals(PIN_HASH, sb.toString().hashCode(), "the 1888 seeded men moved");
    }

    private static final int PIN_COUNT = 282;
    // re-pinned in batch 24 (D31): FIX-POOL-1865 dropped placeholder-birth men from the core name pools (england 1860s
    // 1813 -> 1038 entries), so the 1888 draws now take only real 1860s men's names; regions and count unchanged
    // (with the pre-FIX-POOL-1865 name pools the merged tree still gives the old -1982343187)
    // re-pinned by FIX-DEV2 (D31): INT-B (bf9d5fc93, merged 020bd1853) rebuilt the name pools from the merged packs:
    // the england 1860s pool lost three men (1038 -> 1035: Elliot Pilkington's placeholder 1865 birth sourced as
    // 1890-04-02; duplicate Harry Hammond and Arthur Worrall records folded) and the barred lists grew with the rebuilt
    // 1889-90..1925-26 packs' sourced men; nothing was added to any 1860s/1870s pool. Was 1632898928.
    // re-pinned by FIX-RED-SLOW-1210 (D31): FIX-BATCH56 (2d9607b5c) rebuilt the name pools from the merged packs with
    // the 1900-02 packs in (test_shipped_pools_are_current_and_valid): sourced men born in the 1860s/1870s who played in
    // 1900-02 joined the pools (england 1860s 1100 -> 1196 people, 1870s 709 -> 791; scotland 1870s 362 -> 381) and the
    // barred lists grew (england +77, scotland +16); nothing removed; regions, count and the birth/home-nations checks
    // unchanged. Was 1733769143.
    private static final int PIN_HASH = 1694768237;
}
