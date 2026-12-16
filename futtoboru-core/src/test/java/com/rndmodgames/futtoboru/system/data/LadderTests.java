package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * MGR-01 (D73, MANAGER_CAREER §2-§5): {@code roles/ladder.json} loads through the GameData spec, {@link Ladder} gives
 * the rung and the words by country and date, and a malformed ladder is refused with validate.py's messages.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class LadderTests {

    private static final String LADDER = "[{\"id\": \"ladder\", \"rungs\": ["
            + "{\"id\": \"secretary\", \"rank\": 1, \"name\": \"Secretary\", \"powers\": " + powers("committee") + "},"
            + "{\"id\": \"manager\", \"rank\": 3, \"name\": \"Manager\", \"powers\": " + powers("top-post") + "}],"
            + " \"posts\": [{\"id\": \"trainer\", \"name\": \"Trainer\"},"
            + " {\"id\": \"physio\", \"name\": \"Physio\", \"coveredBy\": \"trainer\"}],"
            + " \"countries\": [{\"country\": \"argentina\","
            + " \"rungs\": [{\"of\": \"secretary\", \"from\": \"1891\", \"confidence\": \"placeholder\", \"sources\": []},"
            + " {\"of\": \"manager\", \"from\": \"1931-06\", \"confidence\": \"placeholder\", \"sources\": []}],"
            + " \"posts\": [{\"of\": \"physio\", \"from\": \"1950\", \"confidence\": \"placeholder\", \"sources\": []}],"
            + " \"labels\": [{\"of\": \"secretary\", \"label\": \"Secretary\", \"native\": \"secretario\"},"
            + " {\"of\": \"manager\", \"label\": \"Coach\", \"native\": \"entrenador\"},"
            + " {\"of\": \"manager\", \"label\": \"Technical director\", \"native\": \"director técnico\","
            + " \"from\": \"1950\"}]}],"
            + " \"confidence\": \"placeholder\", \"sources\": []}]";

    private static String powers(String holder) {
        StringBuilder b = new StringBuilder("[");
        for (String p : Ladder.POWERS) {
            b.append(b.length() > 1 ? "," : "").append("{\"power\": \"").append(p).append("\", \"holder\": \"")
                    .append(holder).append("\"}");
        }
        return b.append("]").toString();
    }

    private static Ladder parse(String json) {
        JsonValue v = new JsonReader().parse(json);
        return Ladder.parse(Arrays.asList(v.child));
    }

    /** The shipped pack with this ladder file. */
    private static GameData shippedWith(String ladder) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/roles/ladder.json") ? ladder : base.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private static Ladder shipped() {
        String text = new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json");
        return Ladder.parse(Arrays.asList(new JsonReader().parse(text).child));
    }

    @Test
    void rungByDatePerCountry() {
        Ladder l = shipped();
        assertNull(l.rungAt("england", LocalDate.of(1860, 1, 1)), "before the first secretary");
        assertEquals("secretary", l.rungAt("england", LocalDate.of(1883, 6, 1)));
        assertEquals("secretary-manager", l.rungAt("england", LocalDate.of(1888, 9, 8)), "Lockett at Stoke, 1884");
        assertEquals("manager", l.rungAt("england", LocalDate.of(1965, 8, 21)));
        assertEquals("secretary", l.rungAt("scotland", LocalDate.of(1890, 8, 16)));
        assertEquals("secretary-manager", l.rungAt("scotland", LocalDate.of(1900, 1, 1)));
        assertEquals("secretary", l.rungAt("argentina", LocalDate.of(1893, 4, 1)));
        assertEquals("manager", l.rungAt("argentina", LocalDate.of(1931, 6, 1)), "no secretary-manager rung");
        assertNull(l.rungFrom("argentina", "secretary-manager"));
        assertNull(l.rungAt("italy", LocalDate.of(1965, 1, 1)), "no row yet");
        assertTrue(l.countries().containsAll(Arrays.asList("england", "scotland", "wales", "ireland", "argentina")));
    }

    @Test
    void bodiesByCountryAndDate() {
        Ladder l = shipped();
        assertEquals("members-committee", l.bodyAt("england", LocalDate.of(1888, 9, 8)));
        assertEquals("board", l.bodyAt("england", LocalDate.of(1900, 1, 1)));
        assertEquals("comision-directiva", l.bodyAt("argentina", LocalDate.of(1893, 4, 1)));
        assertNull(l.bodyAt("england", LocalDate.of(1860, 1, 1)), "before the first body");
        assertNull(l.bodyAt("italy", LocalDate.of(1965, 1, 1)), "no row yet");
        String bad = LADDER.replace("\"labels\": [", "\"bodies\": [{\"of\": \"soviet\", \"from\": \"1891\","
                + " \"confidence\": \"placeholder\", \"sources\": []}], \"labels\": [");
        assertTrue(shippedWith(bad).getReport().errorsText().contains("`soviet` is not one of"));
    }

    @Test
    void labelsPerCountryAndDate() {
        Ladder l = shipped();
        assertEquals("Secretary-manager", l.label("england", "secretary-manager", LocalDate.of(1890, 1, 1)));
        assertEquals("Coach", l.label("argentina", "manager", LocalDate.of(1935, 1, 1)));
        assertEquals("entrenador", l.nativeLabel("argentina", "manager", LocalDate.of(1935, 1, 1)));
        assertEquals("Technical director", l.label("argentina", "manager", LocalDate.of(1965, 1, 1)));
        assertEquals("director técnico", l.nativeLabel("argentina", "manager", LocalDate.of(1965, 1, 1)));
        assertNull(l.nativeLabel("england", "manager", LocalDate.of(1965, 1, 1)));
        assertEquals("Manager", l.label("italy", "manager", LocalDate.of(1965, 1, 1)), "falls back to the rung's name");
        assertEquals("Physio", l.label("italy", "physio", LocalDate.of(1965, 1, 1)), "falls back to the post's name");
    }

    @Test
    void powersAndPosts() {
        Ladder l = shipped();
        assertEquals("committee", l.holder("secretary", "select"));
        assertEquals("top-post", l.power("secretary", "select").proposer());
        assertEquals("top-post", l.power("secretary-manager", "select").or(), "club by club");
        assertEquals("top-post", l.holder("manager", "select"));
        assertEquals("committee", l.holder("manager", "fee"));
        assertEquals("top-post", l.holder("manager", "staff"));
        for (String rung : Ladder.RUNGS) {
            assertEquals(Ladder.POWERS, l.rung(rung).powers().keySet(), rung);
        }
        assertFalse(l.postOpen("england", "physio", LocalDate.of(1888, 9, 8)));
        assertTrue(l.postOpen("england", "trainer", LocalDate.of(1888, 9, 8)));
        assertTrue(l.postOpen("england", "physio", LocalDate.of(1965, 8, 21)));
        assertEquals("trainer", l.post("physio").coveredBy());
        assertEquals(List.of("trainer", "scout"), l.postsOpen("england", LocalDate.of(1900, 1, 1)));
    }

    @Test
    void parsedExampleAndDatesOfPartialPrecision() {
        Ladder l = parse(LADDER);
        assertEquals("secretary", l.rungAt("argentina", LocalDate.of(1931, 5, 31)));
        assertEquals("manager", l.rungAt("argentina", LocalDate.of(1931, 6, 1)), "yyyy-mm = its first day");
        assertEquals(LocalDate.of(1891, 1, 1), l.rungFrom("argentina", "secretary"));
        assertEquals(3, l.rung("manager").rank());
    }

    @Test
    void theShippedLadderAndTheExampleLoad() {
        GameData data = shippedWith(LADDER);
        assertEquals("", data.getReport().errorsText());
        Ladder l = Ladder.of(data);
        assertEquals("Coach", l.label("argentina", "manager", LocalDate.of(1940, 1, 1)));
        assertEquals(1, data.records("role_ladder", null).size());
    }

    @Test
    void aMalformedLadderIsRefused() {
        String bad = LADDER.replace("{\"power\": \"fee\", \"holder\": \"committee\"},", "")
                .replace("\"from\": \"1931-06\"", "\"from\": \"1880\"")
                .replace("{\"of\": \"physio\", \"from\": \"1950\", \"confidence\": \"placeholder\", \"sources\": []}",
                        "{\"of\": \"masseur\", \"from\": \"1950\", \"confidence\": \"high\", \"sources\": []}")
                .replace("{\"of\": \"secretary\", \"label\": \"Secretary\", \"native\": \"secretario\"},", "")
                .replace("\"name\": \"Physio\", \"coveredBy\": \"trainer\"", "\"name\": \"Physio\", \"coveredBy\": \"physio\"");
        // the record rules GameData runs after the field specs (a full load is ~1.5 s; the spec wiring is above)
        JsonValue ladder = new JsonReader().parse(bad).child;
        DataReport report = new DataReport();
        Ladder.check("role_ladder", ladder, "ladder", report);
        for (JsonValue r = ladder.get("rungs").child; r != null; r = r.next) {
            Ladder.check("ladder_rung", r, "rung", report);
        }
        Ladder.check("ladder_country", ladder.get("countries").child, "country", report);
        String errors = report.errorsText();
        for (String expected : new String[] { "rung `secretary` has no holder for power `fee`",
                "`manager` (1880) comes before `secretary` (1891)", "`masseur` is not one of",
                "only an `estimate` or `placeholder` may have no source", "rung `secretary` has no undated label",
                "post `physio` covers itself" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    @Test
    void clubRungsAreReadAndChecked() {
        String clubs = ", \"clubs\": [{\"club\": \"alumni\", \"select\": \"top-post\", \"rungs\": [{\"of\": \"manager\","
                + " \"from\": \"1935\", \"confidence\": \"placeholder\", \"sources\": []}]}]}]";
        Ladder l = parse(LADDER.replace("\"1950\"}]}],", "\"1950\"}]" + clubs + ","));
        assertEquals(LocalDate.of(1935, 1, 1), l.clubFrom("argentina", "alumni", "manager"));
        assertNull(l.clubFrom("argentina", "alumni", "secretary"));
        assertEquals("top-post", l.clubSelect("argentina", "alumni"));
        assertNull(l.clubSelect("argentina", "lomas"));
        assertEquals(LocalDate.of(1885, 8, 1), shipped().clubFrom("england", "wolverhampton-wanderers",
                "secretary-manager"));

        String bad = ", \"clubs\": [{\"club\": \"alumni\", \"select\": \"captain\", \"rungs\": ["
                + "{\"of\": \"manager\", \"from\": \"1920\", \"confidence\": \"high\", \"sources\": []},"
                + "{\"of\": \"secretary\", \"from\": \"1940\", \"confidence\": \"placeholder\", \"sources\": []}]},"
                + " {\"club\": \"alumni\", \"rungs\": [{\"of\": \"chairman\", \"from\": \"1940\"}]}]}]";
        JsonValue ladder = new JsonReader().parse(LADDER.replace("\"1950\"}]}],", "\"1950\"}]" + bad + ",")).child;
        DataReport report = new DataReport();
        Ladder.check("ladder_country", ladder.get("countries").child, "country", report);
        String errors = report.errorsText();
        for (String expected : new String[] { "club `alumni` listed twice", "`captain` is not `committee` or",
                "1920 is before the country's `manager` (1931-06)", "`manager` (1920) comes before `secretary` (1940)",
                "only an `estimate` or `placeholder` may have no source", "`chairman` is not one of" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }
}
