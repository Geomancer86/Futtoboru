package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Split;

/** ARG67-13: the Metropolitano's and Nacional's dated stage lists of 1967-69 (foreign/leagues.json) and the playoff rule. */
class SplitStagesTests {

    private static Split split(int year) {
        Split s = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year);
        assertNotNull(s, "split in " + year);
        return s;
    }

    @Test
    void everyMetropolitanoOf1967To1969IsTwoZonesOf11ThenSemisAndAFinal() {
        for (int year = 1967; year <= 1969; year++) {
            List<Split.Stage> st = split(year).firstStages(year);
            assertEquals(List.of(Split.ZONES, Split.SEMI_FINALS, Split.FINAL),
                    st.stream().map(Split.Stage::kind).toList(), "stages " + year);
            assertEquals(2, split(year).firstZones(year));
            assertEquals(2, st.get(0).qualify(), "the top two of each zone play the semi-finals");
            assertEquals(2, SplitYear.zones(ForeignLeagues.ARGENTINA, year));
        }
    }

    @Test
    void theNacionalOf1967HasNoPlayoffThe1968OneDecidesTheTitleThe1969OneSecondPlace() {
        Split s67 = split(1967);
        assertEquals(16, s67.secondClubs(1967));
        assertNull(s67.second(1967, Split.PLAYOFF), "1967: Independiente 26, Estudiantes 24, no playoff");
        Split s68 = split(1968);
        assertEquals(16, s68.secondClubs(1968));
        Split.Stage p68 = s68.second(1968, Split.PLAYOFF);
        assertEquals(1, p68.position());
        assertEquals(1, p68.legs());
        Split s69 = split(1969);
        assertEquals(18, s69.secondClubs(1969), "12 + the Petit winner + 5 regional clubs");
        Split.Stage p69 = s69.second(1969, Split.PLAYOFF);
        assertEquals(2, p69.position(), "River v San Lorenzo for second place");
        assertEquals(2, p69.legs(), "two legs");
    }

    /** ARG67-14: 1970 one table of 21 then the Petit (places 13-16, best two on); 1971-72 double tables of 19 and 18 */
    @Test
    void theMetropolitano1970To1972IsOneTableAndTheNacionalIsInTwoZones() {
        Split s70 = split(1970);
        assertEquals(1, s70.firstZones(1970), "one table, no zones");
        assertEquals(21, s70.first(1970, Split.ROUND_ROBIN).clubs());
        assertEquals(1, s70.first(1970, Split.ROUND_ROBIN).legs());
        Split.Stage petit = s70.first(1970, Split.MINI_LEAGUE);
        assertEquals(4, petit.clubs());
        assertEquals(13, petit.position());
        assertEquals(2, petit.qualify());
        assertNull(split(1971).first(1971, Split.MINI_LEAGUE), "only 1970 has the Petit");
        assertEquals(19, split(1971).first(1971, Split.ROUND_ROBIN).clubs());
        assertEquals(2, split(1971).first(1971, Split.ROUND_ROBIN).legs(), "double round robin");
        assertEquals(18, split(1972).first(1972, Split.ROUND_ROBIN).clubs());
        assertEquals(2, split(1972).first(1972, Split.ROUND_ROBIN).legs());
        assertEquals(20, s70.secondClubs(1970));
        assertEquals(28, split(1971).secondClubs(1971));
        assertEquals(26, split(1972).secondClubs(1972));
        for (int y = 1970; y <= 1972; y++) {
            assertEquals(2, split(y).secondZones(y), "Nacional " + y + " in two zones");
            assertEquals(2, split(y).second(y, Split.ZONES).qualify());
            assertNotNull(split(y).second(y, Split.FINAL));
        }
        assertNotNull(s70.second(1970, Split.SEMI_FINALS));
        assertNull(split(1972).second(1972, Split.SEMI_FINALS), "1972: group A's winner goes straight to the final");
        assertNotNull(split(1972).second(1972, Split.SEMI_FINAL), "A's runner-up v B's winner");
    }

    private static List<LeagueStandingRow> table(int... points) {
        List<LeagueStandingRow> rows = new java.util.ArrayList<>();
        for (int i = 0; i < points.length; i++) {
            rows.add(LeagueStandingRow.of(i + 1, 100L + i, 15, 0, 0, 0, 10, 10, points[i]));
        }
        return rows;
    }

    @Test
    void aPlayoffIsOnlyForClubsLevelAtThePlaceItDecides() {
        List<LeagueStandingRow> t = table(22, 22, 22, 20, 18); // 1968: three level on top
        assertEquals(List.of(100L, 101L, 102L), SplitYear.tiedAt(t, 1));
        assertTrue(SplitYear.tiedAt(t, 2).isEmpty(), "second place is inside the tie for first");
        List<LeagueStandingRow> second = table(26, 24, 24, 20); // 1969-like: a tie for second only
        assertTrue(SplitYear.tiedAt(second, 1).size() < 2, "a lone leader has no playoff");
        assertEquals(List.of(101L, 102L), SplitYear.tiedAt(second, 2));
        assertTrue(SplitYear.tiedAt(table(26, 24, 22), 1).size() < 2, "no tie, no playoff");
    }

    @Test
    void thePlayoffOrderReplacesTheTiedPlacesOnly() {
        List<LeagueStandingRow> t = table(22, 22, 22, 20, 18);
        // the playoff's own table ranks 102 first, then 100, then 101
        List<LeagueStandingRow> out = SplitYear.withPlayoff(t, List.of(row(102L, 3), row(100L, 3), row(101L, 0)), 1);
        assertEquals(102L, out.get(0).getClubId());
        assertEquals(100L, out.get(1).getClubId());
        assertEquals(101L, out.get(2).getClubId());
        assertEquals(103L, out.get(3).getClubId());
        assertEquals(5, out.size());
        // second place: the leader stays first
        List<LeagueStandingRow> second = table(26, 24, 24, 20);
        List<LeagueStandingRow> out2 = SplitYear.withPlayoff(second, List.of(row(102L, 3), row(101L, 0)), 2);
        assertEquals(100L, out2.get(0).getClubId());
        assertEquals(102L, out2.get(1).getClubId());
        assertEquals(101L, out2.get(2).getClubId());
    }

    private static LeagueStandingRow row(long club, int points) {
        return LeagueStandingRow.of(1, club, 2, 0, 0, 0, 1, 1, points);
    }
}
