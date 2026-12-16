package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * ARG67-03 (ARGENTINA_1967 2.1): a {@code regional} body with a dated {@code nameHistory}, its own pyramid and the
 * qualification edge's {@code season} load and are checked. SAMPLE DATA ONLY (an invented body in an invented league,
 * not a real club or league: research sources the real ones). Nothing plays them yet (ARG67-04).
 */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class RegionalSchemaTests {

    private static final String BODY = "{\"id\": \"sample-regional-body\", \"name\": \"Sample Regional League\","
            + " \"country\": \"england\", \"kind\": \"regional\", \"founded\": \"1920-01-01T00:00:00\","
            + " \"sources\": [\"sample (test fixture)\"],"
            + " \"nameHistory\": [{\"from\": \"1920\", \"until\": \"1976-12-31\", \"name\": \"Sample Federation\"},"
            + "{\"from\": \"1977\", \"name\": \"Sample League\"}]}";
    private static final String PYRAMID = "{\"id\": \"sample-regional-pyramid\", \"name\": \"Sample regional pyramid\","
            + " \"body\": \"sample-regional-body\", \"country\": \"england\","
            + " \"levels\": [{\"from\": \"1960\", \"until\": \"1969\", \"level\": 1, \"divisions\": [\"football-league\"]}],"
            + " \"sources\": [], \"confidence\": \"placeholder\"}";
    private static final String EDGE = "{\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"sample-regional-pyramid\","
            + " \"level\": 1, \"places\": [1], \"season\": \"previous\"}";

    private static GameData load(String body, String pyramid, String edge) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                switch (path) {
                case "core/authorities.json":
                    return text.trim().replaceAll("]$", ", " + body + "]");
                case "core/pyramids.json":
                    return text.trim().replaceAll("]$", ", " + pyramid + "]");
                case "core/qualification.json":
                    return text.trim().replaceAll("]$", ", {\"to\": \"fa-cup\", \"from\": \"1960\", \"until\": \"1960\","
                            + " \"edges\": [" + edge + "], \"sources\": [], \"confidence\": \"placeholder\"}]");
                case "core/ids.json":
                    Matcher m = Pattern.compile("\"next\": (\\d+)").matcher(text);
                    if (!m.find()) {
                        throw new IllegalStateException("core/ids.json has no next");
                    }
                    int next = Integer.parseInt(m.group(1));
                    return text.replaceFirst("\"pyramid\": \\{", "\"pyramid\": {\"sample-regional-pyramid\": " + next + ", ")
                            .replace(m.group(), "\"next\": " + (next + 1));
                default:
                    return text;
                }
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
    void aSampleRegionalBodyAndPyramidLoadAndNothingElseChanges() {
        GameData shipped = GameData.loadDefault();
        GameData data = load(BODY, PYRAMID, EDGE);
        assertEquals("", data.getReport().errorsText());
        DataRecord body = data.records("authority", null).stream()
                .filter(r -> "sample-regional-body".equals(r.str("id"))).findFirst().orElse(null);
        assertNotNull(body);
        assertEquals("regional", body.str("kind"));
        assertEquals(2, body.raw("nameHistory").size);
        DataRecord pyramid = data.get(GameData.PYRAMID, "sample-regional-pyramid");
        assertEquals("sample-regional-body", pyramid.str("body"));
        assertEquals(shipped.all(GameData.PYRAMID).size() + 1, data.all(GameData.PYRAMID).size());
        assertEquals(shipped.records("authority", null).size() + 1, data.records("authority", null).size());
        // the shipped pyramids are untouched
        assertEquals(6, data.get(GameData.PYRAMID, "england-fl").raw("levels").size);
    }

    @Test
    void aBadRegionalBodyIsRefused() {
        String order = BODY.replace("\"from\": \"1977\"", "\"from\": \"1910\"");
        assertTrue(load(order, PYRAMID, EDGE).getReport().errorsText().contains("names run oldest first"));
        String kind = BODY.replace("\"regional\"", "\"province\"");
        assertTrue(load(kind, PYRAMID, EDGE).getReport().errorsText().contains("kind"));
        String after = BODY.replace("\"until\": \"1976-12-31\"", "\"until\": \"1900\"");
        assertTrue(load(after, PYRAMID, EDGE).getReport().errorsText().contains("is after `until`"));
    }

    @Test
    void theSeasonOfAQualificationEdgeIsCurrentOrPrevious() {
        assertEquals("", load(BODY, PYRAMID, EDGE.replace("previous", "current")).getReport().errorsText());
        assertTrue(load(BODY, PYRAMID, EDGE.replace("previous", "next")).getReport().errorsText().contains("season"));
        String holder = "{\"source\": \"HOLDER\", \"season\": \"previous\"}";
        assertTrue(load(BODY, PYRAMID, holder).getReport().errorsText()
                .contains("`season` is a `LEAGUE_PLACE` edge's"));
    }
}
