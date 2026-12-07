package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-NIGHT: the four floodlight pylons of a ground that has the flag ({@link ViewFrame#floodlit()}), one at each
 * corner just outside the pitch: a mast with a bank of lamps on top. The masts stand by day; the lamp banks glow once
 * the lights are on ({@link NightLight}). Grounds without the flag draw nothing. Module {@code light} (off: nothing).
 * View only.
 */
public final class PylonPass extends EntitySystem implements DrawPass {

    private static final int MAST_RGB = 0x3A3F46;
    private static final int BANK_RGB = 0x20242A;
    /** Lamps in a bank (two rows of three). */
    static final int BANK_LAMPS = 6;

    private final ViewFrame view;
    private int drawn;
    private NightLight.State state;

    public PylonPass(ViewFrame view) {
        super(SystemPriority.DRAW_PYLONS);
        this.view = view;
    }

    @Override
    public void draw(FrameContext frame) {
        drawn = 0;
        state = null;
        PitchGeometry pitch = view.pitch();
        GraphicsQuality q = view.quality();
        if (!view.floodlit() || pitch == null || !q.on(LightPass.MODULE)) {
            return;
        }
        state = NightLight.at(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(), view.longitude(),
                true);
        drawn = 4;
        if (!view.draws()) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        batch.begin();
        for (int i = 0; i < 4; i++) {
            double wx = NightLight.pylonX(i, pitch.halfLength());
            double wy = NightLight.pylonY(i, pitch.halfWidth());
            float sx = Math.round((float) cam.screenX(wx, wy));
            float foot = Math.round((float) cam.screenY(wy, 0));
            float top = Math.round((float) cam.screenY(wy, NightLight.PYLON_HEIGHT_M));
            float scale = (float) cam.scale(wy) / 5f;
            float w = Math.max(1, Math.round(scale));
            ViewColors.set(batch, MAST_RGB, 1f);
            batch.draw(white, sx - w, foot, w * 2, Math.max(1, top - foot));
            float bw = Math.max(6, Math.round(7 * scale));
            float bh = Math.max(3, Math.round(4 * scale));
            ViewColors.set(batch, BANK_RGB, 1f);
            batch.draw(white, sx - bw / 2, top - 1, bw, bh);
            if (state.lightsOn()) {
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                float cell = bw / 3f;
                for (int k = 0; k < BANK_LAMPS; k++) {
                    ViewColors.set(batch, NightLight.LAMP_RGB, (float) state.lampFade());
                    batch.draw(white, sx - bw / 2 + (k % 3) * cell + 0.5f, top + (k / 3) * (bh / 2f), cell - 1,
                            Math.max(1, bh / 2f - 1));
                }
                ViewColors.set(batch, NightLight.LAMP_RGB, (float) (0.22 * state.lampFade())); // halo
                batch.draw(white, sx - bw, top - bh / 2, bw * 2, bh * 2);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            }
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** Pylons drawn (or counted headless) in the last frame: 4 on a ground with the flag, else 0. */
    public int pylonsDrawn() {
        return drawn;
    }

    /** The light state of the last frame (null when nothing was drawn). */
    public NightLight.State state() {
        return state;
    }
}
