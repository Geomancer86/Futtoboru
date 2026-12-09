package com.rndmodgames.futtoboru.system.data;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LOAD-02: the shipped game data plus a fake later season pack in core (test resources
 * {@code gamedata-fixtures/season-pack-1889-90/}, never {@code gamedata/core}): a {@code 1889-90} season with its
 * own calendar (League opens on or after 7 Sep), a League edition whose members are not the 1888-89 ones (Stoke out,
 * Sunderland Albion in), a shorter cup entry and second squads of two clubs already in the 1888-89 world. The season
 * and its editions get numbers in {@code ids.json} as {@code assign_ids.py} would give them (PACK-89 does that), so
 * nothing else of the data moves. {@code pack.json} lists the season but keeps {@code startSeasons: ["1888-89"]}.
 */
public final class SeasonPackFixture {

    public static final String SEASON = "1889-90";
    public static final String LEAGUE_EDITION = "football-league-1889-90";
    public static final String CUP_EDITION = "fa-cup-1889-90";
    private static final String FIXTURE = "gamedata-fixtures/season-pack-1889-90/";
    private static final String FILES = "\"seasons/1888-89/squads.json\",";

    private SeasonPackFixture() {
    }

    /**
     * START-89: the shipped classpath data with {@code core} as the only pack (the shipped start-season packs such as
     * {@code season-1889-90} left out), so a fixture can put its own later season into core.
     */
    public static GameData.Source coreOnly() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("index.txt")) {
                    return "core\n";
                }
                return path.startsWith("core/") ? base.read(path) : null;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                List<String> folders = base.listFolders();
                return folders == null ? null : folders.contains("core") ? List.of("core") : List.of();
            }
        };
    }

    /** The shipped data with the fake 1889-90 season pack in core (core only, no shipped start-season pack). */
    public static GameData load() {
        GameData.Source base = coreOnly();
        GameData.Source fixture = new GameData.ClasspathSource(FIXTURE);
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("core/seasons/" + SEASON + "/season.json")) {
                    return fixture.read("season.json");
                }
                if (path.equals("core/seasons/" + SEASON + "/squads.json")) {
                    return fixture.read("squads.json");
                }
                String text = base.read(path);
                if (text != null && path.equals("core/pack.json")) {
                    return pack(text);
                }
                if (text != null && path.equals("core/ids.json")) {
                    return ids(text);
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                List<String> files = base.listJson(folder);
                if (files != null && folder.equals("core")) {
                    files = new ArrayList<>(files);
                    files.add("seasons/" + SEASON + "/season.json");
                    files.add("seasons/" + SEASON + "/squads.json");
                }
                return files;
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private static String pack(String text) {
        if (!text.contains(FILES)) {
            throw new IllegalStateException("core/pack.json no longer lists " + FILES);
        }
        String out = text.replace(FILES, FILES + " \"seasons/" + SEASON + "/season.json\", \"seasons/" + SEASON
                + "/squads.json\",");
        Matcher seasons = Pattern.compile("\"seasons\"\\s*:\\s*\\[\\s*\"1888-89\"").matcher(out);
        if (!seasons.find()) {
            throw new IllegalStateException("core/pack.json seasons list not found");
        }
        return out.substring(0, seasons.end()) + ", \"" + SEASON + "\"" + out.substring(seasons.end());
    }

    /** The season and its two editions take the registry's next three numbers, as assign_ids.py would. */
    private static String ids(String text) {
        Matcher next = Pattern.compile("\"next\"\\s*:\\s*(\\d+)").matcher(text);
        if (!next.find()) {
            throw new IllegalStateException("core/ids.json has no next");
        }
        long n = Long.parseLong(next.group(1));
        String out = text.substring(0, next.start()) + "\"next\": " + (n + 3) + text.substring(next.end());
        out = insertAfter(out, "\"season\"\\s*:\\s*\\{", "\"" + SEASON + "\": " + n + ",");
        return insertAfter(out, "\"edition\"\\s*:\\s*\\{", "\"" + LEAGUE_EDITION + "\": " + (n + 1) + ", \""
                + CUP_EDITION + "\": " + (n + 2) + ",");
    }

    private static String insertAfter(String text, String regex, String insert) {
        Matcher m = Pattern.compile(regex).matcher(text);
        if (!m.find()) {
            throw new IllegalStateException("core/ids.json: " + regex + " not found");
        }
        return text.substring(0, m.end()) + insert + text.substring(m.end());
    }
}
