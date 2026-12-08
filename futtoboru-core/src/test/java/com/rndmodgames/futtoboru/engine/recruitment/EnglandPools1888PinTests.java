package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
class EnglandPools1888PinTests extends BaseTest {

    private static final List<String> BRITISH = List.of("lancashire", "liverpool", "birmingham", "derby-nottingham",
            "stoke", "sheffield", "lincolnshire", "north-east", "london", "scotland-west", "scotland-east",
            "north-wales", "ulster");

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
        }
        assertEquals(PIN_COUNT, game.getCandidates().size());
        assertEquals(PIN_HASH, sb.toString().hashCode(), "the 1888 seeded men moved");
    }

    private static final int PIN_COUNT = 282;
    // re-pinned in batch 24 (D31): FIX-POOL-1865 dropped placeholder-birth men from the core name pools (england 1860s
    // 1813 -> 1038 entries), so the 1888 draws now take only real 1860s men's names; regions and count unchanged
    // (with the pre-FIX-POOL-1865 name pools the merged tree still gives the old -1982343187)
    private static final int PIN_HASH = 1632898928;
}
