package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.view.perf.BatchCounts;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.MatchGraphics;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * GFX-FALLBACK: every visual knob of {@code gfx/quality.json} at every quality tier, with each player switch off, the
 * master switch off, the {@code -Dfuttoboru.gfx.off} kill flag and a light map that cannot be made, builds and draws
 * every pass through a counting batch under {@link NoGl} (GL calls answer 0): no exception, no error line in the log,
 * and each knob takes its plain path.
 */
@Tag("slow")
class GfxFallbackTest {

    private static final int FRAMES = 20;
    private final List<String> errors = new ArrayList<>();
    private Application previousApp;
    private final Log.ErrorListener listener = (category, tag, message, error) -> errors
            .add(tag + ": " + message + (error != null ? " " + error : ""));

    @BeforeEach
    void install() {
        NoGl.install();
        previousApp = Gdx.app;
        LightMap.setFailed(false);
        Log.addErrorListener(listener);
    }

    @AfterEach
    void uninstall() {
        Gdx.app = previousApp;
        Log.removeErrorListener(listener);
        LightMap.setFailed(false);
        NoGl.uninstall();
    }

    private static String shippedJson() {
        try (InputStream in = GraphicsQuality.class.getClassLoader().getResourceAsStream(GraphicsQuality.PATH)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A winter dusk, wet and misty, at an exhibition match: every optional effect has a reason to draw. */
    private static MatchViewer dusk(GraphicsQuality quality, BatchCounts counts) {
        MatchWorld w = ViewPassesTest.world();
        ViewFrame frame = new ViewFrame(quality);
        frame.setBatch(counts.batch());
        frame.setDaylight(LocalDateTime.of(1888, 12, 22, 16, 10), 53.76, -2.70);
        frame.setWetness(PitchConditions.RAIN);
        frame.setSurface(Surface.MUDDY);
        frame.setWind(3, 1);
        frame.setCrowdSize(6000);
        frame.setCrowdMood(0.8);
        frame.setExhibition(true);
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L),
                new StandInPlayers(w, frame.pitch().halfLength(), frame.pitch().halfWidth()));
        v.view().viewCamera().resize(1280, 720);
        return v;
    }

    private void runs(GraphicsQuality quality, String what) {
        BatchCounts counts = new BatchCounts();
        MatchViewer v = dusk(quality, counts);
        try {
            for (int i = 0; i < FRAMES; i++) {
                v.frame(1.0 / 60);
            }
        } catch (RuntimeException e) {
            throw new AssertionError(what + ": a pass threw", e);
        } finally {
            v.view().disposeArt();
        }
        assertTrue(errors.isEmpty(), what + ": error lines " + errors);
        assertTrue(counts.drawCalls() > 0, what + ": the plain look still draws");
    }

    @Test
    void everyTierDrawsWithEverySwitchOn() {
        for (String level : GraphicsQuality.QUALITIES) {
            GraphicsQuality q = GraphicsQuality.parse(shippedJson(), false);
            q.select(level);
            runs(q, level);
        }
    }

    @Test
    void everyTierDrawsWithEachPlayerSwitchOff() {
        for (String level : GraphicsQuality.QUALITIES) {
            for (String id : MatchGraphics.SWITCHES) {
                GraphicsQuality q = GraphicsQuality.parse(shippedJson(), false);
                q.select(level);
                for (String module : MatchGraphics.modules(id)) {
                    q.switches().setModule(module, false);
                    assertFalse(q.on(module), module);
                }
                runs(q, level + " without " + id);
            }
        }
    }

    @Test
    void everyTierDrawsWithEachModuleOffAndTheMasterOff() {
        for (String level : GraphicsQuality.QUALITIES) {
            GraphicsQuality base = GraphicsQuality.parse(shippedJson(), false);
            for (String module : base.modules()) {
                GraphicsQuality q = GraphicsQuality.parse(shippedJson(), false);
                q.select(level);
                q.switches().setModule(module, false);
                runs(q, level + " without module " + module);
            }
            GraphicsQuality master = GraphicsQuality.parse(shippedJson(), false);
            master.select(level);
            master.switches().setMaster(false);
            runs(master, level + " master off");
        }
    }

