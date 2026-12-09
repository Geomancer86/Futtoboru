package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Half;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** STAR-PIXEL (D31): the star is pixel art drawn at a whole multiple of its size, and every look has its own pixels. */
class StarRatingPixelTest {

    private static UiTheme previous;

    @BeforeAll
    static void loadTheme() throws IOException {
        previous = UiTheme.isLoaded() ? UiTheme.get() : null;
        UiTheme.install(UiTheme.parse(resource(UiTheme.THEME_PATH), resource(UiTheme.SKIN_PATH)));
    }

    @AfterAll
    static void restore() {
        UiTheme.install(previous);
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = StarRatingPixelTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theShapeIsSquareSymmetricAndSplitsIntoTwoEqualHalves() {
        assertEquals(0, StarRating.ART % 2, "an even width: a half star is whole art pixels");
        for (String row : StarRating.SHAPE) {
            assertEquals(StarRating.ART, row.length(), "a square star");
            assertEquals(new StringBuilder(row).reverse().toString(), row, "a symmetric star: " + row);
            assertTrue(row.matches("[.#]+"), row);
        }
    }

    @Test
    void theStarIsAWholeMultipleOfThePixelArtAtOneAndTwoTimes() {
        int size = StarRating.drawnSize(UiTheme.size("rating.star"));
        assertEquals(UiTheme.size("rating.star"), size, 0f, "the theme size is itself a whole multiple, layout unchanged");
        for (float scale : UiScale.PRESET_SCALES) {
            float screenPixels = size * scale;
            assertEquals(0f, screenPixels % StarRating.ART, 0f, "at " + scale + "x: " + screenPixels + " px");
            assertEquals(0f, screenPixels / 2 % 1, 0f, "each half star is whole screen pixels at " + scale + "x");
        }
        assertEquals(0f, UiTheme.space("xxs") % 1, 0f, "the gap is whole design pixels");
        // a theme size between multiples rounds to the nearest one, never under 1x
        assertEquals(StarRating.ART, StarRating.drawnSize(5f));
        assertEquals(StarRating.ART * 2, StarRating.drawnSize(StarRating.ART * 1.8f));
    }

    @Test
    void fullHalfEmptyAndDoubtRenderDistinctPixels() {
        Color sure = UiTheme.color("state.winner");
        Color empty = UiTheme.color("text.muted");
        List<int[]> looks = List.of(
                StarRating.pixels(Half.SURE, Half.SURE, sure, empty),
                StarRating.pixels(Half.SURE, Half.EMPTY, sure, empty),
                StarRating.pixels(Half.EMPTY, Half.EMPTY, sure, empty),
                StarRating.pixels(Half.DOUBT, Half.DOUBT, sure, empty),
                StarRating.pixels(Half.SURE, Half.DOUBT, sure, empty));
        Set<String> distinct = new HashSet<>();
        for (int[] look : looks) {
            distinct.add(Arrays.toString(look));
        }
        assertEquals(looks.size(), distinct.size(), "full, half, empty, doubt and half-doubt all differ");

        // only lit pixels carry colour, and each look has exactly one colour per half
        int[] full = looks.get(0);
        int[] doubt = looks.get(3);
        int[] emptyStar = looks.get(2);
        int lit = 0;
        for (int py = 0; py < StarRating.ART; py++) {
            for (int px = 0; px < StarRating.ART; px++) {
                int i = py * StarRating.ART + px;
                if (StarRating.lit(px, py)) {
                    lit++;
                    assertEquals(Color.rgba8888(sure), full[i]);
                    assertEquals(Color.rgba8888(empty), emptyStar[i]);
                    assertNotEquals(full[i], doubt[i], "doubt is fainter than sure");
                    assertNotEquals(emptyStar[i], doubt[i], "doubt shows some of the sure colour");
                } else {
                    assertEquals(0, full[i] & 0xff, "outside the star is clear");
                }
            }
        }
        assertTrue(lit > StarRating.ART * StarRating.ART / 3, "a solid star, " + lit + " lit pixels");

        // a half star: the left columns sure, the right empty
        int[] half = looks.get(1);
        int row = 4; // the arms row is lit across
        assertEquals(Color.rgba8888(sure), half[row * StarRating.ART]);
        assertEquals(Color.rgba8888(empty), half[row * StarRating.ART + StarRating.ART - 1]);
        assertFalse(Arrays.equals(half, full));
    }
}
