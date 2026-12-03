package com.rndmodgames.futtoboru.match.ecs.view;

import java.text.Normalizer;
import java.util.Locale;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * A 3x5 pixel font for the viewer's name labels, drawn in art pixels with the white texel so it stays crisp at any
 * magnification (no bitmap font to blur). Upper case, digits and a little punctuation; accents are dropped.
 */
public final class PixelFont {

    public static final int GLYPH_W = 3;
    public static final int GLYPH_H = 5;
    public static final int ADVANCE = GLYPH_W + 1;

    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-.',/ !?";
    /** Five rows (top first) of three bits (left = 4) per glyph, in {@link #CHARS} order. */
    private static final int[][] ROWS = {
            {2, 5, 7, 5, 5}, {6, 5, 6, 5, 6}, {3, 4, 4, 4, 3}, {6, 5, 5, 5, 6}, {7, 4, 6, 4, 7}, {7, 4, 6, 4, 4},
            {3, 4, 5, 5, 3}, {5, 5, 7, 5, 5}, {7, 2, 2, 2, 7}, {1, 1, 1, 5, 2}, {5, 5, 6, 5, 5}, {4, 4, 4, 4, 7},
            {5, 7, 7, 5, 5}, {6, 5, 5, 5, 5}, {2, 5, 5, 5, 2}, {6, 5, 6, 4, 4}, {2, 5, 5, 6, 3}, {6, 5, 6, 5, 5},
            {3, 4, 2, 1, 6}, {7, 2, 2, 2, 2}, {5, 5, 5, 5, 7}, {5, 5, 5, 5, 2}, {5, 5, 7, 7, 5}, {5, 5, 2, 5, 5},
            {5, 5, 2, 2, 2}, {7, 1, 2, 4, 7},
            {7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {6, 1, 2, 4, 7}, {6, 1, 2, 1, 6}, {5, 5, 7, 1, 1}, {7, 4, 6, 1, 6},
            {3, 4, 7, 5, 7}, {7, 1, 2, 2, 2}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 6},
            {0, 0, 7, 0, 0}, {0, 0, 0, 0, 2}, {2, 2, 0, 0, 0}, {0, 0, 0, 2, 4}, {1, 1, 2, 4, 4}, {0, 0, 0, 0, 0},
            {2, 2, 2, 0, 2}, {6, 1, 2, 0, 2} };

    private PixelFont() {
    }

    /**
     * VIEW-PERF: normalised labels by their text. The labels are the same few surnames every frame and each was run
     * through the Unicode normaliser and a regex twice a frame (width, then draw); the cache gives the same string.
     * Cleared when full (speech lines come and go), so it never grows past {@link #CACHE_MAX}.
     */
    private static final int CACHE_MAX = 512;
    private static final java.util.Map<String, String> NORMALISED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Upper case, accents removed, anything the font lacks turned into a space. */
    public static String normalise(String s) {
        if (s == null) {
            return "";
        }
        String cached = NORMALISED.get(s);
        if (cached != null) {
            return cached;
        }
        if (NORMALISED.size() >= CACHE_MAX) {
            NORMALISED.clear();
        }
        String flat = flatten(s);
        NORMALISED.put(s, flat);
        return flat;
    }

    private static String flatten(String s) {
        String flat = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toUpperCase(Locale.ROOT);
        StringBuilder b = new StringBuilder(flat.length());
        for (int i = 0; i < flat.length(); i++) {
            char c = flat.charAt(i);
            b.append(CHARS.indexOf(c) >= 0 ? c : ' ');
        }
        return b.toString();
    }

    /** Width in art pixels of the normalised text (no trailing gap). */
    public static int width(String s) {
        int n = normalise(s).length();
        return n == 0 ? 0 : n * ADVANCE - 1;
    }

    /** Whether the pixel at (col 0..2, row 0..4 from the top) of a character is lit. */
    public static boolean pixel(char c, int col, int row) {
        int g = CHARS.indexOf(c);
        return g >= 0 && ((ROWS[g][row] >> (GLYPH_W - 1 - col)) & 1) != 0;
    }

    private static boolean lit(int bits, int col) {
        return ((bits >> (GLYPH_W - 1 - col)) & 1) != 0;
    }

    /** Draws text with its bottom left at (x, y), art pixels, in the batch's current colour. */
    public static void draw(Batch batch, TextureRegion white, String text, float x, float y) {
        String s = normalise(text);
        for (int i = 0; i < s.length(); i++) {
            int g = CHARS.indexOf(s.charAt(i)); // once per glyph, not per pixel (VIEW-PERF)
            if (g < 0) {
                continue; // normalised text has none; a space would have drawn nothing either
            }
            int[] rows = ROWS[g];
            float gx = x + i * ADVANCE;
            for (int row = 0; row < GLYPH_H; row++) {
                int bits = rows[row];
                int col = 0;
                while (col < GLYPH_W) {
                    if (!lit(bits, col)) {
                        col++;
                        continue;
                    }
                    int start = col;
                    while (col < GLYPH_W && lit(bits, col)) {
                        col++;
                    }
                    batch.draw(white, gx + start, y + GLYPH_H - 1 - row, col - start, 1);
                }
            }
        }
    }
}
