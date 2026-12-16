package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-05a (D73, docs/design/COMPETITIONS_V2.md §2.1): the pyramids of the data ({@code pyramids.json}) read as plain
 * lookups: which pyramid a division belongs to, its level there, the top divisions and the feeders. Levels are per
 * pyramid; a division's level is the level of the first level record that lists it (a division keeps its level while
 * it plays). The game-facing questions ({@code levelOf}, {@code mayApplyFrom}, {@code inPyramid}) are in
 * {@link Leagues}.
 */
public final class Pyramids {

    /** One pyramid's divisions by level, and its feeders. */
    record Pyramid(String id, Map<String, Integer> levels, List<String> tops, List<String> feeders,
            List<PyramidSeason.Link> links, Map<String, PyramidSeason.Formation> formations,
            List<PyramidSeason.Lapse> lapses, boolean movesByTable, String country, String body,
            String nationalCup, boolean regional, Integer belowLevel) {
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Pyramid> cache = Collections.emptyMap();

    private Pyramids() {
    }

    /** @return the pyramids of the loaded data by id (empty while the database loads or without data) */
    static Map<String, Pyramid> all() {
        DatabaseLoader db = DatabaseLoader.getInstance(); // outside this class's lock: the database has its own
        GameData data = db != null ? db.getGameData() : null;
        return data == null ? Collections.emptyMap() : of(data);
    }

    private static synchronized Map<String, Pyramid> of(GameData data) {
        if (GameData.keyOf(data) != cachedFor) {
            cache = read(data.all(GameData.PYRAMID), RegionalLeagues.bodies(data)); // ARG67-04
            cachedFor = GameData.keyOf(data);
        }
        return cache;
    }

    /** The pyramids of these records (package-private for tests). */
    static Map<String, Pyramid> read(List<DataRecord> records) {
        return read(records, java.util.Set.of());
    }

    /** ARG67-04: the same, a pyramid run by one of {@code regionalBodies} marked regional (never a country's pyramid) */
    static Map<String, Pyramid> read(List<DataRecord> records, java.util.Set<String> regionalBodies) {
        Map<String, Pyramid> out = new HashMap<>();
        if (records == null) {
            return out;
        }
        for (DataRecord r : records) {
            if (r == null || r.id() == null) {
                continue;
            }
            Map<String, Integer> levels = new java.util.LinkedHashMap<>(); // DC-06w2: data order (firstAt)
            Map<String, PyramidSeason.Formation> formations = new HashMap<>();
            List<String> tops = new ArrayList<>();
            JsonValue list = r.raw("levels");
            for (JsonValue lv = list != null ? list.child : null; lv != null; lv = lv.next) {
                int level = lv.getInt("level", 0);
                PyramidSeason.Formation formedBy = PyramidSeason.Formation.parse(lv.get("formedBy")); // C2-09
                JsonValue divisions = lv.get("divisions");
                for (JsonValue d = divisions != null ? divisions.child : null; d != null; d = d.next) {
                    String id = d.asString();
                    if (id != null && formedBy != null && !formations.containsKey(id)) {
                        formations.put(id, formedBy);
                    }
                    if (id != null && !levels.containsKey(id)) {
                        levels.put(id, level);
                        if (level == 1) {
                            tops.add(id);
                        }
                    }
                }
            }
            List<PyramidSeason.Lapse> lapses = new ArrayList<>();
            JsonValue lp = r.raw("lapses");
            for (JsonValue x = lp != null ? lp.child : null; x != null; x = x.next) {
                lapses.add(PyramidSeason.Lapse.parse(x)); // C2-09
            }
            List<String> feeders = r.strs("feeders");
            List<PyramidSeason.Link> links = new ArrayList<>();
            JsonValue ls = r.raw("links");
            for (JsonValue ln = ls != null ? ls.child : null; ln != null; ln = ln.next) {
                links.add(PyramidSeason.Link.parse(ln)); // C2-07
            }
            out.put(r.id(), new Pyramid(r.id(), levels, tops, feeders != null ? feeders : List.of(),
                    List.copyOf(links), formations, List.copyOf(lapses), r.raw("movesByTable") != null
                            && r.raw("movesByTable").asBoolean(), r.str("country", null), r.str("body", null),
                    r.str("nationalCup", null), r.str("body", null) != null
                            && regionalBodies.contains(r.str("body", null)),
                    r.raw("belowLevel") != null ? Integer.valueOf(r.raw("belowLevel").asInt()) : null));
        }
        return out;
    }

    /** C2-09: the {@code formedBy} of the level record that lists this division, or null */
    public static PyramidSeason.Formation formation(String divisionId) {
        if (divisionId == null) {
            return null;
        }
        for (Pyramid p : all().values()) {
            PyramidSeason.Formation f = p.formations().get(divisionId);
            if (f != null) {
                return f;
            }
        }
        return null;
    }

    /** C2-09: the {@code lapses} entry of any pyramid for this league in the season starting in {@code year}, or null */
    public static PyramidSeason.Lapse lapse(String leagueId, int year) {
        if (leagueId == null) {
            return null;
        }
        for (Pyramid p : all().values()) {
            for (PyramidSeason.Lapse l : p.lapses()) {
                if (leagueId.equals(l.division()) && l.holdsIn(year)) {
                    return l;
                }
            }
        }
        return null;
    }

    /** @return the id of the pyramid that lists this division (a competition data id), or null */
    public static String ofDivision(String divisionId) {
        if (divisionId == null) {
            return null;
        }
        for (Pyramid p : all().values()) {
            if (p.levels().containsKey(divisionId)) {
                return p.id();
            }
        }
        return null;
    }

    /** @return the division's level in the pyramid (1 = top), or null when the pyramid does not list it */
    public static Integer levelOf(String pyramidId, String divisionId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null && divisionId != null ? p.levels().get(divisionId) : null;
    }

    /** @return the data ids of the pyramid's level-1 divisions, in data order (empty for an unknown pyramid) */
    public static List<String> tops(String pyramidId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null ? p.tops() : List.of();
    }

    /** DC-06w (D80): the body that runs the pyramid (its record's {@code body}, an authority id), or null */
    public static String bodyOf(String pyramidId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null ? p.body() : null;
    }

    /**
     * DC-06w (D80): the country's league pyramid (the record whose {@code country} is it; the first by id when the
     * data gives one country two), or null for a country with none.
     */
    public static String ofCountry(String country) {
        return ofCountry(all(), country);
    }

    /** {@link #ofCountry(String)} over these pyramids (package-private for tests) */
    static String ofCountry(Map<String, Pyramid> pyramids, String country) {
        if (country == null) {
            return null;
        }
        String best = null;
        for (Pyramid p : pyramids.values()) {
            // ARG67-04: a regional body's pyramid is never its country's league pyramid
            if (!p.regional() && country.equals(p.country()) && (best == null || p.id().compareTo(best) < 0)) {
                best = p.id();
            }
        }
        return best;
    }

    /** DC-06w (D80): the first top division of the country's pyramid ({@link #ofCountry}), or null */
    public static String topOfCountry(String country) {
        List<String> tops = tops(ofCountry(country));
        return tops.isEmpty() ? null : tops.get(0);
    }

    /**
     * DC-06w2 (D80): the national cup the pyramid's clubs play (its record's {@code nationalCup}, a competition data
     * id: the FA Cup for England's), or null
     */
    public static String nationalCupOf(String pyramidId) {
        Pyramid p = pyramidId != null ? known().get(pyramidId) : null;
        return p != null ? p.nationalCup() : null;
    }

    /**
     * DC-06w2 (D80): the first division (data order) the pyramid lists at this level (England's level 2: the Second
     * Division), or null
     */
    public static String firstAt(String pyramidId, int level) {
        Pyramid p = pyramidId != null ? known().get(pyramidId) : null;
        if (p == null) {
            return null;
        }
        for (Map.Entry<String, Integer> e : p.levels().entrySet()) {
            if (e.getValue() == level) {
                return e.getKey();
            }
        }
        return null;
    }

    /**
     * DC-06w2 (D80): {@link #ofCountry(String)} that never builds the database: the loaded data's pyramids when it is
     * built, else the shipped data's (read once). The legacy pyramid's one resolver ({@code Leagues.legacyPyramid}).
     */
    public static String ofCountryWithoutLoading(String country) {
        return ofCountry(known(), country);
    }

    /** DC-06w2: {@link #bodyOf} that never builds the database (the loaded data's, else the shipped data's) */
    public static String bodyOfWithoutLoading(String pyramidId) {
        Pyramid p = pyramidId != null ? known().get(pyramidId) : null;
        return p != null ? p.body() : null;
    }

    /** DC-06w2: the first top division of {@link #ofCountryWithoutLoading}'s pyramid, or null */
    public static String topOfCountryWithoutLoading(String country) {
        Pyramid p = known().get(ofCountryWithoutLoading(country));
        return p == null || p.tops().isEmpty() ? null : p.tops().get(0);
    }

    /** The loaded database's pyramids when it is built, else the shipped data's (read once); never builds it. */
    private static synchronized Map<String, Pyramid> known() {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            return of(data);
        }
        if (defaultPyramids == null) {
            GameData shipped = GameData.loadDefault();
            defaultPyramids = read(shipped.all(GameData.PYRAMID), RegionalLeagues.bodies(shipped));
        }
        return defaultPyramids;
    }

