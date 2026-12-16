package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;

/**
 * C2-01 (D73, COMPETITIONS_V2 §2): {@code pyramids.json}, a competition's dated {@code format} / {@code table} /
 * {@code stages} blocks and {@code qualification.json} load through the GameData spec, and a malformed example is
 * refused with the same messages as {@code tools/data/validate.py}. C2-03 ships England's data; nothing reads it yet.
 */
@Tag("slow") // D111: 29 s, over the 2 s of a per-merge test
class CompetitionsV2SchemaTests {

    private static final String PYRAMID = "[{\"id\": \"england-fl\", \"name\": \"Football League\","
            + " \"body\": \"football-league\", \"country\": \"england\", \"levels\": ["
            + "{\"from\": \"1888-89\", \"level\": 1, \"divisions\": [\"football-league\"]},"
            + "{\"from\": \"1921-22\", \"until\": \"1957-58\", \"level\": 3,"
            + " \"divisions\": [\"football-league-third-north\", \"football-league-third-south\"]}],"
            + " \"links\": [{\"from\": \"1898-99\", \"upper\": 1, \"lower\": 3,"
            + " \"up\": [{\"kind\": \"auto\", \"perGroup\": 1}],"
            + " \"down\": [{\"kind\": \"auto\", \"count\": 2}, {\"kind\": \"assign\", \"by\": \"latitude\"}]},"
            + "{\"from\": \"1921-22\", \"lower\": 3,"
            + " \"exit\": [{\"kind\": \"reElection\", \"count\": 2, \"body\": \"football-league\"}]}],"
            + " \"sources\": [], \"confidence\": \"placeholder\"}]";
    private static final String QUALIFICATION = "[{\"to\": \"fa-cup\", \"from\": \"1888-89\", \"edges\": ["
            + "{\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"england-fl\", \"level\": 1, \"places\": [1, 2, 3]},"
            + "{\"source\": \"HOLDER\"}], \"fallback\": \"NEXT_PLACE\", \"sources\": [], \"confidence\": \"placeholder\"}]";
    private static final String CUP_BLOCKS = "\"format\": [{\"from\": \"1888-89\", \"entry\": {\"qualifyingRounds\": 4,"
            + " \"properClubs\": 32, \"exempt\": [{\"who\": \"previous-run\", \"round\": \"1\", \"count\": 16}]}}],"
            + " \"stages\": [{\"from\": \"1888-89\", \"kind\": \"knockout\", \"rounds\": \"Q1-SF\", \"legs\": 1,"
            + " \"tie\": [\"REPLAY:SWAP\", \"REPLAY:NEUTRAL*\"]},"
            + "{\"from\": \"1888-89\", \"kind\": \"knockout\", \"rounds\": \"F\", \"venue\": \"neutral\"}],";
    private static final String TABLE = "\"table\": [{\"from\": \"1888-89\", \"points\": [2, 1, 0],"
            + " \"order\": [\"POINTS\", \"GOAL_AVERAGE\"], \"tableTie\": {\"title\": \"ORDER\"}}],";

