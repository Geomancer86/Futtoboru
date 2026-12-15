package com.rndmodgames.futtoboru.system.data;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.badlogic.gdx.utils.JsonValue;

/**
 * C2-01 (D73, docs/design/COMPETITIONS_V2.md §2): the enums and record checks of {@code pyramids.json}, a competition's
 * dated {@code format} / {@code table} / {@code stages} blocks and {@code qualification.json} that a field spec can't
 * say (same lists and checks as {@code tools/data/validate.py}; the cross-file check of a pyramid's body stays there).
 * Data only: nothing in the game reads these records yet.
 */
final class CompetitionsV2Checks {

    /** 1888-89, 1899-1900, or 1891 (a calendar-year season). */
    static final Pattern SEASON_KEY_RE = Pattern.compile("^(\\d{4})(-(\\d{2}|\\d{4}))?$");
    private static final String ROUND_TOKEN = "(?:Q[1-9]\\d*|[1-9]\\d*|QF|SF|F|G)"; // C2-12: G = a groups stage
    /** One round or a range: {@code 1-SF}, {@code Q1-Q4}, {@code F}. */
    static final Pattern ROUNDS_RE = Pattern.compile("^" + ROUND_TOKEN + "(?:-" + ROUND_TOKEN + ")?$");
    /** C2-13: a {@code STAGE} edge's stage: the last n clubs ({@code L16}), {@code QF}, {@code SF}, {@code F}. */
    static final Pattern STAGE_RE = Pattern.compile("^(?:L[1-9]\\d*|QF|SF|F|PT|GW|G[A-Z]|K[1-9])$"); // ARG67-14 PT; ARG67-05a GW group winners, GA.. a group; ARG67-28 K1.. a bracket's entry stage

    /** The specs checked here (same set as validate.py COMPETITIONS_V2_SPECS). */
    static final Set<String> SPECS = new HashSet<>(Arrays.asList("pyramid", "pyramid_level", "pyramid_link",
            "pyramid_move", "competition_format", "competition_entry", "table_block", "stage_block", "qualification",
            "qualification_edge", "entry_exempt", "tie_block", "cup_structure", "structure_stage", "structure_exempt",
            "structure_opt_in", "division_formation", "division_lapse", "depth_block"));

    private static final String[] POSITIVE = { "count", "perGroup", "pairs", "groupSize", "qualify", "seasons",
            "minSeasons", "chairs", "targetSize", "level", "lower", "upper", "groups", "perAssociation",
            "qualifyingRounds", "properClubs", "minimumClubs" };

    /** Move kind -> the fields it needs (any one of each group). */
    private static final Map<String, String[][]> MOVE_NEEDS = new LinkedHashMap<>();
    static {
        MOVE_NEEDS.put("auto", new String[][] { { "count", "perGroup" } });
        MOVE_NEEDS.put("testMatches", new String[][] { { "pairs" } });
        MOVE_NEEDS.put("playoff", new String[][] { { "places" } });
        MOVE_NEEDS.put("promocion", new String[][] { { "upperPlaces" }, { "lowerPlaces" } });
        MOVE_NEEDS.put("round", new String[][] { { "groupSize" }, { "count" } });
        MOVE_NEEDS.put("reElection", new String[][] { { "count" }, { "body" } });
        MOVE_NEEDS.put("election", new String[][] { { "body" } });
        MOVE_NEEDS.put("averages", new String[][] { { "seasons" } });
        MOVE_NEEDS.put("assign", new String[][] { { "by" } });
        MOVE_NEEDS.put("closed", new String[0][]);
        MOVE_NEEDS.put("expand", new String[][] { { "targetSize" } });
        // FIX-NAC67-E: a reclassification stage (the AFA's Reclasificatorio): its competition, the seats, the entrants
        MOVE_NEEDS.put("reclassification", new String[][] { { "competition" }, { "count" }, { "upperPlaces" },
                { "lowerPlaces" } });
    }

    private CompetitionsV2Checks() {
    }

