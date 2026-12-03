package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * FUT-03 C-13 and D-10: the post look, with no frame buffer and no shader (option A of the card), so there is nothing
 * that can fail to build on an old laptop and the Graphics settings have no "unavailable" row for it; if a future
 * option B adds a post FBO it reuses the {@link LightMap#failed()} pattern. Two passes, both view only:
 * <ul>
 * <li>{@link Grade} (before the labels and flashes): the grade of the weather and the hour ({@link PostGrade}) as one
 * multiply and one lift wash, and a vignette from one pre-baked radial piece of the atlas.</li>
 * <li>{@link Plate} (last): over the goal replay only, the sepia grade, a deeper vignette and a newsprint frame. The
 * caption of the frame is a label of the watch screen, text from the bundles.</li>
 * </ul>
 */
public final class PostPass {

    /** Module of {@code gfx/quality.json}: grade strength and vignette depth. */
    public static final String MODULE = "post";
    public static final String GRADE_KNOB = "grade";
    public static final String VIGNETTE_KNOB = "vignette";
    /** Module of the replay plate: how strong the sepia is. */
    public static final String PLATE_MODULE = "plate";
    public static final String SEPIA_KNOB = "sepia";

    private PostPass() {
    }

    /** The grade of the weather and the hour, and the vignette. */
    public static final class Grade extends EntitySystem implements DrawPass {

        private final ViewFrame view;
        private PostGrade.Grade grade = new PostGrade.Grade(0xFFFFFF, 0, 0);
        private float vignette;

        public Grade(ViewFrame view) {
            super(SystemPriority.DRAW_POST_GRADE);
            this.view = view;
        }

        @Override
        public void draw(FrameContext frame) {
            GraphicsQuality q = view.quality();
            grade = new PostGrade.Grade(0xFFFFFF, 0, 0);
            vignette = 0;
            if (!q.on(MODULE)) {
                return;
            }
            ViewWeather.Kind kind = q.on(WeatherPass.MODULE) ? ViewWeather.of(view.wetness(), view.surface())
                    : ViewWeather.Kind.CLEAR;
            double fog = q.on(FogPass.MODULE) ? ViewWeather.fog(view.wetness(), view.surface()) : 0;
            double elevation = view.kickOff() == null ? Double.NaN
                    : LightGrade.elevationAt(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                            view.longitude());
            double dark = Double.isNaN(elevation) ? 0 : LightGrade.darkness(elevation);
            grade = PostGrade.of(elevation, kind, fog, q.knob(MODULE, GRADE_KNOB));
            vignette = PostGrade.vignetteAlpha(q.knob(MODULE, VIGNETTE_KNOB), dark);
            if (!view.draws() || (grade.neutral() && vignette <= 0)) {
                return;
            }
            ViewCamera cam = view.viewCamera();
            float w = (float) cam.orthoWidth();
            float h = (float) cam.orthoHeight();
            Batch batch = view.batch();
            batch.begin();
            if (!grade.neutral()) {
                multiply(batch, view.art(), grade.multiplyRgb(), w, h);
                if (grade.liftAlpha() > 0) {
                    ViewColors.set(batch, grade.liftRgb(), grade.liftAlpha());
                    batch.draw(view.art().white(), 0, 0, w, h);
                }
            }
            drawVignette(batch, view.art(), vignette, w, h);
            ViewColors.white(batch);
            batch.end();
        }

        /** The grade of the last frame (also headless). */
        public PostGrade.Grade grade() {
            return grade;
        }

        /** Vignette alpha at the corners in the last frame (also headless). */
        public float vignette() {
            return vignette;
        }
    }

    /** The replay plate: sepia, vignette and the newsprint frame, only while a goal replay is on screen. */
    public static final class Plate extends EntitySystem implements DrawPass {

        private final ViewFrame view;
        private float sepia;
        private boolean framed;

        public Plate(ViewFrame view) {
            super(SystemPriority.DRAW_POST);
            this.view = view;
        }

        @Override
        public void draw(FrameContext frame) {
            GraphicsQuality q = view.quality();
            sepia = 0;
            framed = false;
            if (!view.plate() || !q.on(PLATE_MODULE)) {
                return;
            }
            sepia = q.knob(PLATE_MODULE, SEPIA_KNOB);
            framed = true;
            if (!view.draws()) {
                return;
            }
            ViewCamera cam = view.viewCamera();
            float w = (float) cam.orthoWidth();
            float h = (float) cam.orthoHeight();
            ViewArt art = view.art();
            Batch batch = view.batch();
            batch.begin();
            if (sepia > 0) {
                multiply(batch, art, PostGrade.mix(0xFFFFFF, ReplayPlate.SEPIA_MULTIPLY_RGB, sepia), w, h);
                ViewColors.set(batch, ReplayPlate.SEPIA_WASH_RGB, ReplayPlate.SEPIA_WASH_ALPHA * sepia);
                batch.draw(art.white(), 0, 0, w, h);
            }
            drawVignette(batch, art, 0.35f * sepia, w, h);
            float band = Math.max(2f, Math.min(w, h) * ReplayPlate.BAND);
            float rule = Math.max(1f, Math.min(w, h) * ReplayPlate.RULE);
            ViewColors.set(batch, ReplayPlate.PAPER_RGB, 1f);
            batch.draw(art.white(), 0, 0, w, band);
            batch.draw(art.white(), 0, h - band, w, band);
            batch.draw(art.white(), 0, band, band, h - 2 * band);
            batch.draw(art.white(), w - band, band, band, h - 2 * band);
            ViewColors.set(batch, ReplayPlate.INK_RGB, 1f);
            float in = band;
            batch.draw(art.white(), in, in, w - 2 * in, rule);
            batch.draw(art.white(), in, h - in - rule, w - 2 * in, rule);
            batch.draw(art.white(), in, in + rule, rule, h - 2 * in - 2 * rule);
            batch.draw(art.white(), w - in - rule, in + rule, rule, h - 2 * in - 2 * rule);
            ViewColors.white(batch);
            batch.end();
        }

        /** Sepia strength of the last frame (0 off; also headless). */
        public float sepia() {
            return sepia;
        }

        /** Whether the last frame wore the newsprint frame (also headless). */
        public boolean framed() {
            return framed;
        }
    }

    /** Multiplies the frame by a colour (the cast of the light). */
    static void multiply(Batch batch, ViewArt art, int rgb, float w, float h) {
        batch.setBlendFunction(GL20.GL_DST_COLOR, GL20.GL_ZERO);
        ViewColors.set(batch, rgb, 1f);
        batch.draw(art.white(), 0, 0, w, h);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** The pre-baked radial piece stretched over the view, dark at the corners. */
    static void drawVignette(Batch batch, ViewArt art, float alpha, float w, float h) {
        if (alpha <= 0) {
            return;
        }
        ViewColors.set(batch, 0x000000, Math.min(1f, alpha));
        batch.draw(art.vignette(), 0, 0, w, h);
    }
}
