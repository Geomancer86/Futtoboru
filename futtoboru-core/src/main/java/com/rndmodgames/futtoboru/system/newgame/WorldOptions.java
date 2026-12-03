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
    /** the match engine id the career began with ({@code instant} or {@code ecs}) */
    public static final String MATCH_ENGINE = "matchEngine";

    /** the money and inflation mode ({@link Inflation}: off, reduced or historical) */
    public static final String INFLATION = "inflation";

    /** NG-WORLD (DIV-02): "true" when the world seed was typed by hand (the seed itself is {@link SaveGame#getSeed()}) */
    public static final String SEED_TYPED = "seedTyped";

    /** the key {@link #nonDefault} gives a typed seed under (its value is the seed) */
    public static final String SEED = "seed";

    /** SET-PRESET: the Realism preset id the world was made with ({@link RealismPreset}; absent in older saves) */
    public static final String PRESET = "preset";

    /**
     * E06-PLUMB: the producer's switch (E-06): whether a new career plays on the ECS engine unless the player says
     * otherwise. False until the producer flips it; the instant result then stays the default and the fallback.
     */
    public static final boolean ECS_BY_DEFAULT = false;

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
        game.getWorld().put(INFLATION, Inflation.selectedId());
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

    /** True when the game's seed was typed by hand. */
    public static boolean seedTyped(SaveGame game) {
        return game != null && "true".equals(game.getWorld().get(SEED_TYPED));
    }

    /** True when the season is not the default one. */
    public static boolean nonDefaultSeason(Season season) {
        return season != null && season.getStartDate() != null && season.getStartDate().getYear() != DEFAULT_START_YEAR;
    }

    /** True when the engine id is not the default ({@link #ECS_BY_DEFAULT}: the instant result until E-06). */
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
        if (seedTyped(game) && game.getSeed() != null) {
            out.put(SEED, Long.toString(game.getSeed()));
        }
        return out;
    }
}
