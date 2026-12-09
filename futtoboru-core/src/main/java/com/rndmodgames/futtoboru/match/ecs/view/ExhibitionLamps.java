package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;

/**
 * FUT-03 C-05 / C-07: the lamps of an exhibition night, pure and headless. The kind of lamp (arc tower, Wells light,
 * bulb on a pole) names a {@link Spec} in {@code gfx/exhibition_lamps.json}; {@link #set} stands the plan's lamps on
 * the ground; {@link #level} is how bright lamp {@code i} burns at a match time under the plan's failure (a closed form
 * of the match clock, so a replay scrubbed to any minute shows the same lamps); {@link #moth} is where a lamp moth is
 * at a view time. Nothing here touches GL, a seed or the match: the viewer reads the plan, never decides it (D17).
 * Every number in the data file is {@code placeholder} (D30).
 */
public final class ExhibitionLamps {

    public static final String PATH = "gfx/exhibition_lamps.json";
    /** The most lamps one night holds (the light list is capped at {@link ViewLights#MAX} anyway). */
    public static final int MAX = ViewLights.MAX;
    /** A FLICKER failure wavers for this long from its minute, fading out, then the lamps steady. placeholder */
    public static final double FLICKER_SECONDS = 240;
    /** A PARTIAL or TOTAL failure takes this long to go dark. placeholder */
    public static final double FADE_SECONDS = 20;

    /**
     * How one kind of lamp stands and burns. {@code reach} is the bright pool the viewer draws; {@code sightReach}
     * (ENG-SIGHT-b) how far from the lamp a man can still make out another in its light, longer than the pool: the
     * engine's unlit patches ({@code MatchSight}) are the ground no lamp's sight reach covers.
     */
    public record Spec(String id, boolean corners, double height, double reach, double shadowReach, double inset,
            double intensity, double flicker, int rgb, double sightReach) {
    }

    private static Map<String, Spec> specs;
    private static Spec fallback;

    private double[] x = new double[MAX];
    private double[] y = new double[MAX];
    private int size;
    private Spec spec;

    /** The spec of a kind id; the {@code default} one for an id the file does not list. */
    public static synchronized Spec spec(String kindId) {
        if (specs == null) {
            load();
        }
        Spec s = kindId == null ? null : specs.get(kindId);
        return s == null ? fallback : s;
    }

