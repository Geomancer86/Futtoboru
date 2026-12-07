package com.rndmodgames.futtoboru.system.newgame;

import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CRAM-WORLD: the options a world was created with (SETTINGS_V2 section 3 and 4). They are chosen at New Career, fixed
 * for the save and kept in {@link SaveGame#getWorld()} (optional text values, so older saves load without them and
 * {@code saveVersion} stays 3). Settings shows them read-only and a later "why" line can cite them.
 *
 * <p>Only options that exist today are here. TODO(post-1.0): world divergence, world source, economy / inflation and
 * institution backing (WORLD_DIVERGENCE, Realism/Period): add a key below, record it in {@link #record}, badge it in
 * {@link #nonDefault}, and add one row to the World tab of SettingsScreen; nothing else changes.
 */
public final class WorldOptions {

    /** the season the career started in, as its start year ("1888") */
    public static final String START_SEASON = "startSeason";
    /** the match engine id the career plays on ({@code instant} or {@code ecs}) */
    public static final String MATCH_ENGINE = "matchEngine";

    /**
     * E06-FLIP (D53 C-6): how {@link #MATCH_ENGINE} was set: {@link #ENGINE_PICKED} (the player's pick at New Career,
     * from 3 Dec 2026 on) or {@link #ENGINE_SWITCHED} (an older career moved to the ECS engine on load). Absent in
     * saves made before E06-FLIP: their engine was the old default, not a choice, so they switch on load
     * ({@link #switchToEcs}).
     */
    public static final String MATCH_ENGINE_CHOICE = "matchEngineChoice";
    /** {@link #MATCH_ENGINE_CHOICE}: picked by the player at New Career (kept as it is, legacy modes included) */
    public static final String ENGINE_PICKED = "picked";
    /** {@link #MATCH_ENGINE_CHOICE}: an older career switched to the ECS engine on load (D53 C-6) */
    public static final String ENGINE_SWITCHED = "switched";

    /** the money and inflation mode ({@link Inflation}: off, reduced or historical) */
    public static final String INFLATION = "inflation";

    /**
     * TAC-13: "true" when the career was made with the anachronism option: tactic steps outside their era (the era gates
     * of {@code tactics/options.json}) may be played, labelled as an anachronism (VISION: modern ideas only as a
     * labelled setting). Absent = off, so older saves load without it and {@code saveVersion} stays 3.
     */
    public static final String ANACHRONISM = "anachronism";

    /** NG-WORLD (DIV-02): "true" when the world seed was typed by hand (the seed itself is {@link SaveGame#getSeed()}) */
    public static final String SEED_TYPED = "seedTyped";

    /** RG-7: "off" when the world was made without regens; absent = regens on (older saves load unchanged) */
    public static final String REGENS = "regens";

    /** RG-7: the {@link RegenShare} id when not the default (Some); absent = Some */
    public static final String REGEN_SHARE = "regenShare";

    /** RG-19: "sourced" when only sourced youth dates count; absent = placeholder dates on (Q-P5-5) */
    public static final String YOUTH_DATES = "youthDates";

    /** RG-11: the regen archives the career opted into, ids comma-separated in order; absent = none (REGENS Q3) */
    public static final String REGEN_ARCHIVES = "regenArchives";

    /** RG-7b: "off" when the world was made without press hype; absent = hype on (older saves load unchanged) */
    public static final String HYPE = "hype";

    /** the key {@link #nonDefault} gives a typed seed under (its value is the seed) */
    public static final String SEED = "seed";

    /** SET-PRESET: the Realism preset id the world was made with ({@link RealismPreset}; absent in older saves) */
    public static final String PRESET = "preset";

    /** W-01 (D63): the world setting ({@link WorldMode}); absent = historical, so older saves load unchanged */
    public static final String WORLD_MODE = "worldMode";

    /**
     * LD-02 (D73, LEAGUE_DETAIL section 3.2): the league-detail preset id the world was made with
     * ({@code detail/presets.json}); absent in older saves, which read as {@link DetailPresets#TIERS} (Historical
     * world). Nothing in play reads it yet (LD-03).
     */
    public static final String LEAGUE_DETAIL = "leagueDetail";

    /**
     * LD-02: the hand changes over the preset, per league level: {@code key=detail} pairs joined by commas, the key a
     * league or pyramid id and its level ({@code scotland:1=squads}), the detail one of the six {@link Detail} words.
     * LD-06: a word may carry the playable dial after a slash ({@code scotland:1=full/play}, {@code england:2=quick/ai})
     * when the hand change sets it apart from what the level would get. Absent = none.
     */
    public static final String LEAGUE_DETAIL_OVERRIDES = "leagueDetailOverrides";

    /** LD-06: the playable dial's marks after an override's word */
    private static final String PLAY = "/play";
    private static final String AI = "/ai";

    /**
     * E06-PLUMB: the producer's switch (E-06): whether a new career plays on the ECS engine unless the player says
     * otherwise. E06-FLIP (D53 C-4, 3 Dec 2026): on; the instant result stays a mode the player can pick at New
     * Career and the fallback when the ECS engine cannot play a match.
     */
    public static final boolean ECS_BY_DEFAULT = true;

    /** the default start season (1888-89, the first season of the game) */
    public static final int DEFAULT_START_YEAR = 1888;

    private WorldOptions() {
    }

    /** Writes the world options of a new career into the game ({@code engineId} is the engine selected now). */
    public static void record(SaveGame game, Season season, String engineId) {
        if (game == null) {
            return;
        }
        if (season != null && season.getStartDate() != null) {
            game.getWorld().put(START_SEASON, Integer.toString(season.getStartDate().getYear()));
        }
        game.getWorld().put(MATCH_ENGINE, MatchEngine.ECS.equals(engineId) ? MatchEngine.ECS : MatchEngine.INSTANT);
        game.getWorld().put(MATCH_ENGINE_CHOICE, ENGINE_PICKED);
        game.getWorld().put(INFLATION, Inflation.selectedId());
    }

    /**
     * E06-FLIP (D53 C-6): an older career (no engine, or the instant result as the old default, and no
     * {@link #MATCH_ENGINE_CHOICE}) plays on the ECS engine from its next match; matches already played keep their
     * stored results, logs and engine version. A career whose engine the player picked keeps it.
     *
     * @return true when the game moved from the instant result to the ECS engine now (once: the mark stays in the save)
     */
    public static boolean switchToEcs(SaveGame game) {
        if (game == null || game.getWorld().get(MATCH_ENGINE_CHOICE) != null) {
            return false;
        }
        boolean wasEcs = MatchEngine.ECS.equals(game.getWorld().get(MATCH_ENGINE));
        game.getWorld().put(MATCH_ENGINE, MatchEngine.ECS);
        game.getWorld().put(MATCH_ENGINE_CHOICE, wasEcs ? ENGINE_PICKED : ENGINE_SWITCHED);
        return !wasEcs;
    }

    /** E06-FLIP: true when the player picked the game's engine at New Career (not the old default switched on load). */
    public static boolean enginePicked(SaveGame game) {
        return game != null && ENGINE_PICKED.equals(game.getWorld().get(MATCH_ENGINE_CHOICE));
    }

    /** TAC-13: writes the anachronism option of a new career (off leaves no mark). */
    public static void recordAnachronism(SaveGame game, boolean on) {
        if (game == null) {
            return;
        }
        if (on) {
            game.getWorld().put(ANACHRONISM, "true");
        } else {
            game.getWorld().remove(ANACHRONISM);
        }
    }

    /** TAC-13: true when the game's tactic era gates are lifted (the anachronism option; a null game: no). */
    public static boolean anachronism(SaveGame game) {
        return game != null && game.getWorld() != null && "true".equals(game.getWorld().get(ANACHRONISM));
    }

    /** NG-WORLD: marks a hand-typed world seed (a drawn or rolled seed is the default and leaves no mark). */
    public static void recordSeed(SaveGame game, boolean typed) {
        if (game == null) {
            return;
        }
        if (typed) {
            game.getWorld().put(SEED_TYPED, "true");
        } else {
            game.getWorld().remove(SEED_TYPED);
        }
    }

    /** SET-PRESET: writes the Realism preset of a new career (null = the default, Historical). */
    public static void recordPreset(SaveGame game, RealismPreset preset) {
        if (game == null) {
            return;
        }
        game.getWorld().put(PRESET, (preset != null ? preset : RealismPreset.DEFAULT).id());
    }

    /** SET-PRESET: the game's Realism preset, or null when the save has none (an older save). */
    public static RealismPreset preset(SaveGame game) {
        String id = game != null ? game.getWorld().get(PRESET) : null;
        return id == null ? null : RealismPreset.parse(id);
    }

    /** W-01: writes the world setting of a new career (Historical, the default, leaves no mark). */
    public static void recordWorldMode(SaveGame game, WorldMode mode) {
        if (game == null) {
            return;
        }
        if (mode != null && mode.nonDefault()) {
            game.getWorld().put(WORLD_MODE, mode.id());
        } else {
            game.getWorld().remove(WORLD_MODE);
        }
    }

    /**
     * LD-02: writes the league-detail preset (null or blank = {@link DetailPresets#TIERS}) and its per-level hand changes
     * (none leaves no overrides key).
     */
    public static void recordLeagueDetail(SaveGame game, String presetId, Map<String, Detail> overrides) {
        recordLeagueDetail(game, presetId, overrides, null);
    }

    /** LD-06: as {@link #recordLeagueDetail(SaveGame, String, Map)}, with the playable dial set by hand per key */
    public static void recordLeagueDetail(SaveGame game, String presetId, Map<String, Detail> overrides,
            Map<String, Boolean> playable) {
        if (game == null) {
            return;
        }
        game.getWorld().put(LEAGUE_DETAIL, presetId == null || presetId.isBlank() ? DetailPresets.TIERS : presetId.trim());
        String encoded = encodeOverrides(overrides, playable);
        if (encoded.isEmpty()) {
            game.getWorld().remove(LEAGUE_DETAIL_OVERRIDES);
        } else {
            game.getWorld().put(LEAGUE_DETAIL_OVERRIDES, encoded);
        }
    }

    /** LD-05: the world key of the career's start country (data id); older saves have none */
    public static final String START_COUNTRY = "startCountry";

    /** LD-05: records the country the career starts in (the league-detail resolver's start country) */
    public static void recordStartCountry(SaveGame game, String countryDataId) {
        if (game == null) {
            return;
        }
        if (countryDataId == null || countryDataId.isBlank()) {
            game.getWorld().remove(START_COUNTRY);
        } else {
            game.getWorld().put(START_COUNTRY, countryDataId);
        }
    }

    /** LD-05: the career's start country (data id), or null for a null game or a save from before LD-05 */
    public static String startCountry(SaveGame game) {
        String id = game != null ? game.getWorld().get(START_COUNTRY) : null;
        return id == null || id.isBlank() ? null : id;
    }

    /** LD-02: the game's league-detail preset id ({@link DetailPresets#TIERS} for a null game or an older save). */
    public static String leagueDetail(SaveGame game) {
        String id = game != null ? game.getWorld().get(LEAGUE_DETAIL) : null;
        return id == null || id.isBlank() ? DetailPresets.TIERS : id;
    }

    /** LD-02: the game's per-level hand changes, sorted by key (empty for a null game or an older save). */
    public static Map<String, Detail> leagueDetailOverrides(SaveGame game) {
        return parseOverrides(game != null ? game.getWorld().get(LEAGUE_DETAIL_OVERRIDES) : null);
    }

    /** LD-06: the game's playable dial set by hand per key (empty for a null game, an older save or none). */
    public static Map<String, Boolean> leagueDetailPlayable(SaveGame game) {
        return parsePlayableOverrides(game != null ? game.getWorld().get(LEAGUE_DETAIL_OVERRIDES) : null);
    }

    /** LD-02: true when a preset and its hand changes differ from the default world (Historical, no changes). */
    public static boolean nonDefaultLeagueDetail(String presetId, Map<String, Detail> overrides) {
        boolean preset = presetId != null && !presetId.isBlank() && !DetailPresets.TIERS.equals(presetId.trim());
        return preset || !encodeOverrides(overrides).isEmpty();
    }

    /** LD-02: the overrides as saved text ({@code a:1=full,b:2=squads}, sorted; a blank key or null detail is dropped). */
    public static String encodeOverrides(Map<String, Detail> overrides) {
        return encodeOverrides(overrides, null);
    }

    /**
     * LD-06: the overrides as saved text with the playable dial of a key after a slash where it is set
     * ({@code england:2=quick/ai,scotland:1=full/play}); a playable entry without a detail is dropped.
     */
    public static String encodeOverrides(Map<String, Detail> overrides, Map<String, Boolean> playable) {
        if (overrides == null || overrides.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Detail> e : new TreeMap<>(overrides).entrySet()) {
            String key = e.getKey() == null ? "" : e.getKey().trim();
            if (key.isEmpty() || e.getValue() == null || key.contains(",") || key.contains("=")) {
                continue;
            }
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(key).append('=').append(e.getValue().id());
            Boolean play = playable != null ? playable.get(e.getKey()) : null;
            if (play != null) {
                out.append(play ? PLAY : AI);
            }
        }
        return out.toString();
    }

    /** LD-02: reads saved overrides text; an unknown word or a malformed pair is skipped. */
    public static Map<String, Detail> parseOverrides(String text) {
        Map<String, Detail> out = new TreeMap<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        for (String pair : text.split(",")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String word = pair.substring(eq + 1);
            int slash = word.indexOf('/');
            Detail detail = Detail.parse(slash >= 0 ? word.substring(0, slash) : word);
            String key = pair.substring(0, eq).trim();
            if (detail != null && !key.isEmpty()) {
                out.put(key, detail);
            }
        }
        return out;
    }

    /** LD-06: the playable dial of saved overrides ({@code key=word/play} true, {@code /ai} false); others absent. */
    public static Map<String, Boolean> parsePlayableOverrides(String text) {
        Map<String, Boolean> out = new TreeMap<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        for (String pair : text.split(",")) {
            int eq = pair.indexOf('=');
            int slash = eq <= 0 ? -1 : pair.indexOf('/', eq);
            if (slash < 0 || Detail.parse(pair.substring(eq + 1, slash)) == null) {
                continue;
            }
            String key = pair.substring(0, eq).trim();
            String dial = pair.substring(slash).trim().toLowerCase(java.util.Locale.ROOT);
            if (!key.isEmpty() && (PLAY.equals(dial) || AI.equals(dial))) {
                out.put(key, PLAY.equals(dial));
            }
        }
        return out;
    }

    /** RG-19: writes the youth dates option (placeholder dates on, the default, leaves no mark). */
    public static void recordYouthDates(SaveGame game, boolean sourcedOnly) {
        if (game == null) {
            return;
        }
        if (sourcedOnly) {
            game.getWorld().put(YOUTH_DATES, "sourced");
        } else {
            game.getWorld().remove(YOUTH_DATES);
        }
    }

    /** RG-19: true when only sourced youth dates count (a null game or an older save: placeholder dates on). */
    public static boolean youthSourcedOnly(SaveGame game) {
        return game != null && game.getWorld() != null && "sourced".equals(game.getWorld().get(YOUTH_DATES));
    }

    /** RG-7: writes the regen options of a new career (on and Some, the defaults, leave no mark). */
    public static void recordRegens(SaveGame game, boolean on, RegenShare share) {
        if (game == null) {
            return;
        }
        if (on) {
            game.getWorld().remove(REGENS);
        } else {
            game.getWorld().put(REGENS, "off");
        }
        if (share != null && share.nonDefault()) {
            game.getWorld().put(REGEN_SHARE, share.id());
        } else {
            game.getWorld().remove(REGEN_SHARE);
        }
    }

    /** RG-11: writes the archives a new career opted into (none, the default, leaves no mark). */
    public static void recordRegenArchives(SaveGame game, java.util.Collection<String> ids) {
        if (game == null) {
            return;
        }
        java.util.TreeSet<String> clean = new java.util.TreeSet<>();
        if (ids != null) {
            for (String id : ids) {
                if (id != null && !id.isBlank() && !id.contains(",")) {
                    clean.add(id.trim());
                }
            }
        }
        if (clean.isEmpty()) {
            game.getWorld().remove(REGEN_ARCHIVES);
        } else {
            game.getWorld().put(REGEN_ARCHIVES, String.join(",", clean));
        }
    }

    /** RG-11: the archive ids the game opted into, sorted (none for a null game or an older save). */
    public static java.util.List<String> regenArchives(SaveGame game) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String v = game == null || game.getWorld() == null ? null : game.getWorld().get(REGEN_ARCHIVES);
        if (v != null) {
            for (String id : v.split(",")) {
                if (!id.isBlank()) {
                    out.add(id.trim());
                }
            }
        }
        return out;
    }

    /** RG-7b: writes the press hype option of a new career (on, the default, leaves no mark). */
    public static void recordHype(SaveGame game, boolean on) {
        if (game == null) {
            return;
        }
        if (on) {
            game.getWorld().remove(HYPE);
        } else {
            game.getWorld().put(HYPE, "off");
        }
    }

    /** RG-7b: true unless the game was made with press hype off (a null game or an older save: on). */
    public static boolean hype(SaveGame game) {
        return game == null || game.getWorld() == null || !"off".equals(game.getWorld().get(HYPE));
    }

    /** RG-7: true unless the game was made with regens off (a null game or an older save: on). */
    public static boolean regens(SaveGame game) {
        return game == null || game.getWorld() == null || !"off".equals(game.getWorld().get(REGENS));
    }

    /** RG-7: the game's regen share (Some for a null game or an older save). */
    public static RegenShare regenShare(SaveGame game) {
        return game == null || game.getWorld() == null ? RegenShare.DEFAULT
                : RegenShare.parse(game.getWorld().get(REGEN_SHARE));
    }

    /** W-01: the game's world setting (Historical for a null game or an older save). */
    public static WorldMode worldMode(SaveGame game) {
        return game == null ? WorldMode.DEFAULT : WorldMode.parse(game.getWorld().get(WORLD_MODE));
    }

    /**
     * W-01 (D63 Q2): WORLD_DIVERGENCE option B ("guided by the record") contradicts Living History, so the New Career
     * screen greys it there.
     */
    public static boolean divergenceGuidedAllowed(WorldMode mode) {
        return mode != WorldMode.LIVING_HISTORY;
    }

    /** True when the game's seed was typed by hand. */
    public static boolean seedTyped(SaveGame game) {
        return game != null && "true".equals(game.getWorld().get(SEED_TYPED));
    }

    /** True when the season is not the default one. */
    public static boolean nonDefaultSeason(Season season) {
        return season != null && season.getStartDate() != null && season.getStartDate().getYear() != DEFAULT_START_YEAR;
    }

    /** True when the engine id is not the default ({@link #ECS_BY_DEFAULT}: the ECS engine since E-06, D53). */
    public static boolean nonDefaultEngine(String engineId) {
        return MatchEngine.ECS.equals(engineId) != ECS_BY_DEFAULT;
    }

    /** E06-PLUMB: the engine id a new world is recorded with: the player's choice, or ECS forced by Settings / flag. */
    public static String engineOf(boolean ecsChosen, String selectedId) {
        return ecsChosen || MatchEngine.ECS.equals(selectedId) ? MatchEngine.ECS : MatchEngine.INSTANT;
    }

    /** The non-default options of a game, by key (what the summary badges and a "why" line may cite). */
    public static Map<String, String> nonDefault(SaveGame game) {
        Map<String, String> out = new TreeMap<>();
        if (game == null) {
            return out;
        }
        String year = game.getWorld().get(START_SEASON);
        if (year != null && !Integer.toString(DEFAULT_START_YEAR).equals(year)) {
            out.put(START_SEASON, year);
        }
        String engine = game.getWorld().get(MATCH_ENGINE);
        if (engine != null && nonDefaultEngine(engine)) {
            out.put(MATCH_ENGINE, MatchEngine.ECS.equals(engine) ? MatchEngine.ECS : MatchEngine.INSTANT);
        }
        String inflation = game.getWorld().get(INFLATION);
        if (inflation != null && Inflation.nonDefault(inflation)) {
            out.put(INFLATION, Inflation.parse(inflation));
        }
        RealismPreset preset = preset(game);
        if (preset != null && preset.nonDefault()) {
            out.put(PRESET, preset.id());
        }
        if (worldMode(game).nonDefault()) {
            out.put(WORLD_MODE, worldMode(game).id());
        }
        String detailPreset = leagueDetail(game);
        if (!DetailPresets.TIERS.equals(detailPreset)) {
            out.put(LEAGUE_DETAIL, detailPreset);
        }
        String overrides = encodeOverrides(leagueDetailOverrides(game), leagueDetailPlayable(game));
        if (!overrides.isEmpty()) {
            out.put(LEAGUE_DETAIL_OVERRIDES, overrides);
        }
        if (!regens(game)) {
            out.put(REGENS, "off");
        }
        if (regenShare(game).nonDefault()) {
            out.put(REGEN_SHARE, regenShare(game).id());
        }
        if (youthSourcedOnly(game)) {
            out.put(YOUTH_DATES, "sourced");
        }
        if (!regenArchives(game).isEmpty()) {
            out.put(REGEN_ARCHIVES, String.join(",", regenArchives(game)));
        }
        if (!hype(game)) {
            out.put(HYPE, "off");
        }
        if (anachronism(game)) {
            out.put(ANACHRONISM, "true");
        }
        if (DifficultyOptions.level(game).nonDefault()) {
            out.put(DifficultyOptions.DIFFICULTY, DifficultyOptions.level(game).id());
        }
        if (seedTyped(game) && game.getSeed() != null) {
            out.put(SEED, Long.toString(game.getSeed()));
        }
        return out;
    }
}
