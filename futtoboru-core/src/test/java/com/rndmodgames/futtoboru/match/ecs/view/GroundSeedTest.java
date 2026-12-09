package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Stadium;

/** FIX-SKYLINE: a ground's art seed follows the ground, not the match. */
class GroundSeedTest {

    private static Stadium ground(String id) {
        Stadium s = new Stadium();
        s.setDataId(id);
        s.setName(id);
        return s;
    }

    private final Stadium deepdale = ground("deepdale");
    private final Stadium oval = ground("kennington-oval");
    private final Map<String, Stadium> grounds = Map.of("deepdale", deepdale, "kennington-oval", oval);

    @Test
    void theSameGroundGivesTheSameSeedWhateverTheMatch() {
        long a = GroundSeed.of(false, null, grounds::get, deepdale, 111);
        long b = GroundSeed.of(false, null, grounds::get, deepdale, 222);
        assertEquals(a, b, "two different matches at Deepdale draw the same town");
    }

    @Test
    void differentGroundsGiveDifferentSeeds() {
        assertNotEquals(GroundSeed.of(false, null, grounds::get, deepdale, 1),
                GroundSeed.of(false, null, grounds::get, oval, 1));
    }

    @Test
    void aNeutralVenueUsesTheVenueNotTheHomeClubsGround() {
        long atOval = GroundSeed.of(false, null, grounds::get, oval, 1);
        assertEquals(atOval, GroundSeed.of(true, "kennington-oval", grounds::get, deepdale, 1));
        // an unknown venue falls back to the home ground
        assertEquals(GroundSeed.of(false, null, grounds::get, deepdale, 1),
                GroundSeed.of(true, "nowhere", grounds::get, deepdale, 1));
    }

    @Test
    void noKnownGroundKeepsTheMatchSeed() {
        assertEquals(42L, GroundSeed.of(false, null, grounds::get, null, 42L));
    }
}
