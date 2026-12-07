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
 * GALA-01 (MATCH_ERA_ATMOSPHERE.md 4.3): the daytime galas a club can hold around a home friendly (athletic sports,
 * a band and display day), read from {@code era/occasions.json}. Every number is a placeholder (D30). Pure data: the
 * arranger asks {@link #availableOn(LocalDate)} for the choices. A mod pack's kinds merge by id; its rules replace the
 * core rules.
 */
public final class GalaKinds {

    /** One gala kind. {@code from}/{@code to}: first and last year it can be held; {@code gateBonus} 0.25 = a quarter more crowd. */
    public record Kind(String id, String name, int from, int to, List<Integer> months, int costShillings,
            double gateBonus, boolean bandIncluded, boolean fireworks, String confidence) {
    }

    /** The limits of a gala: the day, the notice, the caps and the AI chance. */
    public record Rules(List<Integer> weekdays, int noticeDays, int perClubPerSeason, int leagueWidePerSeason,
            double aiChance) {
    }

    /** No kinds: no gala is ever offered (the safe failure). */
    public static final GalaKinds EMPTY = new GalaKinds(Collections.emptyList(), null);

    private final List<Kind> kinds;
    private final Rules rules;

    private GalaKinds(List<Kind> kinds, Rules rules) {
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

    /** The same kinds with another AI chance (a test's lever; the data stays as shipped). */
    public GalaKinds withAiChance(double aiChance) {
        return rules == null ? this : new GalaKinds(kinds, new Rules(rules.weekdays(), rules.noticeDays(),
                rules.perClubPerSeason(), rules.leagueWidePerSeason(), aiChance));
    }

    /** The kinds that can be held on {@code day}: its year within {@code from..to} and its month in the kind's months. */
    public List<Kind> availableOn(LocalDate day) {
        List<Kind> out = new ArrayList<>();
        for (Kind k : kinds) {
            if (day.getYear() >= k.from() && day.getYear() <= k.to() && k.months().contains(day.getMonthValue())) {
                out.add(k);
            }
        }
        return out;
    }

    /** True when the weekday of {@code day} fits a gala (a Saturday afternoon). False with no rules. */
    public boolean dayFits(LocalDate day) {
        return rules != null && rules.weekdays().contains(day.getDayOfWeek().getValue());
    }

    /** True when the arrangement is made at least {@code noticeDays} before the match. */
    public boolean noticeEnough(LocalDate today, LocalDate matchDay) {
        return rules != null && today.plusDays(rules.noticeDays()).compareTo(matchDay) <= 0;
    }

    /**
     * Builds the kinds from the text of every {@code era/occasions.json} (core first, then mods).
     *
     * @throws IllegalArgumentException a record that fails the checks of {@code validate.py}
     */
    public static GalaKinds parse(List<String> filesJson) {
        Map<String, Kind> byId = new LinkedHashMap<>();
        Rules rules = null;
        for (String text : filesJson) {
            JsonValue root = new JsonReader().parse(text);
            JsonValue list = root.get("kinds");
            if (list == null) {
                throw new IllegalArgumentException("occasions file has no `kinds`");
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
            throw new IllegalArgumentException("occasions file has no `rules`");
        }
        return new GalaKinds(new ArrayList<>(byId.values()), rules);
    }

    private static int year(String id, JsonValue v) {
        try {
            return Integer.parseInt(v.asString().substring(0, 4));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(id + ": bad year `" + v + "`");
        }
    }

    private static List<Integer> ints(JsonValue a, int lo, int hi, String what) {
        List<Integer> out = new ArrayList<>();
        for (JsonValue v = a == null ? null : a.child; v != null; v = v.next) {
            int n = v.asInt();
            if (n < lo || n > hi) {
                throw new IllegalArgumentException(what + " " + n + " outside " + lo + ".." + hi);
            }
            out.add(n);
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("empty " + what + " list");
        }
        return Collections.unmodifiableList(out);
    }

    private static Kind readKind(JsonValue j) {
        String id = j.getString("id", "");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("a gala kind without an id");
        }
        if (!j.has("from") || !j.has("to")) {
            throw new IllegalArgumentException(id + ": needs `from` and `to`");
        }
        int from = year(id, j.get("from"));
        int to = year(id, j.get("to"));
        if (to < from) {
            throw new IllegalArgumentException(id + ": `to` is before `from`");
        }
        int cost = j.getInt("costShillings", -1);
        if (cost < 0) {
            throw new IllegalArgumentException(id + ": costShillings must be 0 or more");
        }
        double bonus = j.getDouble("gateBonus", -1);
        if (bonus < 0 || bonus > 2) {
            throw new IllegalArgumentException(id + ": gateBonus must be between 0 and 2");
        }
        return new Kind(id, j.getString("name", id), from, to, ints(j.get("months"), 1, 12, id + ": month"), cost,
                bonus, j.getBoolean("bandIncluded", false), j.getBoolean("fireworks", false),
                j.getString("confidence", ""));
    }

    private static Rules readRules(JsonValue r) {
        double ai = r.getDouble("aiChance", 0);
        if (ai < 0 || ai > 1) {
            throw new IllegalArgumentException("rules: aiChance must be between 0 and 1");
        }
        return new Rules(ints(r.get("weekdays"), 1, 7, "rules: weekday"), r.getInt("noticeDays", 14),
                r.getInt("perClubPerSeason", 1), r.getInt("leagueWidePerSeason", 4), ai);
    }
}
