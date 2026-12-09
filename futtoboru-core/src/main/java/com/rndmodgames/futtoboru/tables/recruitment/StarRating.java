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
 * the doubtful ones (inside his range, not sure) faint, the rest empty ({@code text.muted}). STAR-PIXEL (D31): the star
 * is a hand-made {@link #ART}-pixel star drawn at a whole multiple of its size with nearest filtering on whole design
 * pixels, so it stays crisp at 1x and is an exact 2x at the 2x UI scale (the viewport doubles every design pixel). The
 * three looks (sure, doubt, empty) are coloured on the CPU ({@link #pixels}) into one small texture, made on the first
 * draw (no texture before the game draws, so headless runs never make one); any bitmap font works, as the stars are
 * not glyphs.
 */
public class StarRating extends Widget {

    private static final int STARS = 5;
    /** the pixel star, one row a string, {@code #} = lit; even width, so a half star is exactly half its columns */
    static final String[] SHAPE = {
            ".....##.....",
            ".....##.....",
            "....####....",
            "....####....",
            "############",
            ".##########.",
            "..########..",
            "...######...",
            "...######...",
            "..###..###..",
            "..##....##..",
            ".#........#.",
    };
    /** the pixel star's side, in art pixels */
    static final int ART = SHAPE.length;
    /** how much of the filled colour a doubtful half star shows over the empty one */
    static final float DOUBT_ALPHA = 0.4f;
    /** the looks, in their texture cell order */
    private static final PerceptionStars.Half[] LOOKS = PerceptionStars.Half.values();

    private static Texture texture;
    /** [look][side]: a half star of each look */
    private static TextureRegion[][] halves;
    /** the colours the texture was painted in (a theme change repaints it) */
    private static int paintedSure;
    private static int paintedEmpty;

    private final PerceptionStars.Rating rating;
    /** the drawn star side, in design pixels: a whole multiple of {@link #ART} */
    private final int size;
    private final int gap;
    /** CRAM-FIGURES: words-only mode draws no stars and takes no room */
    private final boolean hidden = !com.rndmodgames.futtoboru.system.GameOptions.showStars();

    public StarRating(PerceptionStars.Rating rating) {
        this.rating = rating;
        this.size = drawnSize(UiTheme.size("rating.star"));
        this.gap = Math.round(UiTheme.space("xxs"));
        setSize(getPrefWidth(), getPrefHeight());
    }

    /** @return the star side for a theme size: the nearest whole multiple of the pixel art, never under 1x */
    static int drawnSize(float themeSize) {
        return ART * Math.max(1, Math.round(themeSize / ART));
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
        paint(UiTheme.color("state.winner"), UiTheme.color("text.muted"));
        Color old = batch.getColor().cpy();
        Color plain = UiTheme.color("tint.none");
        batch.setColor(plain.r, plain.g, plain.b, plain.a * parentAlpha);
        // whole design pixels: nearest filtering then maps every art pixel onto the same screen pixels
        int y = Math.round(getY() + (getHeight() - size) / 2f);
        int x0 = Math.round(getX());
        int half = size / 2;
        for (int s = 0; s < STARS; s++) {
            int x = x0 + s * (size + gap);
            for (int side = 0; side < 2; side++) {
                PerceptionStars.Half state = rating.half(s * 2 + side + 1);
                batch.draw(halves[state.ordinal()][side], x + side * half, y, half, size);
            }
        }
        batch.setColor(old);
    }

    /** @return true when art pixel ({@code px}, {@code py}) (from the top left) is part of the star */
    static boolean lit(int px, int py) {
        return SHAPE[py].charAt(px) == '#';
    }

    /**
     * The star's pixels, RGBA8888 row by row from the top: the left half in the look of {@code left}, the right in
     * {@code right}; sure = {@code sure}, empty = {@code empty}, doubt = the sure colour {@link #DOUBT_ALPHA} over the
     * empty one; outside the star clear.
     */
    static int[] pixels(PerceptionStars.Half left, PerceptionStars.Half right, Color sure, Color empty) {
        int[] out = new int[ART * ART];
        for (int py = 0; py < ART; py++) {
            for (int px = 0; px < ART; px++) {
                if (lit(px, py)) {
                    out[py * ART + px] = colour(px < ART / 2 ? left : right, sure, empty);
                }
            }
        }
        return out;
    }

    private static int colour(PerceptionStars.Half look, Color sure, Color empty) {
        switch (look) {
        case SURE:
            return Color.rgba8888(sure);
        case DOUBT:
            return Color.rgba8888(lerp(empty.r, sure.r), lerp(empty.g, sure.g), lerp(empty.b, sure.b),
                    lerp(empty.a, sure.a));
        default:
            return Color.rgba8888(empty);
        }
    }

    private static float lerp(float from, float to) {
        return from + (to - from) * DOUBT_ALPHA;
    }

    /** the three looks side by side in one nearest-filtered texture, painted once per pair of colours */
    private static void paint(Color sure, Color empty) {
        int s = Color.rgba8888(sure);
        int e = Color.rgba8888(empty);
        if (texture != null && s == paintedSure && e == paintedEmpty) {
            return;
        }
        if (texture != null) {
            texture.dispose();
        }
        Pixmap pixmap = new Pixmap(ART * LOOKS.length, ART, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        halves = new TextureRegion[LOOKS.length][2];
        for (int l = 0; l < LOOKS.length; l++) {
            int[] cell = pixels(LOOKS[l], LOOKS[l], sure, empty);
            for (int py = 0; py < ART; py++) {
                for (int px = 0; px < ART; px++) {
                    pixmap.drawPixel(l * ART + px, py, cell[py * ART + px]);
                }
            }
        }
        texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
        for (int l = 0; l < LOOKS.length; l++) {
            halves[l][0] = new TextureRegion(texture, l * ART, 0, ART / 2, ART);
            halves[l][1] = new TextureRegion(texture, l * ART + ART / 2, 0, ART / 2, ART);
        }
        paintedSure = s;
        paintedEmpty = e;
    }
}
