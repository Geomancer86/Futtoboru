package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * C2-18d (D73): Argentina's Primera B, C and D run as digest leagues of the manifest and the 1965 and 1966 year ends move
 * the sourced clubs through {@code PyramidRollover}. Pure functions, no season is played.
 */
class PyramidWorldTests {

    private static final String AFA = "argentina-afa";
    private static final long SEED = 1965L;

    private static Set<String> clubs(String league, int year) {
        return new HashSet<>(ForeignLeagues.season(league, SEED, year).clubs());
    }

    @Test
    void theFourLevelsHaveSourcedTablesAndClubs() {
        assertEquals(20, clubs("argentine-primera-division", 1966).size());
        assertEquals(23, clubs("argentine-primera-b", 1965).size());
        assertEquals(22, clubs("argentine-primera-b", 1966).size());
        assertEquals(18, clubs("argentine-primera-c", 1965).size());
        assertEquals(8, clubs("argentine-primera-d", 1966).size()); // the printed Torneo Octogonal
        assertTrue(ForeignLeagues.clubName("argentine-primera-b", "colon-santa-fe", 1965).startsWith("Col"));
        assertFalse(ForeignLeagues.season("argentine-primera-c", SEED, 1965).finalRows().isEmpty());
    }

    @Test
    void the1965YearEndMovesTheSourcedClubsToTheStaged1966Editions() {
        Map<Integer, List<String>> next = PyramidWorld.rollover(AFA, SEED, 1965);
        // the Primera: 18 clubs become 20, Colon and Quilmes come up, nobody goes down
        assertEquals(20, next.get(1).size());
        assertEquals(clubs("argentine-primera-division", 1966), new HashSet<>(next.get(1)));
        assertTrue(next.get(1).containsAll(List.of("colon-santa-fe", "quilmes-cricket-club")));
        assertEquals(List.of("colon-santa-fe", "quilmes-cricket-club"), next.get(1).subList(18, 20));
        // B: the two promoted leave, Almirante Brown (C champions) joins
        assertEquals(clubs("argentine-primera-b", 1966), new HashSet<>(next.get(2)));
        assertTrue(next.get(2).contains("club-almirante-brown"));
        // C: Almirante Brown leaves, General Mitre (D champions by the play-off, not the table's first row) joins
        assertEquals(clubs("argentine-primera-c", 1966), new HashSet<>(next.get(3)));
        assertTrue(next.get(3).contains("general-mitre-sarandi-1965"));
        assertFalse(next.get(4).contains("general-mitre-sarandi-1965"));
    }

    @Test
    void the1966YearEndStartsTheGeneratedSeasonsFromTheLinks() {
        Map<Integer, List<String>> next = PyramidWorld.rollover(AFA, SEED, 1966);
        assertEquals(21, next.get(1).size()); // Union (B champions) joins, no relegation
        assertTrue(next.get(1).contains("club-atletico-union-santa-fe"));
        ForeignLeagues.Season first = ForeignLeagues.season("argentine-primera-division", SEED, 1967);
        assertTrue(first.generated());
        assertEquals(new HashSet<>(next.get(1)), new HashSet<>(first.clubs()));
        assertEquals(new HashSet<>(next.get(2)), clubs("argentine-primera-b", 1967));
        assertFalse(clubs("argentine-primera-b", 1967).contains("club-atletico-union-santa-fe"));
        // no link holds after 1966: the 1968 season keeps the members
        assertEquals(clubs("argentine-primera-division", 1967), clubs("argentine-primera-division", 1968));
    }

    @Test
    void aLeagueOutsideAPyramidIsUntouched() {
        assertTrue(ForeignLeagueManifest.entry("uruguayan-primera-division").pyramid() == null);
        assertEquals(clubs("uruguayan-primera-division", 2000), clubs("uruguayan-primera-division", 2001));
    }
}
