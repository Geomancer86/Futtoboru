package com.rndmodgames.futtoboru.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * RES-01 (producer 10 Dec): the real layouts are 1920x1080 (1080p at 1x, 4K at 2x) and 2560x1440 (1440p at 1x). Every
 * main screen, built headless in the real game screen, must use at least {@value #MIN_USE_PERCENT}% of a 1920x1080
 * stage's width (the share of the stage's width, in 8 px columns, that holds a label or button below the top bar),
 * and nothing clips at 1280x720 (the smoke size). {@link #NOT_YET} lists
 * screens still short of it: it may only shrink. {@code -Dres.print=true} prints the usage of every screen at 1920x1080
 * and 2560x1440, with the empty column ranges at 1920.
 */
@Tag("slow")
class ScreenUsageTest extends SaveScreenHarness {

    static final int MIN_USE_PERCENT = 80;
    private static final int BIN = 8;
    /** a gap of up to this many bins (32 px) between two used bins is column padding and counts as used: the number
     *  no longer swings with a few pixels of text width (RES-02: Squad read 76-82%) */
    private static final int BRIDGE_BINS = 4;

    /** screens not yet at 80% at 1920x1080 (left to their own cards); shrink-only; empty since RES-03d */
    static final Map<String, String> NOT_YET = Map.of();

    /** RES-04: the same at 2560x1440 (1440p at 1x): at least this share */
    static final int MIN_USE_PERCENT_1440 = 75;

    /** screens not yet at 75% at 2560x1440 (few cards, so a third column has nothing to fill it); shrink-only */
    static final Map<String, String> NOT_YET_1440 = Map.of();

    /** RES-05: the same at 3840x2160 with the scale Auto picks there (2x: a 1920x1080 stage, whatever the OS scale) */
    static final int MIN_USE_PERCENT_4K = 75;

    private static final Set<String> EXTRA = Set.of("match hub", "match result with ticker", "team sheet",
            GameScreenId.PLAYER_DETAIL.name(), GameScreenId.LEAGUE_DETAIL.name(), GameScreenId.TACTICS.name(),
            GameScreenId.CUP_DETAIL.name());

    /** percent of the stage's width covered by labels and buttons under {@code top} (the top bar is above it) */
    static int usePercent(Actor root, float stageWidth, float top, StringBuilder gaps) {
        int bins = (int) Math.ceil(stageWidth / BIN);
        boolean[] used = new boolean[bins];
        for (Actor a : SaveScreenHarness.visible(root, Actor.class)) {
            boolean leaf = (a instanceof Button && !(a instanceof TextButton && ((TextButton) a).getText().length() == 0))
                    || (a instanceof Label && ((Label) a).getText().length() > 0);
            if (!leaf || a.getWidth() <= 0 || a.getHeight() <= 0) {
                continue;
            }
            Vector2 at = a.localToStageCoordinates(new Vector2(0, 0));
            if (at.y + a.getHeight() > top) {
                continue;
            }
            for (int b = Math.max(0, (int) (at.x / BIN)); b <= Math.min(bins - 1, (int) ((at.x + a.getWidth()) / BIN)); b++) {
                used[b] = true;
            }
        }
        int n = 0;
        int gapStart = -1;
        for (int b = 0; b <= bins; b++) {
            boolean u = b < bins && used[b];
            n += u ? 1 : 0;
            if (!u && gapStart < 0) {
                gapStart = b;
            } else if (u && gapStart >= 0) {
                if (gapStart > 0 && b - gapStart <= BRIDGE_BINS) {
                    n += b - gapStart; // the padding between two columns is not empty space
                }
                addGap(gaps, gapStart, b);
                gapStart = -1;
            }
        }
        if (gapStart >= 0) {
            addGap(gaps, gapStart, bins);
        }
        return Math.round(100f * n / bins);
    }

    private static void addGap(StringBuilder gaps, int from, int to) {
        if (gaps != null && (to - from) * BIN >= 48) {
            gaps.append(" [").append(from * BIN).append("-").append(to * BIN).append("]");
        }
    }

    private Map<String, Integer> measure(int w, int h, List<String> errors) {
        return measure(w, h, 1f, errors);
    }

    private Map<String, Integer> measure(int w, int h, float osScale, List<String> errors) {
        UiScale.setSystemScale(osScale);
        Map<String, Integer> out = new TreeMap<>();
        for (ScreenSweepTest.Target target : ScreenSweepTest.targets(game)) {
            if (!target.name().startsWith("menu ") && !EXTRA.contains(target.name())) {
                continue;
            }
            application.getSession().navigation().reset();
            openScreen(w, h);
            try {
                target.open().accept(screen.menuManager);
                frame();
                frame();
                Actor panel = screen.contentPanel();
                float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
                StringBuilder gaps = new StringBuilder();
                out.put(target.name(), usePercent(stage().getRoot(), stage().getWidth(), top, gaps));
                if (Boolean.getBoolean("res.print") && w >= 1920) {
                    System.out.println("GAPS " + w + " " + target.name() + gaps);
                }
                if (w == 1280 || w == 3840) {
                    List<String> clipped = clippedByPanes(stage().getRoot());
                    if (!clipped.isEmpty()) {
                        errors.add(target.name() + " clips at 1280x720: " + clipped.get(0));
                    }
                }
            } catch (RuntimeException | AssertionError e) {
                errors.add(target.name() + " at " + w + "x" + h + ": " + e);
            }
        }
        UiScale.setSystemScale(1f);
        return out;
    }

    @Test
    void mainScreensUseTheStageAt1080pAndDoNotClipAtTheSmokeSize() {
        List<String> errors = new ArrayList<>();
        Map<String, Integer> fhd = measure(1920, 1080, errors);
        Map<String, Integer> qhd = measure(2560, 1440, errors);
        measure(1280, 720, errors);
        if (Boolean.getBoolean("res.print")) {
            for (Map.Entry<String, Integer> e : fhd.entrySet()) {
                System.out.println(String.format(Locale.ROOT, "USAGE %-40s 1080p %3d%%  1440p %3d%%", e.getKey(),
                        e.getValue(), qhd.get(e.getKey())));
            }
        }
        for (Map.Entry<String, Integer> e : fhd.entrySet()) {
            if (e.getValue() < MIN_USE_PERCENT && !NOT_YET.containsKey(e.getKey())) {
                errors.add(e.getKey() + " uses " + e.getValue() + "% of a 1920x1080 stage (< " + MIN_USE_PERCENT + "%)");
            }
        }
        for (Map.Entry<String, Integer> e : qhd.entrySet()) {
            if (e.getValue() < MIN_USE_PERCENT_1440 && !NOT_YET_1440.containsKey(e.getKey())) {
                errors.add(e.getKey() + " uses " + e.getValue() + "% of a 2560x1440 stage (< " + MIN_USE_PERCENT_1440 + "%)");
            }
        }
        for (String known : NOT_YET_1440.keySet()) {
            if (qhd.getOrDefault(known, 0) >= MIN_USE_PERCENT_1440) {
                errors.add(known + " now passes at 1440p: remove it from NOT_YET_1440");
            }
        }
        for (String known : NOT_YET.keySet()) {
            if (fhd.getOrDefault(known, 0) >= MIN_USE_PERCENT) {
                errors.add(known + " now passes: remove it from NOT_YET");
            }
        }
        if (!errors.isEmpty()) {
            throw new AssertionError(errors.size() + " finding(s):\n" + String.join("\n", errors));
        }
    }

    /**
     * RES-05: a 3840x2160 window at 100%, 150% and 200% of the OS scale: Auto picks 2x at each, so the screens lay
     * out on the same 1920x1080 stage as 1080p (4K equals 1080p; only {@link UiScale#autoScale} differs).
     */
    @Test
    void fourKGetsTheFullHdLayoutAndEveryScreenFitsAndUsesIt() {
        List<String> errors = new ArrayList<>();
        for (float os : new float[] { 1f, 1.5f, 2f }) {
            UiScale.setSystemScale(os);
            org.junit.jupiter.api.Assertions.assertEquals(2f, UiScale.autoScale(os, 1f, 3840, 2160), "Auto at 4K, OS " + os);
        }
        for (float os : new float[] { 1f, 1.5f, 2f }) {
            Map<String, Integer> uhd = measure(3840, 2160, os, errors);
            org.junit.jupiter.api.Assertions.assertEquals(1920, UiScale.logicalWidth(), "logical width at 4K, OS " + os);
            if (Boolean.getBoolean("res.print")) {
                System.out.println("USAGE4K OS " + os + " " + uhd);
            }
            for (Map.Entry<String, Integer> e : uhd.entrySet()) {
                if (e.getValue() < MIN_USE_PERCENT_4K) {
                    errors.add(e.getKey() + " uses " + e.getValue() + "% of a 3840x2160 stage at 2x, OS " + os
                            + " (< " + MIN_USE_PERCENT_4K + "%)");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new AssertionError(errors.size() + " finding(s):\n" + String.join("\n", errors));
        }
    }
}
