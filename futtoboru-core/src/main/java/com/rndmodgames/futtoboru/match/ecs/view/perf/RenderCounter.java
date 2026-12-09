package com.rndmodgames.futtoboru.match.ecs.view.perf;

/** E-21k: running totals of what the viewer asked the GPU for (monotonic; the profile takes differences). */
public interface RenderCounter {

    /** GL draw calls (batch flushes that drew something). */
    long drawCalls();

    /** Texture binds. */
    long textureBinds();

    /** Vertices submitted. */
    long vertices();
}
