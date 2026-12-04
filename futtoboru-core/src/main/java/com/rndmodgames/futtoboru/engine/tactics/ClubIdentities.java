package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * TAC-11 (Tactics Core 5.6, producer C11): each club's starting way of playing, {@code gamedata/core/tactics/identities.json}.
 * A <b>sourced</b> entry names a shape and catalogue steps with its evidence; a <b>derived</b> one (no evidence found)
 * leaves the choice to the club's eleven ({@code engine.team.AiTactics}). A club the file does not list is derived too.
 * {@code tools/data/validate.py} checks the same file ({@code check_tactics_identities}). Immutable.
 */
public final class ClubIdentities {

    public static final String RESOURCE = "gamedata/core/tactics/identities.json";
    public static final String SOURCED = "sourced", DERIVED = "derived";

    /** One club's entry: for a derived one, shape and steps are empty and the eleven decide. */
    public record Identity(String clubId, String basis, String name, TeamShape shape, Map<String, String> settings,
            String sourceTag, String sourceRef) {
        public Identity {
            settings = Collections.unmodifiableMap(new TreeMap<>(settings));
        }

        public boolean sourced() {
            return SOURCED.equals(basis);
        }
    }

    private final Map<String, Identity> byClub;

    private ClubIdentities(Map<String, Identity> byClub) {
        this.byClub = Collections.unmodifiableMap(byClub);
    }

    /** No identities at all (every club derived). */
    public static ClubIdentities none() {
        return new ClubIdentities(new LinkedHashMap<>());
    }

    private static final class Default {
        static final ClubIdentities IDENTITIES = load();

        private static ClubIdentities load() {
            String json = readResource(RESOURCE);
            return json == null ? none() : parse(json);
        }
    }

    /** The core pack's identities (read once; an empty set when the file is missing). */
    public static ClubIdentities loadDefault() {
        return Default.IDENTITIES;
    }

    /** @return the entry of the club with this data id, or null (derived) */
    public Identity of(String clubDataId) {
        return clubDataId == null ? null : byClub.get(clubDataId);
    }

    /** @return every entry, by club id in file order */
    public Map<String, Identity> all() {
        return byClub;
    }

    /** Identities from the text of an {@code identities.json}. */
    public static ClubIdentities parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/identities.json: version must be 1");
        }
        Map<String, Identity> out = new LinkedHashMap<>();
        JsonValue clubs = root.get("clubs");
        for (JsonValue c = clubs == null ? null : clubs.child; c != null; c = c.next) {
            String club = c.getString("club", null);
            if (club == null) {
                continue;
            }
            String basis = c.getString("basis", DERIVED);
            Map<String, String> settings = new TreeMap<>();
            JsonValue s = c.get("settings");
            for (JsonValue x = s == null ? null : s.child; x != null; x = x.next) {
                settings.put(x.name, x.asString());
            }
            String shape = c.getString("shape", null);
            JsonValue src = c.get("source");
            out.put(club, new Identity(club, basis, c.getString("name", null),
                    shape != null ? TeamShape.valueOf(shape) : null, settings,
                    src != null ? src.getString("tag", null) : null, src != null ? src.getString("ref", null) : null));
        }
        return new ClubIdentities(out);
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = ClubIdentities.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
