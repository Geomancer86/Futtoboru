package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ARG67-27 (D85, RB3-ARG-REGALL): every club that really played the Torneo Regional 1967-69, 1971 and 1972 (two agreeing
 * reads: RSSSF and es Wikipedia) is in the world and in its printed group's edge. 1970 is another card (ARG67-28).
 */
@org.junit.jupiter.api.Tag("slow")
class RegionalEntrantsAllTests extends BaseTest {

    private static final String UNION = "club-atletico-union-santa-fe";

    private static List<String> group(int year, String stage) {
        Qualification.Rule r = Qualification.rulesAt(year).stream()
                .filter(x -> "argentine-torneo-regional".equals(x.to())).findFirst().orElseThrow();
        List<String> out = new ArrayList<>();
        for (Qualification.Edge e : r.edges(Qualification.INVITATION)) {
            if (stage.equals(e.stage())) {
                out.addAll(e.clubs());
            }
        }
        assertEquals(out.size(), out.stream().distinct().count(), year + " " + stage + " names a club twice");
        return out;
    }

    @Test
    void theMissingEntrantsAreInTheirYearsGroups() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
        Object[][] expected = { { 1967, "GB", "americo-tesorieri-la-rioja" }, { 1967, "GB", "atletico-policial-catamarca" },
                { 1968, "GB", "sportivo-urquiza-parana" }, { 1968, "GC", "lafinur-san-luis" },
                { 1968, "GC", "tiro-y-gimnasia-centenario" }, { 1969, "GC", "pacifico-neuquen" },
                { 1969, "GC", "juventud-unida-universitario-san-luis" }, { 1971, "GB", UNION },
                { 1971, "GC", "petroleros-de-huincul-neuquen" }, { 1972, "GB", UNION } };
        for (Object[] e : expected) {
            assertTrue(group((Integer) e[0], (String) e[1]).contains(e[2]), e[0] + " " + e[1] + " " + e[2]);
        }
        // the 1972 group B now holds the eight printed clubs (seven plus Union)
        assertEquals(8, group(1972, "GB").size());
    }

    @Test
    void theNewClubsExistInTheWorld() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
        for (String id : new String[] { "americo-tesorieri-la-rioja", "sportivo-urquiza-parana", "lafinur-san-luis",
                "tiro-y-gimnasia-centenario", "pacifico-neuquen", "petroleros-de-huincul-neuquen" }) {
            assertNotNull(DatabaseLoader.getInstance().getClubByDataId(id), id);
        }
    }
}
