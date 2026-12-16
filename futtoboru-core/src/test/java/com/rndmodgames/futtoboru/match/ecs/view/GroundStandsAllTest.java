package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** STANDS-ALL: every ground has stands (shares add up to 1) and a place; the dusk follows the ground's latitude. */
class GroundStandsAllTest {

    private static Set<String> coreGrounds() throws IOException {
        try (InputStream in = GroundStandsAllTest.class.getClassLoader().getResourceAsStream(GroundStands.GROUNDS_PATH)) {
            return GroundStands.groundIds(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyGroundHasADescriptorWhoseSharesAddUpToOne() throws IOException {
        GroundStands stands = GroundStands.load();
        Set<String> grounds = coreGrounds();
        assertEquals(74, grounds.size()); // 43 of 1888-89 + 11 Scottish League grounds (SCO-1890) + 19 league-less Scottish (PACK-89) + Wembley (CUP65-02)
        int placeholder = 0;
        for (String id : grounds) {
            GroundStands.Layout l = stands.layout(id);
            assertNotNull(l, id + " has no stands entry");
            double total = 0;
            for (GroundStands.Section s : l.sections()) {
                total += s.share;
            }
            assertEquals(1.0, total, GroundStands.SHARE_TOLERANCE, id + " shares");
            for (GroundStands.Side side : GroundStands.Side.values()) {
                assertTrue(l.open(side) != null || !l.structures(side).isEmpty(),
                        id + " " + side + " has nothing to stand in");
            }
            placeholder += l.placeholder ? 1 : 0;
        }
        assertTrue(placeholder > 0 && placeholder < grounds.size(), "some grounds sourced, some placeholder: " + placeholder);
    }

    @Test
    void everyGroundHasAPlaceInBritainOrIreland() throws IOException {
        GroundLocations places = GroundLocations.shared();
        for (String id : coreGrounds()) {
            GroundLocations.Place p = places.place(id);
            assertNotNull(p, id + " has no place");
            assertTrue(p.lat() > 50 && p.lat() < 59 && p.lon() > -7 && p.lon() < 2, id + " " + p);
        }
        assertEquals(Double.NaN, places.latitude("nowhere"));
        assertThrows(IllegalArgumentException.class,
                () -> GroundLocations.parse("{\"schemaVersion\":1,\"grounds\":{\"nowhere\":{\"lat\":53,\"lon\":-2}}}",
                        Set.of("deepdale")));
    }

    /** the first match minute at which the grade passes {@code level}, or 91 */
    private static int minuteDark(LocalDateTime kickOff, GroundLocations.Place p, double level) {
        for (int m = 0; m <= 90; m++) {
            if (LightGrade.alpha(kickOff, m * 60, p.lat(), p.lon(), 0) >= level) {
                return m;
            }
        }
        return 91;
    }

    @Test
    void twoGroundsAtDifferentLatitudesDarkenAtDifferentTimes() {
        GroundLocations places = GroundLocations.shared();
        GroundLocations.Place south = places.place("brighton-college-grounds");
        GroundLocations.Place north = places.place("blue-house-field");
        assertTrue(north.lat() > south.lat() + 3);
        LocalDateTime december = LocalDateTime.of(1888, 12, 22, 15, 0);
        int southDark = minuteDark(december, south, 0.3);
        int northDark = minuteDark(december, north, 0.3);
        assertTrue(northDark < southDark, "the north goes dark first: " + northDark + " vs " + southDark);
        assertTrue(LightGrade.alpha(december, 60 * 60, north.lat(), north.lon(), 0)
                > LightGrade.alpha(december, 60 * 60, south.lat(), south.lon(), 0));
    }
}
