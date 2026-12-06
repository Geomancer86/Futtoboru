package com.rndmodgames.futtoboru.engine.era;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-13 (LEAGUE_DETAIL Q7, D73): the scope column of the Sandbox rule book. A Sandbox career may set a league rule for
 * the whole world, for one governing body (a pyramid's body, e.g. {@code football-league}) or for one country (Spain
 * gives 3 points for a win, England keeps 2), and may change how many clubs a pyramid link moves. Readers resolve the
 * most specific scope first: country, then body, then world, then the league's own rules. Historical and Living
 * History never read any of this (every method returns the base outside Sandbox).
 */
public final class SandboxScope {

    /** world key: the scoped rules, {@code param@kind:target=value;...} (world has no target) */
    public static final String SCOPED_KEY = "sandboxScoped";
    /** world key: the link counts, {@code pyramid:from:lower:kind=count;...} */
    public static final String LINKS_KEY = "sandboxLinks";

    /** points for a win (the rule of the card's example) */
    public static final String POINTS_WIN = "league.pointsWin";
    /** points for a draw */
    public static final String POINTS_DRAW = "league.pointsDraw";
    /** the rules a scoped row may set, in the order the rule book offers them */
    public static final List<String> PARAMS = List.of(POINTS_WIN, POINTS_DRAW);
    /** the highest value a scoped points row takes */
    public static final int MAX_VALUE = 5;
    /** the highest count a link row takes */
    public static final int MAX_COUNT = 8;

    /** the link mechanisms whose count a Sandbox may change (they move clubs) */
    public static final List<String> LINK_KINDS = List.of("auto", "testMatches", "playoff", "promocion", "averages",
            "round");

    /** How far a rule reaches, from the widest; a narrower scope wins. */
    public enum Kind {
        WORLD, BODY, COUNTRY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** language key of the word */
        public String labelKey() {
            return "sandbox_scope_" + id();
        }

        static Kind parse(String word) {
            for (Kind k : values()) {
                if (k.id().equals(word)) {
                    return k;
                }
            }
            return null;
        }
    }

    /** One scoped row: a rule, how far it reaches (target null for the world) and its value. */
    public record Rule(String param, Kind kind, String target, int value) {

        public Rule {
            if (kind == Kind.WORLD) {
                target = null;
            }
        }

        String text() {
            return param + "@" + kind.id() + (target != null ? ":" + target : "") + "=" + value;
        }

        static Rule parse(String text) {
            int at = text.indexOf('@');
            int eq = text.lastIndexOf('=');
            if (at <= 0 || eq < at) {
                return null;
            }
            String param = text.substring(0, at).trim();
            String scope = text.substring(at + 1, eq).trim();
            int colon = scope.indexOf(':');
            Kind kind = Kind.parse(colon >= 0 ? scope.substring(0, colon) : scope);
            String target = colon >= 0 ? scope.substring(colon + 1).trim() : null;
            if (!PARAMS.contains(param) || kind == null || (kind != Kind.WORLD && (target == null || target.isEmpty()))) {
                return null;
            }
            try {
                return new Rule(param, kind, target, Integer.parseInt(text.substring(eq + 1).trim()));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /** how well this row fits a league of {@code country} under {@code body}: 0 = not at all, 3 = its country */
        int fit(String country, String body) {
            switch (kind) {
            case COUNTRY:
                return target.equals(country) ? 3 : 0;
            case BODY:
                return target.equals(body) ? 2 : 0;
            default:
                return 1;
            }
        }
    }

    private SandboxScope() {
    }

    // ------------------------------------------------------------------------------------------------ storage

    /** The scoped rules kept in the save (empty outside Sandbox). */
    public static List<Rule> rules(SaveGame game) {
        List<Rule> out = new ArrayList<>();
        if (!SandboxRules.sandbox(game)) {
            return out;
        }
        String text = game.getWorld().get(SCOPED_KEY);
        if (text != null) {
            for (String part : text.split(";")) {
                Rule r = part.isBlank() ? null : Rule.parse(part.trim());
                if (r != null) {
                    out.add(r);
                }
            }
        }
        return out;
    }

    /** The link counts kept in the save, by {@link #linkKey} (empty outside Sandbox). */
    public static Map<String, Integer> linkCounts(SaveGame game) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (!SandboxRules.sandbox(game)) {
            return out;
        }
        String text = game.getWorld().get(LINKS_KEY);
        if (text != null) {
            for (String part : text.split(";")) {
                int eq = part.lastIndexOf('=');
                if (eq <= 0) {
                    continue;
                }
                try {
                    out.put(part.substring(0, eq).trim(), Integer.parseInt(part.substring(eq + 1).trim()));
                } catch (NumberFormatException e) {
                    // an unreadable count is dropped
                }
            }
        }
        return out;
    }

