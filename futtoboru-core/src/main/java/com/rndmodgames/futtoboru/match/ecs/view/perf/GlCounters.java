package com.rndmodgames.futtoboru.match.ecs.view.perf;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.profiling.GLProfiler;

/** E-21k: the real GL numbers (libGDX {@link GLProfiler}) for manual runs; needs a live GL context. */
public final class GlCounters implements RenderCounter {

    private final GLProfiler profiler;

    /** Enables the profiler on the current graphics; {@link #dispose()} switches it off. */
    public GlCounters() {
        profiler = new GLProfiler(Gdx.graphics);
        profiler.enable();
    }

    @Override
    public long drawCalls() {
        return profiler.getDrawCalls();
    }

    @Override
    public long textureBinds() {
        return profiler.getTextureBindings();
    }

    @Override
    public long vertices() {
        return (long) profiler.getVertexCount().total;
    }

    public void dispose() {
        profiler.disable();
    }
}
