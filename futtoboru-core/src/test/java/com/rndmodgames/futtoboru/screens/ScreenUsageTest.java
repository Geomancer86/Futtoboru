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

    /** NOT_YET screens whose usage moves between runs (76-82%): not held to "now passes" until RES-02 makes them steady */
    static final java.util.Set<String> UNSTEADY = java.util.Set.of("menu squad");

    /** screens not yet at 80% at 1920x1080 (left to their own cards); shrink-only */
    static final Map<String, String> NOT_YET = Map.ofEntries(
            Map.entry("PLAYER_DETAIL", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("match hub", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("match result with ticker", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu authority", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu candidates", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu club_info", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu committee", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu competitions", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu history", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu squad", "RES-01 merge: 76-82% at 1920x1080 (borderline, after UXP-02); RES-02"),
            Map.entry("menu match_history", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu registrations", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu staff_overview_menu", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("menu training", "RES-01: under 80% of 1920x1080 on 10 Dec"),
            Map.entry("team sheet", "RES-01: under 80% of 1920x1080 on 10 Dec"));

    private static final Set<String> EXTRA = Set.of("match hub", "match result with ticker", "team sheet",
            GameScreenId.PLAYER_DETAIL.name(), GameScreenId.LEAGUE_DETAIL.name(), GameScreenId.TACTICS.name());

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
                if (Boolean.getBoolean("res.print") && w == 1920) {
                    System.out.println("GAPS " + target.name() + gaps);
                }
                if (w == 1280) {
                    List<String> clipped = clippedByPanes(stage().getRoot());
                    if (!clipped.isEmpty()) {
                        errors.add(target.name() + " clips at 1280x720: " + clipped.get(0));
                    }
                }
            } catch (RuntimeException | AssertionError e) {
                errors.add(target.name() + " at " + w + "x" + h + ": " + e);
            }
        }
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
        for (String known : NOT_YET.keySet()) {
            if (UNSTEADY.contains(known)) {
                continue; // measures either side of the bar between runs: RES-02 makes it steady, then drops it here
            }
            if (fhd.getOrDefault(known, 0) >= MIN_USE_PERCENT) {
                errors.add(known + " now passes: remove it from NOT_YET");
            }
        }
        if (!errors.isEmpty()) {
            throw new AssertionError(errors.size() + " finding(s):\n" + String.join("\n", errors));
        }
    }
}
