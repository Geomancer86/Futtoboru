package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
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
 *
 * <p>TAC65-07 (D76): an entry may carry a dated {@code from} (ISO day); a club may then have several entries, and the
 * one in force on a day ({@link #of(String, LocalDateTime)}) is the latest whose {@code from} is on or before it (an
 * entry without {@code from} holds from the beginning). The 1888 entries carry no date, so 1888 reads as before.
 */
public final class ClubIdentities {

    public static final String RESOURCE = "gamedata/core/tactics/identities.json";
    public static final String SOURCED = "sourced", DERIVED = "derived";

    /** One club's entry: for a derived one, shape and steps are empty and the eleven decide. */
    public record Identity(String clubId, String basis, String name, TeamShape shape, Map<String, String> settings,
            String sourceTag, String sourceRef, LocalDate from) {
        public Identity {
            settings = Collections.unmodifiableMap(new TreeMap<>(settings));
        }

        /** An undated entry (in force from the beginning). */
        public Identity(String clubId, String basis, String name, TeamShape shape, Map<String, String> settings,
                String sourceTag, String sourceRef) {
            this(clubId, basis, name, shape, settings, sourceTag, sourceRef, null);
        }

        public boolean sourced() {
            return SOURCED.equals(basis);
        }
    }

    /** Each club's entries, oldest first (an undated entry first). */
    private final Map<String, List<Identity>> byClub;
    private final Map<String, Identity> first;

    private ClubIdentities(Map<String, List<Identity>> byClub) {
        Map<String, List<Identity>> lists = new LinkedHashMap<>();
        Map<String, Identity> firsts = new LinkedHashMap<>();
        for (Map.Entry<String, List<Identity>> e : byClub.entrySet()) {
            List<Identity> list = new ArrayList<>(e.getValue());
            list.sort(Comparator.comparing(Identity::from, Comparator.nullsFirst(Comparator.naturalOrder())));
            lists.put(e.getKey(), Collections.unmodifiableList(list));
            firsts.put(e.getKey(), list.get(0));
        }
        this.byClub = Collections.unmodifiableMap(lists);
        this.first = Collections.unmodifiableMap(firsts);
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

    /** @return the club's first entry (the one in force from its earliest date: 1888's), or null (derived) */
    public Identity of(String clubDataId) {
        return clubDataId == null ? null : first.get(clubDataId);
    }

    /**
     * TAC65-07: the club's entry in force on {@code day}: the latest whose {@code from} is on or before it (an undated
     * one holds from the beginning); null when none is (derived). {@code day} null: {@link #of(String)}.
     */
    public Identity of(String clubDataId, LocalDateTime day) {
        if (day == null) {
            return of(clubDataId);
        }
        List<Identity> list = clubDataId == null ? null : byClub.get(clubDataId);
        Identity out = null;
        for (Identity i : list == null ? List.<Identity>of() : list) {
            if (i.from() == null || !i.from().isAfter(day.toLocalDate())) {
                out = i;
            }
        }
        return out;
    }

    /** TAC65-07: every entry of the club, oldest first (empty when the file does not list it). */
    public List<Identity> history(String clubDataId) {
        List<Identity> list = clubDataId == null ? null : byClub.get(clubDataId);
        return list == null ? List.of() : list;
    }

    /** @return each club's first entry, by club id in file order */
    public Map<String, Identity> all() {
        return first;
    }

    /** Identities from the text of an {@code identities.json}. */
    public static ClubIdentities parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/identities.json: version must be 1");
        }
        Map<String, List<Identity>> out = new LinkedHashMap<>();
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
            String from = c.getString("from", null);
            out.computeIfAbsent(club, k -> new ArrayList<>()).add(new Identity(club, basis, c.getString("name", null),
                    shape != null ? TeamShape.valueOf(shape) : null, settings,
                    src != null ? src.getString("tag", null) : null, src != null ? src.getString("ref", null) : null,
                    from != null ? LocalDate.parse(from) : null));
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
