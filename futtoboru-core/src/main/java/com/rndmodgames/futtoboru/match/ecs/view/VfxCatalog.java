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
    /** Schema 2 adds the optional look, blend, ramp, spin, trail and light fields; schema 1 files still load. */
    public static final int SCHEMA_VERSION = 2;
    public static final int MIN_SCHEMA_VERSION = 1;

    /** The view events the feed knows (names follow {@code MatchEventType} where one exists). */
    public enum Event {
        BOUNCE, HEADER, BREATH, WOODWORK,
        /** VIEW-SURFACE: the ball landed in a puddle ({@link MarksPass#ballLanded}). */
        PUDDLE,
        /** C-10: a hard brake or slide on the turf (MarksPass brake detector). */
        SLIDE,
        /** C-10: a shoulder charge (the contact records). */
        CHARGE,
        /** C-10: a shot struck (the action records). */
        SHOT,
        /** C-10: a stride into standing water (MarksPass puddles). */
        STEP_WET,
        /** C-10: the keeper goes to ground for the ball (the action records). */
        SAVE_DIVE,
        /** C-08/E-03: a puff of pipe smoke over a full bank ({@link AtmosphereEmitters}); optional in a catalogue. */
        HAZE,
        /** C-08/E-03: the glow of a cigarette in the crowd; optional. */
        EMBER,
        /** C-08/E-03: a match struck in the dusk; optional. */
        FLARE,
        /** E-06: a firework rocket climbing (rising, trailing); optional. */
        FIREWORK_ROCKET,
        /** E-06: a burst of gold, red or blue stars; optional. */
        FIREWORK_BURST_GOLD, FIREWORK_BURST_RED, FIREWORK_BURST_BLUE,
        /** E-06: sparks falling from a burst; optional. */
        FIREWORK_SPARKS,
        /** VIEW-PRESSMEN: the cloud of a magnesium flash powder, and the glint of a bulb flash; optional. */
        PRESS_MAGNESIUM, PRESS_BULB,

        /** VIEW-SQUIBS: the crack of a supporters' squib in the away end; optional. */
        SQUIB_CRACK,
        /** VIEW-SQUIBS: the puff of smoke it leaves; optional. */
        SQUIB_SMOKE;

        /** The atmosphere events may be missing from a catalogue (nothing is drawn for them). */
        boolean optional() {
            return this == HAZE || this == EMBER || this == FLARE || name().startsWith("FIREWORK")
                    || name().startsWith("PRESS") || name().startsWith("SQUIB");
        }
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

    /** C-06: the textured looks of a particle, all generated into the runtime atlas ({@link ViewArt#look}). */
    public enum Look {
        /** The flat white square every schema-1 emitter has. */
        SQUARE, DOT, FLAKE, SCRAP, SPARK;

        static Look of(String emitter, String name) {
            for (Look l : values()) {
                if (l.name().equalsIgnoreCase(name)) {
                    return l;
                }
            }
            throw new IllegalArgumentException(PATH + ": emitter " + emitter + " has unknown look " + name);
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
        // ---- schema 2 (C-06; field names follow DarkBlade's EmitterSpec, the integrator does not come along) ----
        public final Look look;
        /** Blended as light adds up (a flame, a spark) instead of laid over the picture. */
        public final boolean additive;
        /** Drawn after the dusk grade, so the grade never dims it (the emissive pass). */
        public final boolean emissive;
        /** Colour at birth and at death, 0xRRGGBB; both equal {@link #rgb} when not declared. */
        public final int rgb0, rgb1;
        /** True when {@code alpha0/alpha1} were declared: alpha then runs linearly between them, no legacy fade. */
        public final boolean alphaRamp;
        public final float alpha0, alpha1;
        /** True when {@code size0/size1} were declared: multipliers of the drawn size at birth and at death. */
        public final boolean sizeRamp;
        public final float size0, size1;
        /** Spin in radians per second (each particle turns either way from its own phase); 0 = upright. */
        public final float spin;
        /** Ghost trail: {@code ghosts} copies drawn {@code ghostDt} seconds apart behind the particle. */
        public final int ghosts;
        public final float ghostDt;
        /** Light the particle gives (reserved: read by the lamp pass of C-04); 0 = none. */
        public final float light;

        Emitter(String id, int index, JsonValue v, int schema) {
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
            if (schema < 2) {
                for (String f : SCHEMA_2_FIELDS) {
                    if (v.has(f)) {
                        throw new IllegalArgumentException(PATH + ": emitter " + id + "." + f + " needs schemaVersion 2");
                    }
                }
            }
            look = v.has("look") ? Look.of(id, v.getString("look")) : Look.SQUARE;
            additive = v.getBoolean("additive", false);
            emissive = v.getBoolean("emissive", false);
            rgb0 = v.has("rgb0") ? Integer.parseInt(v.getString("rgb0"), 16) : rgb;
            rgb1 = v.has("rgb1") ? Integer.parseInt(v.getString("rgb1"), 16) : rgb;
            alphaRamp = v.has("alpha0") || v.has("alpha1");
            alpha0 = v.getFloat("alpha0", alpha);
            alpha1 = v.getFloat("alpha1", 0f);
            sizeRamp = v.has("size0") || v.has("size1");
            size0 = v.getFloat("size0", 1f);
            size1 = v.getFloat("size1", 1f);
            spin = v.getFloat("spin", 0f);
            ghosts = v.getInt("ghosts", 0);
            ghostDt = v.getFloat("ghostDt", 0.04f);
            light = v.getFloat("light", 0f);
            if (alpha0 < 0 || alpha0 > 1 || alpha1 < 0 || alpha1 > 1 || size0 < 0 || size1 < 0 || ghosts < 0
                    || ghosts > MAX_GHOSTS || ghostDt <= 0 || light < 0) {
                throw new IllegalArgumentException(PATH + ": emitter " + id + " has a bad ramp, ghost or light value");
            }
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

    /** Ghosts per particle at most: every ghost is one more quad. */
    public static final int MAX_GHOSTS = 4;

    private static final Set<String> SCHEMA_2_FIELDS = Set.of("look", "additive", "emissive", "rgb0", "rgb1", "alpha0",
            "alpha1", "size0", "size1", "spin", "ghosts", "ghostDt", "light");

    private static final Set<String> TOP_LEVEL = Set.of("schemaVersion", "note", "moths", "emitters", "events");

    /**
     * C-07: the lamp moths, schema 2 (null when the file declares none). Per lamp: {@code perLamp} moths that orbit at
     * {@code orbitRadius} m and {@code orbitRate} rad/s, wobble by {@code wobble} m/s at {@code wobbleHz}, blink at
     * {@code flapHz}; {@code size} in m; {@code minLamp} the lamp level below which they leave; {@code max} the most
     * drawn at once.
     */
    public record Moths(int perLamp, double flapHz, double orbitRadius, double orbitRate, double wobble,
            double wobbleHz, double size, float alpha, int rgb, double minLamp, int max) {
    }

    private final List<Emitter> emitters;
    private final Map<Event, EnumMap<Ground, Emitter>> events;
    private final Moths moths;

    private VfxCatalog(List<Emitter> emitters, Map<Event, EnumMap<Ground, Emitter>> events, Moths moths) {
        this.emitters = emitters;
        this.events = events;
        this.moths = moths;
    }

    /** The lamp moths (C-07), or null when the catalogue has none. */
    public Moths moths() {
        return moths;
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
        int schema = root.getInt("schemaVersion", -1);
        if (schema < MIN_SCHEMA_VERSION || schema > SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + MIN_SCHEMA_VERSION + " or "
                    + SCHEMA_VERSION);
        }
        Moths moths = null;
        JsonValue mv = root.get("moths");
        if (mv != null) {
            if (schema < 2) {
                throw new IllegalArgumentException(PATH + ": moths needs schemaVersion 2");
            }
            moths = new Moths(mv.getInt("perLamp"), mv.getDouble("flapHz"), mv.getDouble("orbitRadius"),
                    mv.getDouble("orbitRate"), mv.getDouble("wobble"), mv.getDouble("wobbleHz"), mv.getDouble("size"),
                    mv.getFloat("alpha"), Integer.parseInt(mv.getString("rgb"), 16), mv.getDouble("minLamp"),
                    mv.getInt("max"));
            if (moths.perLamp() < 0 || moths.size() <= 0 || moths.max() < 0 || moths.alpha() < 0
                    || moths.alpha() > 1) {
                throw new IllegalArgumentException(PATH + ": bad moths block");
            }
        }
        Map<String, Emitter> byId = new LinkedHashMap<>();
        JsonValue em = root.get("emitters");
        for (JsonValue e = em == null ? null : em.child; e != null; e = e.next) {
            if (byId.put(e.name, new Emitter(e.name, byId.size(), e, schema)) != null) {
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
        for (Event e : Event.values()) {
            if (!events.containsKey(e) && !e.optional()) {
                throw new IllegalArgumentException(PATH + ": every event needs an entry " + List.of(Event.values()));
            }
        }
        return new VfxCatalog(Collections.unmodifiableList(new ArrayList<>(byId.values())), events, moths);
    }

    /** The emitter of {@code event} on {@code ground}; null only for an optional atmosphere event the file leaves out. */
    public Emitter emitter(Event event, Ground ground) {
        EnumMap<Ground, Emitter> m = events.get(event);
        return m == null ? null : m.get(ground);
    }

    public List<Emitter> emitters() {
        return emitters;
    }

    public Emitter emitter(int index) {
        return emitters.get(index);
    }
}
