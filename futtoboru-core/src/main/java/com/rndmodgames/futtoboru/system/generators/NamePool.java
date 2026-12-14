package com.rndmodgames.futtoboru.system.generators;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * RG-1b (D75, REGENS.md §6.1 and §11): one country's name pool, {@code gamedata/core/names/<country>.json}
 * (tools/data/build_name_pools.py): first and last name weights per birth decade, and the sourced full names a
 * generated man may not carry ({@code barred}, compared ignoring case).
 *
 * A draw takes exactly two numbers from the given source (one first name, one last name, each weighted), the same
 * count as the old flat lists, so the draws after it do not move. A barred pair is re-drawn from a named fork of the
 * source, which leaves the source itself untouched. Same pool, birth year and source: the same name.
 * Python twin: tools/data/name_pool.py (same decade rule, same bar rule).
 */
public final class NamePool {

    /** A decade with fewer men than this lends its place to the nearest decade that has enough. */
    public static final int MIN_DECADE_PEOPLE = 20;

    /** Re-draws of a barred pair before the last draw is kept (never reached with the shipped pools). */
    static final int MAX_REDRAWS = 32;

    private final String country;
    private final TreeMap<Integer, Decade> decades = new TreeMap<>();
    private final Set<String> barred = new HashSet<>();
    private final Set<String> barredSurnames = new HashSet<>();
    /** SUCC-12: women's first names per birth decade (sourced or placeholder rows, see the record). */
    private final TreeMap<Integer, Decade> femaleDecades = new TreeMap<>();

    /** One birth decade: names in file order (most common first) with running weight totals. */
    static final class Decade {
        final int decade;
        final int people;
        final String[] first;
        final int[] firstTotals;
        final String[] last;
        final int[] lastTotals;

        Decade(int decade, int people, Map<String, Integer> first, Map<String, Integer> last) {
            this.decade = decade;
            this.people = people;
            this.first = first.keySet().toArray(new String[0]);
            this.firstTotals = totals(first);
            this.last = last.keySet().toArray(new String[0]);
            this.lastTotals = totals(last);
        }

        private static int[] totals(Map<String, Integer> weights) {
            int[] out = new int[weights.size()];
            int sum = 0;
            int i = 0;
            for (int w : weights.values()) {
                sum += Math.max(1, w);
                out[i++] = sum;
            }
            return out;
        }

        static String pick(String[] names, int[] totals, RandomSource rng) {
            int x = rng.nextInt(totals[totals.length - 1]);
            int lo = 0;
            int hi = totals.length - 1;
            while (lo < hi) { // the first index whose running total is above x
                int mid = (lo + hi) >>> 1;
                if (totals[mid] > x) {
                    hi = mid;
                } else {
                    lo = mid + 1;
                }
            }
            return names[lo];
        }
    }

    public NamePool(String country) {
        this.country = country;
    }

    /** @return the pool of a {@code name_pool} record (GameData spec, RG-1a) */
    public static NamePool of(DataRecord r) {
        NamePool pool = new NamePool(r.ref("country"));
        JsonValue decades = r.raw("decades");
        for (JsonValue d = decades == null ? null : decades.child; d != null; d = d.next) {
            pool.addDecade(d.getInt("decade"), d.getInt("people", 0), weights(d.get("firstNames")),
                    weights(d.get("lastNames")));
        }
        for (String b : r.strs("barred")) {
            pool.bar(b);
        }
        for (String b : r.strs("barredSurnames")) {
            pool.barSurname(b);
        }
        JsonValue female = r.raw("female");
        for (JsonValue d = female == null ? null : female.child; d != null; d = d.next) {
            pool.addFemaleDecade(d.getInt("decade"), weights(d.get("firstNames")));
        }
        return pool;
    }

