package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * NAT-02 (NATIONAL_SIDES 2): the schema of dated tournament format/entry blocks, editions, windows, national posts and
 * the selection rule fields. A sample lives here only; the shipped data is unchanged and tools/data/validate.py
 * has the matching checks (tools/data/test_national_schema.py).
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class NationalSchemaTests {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");

    private static final String SRC = "\"confidence\": \"placeholder\", \"sources\": []";

    private static final String COMPETITION = "[{\"id\": \"sample-cup\", \"name\": \"Sample Cup\", \"kind\": \"tournament\","
            + " \"from\": 1950, \"sides\": 16, \"groups\": 4, \"body\": \"ifab\", \"nameHistory\": [{\"from\": \"1950\","
            + " \"until\": \"1970\", \"name\": \"Old Sample Cup\", \"sources\": []}],"
            + " \"format\": [{\"from\": \"1950\", \"until\": \"1970\", \"sides\": 16, \"groups\": 4, \"sources\": []},"
            + " {\"from\": \"1970\", \"sides\": 24, \"groups\": 6, \"sources\": []}],"
            + " \"entry\": [{\"from\": \"1950\", \"slots\": [{\"body\": \"football-association\", \"count\": 8}],"
            + " \"hostQualifies\": true, \"seeded\": true, \"sources\": []}], " + SRC + "}]";

    private static final String EDITION = "[{\"id\": \"sample-cup-1954\", \"tournament\": \"sample-cup\","
            + " \"hosts\": [\"england\"], \"opens\": \"1954-06-01\", \"closes\": \"1954-07-01\","
            + " \"finals\": [{\"group\": \"A\", \"teams\": [\"england\", \"scotland\"]}], " + SRC + "},"
            + "{\"id\": \"sample-cup-1958\", \"tournament\": \"sample-cup\", \"hosts\": [\"scotland\"],"
            + " \"opens\": \"1958-06-01\", \"closes\": \"1958-07-01\", \"seeded\": true, \"seed\": 7,"
            + " \"qualifying\": [{\"body\": \"football-association\", \"count\": 8}], " + SRC + "}]";

    private static final String WINDOWS = "[{\"id\": \"win-fa-friendly\", \"body\": \"football-association\","
            + " \"from\": \"1950-01-01\", \"kind\": \"friendly\", \"months\": [5, 11], \"assembleDays\": 3,"
            + " \"releaseDays\": 1, \"maxMatches\": 2, " + SRC + "}]";

    private static final String POSTS = "[{\"id\": \"posts-fa-1960\", \"body\": \"football-association\","
            + " \"from\": \"1960-01-01\", \"posts\": [{\"id\": \"manager\", \"count\": 1, \"appointedBy\": \"council\","
            + " \"contractMonths\": 24}, {\"id\": \"physio\", \"count\": 1, \"appointedBy\": \"committee\"}],"
            + " \"budget\": {\"currency\": \"gbp\", \"perYear\": 5000, \"covers\": [\"physio\"]},"
            + " \"dualRole\": \"part-time\", \"friendlyRule\": \"manager-proposes\", " + SRC + "}]";

    private static final String SELECTION = "[{\"id\": \"sel-sample\", \"country\": \"england\", \"from\": \"1950-01-01\","
            + " \"mode\": \"manager\", \"clubMustRelease\": true, \"leagueStops\": false, \"picksAbroad\": true,"
            + " \"leagueStopKinds\": [\"finals\"], \"perClub\": 3, \"squads\": [{\"kind\": \"finals\", \"size\": 22}],"
            + " \"quota\": [3, 7, 6, 6], \"eligibility\": [\"birth\", \"parentage\"], \"playerMayRefuse\": true,"
            + " \"matchFee\": 50, \"matchFeeCurrency\": \"gbp\", \"amateurOnly\": false, " + SRC + "}]";

    private static GameData sample(Map<String, String> replaced) {
        Map<String, String> files = new HashMap<>(replaced);
        String pack = BASE.read("core/pack.json").replace("\"internationals/sides.json\",",
                "\"internationals/sides.json\", \"internationals/editions.json\", \"internationals/posts.json\",");
        files.put("core/pack.json", pack);
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
    }

    private static Map<String, String> all() {
        return Map.of("core/internationals/competitions.json", COMPETITION, "core/internationals/editions.json", EDITION,
                "core/internationals/windows.json", WINDOWS, "core/internationals/posts.json", POSTS,
                "core/internationals/selection.json", SELECTION);
    }

    @Test
    void aSampleLoadsAndIsRead() {
        GameData data = sample(all());
        assertEquals("", data.getReport().errorsText());
        NationalData n = NationalData.of(data);
        NationalData.Competition c = n.competition("sample-cup");
        assertEquals("ifab", c.body());
        assertEquals("Old Sample Cup", c.nameOn(LocalDate.of(1960, 1, 1)));
        assertEquals(2, c.format().size());
        assertEquals(24, c.format().get(1).fields().getInt("sides"));
        assertNull(c.format().get(1).until());
        assertEquals(8, c.entry().get(0).fields().get("slots").child.getInt("count"));
        assertEquals(List.of("england", "scotland"), n.edition("sample-cup-1954").finals().get("A"));
        NationalData.Edition generated = n.edition("sample-cup-1958");
        assertTrue(generated.seeded());
        assertEquals(7, generated.seed());
        assertEquals(8, generated.qualifying().get("football-association"));
        assertEquals(2, n.editions("sample-cup").size());
        assertEquals(1, n.windows("football-association", LocalDate.of(1955, 5, 1)).size());
        assertEquals(List.of(5, 11), n.windows("football-association", LocalDate.of(1955, 5, 1)).get(0).months());
        assertTrue(n.windows("football-association", LocalDate.of(1940, 5, 1)).isEmpty());
        NationalData.Posts posts = n.posts("football-association", LocalDate.of(1965, 1, 1));
        assertNotNull(posts);
        assertEquals("part-time", posts.dualRole());
        assertEquals(24, posts.posts().get(0).contractMonths());
        assertEquals(5000, posts.perYear());
        assertEquals(List.of("physio"), posts.covers());
        assertNull(n.posts("football-association", LocalDate.of(1950, 1, 1)));
        NationalData.SelectionRules rules = n.selection("england", LocalDate.of(1960, 1, 1)).rules();
        assertEquals(List.of("finals"), rules.leagueStopKinds());
        assertEquals(3, rules.perClub());
        assertEquals(22, rules.squads().get("finals"));
        assertEquals(7, rules.quota()[1]);
        assertTrue(rules.playerMayRefuse());
        assertEquals(50, rules.matchFee());
        assertEquals("gbp", rules.feeCurrency());
    }

    @Test
    void badRowsAreRefused() {
        String comps = COMPETITION.replace("\"from\": \"1970\", \"sides\": 24", "\"from\": \"1960\", \"sides\": 24");
        String edition = "[{\"id\": \"e\", \"tournament\": \"sample-cup\", \"hosts\": [\"england\"], \"opens\": \"1954-07-01\","
                + " \"closes\": \"1954-06-01\", \"seed\": 3, " + SRC + "}]";
        String window = "[{\"id\": \"w\", \"body\": \"ifab\", \"from\": \"1950\", \"kind\": \"picnic\", \"months\": [13],"
                + " \"dates\": [\"1950-05-01\"], \"assembleDays\": -1, \"releaseDays\": 1, " + SRC + "}]";
        String posts = POSTS.replace("\"covers\": [\"physio\"]", "\"covers\": [\"scout\"]").replace("\"part-time\"", "\"sometimes\"");
        String sel = SELECTION.replace("\"perClub\": 3", "\"perClub\": 0").replace("[3, 7, 6, 6]", "[3, 7]")
                .replace("\"matchFeeCurrency\": \"gbp\", ", "").replace("\"birth\"", "\"height\"");
        String errors = sample(Map.of("core/internationals/competitions.json", comps,
                "core/internationals/editions.json", edition, "core/internationals/windows.json", window,
                "core/internationals/posts.json", posts, "core/internationals/selection.json", sel))
                .getReport().errorsText();
        assertTrue(errors.contains("overlaps the block before"), errors);
        assertTrue(errors.contains("`closes` is before `opens`"), errors);
        assertTrue(errors.contains("give the draw"), errors);
        assertTrue(errors.contains("a seed needs `seeded`"), errors);
        assertTrue(errors.contains("picnic"), errors);
        assertTrue(errors.contains("month 13 is not 1 to 12"), errors);
        assertTrue(errors.contains("give `months` or `dates`"), errors);
        assertTrue(errors.contains("not negative"), errors);
        assertTrue(errors.contains("`scout` is not a post of this row"), errors);
        assertTrue(errors.contains("sometimes"), errors);
        assertTrue(errors.contains("four numbers"), errors);
        assertTrue(errors.contains("`matchFee` needs `matchFeeCurrency`"), errors);
        assertTrue(errors.contains("height"), errors);
        assertTrue(errors.contains(".perClub"), errors);
    }

    @Test
    void theShippedDataIsUnchanged() {
        GameData data = GameData.load(BASE);
        assertEquals("", data.getReport().errorsText());
        NationalData n = NationalData.of(data);
        assertEquals(25, n.competitions().size()); // NAT-D-ED74 (5 Copa America editions, D88); NAT-11c + NAT-D-ARG (11) + NAT-D-ROI (5)
        assertTrue(n.competitions().stream().filter(c -> c.id().equals("world-cup-1966")).allMatch(c -> c.format().isEmpty()
                && c.entry().isEmpty() && c.body() == null), "the sourced 1966 record has no generated-edition blocks");
        assertTrue(n.editions("world-cup-1966").isEmpty());
        assertNotNull(n.posts("football-association", LocalDate.of(1966, 1, 1))); // NAT-16: the shipped placeholder staff rows
        assertEquals(1, n.windows("football-association", LocalDate.of(1966, 5, 4)).size());
        assertTrue(n.windows("football-association", LocalDate.of(1966, 5, 1)).isEmpty());
        NationalData.SelectionRules r = n.selection("england", LocalDate.of(1966, 7, 23)).rules();
        assertEquals(3, r.perClub());
        assertNotNull(r.quota()); // REV-NAT66: England's 1963 selection quota [1,4,4,3] (placeholder)
        assertFalse(r.playerMayRefuse());
        assertEquals("world-cup-1966", n.competition("world-cup-1966").id());
        assertEquals(22, n.competition("world-cup-1966").rules().squad());
    }
}
