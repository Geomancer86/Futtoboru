package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.badlogic.gdx.utils.JsonValue;

/**
 * MGR-01 (D73, docs/design/MANAGER_CAREER.md §2-§5): the role ladder of {@code roles/ladder.json}. The rungs
 * (secretary, secretary-manager, manager) and who holds each power on them, the staff posts, and per country the date
 * each rung and post first exists and the words shown for them. Records of later packs add or replace countries,
 * rungs and posts by id. MGR-02: a country may list clubs with their own sourced rung dates ({@link #clubFrom}) and
 * who picks their side ({@link #clubSelect}); {@code engine.club.ClubRoles} reads them for a club's rung.
 * The record checks below are the same as {@code tools/data/validate.py} check_role_ladder.
 */
public final class Ladder {

    /** The rungs in rank order (validate.py LADDER_RUNGS). */
    public static final List<String> RUNGS = Collections.unmodifiableList(
            Arrays.asList("secretary", "secretary-manager", "manager"));
    public static final Set<String> POSTS = Collections.unmodifiableSet(new TreeSet<>(Arrays.asList("trainer", "coach",
            "assistant-manager", "physio", "scout", "chief-scout", "youth-coach")));
    public static final Set<String> POWERS = Collections.unmodifiableSet(new TreeSet<>(Arrays.asList("select",
            "tactics", "train", "sign", "fee", "staff", "retained-list", "ground", "appoint")));
    public static final Set<String> HOLDERS = Collections.unmodifiableSet(new TreeSet<>(Arrays.asList("committee",
            "chairman", "top-post", "captain", "trainer", "coach")));

    /** MGR-04 (§2.2): the kinds of a club's governing body (validate.py LADDER_BODIES). */
    public static final Set<String> BODIES = Collections.unmodifiableSet(new TreeSet<>(Arrays.asList(
            "members-committee", "board", "comision-directiva")));

    /** The specs checked here (validate.py LADDER_SPECS). */
    static final Set<String> SPECS = new HashSet<>(Arrays.asList("role_ladder", "ladder_rung", "ladder_country"));

    private static final String UNSOURCED = "empty (only an `estimate` or `placeholder` may have no source)";

    /** Who holds a power on a rung; {@code or} = the per-club alternative, {@code proposer} = who proposes. */
    public record Power(String power, String holder, String or, String proposer) {
    }

    /** A rung: its rank (1 = secretary), generic name and powers. */
    public record Rung(String id, int rank, String name, Map<String, Power> powers) {
    }

    /** A staff post; {@code coveredBy} does its work, worse, before its date. */
    public record Post(String id, String name, String coveredBy) {
    }

    private record Label(String label, String nativeLabel, LocalDate from) {
    }

    /**
     * MGR-12: when the country's club bodies hold their elections: from a date, every {@code every} years, on
     * {@code month}/{@code day}, each club up to {@code spread} days later.
     */
    public record Election(LocalDate from, int every, int month, int day, int spread) {
    }

    private static final class Country {
        final Map<String, LocalDate> rungs = new LinkedHashMap<>();
        final Map<String, LocalDate> posts = new LinkedHashMap<>();
        final Map<String, List<Label>> labels = new LinkedHashMap<>();
        /** MGR-02: club id -> its own sourced rung dates */
        final Map<String, Map<String, LocalDate>> clubs = new LinkedHashMap<>();
        /** MGR-02: club id -> who picks its side on the secretary-manager rung, where sourced */
        final Map<String, String> select = new LinkedHashMap<>();
        final Map<String, LocalDate> bodies = new LinkedHashMap<>();
        /** MGR-12: the election rows, oldest first */
        final List<Election> elections = new ArrayList<>();
    }

    private final Map<String, Rung> rungs = new LinkedHashMap<>();
    private final Map<String, Post> posts = new LinkedHashMap<>();
    private final Map<String, Country> countries = new LinkedHashMap<>();

    private Ladder() {
    }

    /** @return the ladder of the loaded packs (empty when none ships {@code roles/ladder.json}) */
    public static Ladder of(GameData data) {
        List<JsonValue> list = new ArrayList<>();
        for (DataRecord r : data.records("role_ladder", null)) {
            list.add(r.json);
        }
        return parse(list);
    }

