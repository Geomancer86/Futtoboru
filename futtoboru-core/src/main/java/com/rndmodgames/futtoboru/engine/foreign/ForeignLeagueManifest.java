package com.rndmodgames.futtoboru.engine.foreign;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/**
 * W65-05 (D73): the manifest of AI background leagues, {@code foreign/leagues.json} (WORLD_1965 §5.3). One entry per
 * league: its id, country, CSV resource, calendar, first year and detail level (a LEAGUE_DETAIL word; today every
 * entry runs at Scores). Argentina is the only entry so far.
 */
public final class ForeignLeagueManifest {

    /** The manifest the game reads. */
    public static final String RESOURCE = "foreign/leagues.json";

    private static List<Entry> main;

    private ForeignLeagueManifest() {
    }

    /**
     * One league of the manifest.
     *
     * @param id        the competition's data id
     * @param country   the country's data id
     * @param resource  the classpath resource of its seasons (no leading slash)
     * @param calendar  AM (autumn-spring), SJ or CY (calendar year)
     * @param firstYear the first season it runs in the background
     * @param detail    the LEAGUE_DETAIL level, read by {@link Detail#parse} (Scores when absent or unknown)
     * @param textKey   the language key of its name
     */
    public record Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
            String textKey) {
    }

    /** @return the game's manifest, read once */
    public static synchronized List<Entry> entries() {
        if (main == null) {
            main = load(RESOURCE);
        }
        return main;
    }

    /** @return the entry of a league id in the game's manifest, or null */
    public static Entry entry(String id) {
        return find(entries(), id);
    }

    /** @return the entry of {@code id} in {@code list}, or null */
    public static Entry find(List<Entry> list, String id) {
        for (Entry e : list) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }

    /** @return the entries of a manifest resource (empty, logged, when it is missing or unreadable) */
    public static List<Entry> load(String resource) {
        List<Entry> out = new ArrayList<>();
        try (InputStream in = ForeignLeagueManifest.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "no " + resource);
                return List.of();
            }
            JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (JsonValue r = root.child; r != null; r = r.next) {
                String country = r.getString("country");
                String word = r.getString("detail", null);
                Detail detail = word == null ? Detail.SCORES : Detail.parse(word);
                if (detail == null) {
                    Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "unknown detail '" + word + "' in " + resource);
                    detail = Detail.SCORES;
                }
                out.add(new Entry(r.getString("id"), country, r.getString("resource"), r.getString("calendar", "CY"),
                        r.getInt("firstYear"), detail, r.getString("textKey", "foreign_" + country + "_name")));
            }
        } catch (IOException | RuntimeException e) {
            Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "cannot read " + resource + ": " + e);
            return List.of();
        }
        return Collections.unmodifiableList(out);
    }
}
