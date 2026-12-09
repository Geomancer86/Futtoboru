package com.rndmodgames.futtoboru.engine.foreign;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-16 (COMPETITIONS_V2 section 3, D73): how deep the world simulates a league in a season, from dated data.
 * <ul>
 * <li>{@link #FULL}: squads, every match on the engine or the instant result (England, Scotland, Argentina in T1);</li>
 * <li>{@link #QUICK}: squads and instant results only (T2);</li>
 * <li>{@link #DIGEST}: no saved matches; a pure function of seed, league and year read from the league's one source
 * (its manifest {@code resource}, a CSV of results and tables), real seasons then generated ({@link ForeignLeagues}).</li>
 * </ul>
 * A league declares it as dated blocks, {@code "depth": [{"from": "1893", "depth": "digest"}, ...]}, on its
 * competition record ({@code competitions.json}) or its entry in {@code foreign/leagues.json}; the competition record
 * wins. With no block covering the season, a manifest league is a digest, a regional division (ARG67-04) quick and
 * any other league full. Only a digest
 * season is shown by {@link ForeignLeagues}; a league the game holds itself is played, whatever its depth says.
 */
public enum LeagueDepth {

    FULL("full"),
    QUICK("quick"),
    DIGEST("digest");

    /** One dated block: {@code from}..{@code until} (start years, inclusive). */
    public record Block(int from, int until, LeagueDepth depth) {

        public boolean covers(int season) {
            return from <= season && season <= until;
        }
    }

    private final String id;

    LeagueDepth(String id) {
        this.id = id;
    }

    /** @return the data word ({@code full}, {@code quick}, {@code digest}) */
    public String id() {
        return id;
    }

    /** @return the depth of a data word, any case; null when unknown */
    public static LeagueDepth parse(String word) {
        if (word == null) {
            return null;
        }
        String key = word.trim().toLowerCase(Locale.ROOT);
        for (LeagueDepth d : values()) {
            if (d.id.equals(key)) {
                return d;
            }
        }
        return null;
    }

    /** @return the start year of a season key ({@code 1893}, {@code 1965-66}), or null when unreadable */
    static Integer seasonYear(String key) {
        if (key == null || key.length() < 4) {
            return null;
        }
        try {
            return Integer.parseInt(key.substring(0, 4));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** @return the blocks of a {@code depth} array (an unreadable block is logged and skipped); empty when absent */
    public static List<Block> blocks(JsonValue array, String where) {
        if (array == null || !array.isArray()) {
            return List.of();
        }
        List<Block> out = new ArrayList<>();
        for (JsonValue b = array.child; b != null; b = b.next) {
            Integer from = seasonYear(b.getString("from", null));
            String untilKey = b.getString("until", null);
            Integer until = untilKey == null ? Integer.valueOf(Integer.MAX_VALUE) : seasonYear(untilKey);
            LeagueDepth depth = parse(b.getString("depth", null));
            if (from == null || until == null || depth == null) {
                Log.error(Log.DATA_LOADING, "LeagueDepth", "an unreadable depth block in " + where);
                continue;
            }
            out.add(new Block(from, until, depth));
        }
        return Collections.unmodifiableList(out);
    }

    /** @return the depth the blocks give the season starting in {@code season} (the latest covering {@code from}), or null */
    public static LeagueDepth at(List<Block> blocks, int season) {
        Block found = null;
        for (Block b : blocks) {
            if (b.covers(season) && (found == null || b.from() >= found.from())) {
                found = b;
            }
        }
        return found == null ? null : found.depth();
    }

    /**
     * @return the depth of {@code league} in the season starting in {@code season}: its competition record's blocks,
     *         else its manifest entry's (the manifest in force, {@link ForeignLeagues#useManifest}), else digest for
     *         a manifest league and full for any other
     */
    public static LeagueDepth of(String league, int season) {
        LeagueDepth d = at(competitionBlocks(league), season);
        if (d != null) {
            return d;
        }
        if (!ForeignLeagues.leagues().contains(league)) {
            // ARG67-04 (Q-ARG67-2 A): a regional division with no block of its own plays its AI matches on the
            // instant result (squads and fixtures, no event log)
            return com.rndmodgames.futtoboru.engine.season.RegionalLeagues.isRegionalDivision(league) ? QUICK : FULL;
        }
        d = at(ForeignLeagues.entry(league).depth(), season);
        return d != null ? d : DIGEST;
    }

    /** @return the depth blocks of the league's competition record in the loaded data (none when nothing is loaded) */
    private static List<Block> competitionBlocks(String league) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        DataRecord c = data != null ? data.get(GameData.COMPETITION, league) : null;
        return c == null ? List.of() : blocks(c.raw("depth"), "competition " + league);
    }
}
