package com.rndmodgames.futtoboru.engine.messages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NP-04 (D37-2): the regional papers, read from {@code gamedata/core/press/papers.json}. A paper is data: a fictional
 * masthead, the places it covers (pool regions), its voice (tone, house phrases, the clubs it favours and needles, how
 * much gossip it prints) and its look (palette, rule, masthead scale, columns). {@link WeeklyPaper} writes every paper
 * from the same stored facts; {@code NewspaperView} draws each from its tokens. A new region or country adds a paper
 * by data only.
 */
public final class Press {

    /** The wording of a paper: sober keeps the plain keys, the others read {@code key_<tone>} where one exists. */
    public static final String SOBER = "sober";

    /** One paper. The phrase sets take {0} club, {1} its goals, {2} the other club, {3} the other club's goals. */
    public record Paper(String id, String name, String tagline, List<String> regions, String tone, String palette,
            String rule, String mastheadScale, String mastheadAlign, int columns, String headings,
            List<String> favours, List<String> needles, int rumourAppetite, List<String> phrasesWin,
            List<String> phrasesDraw, List<String> phrasesLoss, List<String> phrasesNeedleWin,
            List<String> phrasesNeedleLoss, String country, Integer from, Integer until, List<String> provinces) {

        /** a paper with no province list (covers its whole region) */
        public Paper(String id, String name, String tagline, List<String> regions, String tone, String palette,
                String rule, String mastheadScale, String mastheadAlign, int columns, String headings,
                List<String> favours, List<String> needles, int rumourAppetite, List<String> phrasesWin,
                List<String> phrasesDraw, List<String> phrasesLoss, List<String> phrasesNeedleWin,
                List<String> phrasesNeedleLoss, String country, Integer from, Integer until) {
            this(id, name, tagline, regions, tone, palette, rule, mastheadScale, mastheadAlign, columns, headings,
                    favours, needles, rumourAppetite, phrasesWin, phrasesDraw, phrasesLoss, phrasesNeedleWin,
                    phrasesNeedleLoss, country, from, until, List.of());
        }

        /** a paper of a country's press with no dated span (always in print) */
        public Paper(String id, String name, String tagline, List<String> regions, String tone, String palette,
                String rule, String mastheadScale, String mastheadAlign, int columns, String headings,
                List<String> favours, List<String> needles, int rumourAppetite, List<String> phrasesWin,
                List<String> phrasesDraw, List<String> phrasesLoss, List<String> phrasesNeedleWin,
                List<String> phrasesNeedleLoss, String country) {
            this(id, name, tagline, regions, tone, palette, rule, mastheadScale, mastheadAlign, columns, headings,
                    favours, needles, rumourAppetite, phrasesWin, phrasesDraw, phrasesLoss, phrasesNeedleWin,
                    phrasesNeedleLoss, country, null, null);
        }

        /** ARGD-06: true when the paper is read in this calendar year ({@code from}/{@code until} are data, inclusive) */
        public boolean readIn(int year) {
            return (from == null || year >= from) && (until == null || year <= until);
        }

        /** a paper of the default (English) press, no country of its own */
        public Paper(String id, String name, String tagline, List<String> regions, String tone, String palette,
                String rule, String mastheadScale, String mastheadAlign, int columns, String headings,
                List<String> favours, List<String> needles, int rumourAppetite, List<String> phrasesWin,
                List<String> phrasesDraw, List<String> phrasesLoss, List<String> phrasesNeedleWin,
                List<String> phrasesNeedleLoss) {
            this(id, name, tagline, regions, tone, palette, rule, mastheadScale, mastheadAlign, columns, headings,
                    favours, needles, rumourAppetite, phrasesWin, phrasesDraw, phrasesLoss, phrasesNeedleWin,
                    phrasesNeedleLoss, null);
        }

        /** @return true when the paper belongs to a country's own press ({@code country} in the data) */
        public boolean hasCountry() {
            return country != null && !country.isBlank();
        }

        /**
         * FIX-ARG-DOUBLE: the paper's name as it reads inside an English sentence. A name that carries its own article
         * ("The Standard") has it in lower case ("the Standard"); a name without one gets "the" in front, so a letter
         * never reads "from the The Standard".
         */
        public String inText() {
            String n = name == null ? "" : name.strip();
            if (n.regionMatches(true, 0, "the ", 0, 4)) {
                return "the " + n.substring(4);
            }
            if (n.matches("(?i)(el|la|los|las) .+")) { // ARG68-02: a Spanish article is the name's own ("El Gráfico")
                return n;
            }
            return n.isEmpty() ? n : "the " + n;
        }

        /** @return true when the paper covers this pool region (the fallback covers none by name) */
        public boolean covers(String regionId) {
            return regionId != null && regions.contains(regionId);
        }

        /**
         * FIX-NAC67-I: true when the paper reads for a club of this province (a slug, see {@code Provinces}). A paper
         * with no {@code provinces} in the data covers its whole region; a club with no known province keeps the
         * region's paper (no change for data that names no province).
         */
        public boolean coversProvince(String provinceSlug) {
            return provinces == null || provinces.isEmpty() || provinceSlug == null || provinces.contains(provinceSlug);
        }

        /** @return true when the paper sets its section headings in capitals */
        public boolean capitalHeadings() {
            return "caps".equals(headings);
        }

        /** @return how many places of gossip the paper prints: one line, plus one per point of appetite */
        public int gossipLines() {
            return 1 + Math.max(0, Math.min(2, rumourAppetite));
        }

        /** @return one phrase of the set, picked by {@code seed} (the same seed, the same phrase) */
        public String pick(List<String> set, long seed) {
            return set.isEmpty() ? "" : set.get((int) Math.floorMod(seed, (long) set.size()));
        }
    }

