package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.math.Matrix4;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * FRAME band, after interpolation: the side-on camera follows the interpolated ball ({@link ViewCamera#follow}, real
 * frame time, so the path is the same at any frame rate) under the {@link CameraDirector} (leads the play, eases a
 * slight zoom in near goal, snaps back after a restart) and, when there is a batch, sets its projection to the art
 * pixel view (every later pass draws in art pixels, origin bottom left), shifted by the {@link CameraShake} in whole
 * pixels. The first frame snaps to the ball. Writes only view state.
 */
public final class CameraPass extends EntitySystem implements DrawPass {

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final Matrix4 projection = new Matrix4();
    private final CameraDirector director = new CameraDirector();
    private ViewTransform ball;
    private boolean placed;

    public CameraPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_CAMERA);
        this.view = view;
        this.interpolation = interpolation;
    }

    @Override
    public void draw(FrameContext frame) {
        ViewCamera camera = view.viewCamera();
        if (ball == null) {
            ball = findBall();
        }
        double viewDt = view.paused() ? 0 : frame.frameSeconds();
        if (ball != null) {
            view.setBallView(ball.x, ball.y); // CROWD-ROW: the near row thins out around it
        }
        double focus = view.cameraFocusX(); // R-06c: a trial scene frames its drill, not the ball
        if (!Double.isNaN(focus)) {
            if (!placed) {
                camera.snapTo(focus);
                placed = true;
            } else {
                camera.follow(focus, frame.frameSeconds());
            }
        } else if (ball != null) {
            double vx = (ball.currX() - ball.prevX()) / view.tickSeconds();
            double target = director.update(ball.x, vx, viewDt, camera.halfLength());
            camera.setLens(director.zoom());
            if (!placed || director.restarted()) {
                camera.snapTo(ball.x);
                placed = true;
            } else {
                camera.follow(target, frame.frameSeconds());
            }
        }
        CameraShake shake = view.shake();
        shake.update(viewDt);
        if (view.draws()) {
            // module camera_fx: the player's shake switch, and the shake knob scales the kick (0 = a still frame)
            GraphicsQuality q = view.quality();
            float k = q.on("camera_fx") ? q.knob("camera_fx", "shake") : 0f;
            projection.setToOrtho2D(Math.round(shake.pixelX() * k), Math.round(shake.pixelY() * k),
                    (float) camera.orthoWidth(),
                    (float) camera.orthoHeight());
            view.batch().setProjectionMatrix(projection);
        }
    }

    private ViewTransform findBall() {
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.BALL) {
                return t;
            }
        }
        return null;
    }

    /** The ball's view transform once found (null before the first capture). */
    public ViewTransform ball() {
        return ball;
    }
}
