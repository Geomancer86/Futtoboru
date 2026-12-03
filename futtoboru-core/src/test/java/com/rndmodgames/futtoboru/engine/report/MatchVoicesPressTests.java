package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Goal;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Hurt;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Injury;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Input;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Line;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Press;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Side;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * CMP-02: the reporter's period sentences of an instant match: each from a stored fact (goals and scorers, men carried
 * off, the why codes, the ground, the referee), deterministic, only added to the feed (every other line as before),
 * and never told for an ECS match (it tells its own play).
 */
class MatchVoicesPressTests {

    private static final String[] BUNDLES = { "BaseBundle_en_us", "BaseBundle_en_uk", "BaseBundle_sp_sp",
            "BaseBundle_sp_la" };
    private static final Map<String, Properties> bundles = new LinkedHashMap<>();
    private static final Pattern RAW = Pattern.compile("voices_|\\{\\d+\\}|null");
    /** words of play the instant result does not record: the press lines never tell them */
    private static final Pattern INVENTED = Pattern.compile("\\b(shot|shoots|save|saves|saved|keeper|post|bar|"
            + "corner|chance|header|cross|tiro|parada|poste|larguero|ocasion)\\b");

    @BeforeAll
    static void loadBundles() throws IOException {
        for (String name : BUNDLES) {
            Properties p = new Properties();
            try (InputStream in = MatchVoicesPressTests.class
                    .getResourceAsStream("/mods/language/" + name + ".properties")) {
                assertNotNull(in, name);
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            bundles.put(name, p);
        }
    }

    /** the English bundle, a press key shown as its token and its arguments ("press_down|Everton|10") */
    private static final Function<String, String> TAGGED = k -> k.startsWith("voices_press_")
            ? k.substring("voices_".length(), k.lastIndexOf('_')) + "|{0}|{1}|{2}|{3}"
            : bundles.get("BaseBundle_en_us").getProperty(k, k);

    private static Input match(String key, List<Goal> goals, int surface) {
        int last = goals.stream().mapToInt(Goal::minute).max().orElse(0);
        return new Input(key, "Preston", "Everton", goals, Math.max(90, last), surface, 0, 5000, 10000, false);
    }

    /** the press lines told (token and arguments), in feed order */
    private static List<String> press(Input in) {
        List<String> out = new ArrayList<>();
        for (Line l : MatchVoices.lines(in, TAGGED)) {
            if (l.text().startsWith("press_")) {
                out.add(l.minute() + " " + l.side() + " " + l.text().replaceAll("\\|\\{\\d\\}", ""));
            }
        }
        return out;
    }

    private static boolean has(List<String> lines, String part) {
        return lines.stream().anyMatch(l -> l.contains(part));
    }

    @Test
    void theGoalsPlaceInTheGameIsTold() {
        // Everton lead, Preston level, Goodall gets three and Preston turn it about and win from behind
        Input in = match("m1", List.of(new Goal(10, false, "Farmer", -1), new Goal(20, true, "Goodall", -1),
                new Goal(35, false, "Farmer", -1), new Goal(60, true, "Goodall", -1), new Goal(75, true, "Goodall", -1)),
                Surface.DRY.ordinal()).withPress(new Press(null, null, "Hartley"));
        List<String> lines = press(in);
        assertTrue(lines.contains("20 HOME press_equaliser|Preston|Everton|1|1"), lines.toString());
        assertTrue(lines.contains("35 AWAY press_brace|Farmer|Everton"), lines.toString());
        assertTrue(lines.contains("60 HOME press_equaliser|Preston|Everton|2|2"), lines.toString());
        assertTrue(lines.contains("75 HOME press_hattrick|Goodall|Preston"), lines.toString());
        assertTrue(lines.contains("90 HOME press_comeback|Preston|Everton"), lines.toString());
        assertTrue(lines.contains("90 NONE press_whistle|Hartley"), lines.toString());
        assertFalse(has(lines, "press_rout"), "a 3-2 is no rout");
    }

    @Test
    void aLeadTakenAfterTrailingIsTheGameTurnedAndARoutIsSaid() {
        Input turned = match("m2", List.of(new Goal(5, false, "Farmer", -1), new Goal(30, true, "Ross", -1),
                new Goal(70, true, "Dewhurst", -1)), Surface.DRY.ordinal()).withPress(new Press(null, null, null));
        List<String> lines = press(turned);
        assertTrue(lines.contains("70 HOME press_turned|Preston|Everton"), lines.toString());
        assertFalse(has(lines, "press_whistle"), "no referee known: no whistle line");

        Input rout = match("m3", List.of(new Goal(5, false, "Farmer", -1), new Goal(20, false, "Holt", -1),
                new Goal(50, false, "Chadwick", -1), new Goal(80, false, null, -1)), Surface.DRY.ordinal())
                .withPress(new Press(null, null, null));
        lines = press(rout);
        assertTrue(lines.contains("90 AWAY press_rout|Everton|Preston"), lines.toString());
        assertFalse(has(lines, "press_comeback") || has(lines, "press_brace"), lines.toString());
    }

    @Test
    void menCarriedOffLeaveTheSideShortAndOneBackOnIsTold() {
        Input in = match("m4", List.of(), Surface.MUDDY.ordinal())
                .withPress(new Press(List.of(MatchWhy.SHORT + ":1"), null, null))
                .withInjuries(List.of(new Injury(true, new Hurt(30, "Drummond", InjuryKind.CARRIED_OFF, null, 21)),
                        new Injury(false, new Hurt(20, "Holt", InjuryKind.CARRIED_OFF, 40, 3)),
                        new Injury(true, new Hurt(70, "Ross", InjuryKind.CARRIED_OFF, null, 7)),
                        new Injury(true, new Hurt(50, "Gordon", InjuryKind.PASSENGER, null, 0))));
        List<String> lines = press(in);
        assertTrue(has(lines, "HOME press_short|Preston|10"), "a man short from the start: " + lines);
        assertTrue(lines.contains("30 HOME press_down|Preston|9"), lines.toString());
        assertTrue(lines.contains("70 HOME press_down|Preston|8"), lines.toString());
        assertTrue(lines.contains("40 AWAY press_back|Holt|Everton"), lines.toString());
        assertFalse(has(lines, "Gordon"), "a passenger leaves no gap: " + lines);
        assertTrue(has(lines, "NONE press_ground_heavy"), "the muddy ground: " + lines);
    }

    @Test
    void theMoodLinesNeedAWhyCode() {
        List<Goal> goals = List.of(new Goal(60, false, "Farmer", -1), new Goal(80, false, "Holt", -1));
        // Everton won the second half, but with no why code the reporter does not say they pressed
        List<String> bare = press(match("m5", goals, Surface.DRY.ordinal()).withPress(new Press(null, null, null)));
        assertFalse(has(bare, "press_pressed") || has(bare, "press_jaded") || has(bare, "press_stronger"),
                bare.toString());
        // the stronger side that won the second half pressed; a tired side flags
        List<String> why = press(match("m5", goals, Surface.DRY.ordinal()).withPress(new Press(
                List.of(MatchWhy.WEAKER, MatchWhy.JADED), List.of(MatchWhy.STRONGER), null)));
        assertTrue(has(why, "AWAY press_stronger|Everton|Preston"), why.toString());
        assertTrue(has(why, "AWAY press_pressed|Everton|Preston"), why.toString());
        assertTrue(has(why, "HOME press_jaded|Preston"), why.toString());
        assertFalse(has(why, "HOME press_stronger") || has(why, "HOME press_pressed"), why.toString());
        // the stronger side that lost the second half did not press
        List<String> lost = press(match("m5", goals, Surface.DRY.ordinal()).withPress(new Press(
                List.of(MatchWhy.STRONGER), List.of(MatchWhy.WEAKER), null)));
        assertFalse(has(lost, "press_pressed"), lost.toString());
        // a missing regular is named; only the first telling code of a side opens
        List<String> missing = press(match("m6", List.of(), Surface.FROZEN.ordinal()).withPress(new Press(
                List.of(MatchWhy.REGULAR_MISSING + ":Ross", MatchWhy.GOOD_HEART), null, null)));
        assertTrue(has(missing, "HOME press_regular_missing|Preston|Ross"), missing.toString());
        assertFalse(has(missing, "press_good_heart"), missing.toString());
        assertTrue(has(missing, "press_ground_frozen"), missing.toString());
    }

    @Test
    void thePressLinesOnlyAddToTheFeedAndKeepOffTheIntervalMinute() {
        Input plain = match("m7", List.of(new Goal(12, true, "Goodall", 2), new Goal(40, false, "Farmer", 1),
                new Goal(67, true, "Ross", 5)), Surface.WET.ordinal())
                .withInjuries(List.of(new Injury(true, new Hurt(30, "Drummond", InjuryKind.CARRIED_OFF, null, 21))));
        Input pressed = plain.withPress(new Press(List.of(MatchWhy.JADED, MatchWhy.STRONGER),
                List.of(MatchWhy.WEAKER), "Hartley"));
        List<Line> before = MatchVoices.lines(plain, TAGGED);
        List<Line> after = MatchVoices.lines(pressed, TAGGED);
        assertTrue(after.size() > before.size());
        List<Line> rest = new ArrayList<>(after);
        rest.removeIf(l -> l.text().startsWith("press_"));
        assertEquals(before, rest, "every line of the feed as before, in the same order");
        for (Line l : after) {
            if (l.text().startsWith("press_")) {
                assertEquals(Voice.REPORTER, l.voice());
                assertFalse(l.key(), "period sentences are not key events");
                assertTrue(l.minute() != MatchVoices.HALF, "the interval minute keeps its own lines: " + l);
            }
        }
        assertEquals(MatchVoices.lines(pressed, TAGGED), MatchVoices.lines(pressed, TAGGED), "deterministic");
    }

    @Test
    void anEcsMatchGetsNoPressLines() {
        Input in = match("m8", List.of(new Goal(12, true, "Goodall", 2)), Surface.DRY.ordinal());
        List<Line> play = List.of(new Line(30, Voice.REPORTER, Side.HOME, "A shot from Goodall goes wide."));
        Input ecs = in.withPlay(play);
        assertEquals(MatchVoices.lines(ecs, TAGGED),
                MatchVoices.lines(ecs.withPress(new Press(List.of(MatchWhy.STRONGER), null, "Hartley")), TAGGED));
    }

    @Test
    void theVariantsVaryByMatchAndReadTheSameForOneMatch() {
        List<String> seen = new ArrayList<>();
        Properties en = bundles.get("BaseBundle_en_us");
        for (int i = 0; i < 40; i++) {
            Input in = match("v" + i, List.of(new Goal(20, true, "Goodall", -1), new Goal(50, false, "Farmer", -1)),
                    Surface.DRY.ordinal()).withPress(new Press(List.of(MatchWhy.GOOD_HEART), null, "Hartley"));
            List<Line> a = MatchVoices.lines(in, k -> en.getProperty(k, k));
            assertEquals(a, MatchVoices.lines(in, k -> en.getProperty(k, k)));
            for (Line l : a) {
                if (l.text().contains("Hartley") && l.voice() == Voice.REPORTER && !seen.contains(l.text())) {
                    seen.add(l.text());
                }
            }
        }
        assertEquals(3, seen.size(), "every whistle variant is used: " + seen);
    }

    @Test
    void everyBundleHasEveryPressLineWithItsArgumentsAndNoInventedPlay() {
        for (Map.Entry<String, Properties> b : bundles.entrySet()) {
            for (String t : MatchVoices.PRESS_TOKENS) {
                String first = b.getValue().getProperty("voices_press_" + t + "_1");
                for (int i = 1; i <= 3; i++) {
                    String key = "voices_press_" + t + "_" + i;
                    String v = b.getValue().getProperty(key);
                    assertNotNull(v, b.getKey() + " " + key);
                    assertFalse(v.isBlank(), b.getKey() + " " + key);
                    assertTrue(v.chars().allMatch(c -> c < 128), b.getKey() + " " + key + ": plain ASCII");
                    assertFalse(INVENTED.matcher(v.toLowerCase(Locale.ROOT)).find(),
                            b.getKey() + " " + key + " tells play the instant result did not record: " + v);
                    assertEquals(first.contains("{0}"), v.contains("{0}"), b.getKey() + " " + key);
                }
            }
            // a full feed in this language: no raw key, no unfilled argument
            Properties p = b.getValue();
            Input in = match("all", List.of(new Goal(10, false, "Farmer", -1), new Goal(20, true, "Goodall", -1),
                    new Goal(35, true, "Goodall", -1), new Goal(70, true, "Goodall", -1)), Surface.WET.ordinal())
                    .withPress(new Press(List.of(MatchWhy.SHORT + ":1", MatchWhy.JADED),
                            List.of(MatchWhy.BOLD_SHAPE), "Hartley"))
                    .withInjuries(List.of(new Injury(false, new Hurt(30, "Holt", InjuryKind.CARRIED_OFF, null, 9))));
            for (Line l : MatchVoices.lines(in, k -> p.getProperty(k, k))) {
                assertFalse(RAW.matcher(l.text()).find(), b.getKey() + ": " + l.text());
            }
        }
    }
}
