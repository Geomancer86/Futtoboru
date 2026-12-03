// Shape of DarkBlade's VfxCatalog + vfx.json (events to emitter specs, unknown id is an error), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * VFX-01 (E-21d, docs/design/MATCH_VIEWER_PLAN.md modules 8/9, rule 3): which particles a view event throws up on
 * which ground, read from {@link #PATH}. Visuals are data: an event id the viewer does not know, a ground other than
 * dry/wet/frozen, or an emitter nobody declared fails the load (and so a test). View only; never a seed of the match.
 */
public final class VfxCatalog {

    public static final String PATH = "gfx/match_vfx.json";
    public static final int SCHEMA_VERSION = 1;

    /** The view events the feed knows (names follow {@code MatchEventType} where one exists). */
    public enum Event {
        BOUNCE, HEADER, BREATH, WOODWORK,
        /** VIEW-SURFACE: the ball landed in a puddle ({@link MarksPass#ballLanded}). */
        PUDDLE
    }

    /** The ground an effect lands on. */
    public enum Ground {
        DRY, WET, FROZEN;

        /** Wetness from which a firm (DRY) pitch already throws mud. placeholder (D30) */
        public static final double MUD_WETNESS = 0.25;

        /** Frozen ground gives frost, a wet or heavy pitch mud, anything else dust. */
        public static Ground of(Surface surface, double wetness) {
            if (surface == Surface.FROZEN) {
                return FROZEN;
            }
            if (surface == Surface.WET || surface == Surface.MUDDY || wetness >= MUD_WETNESS) {
                return WET;
            }
            return DRY;
        }
    }

    /** One kind of particle burst. Ranges are {min, max}; the spawn draws between them. */
    public static final class Emitter {
        public final String id;
        public final int index;
        public final int count;
        public final float speedMin, speedMax, upMin, upMax, lifeMin, lifeMax, sizeMin, sizeMax;
        public final float gravity, drag, grow, alpha;
        public final int rgb;
        /** Ambient effects (breath) never take the {@code reserve} slots kept for ball effects. */
        public final boolean ambient;

        Emitter(String id, int index, JsonValue v) {
            this.id = id;
            this.index = index;
            this.count = v.getInt("count");
            float[] speed = range(id, v, "speed");
            float[] up = range(id, v, "up");
            float[] life = range(id, v, "life");
            float[] size = range(id, v, "size");
            speedMin = speed[0];
            speedMax = speed[1];
            upMin = up[0];
            upMax = up[1];
            lifeMin = life[0];
            lifeMax = life[1];
            sizeMin = size[0];
            sizeMax = size[1];
            gravity = v.getFloat("gravity");
            drag = v.getFloat("drag");
            grow = v.getFloat("grow");
            alpha = v.getFloat("alpha");
            rgb = Integer.parseInt(v.getString("rgb"), 16);
            String owner = v.getString("owner");
            if (!owner.equals("ambient") && !owner.equals("gameplay")) {
                throw new IllegalArgumentException(PATH + ": emitter " + id + " owner " + owner);
            }
            ambient = owner.equals("ambient");
            if (count < 1 || lifeMin <= 0 || lifeMax < lifeMin || sizeMin <= 0 || alpha <= 0 || alpha > 1) {
                throw new IllegalArgumentException(PATH + ": emitter " + id + " has a bad count, life, size or alpha");
            }
        }

        private static float[] range(String id, JsonValue v, String name) {
            JsonValue r = v.get(name);
            if (r == null || !r.isArray() || r.size != 2) {
                throw new IllegalArgumentException(PATH + ": emitter " + id + "." + name + " must be [min, max]");
            }
            float[] f = r.asFloatArray();
            if (f[1] < f[0]) {
                throw new IllegalArgumentException(PATH + ": emitter " + id + "." + name + " max < min");
            }
            return f;
        }
    }

    private static final Set<String> TOP_LEVEL = Set.of("schemaVersion", "note", "emitters", "events");

    private final List<Emitter> emitters;
    private final Map<Event, EnumMap<Ground, Emitter>> events;

    private VfxCatalog(List<Emitter> emitters, Map<Event, EnumMap<Ground, Emitter>> events) {
        this.emitters = emitters;
        this.events = events;
    }

    /** The shipped catalogue ({@link #PATH} on the classpath). */
    public static VfxCatalog load() {
        try (InputStream in = VfxCatalog.class.getClassLoader().getResourceAsStream(PATH)) {
            if (in == null) {
                throw new IllegalStateException(PATH + " is missing from the classpath");
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + PATH, e);
        }
    }

    public static VfxCatalog parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(PATH + ": not a JSON object");
        }
        for (JsonValue f = root.child; f != null; f = f.next) {
            if (!TOP_LEVEL.contains(f.name)) {
                throw new IllegalArgumentException(PATH + ": unknown field " + f.name);
            }
        }
        if (root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + SCHEMA_VERSION);
        }
        Map<String, Emitter> byId = new LinkedHashMap<>();
        JsonValue em = root.get("emitters");
        for (JsonValue e = em == null ? null : em.child; e != null; e = e.next) {
            if (byId.put(e.name, new Emitter(e.name, byId.size(), e)) != null) {
                throw new IllegalArgumentException(PATH + ": emitter " + e.name + " twice");
            }
        }
        Map<Event, EnumMap<Ground, Emitter>> events = new EnumMap<>(Event.class);
        JsonValue ev = root.get("events");
        for (JsonValue e = ev == null ? null : ev.child; e != null; e = e.next) {
            Event event;
            try {
                event = Event.valueOf(e.name);
            } catch (IllegalArgumentException unknown) {
                throw new IllegalArgumentException(PATH + ": unknown event id " + e.name);
            }
            EnumMap<Ground, Emitter> byGround = new EnumMap<>(Ground.class);
            for (JsonValue g = e.child; g != null; g = g.next) {
                Ground ground;
                try {
                    ground = Ground.valueOf(g.name.toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException unknown) {
                    throw new IllegalArgumentException(PATH + ": event " + e.name + " has unknown ground " + g.name);
                }
                Emitter target = byId.get(g.asString());
                if (target == null) {
                    throw new IllegalArgumentException(PATH + ": event " + e.name + " names unknown emitter "
                            + g.asString());
                }
                byGround.put(ground, target);
            }
            if (byGround.size() != Ground.values().length) {
                throw new IllegalArgumentException(PATH + ": event " + e.name + " needs dry, wet and frozen");
            }
            events.put(event, byGround);
        }
        if (events.size() != Event.values().length) {
            throw new IllegalArgumentException(PATH + ": every event needs an entry " + List.of(Event.values()));
        }
        return new VfxCatalog(Collections.unmodifiableList(new ArrayList<>(byId.values())), events);
    }

    /** The emitter of {@code event} on {@code ground}. */
    public Emitter emitter(Event event, Ground ground) {
        return events.get(event).get(ground);
    }

    public List<Emitter> emitters() {
        return emitters;
    }

    public Emitter emitter(int index) {
        return emitters.get(index);
    }
}
