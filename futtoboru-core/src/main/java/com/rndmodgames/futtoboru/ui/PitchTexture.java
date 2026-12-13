package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/**
 * TB-R1: the full pitch of the tactics board as one texture per skin. {@link #render} paints it into a {@link Pixmap}
 * (stripes, centre circle and spot, both boxes, the D, goals with a net, corner arcs, the run-off), lines anti-aliased
 * by their coverage; a chalk skin breaks its lines with a noise mask from a fixed seed (a hash of the pixel, never a
 * random generator). The texture is made on the render thread only, cached under the skin id and a size bucket, and
 * disposed on a skin change and when the board leaves the stage ({@link #dispose}).
 */
public final class PitchTexture {

    /** the fixed seed of the chalk mask */
    public static final int CHALK_SEED = 1888;
    /** the height of the texture steps up in this many pixels, so a resize rebuilds only past a bucket */
    static final int BUCKET = 64;
    /** no texture bigger than this many pixels */
    static final int MAX_PIXELS = 6_000_000;

    private Texture texture;
    private String key = "";

    /** the pixel size (width, height) of the texture made for a board box of {@code h} pixels high */
    public static int[] bucket(float h) {
        int bh = Math.max(BUCKET, (int) Math.ceil(Math.max(1f, h) / BUCKET) * BUCKET);
        int bw = Math.round(bh * PitchGeometry.BOX_WIDTH / PitchGeometry.BOX_LENGTH);
        while ((long) bw * bh > MAX_PIXELS) {
            bh -= BUCKET;
            bw = Math.round(bh * PitchGeometry.BOX_WIDTH / PitchGeometry.BOX_LENGTH);
        }
        return new int[] { bw, bh };
    }

    /** the texture of a skin for a box {@code boxPixelsHigh} high, built now when the cache holds another */
    public Texture get(TacticBoardSkins.Skin skin, float boxPixelsHigh) {
        int[] size = bucket(boxPixelsHigh);
        String k = skin.id() + "@" + size[0] + "x" + size[1];
        if (texture == null || !k.equals(key)) {
            dispose();
            Pixmap p = render(skin, size[0], size[1]);
            try {
                texture = new Texture(p);
            } finally {
                p.dispose();
            }
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            key = k;
        }
        return texture;
    }

    /** the cache key now ("" when empty) */
    public String key() {
        return texture == null ? "" : key;
    }

    public void dispose() {
        if (texture != null) {
            texture.dispose();
            texture = null;
        }
        key = "";
    }

