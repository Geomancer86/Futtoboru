package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LanguageData;

/**
 * ARG-POOL: the Argentine pool regions (Buenos Aires, Rosario) are built only in a career with Argentina; their men
 * born in Argentina are of the British community (English names, English at home); an Argentine club opens on its
 * own region; an England career builds exactly the British regions it built before.
 */
class ArgentinePoolTests extends BaseTest {

    private static final LocalDateTime START = LocalDateTime.of(1893, 5, 1, 0, 0);
    private static final List<String> BRITISH = List.of("lancashire", "liverpool", "birmingham", "derby-nottingham",
            "stoke", "sheffield", "lincolnshire", "north-east", "london", "scotland-west", "scotland-east",
            "north-wales", "ulster");

    private static SaveGame career(String... countries) {
        SaveGame game = new SaveGame();
        List<Country> selected = new ArrayList<>();
        for (String id : countries) {
            Country c = DatabaseLoader.getInstance().getCountryByDataId(id);
            assertNotNull(c, id);
            selected.add(c);
        }
        game.setSelectedCountries(selected);
        CandidatePools.build(game, 1893, START, RandomSource.seeded(1893L));
        return game;
    }

    private static List<String> ids(List<PoolRegion> regions) {
        List<String> out = new ArrayList<>();
        for (PoolRegion r : regions) {
            out.add(r.dataId());
        }
        return out;
    }

    @Test
    void anEnglandCareerBuildsOnlyTheBritishRegions() {
        SaveGame england = career("england");
        assertEquals(BRITISH, ids(CandidatePools.regions(england)));
        SaveGame none = new SaveGame();
        assertEquals(BRITISH, ids(CandidatePools.regions(none)), "no countries: the regions every career has");
        int size = 0;
        for (String id : BRITISH) {
            size += DatabaseLoader.getInstance().getRecruitmentData().getPools().get(id).size();
        }
        assertEquals(size, england.getCandidates().size(), "England's pools: as many men as before");
        for (Candidate c : england.getCandidates()) {
            assertTrue(BRITISH.contains(c.getRegion()), c.getRegion());
        }
        // the same men as a career built without the Argentine data in view (same forks, same order)
        SaveGame plain = new SaveGame();
        CandidatePools.build(plain, 1893, START, RandomSource.seeded(1893L));
        assertEquals(names(plain), names(england));
    }

    @Test
    void anArgentineCareerHasItsOwnRegionsWithBritishCommunityMen() {
        SaveGame game = career("argentina");
        List<String> regions = ids(CandidatePools.regions(game));
        assertTrue(regions.containsAll(List.of("buenos-aires", "rosario")), regions.toString());
        List<Candidate> ba = CandidatePools.inRegion(game, "buenos-aires");
        assertEquals(DatabaseLoader.getInstance().getRecruitmentData().getPools().get("buenos-aires").size(),
                ba.size());
        int native_ = 0;
        for (Candidate c : ba) {
            Person p = c.getPlayer().getPerson();
            assertNotNull(p.getName());
            assertNotNull(p.getLastname());
            assertEquals("argentina", p.getCurrentCountry().getDataId());
            if (c.getArrivedAge() == null) {
                native_++;
                assertEquals("argentina", p.getCountry().getDataId(), "born in Argentina");
                assertEquals(LanguageData.ENGLISH, p.getHomeLanguage(), p.getLastname() + ": English at home");
            }
            assertTrue(List.of("amateur", "works-team", "local-junior").contains(c.getSourceKind()));
        }
        assertTrue(native_ > 0, "some men born in Argentina");
        assertFalse(CandidatePools.inRegion(game, "rosario").isEmpty());
    }

    @Test
    void anArgentineClubOpensOnBuenosAires() {
        Club lomas = new Club("Lomas");
        lomas.setDataId("lomas-athletic");
        lomas.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        assertEquals("buenos-aires", CandidatePools.homeRegionOf(lomas).dataId());
        Club other = new Club("Some Argentine side");
        other.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        assertEquals("buenos-aires", CandidatePools.homeRegionOf(other).dataId(), "its country's first region");
    }

    private static List<String> names(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (Candidate c : game.getCandidates()) {
            out.add(c.getRegion() + ":" + c.getPlayer().getPerson().getName() + " "
                    + c.getPlayer().getPerson().getLastname() + ":" + c.getPlayer().getSpeed());
        }
        return out;
    }
}
