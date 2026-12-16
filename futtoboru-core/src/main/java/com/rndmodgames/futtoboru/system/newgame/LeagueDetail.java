package com.rndmodgames.futtoboru.system.newgame;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * LD-03 (D73, docs/design/LEAGUE_DETAIL.md section 3.5): the one resolver every system asks "what does this league
 * level run?". A level's two dials, {@link Detail} and playable, come in four layers, each winning over the one before:
 * <ol>
 * <li><b>pack:</b> the baseline: a league of the foreign manifest ({@code foreign/leagues.json}) at its manifest
 * detail (a country with a manifest league and no league entry: that country's detail), any other league Full; AI
 * only;</li>
 * <li><b>preset tier:</b> the preset's rule for the country's tier, when the start season gives one
 * ({@code season.json} {@code tiers}: {@code {"england": "T1"}}; no pack gives tiers yet);</li>
 * <li><b>preset country row</b> ({@code detail/presets.json} {@code countries}); then the <b>start country</b>, which
 * a career is built around: the preset's {@code start} rule, else Full and playable;</li>
 * <li><b>override:</b> the save's hand change ({@link WorldOptions#leagueDetailOverrides}) keyed by the league's data
 * id, else {@code country:level}, else the country; it sets the detail and keeps playable only where the detail
 * allows it.</li>
 * </ol>
 * Keyed by league data id until C2-05 brings pyramid levels. The Historical-world preset ({@link DetailPresets#TIERS},
 * the default and every older save's) reproduces today's world: England and Scotland Full playable (FIX-LDSTART),
 * Argentina (outside an Argentine career) and every other manifest league Scores.
 */
public final class LeagueDetail {

    /** which layer decided a value (for tests and the "why" lines) */
    public enum Source {
        PACK, TIER, COUNTRY, START, OVERRIDE
    }

    /** a level's two dials; playable is never true below Quick */
    public record Value(Detail detail, boolean playable, Source source) {

        /** @return true when the level is built and played as real clubs and fixtures (Quick or Full) */
        public boolean builds() {
            return detail.canBePlayable();
        }

        /** @return true when the level runs at all as a season (Squads or more); Names and Off run nothing */
        public boolean runs() {
            return detail.stars() >= Detail.SQUADS.stars();
        }

        /**
         * @return true when the league shows as a background digest ({@code ForeignLeagues}) when the game has no
         *         league of its own for it: anything above Names (a level asking for more than Scores shows its
         *         scores until LD-07 materialises it)
         */
        public boolean background() {
            return detail.stars() >= Detail.SCORES.stars();
        }
    }

    /** where a league sits: its data id, country and level (1 = top) */
    public record Place(String league, String country, int level) {
    }

    /** the presets of the last GameData asked about (read once per data) */
    private static Object cachedData; // GameData.keyOf: never the data itself
    private static DetailPresets cachedPresets;

    private LeagueDetail() {
    }

    // ------------------------------------------------------------------------------------------------ in a game

    /** @return the dials of the league of this data id in this game (the save's preset and overrides) */
    public static Value of(SaveGame game, String leagueDataId) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        League league = game != null && leagueDataId != null ? Leagues.byDataId(game, leagueDataId) : null;
        Place place = league != null ? placeOf(game, league, leagueDataId) : placeOf(data, leagueDataId);
        return resolve(game, data, place);
    }

    /** @return the dials of a league of this game */
    public static Value of(SaveGame game, League league) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        String id = league == null ? null : Leagues.dataIdOf(game, league);
        return resolve(game, data, league == null ? placeOf(data, id) : placeOf(game, league, id));
    }

    /** @return true when the player may start at, apply to or be offered a club of this league */
    public static boolean playable(SaveGame game, String leagueDataId) {
        return of(game, leagueDataId).playable();
    }

    /** @return true when the player may start at, apply to or be offered a club of this league */
    public static boolean playable(SaveGame game, League league) {
        return of(game, league).playable();
    }

    /**
     * LD-05: the dials of a club's level in this game: its league's; a club outside every league reads as its
     * country's top level (keyed by the country, so a country override or row decides it).
     */
    public static Value of(SaveGame game, Club club) {
        League league = club == null ? null : Leagues.of(game, club);
        if (league != null) {
            return of(game, league);
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        return resolve(game, data, new Place(null, country, 1));
    }

    /**
     * LD-05: true when the player may start at, apply to or be offered a post at this club (its level is playable).
     * A null club or a club with no country is not gated (true), as before LD-05.
     */
    public static boolean playable(SaveGame game, Club club) {
        if (club == null || (club.getCountry() == null && Leagues.of(game, club) == null)) {
            return true;
        }
        return of(game, club).playable();
    }

    /**
     * LD-12 (section 3.6): true when the club's level holds men (Squads or more), so systems that read men (the
     * Abroad list, national-side pools, cup entry) may use its squad; a Scores, Names or Off level has none to read.
     * A null club holds none; a club with no country and no league is not gated (true), as before LD-12.
     */
    public static boolean hasMen(SaveGame game, Club club) {
        if (club == null) {
            return false;
        }
        if (club.getCountry() == null && Leagues.of(game, club) == null) {
            return true;
        }
        return of(game, club).runs();
    }

    /** LD-05: the language key of the "why" line of a club the player may not hold */
    public static final String WHY_AI_ONLY = "league_detail_ai_only_why";

    /**
     * LD-05: the "why" line of a club whose level is AI only ("Scottish League: AI only in this world"); the league's
     * name, else the club's country; empty when the player may hold a post there.
     */
    public static String whyNotPlayable(SaveGame game, Club club) {
        if (playable(game, club)) {
            return "";
        }
        League league = Leagues.of(game, club);
        String where = league != null && league.getName() != null ? league.getName()
                : club.getCountry() != null ? club.getCountry().getCommonName() : club.getName();
        return whyLine(where);
    }

    /** LD-05: the "why" line of an AI-only level by its name */
    public static String whyLine(String where) {
        return com.rndmodgames.localization.LanguageModLoader.format(WHY_AI_ONLY, where);
    }

    private static Value resolve(SaveGame game, GameData data, Place place) {
        String start = WorldOptions.startCountry(game); // LD-05: the career's own start country, when recorded
        start = start != null ? start : startCountry(data);
        if (start == null && game != null && game.getOwner() != null && game.getOwner().getCurrentCountry() != null) {
            start = game.getOwner().getCurrentCountry().getDataId();
        }
        return resolve(presets(data), WorldOptions.leagueDetail(game), WorldOptions.leagueDetailOverrides(game),
                WorldOptions.leagueDetailPlayable(game), start, tiers(data), place,
                baseline(place.league(), place.country()));
    }

    // ------------------------------------------------------------------------------------------------ at the build

    /**
     * @return the dials a database build gives a league of the data (the default preset, no overrides: the build runs
     *         before a save's world is known; LD-06/LD-11 pass the save's world in)
     */
    public static Value atBuild(GameData data, String leagueDataId, String country, Integer level) {
        DetailPresets presets = presets(data);
        DetailPresets.Preset def = presets == null ? null : presets.defaultPreset();
        return resolve(presets, def == null ? DetailPresets.TIERS : def.id(), Map.of(), startCountry(data), tiers(data),
                new Place(leagueDataId, country, level == null ? 1 : level), baseline(leagueDataId, country));
    }

    // ------------------------------------------------------------------------------------------------ the rule

    /**
     * The resolver itself, a pure function of its inputs.
     *
     * @param presets      the loaded presets, or null (then only the pack, the start country and overrides count)
     * @param presetId     the save's preset id (an unknown id reads as the default preset)
     * @param overrides    the hand changes, or null
     * @param startCountry the career's start country data id, or null
     * @param tiers        country data id to tier ({@code T1}..{@code T4}), or null
     * @param place        the league
     * @param baseline     the pack's detail ({@link #baseline})
     */
    public static Value resolve(DetailPresets presets, String presetId, Map<String, Detail> overrides,
            String startCountry, Map<String, String> tiers, Place place, Detail baseline) {
        return resolve(presets, presetId, overrides, null, startCountry, tiers, place, baseline);
    }

    /**
     * LD-06: as {@link #resolve(DetailPresets, String, Map, String, Map, Place, Detail)}, with the playable dial set by
     * hand ({@link WorldOptions#leagueDetailPlayable}): an override's key that also has a playable entry sets it (still
     * never above what the detail allows).
     */
    public static Value resolve(DetailPresets presets, String presetId, Map<String, Detail> overrides,
            Map<String, Boolean> playable, String startCountry, Map<String, String> tiers, Place place,
            Detail baseline) {
        Value v = new Value(baseline == null ? Detail.FULL : baseline, false, Source.PACK);
        DetailPresets.Preset preset = null;
        if (presets != null) {
            preset = presetId != null ? presets.get(presetId) : null;
            preset = preset != null ? preset : presets.defaultPreset();
        }
        String country = place.country();
        if (preset != null && country != null) {
            String tier = tiers != null ? tiers.get(country) : null;
            DetailPresets.Rule rule = tier != null ? rule(preset.rules(), tier, place.level()) : null;
            if (rule != null) {
                v = new Value(rule.detail(), rule.playable(), Source.TIER);
            }
            DetailPresets.Country row = preset.country(country, place.level());
            // W65-13: a tier the pack names for the country decides it; the country rows only reproduce today's
            // world where the pack says nothing (England 1888 and every pack without tiers read as before)
            if (row != null && rule == null) {
                v = new Value(row.detail(), row.playable(), Source.COUNTRY);
            }
        }
        if (country != null && country.equals(startCountry)) {
            DetailPresets.Rule rule = preset != null ? rule(preset.rules(), "start", place.level()) : null;
            v = rule != null ? new Value(rule.detail(), rule.playable(), Source.START)
                    : new Value(Detail.FULL, true, Source.START);
        }
        String key = overrideKey(overrides, place);
        if (key != null) {
            Boolean play = playable != null ? playable.get(key) : null;
            v = new Value(overrides.get(key), play != null ? play : v.playable(), Source.OVERRIDE);
        }
        return v.detail() != null && v.playable() && !v.detail().canBePlayable()
                ? new Value(v.detail(), false, v.source())
                : v.detail() == null ? new Value(Detail.FULL, false, v.source()) : v;
    }

    /** the rule of a scope for a level: a TOP/LOWER rule before an ALL rule; FEEDERS never (no feeder levels yet) */
    private static DetailPresets.Rule rule(List<DetailPresets.Rule> rules, String scope, int level) {
        DetailPresets.Rule all = null;
        for (DetailPresets.Rule r : rules) {
            if (!r.scope().equalsIgnoreCase(scope)) {
                continue;
            }
            switch (r.levels()) {
            case TOP:
                if (level <= 1) {
                    return r;
                }
                break;
            case LOWER:
                if (level > 1) {
                    return r;
                }
                break;
            case ALL:
                all = all == null ? r : all;
                break;
            default:
                break;
            }
        }
        return all;
    }

    /** the key of the hand change that applies to a place: its league id, else {@code country:level}, else the country */
    private static String overrideKey(Map<String, Detail> overrides, Place place) {
        if (overrides == null || overrides.isEmpty()) {
            return null;
        }
        if (place.league() != null && overrides.get(place.league()) != null) {
            return place.league();
        }
        if (place.country() != null) {
            String level = place.country() + ":" + place.level();
            if (overrides.get(level) != null) {
                return level;
            }
            return overrides.get(place.country()) != null ? place.country() : null;
        }
        return null;
    }

    /**
     * @return the pack's detail of a league: its foreign-manifest detail; else, for a country with a manifest league,
     *         that league's detail (the country is followed by its digest); else Full (a league the data builds)
     */
    public static Detail baseline(String leagueDataId, String country) {
        List<ForeignLeagueManifest.Entry> manifest = ForeignLeagueManifest.entries();
        ForeignLeagueManifest.Entry byId = leagueDataId == null ? null : ForeignLeagueManifest.find(manifest, leagueDataId);
        if (byId != null) {
            return byId.detail();
        }
        for (ForeignLeagueManifest.Entry e : manifest) {
            if (country != null && country.equals(e.country())) {
                return e.detail();
            }
        }
        return Detail.FULL;
    }

    // ------------------------------------------------------------------------------------------------ lookups

    private static Place placeOf(SaveGame game, League league, String id) {
        String country = league.getCountryDataId();
        if (country == null && Leagues.isTopOf(game, league, Leagues.legacyPyramid())) {
            country = "england"; // a save made before leagues carried their country: the Football League
        }
        return new Place(id, country, Leagues.effectiveLevelOf(game, league));
    }

    private static Place placeOf(GameData data, String id) {
        DataRecord c = data != null && id != null ? data.get(GameData.COMPETITION, id) : null;
        String country = c != null ? c.ref("country") : null;
        Integer level = data != null ? data.competitionLevel(id) : null;
        if (country == null && id != null) {
            ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(id);
            country = e != null ? e.country() : null;
        }
        return new Place(id, country, level == null ? 1 : level);
    }

    /** @return the presets of the data, read once per GameData; null without data */
    static synchronized DetailPresets presets(GameData data) {
        if (data == null) {
            return null;
        }
        if (GameData.keyOf(data) != cachedData) {
            cachedPresets = DetailPresets.from(data);
            cachedData = GameData.keyOf(data);
        }
        return cachedPresets;
    }

    /**
     * @return the country a career on the start season is built around: its first {@code startCountries} entry (LD-05:
     *         Scotland on 1890-91, SCOT-PLAY-1), else its first country; or null
     */
    public static String startCountry(GameData data) {
        DataRecord season = data == null || data.startSeason() == null ? null : data.get(GameData.SEASON, data.startSeason());
        List<String> ids = season == null ? List.of() : season.refs("startCountries");
        ids = !ids.isEmpty() ? ids : season == null ? List.of() : season.refs("countries");
        return ids.isEmpty() ? null : ids.get(0);
    }

    /** @return the start season's country tiers ({@code tiers} object of its season record); empty when none */
    public static Map<String, String> tiers(GameData data) {
        DataRecord season = data == null || data.startSeason() == null ? null : data.get(GameData.SEASON, data.startSeason());
        return season == null ? new TreeMap<>() : tiersOf(season);
    }

    /** W65-13: @return a season record's country tiers ({@code countryTiers}, W65-11; the older {@code tiers} too) */
    public static Map<String, String> tiersOf(DataRecord season) {
        Map<String, String> out = new TreeMap<>();
        for (String field : new String[] { "tiers", "countryTiers" }) {
            JsonValue t = season.raw(field);
            for (JsonValue x = t != null && t.isObject() ? t.child : null; x != null; x = x.next) {
                out.put(x.name, x.asString());
            }
        }
        return out;
    }
}
