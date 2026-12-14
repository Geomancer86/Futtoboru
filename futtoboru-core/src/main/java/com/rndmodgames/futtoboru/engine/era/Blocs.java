package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ASM-03 (D89, D80): the blocs of a country's clubs, computed from the world and never listed. {@code politics/blocs.json}
 * holds bloc rows (a bloc kind, a {@code criterion}, an {@code op} and a {@code value}, dated by {@code from}/{@code to}
 * years and optionally one {@code country}): a club is in a bloc when every row of that bloc that holds on the day is true
 * of it. The criteria read the world: {@code division} (the level of the club's league), {@code stature-rank} (1 = the
 * greatest name of its country), {@code balance-rank} (1 = the richest) and {@code capital-region} (1 = the club sits in
 * the regions that hold most of the country's top flight; a club's province is its region). A club may be in several blocs or none. The result is
 * kept in the save on each season start ({@link #refresh}), read by the elections (voter kind {@code bloc}) and the
 * Authorities page. Non-voting stakeholders (union, fans, media, sponsors, government) are rows of the same file with a
 * placeholder disposition (D30); they never vote.
 */
public final class Blocs {

    /** One row of the file. */
    record Row(String type, String bloc, String criterion, String op, double value, double disposition, String body,
            String country, String word, int from, int to) {

        boolean holds(String forCountry, int year) {
            return year >= from && year <= to && (country == null || country.equals(forCountry));
        }
    }

    /** A non-voting stakeholder with its disposition toward the body's motions (-1 against to 1 for; placeholder). */
    public record Stakeholder(String id, double disposition) {
    }

    /** The rows of a data file. */
    record Table(List<Row> rows) {

        /** The bloc kinds with a rule on that year, in file order. */
        List<String> kinds(String country, int year) {
            Set<String> out = new LinkedHashSet<>();
            for (Row r : rows) {
                if ("bloc".equals(r.type) && r.holds(country, year)) {
                    out.add(r.bloc);
                }
            }
            return new ArrayList<>(out);
        }

        /**
         * FIX-POL88 (POL88-01): the division number a club in no league counts as on that year (rows of type
         * {@code outside}, value = the level), or null when such clubs are in no bloc (the default).
         */
        Integer outsideLevel(String country, int year) {
            Row best = null;
            for (Row r : rows) {
                if ("outside".equals(r.type) && r.holds(country, year)
                        && (best == null || (r.country != null && best.country == null) || r.from > best.from)) {
                    best = r;
                }
            }
            return best == null ? null : (int) best.value;
        }

        /** The rows of one bloc that hold; a country row replaces the default rows of the same criterion. */
        List<Row> rulesOf(String bloc, String country, int year) {
            Map<String, Row> byCriterion = new LinkedHashMap<>();
            for (Row r : rows) {
                if (!"bloc".equals(r.type) || !r.bloc.equals(bloc) || !r.holds(country, year)) {
                    continue;
                }
                Row had = byCriterion.get(r.criterion);
                if (had == null || (r.country != null && had.country == null)
                        || ((r.country != null) == (had.country != null) && r.from > had.from)) {
                    byCriterion.put(r.criterion, r);
                }
            }
            return new ArrayList<>(byCriterion.values());
        }
    }

    private static Table shipped;

    private Blocs() {
    }

    /** The shipped file (once). */
    static synchronized Table data() {
        if (shipped == null) {
            shipped = load("gamedata/core/politics/blocs.json");
        }
        return shipped;
    }

    static Table load(String resource) {
        List<Row> rows = new ArrayList<>();
        try (InputStream in = Blocs.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                rows = parse(new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException e) {
            // an unreadable file leaves no blocs: every club is in none
        }
        return new Table(rows);
    }

    static Table parse(String json) {
        return new Table(parse(new JsonReader().parse(json)));
    }

    private static List<Row> parse(JsonValue root) {
        List<Row> rows = new ArrayList<>();
        for (JsonValue r = root.child; r != null; r = r.next) {
            rows.add(new Row(r.getString("type", "bloc"), r.getString("bloc"), r.getString("criterion", ""),
                    r.getString("op", "=="), r.getDouble("value", 0), r.getDouble("disposition", 0),
                    r.getString("body", null), r.getString("country", null), r.getString("word", null), r.getInt("from", Integer.MIN_VALUE),
                    r.getInt("to", Integer.MAX_VALUE)));
        }
        return rows;
    }

    // ------------------------------------------------------------------------------------------ computing

    /** The bloc kinds the country has on a day (file order). */
    public static List<String> kinds(String country, LocalDate day) {
        return data().kinds(country, day.getYear());
    }

    /**
     * FIX-POL88 (POL88-05): the language key of a dated word for a need dimension (rows of type {@code needword}, bloc =
     * the dimension, word = the key), or null when the era keeps the default word.
     */
    public static String needWordKey(String dim, LocalDate day) {
        if (dim == null || day == null) {
            return null;
        }
        String found = null;
        int from = Integer.MIN_VALUE;
        for (Row r : data().rows()) {
            if ("needword".equals(r.type) && r.bloc.equals(dim) && r.word != null && r.holds(null, day.getYear())
                    && r.from >= from) {
                found = r.word;
                from = r.from;
            }
        }
        return found;
    }

    /**
     * FIX-POL88 (POL88-03): may an executive question be put to a body in {@code year}? Rows of type {@code question}
     * (bloc = the question id, optional body, from/to) date a question: with none the question is always open, with
     * some it is open only inside one of them.
     */
    public static boolean questionOpen(String bodyId, String question, int year) {
        boolean dated = false;
        for (Row r : data().rows()) {
            if ("question".equals(r.type) && r.bloc.equals(question) && (r.body == null || r.body.equals(bodyId))) {
                dated = true;
                if (year >= r.from && year <= r.to) {
                    return true;
                }
            }
        }
        return !dated;
    }

    /** FIX-POL88 (POL88-01): the division a club in no league counts as in the country that year, or null (no bloc takes it). */
    public static Integer outsideLevel(String country, LocalDate day) {
        return day == null ? null : data().outsideLevel(country, day.getYear());
    }

    /** The non-voting stakeholders of a body (rows naming no body count for every body). */
    public static List<Stakeholder> stakeholders(String country, String body, LocalDate day) {
        List<Stakeholder> out = new ArrayList<>();
        for (Row r : data().rows()) {
            if ("stakeholder".equals(r.type) && r.holds(country, day.getYear()) && (r.body == null || r.body.equals(body))) {
                out.add(new Stakeholder(r.bloc, r.disposition));
            }
        }
        return out;
    }

    /**
     * Which blocs each club of {@code clubs} (one country's) falls in on {@code day}: bloc kind to club ids, every kind
     * present (an empty list when no club qualifies). Pure: nothing is drawn.
     */
    static Map<String, List<Long>> compute(Table table, String country, List<Club> clubs, LocalDate day) {
        return compute(table, country, clubs, day, c -> c.getCurrentLeague().getLevel() == null ? Integer.MAX_VALUE
                : c.getCurrentLeague().getLevel());
    }

    /** as {@link #compute(Table, String, List, LocalDate)} with the division of a club read by {@code level} (REV-ASM: a pyramid's zones carry no own level) */
    static Map<String, List<Long>> compute(Table table, String country, List<Club> clubs, LocalDate day,
            java.util.function.ToIntFunction<Club> level) {
        int year = day.getYear();
        Integer outside = table.outsideLevel(country, year);
        List<Club> sorted = new ArrayList<>();
        Set<Long> outsiders = new LinkedHashSet<>();
        for (Club c : clubs) {
            if (c == null || c.getId() == null) {
                continue;
            }
            if (c.getCurrentLeague() != null && level.applyAsInt(c) != Integer.MAX_VALUE) {
                sorted.add(c);
            } else if (c.getCurrentLeague() == null && outside != null) {
                sorted.add(c); // POL88-01: a club of the association in no league (data: the era's outside level)
                outsiders.add(c.getId());
            }
        }
        sorted.sort(Comparator.comparing(Club::getId));
        final java.util.function.ToIntFunction<Club> inLeague = level;
        final java.util.function.ToIntFunction<Club> lvl = c -> outsiders.contains(c.getId()) ? outside : inLeague.applyAsInt(c);
        List<Club> ranked = new ArrayList<>(sorted);
        ranked.removeIf(c -> outsiders.contains(c.getId())); // outsiders never take a place among the greatest names
        // REV-ASM: a modern start caps every stature at the era ceiling (all equal), so ties go to the bigger ground
        Map<Long, Integer> statureRank = rank(ranked, c -> -ClubStature.points(c),
                c -> c.getStadium() == null || c.getStadium().getCapacity() == null ? 0 : -c.getStadium().getCapacity());
        Map<Long, Integer> balanceRank = rank(ranked,
                c -> c.getClubBalance() == null ? 0 : -c.getClubBalance().doubleValue());
        java.util.Set<Long> capital = capitalRegions(ranked, lvl);
        Map<String, List<Long>> out = new LinkedHashMap<>();
        for (String bloc : table.kinds(country, year)) {
            List<Row> rules = table.rulesOf(bloc, country, year);
            List<Long> members = new ArrayList<>();
            for (Club c : sorted) {
                boolean in = !rules.isEmpty();
                for (Row r : rules) {
                    double v;
                    switch (r.criterion) {
                    case "division":
                        v = lvl.applyAsInt(c);
                        break;
                    case "stature-rank":
                        v = statureRank.getOrDefault(c.getId(), Integer.MAX_VALUE);
                        break;
                    case "balance-rank":
                        v = balanceRank.getOrDefault(c.getId(), Integer.MAX_VALUE);
                        break;
                    case "capital-region":
                        v = c.getState() == null || c.getState().getId() == null || capital.isEmpty()
                                || capital.contains(c.getState().getId()) ? 1 : 0;
                        break;
                    default:
                        v = Double.NaN;
                    }
                    in &= test(v, r.op, r.value);
                }
                if (in) {
                    members.add(c.getId());
                }
            }
            out.put(bloc, members);
        }
        return out;
    }

    private static boolean test(double v, String op, double value) {
        switch (op) {
        case "<=":
            return v <= value;
        case "<":
            return v < value;
        case ">=":
            return v >= value;
        case ">":
            return v > value;
        case "==":
            return v == value;
        case "!=":
            return v != value;
        default:
            return false;
        }
    }

    /** 1-based rank of every club by ascending key (ties by id, the list is in id order). */
    private static Map<Long, Integer> rank(List<Club> clubs, java.util.function.ToDoubleFunction<Club> key) {
        return rank(clubs, key, c -> 0);
    }

    private static Map<Long, Integer> rank(List<Club> clubs, java.util.function.ToDoubleFunction<Club> key,
            java.util.function.ToDoubleFunction<Club> tie) {
        List<Club> order = new ArrayList<>(clubs);
        order.sort(Comparator.comparingDouble(key).thenComparingDouble(tie));
        Map<Long, Integer> out = new HashMap<>();
        for (int i = 0; i < order.size(); i++) {
            out.put(order.get(i).getId(), i + 1);
        }
        return out;
    }

    /**
     * The capital regions (state ids): the region that holds most clubs of the top flight (the lowest id on a tie) and any
     * region holding at least three quarters of its count (FIX-ASMR-03, placeholder share, D30: a capital city and the
     * province around it, Argentina's Buenos Aires, split the top flight almost evenly and are both "the capital"; the
     * interior is not). Empty when no club of the top flight has a region (every club then counts as capital).
     */
    private static java.util.Set<Long> capitalRegions(List<Club> clubs, java.util.function.ToIntFunction<Club> level) {
        Map<Long, Integer> n = new HashMap<>();
        for (Club c : clubs) {
            if (level.applyAsInt(c) <= 1 && c.getState() != null && c.getState().getId() != null) {
                n.merge(c.getState().getId(), 1, Integer::sum);
            }
        }
        int most = 0;
        for (int v : n.values()) {
            most = Math.max(most, v);
        }
        java.util.Set<Long> out = new LinkedHashSet<>();
        for (Map.Entry<Long, Integer> e : n.entrySet()) {
            if (e.getValue() * 4 >= most * 3) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------ the save

    private static String countryId(Club c) {
        return c.getCountry() == null ? null : c.getCountry().getDataId();
    }

    private static List<Club> clubsOf(SaveGame game, String country) {
        List<Club> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && country != null && country.equals(countryId(c))) {
                out.add(c);
            }
        }
        return out;
    }

    /** Computes the country's blocs on {@code day} and keeps them in the save (the season start). */
    public static Map<String, List<Long>> refresh(SaveGame game, String country, LocalDate day) {
        return refresh(game, data(), country, day);
    }

    /**
     * ASM-25 (D31): a start season's clubs may have no {@code currentLeague} set (a data-only country's, Testland's);
     * the league that lists them is the same answer {@link Leagues#of} gives, so seat it before blocs and needs read it.
     */
    static void seatLeagues(SaveGame game, String country) {
        for (Club c : clubsOf(game, country)) {
            if (c.getCurrentLeague() == null) {
                c.setCurrentLeague(com.rndmodgames.futtoboru.engine.season.Leagues.of(game, c));
            }
        }
    }

    static Map<String, List<Long>> refresh(SaveGame game, Table table, String country, LocalDate day) {
        seatLeagues(game, country);
        Map<String, List<Long>> blocs = compute(table, country, clubsOf(game, country), day,
                c -> com.rndmodgames.futtoboru.engine.season.Leagues.effectiveLevelOf(game, c.getCurrentLeague()));
        Map<String, String> saved = game.getBlocs();
        saved.keySet().removeIf(k -> k.startsWith(country + "/"));
        for (Map.Entry<String, List<Long>> e : blocs.entrySet()) {
            StringBuilder ids = new StringBuilder();
            for (Long id : e.getValue()) {
                ids.append(ids.length() == 0 ? "" : ",").append(id);
            }
            saved.put(country + "/" + e.getKey(), ids.toString());
        }
        saved.put(country + "/@", day.toString());
        return blocs;
    }

    /** The season start hook: every country that has clubs gets its blocs again (before any election that season). */
    public static void refreshAll(SaveGame game, LocalDate day) {
        if (game == null || day == null) {
            return;
        }
        Set<String> countries = new LinkedHashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && countryId(c) != null) {
                countries.add(countryId(c));
            }
        }
        for (String country : countries) {
            refresh(game, country, day);
        }
    }

    /** The member club ids of a bloc kind in a country (computed on first read when the save has none yet). */
    public static List<Long> members(SaveGame game, String country, String bloc, LocalDate day) {
        return members(game, data(), country, bloc, day);
    }

    static List<Long> members(SaveGame game, Table table, String country, String bloc, LocalDate day) {
        if (game == null || country == null || day == null) {
            return List.of();
        }
        if (!game.getBlocs().containsKey(country + "/@")) {
            refresh(game, table, country, day);
        }
        String ids = game.getBlocs().get(country + "/" + bloc);
        List<Long> out = new ArrayList<>();
        if (ids != null && !ids.isEmpty()) {
            for (String s : ids.split(",")) {
                out.add(Long.valueOf(s));
            }
        }
        return out;
    }

    /** The blocs a club is in (kind ids). */
    public static List<String> blocsOf(SaveGame game, Club club, LocalDate day) {
        List<String> out = new ArrayList<>();
        String country = club == null ? null : countryId(club);
        if (country == null || club.getId() == null) {
            return out;
        }
        for (String bloc : kinds(country, day)) {
            if (members(game, country, bloc, day).contains(club.getId())) {
                out.add(bloc);
            }
        }
        return out;
    }

    /** @return the member clubs of a bloc as objects, in id order */
    public static List<Club> clubs(SaveGame game, String country, String bloc, LocalDate day) {
        List<Long> ids = members(game, country, bloc, day);
        List<Club> out = new ArrayList<>();
        for (Club c : clubsOf(game, country)) {
            if (ids.contains(c.getId())) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(Club::getId));
        return out;
    }
}