    /** @return the ladder of these {@code role_ladder} records, later ones replacing earlier ids */
    public static Ladder parse(List<JsonValue> records) {
        Ladder l = new Ladder();
        for (JsonValue rec : records) {
            for (JsonValue r = child(rec, "rungs"); r != null; r = r.next) {
                Map<String, Power> powers = new LinkedHashMap<>();
                for (JsonValue p = child(r, "powers"); p != null; p = p.next) {
                    powers.put(p.getString("power"), new Power(p.getString("power"), p.getString("holder"),
                            p.getString("or", null), p.getString("proposer", null)));
                }
                l.rungs.put(r.getString("id"), new Rung(r.getString("id"), r.getInt("rank"), r.getString("name"),
                        Collections.unmodifiableMap(powers)));
            }
            for (JsonValue p = child(rec, "posts"); p != null; p = p.next) {
                l.posts.put(p.getString("id"),
                        new Post(p.getString("id"), p.getString("name"), p.getString("coveredBy", null)));
            }
            for (JsonValue c = child(rec, "countries"); c != null; c = c.next) {
                Country country = new Country();
                for (JsonValue s = child(c, "rungs"); s != null; s = s.next) {
                    country.rungs.put(s.getString("of"), date(s.getString("from")));
                }
                for (JsonValue s = child(c, "posts"); s != null; s = s.next) {
                    country.posts.put(s.getString("of"), date(s.getString("from")));
                }
                for (JsonValue s = child(c, "bodies"); s != null; s = s.next) {
                    country.bodies.put(s.getString("of"), date(s.getString("from")));
                }
                for (JsonValue s = child(c, "elections"); s != null; s = s.next) {
                    country.elections.add(new Election(date(s.getString("from")), Math.max(1, s.getInt("every", 1)),
                            s.getInt("month", 1), s.getInt("day", 1), Math.max(0, s.getInt("spread", 0))));
                }
                country.elections.sort((a, b) -> a.from().compareTo(b.from()));
                for (JsonValue x = child(c, "labels"); x != null; x = x.next) {
                    String from = x.getString("from", null);
                    country.labels.computeIfAbsent(x.getString("of"), k -> new ArrayList<>()).add(new Label(
                            x.getString("label"), x.getString("native", null), from == null ? null : date(from)));
                }
                for (JsonValue x = child(c, "clubs"); x != null; x = x.next) {
                    Map<String, LocalDate> own = new LinkedHashMap<>();
                    for (JsonValue s = child(x, "rungs"); s != null; s = s.next) {
                        own.put(s.getString("of"), date(s.getString("from")));
                    }
                    country.clubs.put(x.getString("club"), own);
                    String select = x.getString("select", null);
                    if (select != null) {
                        country.select.put(x.getString("club"), select);
                    }
                }
                l.countries.put(c.getString("country"), country);
            }
        }
        return l;
    }

    private static JsonValue child(JsonValue v, String field) {
        JsonValue x = v == null ? null : v.get(field);
        return x != null && x.isArray() ? x.child : null;
    }