    /** Adds the enums of these records (validate.py ENUMS.update in the C2-01 block). */
    static void enums(Map<String, Set<String>> enums) {
        enums.put("pyramid_move", new TreeSet<>(MOVE_NEEDS.keySet()));
        enums.put("tie_rule", set("EXTRA_TIME", "AWAY_GOALS", "AGGREGATE", "REPLAY:SWAP", "REPLAY:SAME",
                "REPLAY:NEUTRAL", "REPLAY:SWAP*", "REPLAY:SAME*", "REPLAY:NEUTRAL*", "PLAYOFF_NEUTRAL", "COIN_TOSS",
                "LOTS", "PENALTIES", "UPPER_STAYS", "SHARED", "CORNERS"));
        enums.put("table_order", set("POINTS", "GOAL_AVERAGE", "GOAL_DIFFERENCE", "GOALS_SCORED", "GOALS_CONCEDED",
                "HEAD_TO_HEAD", "HEAD_TO_HEAD_GOALS", "WINS", "LOTS"));
        enums.put("table_tie", set("ORDER", "PLAYOFF_NEUTRAL", "PLAYOFF_TWO_LEGS"));
        enums.put("stage_kind", set("knockout", "groups", "table", "bracket")); // ARG67-28: bracket
        enums.put("draw_kind", set("open", "seeded", "regional", "pots", "fixed", "level")); // C2-12: level
        enums.put("venue_kind", set("home", "neutral", "data"));
        enums.put("pairing", set("cross", "data"));
        enums.put("playoff_format", set("bracket", "mini-league"));
        enums.put("assign_by", set("latitude", "area", "data"));
        enums.put("exempt_who", set("holder", "level", "previous-run", "data"));
        enums.put("qualification_source", set("LEAGUE_PLACE", "CUP_WINNER", "CUP_RUNNER_UP_IF_DOUBLE", "HOLDER",
                "INVITATION", "NOMINEE", "PYRAMID", "STAGE",
                // CONT-05 (CONTINENTAL_CUPS 3.1): the continental entry edges
                "CHAMPION", "RUNNER_UP", "WINNER_OF", "WITHDRAWAL",
                // CONT-06: the Mitropa Cup's national slots
                "REGIONAL",
                // ARG67-12: a fixed place and a deciding match
                "FIXED", "PLAYOFF"));
        enums.put("qualification_tie_rule", set("EXTRA_TIME", "REPLAY", "PENALTIES", "GOALS_FOR"));
        enums.put("qualification_venue", set("home", "neutral"));
        enums.put("qualification_constraint", set("oneClubPerCity", "notAlreadyIn"));
        enums.put("authority_kind", set("international", "national", "league", "county", "regional", "federation"));
        enums.put("qualification_season", set("current", "previous")); // ARG67-03
        enums.put("qualification_fallback", set("NEXT_PLACE", "RUNNER_UP", "NONE"));
        enums.put("structure_who", set("holder")); // C2-11
        enums.put("formed_by", set("data", "vote", "replaces")); // C2-09
    }

    private static Set<String> set(String... values) {
        return new TreeSet<>(Arrays.asList(values));
    }

    /** @return the start year of a season key ({@code 1888-89}, {@code 1899-1900}, {@code 1891}), or null */
    static Integer seasonStart(JsonValue v) {
        if (v == null || !v.isString()) {
            return null;
        }
        Matcher m = SEASON_KEY_RE.matcher(v.asString());
        if (!m.matches()) {
            return null;
        }
        int start = Integer.parseInt(m.group(1));
        String end = m.group(3);
        if (end != null && Integer.parseInt(end) != (end.length() == 2 ? (start + 1) % 100 : start + 1)) {
            return null;
        }
        return start;
    }

    private static boolean has(JsonValue v, String k) {
        JsonValue x = v.get(k);
        return x != null && !x.isNull();
    }

    private static boolean nonEmpty(JsonValue v, String k) {
        JsonValue x = v.get(k);
        return x != null && !x.isNull() && !(x.isArray() && x.size == 0) && !(x.isBoolean() && !x.asBoolean());
    }

    private static Long whole(JsonValue v, String k) {
        JsonValue x = v.get(k);
        return x != null && x.isLong() ? x.asLong() : null;
    }

    private static boolean listHas(JsonValue list, String value) {
        for (JsonValue x = list != null && list.isArray() ? list.child : null; x != null; x = x.next) {
            if (x.isString() && value.equals(x.asString())) {
                return true;
            }
        }
        return false;
    }

