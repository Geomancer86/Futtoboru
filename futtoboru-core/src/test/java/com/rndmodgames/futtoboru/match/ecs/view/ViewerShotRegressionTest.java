package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.Deflater;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * E-21l screenshot regression of the match viewer. Four fixed seeded scenes (dry noon, rain, fog, snow) are rendered
 * twice into an offscreen {@link FrameBuffer} (960x540, fixed time step, no wall clock), then:
 * <ol>
 * <li>A/A: the two renders must be identical (proves the render is deterministic on this GL);</li>
 * <li>baseline: when a baseline exists for this GL renderer the render must match it within a tolerance. Baselines are
 * private (game art is not for this public repo, PRIVACY.md): they live in the gitignored
 * {@code viewer-shots/baseline/<renderer>/} at the repo root (override {@code -Dfuttoboru.shots.baseline=<dir>}),
 * created by running with {@code -Dfuttoboru.shots.update=true}. No baseline: the check is reported and skipped.</li>
 * </ol>
 * No GL (no display, no xvfb) skips the test with a message. Output PNGs go to {@code target/viewer-shots/}; tolerance
 * knobs {@code -Dfuttoboru.shots.channelTol} (default 8) and {@code -Dfuttoboru.shots.pixelTol} (default 0.005).
 * The same compare is available as {@code python tools/compare_shots.py <dirA> <dirB>}.
 */
@Tag("slow")
class ViewerShotRegressionTest {

    static final int W = 960;
    static final int H = 540;
    static final int FRAMES = 120;

    /** scene name -> surface ordinal and wetness (the weather comes from these, {@link ViewWeather}) */
    static final Map<String, double[]> SCENES = new LinkedHashMap<>();
    static {
        SCENES.put("dry-noon", new double[] { Surface.DRY.ordinal(), 0.0 });
        SCENES.put("rain", new double[] { Surface.WET.ordinal(), 0.65 });
        SCENES.put("fog", new double[] { Surface.WET.ordinal(), 0.20 });
        SCENES.put("snow", new double[] { Surface.FROZEN.ordinal(), 0.30 });
        SCENES.put("december-dusk", new double[] { Surface.WET.ordinal(), 0.20 });
        // VIEW-65: the same pitch in 1955 and 1965 (white ball, numbers, V-necks, concrete and cantilever stands)
        SCENES.put("era-1955-dusk", new double[] { Surface.WET.ordinal(), 0.20 });
        SCENES.put("era-1965-noon", new double[] { Surface.DRY.ordinal(), 0.0 });
        // VIEW-SHOTS-ERA: scenes that carry a real AtmosphereContext, so the era-gated effects are in a screenshot
        SCENES.put("era-1889-dec-dusk", new double[] { Surface.WET.ordinal(), 0.20 });
        SCENES.put("era-1895-gala", new double[] { Surface.DRY.ordinal(), 0.0 });
        SCENES.put("era-1965-noon-ctx", new double[] { Surface.DRY.ordinal(), 0.0 });
    }
    /** VIEW-SHOTS-ERA: the England context of each scene that has one (the era table is the shipped core one). */
    static final Map<String, AtmosphereContext> CONTEXTS = new LinkedHashMap<>();
    static {
        // 1890-12-20 (a Saturday), 15:00 kick-off: past the 1889 darkness law, the light goes during the match
        CONTEXTS.put("era-1889-dec-dusk", AtmosphereContext.plain(java.time.LocalDate.of(1890, 12, 20),
                java.time.LocalTime.of(15, 0), "england", "league"));
        // 1895-12-14 (a Saturday): a gala friendly with the lamp plan of an exhibition night (fireworks follow goals)
        CONTEXTS.put("era-1895-gala", new AtmosphereContext(java.time.LocalDate.of(1895, 12, 14),
                java.time.LocalTime.of(15, 0), "england", java.util.Set.of("friendly", "gala", "exhibition"), "deepdale",
                new com.rndmodgames.futtoboru.data.ExhibitionPlan("wells-light", 14, 800), "gala", "band-and-display"));
        CONTEXTS.put("era-1965-noon-ctx", AtmosphereContext.plain(java.time.LocalDate.of(1965, 4, 10),
                java.time.LocalTime.of(12, 0), "england", "league"));
    }
    /** VIEW-SHOTS-ERA: scenes drawn at a ground with its own stands (the ground id of the descriptor). */
    static final Map<String, String> GROUNDS = Map.of("era-1965-noon-ctx", "deepdale", "era-1895-gala", "deepdale");
    /** VIEW-65: scenes with a dated look; the others keep the 1888 one. */
    static final Map<String, EraLook> LOOKS = Map.of("era-1955-dusk",
            EraLook.at(java.time.LocalDate.of(1955, 12, 3), true, true), "era-1965-noon",
            EraLook.at(java.time.LocalDate.of(1965, 4, 10), true, true), "era-1965-noon-ctx",
            EraLook.at(java.time.LocalDate.of(1965, 4, 10), true, true));
    /** E-21i: scenes with a kick-off get the daylight grade; the others have no date and full light. */
    static final Map<String, LocalDateTime> KICK_OFFS = Map.of("december-dusk", LocalDateTime.of(1888, 12, 22, 16, 0),
            "era-1955-dusk", LocalDateTime.of(1955, 12, 3, 15, 0), "era-1889-dec-dusk",
            LocalDateTime.of(1890, 12, 20, 15, 0), "era-1895-gala", LocalDateTime.of(1895, 12, 14, 15, 0),
            "era-1965-noon-ctx", LocalDateTime.of(1965, 4, 10, 12, 0));

