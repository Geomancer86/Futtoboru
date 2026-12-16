package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.era.Bodies;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-11 (D88): international editions beyond the sourced {@code tournament_*.json} files, generated from each
 * competition record's dated {@code format} and {@code entry} blocks (NATIONAL_SIDES 2.1/2.2). A format block that names
 * {@code editionsFrom}..{@code editionsUntil} (every {@code cycleYears}) asks for the editions of those years; for each
 * one the entry block of that day gives the slots by body (a confederation, {@code world} for every side outside the
 * named bodies), the direct entrants ({@code teams}) and whether the host qualifies. The host is the edition record's
 * ({@code tournament_edition}, sourced) or a seeded pick (placeholder, D30). The slots' contenders play a double
 * round-robin qualifying (competition {@code <edition>-qualifying}, kind {@code qualifying}) the year before; the finals
 * (groups drawn in pots by strength, then the knock-out the format's groups allow) follow. A sourced file of the
 * edition always wins. Every draw is a seeded stream {@code draw:<edition>} of the edition id alone (a pure function of
 * the data, like a sourced draw), so every career sees the same calendar. No tournament, country or year is named
 * here (D80).
 * <p>
 * NAT-11b: in a career the finals field is the hosts, the holders and direct entrants, plus each slot's qualifiers from
 * the qualifying groups, drawn on a dated draw day ({@code drawDay} of the format, placeholder) after the qualifiers
 * end, from the career's world seed; the field the data alone shows (no career) is the seeded strength pick.
 */
public final class TournamentGen {

    /** One generated competition: its meta and its fixtures. */
    record Generated(String id, NationalData.Competition meta, List<Tournament.Fixture> fixtures, Plan plan) {
    }

    /** One slot of an edition: the qualifying groups that fill it, how many sides they send, the provisional pick. */
    record Slot(String body, int need, List<String> groups, List<String> provisional) {
    }

    /**
     * NAT-11b: what decides a finals field: the sides in outright (hosts, holders, direct entrants, slots with no
     * qualifying), the slots filled by the qualifying groups, and the dated draw day.
     */
    record Plan(String qualifying, String host, List<String> fixed, List<Slot> slots, LocalDate drawDay, int groupCount,
            NationalData.Competition competition, NationalData.Block format, LocalDate open,
            NationalData.Edition record, List<NationalData.Side> sides) {
    }

    /** The draw of a data-only view (no career): the world seed 0. */
    static final long NO_CAREER = 0L;

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Generated> cached = Map.of();

    private TournamentGen() {
    }

    /** The generated fixtures of one competition id (null: every generated competition's), by day then id. */
    public static List<Tournament.Fixture> fixtures(GameData data, String competition) {
        List<Tournament.Fixture> out = new ArrayList<>();
        for (Generated g : table(data).values()) {
            if (competition == null || competition.equals(g.id())) {
                out.addAll(g.fixtures());
            }
        }
        return out;
    }

    /** The meta of a generated competition id, null when {@code id} is not one. */
    public static NationalData.Competition meta(GameData data, String id) {
        Generated g = id == null ? null : table(data).get(id);
        return g == null ? null : g.meta();
    }

    /** The ids of the generated competitions, in generation order. */
    public static List<String> ids(GameData data) {
        return new ArrayList<>(table(data).keySet());
    }

    private static synchronized Map<String, Generated> table(GameData data) {
        if (data == null) {
            return Map.of();
        }
        if (GameData.keyOf(data) != cachedFor) {
            cached = build(data);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    private static Map<String, Generated> build(GameData data) {
        Map<String, Generated> out = new LinkedHashMap<>();
        NationalData national = NationalData.of(data);
        List<Tournament.Fixture> sourced = Tournament.sourced(data, null);
        for (NationalData.Competition c : national.competitions()) {
            for (NationalData.Block f : c.format()) {
                int first = f.fields().getInt("editionsFrom", 0);
                if (first == 0) {
                    continue;
                }
                int last = f.fields().getInt("editionsUntil", first);
                int step = Math.max(1, f.fields().getInt("cycleYears", 1));
                for (int year = first; year <= last; year += step) {
                    edition(data, national, c, f, year, sourced, out);
                }
            }
        }
        return out;
    }

    /** The edition id of a year: the record's own id for the year it is named for, else the id with the year. */
    static String editionId(NationalData.Competition c, int year) {
        String y = String.valueOf(year);
        if (c.id().endsWith(String.valueOf(c.from())) && c.from() == year) {
            return c.id();
        }
        return c.id().endsWith(String.valueOf(c.from())) ? c.id().substring(0, c.id().length() - 4) + y
                : c.id() + "-" + y;
    }

    private static LocalDate monthDay(String text, int year, String fallback) {
        String[] p = (text == null ? fallback : text).split("-");
        return LocalDate.of(year, Integer.parseInt(p[0]), Integer.parseInt(p[1]));
    }

    private static NationalData.Block entry(NationalData.Competition c, LocalDate day) {
        for (NationalData.Block b : c.entry()) {
            if (!day.isBefore(b.from()) && (b.until() == null || day.isBefore(b.until()))) {
                return b;
            }
        }
        return null;
    }

    private static void edition(GameData data, NationalData national, NationalData.Competition c,
            NationalData.Block format, int year, List<Tournament.Fixture> sourced, Map<String, Generated> out) {
        String id = editionId(c, year);
        LocalDate open = monthDay(format.fields().getString("open", null), year, "06-01");
        for (Tournament.Fixture s : sourced) {
            boolean own = s.competition().equals(id);
            boolean template = s.competition().equals(c.id()) && !s.date().isBefore(open)
                    && s.date().isBefore(open.plusYears(1));
            if (own || template) {
                return; // a sourced edition always wins
            }
        }
        NationalData.Block entry = entry(c, open);
        if (entry == null || entry.fields().get("slots") == null) {
            return;
        }
        boolean roundRobin = "round-robin".equals(c.kind());
        RandomSource rnd = RandomSource.seeded(0x4e41544cL).fork("draw:" + id);
        NationalData.Edition record = national.edition(id);
        List<NationalData.Side> sides = new ArrayList<>(national.sides());
        sides.sort(Comparator.comparing(NationalData.Side::country));
        Map<String, Double> strength = new LinkedHashMap<>();
        for (NationalData.Side s : sides) {
            strength.put(s.country(), s.strength());
        }
        // the host: the edition record's, else a seeded pick (placeholder)
        String host = null;
        if (!roundRobin) {
            // NAT-FMT-COPA: a record that names no host (home and away) has none
            host = record != null && !record.hosts().isEmpty() ? record.hosts().get(0)
                    : record != null || sides.isEmpty() ? null
                            : sides.get(rnd.fork("host").nextInt(sides.size())).country();
        }
        boolean hostQualifies = host != null && entry.fields().getBoolean("hostQualifies", false);

        Bodies.Table bodies = Bodies.table(data);
        List<String> named = new ArrayList<>();
        for (JsonValue s = entry.fields().get("slots").child; s != null; s = s.next) {
            if (!"world".equals(s.getString("body"))) {
                named.add(s.getString("body"));
            }
        }
        Set<String> field = new LinkedHashSet<>();
        Set<String> fixed = new LinkedHashSet<>();
        List<Slot> planSlots = new ArrayList<>();
        List<Tournament.Fixture> qualifying = new ArrayList<>();
        int qualifyingSides = 0;
        int qualifyingGroups = 0;
        for (JsonValue s = entry.fields().get("slots").child; s != null; s = s.next) {
            String body = s.getString("body");
            if (s.get("groups") != null) { // NAT-11c: the qualifying groups as printed (which sides in which group)
                Set<String> single = new LinkedHashSet<>();
                List<String> provisional = new ArrayList<>();
                List<String> everyone = new ArrayList<>();
                List<String> names = new ArrayList<>();
                int n = 0;
                for (JsonValue g = s.get("groups").child; g != null; g = g.next) {
                    n++;
                    List<String> known = new ArrayList<>();
                    for (JsonValue t = g.get("teams") == null ? null : g.get("teams").child; t != null; t = t.next) {
                        if (strength.containsKey(t.asString())) {
                            known.add(t.asString());
                        }
                    }
                    if (known.size() == 1) { // the only side of its printed group in the data: the group is its own
                        single.add(known.get(0));
                    } else if (known.size() > 1) {
                        String name = body + "-" + n;
                        names.add(name);
                        qualifyingSides += known.size();
                        qualifyingGroups++;
                        addGroup(id + "-qualifying", name, known, qOpenOf(format, year), gapOf(format), true, sides,
                                qualifying);
                        known.sort(Comparator.comparingDouble((String c2) -> strength.get(c2)).reversed()
                                .thenComparing(c2 -> c2));
                        provisional.add(known.get(0));
                        everyone.addAll(known.subList(1, known.size()));
                    }
                }
                Set<String> direct = new LinkedHashSet<>();
                for (JsonValue t = s.get("teams") == null ? null : s.get("teams").child; t != null; t = t.next) {
                    if (strength.containsKey(t.asString())) {
                        direct.add(t.asString());
                    }
                }
                direct.addAll(single);
                field.addAll(direct);
                fixed.addAll(direct);
                int need = Math.max(0, s.getInt("count", 0) - direct.size());
                if (!names.isEmpty()) {
                    List<String> through = new ArrayList<>(provisional.subList(0, Math.min(need, provisional.size())));
                    // the strength pick of a data-only view: winners first, then the strongest of the other places
                    everyone.sort(Comparator.comparingDouble((String c2) -> strength.get(c2)).reversed()
                            .thenComparing(c2 -> c2));
                    for (String c2 : everyone) {
                        if (through.size() >= need) {
                            break;
                        }
                        through.add(c2);
                    }
                    field.addAll(through);
                    planSlots.add(new Slot(body, need, names, through));
                }
                continue;
            }
            List<String> pool = new ArrayList<>();
            for (NationalData.Side side : sides) {
                boolean in = "world".equals(body) ? named.stream().noneMatch(n -> bodies.memberOn(side.country(), n, open))
                        : bodies.memberOn(side.country(), body, open);
                if (in) {
                    pool.add(side.country());
                }
            }
            Set<String> direct = new LinkedHashSet<>();
            for (JsonValue t = s.get("teams") == null ? null : s.get("teams").child; t != null; t = t.next) {
                if (strength.containsKey(t.asString())) {
                    direct.add(t.asString());
                    if (!pool.contains(t.asString())) {
                        pool.add(t.asString());
                    }
                }
            }
            if (hostQualifies && pool.contains(host)) {
                direct.add(host);
            }
            int need = Math.max(0, s.getInt("count", 0) - direct.size());
            List<String> contenders = new ArrayList<>(pool);
            contenders.removeAll(direct);
            field.addAll(direct);
            fixed.addAll(direct);
            if (contenders.size() <= need) {
                field.addAll(contenders);
                fixed.addAll(contenders);
                continue;
            }
            List<String> through = weighted(contenders, need, strength, rnd.fork("slot:" + body));
            field.addAll(through);
            int size = Math.max(2, format.fields().getInt("qualifyingGroupSize", 4));
            int groups = Math.max(1, Math.round((float) contenders.size() / size));
            LocalDate qOpen = monthDay(format.fields().getString("qualifyingOpen", null),
                    year - Math.max(0, format.fields().getInt("qualifyingYearsBefore", 1)), "03-01");
            int gap = Math.max(1, format.fields().getInt("qualifyingGapDays", 14));
            qualifyingSides += contenders.size();
            List<String> names = new ArrayList<>();
            qualifyingGroups += groups(id + "-qualifying", body, contenders, groups, qOpen, gap, true, strength, sides,
                    rnd.fork("qgroups:" + body), qualifying, names);
            planSlots.add(new Slot(body, need, names, through));
        }
        if (hostQualifies) {
            field.add(host);
            fixed.add(host);
        }
        LocalDate drawDay = null;
        if (!qualifying.isEmpty()) {
            LocalDate lastQualifier = qualifying.get(qualifying.size() - 1).date();
            int qYear = year - Math.max(0, format.fields().getInt("qualifyingYearsBefore", 1));
            drawDay = format.fields().has("drawDay") ? monthDay(format.fields().getString("drawDay"), qYear, "12-01")
                    : lastQualifier.plusDays(1);
            if (!drawDay.isAfter(lastQualifier)) {
                drawDay = lastQualifier.plusDays(1);
            }
        }
        int groupCount = Math.max(1, format.fields().getInt("groups", 1));
        Plan plan = new Plan(qualifying.isEmpty() ? null : id + "-qualifying", host, new ArrayList<>(fixed), planSlots,
                drawDay, groupCount, c, format, open, record, sides);
        Generated finals = finals(id, plan, new ArrayList<>(field), NO_CAREER, strength);
        if (finals == null) {
            return;
        }
        out.put(id, finals);
        if (!qualifying.isEmpty()) {
            String qid = id + "-qualifying";
            Integer pts = format.fields().has("pointsForWin") ? format.fields().getInt("pointsForWin") : null;
            out.put(qid, new Generated(qid, new NationalData.Competition(qid,
                    finals.meta().name() + " qualifying", "qualifying", year - 1, year - 1, qualifyingSides,
                    qualifyingGroups, pts == null ? c.pointsForWin() : pts, c.tieBreaks(), List.of(), c.rules(),
                    c.body(), c.format(), c.entry()), qualifying, null));
        }
    }

    /** The tie-breaks of an edition: its format block's when it names some, else the competition's. */
    private static List<String> tieBreaks(NationalData.Competition c, NationalData.Block format) {
        JsonValue t = format.fields().get("tieBreaks");
        if (t == null) {
            return c.tieBreaks();
        }
        List<String> out = new ArrayList<>();
        for (JsonValue x = t.child; x != null; x = x.next) {
            out.add(x.asString());
        }
        return out;
    }

    /** The finals of an edition for a field (the weakest non-host sides dropped to fill the groups); null if too few. */
    private static Generated finals(String id, Plan plan, List<String> field, long worldSeed,
            Map<String, Double> strength) {
        NationalData.Competition c = plan.competition();
        int year = plan.open().getYear();
        int groupCount = plan.groupCount();
        List<List<String>> fixedGroups = fixedGroups(plan.format(), field);
        if (fixedGroups != null) { // NAT-FMT-COPA: the groups as the data draws them (byes and unknown sides left out)
            List<String> finalists = new ArrayList<>();
            fixedGroups.forEach(finalists::addAll);
            List<Tournament.Fixture> out = new ArrayList<>();
            finals(id, c, plan.format(), finalists, fixedGroups.size(), plan.host(), plan.open(), plan.record(),
                    strength, plan.sides(), drawStream(id, worldSeed).fork("finals"), out, fixedGroups);
            Integer pts = plan.format().fields().has("pointsForWin") ? plan.format().fields().getInt("pointsForWin")
                    : null;
            return new Generated(id, new NationalData.Competition(id, year == c.from() ? c.name()
                    : c.name().replace(String.valueOf(c.from()), String.valueOf(year)), c.kind(), year, year,
                    field.size(), fixedGroups.size(), pts == null ? c.pointsForWin() : pts, tieBreaks(c, plan.format()),
                    List.of(), c.rules(), c.body(), c.format(), c.entry()), out, plan);
        }
        int size = field.size() / groupCount;
        if (size < 2) {
            return null;
        }
        List<String> finalists = new ArrayList<>(field);
        while (finalists.size() > size * groupCount) { // drop the weakest non-host entrant
            String weakest = null;
            for (String x : finalists) {
                if (!x.equals(plan.host()) && (weakest == null || strength.get(x) < strength.get(weakest))) {
                    weakest = x;
                }
            }
            finalists.remove(weakest);
        }
        List<Tournament.Fixture> out = new ArrayList<>();
        finals(id, c, plan.format(), finalists, groupCount, plan.host(), plan.open(), plan.record(), strength,
                plan.sides(), drawStream(id, worldSeed).fork("finals"), out, null);
        Integer pts = plan.format().fields().has("pointsForWin") ? plan.format().fields().getInt("pointsForWin") : null;
        return new Generated(id, new NationalData.Competition(id, year == c.from() ? c.name()
                : c.name().replace(String.valueOf(c.from()), String.valueOf(year)), c.kind(), year, year,
                finalists.size(), groupCount, pts == null ? c.pointsForWin() : pts, tieBreaks(c, plan.format()), List.of(),
                c.rules(), c.body(), c.format(), c.entry()), out, plan);
    }

    /** The edition's draw stream: a pure function of its id and the career's world seed (0: no career). */
    private static RandomSource drawStream(String id, long worldSeed) {
        return RandomSource.seeded(0x4e41544cL ^ (worldSeed * 0x9E3779B97F4A7C15L)).fork("draw:" + id);
    }

    private static Plan plan(GameData data, String id) {
        Generated g = id == null ? null : table(data).get(id);
        return g == null ? null : g.plan();
    }

    /** True when a generated finals field is decided by its qualifying (so it is drawn on {@link #drawDay}). */
    public static boolean decidedByQualifying(GameData data, String id) {
        Plan p = plan(data, id);
        return p != null && p.qualifying() != null && p.drawDay() != null;
    }

    /** The qualifying competition id of a generated finals (null when it has none). */
    public static String qualifyingOf(GameData data, String id) {
        Plan p = plan(data, id);
        return p == null ? null : p.qualifying();
    }

    /** The day the finals draw is made, after the qualifiers end (null when the edition has no qualifying). */
    public static LocalDate drawDay(GameData data, String id) {
        Plan p = plan(data, id);
        return p == null ? null : p.drawDay();
    }

    /**
     * The finals entrants: the sides in outright (hosts, holders, direct entrants) plus each slot's qualifiers, the best
     * of its qualifying groups' places (winners first, then second places...; points, goal average, then a seeded
     * draw of lots). {@code qualifying} null (no result of it in the career): the provisional strength pick.
     */
    public static List<String> field(GameData data, String id, Tournament.Result qualifying, long worldSeed) {
        Plan p = plan(data, id);
        if (p == null) {
            return List.of();
        }
        Set<String> field = new LinkedHashSet<>(p.fixed());
        RandomSource lots = drawStream(id, worldSeed).fork("lots");
        for (Slot s : p.slots()) {
            if (qualifying == null) {
                field.addAll(s.provisional());
                continue;
            }
            List<String> through = new ArrayList<>();
            for (int place = 0; through.size() < s.need(); place++) {
                List<Tournament.Row> tier = new ArrayList<>();
                for (String g : s.groups()) {
                    List<Tournament.Row> rows = qualifying.tables().get(g);
                    if (rows != null && rows.size() > place) {
                        tier.add(rows.get(place));
                    }
                }
                if (tier.isEmpty()) {
                    break;
                }
                Map<String, Double> tie = new LinkedHashMap<>();
                for (Tournament.Row r : tier) {
                    tie.put(r.country(), lots.fork(r.country()).nextDouble());
                }
                tier.sort(Comparator.comparingInt(Tournament.Row::points).reversed()
                        .thenComparing(Comparator.comparingDouble(Tournament.Row::goalAverage).reversed())
                        .thenComparingDouble(r -> tie.get(r.country())));
                for (Tournament.Row r : tier) {
                    if (through.size() < s.need()) {
                        through.add(r.country());
                    }
                }
            }
            field.addAll(through);
        }
        return new ArrayList<>(field);
    }

    /** The fixtures of a generated finals for a drawn field and the career's world seed (empty if not generated). */
    public static List<Tournament.Fixture> fixtures(GameData data, String id, List<String> field, long worldSeed) {
        Plan p = plan(data, id);
        if (p == null) {
            return List.of();
        }
        Map<String, Double> strength = new LinkedHashMap<>();
        for (NationalData.Side s : p.sides()) {
            strength.put(s.country(), s.strength());
        }
        Generated g = finals(id, p, field, worldSeed, strength);
        return g == null ? List.of() : g.fixtures();
    }

    /** Efraimidis-Spirakis: {@code n} of {@code pool} by a seeded draw weighted by strength (best key first). */
    private static List<String> weighted(List<String> pool, int n, Map<String, Double> strength, RandomSource rnd) {
        Map<String, Double> key = new LinkedHashMap<>();
        for (String c : pool) {
            double w = Math.max(0.01, strength.getOrDefault(c, 0.5));
            key.put(c, Math.pow(Math.max(1e-12, rnd.nextDouble()), 1.0 / w));
        }
        List<String> sorted = new ArrayList<>(pool);
        sorted.sort(Comparator.comparingDouble((String c) -> key.get(c)).reversed().thenComparing(c -> c));
        return new ArrayList<>(sorted.subList(0, Math.min(n, sorted.size())));
    }

    /** Seeded shuffle (Fisher-Yates) of a copy. */
    private static List<String> shuffled(List<String> in, RandomSource rnd) {
        List<String> l = new ArrayList<>(in);
        for (int i = l.size() - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            String t = l.get(i);
            l.set(i, l.get(j));
            l.set(j, t);
        }
        return l;
    }

    static String ground(List<NationalData.Side> sides, String country) {
        for (NationalData.Side s : sides) {
            if (s.country().equals(country) && !s.homeGrounds().isEmpty()) {
                return s.homeGrounds().get(0);
            }
        }
        return country;
    }

    /** Circle-method pairings of one group: one list per matchday of {home, away}. */
    private static List<List<String[]>> rounds(List<String> teams) {
        List<String> t = new ArrayList<>(teams);
        if (t.size() % 2 == 1) {
            t.add(null);
        }
        int n = t.size();
        List<List<String[]>> out = new ArrayList<>();
        for (int r = 0; r < n - 1; r++) {
            List<String[]> day = new ArrayList<>();
            for (int i = 0; i < n / 2; i++) {
                String a = t.get(i);
                String b = t.get(n - 1 - i);
                if (a != null && b != null) {
                    day.add(r % 2 == 0 ? new String[] { a, b } : new String[] { b, a });
                }
            }
            out.add(day);
            t.add(1, t.remove(n - 1));
        }
        return out;
    }

    /** One qualifying group's round-robin fixtures (double when {@code both}), added to {@code out}. */
    private static void addGroup(String competition, String name, List<String> teams, LocalDate open, int gap,
            boolean both, List<NationalData.Side> sides, List<Tournament.Fixture> out) {
        List<List<String[]>> legs = rounds(teams);
        int days = legs.size();
        for (int leg = 0; leg < (both ? 2 : 1); leg++) {
            for (int md = 0; md < days; md++) {
                LocalDate day = open.plusDays((long) (leg * days + md) * gap);
                for (String[] m : legs.get(md)) {
                    String home = leg == 0 ? m[0] : m[1];
                    String away = leg == 0 ? m[1] : m[0];
                    out.add(new Tournament.Fixture(competition + "-" + name + "-" + home + "-v-" + away + "-" + leg,
                            competition, "group", name, day, home, away, null, null, ground(sides, home)));
                }
            }
        }
        out.sort(Comparator.comparing(Tournament.Fixture::date).thenComparing(Tournament.Fixture::id));
    }

    private static LocalDate qOpenOf(NationalData.Block format, int year) {
        return monthDay(format.fields().getString("qualifyingOpen", null),
                year - Math.max(0, format.fields().getInt("qualifyingYearsBefore", 1)), "03-01");
    }

    private static int gapOf(NationalData.Block format) {
        return Math.max(1, format.fields().getInt("qualifyingGapDays", 14));
    }

    /** Deals {@code contenders} into {@code count} groups and adds a double round-robin; returns the groups made. */
    private static int groups(String competition, String label, List<String> contenders, int count, LocalDate open,
            int gap, boolean both, Map<String, Double> strength, List<NationalData.Side> sides, RandomSource rnd,
            List<Tournament.Fixture> out, List<String> names) {
        List<String> order = new ArrayList<>(contenders);
        order.sort(Comparator.comparingDouble((String c) -> strength.get(c)).reversed().thenComparing(c -> c));
        List<List<String>> groups = new ArrayList<>();
        for (int g = 0; g < count; g++) {
            groups.add(new ArrayList<>());
        }
        for (int i = 0; i < order.size(); i += count) { // pots by strength, one of each pot to a group
            List<String> pot = shuffled(order.subList(i, Math.min(order.size(), i + count)), rnd);
            for (int j = 0; j < pot.size(); j++) {
                groups.get(j).add(pot.get(j));
            }
        }
        int made = 0;
        for (int g = 0; g < groups.size(); g++) {
            List<String> teams = groups.get(g);
            if (teams.size() < 2) {
                continue;
            }
            made++;
            String name = label + "-" + (g + 1);
            names.add(name);
            addGroup(competition, name, teams, open, gap, both, sides, out);
        }
        out.sort(Comparator.comparing(Tournament.Fixture::date).thenComparing(Tournament.Fixture::id));
        return made;
    }

    /**
     * NAT-FMT: the stages after the first group stage, from the format's data: a second group stage
     * ({@code secondGroups}: each group's slots such as "1:2" = runner-up of first-stage group 2, played once by the
     * circle method) and the knock-out rounds of {@code bracket} (stage, key, home and away slots such as "1:A",
     * "T:1" = best third, "W:qf1", "L:sf1"), in the order of {@code stages}. Days run on from the first stage; the
     * last day is the edition record's closing day when that is later.
     */
    private static void later(String id, NationalData.Block format, List<String> stages, int groupCount, LocalDate last,
            NationalData.Edition record, String venue, List<Tournament.Fixture> out) {
        List<Tournament.Fixture> later = new ArrayList<>();
        // NAT-FMT-COPA: the rest between stages (3), a second group's matchdays (4) and the legs of a tie (7) are the
        // format's `stageGapDays`, `group2GapDays` and `legGapDays` when it names them (placeholders, D30)
        int stageGap = Math.max(1, format.fields().getInt("stageGapDays", 3));
        int group2Gap = Math.max(1, format.fields().getInt("group2GapDays", 4));
        int legGap = Math.max(1, format.fields().getInt("legGapDays", 7));
        // NAT-FMT-COPA: a tie's play-off is its own fixture `playoffGapDays` after the second leg (3, placeholder), at
        // the row's `playoffVenue` (a neutral ground; when none, the first leg's home ground once it is known)
        int playoffGap = Math.max(1, format.fields().getInt("playoffGapDays", 3));
        LocalDate lastPlayoff = null;
        LocalDate day = last.plusDays(stageGap);
        LocalDate end = day;
        for (int s = 1; s < stages.size(); s++) {
            String stage = stages.get(s);
            String next = s + 1 < stages.size() ? stages.get(s + 1) : null;
            int gap = "third-place".equals(stage) && "final".equals(next) ? 1 : stageGap;
            LocalDate stageEnd = day;
            if (Tournament.groupLike(stage)) {
                JsonValue groups = format.fields().get("secondGroups");
                int g = 0;
                for (JsonValue grp = groups == null ? null : groups.child; grp != null; grp = grp.next, g++) {
                    List<String> slots = new ArrayList<>();
                    for (JsonValue t = grp.get("slots").child; t != null; t = t.next) {
                        slots.add(t.asString());
                    }
                    String name = String.valueOf((char) ('A' + g));
                    List<List<String[]>> legs = rounds(slots);
                    for (int md = 0; md < legs.size(); md++) {
                        LocalDate d = day.plusDays((long) md * group2Gap);
                        stageEnd = d.isAfter(stageEnd) ? d : stageEnd;
                        int n = 0;
                        for (String[] m : legs.get(md)) {
                            later.add(new Tournament.Fixture(id + "-g2" + name.toLowerCase() + md + (n++), id, stage, name, d,
                                    null, null, m[0], m[1], grp.getString("venue", venue)));
                        }
                    }
                }
            } else {
                List<JsonValue> rows = new ArrayList<>();
                JsonValue bracket = format.fields().get("bracket");
                for (JsonValue r = bracket == null ? null : bracket.child; r != null; r = r.next) {
                    if (stage.equals(r.getString("stage"))) {
                        rows.add(r);
                    }
                }
                int perDay = Math.max(1, (rows.size() + 1) / 2); // a round of many matches runs over two days
                for (int i = 0; i < rows.size(); i++) {
                    JsonValue row = rows.get(i); // NAT-FMT-COPA: a row may name its day (dayOffset) and ground (venue)
                    LocalDate d = (rows.size() <= 2 ? day : day.plusDays(i / perDay))
                            .plusDays(row.getInt("dayOffset", 0));
                    stageEnd = d.isAfter(stageEnd) ? d : stageEnd;
                    JsonValue r = rows.get(i);
                    if (r.getInt("legs", 1) > 1) { // NAT-FMT-COPA: a two-leg tie, the second leg (the tie's key) decides
                        LocalDate d2 = d.plusDays(legGap);
                        stageEnd = d2.isAfter(stageEnd) ? d2 : stageEnd;
                        List<String> decide = new ArrayList<>();
                        for (JsonValue x = r.get("decide") == null ? null : r.get("decide").child; x != null;
                                x = x.next) {
                            decide.add(x.asString());
                        }
                        String key = r.getString("key");
                        Tournament.Fixture second = new Tournament.Fixture(id + "-" + key, id, stage, null, d2, null,
                                null, r.getString("away"), r.getString("home"), venue,
                                new Tournament.Leg(key, 2, List.copyOf(decide)));
                        later.add(new Tournament.Fixture(Tournament.firstLegId(second), id, stage, null, d, null, null,
                                r.getString("home"), r.getString("away"), venue,
                                new Tournament.Leg(key, 1, List.copyOf(decide))));
                        later.add(second);
                        if (decide.contains("playoff")) {
                            LocalDate d3 = d2.plusDays(playoffGap);
                            if (next != null) {
                                stageEnd = d3.isAfter(stageEnd) ? d3 : stageEnd; // the next stage waits for it
                            } else {
                                lastPlayoff = lastPlayoff == null || d3.isAfter(lastPlayoff) ? d3 : lastPlayoff;
                            }
                            later.add(new Tournament.Fixture(Tournament.playoffId(second), id, stage, null, d3, null,
                                    null, r.getString("home"), r.getString("away"), r.getString("playoffVenue", ""),
                                    new Tournament.Leg(key, Tournament.PLAYOFF_LEG, List.copyOf(decide))));
                        }
                        continue;
                    }
                    later.add(new Tournament.Fixture(id + "-" + r.getString("key"), id, stage, null, d, null, null,
                            r.getString("home"), r.getString("away"), r.getString("venue", venue)));
                }
            }
            end = stageEnd;
            day = stageEnd.plusDays(gap);
        }
        if (lastPlayoff != null && format.fields().getBoolean("closesOnPlayoff", false) && lastPlayoff.isAfter(end)) {
            end = lastPlayoff; // the edition's closing day is the final's play-off (it was played)
        }
        long shift = record != null && record.closes() != null && record.closes().isAfter(end)
                ? java.time.temporal.ChronoUnit.DAYS.between(end, record.closes()) : 0;
        for (Tournament.Fixture f : later) {
            out.add(new Tournament.Fixture(f.id(), f.competition(), f.stage(), f.group(), f.date().plusDays(shift),
                    f.home(), f.away(), f.homeSlot(), f.awaySlot(), f.venue(), f.leg()));
        }
        out.sort(Comparator.comparing(Tournament.Fixture::date).thenComparing(Tournament.Fixture::id));
    }

    /**
     * NAT-FMT-COPA: the first-stage groups a format names ({@code firstGroups}: each group's {@code teams}, in the
     * data's order), keeping the sides of the field; null when the format draws its groups.
     */
    private static List<List<String>> fixedGroups(NationalData.Block format, List<String> field) {
        JsonValue fg = format.fields().get("firstGroups");
        if (fg == null) {
            return null;
        }
        List<List<String>> out = new ArrayList<>();
        for (JsonValue g = fg.child; g != null; g = g.next) {
            List<String> teams = new ArrayList<>();
            for (JsonValue t = g.get("teams") == null ? null : g.get("teams").child; t != null; t = t.next) {
                if (field.contains(t.asString())) {
                    teams.add(t.asString());
                }
            }
            out.add(teams);
        }
        return out;
    }

    private static void finals(String id, NationalData.Competition c, NationalData.Block format, List<String> finalists,
            int groupCount, String host, LocalDate open, NationalData.Edition record, Map<String, Double> strength,
            List<NationalData.Side> sides, RandomSource rnd, List<Tournament.Fixture> out, List<List<String>> fixed) {
        List<String> order = new ArrayList<>(finalists);
        order.remove(host);
        order.sort(Comparator.comparingDouble((String x) -> strength.get(x)).reversed().thenComparing(x -> x));
        boolean hostIn = host != null && finalists.contains(host);
        if (hostIn) {
            order.add(0, host); // the host heads pot 1 and group 1
        }
        List<List<String>> groups = new ArrayList<>();
        for (int g = 0; g < groupCount; g++) {
            groups.add(fixed == null ? new ArrayList<>() : new ArrayList<>(fixed.get(g)));
        }
        for (int i = 0; fixed == null && i < order.size(); i += groupCount) {
            List<String> pot = new ArrayList<>(order.subList(i, i + groupCount));
            List<String> dealt = shuffled(pot, rnd);
            if (i == 0 && hostIn) {
                List<String> rest = shuffled(pot.subList(1, pot.size()), rnd);
                dealt = new ArrayList<>();
                dealt.add(host);
                dealt.addAll(rest);
            }
            for (int j = 0; j < dealt.size(); j++) {
                groups.get(j).add(dealt.get(j));
            }
        }
        boolean roundRobin = "round-robin".equals(c.kind());
        int gap = Math.max(1, format.fields().getInt("matchdayGapDays", 7));
        String venueHost = host == null ? null : ground(sides, host);
        LocalDate last = open;
        // NAT-FMT-COPA: `legs: 2` plays each group home and away, a matchday every `matchdayGapDays`; a tournament at
        // one host spaces its matchdays `groupGapDays` apart (4, placeholder, when the data names none)
        int groupLegs = Math.max(1, format.fields().getInt("legs", 1));
        int groupGap = Math.max(1, format.fields().getInt("groupGapDays", 4));
        for (int g = 0; g < groupCount; g++) {
            List<List<String[]>> legs = rounds(groups.get(g));
            for (int leg = 0; leg < groupLegs; leg++) {
                for (int md = 0; md < legs.size(); md++) {
                    int p = 0;
                    for (String[] pair : legs.get(md)) {
                        String[] m = leg == 0 ? pair : new String[] { pair[1], pair[0] };
                        LocalDate day;
                        if (roundRobin || groupLegs > 1) {
                            day = open.plusDays((long) (leg * legs.size() + md) * gap);
                        } else {
                            boolean opening = md == 0 && g == 0 && p == 0;
                            day = open.plusDays(opening ? 0 : 1 + (long) md * groupGap + g % 4);
                        }
                        p++;
                        last = day.isAfter(last) ? day : last;
                        String name = String.valueOf(g + 1);
                        out.add(new Tournament.Fixture(id + "-g" + name + "-" + m[0] + "-v-" + m[1], id, "group", name,
                                day, m[0], m[1], null, null, venueHost != null ? venueHost : ground(sides, m[0])));
                    }
                }
            }
        }
        List<String> stages = new ArrayList<>();
        JsonValue st = format.fields().get("stages");
        for (JsonValue x = st == null ? null : st.child; x != null; x = x.next) {
            stages.add(x.asString());
        }
        if (!roundRobin && (format.fields().has("bracket") || format.fields().has("secondGroups"))
                && stages.size() > 1) {
            later(id, format, stages, groupCount, last, record, venueHost == null ? "" : venueHost, out);
        } else if (!roundRobin && (groupCount == 4 || groupCount == 2) && stages.contains("final")) {
            LocalDate end = record != null && record.closes() != null ? record.closes() : open.plusDays(21);
            if (end.isBefore(last.plusDays(9))) {
                end = last.plusDays(9);
            }
            String venue = venueHost == null ? "" : venueHost;
            if (groupCount == 4) {
                String[][] qf = { { "1:1", "2:2" }, { "2:1", "1:2" }, { "1:3", "2:4" }, { "1:4", "2:3" } };
                for (int i = 0; i < 4; i++) {
                    out.add(new Tournament.Fixture(id + "-qf" + (i + 1), id, "quarter-final", null,
                            end.minusDays(i < 2 ? 8 : 7), null, null, qf[i][0], qf[i][1], venue));
                }
                out.add(new Tournament.Fixture(id + "-sf1", id, "semi-final", null, end.minusDays(4), null, null,
                        "W:qf1", "W:qf3", venue));
                out.add(new Tournament.Fixture(id + "-sf2", id, "semi-final", null, end.minusDays(3), null, null,
                        "W:qf2", "W:qf4", venue));
            } else {
                out.add(new Tournament.Fixture(id + "-sf1", id, "semi-final", null, end.minusDays(4), null, null,
                        "1:1", "2:2", venue));
                out.add(new Tournament.Fixture(id + "-sf2", id, "semi-final", null, end.minusDays(3), null, null,
                        "2:1", "1:2", venue));
            }
            out.add(new Tournament.Fixture(id + "-final", id, "final", null, end, null, null, "W:sf1", "W:sf2", venue));
        }
        out.sort(Comparator.comparing(Tournament.Fixture::date).thenComparing(Tournament.Fixture::id));
    }
}
