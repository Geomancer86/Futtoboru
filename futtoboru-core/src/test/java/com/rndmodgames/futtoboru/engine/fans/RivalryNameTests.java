package com.rndmodgames.futtoboru.engine.fans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** ARGD-05: a derby carries the rivalry's own name from the club data; a pair the data does not name has none. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class RivalryNameTests {

    private static GameData DATA = GameData.loadDefault();

    @Test
    void aSourcedRivalryIsNamedEitherWayRound() {
        assertNotNull(DATA);
        assertEquals("Superclásico", Derbies.rivalryName(DATA, "boca-juniors", "river-plate-buenos-aires"));
        assertEquals("Superclásico", Derbies.rivalryName(DATA, "river-plate-buenos-aires", "boca-juniors"));
        assertEquals("Clásico rosarino", Derbies.rivalryName(DATA, "rosario-central", "newells-old-boys"));
    }

    @Test
    void aNonRivalPairAndAnUnnamedDerbyHaveNoName() {
        assertNull(Derbies.rivalryName(DATA, "boca-juniors", "platense"));
        assertNull(Derbies.rivalryName(DATA, "burnley", "blackburn-rovers")); // rivals, but the data names no rivalry
        assertNull(Derbies.rivalryName(DATA, null, "boca-juniors"));
        assertNull(Derbies.rivalryName((GameData) null, "boca-juniors", "river-plate-buenos-aires"));
    }
}
