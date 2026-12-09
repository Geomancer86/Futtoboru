package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * PACK-92b: the Second Division's size is the era's {@code league.secondDivisionClubs} (baseline 12, 15 from the 1893
 * expansion), the same for a start in that season and for a career carried on from 1888-89; the 1892 and 1893 events
 * live in core once; the 1893-94 First Division results ship as history.
 */
class SecondDivisionSizeEraTests {

    private static final String LEAGUE = "football-league";

    private static int chairs(EraProfile era, LocalDate seasonOpens) {
        return ReElectionManager.divisionsOf(era.at(seasonOpens, null, LEAGUE)).secondDivisionClubs();
    }

    @Test
    void secondDivisionHasTwelveIn1892AndFifteenIn1893() {
        EraProfile era = EraProfile.loadDefault();
        assertEquals(12, era.baseline().getInt("league.secondDivisionClubs"));
        assertEquals(12, chairs(era, LocalDate.of(1892, 9, 1)));
        assertEquals(12, chairs(era, LocalDate.of(1893, 8, 31)));
        assertEquals(15, chairs(era, LocalDate.of(1893, 9, 1)));
        assertEquals(15, chairs(era, LocalDate.of(1893, 9, 2)));
        assertEquals(16, era.at(LocalDate.of(1893, 9, 2), null, LEAGUE).getInt("league.topDivisionClubs"));
        assertEquals(0, chairs(era, LocalDate.of(1891, 9, 1)), "one division before 1892");
    }

    @Test
    void aCareerCarriedOnFrom1888GetsTheSameSizeThroughTheEvents() {
        // a career has no start-pack data: only core baseline + events resolve the size on each season's opening day
        EraProfile era = EraProfile.loadDefault();
        assertEquals(List.of(0, 0, 0, 0, 12, 15), List.of(1888, 1889, 1890, 1891, 1892, 1893).stream()
                .map(y -> chairs(era, LocalDate.of(y, 9, 2))).collect(Collectors.toList()));
        assertTrue(era.at(LocalDate.of(1893, 9, 2), null, LEAGUE).appliedEvents()
                .contains("league-1893-second-division-fifteen"));
        // PACK-98: 16 from 1894, 18 from 1898 (both core events)
        assertEquals(List.of(16, 16, 16, 16, 18), List.of(1894, 1895, 1896, 1897, 1898).stream()
                .map(y -> chairs(era, LocalDate.of(y, 9, 2))).collect(Collectors.toList()));
    }

    @Test
    void eachEnlargementEventIsInCoreOnce() {
        EraProfile era = EraProfile.loadDefault();
        for (String id : List.of("league-1892-first-division-sixteen", "league-1893-second-division-fifteen")) {
            assertEquals(1, era.events().stream().filter(e -> e.id().equals(id)).count(), id);
        }
        assertEquals(null, resource("gamedata/season-1892-93/era/events.json"), "the pack no longer carries it");
    }

    @Test
    void the1893FirstDivisionResultsShipAsHistory() throws IOException {
        String json = resource("gamedata/season-1893-94/seasons/1893-94/results.json");
        assertNotNull(json);
        assertEquals(240, count(json, "\"edition\": \"football-league-1893-94\""), "16 clubs, 30 each, 240 matches");
        assertTrue(json.contains("\"away\": \"west-bromwich-albion\""));
        // a played match always has a day
        assertFalse(json.contains("\"date\": \"\""));
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }

    private static String resource(String path) {
        try (InputStream in = SecondDivisionSizeEraTests.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
