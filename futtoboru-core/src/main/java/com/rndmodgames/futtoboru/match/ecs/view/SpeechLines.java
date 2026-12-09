package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.function.UnaryOperator;

import com.rndmodgames.futtoboru.match.ecs.voice.Hearing;
import com.rndmodgames.futtoboru.match.ecs.voice.MatchVoiceLog;
import com.rndmodgames.futtoboru.match.ecs.voice.Shout;

/**
 * B-19 V5 (MATCH_VOICES section 7): the speech lines of the match viewer, as logic only (the {@link LabelPass} draws
 * them). A shout shows as a short quoted word beside the speaker for {@link #SHOW_S} seconds, fading out; at most
 * {@link #MAX} at once, nearest the camera first. A confused shout is drawn broken ("Ma... on!"), one nobody heard
 * faint. Words come from the bundles ({@code voice_<kind>_<n>}), the variant chosen by a hash of the shout, never a
 * Random. Reads the {@link MatchVoiceLog} only.
 */
public final class SpeechLines {

    /** Seconds a line stays up. */
    public static final double SHOW_S = 1.2;
    /** Lines on screen at once. */
    public static final int MAX = 3;
    /** Opacity of a line nobody heard. */
    public static final float FAINT = 0.45f;
    /** Most variants looked for per kind. */
    private static final int MAX_VARIANTS = 9;

    private SpeechLines() {
    }

    /**
     * Fills {@code out} (length at least {@link #MAX}) with the log ages of the lines on screen at {@code nowTick}:
     * those said within {@link #SHOW_S}, the nearest to ({@code camX}, {@code camY}) first. Returns how many.
     */
    public static int visible(MatchVoiceLog log, double nowTick, double tickHz, double camX, double camY, int[] out) {
        int count = 0;
        double[] d2 = new double[MAX];
        double show = SHOW_S * tickHz;
        for (int age = 0; age < log.size(); age++) {
            double since = nowTick - log.tick(age);
            if (since < 0) {
                continue; // said after the frame shown (the view runs behind the sim)
            }
            if (since >= show) {
                break; // newest first: the rest are older still
            }
            double dx = log.x(age) - camX;
            double dy = log.y(age) - camY;
            double d = dx * dx + dy * dy;
            if (count == MAX && d >= d2[MAX - 1]) {
                continue;
            }
            int at = count < MAX ? count : MAX - 1;
            while (at > 0 && d2[at - 1] > d) {
                out[at] = out[at - 1];
                d2[at] = d2[at - 1];
                at--;
            }
            out[at] = age;
            d2[at] = d;
            if (count < MAX) {
                count++;
            }
        }
        return count;
    }

    /** Opacity of a line {@code sinceTicks} after it was said: full, then fading over the last third; faint if lost. */
    public static float alpha(double sinceTicks, double tickHz, int band) {
        double t = sinceTicks / (SHOW_S * tickHz);
        float a = t < 2.0 / 3 ? 1f : (float) Math.max(0, 3 * (1 - t));
        return band == Hearing.LOST ? a * FAINT : a;
    }

    /**
     * The words of a shout: a variant of {@code voice_<kind>_<n>} chosen by a hash of (tick, kind, team, slot), broken
     * when it was heard confused. {@code words} returns a bundle value (the key itself when missing); null when the
     * bundle has no variant.
     */
    public static String words(UnaryOperator<String> words, int kind, long tick, int team, int slot, int band) {
        String base = "voice_" + Shout.key(kind) + "_";
        int n = 0;
        while (n < MAX_VARIANTS && !(base + (n + 1)).equals(words.apply(base + (n + 1)))) {
            n++;
        }
        if (n == 0) {
            return null;
        }
        int h = (int) (tick * 31 + kind * 131 + team * 17 + slot * 7);
        h ^= h >>> 15;
        h *= 0x2c1b3c6d;
        h ^= h >>> 12;
        String text = words.apply(base + (1 + Math.floorMod(h, n)));
        return band == Hearing.CONFUSED ? broken(text) : text;
    }

    /** "Man on!" heard through the din: "Ma... on!" (the first word of three or more letters cut after two). */
    static String broken(String text) {
        int start = -1;
        for (int i = 0; i <= text.length(); i++) {
            boolean letter = i < text.length() && Character.isLetter(text.charAt(i));
            if (letter && start < 0) {
                start = i;
            } else if (!letter && start >= 0) {
                if (i - start >= 3) {
                    return text.substring(0, start + 2) + "..." + text.substring(i);
                }
                start = -1;
            }
        }
        return text + "..";
    }
}
