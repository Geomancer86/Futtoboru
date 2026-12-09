package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** ARG67-15: the zoned Nacional's zones of 1970-72 are listed in the split data, as printed */
class NacionalZonesDataTests {

    private static String clubs() throws IOException {
        try (InputStream in = NacionalZonesDataTests.class.getClassLoader()
                .getResourceAsStream("gamedata/season-1965/clubs.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void thePrintedZonesOf1970To1972AreListedWithTheirSizesAndLegs() throws IOException {
        String clubs = clubs();
        int[][] sizes = { { 10, 10 }, { 14, 14 }, { 13, 13 } };
        for (int year = 1970; year <= 1972; year++) {
            ForeignLeagues.Split.Stage z = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year)
                    .second(year, ForeignLeagues.Split.ZONES);
            assertEquals(2, z.members().size(), year + ": two listed zones");
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < 2; i++) {
                List<String> ids = z.members().get(i);
                assertEquals(sizes[year - 1970][i], ids.size(), year + " zone " + (i + 1) + " as printed");
                for (String id : ids) {
                    assertTrue(seen.add(id), year + ": " + id + " in one zone only");
                    assertTrue(clubs.contains("\"id\": \"" + id + "\""), year + ": " + id + " is a club of the world");
                }
            }
            assertEquals(z.clubs(), seen.size(), year + ": the block's field is the listed clubs");
            assertEquals(year == 1970 ? 2 : 1, z.legs(), year + " legs");
        }
    }

    /** ARG67-16: each year's knock-out prints its pairings, tie rule and venue as data */
    @Test
    void theKnockOutOf1970To1972PrintsItsPairingsTieRuleAndVenue() {
        List<List<String>> semis = List.of(List.of("A1-B2", "B1-A2"), List.of("A1-B2", "B1-A2"), List.of("A2-B1"));
        List<String> finals = List.of("SF1-SF2", "SF1-SF2", "A1-SF1");
        for (int year = 1970; year <= 1972; year++) {
            ForeignLeagues.Split split = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year);
            ForeignLeagues.Split.Stage s = split.second(year, year == 1972 ? ForeignLeagues.Split.SEMI_FINAL
                    : ForeignLeagues.Split.SEMI_FINALS);
            assertEquals(semis.get(year - 1970), s.pairs(), year + " semi-final pairings");
            assertEquals(List.of(finals.get(year - 1970)), split.second(year, ForeignLeagues.Split.FINAL).pairs());
            assertEquals(ForeignLeagues.Split.TIE_PENALTIES, s.tie());
            assertEquals(ForeignLeagues.Split.VENUE_NEUTRAL, s.venue());
        }
    }

    @Test
    void aYearWithNoListedMembersKeepsTheEmptyList() {
        ForeignLeagues.Split.Stage s = new ForeignLeagues.Split.Stage(ForeignLeagues.Split.ZONES, 2, 2, 0, 0, 0);
        assertTrue(s.members().isEmpty());
    }
}
