package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Provinces;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * FIX-ASMR-03 (D89): every Argentine club carries its province (club record {@code province}), so the authority-politics
 * "regions" bloc (clubs outside the region of most top-flight clubs) is the interior in 1967, not empty.
 */
@Tag("slow")
class BlocsProvincesTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theSlugsResolveToTheProvincesOfTheStatesFile() {
        assertEquals("Ciudad de Buenos Aires", Provinces.slug("Ciudad de Buenos Aires").equals("ciudad-de-buenos-aires")
                ? "Ciudad de Buenos Aires" : "no");
        assertEquals("Tucuman", Provinces.of(country("Argentina"), "tucuman").getName());
        assertEquals(null, Provinces.of(country("Argentina"), "narnia"));
        assertEquals(null, Provinces.of(country("England"), "tucuman"));
    }

    private static Country country(String common) {
        Country c = new Country();
        c.setCommonName(common);
        return c;
    }

    @Test
    void the1967RegionsBlocHoldsTheInteriorClubs() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretario");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        SaveGame g = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .worldMode(WorldMode.HISTORICAL).seed(1967L));

        int withProvince = 0;
        int argentine = 0;
        for (Club c : g.getAllClubs()) {
            if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                argentine++;
                withProvince += c.getState() != null ? 1 : 0;
            }
        }
        assertTrue(argentine > 100, "the 1967 world has its Argentine clubs");
        assertTrue(withProvince >= argentine * 0.9, "a province on " + withProvince + " of " + argentine + " clubs");

        List<Long> regions = Blocs.refresh(g, "argentina", LocalDate.of(1967, 4, 1)).get("regions");
        assertNotNull(regions);
        for (String id : List.of("talleres-cordoba", "club-atletico-belgrano", "club-atletico-san-martin-tucuman")) {
            Club c = db.getClubByDataId(id);
            assertNotNull(c, id);
            assertTrue(regions.contains(c.getId()), id + " is in the regions bloc");
        }
        assertFalse(regions.contains(db.getClubByDataId("boca-juniors").getId()), "Boca sits in the capital region");
    }
}
