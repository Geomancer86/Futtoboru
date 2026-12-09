package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.voice.Hearing;
import com.rndmodgames.futtoboru.match.ecs.voice.MatchVoiceLog;
import com.rndmodgames.futtoboru.match.ecs.voice.Shout;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FUT-03 B-19 V5 (headless): the viewer's speech lines appear, keep at most three nearest the camera, fade, are broken
 * when heard confused and faint when nobody heard; every kind has words in the bundle.
 */
class SpeechLinesTest {

    private static final double HZ = 30;

    @Test
    void linesAppearThenFade() {
        MatchVoiceLog log = new MatchVoiceLog(16);
        log.setBand(log.add(100, Shout.MAN_ON, 0, 3, 10, 0, -1), Hearing.UNDERSTOOD);
        int[] out = new int[SpeechLines.MAX];
        assertEquals(0, SpeechLines.visible(log, 99, HZ, 0, 0, out), "not yet said");
        assertEquals(1, SpeechLines.visible(log, 100, HZ, 0, 0, out));
        assertEquals(1f, SpeechLines.alpha(0, HZ, Hearing.UNDERSTOOD));
        float late = SpeechLines.alpha(SpeechLines.SHOW_S * HZ * 0.9, HZ, Hearing.UNDERSTOOD);
        assertTrue(late > 0 && late < 1, "fading: " + late);
        assertEquals(0, SpeechLines.visible(log, 100 + SpeechLines.SHOW_S * HZ, HZ, 0, 0, out), "gone");
        assertTrue(SpeechLines.alpha(0, HZ, Hearing.LOST) < 1, "nobody heard it: faint");
    }

    @Test
    void atMostThreeNearestTheCameraFirst() {
        MatchVoiceLog log = new MatchVoiceLog(16);
        double[] xs = {40, 5, 30, 1, 20};
        for (int k = 0; k < xs.length; k++) {
            log.add(200, Shout.TIME, 0, k, xs[k], 0, -1);
        }
        int[] out = new int[SpeechLines.MAX];
        assertEquals(3, SpeechLines.visible(log, 210, HZ, 0, 0, out));
        assertEquals(1, log.x(out[0]), 0);
        assertEquals(5, log.x(out[1]), 0);
        assertEquals(20, log.x(out[2]), 0);
    }

    @Test
    void wordsComeFromTheBundleAndBreakWhenConfused() {
        UnaryOperator<String> words = LanguageModLoader::getValue;
        for (int kind = 0; kind < Shout.KINDS; kind++) {
            assertNotNull(SpeechLines.words(words, kind, 5, 0, 1, Hearing.UNDERSTOOD), Shout.key(kind));
        }
        assertEquals(SpeechLines.words(words, Shout.MAN_ON, 77, 1, 4, Hearing.UNDERSTOOD),
                SpeechLines.words(words, Shout.MAN_ON, 77, 1, 4, Hearing.UNDERSTOOD), "chosen by hash, not Random");
        assertEquals("Ma... on!", SpeechLines.broken("Man on!"));
        assertEquals("Ti...!", SpeechLines.broken("Time!"));
        assertEquals("Oi..", SpeechLines.broken("Oi"));
        assertNull(SpeechLines.words(k -> k, Shout.TIME, 1, 0, 0, Hearing.UNDERSTOOD), "no bundle, no line");
    }
}
