package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;

/**
 * VIEW-OVERHEAD (MATCH_VIEWER_PLAN §2.2, {@link SystemPriority#DRAW_OVERHEAD}): the ball above head height
 * ({@link ActorPass#OVERHEAD_Z_M}) leaves the actors' depth sort and is drawn here, after every player, official and
 * goal frame, so a lofted ball, a header or a high clearance is never hidden behind a head. Its ground shadow stays in
 * {@link ShadowPass}; the name labels, VFX and the dusk grade ({@link LightPass}) still draw over it. View only.
 */
public final class OverheadPass extends EntitySystem implements DrawPass {

    private final ViewFrame view;
    private final ActorPass actors;
    private boolean drewBall;

    public OverheadPass(ViewFrame view, ActorPass actors) {
        super(SystemPriority.DRAW_OVERHEAD);
        this.view = view;
        this.actors = actors;
    }

    @Override
    public void draw(FrameContext frame) {
        drewBall = actors.overheadBall() != null;
        if (!drewBall || !view.draws()) {
            return;
        }
        Batch batch = view.batch();
        batch.begin();
        actors.drawOverheadBall(batch, view.art());
        ViewColors.white(batch);
        batch.end();
    }

    /** True when the last frame had a ball in this pass (also headless). */
    public boolean drewBall() {
        return drewBall;
    }
}
