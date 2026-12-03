package com.rndmodgames.futtoboru.match.ecs.view;

import java.nio.IntBuffer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.Disposable;
import com.rndmodgames.futtoboru.system.Log;

/**
 * FUT-03 C-04: the light map, the first frame buffer of the viewer. A small texture (the {@code resolution} share of
 * the view) is cleared to the ambient light of the moment, every light of the {@link ViewLights} list is added to it as
 * a soft pool on the ground, and the result is multiplied over the frame ({@link LightPass}), so one map lights the
 * ground, the men and the crowd alike. If the buffer cannot be made (an old driver, a software renderer) the failure is
 * remembered in {@link #failed()}, the pass draws today's flat dusk wash instead, and the Settings screen says so.
 * Every GL call is guarded: with no GL context (tests) {@link #ready} is simply false and nothing is marked failed.
 */
public final class LightMap implements Disposable {

    private static volatile boolean failed;

    /** Height of a ground pool as a share of its width: the ground is seen at a slant. placeholder */
    static final float POOL_FLATTEN = 0.5f;

    private FrameBuffer buffer;
    private TextureRegion region;
    private int width;
    private int height;
    private final IntBuffer viewport = BufferUtils.newIntBuffer(16);

    /** True when a map could not be made on this machine (since the game started): the look falls back to the wash. */
    public static boolean failed() {
        return failed;
    }

    /** Test seam: forces or clears the failure flag. */
    static void setFailed(boolean value) {
        failed = value;
    }

    /** Pixel size of a map for a view of {@code orthoW x orthoH} art pixels at a {@code resolution} share, at least 8. */
    static int[] size(double orthoW, double orthoH, double resolution) {
        double r = Math.max(0.05, Math.min(1, resolution));
        return new int[] { Math.max(8, (int) Math.round(orthoW * r)), Math.max(8, (int) Math.round(orthoH * r)) };
    }

    /** Whether a map of this size exists (made now if needed); false with no GL context or after a failure. */
    boolean ready(int w, int h) {
        if (failed || Gdx.gl == null || Gdx.graphics == null) {
            return false;
        }
        if (buffer != null && w == width && h == height) {
            return true;
        }
        dispose();
        try {
            buffer = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, false);
            buffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            region = new TextureRegion(buffer.getColorBufferTexture());
            region.flip(false, true);
            width = w;
            height = h;
            return true;
        } catch (RuntimeException e) {
            fail("cannot make a " + w + "x" + h + " frame buffer (" + e.getMessage() + ")");
            return false;
        }
    }

    /**
     * GFX-FALLBACK: remembers that maps do not work here, frees the buffer and says so once in the log (a warning, not
     * an error: the wash is a normal look, and the Settings screen shows Lighting as reduced).
     */
    void fail(String why) {
        if (!failed) {
            Log.warn(Log.ENGINE_MATCH, "LightMap", "light map off, the flat dusk wash instead: " + why);
        }
        failed = true;
        dispose();
    }

    /**
     * Builds the map and multiplies it over the frame; the batch must be idle. Ambient is the colour of the unlit
     * ground (1 = full daylight).
     */
    void draw(ViewFrame view, ViewLights lights, float ambR, float ambG, float ambB) {
        ViewCamera cam = view.viewCamera();
        Batch batch = view.batch();
        TextureRegion disc = view.art().look(VfxCatalog.Look.DOT);
        double seconds = view.viewSeconds();
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, viewport);
        int vx = viewport.get(0);
        int vy = viewport.get(1);
        int vw = viewport.get(2);
        int vh = viewport.get(3);
        try {
            buffer.begin();
            ViewColors.clear(ambR, ambG, ambB);
            batch.begin();
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            for (int i = 0; i < lights.size(); i++) {
                double y = lights.get(i, 1);
                float w = (float) (2 * lights.get(i, 2) * cam.scale(y));
                float h = w * POOL_FLATTEN;
                float cx = (float) cam.screenX(lights.get(i, 0), y);
                float cy = (float) cam.screenY(y, 0);
                float k = lights.get(i, 6) * lights.wave(i, seconds);
                batch.setColor(lights.get(i, 3), lights.get(i, 4), lights.get(i, 5), k);
                batch.draw(disc, cx - w / 2, cy - h / 2, w, h);
            }
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            ViewColors.white(batch);
            batch.end();
        } finally {
            buffer.end(vx, vy, vw, vh);
        }
        batch.begin();
        batch.setBlendFunction(GL20.GL_DST_COLOR, GL20.GL_ZERO);
        ViewColors.white(batch);
        batch.draw(region, 0, 0, (float) cam.orthoWidth(), (float) cam.orthoHeight());
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.end();
    }

    @Override
    public void dispose() {
        if (buffer != null) {
            try {
                buffer.dispose();
            } catch (RuntimeException e) {
                // the context may already be gone; nothing to free
            }
            buffer = null;
            region = null;
        }
    }
}
