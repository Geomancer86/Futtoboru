package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-01 (D73 Q4): scoped era reads. A country-scoped event reaches only its country's competitions (a null country
 * matches no country-scoped event on a scoped read), a competition-scoped event reaches the competitions of its
 * {@code family}, and no match path calls the unscoped {@code EraRules.at(date)}.
 */
class EraScopeTests {

    private static final String ITALY_ONLY = "test-italy-keeper-substitute";
    private static final String LEAGUE_ONLY = "test-league-family";
    private static final LocalDate DAY = LocalDate.of(1951, 1, 6);

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
    }

    private static EraProfile withScopedEvents() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[" + event(ITALY_ONLY, "rules.restartDistanceYd", "{\"countries\":[\"italy\"]}") + ","
                + event(LEAGUE_ONLY, "rules.penaltyArea", "{\"competitions\":[\"football-league\"]}") + "]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    private static String event(String id, String param, String scope) {
        String value = param.equals("rules.restartDistanceYd") ? "10" : "\"TEST\"";
        return "{\"id\":\"" + id + "\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"1950-08-01\","
                + "\"effective\":\"1950-09-01\",\"scope\":" + scope + ",\"effects\":[{\"param\":\"" + param
                + "\",\"op\":\"set\",\"value\":" + value + "}],\"message\":{\"key\":\"era." + id + "\"}}";
    }

    private static String read(String path) throws IOException {
        try (InputStream in = EraScopeTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void competitionScopeComesFromTheCompetitionRecord() {
        assertArrayEquals(new String[] { "england", "football-league" },
                EraRules.competitionScope("football-league-third-north"));
        assertEquals("england", EraRules.competitionScope("football-league")[0]);
        assertEquals("scotland", EraRules.competitionScope("scottish-league")[0]);
        assertArrayEquals(new String[2], EraRules.competitionScope(null));
        assertArrayEquals(new String[2], EraRules.competitionScope("no-such-competition"));
    }

    @Test
    void anItalyOnlyEventDoesNotReachAnEnglishMatch() throws IOException {
        EraRules.testLoaded = withScopedEvents();
        assertFalse(EraRules.at(DAY, "football-league").appliedEvents().contains(ITALY_ONLY), "English league");
        assertFalse(EraRules.at(DAY, "fa-cup").appliedEvents().contains(ITALY_ONLY), "English cup");
        assertFalse(EraRules.at(DAY, (String) null).appliedEvents().contains(ITALY_ONLY),
                "no competition, no country: no country-scoped rule");
        assertFalse(EraRules.at(DAY, "football-league-second").appliedEvents().contains(ITALY_ONLY),
                "an id without a record: no country-scoped rule");
        assertTrue(EraRules.at(DAY, "italy", null).appliedEvents().contains(ITALY_ONLY), "an Italian read");
        assertEquals(10, EraRules.at(DAY, "italy", null).getInt("rules.restartDistanceYd"));
        assertFalse(EraRules.at(DAY.withYear(1950), "italy", null).appliedEvents().contains(ITALY_ONLY),
                "not before its date");
    }

    @Test
    void theLeagueFamilyReachesTheThirdDivisions() throws IOException {
        EraRules.testLoaded = withScopedEvents();
        for (String id : List.of("football-league", "football-league-third", "football-league-third-north",
                "football-league-third-south")) {
            assertTrue(EraRules.at(DAY, id).appliedEvents().contains(LEAGUE_ONLY), id);
            assertEquals("TEST", EraRules.at(DAY, id).getString("rules.penaltyArea"), id);
        }
        for (String id : List.of("fa-cup", "scottish-league", "scottish-cup")) {
            assertFalse(EraRules.at(DAY, id).appliedEvents().contains(LEAGUE_ONLY), id);
        }
    }

    @Test
    void theShippedNumberedShirtsReachTheThirdDivisionSouth() {
        LocalDate day = LocalDate.of(1946, 9, 7);
        assertTrue(EraRules.at(day, "football-league-third-south").appliedEvents()
                .contains("league-1939-numbered-shirts"));
        assertFalse(EraRules.at(day, "fa-cup").appliedEvents().contains("league-1939-numbered-shirts"));
    }

    @Test
    void theProfileKeepsTheOldUnfilteredNullOnItsThreeArgumentRead() throws IOException {
        EraProfile p = withScopedEvents();
        assertTrue(p.at(DAY, null, null).appliedEvents().contains(ITALY_ONLY), "tools and history keep it");
        assertFalse(p.scoped(DAY, null, null, null).appliedEvents().contains(ITALY_ONLY));
        assertTrue(p.scoped(DAY, null, null, null).appliedEvents().contains(LEAGUE_ONLY),
                "a null competition is not filtered");
    }

    /** No match path reads the unscoped {@code EraRules.at(date)} (substitutes and every country rule go scoped). */
    @Test
    void noMatchPathCallsTheUnscopedRead() throws IOException {
        Path root = Paths.get("src/main/java/com/rndmodgames/futtoboru");
        List<String> offenders = new ArrayList<>();
        for (String dir : List.of("engine/simulation", "engine/injuries", "match")) {
            Path d = root.resolve(dir);
            if (!Files.isDirectory(d)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(d)) {
                for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) {
                    String src = Files.readString(f);
                    if (hasUnscopedCall(src)) {
                        offenders.add(root.relativize(f).toString());
                    }
                }
            }
        }
        assertTrue(Files.isDirectory(root.resolve("engine/simulation")), "run from futtoboru-core");
        assertTrue(offenders.isEmpty(), "unscoped EraRules.at(date) in match code: " + offenders);
    }

    /** True when the source calls {@code EraRules.at(...)} with one argument (no top-level comma). */
    static boolean hasUnscopedCall(String src) {
        String needle = "EraRules.at(";
        for (int i = src.indexOf(needle); i >= 0; i = src.indexOf(needle, i + 1)) {
            int depth = 1;
            boolean comma = false;
            int j = i + needle.length();
            for (; j < src.length() && depth > 0; j++) {
                char c = src.charAt(j);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (c == ',' && depth == 1) {
                    comma = true;
                }
            }
            if (!comma) {
                return true;
            }
        }
        return false;
    }

    @Test
    void theGuardSeesOneArgumentCalls() {
        assertTrue(hasUnscopedCall("x = EraRules.at(date);"));
        assertTrue(hasUnscopedCall("x = EraRules.at(m.getDate().toLocalDate());"));
        assertFalse(hasUnscopedCall("x = EraRules.at(date, competition);"));
        assertFalse(hasUnscopedCall("x = EraRules.at(f(a, b), c);"));
    }
}
