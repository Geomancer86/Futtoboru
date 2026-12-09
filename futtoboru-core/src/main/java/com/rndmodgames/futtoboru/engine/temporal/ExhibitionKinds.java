package com.rndmodgames.futtoboru.engine.temporal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * E-05 (MATCH_ERA_ATMOSPHERE.md 3.2, 3.3): the lamp kinds an exhibition night can hire and the rules that bind it,
 * read from {@code era/exhibitions.json}. Every number is a placeholder (D30) except the sourced lamp counts. Pure
 * data: the arranger asks {@link #availableOn(LocalDate)} for the choices and {@link #dateFits(LocalDate)} for the
 * evening. A mod pack's kinds merge by id (a later row replaces an earlier one); its rules replace the core rules.
 */
public final class ExhibitionKinds {

    /** One lamp kind. {@code from}/{@code to}: first and last year it can be hired. */
    public record Kind(String id, String name, int from, int to, int lampCount, int hireShillings, double failChance,
            String ballColour, String colourRgb, double flicker, boolean smoke, String confidence) {
    }

    /** The rules of 3.3 and the failure draw of 3.6. */
    public record Rules(List<Integer> months, List<Integer> weekdays, int kickOffHour, int kickOffMinute,
            int noticeDays, int perClubPerSeason, int leaguePerSeason, int smallGroundCapacity, double aiAcceptBonus,
            double gateMultiplier, double admissionMultiplier, double guaranteeMultiplier, double noveltyDecay,
            int noveltySeasons, boolean rainHalvesBonus, double depositShare, double aiChance, double flickerShare,
            double partialShare, double totalShare, int failureMinuteMin, int failureMinuteMax) {
    }

    /** No kinds: no exhibition is ever offered (the safe failure). */
    public static final ExhibitionKinds EMPTY = new ExhibitionKinds(Collections.emptyList(), null);

    private final List<Kind> kinds;
    private final Rules rules;

    private ExhibitionKinds(List<Kind> kinds, Rules rules) {
        this.kinds = Collections.unmodifiableList(kinds);
        this.rules = rules;
    }

    public List<Kind> kinds() {
        return kinds;
    }

    /** The rules; null only for {@link #EMPTY}. */
    public Rules rules() {
        return rules;
    }

    public Kind kind(String id) {
        for (Kind k : kinds) {
            if (k.id().equals(id)) {
                return k;
            }
        }
        return null;
    }

    /** The kinds hireable on {@code day} (its year within {@code from..to}), in file order; none = not offered. */
    public List<Kind> availableOn(LocalDate day) {
        List<Kind> out = new ArrayList<>();
        for (Kind k : kinds) {
            if (day.getYear() >= k.from() && day.getYear() <= k.to()) {
                out.add(k);
            }
        }
        return out;
    }

    /** True when the month and weekday of {@code day} fit an exhibition evening (3.3). False with no rules. */
    public boolean dateFits(LocalDate day) {
        return rules != null && rules.months().contains(day.getMonthValue())
                && rules.weekdays().contains(day.getDayOfWeek().getValue());
    }

    /** True when the letter goes out at least {@code noticeDays} before the match. */
    public boolean noticeEnough(LocalDate today, LocalDate matchDay) {
        return rules != null && today.plusDays(rules.noticeDays()).compareTo(matchDay) <= 0;
    }

    /**
     * Builds the kinds from the text of every {@code era/exhibitions.json} (core first, then mods).
     *
     * @throws IllegalArgumentException a record that fails the checks of {@code validate.py}
     */
    public static ExhibitionKinds parse(List<String> filesJson) {
        Map<String, Kind> byId = new LinkedHashMap<>();
        Rules rules = null;
        for (String text : filesJson) {
            JsonValue root = new JsonReader().parse(text);
            JsonValue list = root.get("kinds");
            if (list == null) {
                throw new IllegalArgumentException("exhibitions file has no `kinds`");
            }
            for (JsonValue j = list.child; j != null; j = j.next) {
                Kind k = readKind(j);
                byId.put(k.id(), k);
            }
            if (root.has("rules")) {
                rules = readRules(root.get("rules"));
            }
        }
        if (rules == null) {
            throw new IllegalArgumentException("exhibitions file has no `rules`");
        }
        return new ExhibitionKinds(new ArrayList<>(byId.values()), rules);
    }

    private static int year(String id, JsonValue v) {
        try {
            return Integer.parseInt(v.asString().substring(0, 4));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(id + ": bad year `" + v + "`");
        }
    }

    private static Kind readKind(JsonValue j) {
        String id = j.getString("id", "");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("an exhibition kind without an id");
        }
        if (!j.has("from") || !j.has("to")) {
            throw new IllegalArgumentException(id + ": needs `from` and `to`");
        }
        int from = year(id, j.get("from"));
        int to = year(id, j.get("to"));
        if (to < from) {
            throw new IllegalArgumentException(id + ": `to` is before `from`");
        }
        int lamps = j.getInt("lampCount", 0);
        if (lamps < 1) {
            throw new IllegalArgumentException(id + ": lampCount must be at least 1");
        }
        double fail = j.getDouble("failChance", -1);
        double flicker = j.getDouble("flicker", -1);
        if (fail < 0 || fail > 1 || flicker < 0 || flicker > 1) {
            throw new IllegalArgumentException(id + ": failChance and flicker must be between 0 and 1");
        }
        String rgb = j.getString("colourRgb", "");
        if (!rgb.matches("[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException(id + ": colourRgb must be six hex digits");
        }
        return new Kind(id, j.getString("name", id), from, to, lamps, j.getInt("hireShillings", 0), fail,
                j.getString("ballColour", "whitewash"), rgb, flicker, j.getBoolean("smoke", false),
                j.getString("confidence", ""));
    }

    private static List<Integer> ints(JsonValue a, int lo, int hi, String what) {
        List<Integer> out = new ArrayList<>();
        for (JsonValue v = a == null ? null : a.child; v != null; v = v.next) {
            int n = v.asInt();
            if (n < lo || n > hi) {
                throw new IllegalArgumentException("rules: " + what + " " + n + " outside " + lo + ".." + hi);
            }
            out.add(n);
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("rules: empty " + what);
        }
        return Collections.unmodifiableList(out);
    }

    private static Rules readRules(JsonValue r) {
        JsonValue mix = r.get("failureMix");
        if (mix == null) {
            throw new IllegalArgumentException("rules: no failureMix");
        }
        double flicker = mix.getDouble("FLICKER", 0);
        double partial = mix.getDouble("PARTIAL", 0);
        double total = mix.getDouble("TOTAL", 0);
        if (Math.abs(flicker + partial + total - 1) > 1e-6) {
            throw new IllegalArgumentException("rules: failureMix must add to 1");
        }
        int minMin = r.getInt("failureMinuteMin", 8);
        int minMax = r.getInt("failureMinuteMax", 82);
        if (minMin < 1 || minMin > minMax || minMax > 90) {
            throw new IllegalArgumentException("rules: failure minutes must satisfy 1 <= min <= max <= 90");
        }
        return new Rules(ints(r.get("months"), 1, 12, "month"), ints(r.get("weekdays"), 1, 7, "weekday"),
                r.getInt("kickOffHour", 19), r.getInt("kickOffMinute", 30), r.getInt("noticeDays", 14),
                r.getInt("perClubPerSeason", 1), r.getInt("leaguePerSeason", 3), r.getInt("smallGroundCapacity", 3000),
                r.getDouble("aiAcceptBonus", 0.1), r.getDouble("gateMultiplier", 1.6),
                r.getDouble("admissionMultiplier", 2.0), r.getDouble("guaranteeMultiplier", 1.5),
                r.getDouble("noveltyDecay", 0.6), r.getInt("noveltySeasons", 3), r.getBoolean("rainHalvesBonus", true),
                r.getDouble("depositShare", 0.5), r.getDouble("aiChance", 0.03), flicker, partial, total, minMin,
                minMax);
    }
}
