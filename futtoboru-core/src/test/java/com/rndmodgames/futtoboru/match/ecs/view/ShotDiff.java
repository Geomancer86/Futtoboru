package com.rndmodgames.futtoboru.match.ecs.view;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

/** Pixel diff of two PNGs for the viewer screenshot regression (E-21l); same rule as {@code tools/compare_shots.py}. */
final class ShotDiff {

    /** Share of pixels (0..1) that differ by more than {@code channelTol} in any channel; 1 when the sizes differ. */
    final double share;
    /** Largest channel difference seen. */
    final int worst;

    ShotDiff(double share, int worst) {
        this.share = share;
        this.worst = worst;
    }

    static ShotDiff of(BufferedImage a, BufferedImage b, int channelTol) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            return new ShotDiff(1.0, 255);
        }
        long bad = 0;
        int worst = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int p = a.getRGB(x, y);
                int q = b.getRGB(x, y);
                int d = 0;
                for (int shift = 0; shift <= 24; shift += 8) {
                    d = Math.max(d, Math.abs(((p >> shift) & 255) - ((q >> shift) & 255)));
                }
                worst = Math.max(worst, d);
                if (d > channelTol) {
                    bad++;
                }
            }
        }
        return new ShotDiff(bad / (double) (a.getWidth() * a.getHeight()), worst);
    }

    static ShotDiff of(File a, File b, int channelTol) throws IOException {
        return of(ImageIO.read(a), ImageIO.read(b), channelTol);
    }
}
