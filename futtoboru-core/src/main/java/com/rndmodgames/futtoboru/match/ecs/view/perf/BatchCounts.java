package com.rndmodgames.futtoboru.match.ecs.view.perf;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.Matrix4;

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

    /**
     * VIEW-PERF: a plain class, not a reflection proxy, so a draw costs a call and allocates nothing (a proxy boxed
     * every float and built an argument array per draw, which swamped the allocation and time numbers of the viewer
     * budget test). Counts exactly as the proxy did.
     */
    private final Batch batch = new CountingBatch();

    private final class CountingBatch implements Batch {
        private final Matrix4 projection = new Matrix4();
        private final Matrix4 transform = new Matrix4();

        @Override
        public void begin() {
            last = noTexture;
        }

        @Override
        public void end() {
            flush();
        }

        @Override
        public void setColor(Color tint) {
            // the proxy kept no colour; nothing reads it back
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            // as above
        }

        @Override
        public Color getColor() {
            return null; // as the proxy: no colour is kept
        }

        @Override
        public void setPackedColor(float packedColor) {
            // as above
        }

        @Override
        public float getPackedColor() {
            return 0f;
        }

        @Override
        public void draw(Texture texture, float x, float y, float originX, float originY, float width, float height,
                float scaleX, float scaleY, float rotation, int srcX, int srcY, int srcWidth, int srcHeight,
                boolean flipX, boolean flipY) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height, int srcX, int srcY,
                int srcWidth, int srcHeight, boolean flipX, boolean flipY) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float x, float y, int srcX, int srcY, int srcWidth, int srcHeight) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height, float u, float v, float u2,
                float v2) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float x, float y) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height) {
            onDraw(texture, 1);
        }

        @Override
        public void draw(Texture texture, float[] spriteVertices, int offset, int count) {
            onDraw(texture, Math.max(1, count / 20));
        }

        @Override
        public void draw(TextureRegion region, float x, float y) {
            onDraw(region == null ? null : region.getTexture(), 1);
        }

        @Override
        public void draw(TextureRegion region, float x, float y, float width, float height) {
            onDraw(region == null ? null : region.getTexture(), 1);
        }

        @Override
        public void draw(TextureRegion region, float x, float y, float originX, float originY, float width,
                float height, float scaleX, float scaleY, float rotation) {
            onDraw(region == null ? null : region.getTexture(), 1);
        }

        @Override
        public void draw(TextureRegion region, float x, float y, float originX, float originY, float width,
                float height, float scaleX, float scaleY, float rotation, boolean clockwise) {
            onDraw(region == null ? null : region.getTexture(), 1);
        }

        @Override
        public void draw(TextureRegion region, float width, float height, Affine2 transform) {
            onDraw(region == null ? null : region.getTexture(), 1);
        }

        @Override
        public void flush() {
            BatchCounts.this.flush();
        }

        @Override
        public void disableBlending() {
            // the proxy did not flush here
        }

        @Override
        public void enableBlending() {
            // as above
        }

        @Override
        public void setBlendFunction(int srcFunc, int dstFunc) {
            BatchCounts.this.flush();
        }

        @Override
        public void setBlendFunctionSeparate(int srcFuncColor, int dstFuncColor, int srcFuncAlpha,
                int dstFuncAlpha) {
            BatchCounts.this.flush();
        }

        @Override
        public int getBlendSrcFunc() {
            return 0;
        }

        @Override
        public int getBlendDstFunc() {
            return 0;
        }

        @Override
        public int getBlendSrcFuncAlpha() {
            return 0;
        }

        @Override
        public int getBlendDstFuncAlpha() {
            return 0;
        }

        @Override
        public Matrix4 getProjectionMatrix() {
            return projection;
        }

        @Override
        public Matrix4 getTransformMatrix() {
            return transform;
        }

        @Override
        public void setProjectionMatrix(Matrix4 projection) {
            BatchCounts.this.flush();
        }

        @Override
        public void setTransformMatrix(Matrix4 transform) {
            BatchCounts.this.flush();
        }

        @Override
        public void setShader(ShaderProgram shader) {
            BatchCounts.this.flush();
        }

        @Override
        public ShaderProgram getShader() {
            return null;
        }

        @Override
        public boolean isBlendingEnabled() {
            return false;
        }

        @Override
        public boolean isDrawing() {
            return false;
        }

        @Override
        public void dispose() {
            // nothing held
        }
    }

    /** The batch to give the {@code ViewFrame}. */
    public Batch batch() {
        return batch;
    }

    private void onDraw(Texture tex, int n) {
        if (tex == null) {
            return;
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
