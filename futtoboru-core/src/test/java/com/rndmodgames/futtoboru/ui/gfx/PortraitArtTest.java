package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** F-10: portraits are pure functions of (id, kit). Pixel core only, no GL. */
class PortraitArtTest {

    private static final int[] RED_HOOPS = {PortraitArt.HOOPS, 0xA82C28, 0xE8E4D6};

    @Test
    void sameIdSamePixels() {
        assertArrayEquals(PortraitArt.pixels(42, RED_HOOPS), PortraitArt.pixels(42, RED_HOOPS));
        assertEquals(PortraitArt.W * PortraitArt.H, PortraitArt.pixels(42, RED_HOOPS).length);
    }

    @Test
    void differentIdsDiffer() {
        int differing = 0;
        for (long id = 1; id <= 12; id++) {
            if (!Arrays.equals(PortraitArt.pixels(id, RED_HOOPS), PortraitArt.pixels(id + 1, RED_HOOPS))) {
                differing++;
            }
        }
        assertTrue(differing >= 10, "ids should nearly always differ, got " + differing);
    }

    @Test
    void kitColoursAreApplied() {
        int[] px = PortraitArt.pixels(7, RED_HOOPS);
        boolean red = false, cream = false;
        for (int y = 30; y < PortraitArt.H; y++) {
            for (int x = 8; x < PortraitArt.W - 8; x++) {
                red |= px[y * PortraitArt.W + x] == (0xFF000000 | 0xA82C28);
                cream |= px[y * PortraitArt.W + x] == (0xFF000000 | 0xE8E4D6);
            }
        }
        assertTrue(red && cream);
        assertFalse(Arrays.equals(px, PortraitArt.pixels(7, new int[] {PortraitArt.PLAIN, 0x3A52A0})));
    }

    @Test
    void nullSafeKit() {
        assertNotNull(PortraitArt.pixels(1, null));
        assertEquals(PortraitArt.PLAIN, PortraitArt.kit("no-such-club")[0]);
        assertEquals(PortraitArt.HALVES, PortraitArt.kit("aston-villa")[0]);
    }

    /** Writes the sample sheet when PORTRAIT_SHEET=path is given. */
    @Test
    void writeSheetWhenAsked() throws Exception {
        String out = System.getenv("PORTRAIT_SHEET");
        if (out == null) {
            return;
        }
        String[] clubs = {"preston-north-end", "aston-villa", "wolverhampton-wanderers", "everton", "burnley", "derby-county"};
        int s = 4;
        BufferedImage img = new BufferedImage(6 * (PortraitArt.W + 2) * s, PortraitArt.H * s, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < clubs.length; i++) {
            int[] px = PortraitArt.pixels(100 + i * 37L, PortraitArt.kit(clubs[i]));
            for (int y = 0; y < PortraitArt.H * s; y++) {
                for (int x = 0; x < PortraitArt.W * s; x++) {
                    img.setRGB(i * (PortraitArt.W + 2) * s + x, y, px[(y / s) * PortraitArt.W + x / s]);
                }
            }
        }
        javax.imageio.ImageIO.write(img, "png", new File(out));
    }
}
