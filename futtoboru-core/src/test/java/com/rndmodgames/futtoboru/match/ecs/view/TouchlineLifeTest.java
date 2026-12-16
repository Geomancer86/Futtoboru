package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** E-09: season-gated touchline figures, closed form from (seed, view seconds), capped by the quality knobs. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TouchlineLifeTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();

    private static TouchlineLife.Plan plan(LocalDate day, String... kinds) {
        Set<String> k = Set.of(kinds);
        return new TouchlineLife.Plan(ERA.allow("umpires-with-flags", day, "england", k).allowed(),
                ERA.allow("referee-linesmen", day, "england", k).allowed(),
                ERA.allow("reporter-pigeon", day, "england", k).allowed(),
                ERA.allow("wall-watchers", day, "england", k).allowed(),
                ERA.allow("band", day, "england", k).allowed(), 24, 12, 7);
    }

    private static long count(List<TouchlineLife.Figure> f, TouchlineLife.Kind kind) {
        return f.stream().filter(x -> x.kind() == kind).count();
    }

    @Test
    void officialsFollowTheSeason() {
        var old = TouchlineLife.figures(plan(LocalDate.of(1890, 1, 4), "league"), 7, 52, 34, 0.5, 10);
        assertEquals(1, count(old, TouchlineLife.Kind.REFEREE));
        assertEquals(0, count(old, TouchlineLife.Kind.LINESMAN));
        var young = TouchlineLife.figures(plan(LocalDate.of(1891, 9, 5), "league"), 7, 52, 34, 0.5, 10);
        assertEquals(0, count(young, TouchlineLife.Kind.REFEREE));
        assertEquals(2, count(young, TouchlineLife.Kind.LINESMAN));
    }

    @Test
    void pigeonBoyAndBandAreGated() {
        assertEquals(0, count(TouchlineLife.figures(plan(LocalDate.of(1891, 3, 7), "league"), 1, 52, 34, 0.5, 0),
                TouchlineLife.Kind.BOY));
        assertEquals(1, count(TouchlineLife.figures(plan(LocalDate.of(1892, 3, 5), "league"), 1, 52, 34, 0.5, 0),
                TouchlineLife.Kind.BOY));
        assertEquals(0, count(TouchlineLife.figures(plan(LocalDate.of(1892, 3, 5), "league"), 1, 52, 34, 0.5, 0),
                TouchlineLife.Kind.BANDSMAN));
        assertEquals(7, count(
                TouchlineLife.figures(plan(LocalDate.of(1892, 3, 5), "cup", "cup-tie-big"), 1, 52, 34, 0.5, 0),
                TouchlineLife.Kind.BANDSMAN));
    }

    @Test
    void watchersScaleWithTheGateAndTheCapHolds() {
        TouchlineLife.Plan p = plan(LocalDate.of(1890, 1, 4), "league");
        long empty = count(TouchlineLife.figures(p, 3, 52, 34, 0.0, 0), TouchlineLife.Kind.WATCHER);
        long full = TouchlineLife.figures(p, 3, 52, 34, 1.0, 0).stream()
                .filter(f -> f.kind() == TouchlineLife.Kind.WATCHER || f.kind() == TouchlineLife.Kind.FIELD_WATCHER)
                .count();
        assertEquals(0, empty);
        assertEquals(12, full);
        TouchlineLife.Plan tight = new TouchlineLife.Plan(true, false, true, true, true, 3, 12, 7);
        assertEquals(3, TouchlineLife.figures(tight, 3, 52, 34, 1.0, 0).size());
        assertTrue(TouchlineLife.figures(TouchlineLife.Plan.NONE, 3, 52, 34, 1.0, 0).isEmpty());
    }

    @Test
    void placesAreAFunctionOfSeedAndClock() {
        TouchlineLife.Plan p = plan(LocalDate.of(1892, 3, 5), "league");
        assertEquals(TouchlineLife.figures(p, 5, 52, 34, 0.9, 33.3), TouchlineLife.figures(p, 5, 52, 34, 0.9, 33.3));
        assertFalse(TouchlineLife.figures(p, 5, 52, 34, 0.9, 33.3)
                .equals(TouchlineLife.figures(p, 6, 52, 34, 0.9, 33.3)));
        for (double t = 0; t < 400; t += 7.3) {
            for (int s = 0; s < 2; s++) {
                double x = TouchlineLife.linesmanX(5, s, 52, t);
                assertTrue(x >= (s == 0 ? -52 : 0) - 1e-9 && x <= (s == 0 ? 0 : 52) + 1e-9);
            }
        }
    }

    @Test
    void theBirdFliesOnlyAfterItsRelease() {
        assertNull(TouchlineLife.bird(1, 0, 36, -1));
        assertNull(TouchlineLife.bird(1, 0, 36, Double.NaN));
        TouchlineLife.Bird b = TouchlineLife.bird(1, 0, 36, 2);
        assertNotNull(b);
        assertTrue(b.z() > TouchlineLife.bird(1, 0, 36, 1).z());
        assertNull(TouchlineLife.bird(1, 0, 36, TouchlineLife.BIRD_S + 1));
    }
}
