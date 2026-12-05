package com.rndmodgames.futtoboru.engine.officials;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.system.Log;

/**
 * REF-01: the placeholder pool of officials (D30), {@code officials/officials.json} on the classpath (outside the
 * frozen {@code gamedata/core} pack): referees with a town, and umpires a club takes when its committee has no man to
 * spare. Read once; immutable. A missing or broken file leaves one stand-in of each so a match always has officials.
 */
public final class OfficialsPool {

    /** classpath resource of the pool */
    static final String PATH = "officials/officials.json";

    private static volatile OfficialsPool standard;

    private final List<Official> referees;
    private final List<Official> umpires;

    private OfficialsPool(List<Official> referees, List<Official> umpires) {
        this.referees = List.copyOf(referees);
        this.umpires = List.copyOf(umpires);
    }

    /** a pool of these men (tests); an empty list gets a stand-in */
    public static OfficialsPool of(List<Official> referees, List<Official> umpires) {
        return new OfficialsPool(referees.isEmpty() ? List.of(standIn(true)) : referees,
                umpires.isEmpty() ? List.of(standIn(false)) : umpires);
    }

    /** @return the game's pool, read on first use */
    public static OfficialsPool standard() {
        OfficialsPool p = standard;
        if (p == null) {
            synchronized (OfficialsPool.class) {
                p = standard;
                if (p == null) {
                    p = load();
                    standard = p;
                }
            }
        }
        return p;
    }

    /** W-10b: this pool without the referees {@code banned} (ids); never empty (all banned: the pool as it is) */
    public OfficialsPool withoutReferees(java.util.Set<String> banned) {
        if (banned == null || banned.isEmpty()) {
            return this;
        }
        List<Official> kept = new ArrayList<>();
        for (Official o : referees) {
            if (!banned.contains(o.id())) {
                kept.add(o);
            }
        }
        return kept.isEmpty() ? this : new OfficialsPool(kept, umpires);
    }

    public List<Official> referees() {
        return referees;
    }

    public List<Official> umpires() {
        return umpires;
    }

    /** parses the pool's JSON text */
    static OfficialsPool parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        return of(read(root.get("referees"), true), read(root.get("umpires"), false));
    }

    private static List<Official> read(JsonValue list, boolean referee) {
        List<Official> out = new ArrayList<>();
        for (JsonValue v = list != null ? list.child : null; v != null; v = v.next) {
            String id = v.getString("id", null);
            String name = v.getString("name", null);
            if (id == null || name == null) {
                continue;
            }
            out.add(new Official(id, name, referee ? v.getString("town", null) : null, clamp(v.getInt("strictness", 50)),
                    clamp(v.getInt("eye", 50)), null, false));
        }
        return out;
    }

    private static OfficialsPool load() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : OfficialsPool.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(PATH)) {
            if (in == null) {
                Log.warn(Log.DATA_LOADING, "OfficialsPool", "No " + PATH + ": stand-in officials");
                return of(List.of(), List.of());
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | SerializationException e) {
            Log.warn(Log.DATA_LOADING, "OfficialsPool", "Bad " + PATH + " (" + e.getMessage() + "): stand-in officials");
            return of(List.of(), List.of());
        }
    }

    private static Official standIn(boolean referee) {
        return new Official(referee ? "ref-stand-in" : "ump-stand-in", referee ? "J. Smith" : "W. Brown",
                referee ? "Manchester" : null, 50, 50, null, false);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
