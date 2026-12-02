package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchVoices.Goal;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Input;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Line;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Side;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/** MD-01g: the reporter's and the crowd's lines: deterministic, every trigger, no raw keys, nothing invented. */
class MatchVoicesTests {

    private static final String[] BUNDLES = { "BaseBundle_en_us", "BaseBundle_en_uk", "BaseBundle_sp_sp",
            "BaseBundle_sp_la" };
    private static final Map<String, Properties> bundles = new LinkedHashMap<>();
    private static final Pattern RAW = Pattern.compile("voices_|\\{\\d+\\}|null");

    @BeforeAll
    static void loadBundles() throws IOException {
        for (String name : BUNDLES) {
            Properties p = new Properties();
            try (InputStream in = MatchVoicesTests.class.getResourceAsStream("/mods/language/" + name + ".properties")) {
                assertNotNull(in, name);
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            bundles.put(name, p);
        }
    }

    private static Properties english() {
        return bundles.get("BaseBundle_en_us");
    }

    private static List<Line> lines(Input in) {
        Properties p = english();
        return MatchVoices.lines(in, k -> p.getProperty(k, k));
    }

    private static Input match(String key, List<Goal> goals, int surface, double wet, int gate, int capacity,
            boolean derby) {
        int last = goals.stream().mapToInt(Goal::minute).max().orElse(0);
        return new Input(key, "Preston North End", "Everton", goals, Math.max(90, last), surface, wet, gate, capacity,
                derby);
    }

    private static Input typical(String key) {
        return match(key, List.of(new Goal(12, true, "Goodall", 2), new Goal(40, false, "Farmer", 1),
                new Goal(67, true, "Ross", 5)), Surface.WET.ordinal(), PitchConditions.RAIN, 7000, 12000, true);
    }

    private static long count(List<Line> lines, Voice voice) {
        return lines.stream().filter(l -> l.voice() == voice).count();
    }

    private static boolean anyFrom(List<Line> lines, String token) {
        Properties p = english();
        int n = MatchVoices.VARIANTS.get(token);
        for (Line l : lines) {
            for (int i = 1; i <= n; i++) {
                String template = p.getProperty("voices_" + token + "_" + i);
                if (matches(template, l.text())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** the template with its placeholders as wildcards matches the line */
    private static boolean matches(String template, String text) {
        String[] parts = template.split("\\{\\d+\\}", -1);
        StringBuilder re = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                re.append(".*");
            }
            re.append(Pattern.quote(parts[i]));
        }
        return text.matches(re.toString());
    }

    @Test
    void theSameMatchReadsTheSame() {
        assertEquals(lines(typical("42")), lines(typical("42")));
        // the variants hang on the match: across many matches the opening lines differ
        List<String> openings = new ArrayList<>();
        for (int k = 0; k < 20; k++) {
            openings.add(lines(typical("m" + k)).get(0).text());
        }
        assertTrue(openings.stream().distinct().count() > 1, "variants never change: " + openings);
    }

    @Test
    void linesComeInMinuteOrderAndEndAtTheWhistle() {
        List<Line> lines = lines(typical("7"));
        for (int i = 1; i < lines.size(); i++) {
            assertTrue(lines.get(i - 1).minute() <= lines.get(i).minute(), lines.toString());
        }
        Line last = lines.get(lines.size() - 1);
        assertEquals(90, last.minute());
        assertEquals(6, count(lines, Voice.REPORTER), "weather, three goals, half time, full time");
    }

    @Test
    void everyGoalIsToldByTheReporterAndAnsweredByTheCrowd() {
        List<Line> lines = lines(typical("3"));
        List<Line> goals = lines.stream().filter(l -> l.voice() == Voice.REPORTER && l.side() != Side.NONE).toList();
        assertEquals(3, goals.size());
        assertEquals(Side.HOME, goals.get(0).side());
        assertEquals(12, goals.get(0).minute());
        assertTrue(goals.get(0).text().contains("Goodall"), goals.get(0).text());
        assertTrue(goals.get(0).text().contains("1 - 0"), goals.get(0).text());
        assertEquals(Side.AWAY, goals.get(1).side());
        assertTrue(goals.get(1).text().contains("1 - 1"), goals.get(1).text());
        assertTrue(goals.get(2).text().contains("2 - 1"), goals.get(2).text());
        long cheers = lines.stream().filter(l -> l.voice() == Voice.CROWD && l.side() != Side.NONE).count();
        assertEquals(3, cheers);
        assertTrue(anyFrom(lines, "crowd_away_goal"));
        assertTrue(anyFrom(lines, "crowd_favourite"), "Ross (tier 5) is hailed by name");
        assertTrue(anyFrom(lines, "crowd_home_goal"), "Goodall (tier 2) gets the plain cheer");
    }

    @Test
    void eachWeatherHasItsLineAndUnknownHasNone() {
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.FROZEN.ordinal(), 0, 0, 0, false)), "weather_frozen"));
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.MUDDY.ordinal(), 0.8, 0, 0, false)), "weather_muddy"));
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.WET.ordinal(), PitchConditions.RAIN, 0, 0, false)),
                "weather_rain"));
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.WET.ordinal(), PitchConditions.DRIZZLE, 0, 0, false)),
                "weather_wet"));
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.DRY.ordinal(), PitchConditions.DRIZZLE, 0, 0, false)),
                "weather_drizzle"));
        assertTrue(anyFrom(lines(match("w", List.of(), Surface.DRY.ordinal(), 0, 0, 0, false)), "weather_fine"));
        List<Line> none = lines(match("w", List.of(), -1, 0, 0, 0, false));
        assertFalse(none.stream().anyMatch(l -> l.minute() == 0), "no weather, no gate, no derby: " + none);
    }

    @Test
    void theGateAndTheDerbySpeakAtKickOff() {
        assertEquals("crowd_gate_thin", MatchVoices.gateToken(800, 0));
        assertEquals("crowd_gate_fair", MatchVoices.gateToken(3000, 10000));
        assertEquals("crowd_gate_great", MatchVoices.gateToken(9000, 20000));
        assertEquals("crowd_gate_packed", MatchVoices.gateToken(4600, 5000));
        assertEquals(null, MatchVoices.gateToken(0, 5000));
        List<Line> derby = lines(match("d", List.of(), -1, 0, 9000, 20000, true));
        assertTrue(anyFrom(derby, "crowd_gate_great"));
        assertTrue(anyFrom(derby, "crowd_derby"));
        assertFalse(anyFrom(lines(match("d", List.of(), -1, 0, 9000, 20000, false)), "crowd_derby"));
    }

    @Test
    void halfAndFullTimeFollowTheScore() {
        List<Line> goalless = lines(match("g", List.of(), -1, 0, 0, 0, false));
        assertTrue(anyFrom(goalless, "half_goalless"));
        assertTrue(anyFrom(goalless, "full_goalless"));
        assertTrue(anyFrom(goalless, "crowd_full_draw"));
        assertTrue(anyFrom(goalless, "crowd_restless"), "thirty quiet minutes make the ropes restless");
        assertEquals(List.of(30, 75), goalless.stream().filter(l -> anyFrom(List.of(l), "crowd_restless"))
                .map(Line::minute).toList(), "one per quiet spell, inside its half");

        List<Line> typical = lines(typical("h"));
        assertTrue(anyFrom(typical, "half_level"), "1 - 1 at the interval");
        assertTrue(anyFrom(typical, "full_win"));
        assertTrue(anyFrom(typical, "crowd_full_home"));
        // MD-01h: the change-of-ends mark first, then the reporter's half-time line
        List<Line> half = typical.stream().filter(l -> l.minute() == 45).toList();
        assertEquals(Voice.INTERVAL, half.get(0).voice());
        assertEquals(Voice.REPORTER, half.get(1).voice());

        List<Line> away = lines(match("a", List.of(new Goal(20, false, "Farmer", 0), new Goal(30, false, "Chadwick",
                0)), -1, 0, 0, 0, false));
        assertTrue(anyFrom(away, "half_lead"));
        assertTrue(away.stream().anyMatch(l -> l.minute() == 45 && l.text().contains("Everton")
                && l.text().contains("2")), "the leader and the score at the interval: " + away);
        assertTrue(anyFrom(away, "crowd_full_away"));
    }

    @Test
    void aLateHomeGoalThatDecidesIsGreetedAsLateAndAnUnknownScorerIsNotNamed() {
        List<Line> late = lines(match("l", List.of(new Goal(85, true, "Dewhurst", 0)), -1, 0, 0, 0, false));
        assertTrue(anyFrom(late, "crowd_late"));
        assertFalse(anyFrom(late, "crowd_home_goal"));
        List<Line> unknown = lines(match("u", List.of(new Goal(50, false, null, -1)), -1, 0, 0, 0, false));
        assertTrue(anyFrom(unknown, "goal_unknown"));
        assertTrue(unknown.stream().noneMatch(l -> l.text().contains("null")));
    }

    @Test
    void neverAShotASaveOrPossession() {
        for (int k = 0; k < 30; k++) {
            for (Line l : lines(typical("s" + k))) {
                String t = l.text().toLowerCase();
                assertFalse(t.contains("shot") || t.contains("save") || t.contains("possession"), l.text());
            }
        }
    }

    @Test
    void noRawKeysInAnyLanguage() {
        for (Map.Entry<String, Properties> b : bundles.entrySet()) {
            for (String key : MatchVoices.keys()) {
                assertNotNull(b.getValue().getProperty(key), b.getKey() + " lacks " + key);
            }
            Properties p = b.getValue();
            for (int k = 0; k < 10; k++) {
                for (Line l : MatchVoices.lines(typical("r" + k), key -> p.getProperty(key, key))) {
                    assertFalse(RAW.matcher(l.text()).find(), b.getKey() + ": " + l.text());
                }
            }
        }
    }

    @Test
    void noVariantTwiceInARowForTheSameKind() {
        List<Goal> goals = new ArrayList<>();
        for (int m = 5; m <= 85; m += 10) {
            goals.add(new Goal(m, true, "Goodall", 0));
        }
        List<Line> lines = lines(match("rout", goals, -1, 0, 0, 0, false));
        List<String> goalLines = lines.stream().filter(l -> l.voice() == Voice.REPORTER && l.side() == Side.HOME)
                .map(l -> l.text().replaceAll("\\d+ - \\d+", "")).toList();
        for (int i = 1; i < goalLines.size(); i++) {
            assertNotEquals(goalLines.get(i - 1), goalLines.get(i));
        }
    }
}
