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
            List<String> phrasesNeedleLoss) {

        /** @return true when the paper covers this pool region (the fallback covers none by name) */
        public boolean covers(String regionId) {
            return regionId != null && regions.contains(regionId);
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

    private Press(Map<String, Paper> papers) {
        this.papers = papers;
    }

    /** A press with these papers (tests). */
    public static Press of(List<Paper> papers) {
        Map<String, Paper> map = new LinkedHashMap<>();
        for (Paper p : papers) {
            map.put(p.id(), p);
        }
        return new Press(map);
    }

    /** A press with no paper of its own: every place reads the {@link #FALLBACK}. */
    public static Press none() {
        return of(List.of());
    }

    public static Press from(GameData data) {
        List<Paper> out = new ArrayList<>();
        for (DataRecord r : data.all(GameData.PRESS_PAPER)) {
            out.add(new Paper(r.id(), r.str("name"), r.str("tagline"), r.refs("regions"), r.str("tone"),
                    r.str("palette"), r.str("rule"), r.str("mastheadScale"), r.str("mastheadAlign"),
                    r.integer("columns"), r.str("headings"), r.refs("favours"), r.refs("needles"),
                    r.integer("rumourAppetite"), r.strs("phrasesWin"), r.strs("phrasesDraw"), r.strs("phrasesLoss"),
                    r.strs("phrasesNeedleWin"), r.strs("phrasesNeedleLoss")));
        }
        return of(out);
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

    /** @return the paper of a pool region: the one that covers it, else the fallback paper (no regions), else {@link #FALLBACK} */
    public Paper forRegion(String regionId) {
        Paper fallback = null;
        for (Paper p : papers.values()) {
            if (p.covers(regionId)) {
                return p;
            }
            if (p.regions().isEmpty() && fallback == null) {
                fallback = p;
            }
        }
        return fallback != null ? fallback : FALLBACK;
    }
}
