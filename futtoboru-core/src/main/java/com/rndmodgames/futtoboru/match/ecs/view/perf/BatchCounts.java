package com.rndmodgames.futtoboru.match.ecs.view.perf;

import java.lang.reflect.Proxy;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * E-21k: a {@link Batch} that draws nothing and counts what a {@code SpriteBatch} would send, so the benchmark runs
 * without a GPU (headless, {@code NoGl}). Estimates, by the SpriteBatch rules: one draw call per flush (a texture
 * change, {@code flush}, {@code end}, a blend / shader / matrix change while drawing, or a full 4000-sprite buffer);
 * one texture bind per draw call; 4 vertices per sprite. A real GL run reads {@link GlCounters} instead.
 */
public final class BatchCounts implements RenderCounter {

    /** SpriteBatch default size */
    public static final int BATCH_SPRITES = 4000;

    private final Object noTexture = new Object();
    private Object last = noTexture;
    private int pending;
    private long calls;
    private long sprites;
    private long switches;

    private final Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(),
            new Class<?>[] { Batch.class }, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "draw" -> onDraw(args);
                    case "flush", "end", "setBlendFunction", "setBlendFunctionSeparate", "setShader",
                            "setProjectionMatrix", "setTransformMatrix" -> flush();
                    case "begin" -> last = noTexture;
                    default -> {
                    }
                }
                Class<?> type = method.getReturnType();
                if (type == boolean.class) {
                    return false;
                }
                if (type == float.class) {
                    return 0f;
                }
                if (type == int.class) {
                    return 0;
                }
                return null;
            });

    /** The batch to give the {@code ViewFrame}. */
    public Batch batch() {
        return batch;
    }

    private void onDraw(Object[] args) {
        if (args == null || args.length == 0) {
            return;
        }
        Object tex = args[0] instanceof TextureRegion r ? r.getTexture() : args[0];
        if (!(tex instanceof Texture)) {
            return;
        }
        int n = 1;
        if (args.length == 4 && args[1] instanceof float[] && args[3] instanceof Integer count) {
            n = Math.max(1, count / 20);
        }
        if (tex != last) {
            switches++;
            flush();
            last = tex;
        }
        pending += n;
        sprites += n;
        while (pending >= BATCH_SPRITES) {
            calls++;
            pending -= BATCH_SPRITES;
        }
    }

    private void flush() {
        if (pending > 0) {
            calls++;
            pending = 0;
        }
    }

    @Override
    public long drawCalls() {
        return calls + (pending > 0 ? 1 : 0);
    }

    @Override
    public long textureBinds() {
        return drawCalls();
    }

    @Override
    public long vertices() {
        return sprites * 4;
    }

    public long sprites() {
        return sprites;
    }

    public long textureSwitches() {
        return switches;
    }
}
