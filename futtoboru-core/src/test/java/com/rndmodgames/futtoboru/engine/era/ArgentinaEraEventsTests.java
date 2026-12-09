package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.Relegation;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.TitleTie;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-04 (D73, ERA_RULES_1946_1966 5): Argentina's era events, country-scoped {@code argentina} on its own
 * calendar-year opening days. An Argentine read gets the promedios, the NONE spell, the injured-keeper substitute and
 * the title play-off; an English read of the same day gets none of them; 1888-1939 reads are what they were.
 */
class ArgentinaEraEventsTests {

    private static final String PRIMERA = "argentine-primera-division";

    private static EraProfile.Resolved arg(int y, int m, int d) {
        return EraRules.at(LocalDate.of(y, m, d), "argentina", null);
    }

    private static EraProfile.Resolved eng(int y, int m, int d) {
        return EraRules.at(LocalDate.of(y, m, d), "england", "football-league");
    }

    @Test
    void anArgentineReadIn1960RelegatesByAverages() {
        EraProfile.Resolved r = arg(1960, 10, 1);
        assertEquals(Relegation.AVERAGES, PostwarRules.relegation(r));
        assertEquals(3, PostwarRules.averageSeasons(r));
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(r));
        assertEquals(1, PostwarRules.maxSubstitutes(r));
        assertEquals(1, PostwarRules.substitutesNamed(r));
        assertEquals(TitleTie.PLAYOFF, PostwarRules.titleTie(r));
        // the Argentine league's own id takes its country from competitions.json (season-1893 pack)
        EraProfile.Resolved p = EraRules.at(LocalDate.of(1960, 10, 1), PRIMERA);
        assertEquals(Relegation.AVERAGES, PostwarRules.relegation(p));
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(p));
    }

    @Test
    void anEnglishReadIn1960DoesNot() {
        for (EraProfile.Resolved r : List.of(eng(1960, 10, 1),
                EraRules.at(LocalDate.of(1960, 10, 1), "england", "fa-cup"),
                EraRules.at(LocalDate.of(1960, 10, 1), "scotland", "scottish-league"))) {
            assertEquals(Relegation.PLACES, PostwarRules.relegation(r));
            assertEquals(0, PostwarRules.averageSeasons(r));
            assertFalse(PostwarRules.substitutesAllowed(r));
            assertEquals(TitleTie.TIEBREAK, PostwarRules.titleTie(r));
            assertTrue(r.appliedEvents().stream().noneMatch(id -> id.startsWith("afa-")), r.appliedEvents()::toString);
        }
    }

    @Test
    void theArgentineRelegationWordsFollowTheSeasons() {
        assertEquals(Relegation.PLACES, PostwarRules.relegation(arg(1956, 12, 1)));
        assertEquals(Relegation.PLACES, PostwarRules.relegation(arg(1957, 5, 4)));
        assertEquals(Relegation.AVERAGES, PostwarRules.relegation(arg(1957, 5, 5)));
        assertEquals(2, PostwarRules.averageSeasons(arg(1957, 12, 15)));
        assertEquals(3, PostwarRules.averageSeasons(arg(1958, 3, 23)));
        assertEquals(Relegation.AVERAGES, PostwarRules.relegation(arg(1963, 11, 23)));
        for (int y = 1964; y <= 1966; y++) {
            assertEquals(Relegation.NONE, PostwarRules.relegation(arg(y, 6, 1)), "NONE spell " + y);
            assertEquals(0, PostwarRules.averageSeasons(arg(y, 6, 1)));
        }
        assertEquals(Relegation.PLACES, PostwarRules.relegation(arg(1967, 3, 3)));
    }

    @Test
    void theArgentineSubstitutesFollowTheSeasons() {
        assertFalse(PostwarRules.substitutesAllowed(arg(1959, 5, 2)));
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(arg(1959, 5, 3)));
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(arg(1966, 4, 1)));
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(arg(1968, 9, 6)));
        assertEquals(1, PostwarRules.maxSubstitutes(arg(1968, 9, 6)));
        EraProfile.Resolved r = arg(1970, 3, 20);
        assertEquals(SubstituteReason.ANY, PostwarRules.substituteReason(r));
        assertEquals(2, PostwarRules.maxSubstitutes(r));
        assertEquals(2, PostwarRules.substitutesNamed(r));
        // England's own 1965 rule is England's: an Argentine read never takes it
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(arg(1965, 9, 1)));
    }

    @Test
    void everyReadFrom1888To1939IsUnchanged() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        EraProfile now = EraProfile.parse(base, List.of(events));
        EraProfile before = EraProfile.parse(base, List.of(withoutArgentineEvents(events)));
        assertTrue(now.events().size() > before.events().size());
        String[][] scopes = { { "england", "football-league", null },
                { "england", "football-league-third", "football-league" }, { "england", "fa-cup", null },
                { "scotland", "scottish-league", null }, { null, null, null } };
        TreeSet<LocalDate> days = new TreeSet<>();
        for (int y = 1888; y <= 1939; y++) {
            days.add(LocalDate.of(y, 9, 1));
            days.add(LocalDate.of(y, 12, 26));
        }
        days.add(LocalDate.of(1931, 5, 31));
        days.add(LocalDate.of(1939, 12, 31));
        int reads = 0;
        for (LocalDate day : days) {
            if (day.isBefore(now.baselineDate())) {
                continue;
            }
            assertEquals(before.at(day).asMap(), now.at(day).asMap(), "unscoped read on " + day);
            for (String[] s : scopes) {
                EraProfile.Resolved a = now.scoped(day, s[0], s[1], s[2]);
                EraProfile.Resolved b = before.scoped(day, s[0], s[1], s[2]);
                assertEquals(b.asMap(), a.asMap(), s[1] + " on " + day);
                assertEquals(b.appliedEvents(), a.appliedEvents(), s[1] + " events on " + day);
                reads++;
            }
        }
        assertTrue(reads > 400, "reads: " + reads);
    }

    private static String withoutArgentineEvents(String text) {
        JsonValue root = new JsonReader().parse(text);
        for (JsonValue e = root.child; e != null;) {
            JsonValue next = e.next;
            if (e.getString("id").startsWith("afa-")) {
                root.remove(indexOf(root, e));
            }
            e = next;
        }
        return root.toJson(JsonWriter.OutputType.json);
    }

    private static int indexOf(JsonValue root, JsonValue child) {
        int i = 0;
        for (JsonValue e = root.child; e != null; e = e.next, i++) {
            if (e == child) {
                return i;
            }
        }
        return -1;
    }

    private static String read(String path) throws IOException {
        try (InputStream in = ArgentinaEraEventsTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
