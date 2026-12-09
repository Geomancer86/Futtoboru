package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * LD-01 (docs/design/LEAGUE_DETAIL.md section 3.2, D73): the league-detail presets of {@code detail/presets.json},
 * each mapping the D72 tiers (or the start country) to the two dials, detail and playable, plus per-country rows that
 * win over the tier rules. Read-only data; nothing in play reads it yet (LD-02/LD-03 will).
 */
public final class DetailPresets {

    /** the id of the Historical-world preset, today's world */
    public static final String TIERS = "tiers";

    /** which levels of a scope's pyramids a rule sets */
    public enum Levels {
        ALL, TOP, LOWER, FEEDERS
    }

    /** one tier rule: a scope ({@code T1}..{@code T4} or {@code start}) and its levels at a detail */
    public record Rule(String scope, Levels levels, Detail detail, boolean playable) {
    }

    /** one country row; {@code level} null = every level of its pyramid */
    public record Country(String country, Integer level, Detail detail, boolean playable) {
    }

    /** one preset */
    public record Preset(String id, String textKey, boolean isDefault, List<Rule> rules, List<Country> countries) {

        /** @return the country row for a country and level (a row for that level first, then one for every level); null = none */
        public Country country(String countryId, int level) {
            Country any = null;
            for (Country c : countries) {
                if (c.country().equals(countryId)) {
                    if (c.level() != null && c.level() == level) {
                        return c;
                    }
                    if (c.level() == null) {
                        any = c;
                    }
                }
            }
            return any;
        }
    }

    private final Map<String, Preset> byId;

    private DetailPresets(Map<String, Preset> byId) {
        this.byId = byId;
    }

    /** @return the presets the loaded packs hold, in load order (a later pack's preset of the same id replaces it) */
    public static DetailPresets from(GameData data) {
        Map<String, Preset> out = new LinkedHashMap<>();
        if (data != null) {
            for (DataRecord r : data.records("detail_preset", null)) {
                out.put(r.str("id"), read(r));
            }
        }
        return new DetailPresets(out);
    }

    private static Preset read(DataRecord r) {
        List<Rule> rules = new ArrayList<>();
        for (JsonValue x : children(r.raw("rules"))) {
            rules.add(new Rule(x.getString("scope"), Levels.valueOf(x.getString("levels").toUpperCase(java.util.Locale.ROOT)),
                    Detail.parse(x.getString("detail")), x.getBoolean("playable", false)));
        }
        List<Country> countries = new ArrayList<>();
        for (JsonValue x : children(r.raw("countries"))) {
            countries.add(new Country(x.getString("country"), x.has("level") ? x.getInt("level") : null,
                    Detail.parse(x.getString("detail")), x.getBoolean("playable", false)));
        }
        return new Preset(r.str("id"), r.str("textKey"), Boolean.TRUE.equals(r.bool("default", false)),
                Collections.unmodifiableList(rules), Collections.unmodifiableList(countries));
    }

    private static List<JsonValue> children(JsonValue list) {
        List<JsonValue> out = new ArrayList<>();
        for (JsonValue x = list == null || !list.isArray() ? null : list.child; x != null; x = x.next) {
            out.add(x);
        }
        return out;
    }

    /** @return every preset in load order */
    public List<Preset> all() {
        return new ArrayList<>(byId.values());
    }

    /** @return the preset of an id, or null */
    public Preset get(String id) {
        return byId.get(id);
    }

    /** @return the preset marked default (the first one when several are), else {@link #TIERS}; null when none loaded */
    public Preset defaultPreset() {
        for (Preset p : byId.values()) {
            if (p.isDefault()) {
                return p;
            }
        }
        return byId.get(TIERS);
    }
}
