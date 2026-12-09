package com.rndmodgames.futtoboru.match.watch;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * VIEW-ENGRAVE: one small engraving card ({@link StatEngraving}'s pixels) drawn at a whole multiple of its art size
 * with nearest filtering on whole design pixels, like {@code StarRating}: crisp at 1x, an exact 2x at the 2x UI scale.
 * The texture is made on the first draw (headless layout makes none) and kept in a small cache keyed by the pixels, so
 * a panel refilled with the same picture makes no new texture; a picture pushed out of the cache is disposed, and a
 * widget whose picture was pushed out paints it again.
 */
public class EngravingImage extends Widget {

    /** art pixels per design pixel */
    public static final int SCALE = 2;
    private static final int CACHE = 24;

    private record Key(int w, int h, int[] px) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && k.w == w && k.h == h && Arrays.equals(k.px, px);
        }

        @Override
        public int hashCode() {
            return 31 * (31 * w + h) + Arrays.hashCode(px);
        }
    }

    private static final Map<Key, Texture> TEXTURES = new LinkedHashMap<>(16, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Texture> eldest) {
            if (size() > CACHE) {
                eldest.getValue().dispose();
                return true;
            }
            return false;
        }
    };

    private final Key key;

    /** @param pixels RGBA8888, row by row from the top, {@code artW x artH} */
    public EngravingImage(int artW, int artH, int[] pixels) {
        if (pixels.length != artW * artH) {
            throw new IllegalArgumentException(artW + "x" + artH + " for " + pixels.length + " pixels");
        }
        this.key = new Key(artW, artH, pixels);
        setSize(getPrefWidth(), getPrefHeight());
    }

    public int artWidth() {
        return key.w;
    }

    public int artHeight() {
        return key.h;
    }

    /** the art's pixels (tests, the card image) */
    public int[] pixels() {
        return key.px;
    }

    @Override
    public float getPrefWidth() {
        return key.w * SCALE;
    }

    @Override
    public float getPrefHeight() {
        return key.h * SCALE;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        Texture texture = texture(key);
        Color old = batch.getColor().cpy();
        Color plain = UiTheme.color("tint.none");
        batch.setColor(plain.r, plain.g, plain.b, plain.a * parentAlpha);
        int x = Math.round(getX() + (getWidth() - getPrefWidth()) / 2f);
        int y = Math.round(getY() + (getHeight() - getPrefHeight()) / 2f);
        batch.draw(texture, x, y, key.w * SCALE, key.h * SCALE);
        batch.setColor(old);
    }

    private static Texture texture(Key key) {
        Texture t = TEXTURES.get(key);
        if (t != null) {
            return t;
        }
        Pixmap pixmap = new Pixmap(key.w, key.h, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < key.h; y++) {
            for (int x = 0; x < key.w; x++) {
                pixmap.drawPixel(x, y, key.px[y * key.w + x]);
            }
        }
        t = new Texture(pixmap);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
        TEXTURES.put(key, t);
        return t;
    }
}
