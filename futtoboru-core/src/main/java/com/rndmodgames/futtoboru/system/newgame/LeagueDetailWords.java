package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-02 (D73, LEAGUE_DETAIL section 3.3): the words the read-only league-detail rows show (New Career World step,
 * Settings World tab): the preset's name and why line, and one line per hand change, the Detail word with its stars
 * (D46). Text only; the screens lay it out.
 */
public final class LeagueDetailWords {

    private LeagueDetailWords() {
    }

    /** @return the preset's word ("Historical world"); the id itself when the language has no word for it */
    public static String presetWord(String presetId) {
        String id = presetId == null || presetId.isBlank() ? DetailPresets.TIERS : presetId;
        String key = "league_detail_preset_" + id;
        String word = LanguageModLoader.getValue(key);
        return word == null || word.equals(key) ? id : word;
    }

    /** @return the preset's why line; empty when the language has none */
    public static String presetWhy(String presetId) {
        String id = presetId == null || presetId.isBlank() ? DetailPresets.TIERS : presetId;
        String key = "league_detail_preset_" + id + "_why";
        String why = LanguageModLoader.getValue(key);
        return why == null || why.equals(key) ? "" : why;
    }

    /** @return the Detail word with its stars ("Squads (3 stars)"; the word alone when stars are off or Off) */
    public static String detailWithStars(Detail detail) {
        String word = LanguageModLoader.getValue(detail.wordKey());
        return detail.stars() == 0 ? word : PerceptionStars.withText(word, detail.rating());
    }

    /** @return a level key ({@code scotland:1}) in words ("Scotland, level 1"); a key with no level: its name */
    public static String placeOf(String key) {
        int colon = key.lastIndexOf(':');
        String name = colon > 0 ? key.substring(0, colon) : key;
        name = name.replace('-', ' ').replace('_', ' ');
        name = name.isEmpty() ? name : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
        return colon > 0 ? LanguageModLoader.format("league_detail_place_level", name, key.substring(colon + 1)) : name;
    }

    /** @return one line per hand change ("Scotland, level 1: Squads (3 stars)"), in key order */
    public static List<String> overrideLines(Map<String, Detail> overrides) {
        List<String> out = new ArrayList<>();
        if (overrides != null) {
            for (Map.Entry<String, Detail> e : overrides.entrySet()) {
                out.add(LanguageModLoader.format("league_detail_override_line", placeOf(e.getKey()),
                        detailWithStars(e.getValue())));
            }
        }
        return out;
    }

    /** @return the overrides as one text: the lines joined, or "No changes by hand" when there are none */
    public static String overridesText(Map<String, Detail> overrides) {
        List<String> lines = overrideLines(overrides);
        return lines.isEmpty() ? LanguageModLoader.getValue("league_detail_no_overrides") : String.join("\n", lines);
    }
}
