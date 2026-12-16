package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.LanguageModLoader;

/** WORLD-AIONLY: countries that run only as AI background leagues are listed apart and are not tickable. */
@Tag("slow") // D111: 20 s, over the 2 s of a per-merge test
class WorldAiOnlyTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static NewCareerBuilder.CountryOption find(String season, String id) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, season);
        Season s = DatabaseLoader.getInstance().getSeasonByDataId(season);
        assertNotNull(s);
        NewCareerBuilder builder = new NewCareerBuilder(app);
        for (NewCareerBuilder.CountryOption o : builder.countries(s)) {
            if (id.equals(o.country().getDataId())) {
                if (o.background()) {
                    assertFalse(builder.defaultCountries(s, builder.countries(s)).contains(o.country()));
                }
                return o;
            }
        }
        return null;
    }

    @Test
    void argentinaIsBackgroundInAnEnglandStart() {
        NewCareerBuilder.CountryOption o = find("1965-66", "argentina");
        assertNotNull(o, "Argentina is listed");
        assertTrue(o.background());
        assertFalse(o.available(), "not selectable");
    }

    @Test
    void britishCountriesAreSelectableInAnArgentinaStart() {
        for (String id : new String[] { "england", "scotland" }) {
            NewCareerBuilder.CountryOption o = find("1965", id);
            assertNotNull(o, id);
            assertFalse(o.background(), id);
            assertTrue(o.available(), id);
        }
        NewCareerBuilder.CountryOption arg = find("1965", "argentina");
        assertNotNull(arg);
        assertFalse(arg.background(), "Argentina is the start country");
    }

    @Test
    void theWhyLineIsInPeriodVoice() {
        assertTrue(LanguageModLoader.getValue("newcareer_abroad_why").contains("cable"));
    }
}
