package com.rndmodgames.futtoboru.match.ecs.view.perf;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.system.Log;

/**
 * E-21k: the viewer benchmark on a real GL (manual runs; the real draw-call numbers come from the libGDX
 * {@code GLProfiler}). Runs {@code futtoboru.bench.warmup} (default 120) plus {@code futtoboru.bench.frames} (default
 * 1200) scripted frames of {@link ViewerBenchmark}, one per render call, logs the {@link FrameProfile#report()} and
 * exits. Launch from a desktop launcher with {@code new Lwjgl3Application(new ViewerBenchmarkApp(), config)}; vsync
 * off for honest frame times.
 */
public final class ViewerBenchmarkApp extends ApplicationAdapter {

    private ViewerBenchmark bench;
    private GlCounters gl;
    private SpriteBatch batch;
    private int warmup;
    private int frames;
    private int done;

    @Override
    public void create() {
        warmup = Integer.getInteger("futtoboru.bench.warmup", 120);
        frames = Integer.getInteger("futtoboru.bench.frames", 1200);
        gl = new GlCounters();
        batch = new SpriteBatch(BatchCounts.BATCH_SPRITES);
        bench = new ViewerBenchmark(ViewerBenchmark.SEED, batch, gl, new IndexActorSprites(),
                Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
    }

    @Override
    public void render() {
        com.badlogic.gdx.utils.ScreenUtils.clear(0.1f, 0.1f, 0.12f, 1f);
        if (done == warmup) {
            bench.profile().reset();
        }
        bench.step(warmup + frames);
        done++;
        if (done == warmup + frames) {
            Log.info(Log.ENGINE_MATCH, "ViewerBenchmarkApp", "viewer benchmark (real GL)\n" + bench.profile().report());
            Gdx.app.exit();
        }
    }

    @Override
    public void dispose() {
        if (bench != null) {
            bench.dispose();
        }
        if (gl != null) {
            gl.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
    }
}
