package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;

/** C-14: the brief flash in the mouth of the goal that scored ({@link ViewJuice}), over the dusk grade. View only. */
public final class FlashPass extends EntitySystem implements DrawPass {

    private final ViewFrame view;
    private float alpha;

    public FlashPass(ViewFrame view) {
        super(SystemPriority.DRAW_FLASH);
        this.view = view;
    }

    @Override
    public void draw(FrameContext frame) {
        ViewJuice juice = view.juice();
        alpha = (float) juice.flashAlpha(view.viewSeconds());
        if (view.draws() && view.pitch() != null) {
            pressFlashes(juice);
        }
        if (!view.draws() || alpha <= 0 || view.pitch() == null) {
            return;
        }
        int k = juice.flashPost();
        float[] a = ActorPass.postRect(view.viewCamera(), view.pitch(), k);
        float[] b = ActorPass.postRect(view.viewCamera(), view.pitch(), k + 1);
        float left = Math.min(a[0], b[0]);
        float right = Math.max(a[0] + a[2], b[0] + b[2]);
        float bottom = Math.min(a[1], b[1]);
        float top = Math.max(a[3], b[3]);
        Batch batch = view.batch();
        batch.begin();
        ViewColors.set(batch, 0xFFFFFF, alpha);
        batch.draw(view.art().white(), left, bottom, right - left, top - bottom);
        ViewColors.white(batch);
        batch.end();
    }

    /** VIEW-PRESSMEN: the flashes of the cameras behind the goal that scored (none with Reduce motion). */
    private void pressFlashes(ViewJuice juice) {
        PressPhotographers.Plan plan = PressPhotographers.plan(view);
        double goalAt = view.moment().startSeconds();
        double now = view.viewSeconds();
        if (!plan.any() || view.moment().side() == null || now - goalAt > 1.0) {
            return;
        }
        Batch batch = view.batch();
        batch.begin();
        PressPhotographers.drawFlashes(batch, view.art().white(), view.viewCamera(),
                PressPhotographers.spots(view.vfxSeed(), plan, view.pitch().halfLength()), plan.style(),
                PressPhotographers.endOf(view.moment().goalX()), goalAt, now, juice.strength());
        batch.end();
    }

    /** The flash's white in the last frame (also headless). */
    public float alpha() {
        return alpha;
    }
}
