package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * DC-06w (D80: a new country is data only): a pyramid's {@code country} and {@code body} fields answer "which league
 * tops this country" and "who writes the pyramid's letters", and the Argentine split's ids come from its data row.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CountryPyramidDataTests {

    @Test
    void pyramidCountryAndBodyComeFromTheData() {
        Map<String, Pyramids.Pyramid> all = Pyramids.read(GameData.loadDefault().all(GameData.PYRAMID));
        String england = Pyramids.ofCountry(all, "england");
        assertEquals("football-league", all.get(england).body());
        assertEquals("football-league", all.get(england).tops().get(0));
        assertEquals("scottish-league", all.get(Pyramids.ofCountry(all, "scotland")).tops().get(0));
        assertNull(Pyramids.ofCountry(all, "nowhere"));
        assertNull(Pyramids.ofCountry(all, null));
    }

    @Test
    void splitIdsAreTheSplitRows() {
        assertEquals("argentine-metropolitano", SplitYear.metroId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967));
        assertEquals("argentine-nacional", SplitYear.nacionalId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1968));
        assertNull(SplitYear.nacionalId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1966));
    }
}
