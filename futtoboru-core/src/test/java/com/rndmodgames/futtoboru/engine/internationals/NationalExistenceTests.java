package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-24b (D31): a national side does not exist before its first international: no post offered, no manager made. */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class NationalExistenceTests extends BaseTest {

    private static final LocalDate DAY_1888 = LocalDate.of(1888, 9, 8);

    private static NationalData data() {
        return NationalData.of(GameData.loadDefault());
    }

    @Test
    void everySideCarriesItsFirstInternationalDay() {
        for (NationalData.Side s : data().sides()) {
            assertNotNull(s.from(), s.country() + " has no `from`");
        }
    }

    @Test
    void anOldCareerOffersOnlySidesThatExisted() {
        NationalData d = data();
        int existing = 0;
        for (NationalStart.Option o : NationalStart.options(d, DAY_1888)) {
            NationalData.Side s = d.side(o.country());
            if (s.existsOn(DAY_1888)) {
                existing++;
            } else {
                assertFalse(o.available(), o.country() + " did not exist in 1888");
                assertTrue(o.why().contains(s.from().toString()), o.why());
            }
        }
        assertTrue(existing >= 4, "the four home nations played by 1888");
        assertFalse(NationalStart.available(d, "brazil", DAY_1888));
        assertFalse(NationalStart.available(d, "argentina", DAY_1888));
        assertFalse(NationalStart.available(d, "france", DAY_1888));
    }

    @Test
    void noManagerIsMadeForASideThatDidNotExist() {
        NationalData d = data();
        SaveGame g = new SaveGame();
        g.setSeed(24L);
        for (NationalData.Side s : d.sides()) {
            if (!s.existsOn(DAY_1888)) {
                assertNull(NationalManagers.ensure(g, d, s.country(), DAY_1888), s.country());
            }
        }
        assertTrue(g.getNationalManagers().isEmpty());
    }
}