    /** Same checks as validate.py check_competitions_v2. */
    static void check(String spec, JsonValue v, String where, DataReport report) {
        Integer from = seasonStart(v.get("from"));
        Integer until = seasonStart(v.get("until"));
        if (from != null && until != null && until < from) {
            report.error(where + ".until", "`" + v.getString("until") + "` is before `" + v.getString("from") + "`");
        }
        if ("pyramid".equals(spec) || "qualification".equals(spec)) {
            JsonValue src = v.get("sources");
            if (src != null && src.isArray() && src.size == 0
                    && !GameData.UNSOURCED_OK.contains(v.getString("confidence", ""))) {
                report.error(where + ".sources", "empty (only an `estimate` or `placeholder` may have no source)");
            }
        }
        for (String k : POSITIVE) {
            Long n = whole(v, k);
            if (n != null && n < 1) {
                report.error(where + "." + k, n + " must be 1 or more");
            }
        }
        Long legs = whole(v, "legs");
        if (legs != null && legs != 1 && legs != 2) {
            report.error(where + ".legs", legs + " is not 1 or 2");
        }
        if (listHas(v.get("tie"), "AGGREGATE") && (legs == null || legs != 2)) {
            report.error(where + ".tie", "`AGGREGATE` needs `legs: 2`");
        }
        switch (spec) {
        case "pyramid":
            checkPyramidLevels(v, where, report);
            break;
        case "pyramid_link": {
            if (!nonEmpty(v, "up") && !nonEmpty(v, "down") && !nonEmpty(v, "exit")) {
                report.error(where, "a link needs at least one of `up` / `down` / `exit`");
            }
            Long upper = whole(v, "upper");
            Long lower = whole(v, "lower");
            if ((nonEmpty(v, "up") || nonEmpty(v, "down")) && upper == null) {
                report.error(where, "`up` / `down` need the `upper` level");
            }
            if (upper != null && lower != null && upper >= lower) {
                report.error(where, "`upper` " + upper + " must be above (smaller than) `lower` " + lower);
            }
            break;
        }
        case "pyramid_move": {
            String kind = v.getString("kind", null);
            String[][] needs = kind == null ? null : MOVE_NEEDS.get(kind);
            for (String[] need : needs == null ? new String[0][] : needs) {
                boolean any = false;
                for (String k : need) {
                    any |= has(v, k);
                }
                if (!any) {
                    report.error(where, "a `" + kind + "` move needs `" + String.join("` or `", need) + "`");
                }
            }
            break;
        }
        case "table_block": {
            JsonValue pts = v.get("points");
            if (pts != null && pts.isArray()) {
                boolean ok = pts.size == 3;
                for (JsonValue x = pts.child; x != null; x = x.next) {
                    ok &= x.isLong();
                }
                if (!ok) {
                    report.error(where + ".points", "expected three whole numbers: win, draw, loss");
                }
            }
            JsonValue order = v.get("order");
            if (order != null && order.isArray() && order.size > 0 && order.child.isString()
                    && !"POINTS".equals(order.child.asString())) {
                report.error(where + ".order", "the order starts with `POINTS`");
            }
            break;
        }
        case "tie_block": { // C2-11
            JsonValue rounds = v.get("rounds");
            if (rounds != null && rounds.isString() && !ROUNDS_RE.matcher(rounds.asString()).matches()) {
                report.error(where + ".rounds", "`" + rounds.asString()
                        + "` is not a round or range (Q1.., 1.., QF, SF, F; e.g. `1-SF`)");
            }
            Integer agf = seasonStart(v.get("awayGoalsFrom"));
            if (agf != null && !listHas(v.get("tie"), "AWAY_GOALS")) {
                report.error(where + ".awayGoalsFrom", "`awayGoalsFrom` without `AWAY_GOALS` in `tie`");
            }
            break;
        }
        case "stage_block": {
            String kind = v.getString("kind", null);
            JsonValue rounds = v.get("rounds");
            if ("knockout".equals(kind) && (rounds == null || rounds.isNull())) {
                report.error(where, "a `knockout` stage needs `rounds`");
            }
            JsonValue draws = v.get("draws"); // ARG67-28
            if ("bracket".equals(kind) && (draws == null || !draws.isArray() || draws.size == 0)) {
                report.error(where, "a `bracket` stage needs `draws` (one per stage)");
            }
            if (rounds != null && rounds.isString() && !ROUNDS_RE.matcher(rounds.asString()).matches()) {
                report.error(where + ".rounds", "`" + rounds.asString()
                        + "` is not a round or range (Q1.., 1.., QF, SF, F; e.g. `1-SF`)");
            }
            if ("groups".equals(kind)) {
                for (String k : new String[] { "groupSize", "qualify" }) {
                    if (!has(v, k)) {
                        report.error(where, "a `groups` stage needs `" + k + "`");
                    }
                }
            }
            break;
        }
        case "structure_stage": // C2-11
        case "structure_exempt": {
            String key = "structure_stage".equals(spec) ? "rounds" : "round";
            JsonValue r = v.get(key);
            if (r != null && r.isString() && !ROUNDS_RE.matcher(r.asString()).matches()) {
                report.error(where + "." + key, "`" + r.asString() + "` is not a round or range (Q1.., 1.., QF, SF, F)");
            }
            if ("structure_stage".equals(spec) && "groups".equals(v.getString("kind", null))) { // C2-12
                for (String k : new String[] { "groupSize", "qualify" }) {
                    if (!has(v, k)) {
                        report.error(where, "a `groups` stage needs `" + k + "`");
                    }
                }
                String then = v.getString("then", null);
                if (then != null && (!ROUNDS_RE.matcher(then).matches() || "G".equals(then))) {
                    report.error(where + ".then", "`" + then + "` is not a knockout round (1.., QF, SF, F)");
                }
            } else if ("structure_stage".equals(spec) && r != null && r.isString() && "G".equals(r.asString())) {
                report.error(where + ".rounds", "round `G` is a `groups` stage's: give `kind: groups`");
            }
            if ("structure_exempt".equals(spec)) {
                int named = 0;
                for (String k : new String[] { "level", "league", "who" }) {
                    named += has(v, k) ? 1 : 0;
                }
                if (named != 1) {
                    report.error(where, "an `exemptRound` rule names exactly one of `level` / `league` / `who`");
                }
            }
            break;
        }
        case "entry_exempt": {
            JsonValue r = v.get("round");
            if (r != null && r.isString() && !ROUNDS_RE.matcher(r.asString()).matches()) {
                report.error(where + ".round", "`" + r.asString() + "` is not a round (Q1.., 1.., QF, SF, F)");
            }
            if ("level".equals(v.getString("who", null)) && !has(v, "level")) {
                report.error(where, "`who: level` needs `level`");
            }
            break;
        }
        case "qualification_edge":
            checkEdge(v, where, report);
            break;
        default:
            break;
        }
    }

