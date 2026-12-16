package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** FIX-NAC67-I (NAC67-24): a Mendoza club does not read the Tucumán paper; the Tucumán clubs still do. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FixNac67ITests {

    @Test
    void aMendozaClubDoesNotReadLaGacetaDeTucuman() {
        Press arg = Press.from(GameData.loadDefault()).forCountry("argentina").during(1967);
        assertEquals("la-gaceta-tucuman", arg.forRegion("arg-interior", "tucuman").id());
        assertEquals("la-gaceta-tucuman", arg.forRegion("arg-interior", null).id(), "no known province: the region's paper");
        Press.Paper mendoza = arg.forRegion("arg-interior", "mendoza");
        assertNotEquals("la-gaceta-tucuman", mendoza.id());
        assertEquals(0, mendoza.regions().size(), "a national paper");
    }
}
