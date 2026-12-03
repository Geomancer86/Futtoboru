package com.rndmodgames.futtoboru.match.ecs.view.perf;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

import com.rndmodgames.futtoboru.match.ecs.DrawObserver;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;

/**
 * E-21k: per-pass cost of the viewer frame (docs/design/MATCH_VIEWER_PLAN.md row 29: "off = a few boolean checks").
 * Attach with {@code world.setDrawObserver(profile)}; each draw pass is timed and, when a {@link RenderCounter} is
 * given, its GL draw calls, texture binds and vertices are taken from the counter's difference around the pass.
 * Passes fall into the groups {@link #PITCH}, {@link #CROWD}, {@link #ACTORS} (the ball is drawn by the actor pass),
 * {@link #OVERLAYS} (labels, weather, fog) and {@link #OTHER}; the screen can time its own HUD and stat panels with
 * {@link #begin(String, String)} / {@link #end()}. Off ({@link #setEnabled(boolean) false}, or no observer set) a pass
 * costs one boolean check; the clock is {@code System.nanoTime} unless a test gives one.
 */
public final class FrameProfile implements DrawObserver {

    public static final String PITCH = "pitch";
    public static final String CROWD = "crowd";
    public static final String ACTORS = "actors";
    public static final String OVERLAYS = "overlays";
    /** C-15: the light and particle effects, held to {@code GraphicsQuality.budgetMs()} per level. */
    public static final String EFFECTS = "effects";
    public static final String HUD = "hud";
    public static final String OTHER = "other";
    /** group order of the report */
    public static final List<String> GROUPS = List.of(PITCH, CROWD, ACTORS, OVERLAYS, EFFECTS, HUD, OTHER);

    /** One pass (or HUD section): totals over the profiled frames. */
    public static final class Slot {
        private final String name;
        private final String group;
        private long nanos;
        private long maxNanos;
        private long runs;
        private long drawCalls;
        private long binds;
        private long vertices;

        private Slot(String name, String group) {
            this.name = name;
            this.group = group;
        }

        public String name() {
            return name;
        }

        public String group() {
            return group;
        }

        public long runs() {
            return runs;
        }

        public double totalMs() {
            return nanos / 1e6;
        }

        public double maxMs() {
            return maxNanos / 1e6;
        }

        public long drawCalls() {
            return drawCalls;
        }

        public long textureBinds() {
            return binds;
        }

        public long vertices() {
            return vertices;
        }
    }

    private final LongSupplier clock;
    private RenderCounter counter;
    private boolean enabled = true;
    private final List<Slot> slots = new ArrayList<>();
    private final List<Class<?>> slotClasses = new ArrayList<>();
    private Slot open;
    private long openStart;
    private long openCalls;
    private long openBinds;
    private long openVertices;
    private long frames;

    public FrameProfile() {
        this(System::nanoTime);
    }

    public FrameProfile(LongSupplier clock) {
        this.clock = clock;
    }

