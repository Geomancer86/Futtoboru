package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * LABELS band, after the actors and the dusk grade (C-14): the ball carrier's surname as a small pixel label above him, and, for the man under
 * the pointer ({@link ViewFrame#setPointer}), his name and position. Names come from {@link ViewFrame#names()}; with
 * none set (headless, the debug viewer) the pass does nothing. Reads interpolated positions and the body's team and
 * slot, writes nothing in the simulation. {@link #carrierLabel()} and {@link #hoverLabel()} expose the choice.
 */
public final class LabelPass extends EntitySystem implements DrawPass {

    /**
     * MD-02b: which surnames show, switched with a key on the watch screen and remembered in the game options: the
     * ball carrier (default), every man, or none (the man under the pointer is named in every mode).
     */
    public enum Mode {
        BALL, ALL, OFF;

        /** the next mode in the key's cycle */
        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** a saved mode ("BALL", "ALL", "OFF"), BALL when null or unknown */
        public static Mode parse(String saved) {
            if (saved != null) {
                for (Mode m : values()) {
                    if (m.name().equalsIgnoreCase(saved.trim())) {
                        return m;
                    }
                }
            }
            return BALL;
        }
    }

    private static final double PERSON_HEIGHT_M = 1.75;
    private static final double HIT_HALF_WIDTH_M = 0.7;
    private static final int INK = 0x1A1612;
    private static final int PAPER = 0xF2ECDC;
    private static final int GAP = 3;
    /** the ball's drawn size, metres (as {@code ActorPass}) */
    private static final double BALL_DRAWN_M = 0.6;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private double[] wx = new double[32];
    private double[] wy = new double[32];
    private double[] sx = new double[32];
    private double[] sy = new double[32];
    private double[] halfW = new double[32];
    private double[] high = new double[32];
    private int[] teams = new int[32];
    private int[] slots = new int[32];
    private int count;
    private String carrierLabel;
    private String hoverLabel;
    private int carrier = -1;
    private int hover = -1;

    public LabelPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_LABELS);
        this.view = view;
        this.interpolation = interpolation;
    }

    @Override
    public void draw(FrameContext frame) {
        carrierLabel = null;
        hoverLabel = null;
        carrier = -1;
        hover = -1;
        ballOutline();
        ActorLabels.Names names = view.names();
        if (names == null) {
            return;
        }
        collect();
        ViewTransform ball = ball();
        if (ball != null) {
            carrier = ActorLabels.carrier(wx, wy, count, ball.x, ball.y, ball.z);
        }
        hover = ActorLabels.hover(sx, sy, halfW, high, count, view.pointerX(), view.pointerY());
        if (carrier >= 0 && view.labelMode() != Mode.OFF) {
            carrierLabel = ActorLabels.text(names, teams[carrier], slots[carrier], false);
        }
        if (hover >= 0) {
            hoverLabel = ActorLabels.text(names, teams[hover], slots[hover], true);
        }
        Mode mode = view.labelMode();
        boolean all = mode == Mode.ALL && count > 0;
        if (!view.draws() || (carrierLabel == null && hoverLabel == null && !all)) {
            return;
        }
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        batch.begin();
        if (all) {
            for (int i = 0; i < count; i++) {
                if (i != hover && i != carrier) {
                    String text = ActorLabels.text(names, teams[i], slots[i], false);
                    if (text != null) {
                        label(batch, white, i, text);
                    }
                }
            }
        }
        if (carrierLabel != null && carrier != hover) {
            label(batch, white, carrier, carrierLabel);
        }
        if (hoverLabel != null) {
            label(batch, white, hover, hoverLabel);
        }
        ViewColors.white(batch);
        batch.end();
    }

    /**
     * C-14: a 1 px dark outline round the ball, drawn after the dusk grade with the labels, so the ball keeps its edge
     * in the evening light.
     */
    private void ballOutline() {
        if (!view.draws()) {
            return;
        }
        ViewTransform ball = ball();
        if (ball == null) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        int size = Math.max(3, (int) Math.round(BALL_DRAWN_M * cam.scale(ball.y)));
        float x = Math.round(cam.screenX(ball.x, ball.y) - size / 2.0) - 1;
        float y = Math.round(cam.screenY(ball.y, Math.max(0, ball.z))) - 1;
        float w = size + 2;
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        batch.begin();
        ViewColors.set(batch, INK, 0.6f);
        batch.draw(white, x, y, w, 1);
        batch.draw(white, x, y + w - 1, w, 1);
        batch.draw(white, x, y + 1, 1, w - 2);
        batch.draw(white, x + w - 1, y + 1, 1, w - 2);
        ViewColors.white(batch);
        batch.end();
    }

    private void label(Batch batch, TextureRegion white, int i, String text) {
        double w = PixelFont.width(text);
        float x = Math.round(sx[i] - w / 2);
        float y = Math.round(sy[i] + high[i]) + GAP;
        // MD-02b: the side's colour as an edge round the ink box, so the label tells the side too
        ViewColors.set(batch, view.sideColour(teams[i]), 1f);
        batch.draw(white, x - 3, y - 3, (float) w + 6, PixelFont.GLYPH_H + 6);
        ViewColors.set(batch, INK, 0.85f);
        batch.draw(white, x - 2, y - 2, (float) w + 4, PixelFont.GLYPH_H + 4);
        ViewColors.set(batch, PAPER, 1f);
        PixelFont.draw(batch, white, text, x, y);
    }

    private void collect() {
        ViewCamera cam = view.viewCamera();
        count = 0;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            BodyComponent body = bodies.get(t.entity);
            if (id == null || body == null || id.role == SpawnRole.OFFICIAL || id.role == SpawnRole.BALL
                    || id.role == SpawnRole.CROWD_SECTION) {
                continue;
            }
            if (count == wx.length) {
                int n = count * 2;
                wx = Arrays.copyOf(wx, n);
                wy = Arrays.copyOf(wy, n);
                sx = Arrays.copyOf(sx, n);
                sy = Arrays.copyOf(sy, n);
                halfW = Arrays.copyOf(halfW, n);
                high = Arrays.copyOf(high, n);
                teams = Arrays.copyOf(teams, n);
                slots = Arrays.copyOf(slots, n);
            }
            double scale = cam.scale(t.y);
            wx[count] = t.x;
            wy[count] = t.y;
            sx[count] = cam.screenX(t.x, t.y);
            sy[count] = cam.screenY(t.y, 0);
            halfW[count] = HIT_HALF_WIDTH_M * scale;
            high[count] = PERSON_HEIGHT_M * scale;
            teams[count] = body.team.ordinal();
            slots[count] = body.slot;
            count++;
        }
    }

    private ViewTransform ball() {
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.BALL) {
                return t;
            }
        }
        return null;
    }

    /** The carrier's label in the last frame, or null. */
    public String carrierLabel() {
        return carrierLabel;
    }

    /** The label of the man under the pointer in the last frame, or null. */
    public String hoverLabel() {
        return hoverLabel;
    }
}
