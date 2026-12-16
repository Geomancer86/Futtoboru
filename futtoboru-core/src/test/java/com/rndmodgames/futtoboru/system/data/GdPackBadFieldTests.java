package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;


/** GD-PACK: the new specs reject what validate.py rejects (checked through the shipped core with one edited season). */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class GdPackBadFieldTests {

    /** Core plus a 1889-90 season.json made from the given text (kept off the pack's other seasons). */
    private static List<String> errorsWith(String seasonText, String historyText) {
        GameData.Source base = SeasonPackFixture.coreOnly(); // START-89: core only
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("core/seasons/1889-90/season.json")) {
                    return seasonText;
                }
                if (path.equals("core/seasons/1889-90/history.json")) {
                    return historyText;
                }
                String t = base.read(path);
                if (t != null && path.equals("core/pack.json")) {
                    t = t.replace("\"seasons/1888-89/squads.json\",", "\"seasons/1888-89/squads.json\","
                            + " \"seasons/1889-90/season.json\", \"seasons/1889-90/history.json\",");
                    int close = t.indexOf(']', t.indexOf("\"seasons\""));
                    t = t.substring(0, close) + ", \"1889-90\"" + t.substring(close);
                }
                return t;
            }

            @Override
            public List<String> listJson(String folder) {
                List<String> l = base.listJson(folder);
                if (l != null && folder.equals("core")) {
                    l = new java.util.ArrayList<>(l);
                    l.add("seasons/1889-90/season.json");
                    l.add("seasons/1889-90/history.json");
                }
                return l;
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
        return data.getReport().getErrors();
    }

    private static String season(String format) {
        return "{\"id\":\"1889-90\",\"name\":\"x\",\"start\":\"1889-04-01T04:00:00\",\"sources\":[\"s\"],"
                + "\"countries\":[\"england\"],\"editions\":[{\"id\":\"fa-cup-1889-90\",\"competition\":\"fa-cup\","
                + "\"name\":\"x\",\"participants\":[\"preston-north-end\"],\"sources\":[\"s\"],\"format\":" + format
                + "}]}";
    }

    private static String history(String record) {
        return "[{\"id\":\"h1\",\"summary\":\"x\",\"confidence\":\"low\",\"sources\":[\"s\"]," + record + "}]";
    }

    private static final String OK_EXEMPT = "{\"rule\":\"previous-run\",\"round\":\"R2\",\"count\":4,"
            + "\"confidence\":\"placeholder\"}";

    private static boolean has(List<String> errors, String text) {
        return errors.stream().anyMatch(e -> e.contains(text));
    }

    @Test
    void goodFormatAndHistoryLoadClean() {
        List<String> e = errorsWith(season("{\"qualifyingRounds\":3,\"properClubs\":16,\"exempt\":" + OK_EXEMPT + "}"),
                history("\"kind\":\"agm\""));
        assertTrue(e.isEmpty(), e.toString());
    }

    @Test
    void badCupFormatIsReported() {
        assertTrue(has(errorsWith(season("{\"qualifyingRounds\":11,\"properClubs\":16,\"exempt\":" + OK_EXEMPT + "}"),
                history("\"kind\":\"agm\"")), "outside 0-10"));
        assertTrue(has(errorsWith(season("{\"qualifyingRounds\":2,\"properClubs\":24,\"exempt\":" + OK_EXEMPT + "}"),
                history("\"kind\":\"agm\"")), "power of two"));
        assertTrue(has(errorsWith(season("{\"qualifyingRounds\":2,\"properClubs\":16,\"exempt\":"
                + OK_EXEMPT.replace("previous-run", "by-lot") + "}"), history("\"kind\":\"agm\"")), "by-lot"));
        assertTrue(has(errorsWith(season("{\"qualifyingRounds\":2,\"properClubs\":16}"), history("\"kind\":\"agm\"")),
                "missing field `exempt`"));
    }

    @Test
    void badHistoryIsReported() {
        String ok = season("{\"qualifyingRounds\":3,\"properClubs\":16,\"exempt\":" + OK_EXEMPT + "}");
        assertTrue(has(errorsWith(ok, history("\"kind\":\"match\"")), "match"));
        assertTrue(has(errorsWith(ok, history("\"kind\":\"adjustment\",\"clubs\":[\"preston-north-end\"],"
                + "\"edition\":\"x\"")), "non-zero"));
        assertTrue(has(errorsWith(ok, history("\"kind\":\"agm\",\"points\":2")), "adjustment` only"));
        assertTrue(has(errorsWith(ok, history("\"kind\":\"adjustment\",\"edition\":\"x\",\"points\":-2")), "exactly one"));
    }
}
