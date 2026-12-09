package com.rndmodgames.futtoboru.engine.regen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-11 (D75, REGENS.md §3 source C, P4): <b>archives</b>, lists of regen profiles from another save, an older
 * Futtoboru database or a modder's set. An archive is a file {@code archive.json} in a folder of the player's mod folder
 * ({@code <game folder>/mods/data/<archive id>/archive.json}): a folder of its own (no {@code pack.json} needed) or
 * beside a data pack's files. Schema in {@code docs/DATA_MODEL.md} "Regen archives".
 *
 * <p>An archive is opt-in per career (REGENS Q3): the New Game World step lists the installed archives and the chosen
 * ids are kept in the world options ({@link WorldOptions#REGEN_ARCHIVES}). At career start their profiles join the pool
 * as source {@code C} ({@link #addTo}), with ids {@code C:<archive>:<profile>}, and from then on they are saved with the
 * pool and drawn by every door alike (the player's club and the AI clubs, D31) under the same rules as the record
 * (country, era window, cooldown). Nothing here draws a number: a loaded archive is the same on every machine.
 *
 * <p>A file that is not a JSON object, or has no {@code profiles}, gives an archive with no profiles and a reason; a bad
 * profile is skipped with a reason and the others load (like a broken record of a pack).
 */
public final class RegenArchives {

    /** the archive file name in a mod folder */
    public static final String FILE = GameData.ARCHIVE_FILE;
    /** the schema version this loader reads */
    public static final int FORMAT = 1;
    /** the bounds a profile is checked against */
    static final int ERA_MIN = 1850;
    static final int ERA_MAX = 2100;
    static final double SHAPE_LIMIT = 20.0;
    static final int MIN_SHAPE = 3;

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_.-]*");
    private static final Set<String> ATTRIBUTES = new HashSet<>(Arrays.asList(RegenProfiles.SHAPE_ATTRIBUTES));

    /** One loaded archive: its id (the folder name), title, source line, valid profiles and the reasons for any skip. */
    public record Archive(String id, String title, String source, List<RegenProfile> profiles, List<String> problems) {
    }

    private RegenArchives() {
    }

    // ---------------------------------------------------------------------------------------------- loading

    /** @return the archives of the game's mod folder ({@link GameData#getModsFolder()}), none when it has none */
    public static List<Archive> installed() {
        return load(GameData.getModsFolder());
    }

    /**
     * @return the archives of {@code mods}: every sub-folder with an {@code archive.json}, in folder-name order (stable on
     *         every machine); a folder whose name is not an id is skipped with a warning
     */
    public static List<Archive> load(File mods) {
        List<Archive> out = new ArrayList<>();
        if (mods == null || !mods.isDirectory()) {
            return out;
        }
        File[] dirs = mods.listFiles(File::isDirectory);
        if (dirs == null) {
            return out;
        }
        Arrays.sort(dirs, (a, b) -> a.getName().compareTo(b.getName()));
        for (File dir : dirs) {
            File file = new File(dir, FILE);
            if (!file.isFile()) {
                continue;
            }
            String id = dir.getName();
            if (!ID.matcher(id).matches()) {
                Log.warn(Log.DATA_LOADING, "regen archive " + id + "/" + FILE + " skipped: the folder name is not an id");
                continue;
            }
            String text;
            try {
                text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            } catch (IOException e) {
                Log.warn(Log.DATA_LOADING, "regen archive " + id + " unreadable: " + e.getMessage());
                continue;
            }
            Archive a = parse(id, text);
            for (String why : a.problems()) {
                Log.warn(Log.DATA_LOADING, "regen archive " + id + ": " + why);
            }
            out.add(a);
        }
        return out;
    }

    /** @return the archive {@code id} read from the text of its {@code archive.json} */
    public static Archive parse(String id, String text) {
        List<String> problems = new ArrayList<>();
        List<RegenProfile> profiles = new ArrayList<>();
        if (text != null && text.startsWith("﻿")) {
            text = text.substring(1);
        }
        JsonValue root;
        try {
            root = text == null ? null : new JsonReader().parse(text);
        } catch (SerializationException e) {
            root = null;
        }
        if (root == null || !root.isObject()) {
            problems.add(FILE + " is not a JSON object");
            return new Archive(id, id, null, profiles, problems);
        }
        int format = root.getInt("format", FORMAT);
        if (format > FORMAT) {
            problems.add("format " + format + " is newer than this game reads (" + FORMAT + ")");
            return new Archive(id, id, null, profiles, problems);
        }
        String title = text(root, "title");
        String source = text(root, "source");
        JsonValue list = root.get("profiles");
        if (list == null || !list.isArray()) {
            problems.add("no `profiles` array");
            return new Archive(id, title != null ? title : id, source, profiles, problems);
        }
        Set<String> seen = new HashSet<>();
        int n = 0;
        for (JsonValue p = list.child; p != null; p = p.next, n++) {
            String[] why = new String[1];
            RegenProfile r = profile(id, p, why);
            if (r == null) {
                problems.add("profile #" + n + ": " + why[0]);
            } else if (!seen.add(r.getId())) {
                problems.add("profile #" + n + ": id `" + r.getId() + "` repeated");
            } else {
                profiles.add(r);
            }
        }
        return new Archive(id, title != null ? title : id, source, Collections.unmodifiableList(profiles),
                Collections.unmodifiableList(problems));
    }

    /** One profile of archive {@code archive}, or null with the reason in {@code why[0]}. */
    static RegenProfile profile(String archive, JsonValue p, String[] why) {
        if (p == null || !p.isObject()) {
            why[0] = "not an object";
            return null;
        }
        String pid = text(p, "id");
        if (pid == null || !ID.matcher(pid).matches()) {
            why[0] = "`id` missing or not a lower-case id";
            return null;
        }
        String label = text(p, "label");
        if (label == null) {
            return fail(why, pid, "`label` missing");
        }
        Integer era = integer(p, "era");
        if (era == null || era < ERA_MIN || era > ERA_MAX) {
            return fail(why, pid, "`era` missing or outside " + ERA_MIN + "-" + ERA_MAX);
        }
        String country = text(p, "country");
        if (country == null) {
            return fail(why, pid, "`country` missing");
        }
        Double peakR = number(p, "peakR");
        if (peakR == null || peakR < 0 || peakR > 1) {
            return fail(why, pid, "`peakR` missing or outside 0-1");
        }
        JsonValue shapeJson = p.get("shape");
        if (shapeJson == null || !shapeJson.isObject()) {
            return fail(why, pid, "`shape` missing");
        }
        TreeMap<String, Double> shape = new TreeMap<>();
        for (JsonValue s = shapeJson.child; s != null; s = s.next) {
            if (!ATTRIBUTES.contains(s.name())) {
                return fail(why, pid, "unknown attribute `" + s.name() + "` in `shape`");
            }
            if (!s.isNumber() || Math.abs(s.asDouble()) > SHAPE_LIMIT) {
                return fail(why, pid, "`shape." + s.name() + "` is not a number within +-" + (int) SHAPE_LIMIT);
            }
            shape.put(s.name(), Math.round(s.asDouble() * 10) / 10.0);
        }
        if (shape.size() < MIN_SHAPE) {
            return fail(why, pid, "`shape` needs at least " + MIN_SHAPE + " attributes");
        }
        String position = null;
        String pos = text(p, "position");
        if (pos != null) {
            position = position(pos);
            if (position == null) {
                return fail(why, pid, "unknown `position` `" + pos + "`");
            }
        }
        Integer peakAge = integer(p, "peakAge");
        if (p.has("peakAge") && (peakAge == null || peakAge < 15 || peakAge > 45)) {
            return fail(why, pid, "`peakAge` outside 15-45");
        }
        String arc = text(p, "arc");
        if (arc != null && !arc.equals(RegenProfiles.ARC_EARLY) && !arc.equals(RegenProfiles.ARC_PRIME)
                && !arc.equals(RegenProfiles.ARC_LATE)) {
            return fail(why, pid, "`arc` must be early, prime or late");
        }
        Double temperament = number(p, "temperament");
        Double constitution = number(p, "constitution");
        Integer fame = integer(p, "fame");
        if ((temperament != null && (temperament < 0 || temperament > 100))
                || (constitution != null && (constitution < 0 || constitution > 100))
                || (fame != null && (fame < 0 || fame > 100))) {
            return fail(why, pid, "`temperament`, `constitution` and `fame` are 0-100");
        }
        RegenProfile r = new RegenProfile();
        r.setId(RegenProfile.ARCHIVE + ":" + archive + ":" + pid);
        r.setSource(RegenProfile.ARCHIVE);
        r.setLabel(label);
        r.setEra(era);
        r.setCountry(country);
        r.setBirthArea(text(p, "birthArea"));
        r.setPosition(position);
        List<String> roles = new ArrayList<>();
        JsonValue rolesJson = p.get("roles");
        if (rolesJson != null && rolesJson.isArray()) {
            for (JsonValue x = rolesJson.child; x != null; x = x.next) {
                if (x.isString() && !x.asString().isBlank()) {
                    roles.add(x.asString().trim());
                }
            }
        }
        r.setRoles(roles);
        r.setShape(shape);
        r.setPeakR(Math.round(peakR * 1000) / 1000.0);
        r.setPeakAge(peakAge);
        r.setArc(arc != null ? arc : RegenProfiles.arcOf(peakAge));
        r.setTemperament(temperament);
        r.setConstitution(constitution);
        r.setFame(fame);
        r.setPersonDataId(text(p, "dataId")); // the same man as a sourced one shares his cooldown and "still playing"
        return r;
    }

    // ---------------------------------------------------------------------------------------------- careers

    /** @return the installed archives whose ids the game chose (world options), in folder order */
    public static List<Archive> chosen(SaveGame g, List<Archive> installed) {
        List<Archive> out = new ArrayList<>();
        Set<String> ids = new HashSet<>(WorldOptions.regenArchives(g));
        for (Archive a : installed) {
            if (ids.contains(a.id())) {
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Adds the profiles of {@code archives} to the game's pool as source C (copies, so the game's cooldowns never touch
     * the loaded archive); a profile already in the pool is left as it is (a load stays idempotent). Nothing is added to a
     * game with no pool or with regens off.
     *
     * @return how many profiles were added
     */
    public static int addTo(SaveGame g, List<Archive> archives) {
        if (g == null || g.getRegenProfiles() == null || archives == null || !WorldOptions.regens(g)) {
            return 0;
        }
        Set<String> have = new HashSet<>();
        for (RegenProfile r : g.getRegenProfiles()) {
            have.add(r.getId());
        }
        int added = 0;
        for (Archive a : archives) {
            for (RegenProfile r : a.profiles()) {
                if (have.add(r.getId())) {
                    g.getRegenProfiles().add(copy(r));
                    added++;
                }
            }
        }
        return added;
    }

    /** @return how many source C profiles the game's pool holds */
    public static int inPool(SaveGame g) {
        int n = 0;
        if (g != null && g.getRegenProfiles() != null) {
            for (RegenProfile r : g.getRegenProfiles()) {
                n += RegenProfile.ARCHIVE.equals(r.getSource()) ? 1 : 0;
            }
        }
        return n;
    }

    static RegenProfile copy(RegenProfile r) {
        RegenProfile c = new RegenProfile();
        c.setId(r.getId());
        c.setSource(r.getSource());
        c.setLabel(r.getLabel());
        c.setEra(r.getEra());
        c.setCountry(r.getCountry());
        c.setBirthArea(r.getBirthArea());
        c.setPosition(r.getPosition());
        c.setRoles(new ArrayList<>(r.getRoles()));
        c.setShape(new TreeMap<>(r.getShape()));
        c.setPeakR(r.getPeakR());
        c.setPeakAge(r.getPeakAge());
        c.setArc(r.getArc());
        c.setTemperament(r.getTemperament());
        c.setConstitution(r.getConstitution());
        c.setFame(r.getFame());
        c.setPersonDataId(r.getPersonDataId());
        c.setPersonId(r.getPersonId());
        c.setRetiredSeason(r.getRetiredSeason());
        c.setLastRegenSeason(r.getLastRegenSeason());
        return c;
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static RegenProfile fail(String[] why, String pid, String reason) {
        why[0] = "`" + pid + "`: " + reason;
        return null;
    }

    /** a position by enum name or data id ("FULL_BACK", "full-back"), or null */
    static String position(String value) {
        String v = value.trim();
        for (Position p : Position.values()) {
            if (p.name().equals(v.toUpperCase(Locale.ROOT).replace('-', '_')) || p.getDataId().equals(v)) {
                return p.name();
            }
        }
        return null;
    }

    private static String text(JsonValue v, String name) {
        JsonValue x = v.get(name);
        return x != null && x.isString() && !x.asString().isBlank() ? x.asString().trim() : null;
    }

    private static Integer integer(JsonValue v, String name) {
        JsonValue x = v.get(name);
        return x != null && x.isNumber() && x.asDouble() == Math.rint(x.asDouble()) ? (int) x.asLong() : null;
    }

    private static Double number(JsonValue v, String name) {
        JsonValue x = v.get(name);
        return x != null && x.isNumber() ? x.asDouble() : null;
    }
}