    /** Writes the scoped rules and link counts into the save's world map (Sandbox only; empty lists remove the keys). */
    static void store(SaveGame game, List<Rule> rules, Map<String, Integer> links) {
        StringBuilder text = new StringBuilder();
        for (Rule r : rules) {
            text.append(text.length() > 0 ? ";" : "").append(r.text());
        }
        put(game, SCOPED_KEY, text.toString());
        StringBuilder l = new StringBuilder();
        links.forEach((k, v) -> l.append(l.length() > 0 ? ";" : "").append(k).append('=').append(v));
        put(game, LINKS_KEY, l.toString());
    }

    private static void put(SaveGame game, String key, String text) {
        if (text.isEmpty()) {
            game.getWorld().remove(key);
        } else {
            game.getWorld().put(key, text);
        }
    }

    /** How many scoped rows and link counts a world map holds (the save tag counts them). */
    static int count(Map<String, String> world) {
        int n = 0;
        for (String key : new String[] { SCOPED_KEY, LINKS_KEY }) {
            String text = world.get(key);
            n += text == null || text.isBlank() ? 0 : text.split(";").length;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ readers

    /**
     * The value of {@code param} for a league of {@code country} under {@code body}: the most specific matching row
     * (country, then body, then world; the later row on a tie), or null when no row fits.
     */
    public static Integer value(List<Rule> rules, String param, String country, String body) {
        Integer best = null;
        int bestFit = 0;
        for (Rule r : rules) {
            if (!r.param().equals(param)) {
                continue;
            }
            int fit = r.fit(country, body);
            if (fit > 0 && fit >= bestFit) {
                best = r.value();
                bestFit = fit;
            }
        }
        return best;
    }

    /**
     * The rules a league's table counts with in {@code game}: its own ({@link League#getRulesOrDefault()}), with the
     * points of any Sandbox row that fits its country or body. Outside Sandbox (or with no fitting row) the league's
     * own object is returned unchanged.
     */
    public static CompetitionRules rules(SaveGame game, League league) {
        CompetitionRules base = league != null ? league.getRulesOrDefault() : CompetitionRules.createDefaultRules();
        List<Rule> rows = league != null ? rules(game) : List.of();
        if (rows.isEmpty()) {
            return base;
        }
        String country = countryOf(league);
        String body = bodyOf(league);
        Integer win = value(rows, POINTS_WIN, country, body);
        Integer draw = value(rows, POINTS_DRAW, country, body);
        if (win == null && draw == null) {
            return base;
        }
        CompetitionRules out = new CompetitionRules();
        out.setPointsForWin(win != null ? win : base.getPointsForWin());
        out.setPointsForDraw(draw != null ? draw : base.getPointsForDraw());
        out.setPointsForLoss(base.getPointsForLoss());
        out.setMatchFormat(base.getMatchFormat());
        out.getTieBreakingOrder().clear();
        out.getTieBreakingOrder().addAll(base.getTieBreakingOrder());
        return out;
    }

    /** {@link #rules(SaveGame, League)} for the application's current game. */
    public static CompetitionRules rules(League league) {
        return rules(EraRules.currentGame(), league);
    }

    /** A league's country: its own field, else its competition record's. */
    public static String countryOf(League league) {
        if (league.getCountryDataId() != null) {
            return league.getCountryDataId();
        }
        if (league.getCountry() != null && league.getCountry().getDataId() != null) {
            return league.getCountry().getDataId();
        }
        return EraRules.competitionScope(league.getDataId())[0];
    }

    /** A league's governing body: its pyramid's {@code body}, else its competition's {@code family}. */
    public static String bodyOf(League league) {
        String body = pyramidBody(league.getPyramidId());
        return body != null ? body : EraRules.competitionScope(league.getDataId())[1];
    }

    /** The {@code body} of a pyramid record, or null. */
    public static String pyramidBody(String pyramidId) {
        DatabaseLoader db = pyramidId != null ? DatabaseLoader.getInstance() : null;
        GameData data = db != null ? db.getGameData() : null;
        DataRecord r = data != null ? data.get(GameData.PYRAMID, pyramidId) : null;
        return r != null ? r.str("body", null) : null;
    }

    // ------------------------------------------------------------------------------------------------ links

    /** The key of one link row: pyramid, the link's first season, its lower level and the mechanism kind. */
    public static String linkKey(String pyramidId, PyramidSeason.Link link, String kind) {
        return pyramidId + ":" + link.from() + ":" + link.lower() + ":" + kind;
    }

    /** The mechanisms of a link a Sandbox may change, one kind each, in data order. */
    public static List<PyramidSeason.Mechanism> editable(PyramidSeason.Link link) {
        List<PyramidSeason.Mechanism> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        List<PyramidSeason.Mechanism> all = new ArrayList<>(link.up());
        all.addAll(link.down());
        for (PyramidSeason.Mechanism m : all) {
            if (m.kind() != null && LINK_KINDS.contains(m.kind()) && !seen.contains(m.kind())) {
                seen.add(m.kind());
                out.add(m);
            }
        }
        return out;
    }

    /** The count a mechanism moves as the data says (its pairs for test matches, else its count or per group). */
    public static int dataCount(PyramidSeason.Mechanism m) {
        if ("testMatches".equals(m.kind()) && m.pairs() != null) {
            return m.pairs();
        }
        if (m.count() != null) {
            return m.count();
        }
        return m.perGroup() != null ? m.perGroup() : 0;
    }

    /**
     * A pyramid's links as {@code game} plays them: in Sandbox, a link row the player set moves that many clubs (the
     * mechanism's count, or pairs for test matches; its era key and per-group count dropped so the number holds).
     * Outside Sandbox, or with no row set, {@code links} itself.
     */
    public static List<PyramidSeason.Link> links(SaveGame game, String pyramidId, List<PyramidSeason.Link> links) {
        Map<String, Integer> counts = linkCounts(game);
        if (counts.isEmpty() || links.isEmpty()) {
            return links;
        }
        List<PyramidSeason.Link> out = new ArrayList<>(links.size());
        for (PyramidSeason.Link l : links) {
            out.add(new PyramidSeason.Link(l.from(), l.until(), l.upper(), l.lower(),
                    override(counts, pyramidId, l, l.up()), override(counts, pyramidId, l, l.down()), l.exit()));
        }
        return List.copyOf(out);
    }

    private static List<PyramidSeason.Mechanism> override(Map<String, Integer> counts, String pyramidId,
            PyramidSeason.Link link, List<PyramidSeason.Mechanism> list) {
        List<PyramidSeason.Mechanism> out = new ArrayList<>(list.size());
        for (PyramidSeason.Mechanism m : list) {
            Integer n = m.kind() != null ? counts.get(linkKey(pyramidId, link, m.kind())) : null;
            if (n == null) {
                out.add(m);
                continue;
            }
            boolean pairs = "testMatches".equals(m.kind());
            out.add(new PyramidSeason.Mechanism(m.kind(), pairs ? m.count() : Integer.valueOf(n), null, m.by(),
                    pairs ? Integer.valueOf(n) : m.pairs(), m.pairing(), m.legs(), m.tie(), m.places(),
                    m.upperPlaces(), m.format(), m.blocking(), null, m.body(), m.chairs(), m.targetSize(),
                    m.fillFrom(), m.held(), m.lowerPlaces(), m.groupSize(), m.qualify(), m.seasons(),
                    m.minSeasons()));
        }
        return List.copyOf(out);
    }

    // ------------------------------------------------------------------------------------------------ words

    /** The name of a scoped rule ("Points for a win"). */
    public static String paramName(String param) {
        return LanguageModLoader.getValue(paramKey(param));
    }

    /** the language key of a scoped rule's name */
    static String paramKey(String param) {
        return "sandbox_param_" + param.substring(param.indexOf('.') + 1);
    }

    /** The words of a link mechanism kind ("automatic places"). */
    public static String linkKindWords(String kind) {
        return LanguageModLoader.getValue(linkKindKey(kind));
    }

    /** the language key of a link mechanism kind */
    static String linkKindKey(String kind) {
        return "sandbox_link_kind_" + kind;
    }

    /** One scoped row in words: "Points for a win: 3 (country: spain)". */
    public static String label(Rule r) {
        String where = r.kind() == Kind.WORLD ? LanguageModLoader.getValue(r.kind().labelKey())
                : LanguageModLoader.getValue(r.kind().labelKey()) + ": " + r.target();
        return LanguageModLoader.format("sandbox_scope_label", paramName(r.param()), r.value(), where);
    }

    /** The scoped rows and link counts of the career in words; empty outside Sandbox. */
    public static List<String> labels(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (Rule r : rules(game)) {
            out.add(label(r));
        }
        linkCounts(game).forEach((k, v) -> {
            String[] part = k.split(":"); // pyramid, from, lower, kind
            out.add(part.length == 4 ? LanguageModLoader.format("sandbox_link_label", part[0], part[2],
                    linkKindWords(part[3]), v)
                    : LanguageModLoader.format("sandbox_link_label", k, "", "", v));
        });
        return out;
    }
}
