package com.rndmodgames.futtoboru.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * REF-02 (D68): the real match officials load as two history-only kinds with zero errors, count as the research says,
 * link their three people, follow the era law for the umpire/linesman role, and never reach a played match: the REF-01
 * crew of a fixture is the same men as before this data existed (pinned) and nothing in the match path reads them.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class OfficialsHistoryTest {

    private static GameData DATA = GameData.loadDefault();

    @Test
    void theKindsLoadWithZeroErrorsAndTheResearchCounts() {
        assertEquals("", DATA.getReport().errorsText());
        assertEquals(136, DATA.all(GameData.MATCH_OFFICIAL).size());
        assertEquals(156, DATA.all(GameData.OFFICIAL_SEASON).size());
        Map<String, Integer> byRole = new HashMap<>();
        for (DataRecord r : DATA.all(GameData.OFFICIAL_SEASON)) {
            byRole.merge(r.str("role"), 1, Integer::sum);
        }
        assertEquals(99, byRole.get("referee"));
        assertEquals(45, byRole.get("umpire"));
        assertEquals(12, byRole.get("linesman"));
        int matches = 0;
        for (OfficialsHistory h : OfficialsHistory.all(DATA)) {
            matches += h.matches().size();
        }
        assertEquals(185, matches);
        assertFalse(OfficialsHistory.of(DATA, "1888-89").isEmpty());
        assertFalse(OfficialsHistory.of(DATA, "1892-93").isEmpty());
        assertTrue(OfficialsHistory.of(DATA, "1900-01").isEmpty());
    }

    @Test
    void theThreeLinkedMenResolveToTheirPeople() {
        Map<String, String> links = Map.of("official-francis-marindin", "francis-marindin-1838",
                "official-charles-clegg", "charles-clegg-1850", "official-c-j-hughes", "charles-james-hughes-1853");
        for (Map.Entry<String, String> e : links.entrySet()) {
            DataRecord official = DATA.get(GameData.MATCH_OFFICIAL, e.getKey());
            assertNotNull(official, e.getKey());
            assertEquals(e.getValue(), official.ref("person"), e.getKey());
            assertNotNull(DATA.get(GameData.PERSON, e.getValue()), e.getValue());
            assertFalse(OfficialsHistory.ofPerson(DATA, e.getValue()).isEmpty(), e.getValue() + " has seasons");
        }
        long linked = DATA.all(GameData.MATCH_OFFICIAL).stream().filter(r -> r.ref("person") != null).count();
        assertEquals(3, linked, "only the three the research proved");
    }

    /** a match's clubs are plain text in the file (a club may be in a later pack); in the whole world they all resolve */
    @Test
    void everyClubOfAMatchResolvesInTheWholeWorld() {
        for (DataRecord r : DATA.all(GameData.OFFICIAL_SEASON)) {
            for (JsonValue m = r.raw("matches") == null ? null : r.raw("matches").child; m != null; m = m.next) {
                for (String side : new String[] { "home", "away" }) {
                    assertNotNull(DATA.get(GameData.CLUB, m.getString(side)), r.id() + " " + side + " " + m.getString(side));
                }
            }
        }
    }

    @Test
    void theRoleFollowsTheEraLaw() throws IOException {
        // the day is read from the era event, not written here
        JsonValue events = new JsonReader().parse(Files.readString(
                Paths.get("src", "main", "resources", "gamedata", "core", "era", "events.json")));
        String change = null;
        for (JsonValue e = events.child; e != null; e = e.next) {
            if ("ifab-1891-referee-linesmen".equals(e.getString("id", ""))) {
                change = e.getString("effective").substring(0, 10);
            }
        }
        assertNotNull(change);
        for (OfficialsHistory h : OfficialsHistory.all(DATA)) {
            for (OfficialsHistory.Match m : h.matches()) {
                if ("umpire".equals(h.role())) {
                    assertTrue(m.date().compareTo(change) < 0, h.id() + ": umpire on " + m.date());
                } else if ("linesman".equals(h.role())) {
                    assertTrue(m.date().compareTo(change) >= 0, h.id() + ": linesman on " + m.date());
                }
            }
        }
    }

    /** the REF-01 crews of three fixtures, before this data existed: names are a pure function of the fixture */
    @Test
    void playedMatchesKeepTheRef01Pool() {
        Club home = club(1, "Preston North End");
        Club away = club(2, "Aston Villa");
        Match a = match(home, away, LocalDateTime.of(1888, 9, 8, 15, 30));
        Match b = match(away, home, LocalDateTime.of(1889, 2, 16, 15, 0));
        Match c = match(home, away, LocalDateTime.of(1892, 10, 15, 15, 30)); // a date of the real list
        assertEquals(GOLDEN_A, MatchOfficials.encode(MatchOfficials.of(a, home, away)));
        assertEquals(GOLDEN_B, MatchOfficials.encode(MatchOfficials.of(b, away, home)));
        assertEquals(GOLDEN_C, MatchOfficials.encode(MatchOfficials.of(c, home, away)));
                assertEquals(GOLDEN_B, MatchOfficials.encode(MatchOfficials.of(b, away, home)));
        assertEquals(GOLDEN_C, MatchOfficials.encode(MatchOfficials.of(c, home, away)));
        // and not one of the real men stands in a played match, for any of a year of fixtures
        java.util.Set<String> real = new java.util.HashSet<>();
        for (DataRecord r : DATA.all(GameData.MATCH_OFFICIAL)) {
            real.add(r.str("printedName"));
        }
        for (int day = 0; day < 365; day++) {
            Match m = match(home, away, LocalDateTime.of(1888, 9, 1, 15, 0).plusDays(day));
            for (var o : MatchOfficials.of(m, home, away).all()) {
                assertFalse(real.contains(o.name()), "a real name in a played crew: " + o.name());
            }
        }
    }

    /** nothing on the match path reads the real officials (D17): only history/ and the screens' views do */
    @Test
    void theMatchPathNeverReadsTheRealOfficials() throws IOException {
        Path root = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru");
        for (String dir : List.of("engine", "match", "data")) {
            try (Stream<Path> files = Files.walk(root.resolve(dir))) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    String text = Files.readString(f);
                    assertFalse(text.contains("OfficialsHistory") || text.contains("OFFICIAL_SEASON")
                            || text.contains("MATCH_OFFICIAL") || text.contains("official_seasons"),
                            f + " reads the real officials (D17)");
                }
            }
        }
    }

    private static final String GOLDEN_A = "O1|C. Whitworth|Rochdale|F. Birtwistle|D. Marsden";
    private static final String GOLDEN_B = "O1|F. Kershaw|Oldham|D. Marsden|F. Birtwistle";
    private static final String GOLDEN_C = "O1|W. Entwistle|Ramsbottom|F. Birtwistle|G. Lomax";

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static Match match(Club home, Club away, LocalDateTime when) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        return m;
    }
}
