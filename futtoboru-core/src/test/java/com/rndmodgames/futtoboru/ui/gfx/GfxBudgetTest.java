package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.view.perf.FrameProfile;

/** FUT-03 C-15: no unread knobs, a budget per quality tier, and no new use of the cosmetic random source. */
@Tag("slow") // D111: 2.2 s, over the 2 s of a per-merge test
class GfxBudgetTest {

    private static final Path MAIN = Paths.get("src", "main", "java");

    private static List<String> sources() throws IOException {
        List<String> all = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (!f.getFileName().toString().equals("GraphicsQuality.java")) {
                    all.add(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
                }
            }
        }
        return all;
    }

    @Test
    void everyKnobOfTheShippedFileIsReadBySomePass() throws IOException {
        GraphicsQuality q = GraphicsQuality.load();
        List<String> sources = sources();
        List<String> unread = new ArrayList<>();
        for (String module : q.modules()) {
            for (String knob : q.knobs(module)) {
                if (knob.equals(GraphicsQuality.ON)) {
                    continue; // read by GraphicsQuality.on for every module
                }
                boolean read = false;
                for (String src : sources) {
                    // a pass names its module as a string constant and its knob as a string or a ticks() call
                    boolean mentionsModule = src.contains("\"" + module + "\"");
                    boolean readsKnob = knob.equals(GraphicsQuality.TICKS) ? src.contains(".ticks(")
                            : src.contains("\"" + knob + "\"");
                    read |= mentionsModule && readsKnob;
                }
                if (!read) {
                    unread.add(module + "." + knob);
                }
            }
        }
        assertTrue(unread.isEmpty(), "knobs nobody reads (wire or delete): " + unread);
    }

    @Test
    void theBudgetGrowsWithTheQualityLevel() {
        GraphicsQuality q = GraphicsQuality.load();
        float[] expected = { 0f, 0.5f, 1.5f, 3f };
        for (int i = 0; i < GraphicsQuality.QUALITIES.size(); i++) {
            q.select(GraphicsQuality.QUALITIES.get(i));
            assertEquals(expected[i], q.budgetMs(), 1e-6, GraphicsQuality.QUALITIES.get(i));
        }
        // low draws no particles, so its +0 ms is real
        q.select(GraphicsQuality.LOW);
        assertFalse(q.on("particles"));
    }

    @Test
    void theProfileHoldsTheEffectsGroupToTheTierBudget() {
        assertEquals(FrameProfile.EFFECTS, FrameProfile.groupOf("ParticlePass"));
        assertEquals(FrameProfile.EFFECTS, FrameProfile.groupOf("ParticlePass.Emissive"));
        long[] now = { 0 };
        FrameProfile profile = new FrameProfile(() -> now[0]);
        profile.begin("fx", FrameProfile.EFFECTS);
        now[0] += 1_000_000; // 1 ms
        profile.end();
        profile.frameDone();
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.MEDIUM);
        assertFalse(profile.effectsWithinBudget(q), "1 ms is over medium's 0.5");
        q.select(GraphicsQuality.HIGH);
        assertTrue(profile.effectsWithinBudget(q));
    }

    @Test
    void theCosmeticRandomIsNotUsedByAnyNewEffect() throws IOException {
        // C-15 rule 1: new effects are functions of (seed, tick, viewSeconds); only these two old users may call it
        Set<String> allowed = Set.of("WeatherPass.java", "SkylinePass.java", "ViewFrame.java");
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String name = f.getFileName().toString();
                if (!allowed.contains(name)
                        && new String(Files.readAllBytes(f), StandardCharsets.UTF_8).contains(".cosmetic()")) {
                    offenders.add(name);
                }
            }
        }
        assertTrue(offenders.isEmpty(), "view.cosmetic() in " + offenders);
    }
}
