package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/** FIX-NAC67-C: a history winner is matched by name within its own country, never a same-named club elsewhere. */
class ContinentalHistoryCountryTests {

    private static final String LIBERTADORES = """
            {"id":"copa-libertadores","name":"Copa Libertadores","organiser":"conmebol","kind":"playable","from":"1960","seasonKey":"calendar",
             "editions":[{"season":"1966","entries":[{"club":"Pe\\u00f1arol","country":"uruguay","rating":1640}],
               "final":{"date":"1966-05-20","winner":"Pe\\u00f1arol","runnerUp":"River Plate","score":"4-2"}}]}
            """;

    @Test
    void theHolderIsUruguaysPenarolNotSanJuans() {
        Country arg = new Country();
        arg.setDataId("argentina");
        Club sanJuan = new Club();
        sanJuan.setDataId("penarol-san-juan-1965");
        sanJuan.setName("Pe\u00f1arol");
        sanJuan.setCountry(arg);
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        all.add(sanJuan);
        game.setAllClubs(all);
        ContinentalCups.SaveHistory history = new ContinentalCups.SaveHistory(game,
                ContinentalCompetitions.parse(List.of(LIBERTADORES)), null);
        assertNotEquals("penarol-san-juan-1965", history.finalists("copa-libertadores", "1966").get(0));
        assertEquals("penarol-san-juan-1965", history.byName("Pe\u00f1arol"));
    }
}
