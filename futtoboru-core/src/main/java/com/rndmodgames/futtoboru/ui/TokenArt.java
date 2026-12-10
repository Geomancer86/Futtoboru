package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * TB-R2: the white, anti-aliased shapes every token is drawn from, each made once ({@link #ensure}, on the render
 * thread), tinted when drawn and freed with {@link #dispose}: the disc, its rim ring, the top highlight, the soft
 * shadow, the radial glow, the dashed drop ring and the rounded plate (a nine-patch). The pixel makers are static and
 * pure, so tests read them without a GL context.
 */
public final class TokenArt {

    static final int DISC = 128, GLOW = 64, PLATE_W = 32, PLATE_H = 24, PLATE_R = 10;
    /** the rim ring's stroke as a share of the disc's radius */
    static final float RIM = 0.11f;
    static final int DASHES = 14;

    private Texture disc, ring, highlight, shadow, glow, dash, plate;
    private NinePatch plateNine;

    /** makes every texture not made yet; call on the render thread */
    public void ensure() {
        if (disc != null) {
            return;
        }
        disc = texture(discPixmap(DISC));
        ring = texture(ringPixmap(DISC, RIM));
        highlight = texture(highlightPixmap(DISC));
        shadow = texture(shadowPixmap(GLOW));
        glow = texture(glowPixmap(GLOW));
        dash = texture(dashPixmap(DISC, RIM * 0.8f, DASHES));
        plate = texture(platePixmap(PLATE_W, PLATE_H, PLATE_R));
        plateNine = new NinePatch(new TextureRegion(plate), PLATE_R + 1, PLATE_R + 1, PLATE_R + 1, PLATE_R + 1);
    }

    public boolean made() {
        return disc != null;
    }

    public Texture discTex() {
        ensure();
        return disc;
    }

    public Texture ringTex() {
        ensure();
        return ring;
    }

    public Texture highlightTex() {
        ensure();
        return highlight;
    }

    public Texture shadowTex() {
        ensure();
        return shadow;
    }

    public Texture glowTex() {
        ensure();
        return glow;
    }

    public Texture dashTex() {
        ensure();
        return dash;
    }

    public NinePatch plate() {
        ensure();
        return plateNine;
    }

    public void dispose() {
        for (Texture t : new Texture[] { disc, ring, highlight, shadow, glow, dash, plate }) {
            if (t != null) {
                t.dispose();
            }
        }
        disc = ring = highlight = shadow = glow = dash = plate = null;
        plateNine = null;
    }

    private static Texture texture(Pixmap p) {
        try {
            Texture t = new Texture(p);
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            return t;
        } finally {
            p.dispose();
        }
    }

    // ---------------------------------------------------------------------------------------------- pixel makers

    /** the coverage (0..1) of a pixel whose centre is {@code dist} from the edge of a shape ({@code dist} < 0 inside) */
    static float coverage(float dist) {
        return Math.max(0f, Math.min(1f, 0.5f - dist));
    }

    /** the alpha of the radial glow at {@code r} (0 centre .. 1 edge): 1 in the middle, 0 at the edge, soft between */
    public static float glowAlpha(float r) {
        float k = Math.max(0f, 1f - r);
        return k * k * (3f - 2f * k) * k;
    }

    /** the alpha of the shadow at {@code r}: wider and flatter than the glow */
    public static float shadowAlpha(float r) {
        float k = Math.max(0f, 1f - r);
        return k * k;
    }

    private static Pixmap blank(int w, int h) {
        Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        p.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                p.drawPixel(x, y, 0);
            }
        }
        return p;
    }

    private static void put(Pixmap p, int x, int y, float alpha) {
        int a = Math.round(255f * Math.max(0f, Math.min(1f, alpha)));
        p.drawPixel(x, y, 0xFFFFFF00 | a);
    }

    /** a white disc, anti-aliased at its edge */
    public static Pixmap discPixmap(int size) {
        Pixmap p = blank(size, size);
        float c = (size - 1) / 2f, r = size / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                put(p, x, y, coverage((float) Math.hypot(x - c, y - c) - r));
            }
        }
        return p;
    }

    /** a white ring at the edge of the box, {@code width} (share of the radius) thick */
    public static Pixmap ringPixmap(int size, float width) {
        Pixmap p = blank(size, size);
        float c = (size - 1) / 2f, r = size / 2f, inner = r * (1f - width);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float d = (float) Math.hypot(x - c, y - c);
                put(p, x, y, Math.min(coverage(d - r), coverage(inner - d)));
            }
        }
        return p;
    }

    /** a soft white gloss on the upper part of a disc */
    public static Pixmap highlightPixmap(int size) {
        Pixmap p = blank(size, size);
        float c = (size - 1) / 2f, r = size / 2f * 0.92f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float ny = (y - (c - r)) / (2f * r); // 0 at the top of the disc, 1 at the bottom
                if (ny < 0f || ny > 0.55f) {
                    continue;
                }
                float k = 1f - ny / 0.55f;
                put(p, x, y, 0.55f * k * k * coverage((float) Math.hypot(x - c, y - c) - r));
            }
        }
        return p;
    }

    /** a radial blur for a lifted token's shadow (white here, tinted black when drawn) */
    public static Pixmap shadowPixmap(int size) {
        return radial(size, true);
    }

    /** the radial glow: white, alpha falling off from the middle */
    public static Pixmap glowPixmap(int size) {
        return radial(size, false);
    }

    private static Pixmap radial(int size, boolean shadow) {
        Pixmap p = blank(size, size);
        float c = (size - 1) / 2f, r = size / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float d = (float) Math.hypot(x - c, y - c) / r;
                put(p, x, y, shadow ? shadowAlpha(d) : glowAlpha(d));
            }
        }
        return p;
    }

    /** a ring broken into {@code dashes} dashes (the drop target's mark) */
    public static Pixmap dashPixmap(int size, float width, int dashes) {
        Pixmap p = ringPixmap(size, width);
        float c = (size - 1) / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double turn = (Math.atan2(y - c, x - c) / (2 * Math.PI) + 1.0) % 1.0;
                if ((turn * dashes) % 1.0 > 0.55) {
                    p.drawPixel(x, y, 0);
                }
            }
        }
        return p;
    }

    /** a white rounded rectangle (the plate and the pill) */
    public static Pixmap platePixmap(int w, int h, int radius) {
        Pixmap p = blank(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float dx = Math.max(Math.max(radius - 0.5f - x, x - (w - radius - 0.5f)), 0f);
                float dy = Math.max(Math.max(radius - 0.5f - y, y - (h - radius - 0.5f)), 0f);
                put(p, x, y, coverage((float) Math.hypot(dx, dy) - radius));
            }
        }
        return p;
    }
}