    /** The paper used when the data has none (a test world, a broken pack): the old fixed look. */
    public static final Paper FALLBACK = new Paper("fallback", "The Northern Football Gazette", "", List.of(), SOBER,
            "newsprint", "heavy", "heading", "center", 1, "plain", List.of(), List.of(), 0, List.of(), List.of(),
            List.of(), List.of(), List.of());

    private final Map<String, Paper> papers;
    /** DC-03c: ids of the papers the data marks {@code default}: the press a country with no paper of its own reads */
    private final java.util.Set<String> defaults;

    private Press(Map<String, Paper> papers, java.util.Set<String> defaults) {
        this.papers = papers;
        this.defaults = defaults;
    }

    /** A press with these papers (tests). */
    public static Press of(List<Paper> papers) {
        return of(papers, java.util.Set.of());
    }

    private static Press of(List<Paper> papers, java.util.Set<String> defaults) {
        Map<String, Paper> map = new LinkedHashMap<>();
        for (Paper p : papers) {
            map.put(p.id(), p);
        }
        return new Press(map, defaults);
    }

    /** A press with no paper of its own: every place reads the {@link #FALLBACK}. */
    public static Press none() {
        return of(List.of());
    }

    public static Press from(GameData data) {
        List<Paper> out = new ArrayList<>();
        java.util.Set<String> defaults = new java.util.HashSet<>();
        for (DataRecord r : data.all(GameData.PRESS_PAPER)) {
            out.add(new Paper(r.id(), r.str("name"), r.str("tagline"), r.refs("regions"), r.str("tone"),
                    r.str("palette"), r.str("rule"), r.str("mastheadScale"), r.str("mastheadAlign"),
                    r.integer("columns"), r.str("headings"), r.refs("favours"), r.refs("needles"),
                    r.integer("rumourAppetite"), r.strs("phrasesWin"), r.strs("phrasesDraw"), r.strs("phrasesLoss"),
                    r.strs("phrasesNeedleWin"), r.strs("phrasesNeedleLoss"), r.ref("country"), r.integer("from"), r.integer("until"), r.strs("provinces")));
        }
        // DC-03c: the default press is the country of the file's first paper (England's, said in the data)
        String first = out.isEmpty() || !out.get(0).hasCountry() ? null : out.get(0).country();
        for (Paper p : out) {
            if (first != null && first.equals(p.country())) {
                defaults.add(p.id());
            }
        }
        return of(out, defaults);
    }

    /** ARG68-06: true when the paper is of the default press (England's: the data's first country) */
    public boolean isDefault(Paper p) {
        return p != null && defaults.contains(p.id());
    }

    /** @return every paper, in file order (never empty: the fallback when the data has none) */
    public List<Paper> all() {
        return papers.isEmpty() ? List.of(FALLBACK) : Collections.unmodifiableList(new ArrayList<>(papers.values()));
    }

    /** @return the paper with this id, or null */
    public Paper byId(String id) {
        Paper p = papers.get(id);
        return p != null ? p : FALLBACK.id().equals(id) ? FALLBACK : null;
    }

    /**
     * ARG-PLAY-5: the press of a country: the papers whose data names that country ({@code country}, e.g. The Standard
     * and the Buenos Aires Herald for Argentina); a country with no paper of its own reads the default press (the
     * papers the data marks {@code default}, or that name no country: DC-03c, England's papers say so in the data).
     */
    public Press forCountry(String countryId) {
        List<Paper> own = new ArrayList<>();
        List<Paper> plain = new ArrayList<>();
        for (Paper p : papers.values()) {
            if (p.hasCountry() && p.country().equals(countryId)) {
                own.add(p);
            } else if (!p.hasCountry() || defaults.contains(p.id())) {
                plain.add(p);
            }
        }
        return own.isEmpty() ? (plain.size() == papers.size() ? this : of(plain, defaults)) : of(own, defaults);
    }

    /**
     * ARGD-06: the papers of this press that are read in a calendar year (data {@code from}/{@code until}); a null year
     * keeps all, and a press none of whose papers is in print that year is kept whole (never an empty press).
     */
    public Press during(Integer year) {
        if (year == null) {
            return this;
        }
        List<Paper> keep = new ArrayList<>();
        for (Paper p : papers.values()) {
            if (p.readIn(year)) {
                keep.add(p);
            }
        }
        return keep.isEmpty() || keep.size() == papers.size() ? this : of(keep, defaults);
    }

    /** ARG-PLAY-5: the paper of a place: {@link #forCountry} then {@link #forRegion} */
    public Paper forPlace(String countryId, String regionId) {
        return forCountry(countryId).forRegion(regionId);
    }

    /** @return the paper of a pool region: the one that covers it, else the fallback paper (no regions), else {@link #FALLBACK} */
    public Paper forRegion(String regionId) {
        return forRegion(regionId, null);
    }

    /**
     * FIX-NAC67-I: as {@link #forRegion(String)}, but a paper that names its provinces only covers a club of one of them;
     * a club of another province of the region reads the national fallback paper, not another province's paper.
     */
    public Paper forRegion(String regionId, String provinceSlug) {
        Paper fallback = null;
        for (Paper p : papers.values()) {
            if (p.covers(regionId) && p.coversProvince(provinceSlug)) {
                return p;
            }
            if (p.regions().isEmpty() && fallback == null) {
                fallback = p;
            }
        }
        return fallback != null ? fallback : FALLBACK;
    }
}
