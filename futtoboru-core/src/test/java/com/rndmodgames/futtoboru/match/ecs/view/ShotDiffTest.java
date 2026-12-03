package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** E-21l: the Java pixel diff on synthetic images. */
@Tag("slow")
class ShotDiffTest {

    private static BufferedImage flat(int w, int h, int rgb) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        return img;
    }

    @Test
    void identicalImagesDifferNowhere() {
        ShotDiff d = ShotDiff.of(flat(8, 8, 0x336699), flat(8, 8, 0x336699), 0);
        assertEquals(0.0, d.share);
        assertEquals(0, d.worst);
    }

    @Test
    void channelToleranceAndShare() {
        BufferedImage a = flat(10, 10, 0x646464);
        BufferedImage b = flat(10, 10, 0x646464);
        for (int y = 0; y < 10; y++) {
            b.setRGB(0, y, 0xFF686464); // red +4 in one column
        }
        assertEquals(0.0, ShotDiff.of(a, b, 8).share);
        ShotDiff d = ShotDiff.of(a, b, 3);
        assertEquals(0.1, d.share, 1e-9);
        assertEquals(4, d.worst);
    }

    @Test
    void sizeMismatchIsTotalDifference() {
        assertEquals(1.0, ShotDiff.of(flat(4, 4, 0), flat(5, 4, 0), 255).share);
    }
}
