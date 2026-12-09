package com.rndmodgames.futtoboru.engine.country;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * DC-05 (D80): the per-country option facts the market code reads, from {@code countries.json} (no country literal in
 * the code): the national language ({@code language}), the continent, the groups a country belongs to ({@code groups},
 * e.g. {@code home-nations}: one UK market, and men of one count as their own in another), the body it was a colony of
 * ({@code colonialOf}, a {@code colonial} count) and its football association's id ({@code association}, the body a
 * bar names) and its dated exchange controls ({@code exchangeControls}). A new country gets all of it from data alone. Installed by the DatabaseLoader at load; before that (unit
 * tests with no world) it reads the core {@code countries.json} from the classpath once. AI clubs read the same facts.
 */
public final class CountryFacts {

    /** one country's facts (null fields: not given) */
    public record Facts(String language, String continent, Set<String> groups, String colonialOf, String association,
            List<ExchangeControl> controls, String poachedBy, LocalDate poachPointerFrom) {
    }

    /** a dated exchange control on money leaving the country: the wait in days and the permitting body (until inclusive) */
    public record ExchangeControl(LocalDate from, LocalDate until, int days, String body) {

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (until == null || !day.isAfter(until));
        }
    }

    private static final String CORE = "gamedata/core/countries.json";

    private static volatile Map<String, Facts> facts;

    private CountryFacts() {
    }

    /** DatabaseLoader: the facts of every loaded country (data id to facts) */
    public static void install(Map<String, Facts> byCountry) {
        facts = byCountry == null ? null : Map.copyOf(byCountry);
    }

    /** @return the facts of one parsed country record (DatabaseLoader and the classpath read share it) */
    public static Facts of(String language, String continent, List<String> groups, String colonialOf,
            String association, List<ExchangeControl> controls) {
        return of(language, continent, groups, colonialOf, association, controls, null);
    }

    /**
     * DC-05b: @return the facts, with the country whose professional clubs poach its men ({@code poachedBy}: the
     *         Scots to England; null = none)
     */
    public static Facts of(String language, String continent, List<String> groups, String colonialOf,
            String association, List<ExchangeControl> controls, String poachedBy) {
        return of(language, continent, groups, colonialOf, association, controls, poachedBy, null);
    }

    /**
     * DC-06r: @return the facts, with the day from which the poaching country's clubs are pointed at this country's
     *         men ({@code poachPointerFrom}: the Scots from the 1890-91 preseason; null = never)
     */
    public static Facts of(String language, String continent, List<String> groups, String colonialOf,
            String association, List<ExchangeControl> controls, String poachedBy, LocalDate poachPointerFrom) {
        return new Facts(language, continent, groups == null ? Set.of() : Set.copyOf(groups), colonialOf, association,
                controls == null ? List.of() : List.copyOf(controls), poachedBy, poachPointerFrom);
    }

    /** @return one exchange control row from its fields (dates as ISO strings; until may be null) */
    public static ExchangeControl control(String from, String until, int days, String body) {
        return new ExchangeControl(LocalDate.parse(from), until != null ? LocalDate.parse(until) : null, days, body);
    }

    private static Map<String, Facts> all() {
        Map<String, Facts> f = facts;
        if (f == null) {
            synchronized (CountryFacts.class) {
                if (facts == null) {
                    facts = readCore();
                }
                f = facts;
            }
        }
        return f;
    }

    static Map<String, Facts> readCore() {
        Map<String, Facts> out = new HashMap<>();
        ClassLoader loader = CountryFacts.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(CORE)) {
            if (in == null) {
                return out;
            }
            JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            for (JsonValue v = root.child; v != null; v = v.next) {
                String id = v.getString("id", null);
                if (id == null) {
                    continue;
                }
                JsonValue g = v.get("groups");
                List<String> groups = g == null ? List.of() : List.of(g.asStringArray());
                List<ExchangeControl> controls = new ArrayList<>();
                JsonValue ec = v.get("exchangeControls");
                for (JsonValue x = ec != null ? ec.child : null; x != null; x = x.next) {
                    controls.add(control(x.getString("from"), x.getString("until", null), x.getInt("days"),
                            x.getString("body")));
                }
                out.put(id, of(v.getString("language", null), v.getString("continent", null), groups,
                        v.getString("colonialOf", null), v.getString("association", null), controls,
                        v.getString("poachedBy", null), date(v.getString("poachPointerFrom", null))));
            }
        } catch (IOException | RuntimeException e) {
            return out;
        }
        return out;
    }

    private static Facts get(String country) {
        return country == null ? null : all().get(country);
    }

    /** @return the country's national language id, or null when the data gives none */
    public static String language(String country) {
        Facts f = get(country);
        return f != null ? f.language() : null;
    }

    /** @return the country's continent id, or null for an unknown country */
    public static String continent(String country) {
        Facts f = get(country);
        return f != null ? f.continent() : null;
    }

    /** @return true when the country belongs to the group ({@code countries.json} {@code groups}) */
    public static boolean inGroup(String country, String group) {
        Facts f = get(country);
        return f != null && f.groups().contains(group);
    }

    /** @return true when both countries belong to the group */
    public static boolean bothIn(String a, String b, String group) {
        return inGroup(a, group) && inGroup(b, group);
    }

    /** @return the country this one was a colony of, or null */
    public static String colonialOf(String country) {
        Facts f = get(country);
        return f != null ? f.colonialOf() : null;
    }

    /** @return the exchange control the country keeps on {@code day}, or null */
    public static ExchangeControl exchangeControl(String country, LocalDate day) {
        Facts f = get(country);
        if (f == null || day == null) {
            return null;
        }
        for (ExchangeControl c : f.controls()) {
            if (c.covers(day)) {
                return c;
            }
        }
        return null;
    }

    /**
     * DC-05b: @return the country whose professional clubs poach men of {@code country} ({@code poachedBy}: the Scots
     *         went south to England), or null
     */
    public static String poachedBy(String country) {
        Facts f = get(country);
        return f != null ? f.poachedBy() : null;
    }

    /**
     * DC-06r: @return the day from which {@code country}'s poachers are pointed at its men ({@code poachPointerFrom}),
     *         or null (never)
     */
    public static LocalDate poachPointerFrom(String country) {
        Facts f = get(country);
        return f != null ? f.poachPointerFrom() : null;
    }

    private static LocalDate date(String iso) {
        return iso == null ? null : LocalDate.parse(iso);
    }

    /** DC-05b: @return true for a country whose men another country's professional clubs poach (Scotland) */
    public static boolean isPoachSource(String country) {
        return poachedBy(country) != null;
    }

    /** DC-05b: @return true for a country whose professional clubs poach another country's men (England) */
    public static boolean isPoacher(String country) {
        return poachSourceOf(country) != null;
    }

    /** DC-05b: @return a country whose men {@code poacher}'s clubs poach (the first in id order), or null */
    public static String poachSourceOf(String poacher) {
        if (poacher == null) {
            return null;
        }
        String out = null;
        for (Map.Entry<String, Facts> e : all().entrySet()) {
            if (poacher.equals(e.getValue().poachedBy()) && (out == null || e.getKey().compareTo(out) < 0)) {
                out = e.getKey();
            }
        }
        return out;
    }

    /** @return the country whose football association has that id, or null */
    public static String countryOfAssociation(String body) {
        if (body == null) {
            return null;
        }
        for (Map.Entry<String, Facts> e : all().entrySet()) {
            if (body.equals(e.getValue().association())) {
                return e.getKey();
            }
        }
        return null;
    }
}