    /** a deterministic value in 0..1 from a pixel and a seed (an integer hash, not a random generator) */
    static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** smooth value noise: the hash on a grid {@code cell} pixels wide, blended between its corners */
    static float noise(float x, float y, float cell, int seed) {
        float fx = x / cell, fy = y / cell;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy);
        float tx = fx - ix, ty = fy - iy;
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        float a = hash(ix, iy, seed), b = hash(ix + 1, iy, seed), c = hash(ix, iy + 1, seed), d = hash(ix + 1, iy + 1, seed);
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * ty;
    }

    /** the chalk mask of a pixel (0 = a gap in the chalk, 1 = solid) */
    static float chalk(int x, int y) {
        float n = 0.55f * noise(x, y, 6f, CHALK_SEED) + 0.25f * noise(x, y, 2.5f, CHALK_SEED + 1)
                + 0.2f * hash(x, y, CHALK_SEED + 2);
        return Math.max(0f, Math.min(1f, 0.25f + 1.2f * n));
    }

    /** Paints the pitch of a skin into a new {@code w} x {@code h} pixmap (the caller disposes it). */
    public static Pixmap render(TacticBoardSkins.Skin skin, int w, int h) {
        PitchGeometry.Fit f = PitchGeometry.fit(w, h);
        Color ground = skin.ground().color();
        float gs = skin.groundScale();
        ground.set(ground.r * gs, ground.g * gs, ground.b * gs, 1f);
        Color runoff = skin.runoff() != null ? skin.runoff().color() : ground.cpy().mul(0.8f, 0.8f, 0.8f, 1f);
        Color line = skin.line().color();
        Color stripe = skin.stripes() != null ? skin.stripes().color().color() : null;
        float stripeAlpha = skin.stripes() != null ? skin.stripes().alpha() : 0f;
        int stripes = skin.stripes() != null ? skin.stripes().count() : 0;

        float[] cov = new float[w * h];
        float[] net = new float[w * h];
        Painter pen = new Painter(w, h, f);
        float r = Math.max(0.6f, 0.13f * f.scale() * skin.lineWidth());
        pen.markings(cov, net, r);

        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float frame = 0.8f * f.scale();
        for (int y = 0; y < h; y++) {
            float my = (h - 1 - y - f.pitchY()) / f.scale(); // metres up from the own goal line
            for (int x = 0; x < w; x++) {
                float mx = (x - f.pitchX()) / f.scale();
                boolean onPitch = mx >= 0 && mx <= PitchGeometry.WIDTH && my >= 0 && my <= PitchGeometry.LENGTH;
                Color base = runoff;
                if (skin.frame() && x >= f.boxX() + frame && x < f.boxX() + f.boxW() - frame
                        && h - 1 - y >= f.boxY() + frame && h - 1 - y < f.boxY() + f.boxH() - frame) {
                    base = ground;
                }
                float rr = base.r, gg = base.g, bb = base.b;
                if (onPitch) {
                    rr = ground.r;
                    gg = ground.g;
                    bb = ground.b;
                    if (stripe != null && stripes > 0) {
                        int band = Math.min(stripes - 1, (int) (my / PitchGeometry.LENGTH * stripes));
                        if (band % 2 == 1) {
                            rr += (stripe.r - rr) * stripeAlpha;
                            gg += (stripe.g - gg) * stripeAlpha;
                            bb += (stripe.b - bb) * stripeAlpha;
                        }
                    }
                    if (skin.chalk()) { // a soft smudge, lighter at the upper left, as a rubbed slate
                        float dx = (x - w * 0.4f) / w, dy = (y - h * 0.45f) / h;
                        float s = Math.max(0f, 1f - 1.6f * (float) Math.sqrt(dx * dx + dy * dy)) * 0.05f;
                        rr += s;
                        gg += s;
                        bb += s;
                    }
                }
                int i = y * w + x;
                float n = net[i] * skin.netAlpha();
                float c = cov[i] * skin.lineAlpha();
                if (skin.chalk()) {
                    c *= chalk(x, y);
                    n *= chalk(x + 7, y + 3);
                }
                rr += (line.r - rr) * n;
                gg += (line.g - gg) * n;
                bb += (line.b - bb) * n;
                rr += (line.r - rr) * c;
                gg += (line.g - gg) * c;
                bb += (line.b - bb) * c;
                pm.drawPixel(x, y, Color.rgba8888(clamp(rr), clamp(gg), clamp(bb), 1f));
            }
        }
        return pm;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** draws the markings as coverage (0..1) into float planes, in pixel space (y down) from pitch metres (y up) */
    private static final class Painter {
        private final int w, h;
        private final PitchGeometry.Fit f;
        private float[] plane;
        private float rad;

        Painter(int w, int h, PitchGeometry.Fit f) {
            this.w = w;
            this.h = h;
            this.f = f;
        }

        float px(float mx) {
            return f.x(mx);
        }

        float py(float my) {
            return h - 1 - f.y(my);
        }

        void stamp(float cx, float cy, float r) {
            int x0 = Math.max(0, (int) Math.floor(cx - r - 1)), x1 = Math.min(w - 1, (int) Math.ceil(cx + r + 1));
            int y0 = Math.max(0, (int) Math.floor(cy - r - 1)), y1 = Math.min(h - 1, (int) Math.ceil(cy + r + 1));
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    float d = (float) Math.hypot(x - cx, y - cy);
                    float a = Math.max(0f, Math.min(1f, r + 0.5f - d));
                    int i = y * w + x;
                    if (a > plane[i]) {
                        plane[i] = a;
                    }
                }
            }
        }

        /** a line between two points of the pitch, in metres */
        void line(float ax, float ay, float bx, float by) {
            float x0 = px(ax), y0 = py(ay), x1 = px(bx), y1 = py(by);
            int n = Math.max(1, (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 2));
            for (int k = 0; k <= n; k++) {
                float t = (float) k / n;
                stamp(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, rad);
            }
        }

        /** an arc about a centre (metres); degrees counted from the +x axis, anticlockwise on the pitch */
        void arc(float cx, float cy, float radius, float fromDeg, float toDeg) {
            int n = Math.max(8, (int) Math.ceil(Math.abs(toDeg - fromDeg) / 360f * 2 * Math.PI * radius * f.scale() * 2));
            for (int k = 0; k <= n; k++) {
                double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * k / n);
                stamp(px(cx + radius * (float) Math.cos(a)), py(cy + radius * (float) Math.sin(a)), rad);
            }
        }

        void rect(float x0, float y0, float x1, float y1) {
            line(x0, y0, x1, y0);
            line(x1, y0, x1, y1);
            line(x1, y1, x0, y1);
            line(x0, y1, x0, y0);
        }

        void dot(float cx, float cy, float radiusM) {
            stamp(px(cx), py(cy), Math.max(rad, radiusM * f.scale()));
        }

        void markings(float[] lines, float[] netPlane, float r) {
            rad = r;
            plane = lines;
            float wd = PitchGeometry.WIDTH, len = PitchGeometry.LENGTH, mid = wd / 2f;
            rect(0, 0, wd, len);
            line(0, len / 2f, wd, len / 2f);
            arc(mid, len / 2f, PitchGeometry.CIRCLE, 0, 360);
            dot(mid, len / 2f, PitchGeometry.CENTRE_SPOT);
            float aw = PitchGeometry.AREA_WIDTH / 2f, sw = PitchGeometry.SIX_WIDTH / 2f, gw = PitchGeometry.GOAL_WIDTH / 2f;
            float cut = (float) Math.toDegrees(Math.acos((PitchGeometry.AREA_DEPTH - PitchGeometry.SPOT) / PitchGeometry.CIRCLE));
            for (int end = 0; end < 2; end++) {
                float sgn = end == 0 ? 1f : -1f;
                float base = end == 0 ? 0f : len;
                rect(mid - aw, base, mid + aw, base + sgn * PitchGeometry.AREA_DEPTH);
                rect(mid - sw, base, mid + sw, base + sgn * PitchGeometry.SIX_DEPTH);
                dot(mid, base + sgn * PitchGeometry.SPOT, PitchGeometry.PEN_SPOT);
                float c = 90f * sgn; // the D bulges away from the goal
                arc(mid, base + sgn * PitchGeometry.SPOT, PitchGeometry.CIRCLE, c - cut, c + cut);
                // the goal: three lines behind the goal line, and its net as a diamond mesh
                float d = -sgn * PitchGeometry.GOAL_DEPTH;
                line(mid - gw, base, mid - gw, base + d);
                line(mid - gw, base + d, mid + gw, base + d);
                line(mid + gw, base + d, mid + gw, base);
            }
            // corners: a quarter circle of one metre at each, inside the pitch
            arc(0, 0, PitchGeometry.CORNER, 0, 90);
            arc(wd, 0, PitchGeometry.CORNER, 90, 180);
            arc(wd, len, PitchGeometry.CORNER, 180, 270);
            arc(0, len, PitchGeometry.CORNER, 270, 360);
            plane = netPlane;
            rad = Math.max(0.5f, r * 0.45f);
            float step = 0.4f;
            for (int end = 0; end < 2; end++) {
                float sgn = end == 0 ? -1f : 1f;
                float base = end == 0 ? 0f : len;
                float depth = PitchGeometry.GOAL_DEPTH;
                for (float t = 0; t <= depth + 0.001f; t += step) {
                    line(mid - gw, base + sgn * t, mid + gw, base + sgn * t);
                }
                for (float t = 0; t <= 2 * gw + 0.001f; t += step) {
                    line(mid - gw + t, base, mid - gw + t, base + sgn * depth);
                }
            }
        }
    }
}
