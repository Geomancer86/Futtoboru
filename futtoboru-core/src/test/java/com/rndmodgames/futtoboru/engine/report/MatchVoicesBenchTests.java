package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Bench;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Goal;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Hurt;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Input;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Line;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Orders;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Side;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * MD-01h: the change of ends, the captain and the trainer at the interval and at the whistle: they speak at 45 and at
 * full time, read the same for the same match, show no raw key in any bundle, and answer an injury, the orders, the
 * why codes and the word to the men. The reporter and the crowd are untouched by them.
 */
class MatchVoicesBenchTests {

    private static final String[] BUNDLES = { "BaseBundle_en_us", "BaseBundle_en_uk", "BaseBundle_sp_sp",
            "BaseBundle_sp_la" };
    private static final Map<String, Properties> bundles = new LinkedHashMap<>();
    private static final Pattern RAW = Pattern.compile("voices_|\\{\\d+\\}|null");

    @BeforeAll
    static void loadBundles() throws IOException {
        for (String name : BUNDLES) {
            Properties p = new Properties();
            try (InputStream in = MatchVoicesBenchTests.class
                    .getResourceAsStream("/mods/language/" + name + ".properties")) {
                assertNotNull(in, name);
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            bundles.put(name, p);
        }
    }

    private static List<Line> lines(Input in, Properties p) {
        return MatchVoices.lines(in, k -> p.getProperty(k, k));
    }

    private static List<Line> lines(Input in) {
        return lines(in, bundles.get("BaseBundle_en_us"));
    }

    private static Input match(String key, Bench bench) {
        return new Input(key, "Preston North End", "Everton", List.of(new Goal(12, true, "Goodall", 2),
                new Goal(40, false, "Farmer", 1), new Goal(67, true, "Dewhurst", 1)), 90, Surface.DRY.ordinal(), 0,
                5000, 10000, false, bench);
    }

    private static Bench bench(List<String> why, Orders orders, String word, List<Hurt> hurt) {
        return new Bench(true, "Ross", why, orders, word, hurt);
    }

    private static Bench plain() {
        return bench(List.of(), Orders.NONE, null, List.of());
    }

    private static List<Line> at(List<Line> lines, int minute, Voice voice) {
        return lines.stream().filter(l -> l.minute() == minute && l.voice() == voice).collect(Collectors.toList());
    }

    /** the line was written from one of the token's variants */
    private static boolean from(String token, String text) {
        Properties p = bundles.get("BaseBundle_en_us");
        int n = MatchVoices.VARIANTS.get(token);
        for (int i = 1; i <= n; i++) {
            String template = p.getProperty("voices_" + token + "_" + i);
            assertNotNull(template, token + "_" + i);
            String[] parts = template.split("\\{\\d+\\}", -1);
            StringBuilder re = new StringBuilder();
            for (int j = 0; j < parts.length; j++) {
                if (j > 0) {
                    re.append(".*");
                }
                re.append(Pattern.quote(parts[j]));
            }
            if (text.matches(re + ".*")) {
                return true;
            }
        }
        return false;
    }

    @Test
    void theCaptainAndTheTrainerSpeakAtTheIntervalAndAtTheWhistle() {
        List<Line> lines = lines(match("1", plain()));
        List<Line> ends = at(lines, 45, Voice.INTERVAL);
        assertEquals(1, ends.size(), lines.toString());
        assertTrue(ends.get(0).text().contains("1") && ends.get(0).text().contains("Everton"), ends.toString());
        assertEquals(2, at(lines, 45, Voice.CAPTAIN).size(), "his reading of it and of his orders");
        assertEquals(1, at(lines, 45, Voice.TRAINER).size());
        assertEquals(1, at(lines, 90, Voice.CAPTAIN).size());
        assertEquals(1, at(lines, 90, Voice.TRAINER).size());
        assertTrue(at(lines, 45, Voice.CAPTAIN).get(0).text().startsWith("Ross: "));
        assertEquals(Side.HOME, at(lines, 45, Voice.CAPTAIN).get(0).side(), "the side's chip");
        // the order inside the interval: the mark, the reporter, the captain, the trainer
        List<Voice> half = lines.stream().filter(l -> l.minute() == 45).map(Line::voice).collect(Collectors.toList());
        assertEquals(List.of(Voice.INTERVAL, Voice.REPORTER, Voice.CAPTAIN, Voice.CAPTAIN, Voice.TRAINER), half);
        // full time closes with the captain, then the trainer
        Line last = lines.get(lines.size() - 1);
        assertEquals(Voice.TRAINER, last.voice());
        assertEquals(Voice.CAPTAIN, lines.get(lines.size() - 2).voice());
        // 1 - 1 at the break, 2 - 1 at the end: level, then a win
        assertTrue(from("cap_half_level", at(lines, 45, Voice.CAPTAIN).get(0).text()));
        assertTrue(from("cap_full_win", at(lines, 90, Voice.CAPTAIN).get(0).text()));
    }

    @Test
    void theSameMatchReadsTheSameAndNothingElseChanges() {
        Bench b = bench(List.of("short:1", MatchWhy.JADED), Orders.KEPT, DressingRoomWord.TOWN,
                List.of(new Hurt(30, "Holt", InjuryKind.CARRIED_OFF, null, 21)));
        assertEquals(lines(match("42", b)), lines(match("42", b)));
        // the reporter and the crowd read exactly as without the bench (no draw, no change to the rest)
        List<Line> without = lines(match("42", null));
        List<Line> with = lines(match("42", b)).stream()
                .filter(l -> l.voice() != Voice.CAPTAIN && l.voice() != Voice.TRAINER).collect(Collectors.toList());
        assertEquals(without, with);
        assertTrue(at(without, 45, Voice.CAPTAIN).isEmpty() && at(without, 90, Voice.TRAINER).isEmpty(),
                "no bench: no captain, no trainer");
    }

    @Test
    void noRawKeysInAnyBundleForEveryLine() {
        List<Bench> benches = List.of(plain(),
                bench(List.of("short:2"), Orders.CHANGED, DressingRoomWord.STEADY,
                        List.of(new Hurt(10, null, InjuryKind.KNOCK, null, 0))),
                bench(List.of("out_of_position:3"), Orders.KEPT, DressingRoomWord.MORE,
                        List.of(new Hurt(20, "Holt", InjuryKind.CARRIED_OFF, 40, 5))),
                bench(List.of(MatchWhy.STRONGER), Orders.NONE, DressingRoomWord.TOWN,
                        List.of(new Hurt(44, "Holt", InjuryKind.PASSENGER, null, 30))),
                bench(List.of(MatchWhy.WEAKER), Orders.NONE, null, List.of()),
                bench(List.of("regular_missing:Graham"), Orders.NONE, null, List.of()),
                bench(List.of(MatchWhy.BOLD_SHAPE), Orders.NONE, null, List.of()),
                bench(List.of(MatchWhy.JADED, "short:1"), Orders.NONE, DressingRoomWord.NOTHING, List.of()),
                new Bench(false, null, List.of(), Orders.NONE, null, List.of()));
        for (Map.Entry<String, Properties> bundle : bundles.entrySet()) {
            for (Bench b : benches) {
                for (String key : new String[] { "1", "2", "x" }) {
                    for (Line l : lines(match(key, b), bundle.getValue())) {
                        assertFalse(RAW.matcher(l.text()).find(), bundle.getKey() + ": raw text '" + l.text() + "'");
                    }
                }
            }
            for (String k : MatchVoices.keys()) {
                assertNotNull(bundle.getValue().getProperty(k), bundle.getKey() + " misses " + k);
            }
        }
    }

    @Test
    void theTrainerAnswersAnInjury() {
        String fit = at(lines(match("5", plain())), 45, Voice.TRAINER).get(0).text();
        assertTrue(from("trainer_half_fit", fit), fit);
        List<Line> hurt = lines(match("5",
                bench(List.of(), Orders.NONE, null, List.of(new Hurt(30, "Holt", InjuryKind.CARRIED_OFF, null, 21)))));
        String half = at(hurt, 45, Voice.TRAINER).get(0).text();
        assertTrue(half.contains("Holt") && from("trainer_off", half), half);
        String full = at(hurt, 90, Voice.TRAINER).get(0).text();
        assertTrue(full.contains("Holt") && from("trainer_full_long", full), full);
        // back on before the break: a passenger now; a few days out at the end
        List<Line> back = lines(match("5",
                bench(List.of(), Orders.NONE, null, List.of(new Hurt(20, "Holt", InjuryKind.CARRIED_OFF, 35, 4)))));
        assertTrue(from("trainer_back", at(back, 45, Voice.TRAINER).get(0).text()));
        assertTrue(from("trainer_full_short", at(back, 90, Voice.TRAINER).get(0).text()));
        // hurt after the break: the trainer does not know it at half time, he speaks of it at the whistle
        List<Line> late = lines(match("5",
                bench(List.of(), Orders.NONE, null, List.of(new Hurt(70, "Holt", InjuryKind.PASSENGER, null, 7)))));
        assertFalse(at(late, 45, Voice.TRAINER).get(0).text().contains("Holt"));
        assertTrue(at(late, 90, Voice.TRAINER).get(0).text().contains("Holt"));
        // condition: a jaded eleven is tired at the break and spent at the end
        List<Line> tired = lines(match("5", bench(List.of(MatchWhy.JADED), Orders.NONE, null, List.of())));
        assertTrue(from("trainer_half_tired", at(tired, 45, Voice.TRAINER).get(0).text()));
        assertTrue(from("trainer_full_tired", at(tired, 90, Voice.TRAINER).get(0).text()));
    }

    @Test
    void theCaptainAnswersHisOrders() {
        String none = at(lines(match("9", bench(List.of(), Orders.NONE, null, List.of()))), 45, Voice.CAPTAIN).get(1)
                .text();
        String kept = at(lines(match("9", bench(List.of(), Orders.KEPT, null, List.of()))), 45, Voice.CAPTAIN).get(1)
                .text();
        String changed = at(lines(match("9", bench(List.of(), Orders.CHANGED, null, List.of()))), 45, Voice.CAPTAIN)
                .get(1).text();
        assertTrue(from("cap_orders_none", none), none);
        assertTrue(from("cap_orders_kept", kept), kept);
        assertTrue(from("cap_orders_changed", changed), changed);
        assertNotEquals(none, kept);
        assertNotEquals(kept, changed);
    }

    @Test
    void theCaptainSpeaksFromTheWhyCodesAndNamesTheWord() {
        List<Line> shortSide = lines(match("3", bench(List.of("short:1"), Orders.NONE, null, List.of())));
        String half = at(shortSide, 45, Voice.CAPTAIN).get(0).text();
        assertTrue(from("cap_half_short_one", half), half);
        String full = at(shortSide, 90, Voice.CAPTAIN).get(0).text();
        assertTrue(full.endsWith(bundles.get("BaseBundle_en_us").getProperty("voices_cap_why_short_one_1")), full);
        List<Line> missing = lines(match("3", bench(List.of("regular_missing:Graham"), Orders.NONE, null, List.of())));
        assertTrue(at(missing, 45, Voice.CAPTAIN).get(0).text().contains("Graham"));
        // the word to the men: named at the whistle when one was said, not for "nothing" or none
        List<Line> town = lines(match("3", bench(List.of(), Orders.NONE, DressingRoomWord.TOWN, List.of())));
        assertEquals(2, at(town, 90, Voice.CAPTAIN).size());
        assertTrue(from("cap_word_town", at(town, 90, Voice.CAPTAIN).get(1).text()));
        assertEquals(1, at(lines(match("3", bench(List.of(), Orders.NONE, DressingRoomWord.NOTHING, List.of()))), 90,
                Voice.CAPTAIN).size());
        // no captain: he says nothing, the trainer still does
        List<Line> nobody = lines(match("3", new Bench(true, null, List.of(), Orders.NONE, null, List.of())));
        assertTrue(at(nobody, 45, Voice.CAPTAIN).isEmpty());
        assertEquals(1, at(nobody, 45, Voice.TRAINER).size());
    }

    @Test
    void theBenchIsReadFromWhatTheMatchStored() {
        Club club = new Club("Preston North End");
        club.setId(1L);
        for (int i = 0; i < 11; i++) {
            Person person = new Person();
            person.setId(100L + i);
            person.setName("J.");
            person.setLastname(i == 4 ? "Ross" : i == 7 ? "Holt" : i == 9 ? "Graham" : "Man" + i);
            Player p = new Player();
            p.setId(10L + i);
            p.setPerson(person);
            club.getPlayers().add(p);
        }
        Match match = new Match();
        match.setId(77L);
        match.setHomeClubId(1L);
        match.setAwayClubId(2L);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < 11; i++) {
            sheet.setPlayerId(i, 10L + i);
        }
        sheet.setCaptainId(14L);
        sheet.recordOrders(77L);
        match.setHomeSheet(sheet);
        match.setHomeWhy(List.of("regular_missing:19", MatchWhy.JADED));
        match.setHomeWord(DressingRoomWord.MORE);
        match.getHomeInjuries().add(new MatchInjury(107L, InjuryKind.PASSENGER, 33, null, 6));

        Bench b = MatchVoices.benchOf(match, club, true);
        assertEquals("Ross", b.captain());
        assertEquals(Orders.KEPT, b.orders());
        assertEquals(List.of("regular_missing:Graham", MatchWhy.JADED), b.why());
        assertEquals(DressingRoomWord.MORE, b.word());
        assertEquals(List.of(new Hurt(33, "Holt", InjuryKind.PASSENGER, null, 6)), b.hurt());

        sheet.setStyle(ClubStyle.values()[(ClubStyle.COMBINATION.ordinal() + 1) % ClubStyle.values().length]);
        assertEquals(Orders.CHANGED, MatchVoices.benchOf(match, club, true).orders(), "the sheet changed after");
        match.setHomeSheet(null);
        Bench bare = MatchVoices.benchOf(match, club, true);
        assertNull(bare.captain());
        assertEquals(Orders.NONE, bare.orders());
    }
}