    /** The GL numbers source ({@link BatchCounts} headless, {@link GlCounters} on a real GL); null for time only. */
    public void setCounter(RenderCounter counter) {
        this.counter = counter;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean enabled() {
        return enabled;
    }

    /** Marks the end of one frame (the screen or benchmark calls it once per drawn frame). */
    public void frameDone() {
        if (enabled) {
            frames++;
        }
    }

    public long frames() {
        return frames;
    }

    /** Forgets the numbers (after a warm-up), keeps the slots. */
    public void reset() {
        for (Slot s : slots) {
            s.nanos = 0;
            s.maxNanos = 0;
            s.runs = 0;
            s.drawCalls = 0;
            s.binds = 0;
            s.vertices = 0;
        }
        frames = 0;
    }

    public List<Slot> slots() {
        return slots;
    }

    public Slot slot(String name) {
        for (Slot s : slots) {
            if (s.name.equals(name)) {
                return s;
            }
        }
        return null;
    }

    // ---- passes ---------------------------------------------------------------------------------------------------

    @Override
    public void beforePass(DrawPass pass) {
        if (enabled) {
            start(slotOf(pass));
        }
    }

    @Override
    public void afterPass(DrawPass pass) {
        if (enabled) {
            end();
        }
    }

    // ---- free sections (HUD, stat panels) -------------------------------------------------------------------------

    /** Starts timing a named section of the screen (not a draw pass); pair with {@link #end()}. */
    public void begin(String name, String group) {
        if (enabled) {
            start(named(name, group));
        }
    }

    public void end() {
        if (!enabled || open == null) {
            return;
        }
        long dt = clock.getAsLong() - openStart;
        Slot s = open;
        open = null;
        s.nanos += dt;
        s.maxNanos = Math.max(s.maxNanos, dt);
        s.runs++;
        if (counter != null) {
            s.drawCalls += counter.drawCalls() - openCalls;
            s.binds += counter.textureBinds() - openBinds;
            s.vertices += counter.vertices() - openVertices;
        }
    }

    private void start(Slot slot) {
        open = slot;
        if (counter != null) {
            openCalls = counter.drawCalls();
            openBinds = counter.textureBinds();
            openVertices = counter.vertices();
        }
        openStart = clock.getAsLong();
    }

    private Slot slotOf(DrawPass pass) {
        Class<?> type = pass.getClass();
        for (int i = 0; i < slotClasses.size(); i++) {
            if (slotClasses.get(i) == type) {
                return slots.get(i);
            }
        }
        String full = type.getName();
        String name = full.substring(full.lastIndexOf('.') + 1).replace('$', '.');
        Slot s = new Slot(name, groupOf(name));
        slots.add(s);
        slotClasses.add(type);
        return s;
    }

    private Slot named(String name, String group) {
        for (int i = 0; i < slots.size(); i++) {
            if (slotClasses.get(i) == null && slots.get(i).name.equals(name)) {
                return slots.get(i);
            }
        }
        Slot s = new Slot(name, group);
        slots.add(s);
        slotClasses.add(null);
        return s;
    }

    /** The group of a pass by its class name. */
    public static String groupOf(String passName) {
        return switch (passName) {
            case "SkylinePass", "PitchPass", "MarksPass", "ShadowPass", "TouchlinePass.Buildings", "StandsPass" -> PITCH;
            case "CrowdPass", "CrowdPass.Near", "StandsPass.Near" -> CROWD;
            case "TouchlinePass", "StandsPass.Front", "ActorPass" -> ACTORS;
            case "LabelPass", "WeatherPass", "FogPass" -> OVERLAYS;
            case "ParticlePass", "ParticlePass.Emissive" -> EFFECTS;
            default -> OTHER;
        };
    }

    // ---- results --------------------------------------------------------------------------------------------------

    /** Mean ms per frame spent in one group (all its passes). */
    public double groupMsPerFrame(String group) {
        double ms = 0;
        for (Slot s : slots) {
            if (s.group.equals(group)) {
                ms += s.totalMs();
            }
        }
        return frames == 0 ? 0 : ms / frames;
    }

    /** Mean draw calls per frame in one group. */
    public double groupCallsPerFrame(String group) {
        long n = 0;
        for (Slot s : slots) {
            if (s.group.equals(group)) {
                n += s.drawCalls;
            }
        }
        return per(n);
    }

    /** C-15: whether the effects group stayed inside the budget of the quality level. */
    public boolean effectsWithinBudget(com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality quality) {
        return groupMsPerFrame(EFFECTS) <= quality.budgetMs();
    }

    public double totalMsPerFrame() {
        double ms = 0;
        for (Slot s : slots) {
            ms += s.totalMs();
        }
        return frames == 0 ? 0 : ms / frames;
    }

    public double totalCallsPerFrame() {
        long n = 0;
        for (Slot s : slots) {
            n += s.drawCalls;
        }
        return per(n);
    }

    /** Mean draw calls per frame of one slot (pass or section). */
    public double callsPerFrame(Slot s) {
        return per(s.drawCalls);
    }

    /** A text table: per pass mean ms, max ms, draw calls, binds and vertices per frame, then group sums. */
    public String report() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-26s %-9s %8s %8s %8s %8s %10s%n", "pass", "group", "ms/frame", "max ms", "calls",
                "binds", "vertices"));
        for (Slot s : slots) {
            sb.append(String.format("%-26s %-9s %8.4f %8.4f %8.1f %8.1f %10.0f%n", s.name, s.group,
                    frames == 0 ? 0 : s.totalMs() / frames, s.maxMs(), per(s.drawCalls), per(s.binds),
                    per(s.vertices)));
        }
        for (String g : GROUPS) {
            sb.append(String.format("group %-20s %-9s %8.4f %17.1f%n", g, "", groupMsPerFrame(g),
                    groupCallsPerFrame(g)));
        }
        sb.append(String.format("TOTAL over %d frames: %.4f ms/frame, %.1f draw calls/frame%n", frames,
                totalMsPerFrame(), totalCallsPerFrame()));
        return sb.toString();
    }

    private double per(long n) {
        return frames == 0 ? 0 : (double) n / frames;
    }
}