    /** The shipped pack with the given pyramids, qualification records and competition blocks. */
    private static GameData shippedWith(String pyramids, String qualification, String cupBlocks, String table) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("core/pyramids.json")) {
                    // C2-18b: the shipped scotland-sl stays (the Scottish League Cup's entry and structure name it)
                    JsonValue shippedPyramids = new JsonReader().parse(base.read(path));
                    for (JsonValue p = shippedPyramids.child; p != null; p = p.next) {
                        if ("scotland-sl".equals(p.getString("id", ""))) {
                            String example = pyramids.trim();
                            return example.substring(0, example.length() - 1) + ", " + p.toJson(OutputType.json)
                                    + "]";
                        }
                    }
                    return pyramids;
                }
                if (path.equals("core/qualification.json")) {
                    return qualification;
                }
                String text = base.read(path);
                if (path.equals("core/competitions.json")) {
                    return text.replaceFirst("\"id\": \"fa-cup\",", "\"id\": \"fa-cup\", " + cupBlocks)
                            .replaceFirst("\"id\": \"football-league\",", "\"id\": \"football-league\", " + table);
                }
                if (path.equals("core/ids.json")) {
                    // the example pyramid takes the file's live `next` number, as assign_ids.py would give it
                    Matcher m = Pattern.compile("\"next\": (\\d+)").matcher(text);
                    if (!m.find()) {
                        throw new IllegalStateException("core/ids.json has no next");
                    }
                    int next = Integer.parseInt(m.group(1));
                    return text.replace("\"pyramid\": {}", "\"pyramid\": {\"england-fl\": " + next + "}")
                            .replace(m.group(), "\"next\": " + (next + 1));
                }
                return text;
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

    @Test
    void theShippedEnglandDataLoads() {
        // C2-03: England 1888-1939 (pyramid, FA Cup 1888 format, its exemption edges); nothing reads it yet
        GameData shipped = GameData.loadDefault();
        assertEquals("", shipped.getReport().errorsText());
        // C2-17: the three national pyramids; more pyramids arrive as data (D80, D85 regional leagues), so no fixed count
        assertTrue(shipped.all(GameData.PYRAMID).size() >= 3, "C2-17: at least england-fl, scotland-sl, argentina-afa");
        for (String id : List.of("england-fl", "scotland-sl", "argentina-afa")) {
            assertNotNull(shipped.get(GameData.PYRAMID, id), "C2-17: pyramid " + id);
        }
        DataRecord fl = shipped.get(GameData.PYRAMID, "england-fl");
        assertEquals(6, fl.raw("levels").size); // C2-18a: the national Third and the Fourth from 1958-59
        // C2-13: FA Cup 1888-1926 and from 1927-28; C2-18a: League Cup and Charity Shield from 1965-66;
        // C2-18b: the Scottish League Cup from 1965-66; CONT-05: European Cup and CWC 1965-66; CONT-06: Fairs, Mitropa;
        // ER66-03/ER66-04: Fairs Cup 1967-68 and UEFA Cup 1971-72 rows; CONT-16a: Libertadores 1966 (season-1965 pack)
        assertEquals(31, shipped.records("qualification", null).size()); // re-pinned 2026-12-11: D85 regional rows (was 18 at ARG67-03)
        assertEquals(2, shipped.get(GameData.PYRAMID, "scotland-sl").raw("levels").size); // C2-18b: Second Division
        assertEquals("SF-F", shipped.get(GameData.COMPETITION, "fa-cup").raw("stages").child.next.getString("rounds"));
        DataRecord second = shipped.get(GameData.COMPETITION, "football-league-second");
        assertEquals("core", second.pack);
        assertEquals(700026, second.runtimeId(), "moved into core, the pack's number kept");
    }

    @Test
    void theExampleLoadsWithItsBlocks() {
        GameData data = shippedWith(PYRAMID, QUALIFICATION, CUP_BLOCKS, TABLE);
        assertEquals("", data.getReport().errorsText());
        DataRecord fl = data.get(GameData.PYRAMID, "england-fl");
        assertNotNull(fl);
        assertEquals("football-league", fl.str("body"));
        assertEquals("england", fl.ref("country"));
        assertTrue(fl.runtimeId() > 0);
        assertEquals(2, fl.raw("levels").size);
        // the example replaces core's file only; a season pack's own records (CONT-16a, season-1965) stay
        List<DataRecord> q = data.records("qualification", null).stream().filter(r -> "core".equals(r.pack)).toList();
        assertEquals(1, q.size());
        assertEquals("fa-cup", q.get(0).ref("to"));
        JsonValue stages = data.get(GameData.COMPETITION, "fa-cup").raw("stages");
        assertEquals(2, stages.size);
        assertEquals("Q1-SF", stages.child.getString("rounds"));
        JsonValue table = data.get(GameData.COMPETITION, "football-league").raw("table");
        assertEquals("GOAL_AVERAGE", table.child.get("order").child.next.asString());
    }

    @Test
    void aMalformedExampleIsRefused() {
        String pyramid = PYRAMID.replace("\"body\": \"football-league\", \"country\"", "\"body\": \"football-league\","
                + " \"tier\": 1, \"country\"")
                .replace("{\"kind\": \"auto\", \"perGroup\": 1}", "{\"kind\": \"auto\"}")
                .replace("\"until\": \"1957-58\"", "\"until\": \"1957-59\"")
                .replace("\"upper\": 1, \"lower\": 3", "\"upper\": 5, \"lower\": 3");
        String qualification = QUALIFICATION.replace("{\"source\": \"HOLDER\"}", "{\"source\": \"CUP_WINNER\"}");
        String cup = CUP_BLOCKS.replace("\"legs\": 1,", "\"legs\": 3,").replace("\"rounds\": \"F\"",
                "\"rounds\": \"Final\"");
        String table = TABLE.replace("[2, 1, 0]", "[2, 1]");
        String errors = shippedWith(pyramid, qualification, cup, table).getReport().errorsText();
        for (String expected : new String[] { "unknown field `tier`", "a `auto` move needs `count` or `perGroup`",
                "a season key", "level 5 is not in `levels`", "a `CUP_WINNER` edge needs `competition`",
                "3 is not 1 or 2", "`Final` is not a round", "three whole numbers" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    /** C2-13: the graph's own fields load; a bad stage, entry round or a fill off a table edge is refused. */
    @Test
    void qualificationGraphFields() {
        String good = "[{\"to\": \"fa-cup\", \"from\": \"1888-89\", \"count\": 16, \"closed\": false,"
                + " \"qualificationDay\": \"08-01\", \"edges\": [{\"source\": \"HOLDER\", \"round\": \"3\"},"
                + " {\"source\": \"STAGE\", \"stage\": \"L16\", \"qualificationDay\": \"05-01\"},"
                + " {\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"england-fl\", \"level\": 1, \"places\": [1],"
                + " \"fill\": true, \"fallback\": \"NEXT_PLACE\"}], \"sources\": [], \"confidence\": \"placeholder\"}]";
        assertEquals("", shippedWith(PYRAMID, good, CUP_BLOCKS, TABLE).getReport().errorsText());
        String bad = good.replace("\"L16\"", "\"2\"").replace("\"round\": \"3\"", "\"round\": \"1-SF\", \"fill\": true");
        String errors = shippedWith(PYRAMID, bad, CUP_BLOCKS, TABLE).getReport().errorsText();
        for (String expected : new String[] { "`2` is not a stage", "`1-SF` is not a round",
                "`fill` is a `LEAGUE_PLACE` edge's" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    /** The shipped pack with a {@code structure} list on the Scottish Cup (C2-12). */
    private static GameData shippedWithStructure(String structure) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                return path.equals("core/competitions.json")
                        ? text.replaceFirst("\"id\": \"scottish-cup\",", "\"id\": \"scottish-cup\", \"structure\": "
                                + structure + ",")
                        : text;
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

    @Test
    void aGroupsStageWithThenLoadsAndAMalformedOneIsRefused() {
        // C2-12: the Scottish League Cup sections' shape, on a shipped record for the test
        String good = "{\"rounds\": \"G\", \"kind\": \"groups\", \"draw\": \"level\", \"groupSize\": 4, \"legs\": 2,"
                + " \"maxMatches\": 6, \"qualify\": 1, \"points\": [2, 1, 0], \"order\": [\"POINTS\", \"GOAL_AVERAGE\"],"
                + " \"then\": \"QF\"}";
        GameData data = shippedWithStructure("[{\"from\": \"1965-66\", \"stages\": [" + good
                + ", {\"rounds\": \"1-F\", \"draw\": \"open\"}]}]");
        assertEquals("", data.getReport().errorsText());
        JsonValue stage = data.get(GameData.COMPETITION, "scottish-cup").raw("structure").child.get("stages").child;
        assertEquals("groups", stage.getString("kind"));
        assertEquals("QF", stage.getString("then"));

        String errors = shippedWithStructure("[{\"from\": \"1965-66\", \"stages\": ["
                + "{\"rounds\": \"G\", \"kind\": \"groups\", \"draw\": \"open\", \"then\": \"G\"},"
                + "{\"rounds\": \"G\", \"draw\": \"open\"}]}]").getReport().errorsText();
        for (String expected : new String[] { "a `groups` stage needs `groupSize`", "a `groups` stage needs `qualify`",
                "`G` is not a knockout round", "round `G` is a `groups` stage's" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    /** C2-14: promocion, round, closed and averages links load; one missing its fields is refused. */
    @Test
    void theLastLinkKindsLoadAndMalformedOnesAreRefused() {
        String links = "\"links\": ["
                + "{\"from\": \"1921-22\", \"until\": \"1930-31\", \"upper\": 1, \"lower\": 3,"
                + " \"up\": [{\"kind\": \"promocion\", \"upperPlaces\": [13, 14], \"lowerPlaces\": [2], \"legs\": 2}],"
                + " \"down\": [{\"kind\": \"averages\", \"seasons\": 3, \"minSeasons\": 1, \"count\": 2}]},"
                + "{\"from\": \"1931-32\", \"until\": \"1940-41\", \"upper\": 1, \"lower\": 3,"
                + " \"up\": [{\"kind\": \"round\", \"qualify\": 2, \"groupSize\": 5, \"legs\": 2, \"count\": 2}]},"
                + "{\"from\": \"1941-42\", \"until\": \"1941-42\", \"upper\": 1, \"lower\": 3,"
                + " \"up\": [{\"kind\": \"closed\"}], \"down\": [{\"kind\": \"closed\"}]}],"
                + " \"sources\"";
        String good = PYRAMID.replaceFirst("\"links\": \\[.*\\], \"sources\"", Matcher.quoteReplacement(links));
        GameData data = shippedWith(good, QUALIFICATION, CUP_BLOCKS, TABLE);
        assertEquals("", data.getReport().errorsText());
        assertEquals(3, data.get(GameData.PYRAMID, "england-fl").raw("links").size);

        String bad = good.replace("\"lowerPlaces\": [2], ", "").replace("\"groupSize\": 5, ", "")
                .replace("\"seasons\": 3, ", "");
        String errors = shippedWith(bad, QUALIFICATION, CUP_BLOCKS, TABLE).getReport().errorsText();
        for (String expected : new String[] { "a `promocion` move needs `lowerPlaces`",
                "a `round` move needs `groupSize`", "a `averages` move needs `seasons`" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    @Test
    void seasonKeys() {
        JsonValue ok = new JsonValue("1899-1900");
        assertEquals(1899, CompetitionsV2Checks.seasonStart(ok));
        assertEquals(1891, CompetitionsV2Checks.seasonStart(new JsonValue("1891")));
        assertNull(CompetitionsV2Checks.seasonStart(new JsonValue("1888-90")));
    }
}