    @Test
    void scenesAreDeterministicAndMatchTheBaseline() throws IOException {
        File out = new File("target/viewer-shots");
        Renderer r = new Renderer(out);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("viewer shots");
        config.setWindowedMode(W, H);
        config.setInitialVisible(false);
        config.useVsync(false);
        try {
            new Lwjgl3Application(r, config);
        } catch (RuntimeException | Error t) {
            if (!r.started) {
                assumeTrue(false, "E-21l skipped: no GL context available (" + t + ")");
            }
            throw t;
        }
        if (r.failure != null) {
            throw new AssertionError("render failed", r.failure);
        }
        int channelTol = Integer.getInteger("futtoboru.shots.channelTol", 8);
        double pixelTol = Double.parseDouble(System.getProperty("futtoboru.shots.pixelTol", "0.005"));

        for (String scene : SCENES.keySet()) {
            ShotDiff aa = ShotDiff.of(new File(out, "run1/" + scene + ".png"), new File(out, "run2/" + scene + ".png"), 0);
            assertEquals(0.0, aa.share, "A/A: " + scene + " renders differently twice (max channel diff " + aa.worst + ")");
        }

        File baseDir = new File(System.getProperty("futtoboru.shots.baseline", "../viewer-shots/baseline"), r.rendererSlug);
        if (Boolean.getBoolean("futtoboru.shots.update")) {
            Files.createDirectories(baseDir.toPath());
            for (String scene : SCENES.keySet()) {
                Files.copy(new File(out, "run1/" + scene + ".png").toPath(), new File(baseDir, scene + ".png").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            }
            System.out.println("[shots] baselines written to " + baseDir.getAbsolutePath());
            return;
        }
        File[] have = baseDir.listFiles((d, n) -> n.endsWith(".png"));
        assumeTrue(have != null && have.length > 0, "E-21l: A/A passed; no baseline for renderer '" + r.rendererSlug
                + "' in " + baseDir.getAbsolutePath() + " (refresh with -Dfuttoboru.shots.update=true, docs/BUILD.md)");
        for (String scene : SCENES.keySet()) {
            File base = new File(baseDir, scene + ".png");
            if (!base.exists()) { // a scene added after the baselines were made: A/A only until they are refreshed
                System.out.println("[shots] no baseline yet for " + scene + "; A/A passed");
                continue;
            }
            ShotDiff d = ShotDiff.of(new File(out, "run1/" + scene + ".png"), base, channelTol);
            assertTrue(d.share <= pixelTol, scene + ": " + (d.share * 100) + "% of pixels differ from the baseline (max channel "
                    + d.worst + "); compare run1/" + scene + ".png with " + base.getPath());
        }
    }

    /** Renders every scene twice inside the GL application's create(), then exits. */
    static final class Renderer extends ApplicationAdapter {
        final File out;
        volatile boolean started;
        volatile Throwable failure;
        volatile String rendererSlug = "unknown";

        Renderer(File out) {
            this.out = out;
        }

        @Override
        public void create() {
            started = true;
            try {
                String name = Gdx.gl.glGetString(GL20.GL_RENDERER);
                rendererSlug = (name == null ? "unknown" : name).toLowerCase().replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "");
                if (rendererSlug.length() > 60) {
                    rendererSlug = rendererSlug.substring(0, 60);
                }
                for (String run : new String[] { "run1", "run2" }) {
                    for (Map.Entry<String, double[]> e : SCENES.entrySet()) {
                        File f = new File(out, run + "/" + e.getKey() + ".png");
                        f.getParentFile().mkdirs();
                        render(e.getKey(), Surface.values()[(int) e.getValue()[0]], e.getValue()[1], KICK_OFFS.get(e.getKey()), LOOKS.getOrDefault(e.getKey(), EraLook.VICTORIAN), f);
                    }
                }
            } catch (Throwable t) {
                failure = t;
            } finally {
                Gdx.app.exit();
            }
        }

        private void render(String scene, Surface surface, double wetness, LocalDateTime kickOff, EraLook look, File file) {
            long seed = 1888L;
            PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
            MatchWorld world = new MatchWorld(new PhysicsParams(), new UniformPitch(surface, wetness),
                    RandomSource.seeded(seed).fork("match:viewer-shot"));
            MatchSystems.installSimulation(world);
            BodySpawner.spawnDefault(world, pitch);
            BallComponent ball = BallComponent.atRest(0, 0, world.params().ballDryMassKg);
            world.spawn(SpawnRole.BALL).add(ball);
            for (int i = 0; i < 3; i++) {
                world.spawn(SpawnRole.OFFICIAL);
            }
            world.engine().getSystem(BallSystem.class).physics().kick(ball, ball.massKg * 12.0, Math.toRadians(20),
                    Math.toRadians(10), 0);

            GraphicsQuality quality = GraphicsQuality.load();
            quality.select(GraphicsQuality.HIGH);
            ViewFrame frame = new ViewFrame(quality);
            frame.setPitch(pitch, PitchArt.Style.of1888(), seed);
            frame.setSprites(new IndexActorSprites(IndexActorSprites.DEFAULT_SEASON, "preston-north-end", "accrington"));
            frame.setCrowdSize(4000);
            frame.setEraLook(look);
            frame.setDaylight(kickOff, Double.NaN, Double.NaN);
            String ground = GROUNDS.get(scene);
            if (ground != null) {
                frame.setStands(GroundStands.shared().layout(ground));
            }
            SpriteBatch batch = new SpriteBatch(4000);
            frame.setBatch(batch);
            MatchViewer viewer = new MatchViewer(world, frame, new ViewerClock(world.tickSeconds(), 16, 60, 1.0, () -> 0L),
                    new StandInPlayers(world, pitch.halfLength(), pitch.halfWidth()));
            AtmosphereContext ctx = CONTEXTS.get(scene);
            if (ctx != null) {
                viewer.setAtmosphere(ctx, com.rndmodgames.futtoboru.system.data.GameData.loadDefault().atmosphere());
            }
            viewer.view().viewCamera().setMagnification(2);
            viewer.view().viewCamera().resize(W, H);
            FrameBuffer fbo = new FrameBuffer(Pixmap.Format.RGBA8888, W, H, false);
            try {
                fbo.begin();
                for (int i = 0; i < FRAMES; i++) {
                    Gdx.gl.glViewport(0, 0, W, H);
                    ViewColors.clear(ArtMath.INK);
                    viewer.frame(1.0 / 60);
                }
                byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, W, H, true);
                fbo.end();
                for (int i = 3; i < pixels.length; i += 4) {
                    pixels[i] = (byte) 255;
                }
                Pixmap pm = new Pixmap(W, H, Pixmap.Format.RGBA8888);
                BufferUtils.copy(pixels, 0, pm.getPixels(), pixels.length);
                PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pm, Deflater.BEST_COMPRESSION, false);
                pm.dispose();
            } finally {
                fbo.dispose();
                viewer.dispose();
                batch.dispose();
            }
        }
    }
}