    /** @return true when the pyramid names this league (a competition data id) among its feeders */
    public static boolean isFeeder(String pyramidId, String leagueId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null && leagueId != null && p.feeders().contains(leagueId);
    }

    /**
     * C2-07: the pyramid's links in data order (empty for an unknown pyramid); LD-13: with the current game's Sandbox
     * link counts (none outside Sandbox).
     */
    public static List<PyramidSeason.Link> links(String pyramidId) {
        return com.rndmodgames.futtoboru.engine.era.SandboxScope.links(
                com.rndmodgames.futtoboru.engine.era.EraRules.currentGame(), pyramidId, dataLinks(pyramidId));
    }

    /** LD-13: the pyramid's links as the data writes them (the rule book's link rows show these counts) */
    public static List<PyramidSeason.Link> dataLinks(String pyramidId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null ? p.links() : List.of();
    }

    /**
     * ER66-06c (D80): true when the pyramid's data says its automatic links move clubs by the final table even where
     * a down link exists ({@code movesByTable}: Argentina's AFA), so no vote is held; false otherwise or unknown
     */
    public static boolean movesByTable(String pyramidId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null && p.movesByTable();
    }

    /** ARG67-04b: true when the pyramid is a regional body's (it ranks below its country's national pyramid) */
    public static boolean isRegional(String pyramidId) {
        Pyramid p = pyramidId != null ? all().get(pyramidId) : null;
        return p != null && p.regional();
    }