    private static void load() {
        try (InputStream in = ExhibitionLamps.class.getClassLoader().getResourceAsStream(PATH)) {
            if (in == null) {
                throw new IllegalStateException(PATH + " is missing from the classpath");
            }
            JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Map<String, Spec> m = new HashMap<>();
            for (JsonValue k = root.get("kinds").child; k != null; k = k.next) {
                m.put(k.name, read(k.name, k));
            }
            fallback = read("default", root.get("default"));
            specs = m;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + PATH, e);
        }
    }

    private static Spec read(String id, JsonValue v) {
        String layout = v.getString("layout");
        if (!layout.equals("corners") && !layout.equals("touchlines")) {
            throw new IllegalArgumentException(PATH + ": " + id + " has unknown layout " + layout);
        }
        Spec s = new Spec(id, layout.equals("corners"), v.getDouble("height"), v.getDouble("reach"),
                v.getDouble("shadowReach"), v.getDouble("inset"), v.getDouble("intensity"), v.getDouble("flicker"),
                Integer.parseInt(v.getString("rgb"), 16), v.getDouble("sightReach", v.getDouble("reach")));
        if (s.height() <= 0 || s.reach() <= 0 || s.shadowReach() <= 0 || s.intensity() <= 0 || s.sightReach() <= 0) {
            throw new IllegalArgumentException(PATH + ": " + id + " has a bad height, reach or intensity");
        }
        return s;
    }

    /**
     * Stands the lamps of {@code plan} on a pitch: {@code lampCount} of them (at most {@link #MAX}), four on the
     * corners for a tower layout, else spread along both touchlines.
     */
    public void set(ExhibitionPlan plan, double halfLength, double halfWidth) {
        spec = spec(plan.getKindId());
        size = Math.max(0, Math.min(MAX, plan.getLampCount()));
        if (spec.corners()) {
            size = Math.min(size, 4);
            double ex = halfLength * 0.85;
            double ey = halfWidth + spec.inset();
            for (int k = 0; k < size; k++) {
                x[k] = (k & 1) == 0 ? -ex : ex;
                y[k] = (k & 2) == 0 ? -ey : ey;
            }
        } else {
            double ey = halfWidth + spec.inset();
            int perSide = (size + 1) / 2;
            for (int k = 0; k < size; k++) {
                int slot = k / 2;
                x[k] = perSide == 1 ? 0 : -halfLength + 2 * halfLength * slot / (perSide - 1);
                y[k] = k % 2 == 0 ? -ey : ey;
            }
        }
    }

    public int size() {
        return size;
    }

    public double x(int i) {
        return x[i];
    }

    public double y(int i) {
        return y[i];
    }

    public Spec spec() {
        return spec;
    }

    /**
     * How bright lamp {@code lamp} burns, 0..1, at {@code matchSeconds} of match time under the plan's failure: 1
     * before the failure minute and for a plan with none; a FLICKER stutters for {@link #FLICKER_SECONDS} and steadies;
     * a PARTIAL darkens the lamps of its bitmask over {@link #FADE_SECONDS}; a TOTAL darkens them all.
     */
    public static double level(ExhibitionPlan plan, int lamp, double matchSeconds) {
        double dt = matchSeconds - plan.getFailureMinute() * 60.0;
        switch (plan.getFailure()) {
            case FLICKER: {
                if (dt < 0 || dt >= FLICKER_SECONDS) {
                    return 1;
                }
                double u = unit(hash((long) Math.floor(matchSeconds * 6), lamp));
                double dip = u < 0.5 ? 0 : (u - 0.5) * 2; // half the slots hold, the rest dip by up to 80%
                return 1 - 0.8 * dip * (1 - dt / FLICKER_SECONDS);
            }
            case PARTIAL:
                if (dt < 0 || (plan.getFailureLamps() >> (lamp % 31) & 1) == 0) {
                    return 1;
                }
                return 1 - sat(dt / FADE_SECONDS);
            case TOTAL:
                return dt < 0 ? 1 : 1 - sat(dt / FADE_SECONDS);
            default:
                return 1;
        }
    }

    /**
     * Where moth {@code moth} of lamp {@code lamp} is at view time {@code t}: out = x, y, z (metres) and the flap
     * brightness 0..1. A pure function of its arguments: anchor, an orbit with a breathing radius and the wobble sines,
     * each moth with its own phase, speed and direction from a hash.
     */
    public static void moth(VfxCatalog.Moths m, int lamp, int moth, double lx, double ly, double lz, double t,
            double[] out) {
        double h1 = unit(hash(lamp * 31L + moth, 11));
        double h2 = unit(hash(lamp * 31L + moth, 23));
        double h3 = unit(hash(lamp * 31L + moth, 37));
        double dir = h2 < 0.5 ? 1 : -1;
        double a = dir * m.orbitRate() * (0.8 + 0.4 * h3) * t + h1 * 2 * Math.PI;
        double r = m.orbitRadius() * (0.65 + 0.35 * Math.sin(0.7 * t + h2 * 6.283));
        double w = 2 * Math.PI * m.wobbleHz();
        double amp = m.wobble() / w;
        out[0] = lx + r * Math.cos(a) + amp * Math.sin(w * t + h3 * 6.283);
        out[1] = ly + r * Math.sin(a) * 0.8 + amp * Math.cos(w * 0.8 * t + h1 * 6.283);
        out[2] = lz + 0.35 * Math.sin(1.3 * a + h2 * 6.283) + amp * Math.sin(w * 1.1 * t + h2 * 6.283);
        out[3] = 0.55 + 0.45 * Math.sin(2 * Math.PI * m.flapHz() * t + h1 * 6.283);
    }

    private static long hash(long a, long b) {
        long z = a * 0x9E3779B97F4A7C15L + b * 0xBF58476D1CE4E5B9L + 0x632BE59BD9B4E019L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double sat(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }
}