    private static Map<String, Integer> weights(JsonValue v) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (JsonValue x = v == null ? null : v.child; x != null; x = x.next) {
            out.put(x.name, x.asInt());
        }
        return out;
    }

    /** Adds (or replaces) a decade; empty name maps are ignored. */
    public NamePool addDecade(int decade, int people, Map<String, Integer> first, Map<String, Integer> last) {
        if (!first.isEmpty() && !last.isEmpty()) {
            decades.put(decade, new Decade(decade, people, first, last));
        }
        return this;
    }

    /** SUCC-12: adds (or replaces) a decade of women's first names; an empty map is ignored. */
    public NamePool addFemaleDecade(int decade, Map<String, Integer> first) {
        if (!first.isEmpty()) {
            femaleDecades.put(decade, new Decade(decade, 0, first, first));
        }
        return this;
    }

    /** @return true when the pool holds women's first names */
    public boolean hasFemale() {
        return !femaleDecades.isEmpty();
    }

    /** @return the birth decades with women's first names, ascending */
    public List<Integer> femaleDecades() {
        return Collections.unmodifiableList(new ArrayList<>(femaleDecades.keySet()));
    }

    /** Bars a full name ("First Last"). */
    public NamePool bar(String fullName) {
        barred.add(key(fullName));
        return this;
    }

    /** JUJ-07: bars a surname (a famous real coach's) for generated trainers, ignoring case and accents. */
    public NamePool barSurname(String surname) {
        barredSurnames.add(surnameKey(surname));
        return this;
    }

    /** @return true when the surname is a famous real coach's (see {@link #barSurname}) */
    public boolean isBarredSurname(String surname) {
        return surname != null && barredSurnames.contains(surnameKey(surname));
    }

    private static String surnameKey(String s) {
        return java.text.Normalizer.normalize(s.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    private static String key(String fullName) {
        return fullName.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public String getCountry() {
        return country;
    }

    public boolean isEmpty() {
        return decades.isEmpty();
    }

    /** @return the birth decades the pool holds, ascending */
    public List<Integer> decades() {
        return Collections.unmodifiableList(new ArrayList<>(decades.keySet()));
    }

    /** @return true when some decade of the pool holds both this first name and this last name */
    public boolean holds(String first, String last) {
        for (Decade d : decades.values()) {
            if (java.util.Arrays.asList(d.first).contains(first) && java.util.Arrays.asList(d.last).contains(last)) {
                return true;
            }
        }
        return false;
    }

    /** @return true when "first last" is a sourced man's name the generator must re-draw */
    public boolean isBarred(String first, String last) {
        return barred.contains(key(first + " " + last));
    }

    /**
     * The decade a man born in {@code birthYear} draws from: his own when it holds at least
     * {@link #MIN_DECADE_PEOPLE} men, else the nearest one that does (the earlier on a tie), else the largest.
     */
    public int decadeFor(int birthYear) {
        if (decades.isEmpty()) {
            throw new IllegalStateException("empty name pool " + country);
        }
        int own = Math.floorDiv(birthYear, 10) * 10;
        Decade best = null;
        int bestGap = Integer.MAX_VALUE;
        Decade largest = null;
        for (Decade d : decades.values()) { // ascending: the earlier wins a tie
            if (largest == null || d.people > largest.people) {
                largest = d;
            }
            if (d.people < MIN_DECADE_PEOPLE) {
                continue;
            }
            int gap = Math.abs(d.decade - own);
            if (gap < bestGap) {
                best = d;
                bestGap = gap;
            }
        }
        return (best != null ? best : largest).decade;
    }

    /** @return {first, last} for a man born in {@code birthYear}; two numbers from {@code rng}, never a barred name */
    public String[] draw(int birthYear, RandomSource rng) {
        Decade d = decades.get(decadeFor(birthYear));
        String first = Decade.pick(d.first, d.firstTotals, rng);
        String last = Decade.pick(d.last, d.lastTotals, rng);
        for (int k = 1; k <= MAX_REDRAWS && (isBarred(first, last) || first.equalsIgnoreCase(last)); k++) { // REV3-13: never "Antonio Antonio"
            RandomSource again = rng.fork("name-barred:" + k + ":" + first + " " + last);
            first = Decade.pick(d.first, d.firstTotals, again);
            last = Decade.pick(d.last, d.lastTotals, again);
        }
        return new String[] { first, last };
    }

    /**
     * SUCC-12 (D83 Q-1): {first, last} for a woman born in {@code birthYear}: her first name from the nearest women's
     * decade (the earlier on a tie), her last name from the men's pool of her birth decade (the surname is the
     * family's). Two numbers from {@code rng}, as for a man. A man's barred full name is not a woman's, so no bar.
     * Needs {@link #hasFemale()}.
     */
    public String[] drawFemale(int birthYear, RandomSource rng) {
        if (femaleDecades.isEmpty()) {
            throw new IllegalStateException("no women's names in pool " + country);
        }
        int own = Math.floorDiv(birthYear, 10) * 10;
        Decade f = null;
        for (Decade d : femaleDecades.values()) { // ascending: the earlier wins a tie
            if (f == null || Math.abs(d.decade - own) < Math.abs(f.decade - own)) {
                f = d;
            }
        }
        Decade m = decades.get(decadeFor(birthYear));
        String first = Decade.pick(f.first, f.firstTotals, rng);
        String last = Decade.pick(m.last, m.lastTotals, rng);
        return new String[] { first, last };
    }
}