    /** {@code yyyy}, {@code yyyy-mm} or {@code yyyy-mm-dd} -> its first day. */
    static LocalDate date(String s) {
        String[] p = s.split("-");
        return LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                p.length > 2 ? Integer.parseInt(p[2]) : 1);
    }

    /** @return the countries the ladder has rows for */
    public Set<String> countries() {
        return Collections.unmodifiableSet(countries.keySet());
    }

    /** @return the rung with this id, or null */
    public Rung rung(String id) {
        return rungs.get(id);
    }

    /** @return the post with this id, or null */
    public Post post(String id) {
        return posts.get(id);
    }

    /**
     * @return the highest rung any club of the country may hold on the date (MGR-02 adds each club's own date), or
     *         null when the country has no row or the date is before its first rung
     */
    public String rungAt(String country, LocalDate date) {
        Country c = countries.get(country);
        if (c == null) {
            return null;
        }
        String best = null;
        for (String r : RUNGS) {
            LocalDate from = c.rungs.get(r);
            if (from != null && !from.isAfter(date)) {
                best = r;
            }
        }
        return best;
    }

    /**
     * MGR-04: the kind of governing body a club of the country has on the date by default: the body whose
     * {@code from} is the latest not after it, or null when the country has no row or no body yet
     */
    public String bodyAt(String country, LocalDate date) {
        Country c = countries.get(country);
        if (c == null || date == null) {
            return null;
        }
        String best = null;
        LocalDate bestFrom = null;
        for (Map.Entry<String, LocalDate> e : c.bodies.entrySet()) {
            if (!e.getValue().isAfter(date) && (bestFrom == null || e.getValue().isAfter(bestFrom))) {
                best = e.getKey();
                bestFrom = e.getValue();
            }
        }
        return best;
    }

    /**
     * MGR-12: the election row in force in the country on the date (the latest {@code from} not after it), or null
     * when the country holds none
     */
    public Election electionAt(String country, LocalDate date) {
        Country c = countries.get(country);
        if (c == null || date == null) {
            return null;
        }
        Election best = null;
        for (Election e : c.elections) {
            if (!e.from().isAfter(date)) {
                best = e;
            }
        }
        return best;
    }

    /** @return the date the rung first exists in the country, or null when the country never has it */
    public LocalDate rungFrom(String country, String rung) {
        Country c = countries.get(country);
        return c == null ? null : c.rungs.get(rung);
    }

    /** MGR-02: @return the club's own sourced date for the rung, or null when the data has none */
    public LocalDate clubFrom(String country, String club, String rung) {
        Country c = countries.get(country);
        Map<String, LocalDate> own = c == null ? null : c.clubs.get(club);
        return own == null ? null : own.get(rung);
    }

    /** MGR-02: @return who picks the club's side where the rung leaves it club by club (sourced), or null */
    public String clubSelect(String country, String club) {
        Country c = countries.get(country);
        return c == null ? null : c.select.get(club);
    }

    /** @return true when the post exists in the country on the date (before it, {@link Post#coveredBy} covers it) */
    public boolean postOpen(String country, String post, LocalDate date) {
        Country c = countries.get(country);
        LocalDate from = c == null ? null : c.posts.get(post);
        return from != null && !from.isAfter(date);
    }

    /** @return the posts open in the country on the date, in data order */
    public List<String> postsOpen(String country, LocalDate date) {
        List<String> out = new ArrayList<>();
        Country c = countries.get(country);
        if (c != null) {
            for (Map.Entry<String, LocalDate> e : c.posts.entrySet()) {
                if (!e.getValue().isAfter(date)) {
                    out.add(e.getKey());
                }
            }
        }
        return out;
    }

    /**
     * @return the on-screen word for a rung or post in the country on the date: the latest label whose {@code from}
     *         is not after it (undated = always), else the rung's or post's generic name, else the id
     */
    public String label(String country, String of, LocalDate date) {
        Label l = labelOf(country, of, date);
        if (l != null) {
            return l.label();
        }
        if (rungs.containsKey(of)) {
            return rungs.get(of).name();
        }
        return posts.containsKey(of) ? posts.get(of).name() : of;
    }

    /** @return the local term shown in italics beside the label (Argentina: {@code entrenador}), or null */
    public String nativeLabel(String country, String of, LocalDate date) {
        Label l = labelOf(country, of, date);
        return l == null ? null : l.nativeLabel();
    }

    private Label labelOf(String country, String of, LocalDate date) {
        Country c = countries.get(country);
        List<Label> list = c == null ? null : c.labels.get(of);
        Label best = null;
        for (Label l : list == null ? Collections.<Label>emptyList() : list) {
            boolean applies = l.from() == null || !l.from().isAfter(date);
            boolean later = best == null || best.from() == null || l.from() != null && l.from().isAfter(best.from());
            if (applies && later) {
                best = l;
            }
        }
        return best;
    }

    /** @return who holds the power on the rung, or null when either is unknown */
    public String holder(String rung, String power) {
        Power p = power(rung, power);
        return p == null ? null : p.holder();
    }

    /** @return who holds the power on the rung (null when unknown) */
    public Power power(String rung, String power) {
        Rung r = rungs.get(rung);
        return r == null ? null : r.powers().get(power);
    }

    // ------------------------------------------------------------------------------------------------- checks

    /** Adds the ladder enums (validate.py ENUMS.update in the MGR-01 block). */
    static void enums(Map<String, Set<String>> enums) {
        enums.put("ladder_rung", new TreeSet<>(RUNGS));
        enums.put("ladder_post", new TreeSet<>(POSTS));
        enums.put("ladder_power", new TreeSet<>(POWERS));
        enums.put("power_holder", new TreeSet<>(HOLDERS));
    }

    private static List<JsonValue> items(JsonValue v, String field) {
        List<JsonValue> out = new ArrayList<>();
        for (JsonValue x = child(v, field); x != null; x = x.next) {
            out.add(x.isObject() ? x : null);
        }
        return out;
    }

    private static String str(JsonValue v, String field) {
        JsonValue x = v == null ? null : v.get(field);
        return x != null && x.isString() ? x.asString() : null;
    }

    private static boolean unsourced(JsonValue v) {
        JsonValue src = v.get("sources");
        return src != null && src.isArray() && src.size == 0
                && !GameData.UNSOURCED_OK.contains(v.getString("confidence", ""));
    }

    /** yyyy / yyyy-mm / yyyy-mm-dd as a sortable number (a missing month or day counts as 0, as validate.py). */
    private static long dateKey(String d) {
        if (d == null || !GameData.DATE_RE.matcher(d).matches()) {
            return 0;
        }
        String[] p = d.split("-");
        return Long.parseLong(p[0]) * 10000 + (p.length > 1 ? Long.parseLong(p[1]) * 100 : 0)
                + (p.length > 2 ? Long.parseLong(p[2]) : 0);
    }

    /** Same checks as validate.py check_role_ladder. */
    static void check(String spec, JsonValue v, String where, DataReport report) {
        switch (spec) {
        case "role_ladder":
            checkLadder(v, where, report);
            break;
        case "ladder_rung":
            checkRung(v, where, report);
            break;
        default:
            checkCountry(v, where, report);
        }
    }

    private static void checkLadder(JsonValue v, String where, DataReport report) {
        Set<String> rungIds = new HashSet<>();
        Set<String> ranks = new HashSet<>();
        Set<String> postIds = new HashSet<>();
        Set<String> countryIds = new HashSet<>();
        List<JsonValue> rs = items(v, "rungs");
        for (int i = 0; i < rs.size(); i++) {
            JsonValue r = rs.get(i);
            if (r == null) {
                continue;
            }
            String id = str(r, "id");
            JsonValue rv = r.get("rank");
            String rank = rv != null && rv.isLong() ? String.valueOf(rv.asLong()) : null;
            if (!rungIds.add(id)) {
                report.error(where + ".rungs[" + i + "]", "rung `" + id + "` listed twice");
            }
            if (!ranks.add(rank)) {
                report.error(where + ".rungs[" + i + "]", "rank " + rank + " listed twice");
            }
        }
        List<JsonValue> ps = items(v, "posts");
        for (int i = 0; i < ps.size(); i++) {
            JsonValue p = ps.get(i);
            if (p == null) {
                continue;
            }
            String id = str(p, "id");
            if (!postIds.add(id)) {
                report.error(where + ".posts[" + i + "]", "post `" + id + "` listed twice");
            }
            if (id != null && id.equals(str(p, "coveredBy"))) {
                report.error(where + ".posts[" + i + "]", "post `" + id + "` covers itself");
            }
        }
        List<JsonValue> cs = items(v, "countries");
        for (int i = 0; i < cs.size(); i++) {
            JsonValue c = cs.get(i);
            if (c != null && !countryIds.add(str(c, "country"))) {
                report.error(where + ".countries[" + i + "]", "country `" + str(c, "country") + "` listed twice");
            }
        }
        if (unsourced(v)) {
            report.error(where + ".sources", UNSOURCED);
        }
    }

    private static void checkRung(JsonValue v, String where, DataReport report) {
        JsonValue rank = v.get("rank");
        if (rank != null && rank.isLong() && rank.asLong() < 1) {
            report.error(where + ".rank", rank.asLong() + " must be 1 or more");
        }
        Map<String, Integer> count = new LinkedHashMap<>();
        for (JsonValue p : items(v, "powers")) {
            if (p != null) {
                count.merge(String.valueOf(str(p, "power")), 1, Integer::sum);
            }
        }
        for (String power : POWERS) {
            int n = count.getOrDefault(power, 0);
            if (n == 0) {
                report.error(where + ".powers", "rung `" + str(v, "id") + "` has no holder for power `" + power + "`");
            } else if (n > 1) {
                report.error(where + ".powers", "power `" + power + "` listed " + n + " times");
            }
        }
    }

    private static void checkCountry(JsonValue v, String where, DataReport report) {
        Map<String, String> steps = new LinkedHashMap<>();
        for (String field : new String[] { "rungs", "posts" }) {
            Set<String> allowed = "rungs".equals(field) ? new TreeSet<>(RUNGS) : POSTS;
            List<JsonValue> list = items(v, field);
            for (int i = 0; i < list.size(); i++) {
                JsonValue s = list.get(i);
                if (s == null) {
                    continue;
                }
                String w = where + "." + field + "[" + i + "]";
                String of = str(s, "of");
                if (!allowed.contains(of)) {
                    report.error(w + ".of", "`" + of + "` is not one of " + allowed);
                } else if (steps.containsKey(of)) {
                    report.error(w + ".of", "`" + of + "` listed twice");
                } else {
                    steps.put(of, str(s, "from"));
                }
                if (unsourced(s)) {
                    report.error(w + ".sources", UNSOURCED);
                }
            }
        }
        Set<String> bodies = new HashSet<>();
        List<JsonValue> bs = items(v, "bodies");
        for (int i = 0; i < bs.size(); i++) {
            JsonValue s = bs.get(i);
            if (s == null) {
                continue;
            }
            String w = where + ".bodies[" + i + "]";
            String of = str(s, "of");
            if (!BODIES.contains(of)) {
                report.error(w + ".of", "`" + of + "` is not one of " + BODIES);
            } else if (!bodies.add(of)) {
                report.error(w + ".of", "`" + of + "` listed twice");
            }
            if (unsourced(s)) {
                report.error(w + ".sources", UNSOURCED);
            }
        }
        if (!steps.containsKey("secretary")) {
            report.error(where + ".rungs", "needs the `secretary` rung (the base of the ladder)");
        }
        List<String> held = new ArrayList<>();
        for (String r : RUNGS) {
            if (steps.containsKey(r)) {
                held.add(r);
            }
        }
        for (int i = 0; i + 1 < held.size(); i++) {
            String lower = held.get(i);
            String upper = held.get(i + 1);
            if (dateKey(steps.get(upper)) < dateKey(steps.get(lower))) {
                report.error(where + ".rungs", "`" + upper + "` (" + steps.get(upper) + ") comes before `" + lower
                        + "` (" + steps.get(lower) + ")");
            }
        }
        Set<List<String>> labelled = new HashSet<>();
        List<JsonValue> labels = items(v, "labels");
        for (int i = 0; i < labels.size(); i++) {
            JsonValue l = labels.get(i);
            if (l == null) {
                continue;
            }
            String of = str(l, "of");
            if (!RUNGS.contains(of) && !POSTS.contains(of)) {
                report.error(where + ".labels[" + i + "].of", "`" + of + "` is not a rung or a post");
            }
            if (!labelled.add(Arrays.asList(of, str(l, "from")))) {
                report.error(where + ".labels[" + i + "]", "`" + of + "` labelled twice from the same date");
            }
        }
        for (String r : held) {
            boolean undated = false;
            for (List<String> key : labelled) {
                undated |= r.equals(key.get(0)) && Objects.isNull(key.get(1));
            }
            if (!undated) {
                report.error(where + ".labels", "rung `" + r + "` has no undated label");
            }
        }
        checkClubs(v, where, steps, report);
    }

    /** MGR-02: a club's own rungs exist in the country, are not before its date and come in rank order. */
    private static void checkClubs(JsonValue v, String where, Map<String, String> steps, DataReport report) {
        Set<String> seen = new HashSet<>();
        List<JsonValue> clubs = items(v, "clubs");
        for (int i = 0; i < clubs.size(); i++) {
            JsonValue c = clubs.get(i);
            if (c == null) {
                continue;
            }
            String w = where + ".clubs[" + i + "]";
            if (!seen.add(str(c, "club"))) {
                report.error(w, "club `" + str(c, "club") + "` listed twice");
            }
            String select = str(c, "select");
            if (select != null && !"committee".equals(select) && !"top-post".equals(select)) {
                report.error(w + ".select", "`" + select + "` is not `committee` or `top-post`");
            }
            Map<String, String> mine = new LinkedHashMap<>();
            List<JsonValue> own = items(c, "rungs");
            for (int j = 0; j < own.size(); j++) {
                JsonValue s = own.get(j);
                if (s == null) {
                    continue;
                }
                String sw = w + ".rungs[" + j + "]";
                String of = str(s, "of");
                if (!RUNGS.contains(of)) {
                    report.error(sw + ".of", "`" + of + "` is not one of " + RUNGS);
                    continue;
                }
                if (mine.containsKey(of)) {
                    report.error(sw + ".of", "`" + of + "` listed twice");
                    continue;
                }
                mine.put(of, str(s, "from"));
                if (!steps.containsKey(of)) {
                    report.error(sw + ".of", "the country has no `" + of + "` rung");
                } else if (dateKey(str(s, "from")) < dateKey(steps.get(of))) {
                    report.error(sw + ".from",
                            str(s, "from") + " is before the country's `" + of + "` (" + steps.get(of) + ")");
                }
                if (unsourced(s)) {
                    report.error(sw + ".sources", UNSOURCED);
                }
            }
            List<String> held = new ArrayList<>();
            for (String r : RUNGS) {
                if (mine.containsKey(r)) {
                    held.add(r);
                }
            }
            for (int k = 0; k + 1 < held.size(); k++) {
                String lower = held.get(k);
                String upper = held.get(k + 1);
                if (dateKey(mine.get(upper)) < dateKey(mine.get(lower))) {
                    report.error(w + ".rungs", "`" + upper + "` (" + mine.get(upper) + ") comes before `" + lower
                            + "` (" + mine.get(lower) + ")");
                }
            }
        }
    }
}