    /**
     * ARG67-04b: the national level a regional pyramid ranks below: its {@code belowLevel} field, else the depth (the
     * deepest level) of its country's national pyramid, else 0; 0 for a pyramid that is not regional
     */
    public static int levelsAbove(String pyramidId) {
        Map<String, Pyramid> all = all();
        Pyramid p = pyramidId != null ? all.get(pyramidId) : null;
        if (p == null || !p.regional()) {
            return 0;
        }
        if (p.belowLevel() != null) {
            return p.belowLevel();
        }
        Pyramid national = all.get(ofCountry(all, p.country()));
        int depth = 0;
        if (national != null) {
            for (int level : national.levels().values()) {
                depth = Math.max(depth, level);
            }
        }
        return depth;
    }

    /** LD-13: the ids of the loaded pyramids, in data order */
    public static List<String> ids() {
        return List.copyOf(all().keySet());
    }

    private static Map<String, Pyramid> defaultPyramids;

    /**
     * C2-18d: the pyramid's links for a pure question (the digest of a background league): the loaded database's when it
     * is built, else the shipped data's, read once; never builds the database. Empty for an unknown pyramid.
     */
    public static List<PyramidSeason.Link> linksWithoutLoading(String pyramidId) {
        Pyramid p = known().get(pyramidId);
        return p != null ? p.links() : List.of();
    }
}
