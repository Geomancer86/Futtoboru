package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * The dusk grade (E-21i, module 11, quality module {@code light}): one flat wash over the whole frame, after the
 * weather and fog, whose strength is {@link LightGrade#alpha} of the kick-off, the match clock and the ground's
 * latitude, dimmed further by the overcast and fog of {@link ViewWeather}. A winter match ends in the gloom; an early
 * season afternoon stays bright. No lamps: there were no floodlights in the 1888 era. View state only; never a seed.
 */
public final class LightPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "light";

    private final ViewFrame view;
    private float alpha;

    public LightPass(ViewFrame view) {
        super(SystemPriority.DRAW_GRADE);
        this.view = view;
    }

    @Override
    public void draw(FrameContext frame) {
        GraphicsQuality q = view.quality();
        alpha = 0;
        if (!q.on(MODULE) || view.kickOff() == null) {
            return;
        }
        ViewWeather.Kind kind = q.on(WeatherPass.MODULE) ? ViewWeather.of(view.wetness(), view.surface())
                : ViewWeather.Kind.CLEAR;
        double fog = q.on(FogPass.MODULE) ? ViewWeather.fog(view.wetness(), view.surface()) : 0;
        alpha = (float) LightGrade.alpha(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                view.longitude(), LightGrade.weatherDim(kind, fog));
        if (!view.draws() || alpha <= 0) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        Batch batch = view.batch();
        batch.begin();
        ViewColors.set(batch, LightGrade.DUSK_RGB, alpha);
        batch.draw(view.art().white(), 0, 0, (float) cam.orthoWidth(), (float) cam.orthoHeight());
        ViewColors.white(batch);
        batch.end();
    }

    /** Alpha of the dusk wash in the last frame (also headless). */
    public float alpha() {
        return alpha;
    }
}