    private static void checkPyramidLevels(JsonValue v, String where, DataReport report) {
        Set<Long> levels = new HashSet<>();
        JsonValue lv = v.get("levels");
        for (JsonValue x = lv != null && lv.isArray() ? lv.child : null; x != null; x = x.next) {
            if (x.isObject() && whole(x, "level") != null) {
                levels.add(whole(x, "level"));
            }
        }
        JsonValue links = v.get("links");
        int i = 0;
        for (JsonValue ln = links != null && links.isArray() ? links.child : null; ln != null; ln = ln.next, i++) {
            if (!ln.isObject()) {
                continue;
            }
            for (String k : new String[] { "upper", "lower" }) {
                Long n = whole(ln, k);
                if (n != null && !levels.contains(n)) {
                    report.error(where + ".links[" + i + "]." + k, "level " + n + " is not in `levels`");
                }
            }
        }
    }

    private static void checkEdge(JsonValue v, String where, DataReport report) {
        String src = v.getString("source", null);
        if (src == null) {
            return;
        }
        switch (src) {
        case "LEAGUE_PLACE": {
            int scopes = 0;
            for (String k : List.of("competition", "pyramid", "topFlights")) {
                scopes += nonEmpty(v, k) ? 1 : 0;
            }
            if (scopes != 1) {
                report.error(where, "a `LEAGUE_PLACE` edge names exactly one of `competition` / `pyramid` / `topFlights`");
            }
            if (!nonEmpty(v, "places")) {
                report.error(where, "a `LEAGUE_PLACE` edge needs `places`");
            }
            if (has(v, "pyramid") && !has(v, "level")) {
                report.error(where, "a `LEAGUE_PLACE` edge on a pyramid needs `level`");
            }
            break;
        }
        case "CUP_WINNER":
        case "CUP_RUNNER_UP_IF_DOUBLE":
            if (!has(v, "competition")) {
                report.error(where, "a `" + src + "` edge needs `competition`");
            }
            break;
        case "CHAMPION":
        case "RUNNER_UP": // CONT-05: a league's place 1 / 2
            if (has(v, "competition") == has(v, "pyramid")) {
                report.error(where, "a `" + src + "` edge names exactly one of `competition` / `pyramid`");
            }
            if (has(v, "pyramid") && !has(v, "level")) {
                report.error(where, "a `" + src + "` edge on a pyramid needs `level`");
            }
            break;
        case "WINNER_OF":
            if (!has(v, "competition")) {
                report.error(where, "a `WINNER_OF` edge needs `competition`");
            }
            break;
        case "WITHDRAWAL":
            if (!nonEmpty(v, "clubs") && !has(v, "competition")) {
                report.error(where, "a `WITHDRAWAL` edge names `clubs` or a `competition`");
            }
            break;
        case "INVITATION": // CONT-06: named clubs, or a city list read down one table
            if (!nonEmpty(v, "clubs") && !nonEmpty(v, "cities")) {
                report.error(where, "an `INVITATION` edge names `clubs` or `cities`");
            }
            if (nonEmpty(v, "cities") && has(v, "competition") == has(v, "pyramid")) {
                report.error(where, "an `INVITATION` edge with `cities` names exactly one of `competition` / `pyramid`");
            }
            break;
        case "REGIONAL": // CONT-06
            if (!has(v, "country")) {
                report.error(where, "a `REGIONAL` edge needs `country`");
            }
            if (has(v, "competition") && has(v, "pyramid")) {
                report.error(where, "a `REGIONAL` edge names at most one of `competition` / `pyramid`");
            }
            break;
        case "FIXED": // ARG67-12: named clubs, or a league's clubs at its places
            if (!nonEmpty(v, "clubs") && !tableEntrants(v)) {
                report.error(where, "a `FIXED` edge names `clubs` or one table (`competition` / `pyramid` + `level`) with `places`");
            }
            break;
        case "PLAYOFF": { // ARG67-12: two entrants and a rule for a level match
            if (miniPlayoff(v)) {
                break; // ARG67-23: a league mini-tournament's winner: its block decides the matches
            }
            if (!has(v, "tieRule")) {
                report.error(where, "a `PLAYOFF` edge needs `tieRule`");
            }
            JsonValue named = v.get("clubs");
            JsonValue ranked = v.get("places");
            // ARG67-05b: one named club is enough when `count` says the real match had more entrants (the rest are outside the world)
            boolean namedOk = named != null && (named.size >= 2 || (named.size == 1 && whole(v, "count") != null && whole(v, "count") >= 2));
            boolean rankedOk = tableEntrants(v) && ranked.size >= 2;
            if (!namedOk && !rankedOk) {
                report.error(where, "a `PLAYOFF` edge names at least two `clubs`, or a table's at least two `places`");
            }
            break;
        }
        case "PYRAMID":
            if (!has(v, "pyramid")) {
                report.error(where, "a `PYRAMID` edge needs `pyramid`");
            }
            break;
        case "STAGE":
            if (!has(v, "stage")) {
                report.error(where, "a `STAGE` edge needs `stage`");
            }
            break;
        default:
            break;
        }
        // C2-13: the stage a STAGE edge reads, the round an edge's clubs enter, fill on a table edge only
        JsonValue stage = v.get("stage");
        if (stage != null && stage.isString() && !STAGE_RE.matcher(stage.asString()).matches()) {
            report.error(where + ".stage", "`" + stage.asString() + "` is not a stage (L16 = the last sixteen, QF, SF, F, GW = group winners, GA.. = a group, K1.. = a bracket's entry stage)");
        }
        JsonValue round = v.get("round");
        if (round != null && round.isString() && (!ROUNDS_RE.matcher(round.asString()).matches()
                || round.asString().contains("-") || "G".equals(round.asString()))) {
            report.error(where + ".round", "`" + round.asString() + "` is not a round (Q1.., 1.., QF, SF, F)");
        }
        if (nonEmpty(v, "fill") && !"LEAGUE_PLACE".equals(src)) {
            report.error(where + ".fill", "`fill` is a `LEAGUE_PLACE` edge's");
        }
        if (nonEmpty(v, "perSection") && (!"LEAGUE_PLACE".equals(src) || nonEmpty(v, "fill"))) {
            report.error(where + ".perSection", "`perSection` is a `LEAGUE_PLACE` edge's, without `fill`");
        }
        if (nonEmpty(v, "season") && !"LEAGUE_PLACE".equals(src) && !("PLAYOFF".equals(src) && miniPlayoff(v))) {
            report.error(where + ".season", "`season` is a `LEAGUE_PLACE` edge's (or a mini-tournament `PLAYOFF`'s)");
        }
        if ((has(v, "tieRule") || has(v, "venue")) && !"PLAYOFF".equals(src)) {
            report.error(where + ".tieRule", "`tieRule` and `venue` are a `PLAYOFF` edge's");
        }
    }

    /** ARG67-12: an edge that reads one table at its places (a pyramid also names its level). */
    /** ARG67-23: a {@code PLAYOFF} edge read from a league mini-tournament: a competition, no places, no pyramid */
    private static boolean miniPlayoff(JsonValue v) {
        return has(v, "competition") && !nonEmpty(v, "places") && !has(v, "pyramid");
    }

    private static boolean tableEntrants(JsonValue v) {
        if (!nonEmpty(v, "places") || has(v, "competition") == has(v, "pyramid")) {
            return false;
        }
        return !has(v, "pyramid") || v.get("level") != null;
    }
}
