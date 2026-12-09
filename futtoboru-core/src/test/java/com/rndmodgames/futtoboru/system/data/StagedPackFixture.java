package com.rndmodgames.futtoboru.system.data;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * GD-PACK: the shipped game data plus staged season packs copied from {@code docs/data/staging/seasons} into test
 * resources ({@code gamedata-fixtures/season-pack-staged/<season>/}, never {@code gamedata/core}, D42). The staged
 * seasons name clubs and a competition core doesn't have yet, so the overlay adds a stub club for each missing id
 * and the staged {@code football-league-second} competition. A {@code squads.json} in a season folder is loaded too.
 */
public final class StagedPackFixture {

    private static final String ROOT = "gamedata-fixtures/season-pack-staged/";
    private static final String FILES = "\"seasons/1888-89/squads.json\",";

    private StagedPackFixture() {
    }

    /** The shipped data with the given staged seasons in core (their files exist in the fixture folder). */
    public static GameData load(String... seasons) {
        GameData.Source base = SeasonPackFixture.coreOnly(); // START-89: core only, its staged seasons go in core
        GameData.Source fixture = new GameData.ClasspathSource(ROOT);
        GameData shipped = GameData.load(base);
        List<String> files = new ArrayList<>();
        Set<String> missing = new LinkedHashSet<>();
        for (String s : seasons) {
            for (String f : new String[] { "season.json", "history.json", "squads.json" }) {
                String text = fixture.read(s + "/" + f);
                if (text != null) {
                    files.add("seasons/" + s + "/" + f);
                    collectClubs(new JsonReader().parse(text), shipped, missing);
                }
            }
        }
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                for (String f : files) {
                    if (path.equals("core/" + f)) {
                        return fixture.read(f.substring("seasons/".length()));
                    }
                }
                String text = base.read(path);
                if (text == null) {
                    return null;
                }
                switch (path) {
                case "core/pack.json":
                    return pack(text, seasons, files);
                case "core/clubs.json":
                    return append(text, stubs(missing));
                case "core/competitions.json":
                    // C2-03: core holds the Second Division now; the fixture gives it its staged `level` 2
                    String core = "\"id\": \"football-league-second\",";
                    return text.contains(core) ? text.replace(core, core + " \"level\": 2,")
                            : append(text, fixture.read("competition-second.json").trim().replaceAll("^\\[|\\]$", ""));
                default:
                    return text;
                }
            }

            @Override
            public List<String> listJson(String folder) {
                List<String> list = base.listJson(folder);
                if (list != null && folder.equals("core")) {
                    list = new ArrayList<>(list);
                    list.addAll(files);
                }
                return list;
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private static void collectClubs(JsonValue v, GameData shipped, Set<String> missing) {
        if (v == null) {
            return;
        }
        if (v.isArray() && ("participants".equals(v.name) || "clubs".equals(v.name))) {
            for (JsonValue x = v.child; x != null; x = x.next) {
                if (x.isString() && shipped.get(GameData.CLUB, x.asString()) == null) {
                    missing.add(x.asString());
                }
            }
        }
        for (JsonValue x = v.child; x != null; x = x.next) {
            collectClubs(x, shipped, missing);
        }
    }

    private static String stubs(Set<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append("{\"id\":\"").append(id).append("\",\"name\":\"").append(id)
                    .append("\",\"country\":\"england\",\"sources\":[\"fixture stub\"]}");
        }
        return sb.toString();
    }

    private static String append(String array, String records) {
        if (records.isBlank()) {
            return array;
        }
        int end = array.lastIndexOf(']');
        return array.substring(0, end) + "," + records + array.substring(end);
    }

    private static String pack(String text, String[] seasons, List<String> files) {
        if (!text.contains(FILES)) {
            throw new IllegalStateException("core/pack.json no longer lists " + FILES);
        }
        StringBuilder list = new StringBuilder(FILES);
        for (String f : files) {
            list.append(" \"").append(f).append("\",");
        }
        String out = text.replace(FILES, list.toString());
        int at = out.indexOf("\"seasons\"");
        int close = out.indexOf(']', at);
        StringBuilder add = new StringBuilder();
        for (String s : seasons) {
            add.append(", \"").append(s).append('"');
        }
        return out.substring(0, close) + add + out.substring(close);
    }
}
