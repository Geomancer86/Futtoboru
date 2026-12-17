package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-D-ROI (D88): the FAI, the Republic of Ireland side, its selection rows and its 1965-72 fixtures as data. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class IrelandNationalDataTests extends BaseTest {

    private static GameData DATA = GameData.loadDefault();
    private static final String ROI = "republic-of-ireland";

    private static List<CallUps.Fixture> roi() {
        return CallUps.from(DATA).stream().filter(f -> f.home().equals(ROI) || f.away().equals(ROI)).toList();
    }

    @Test
    void theFaiIsAnAuthorityUnderUefaFoundedOnTwoSeptember1921() {
        DataRecord fai = DATA.records("authority", null).stream().filter(r -> "fai".equals(r.str("id"))).findFirst().orElse(null);
        assertNotNull(fai);
        assertEquals(ROI, fai.str("country"));
        assertEquals("uefa", fai.str("parent"));
        assertTrue(fai.str("founded").startsWith("1921-09-02"));
    }

    @Test
    void theSideCarriesItsDatedNames() {
        NationalData.Side s = NationalData.of(DATA).side(ROI);
        assertNotNull(s);
        assertEquals("Irish Free State", s.nameOn(LocalDate.of(1930, 5, 1)));
        assertEquals("Eire", s.nameOn(LocalDate.of(1946, 5, 1)));
        assertEquals("Eire", s.nameOn(LocalDate.of(1951, 5, 1)), "1950-53 is not printed: the previous name runs on");
        assertEquals("Republic of Ireland", s.nameOn(LocalDate.of(1966, 5, 1)));
    }

    @Test
    void theManagerIsTheCommitteeIn1966AndMeaganIn1970() {
        NationalData n = NationalData.of(DATA);
        assertEquals("committee", n.selection(ROI, LocalDate.of(1966, 5, 4)).mode());
        SaveGame g = new SaveGame();
        g.setSeed(5L);
        assertNull(NationalManagers.ensure(g, n, ROI, LocalDate.of(1966, 5, 4)), "selectors pick: no man judged");
        assertEquals("Mick Meagan", NationalManagers.ensure(g, n, ROI, LocalDate.of(1970, 5, 6)).fullName());
        assertEquals("Liam Tuohy", NationalManagers.ensure(g, n, ROI, LocalDate.of(1972, 1, 1)).fullName());
        assertEquals("Johnny Giles", NationalManagers.ensure(g, n, ROI, LocalDate.of(1975, 1, 1)).fullName());
    }

    @Test
    void thirtySevenFixturesWithoutScoresAndTheAbandonedTieIsOut() {
        List<CallUps.Fixture> all = roi();
        assertEquals(37, all.stream().filter(f -> f.date().getYear() >= 1965 && f.date().getYear() <= 1972).count());
        assertTrue(all.stream().noneMatch(f -> f.date().equals(LocalDate.of(1968, 12, 4))), "abandoned tie");
        assertTrue(all.stream().noneMatch(f -> f.date().equals(LocalDate.of(1972, 1, 4))), "unofficial game");
        assertTrue(all.stream().anyMatch(f -> f.date().equals(LocalDate.of(1969, 10, 15)) && f.away().equals("denmark")), "the replay");
        assertTrue(DATA.records("international_match", null).stream().noneMatch(r -> r.str("score") != null && r.str("id", "").startsWith("intl-roi-")));
    }

    @Test
    void theParisPlayOffIsNeutralAndTheDublinGamesAreHome() {
        // NAT66C-01b: the Paris match is the group's play-off, there only when a career's table ends level
        DataRecord group = DATA.records("international_competition", null).stream()
                .filter(r -> "world-cup-1966-qualifying-uefa-9".equals(r.str("id"))).findFirst().orElseThrow();
        assertEquals("1965-11-10", group.str("playOffDate"));
        assertTrue(group.str("playOffVenue").endsWith("Paris"));
        assertTrue(roi().stream().noneMatch(f -> f.date().equals(LocalDate.of(1965, 11, 10))));
        CallUps.Fixture dublin = roi().stream().filter(f -> f.date().equals(LocalDate.of(1965, 3, 24))).findFirst().orElseThrow();
        assertEquals(ROI, dublin.home());
        assertEquals("belgium", dublin.away());
    }
}
