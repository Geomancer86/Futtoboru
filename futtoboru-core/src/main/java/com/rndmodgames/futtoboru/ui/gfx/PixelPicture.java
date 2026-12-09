package com.rndmodgames.futtoboru.ui.gfx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/**
 * DESK-ART: a code-drawn picture ({@link #W} x {@link #H} art pixels) drawn at a whole multiple of its size on whole
 * design pixels, with nearest filtering, so it stays crisp at 1x and is an exact 2x at the 2x UI scale (as
 * StarRating). The texture is made on the first draw from the ARGB pixels, so a headless layout makes none; one texture
 * per picture key is kept for the run.
 */
public class PixelPicture extends Widget {

    private static final java.util.Map<String, Texture> CACHE = new java.util.HashMap<>();

    public final int artWidth;
    public final int artHeight;
    public final int scale;
    private final String key;
    private final int[] argb;

    /**
     * @param key   what makes the picture unique (the texture is cached under it)
     * @param argb  ARGB pixels, row-major from the top, {@code w} x {@code h}
     * @param scale whole design pixels per art pixel, at least 1
     */
    public PixelPicture(String key, int[] argb, int w, int h, int scale) {
        this.key = key;
        this.argb = argb;
        this.artWidth = w;
        this.artHeight = h;
        this.scale = Math.max(1, scale);
        setSize(getPrefWidth(), getPrefHeight());
    }

    @Override
    public float getPrefWidth() {
        return artWidth * scale;
    }

    @Override
    public float getPrefHeight() {
        return artHeight * scale;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        Texture t = texture();
        if (t == null) {
            return;
        }
        Color old = batch.getColor().cpy();
        Color c = getColor();
        batch.setColor(c.r, c.g, c.b, c.a * parentAlpha);
        int w = artWidth * scale;
        int h = artHeight * scale;
        // whole design pixels: nearest filtering then maps every art pixel onto the same screen pixels
        int x = Math.round(getX() + (getWidth() - w) / 2f);
        int y = Math.round(getY() + (getHeight() - h) / 2f);
        batch.draw(t, x, y, w, h);
        batch.setColor(old);
    }

    private Texture texture() {
        if (CACHE.containsKey(key)) {
            return CACHE.get(key); // null: it failed once, do not try every frame
        }
        Texture t;
        {
            try {
                Pixmap pm = new Pixmap(artWidth, artHeight, Pixmap.Format.RGBA8888);
                pm.setBlending(Pixmap.Blending.None);
                for (int py = 0; py < artHeight; py++) {
                    for (int px = 0; px < artWidth; px++) {
                        int c = argb[py * artWidth + px];
                        pm.drawPixel(px, py, (c << 8) | (c >>> 24));
                    }
                }
                t = new Texture(pm);
                t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                pm.dispose();
                CACHE.put(key, t);
            } catch (RuntimeException e) {
                com.rndmodgames.futtoboru.system.Log.warn(com.rndmodgames.futtoboru.system.Log.UI_CLUB, "PixelPicture",
                        "picture " + key + " failed: " + e);
                CACHE.put(key, null);
                return null;
            }
        }
        return t;
    }
}
