package com.rndmodgames.futtoboru.tables.recruitment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * PT1-04: five stars drawn for a {@link PerceptionStars.Rating}: the sure half stars filled ({@code state.winner}),
 * the doubtful ones (inside his range, not sure) faint, the rest empty ({@code text.muted}). Drawn from one star
 * shape painted once, on the first draw (no texture before the game draws, so headless runs never make one); any
 * bitmap font works, as the stars are not glyphs.
 */
public class StarRating extends Widget {

    private static final int STARS = 5;
    /** the painted star, in pixels (drawn scaled to the {@code rating.star} size) */
    private static final int PAINT = 64;
    /** how much of the filled colour a doubtful half star shows over the empty one */
    private static final float DOUBT_ALPHA = 0.4f;

    private static Texture texture;
    private static TextureRegion left;
    private static TextureRegion right;

    private final PerceptionStars.Rating rating;
    private final float size;
    private final float gap;
    /** CRAM-FIGURES: words-only mode draws no stars and takes no room */
    private final boolean hidden = !com.rndmodgames.futtoboru.system.GameOptions.showStars();

    public StarRating(PerceptionStars.Rating rating) {
        this.rating = rating;
        this.size = UiTheme.size("rating.star");
        this.gap = UiTheme.space("xxs");
        setSize(getPrefWidth(), getPrefHeight());
    }

    public PerceptionStars.Rating rating() {
        return rating;
    }

    @Override
    public float getPrefWidth() {
        return hidden ? 0 : STARS * size + (STARS - 1) * gap;
    }

    @Override
    public float getPrefHeight() {
        return hidden ? 0 : size;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        if (hidden || !rating.seen()) {
            return;
        }
        paint();
        Color old = batch.getColor().cpy();
        Color sure = UiTheme.color("state.winner");
        Color empty = UiTheme.color("text.muted");
        float y = getY() + (getHeight() - size) / 2f;
        float half = size / 2f;
        for (int s = 0; s < STARS; s++) {
            float x = getX() + s * (size + gap);
            for (int side = 0; side < 2; side++) {
                int h = s * 2 + side + 1;
                TextureRegion region = side == 0 ? left : right;
                float hx = x + side * half;
                tint(batch, empty, parentAlpha);
                batch.draw(region, hx, y, half, size);
                PerceptionStars.Half state = rating.half(h);
                if (state != PerceptionStars.Half.EMPTY) {
                    tint(batch, sure, parentAlpha * (state == PerceptionStars.Half.SURE ? 1f : DOUBT_ALPHA));
                    batch.draw(region, hx, y, half, size);
                }
            }
        }
        batch.setColor(old);
    }

    private static void tint(Batch batch, Color c, float alpha) {
        batch.setColor(c.r, c.g, c.b, c.a * alpha);
    }

    /** the white five-pointed star, painted once */
    private static void paint() {
        if (texture != null) {
            return;
        }
        Pixmap pixmap = new Pixmap(PAINT, PAINT, Pixmap.Format.RGBA8888);
        pixmap.setColor(UiTheme.color("tint.none"));
        float cx = PAINT / 2f;
        float cy = PAINT / 2f;
        float outer = PAINT / 2f;
        float inner = outer * 0.4f;
        int[] xs = new int[10];
        int[] ys = new int[10];
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 2 + i * Math.PI / 5;
            float r = i % 2 == 0 ? outer : inner;
            xs[i] = Math.round(cx + (float) Math.cos(a) * r);
            ys[i] = Math.round(cy - (float) Math.sin(a) * r);
        }
        for (int i = 0; i < 10; i++) {
            int j = (i + 1) % 10;
            pixmap.fillTriangle(Math.round(cx), Math.round(cy), xs[i], ys[i], xs[j], ys[j]);
        }
        texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        left = new TextureRegion(texture, 0, 0, PAINT / 2, PAINT);
        right = new TextureRegion(texture, PAINT / 2, 0, PAINT / 2, PAINT);
    }
}