    @Test
    void theKillFlagTurnsEveryModuleOffAndStillDraws() {
        GraphicsQuality q = GraphicsQuality.parse(shippedJson(), true);
        for (String module : q.modules()) {
            assertFalse(q.on(module), module);
        }
        runs(q, "-Dfuttoboru.gfx.off");
    }

    @Test
    void aLightMapThatCannotBeMadeFallsBackToTheWash() {
        for (String level : GraphicsQuality.QUALITIES) {
            LightMap.setFailed(false);
            GraphicsQuality q = GraphicsQuality.parse(shippedJson(), false);
            q.select(level);
            BatchCounts counts = new BatchCounts();
            MatchViewer v = dusk(q, counts);
            try {
                for (int i = 0; i < FRAMES; i++) {
                    v.frame(1.0 / 60);
                }
                LightPass light = v.world().engine().getSystem(LightPass.class);
                assertTrue(light.alpha() > 0, level + ": the December dusk grades the frame");
                // the GL stub completes no frame buffer: the map is never drawn, the flat wash is
                assertFalse(light.mapDrawn(), level + ": no light map under the stub");
                boolean wantsMap = q.knob(LightPass.MODULE, LightPass.MAP_KNOB) >= 1;
                if (wantsMap) {
                    assertTrue(light.lights().size() > 0, level + ": the exhibition lamps light the map");
                }
                assertEquals(wantsMap, LightMap.failed(), level + ": failure is remembered only when a map was tried");
            } finally {
                v.view().disposeArt();
            }
            assertTrue(errors.isEmpty(), level + ": error lines " + errors);
        }
    }

    /** A GL whose frame buffers complete, but which fails the first call of a map's draw (the viewport read). */
    private static GL20 brokenDrawGl() {
        return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("glCheckFramebufferStatus".equals(name)) {
                        return GL20.GL_FRAMEBUFFER_COMPLETE;
                    }
                    if ("glGetIntegerv".equals(name) && (Integer) args[0] == GL20.GL_VIEWPORT) {
                        throw new IllegalStateException("viewport read failed");
                    }
                    return nothing(method.getReturnType());
                });
    }

    /** The "nothing" answer of a stub method: false, zero, "" or null. */
    private static Object nothing(Class<?> type) {
        if (type == boolean.class) {
            return Boolean.FALSE;
        }
        if (type == int.class) {
            return Integer.valueOf(0);
        }
        if (type == long.class) {
            return Long.valueOf(0L);
        }
        if (type == float.class) {
            return Float.valueOf(0f);
        }
        return type == String.class ? "" : null;
    }

    /** An application with nothing behind it: frame buffers and textures only key their managed lists by it. */
    private static Application noApp() {
        return (Application) Proxy.newProxyInstance(Application.class.getClassLoader(),
                new Class<?>[] { Application.class }, (proxy, method, args) -> {
                    switch (method.getName()) {
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == args[0];
                    case "toString":
                        return "noApp";
                    default:
                        return nothing(method.getReturnType());
                    }
                });
    }

    @Test
    void aLightMapThatBreaksWhileDrawingFallsBackOnceAndStaysQuiet() {
        previousApp = Gdx.app;
        GL20 broken = brokenDrawGl();
        Gdx.gl = broken;
        Gdx.gl20 = broken;
        Gdx.app = noApp();
        LightMap probe = new LightMap();
        assertTrue(probe.ready(16, 16), "this GL makes frame buffers, so the map is tried and breaks in draw");
        probe.dispose();
        GraphicsQuality q = GraphicsQuality.parse(shippedJson(), false);
        q.select(GraphicsQuality.HIGH);
        BatchCounts counts = new BatchCounts();
        MatchViewer v = dusk(q, counts);
        try {
            LightPass light = v.world().engine().getSystem(LightPass.class);
            for (int i = 0; i < FRAMES; i++) {
                v.frame(1.0 / 60);
                assertFalse(light.mapDrawn(), "frame " + i + ": the wash, never a half-drawn map");
            }
            assertTrue(LightMap.failed(), "the failed draw is remembered: no retry every frame");
            assertTrue(light.alpha() > 0);
        } finally {
            v.view().disposeArt();
        }
        assertTrue(errors.isEmpty(), "error lines " + errors);
    }
}
