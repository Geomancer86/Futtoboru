package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-PAPELITOS: draws the shower of torn paper a home goal brings in an Argentine ground ({@link Papelitos}). Two
 * passes share one model: {@link Ground} (under the shadows and the men, after the marks) logs each home goal and lays
 * the settled scraps flat on the pitch edge and the track strip; {@link Air} (with the particles) draws the scraps still
 * fluttering down. The era table says whether the ground has papelitos at all ({@code goal-toss-paper}, default deny, so
 * England shows none); the count follows the {@code particles} module's pool {@code cap} and {@code density}. View only:
 * the state of the match is never read beyond the score and the goal moment, and nothing here touches it.
 */
public final class PapelitosPass {

    private PapelitosPass() {
    }

    /** Logs home goals and draws the scraps that lie on the ground. */
    public static final class Ground extends EntitySystem implements DrawPass {
        private final ViewFrame view;
        private final Papelitos model;
        private double lastStart = Double.NEGATIVE_INFINITY;
        private final Papelitos.Scrap scrap = new Papelitos.Scrap();
        private int drawn;

        public Ground(ViewFrame view, Papelitos model) {
            super(SystemPriority.DRAW_MARKS + 2);
            this.view = view;
            this.model = model;
        }

        @Override
        public void draw(FrameContext frame) {
            double now = view.viewSeconds();
            drawn = 0;
            GraphicsQuality q = view.quality();
            boolean on = q.on(ParticlePass.MODULE);
            register(on, now);
            model.prune(now);
            if (on && view.draws()) {
                drawn = render(view, model, scrap, now, false);
            }
        }

        /** Logs the goal that has just gone in, when it is a home goal in a ground that has papelitos. */
        void register(boolean on, double now) {
            GoalMoment moment = view.moment();
            double start = moment.startSeconds();
            if (start == lastStart) {
                return;
            }
            lastStart = start;
            if (!on || view.replaying() || moment.side() != Team.HOME || view.crowdNeutral()) {
                return;
            }
            double allowance = allowance(view);
            if (allowance <= 0) {
                return;
            }
            GraphicsQuality q = view.quality();
            double cap = q.knob(ParticlePass.MODULE, "cap");
            double density = q.knob(ParticlePass.MODULE, "density");
            int n = Papelitos.pieces(cap, density, big(view), allowance);
            model.add(start, view.homeGoals() + view.awayGoals(), n);
        }

        /** Scraps drawn on the last frame (tests). */
        public int drawn() {
            return drawn;
        }

        Papelitos model() {
            return model;
        }
    }

    /** Draws the scraps still falling. */
    public static final class Air extends EntitySystem implements DrawPass {
        private final ViewFrame view;
        private final Papelitos model;
        private final Papelitos.Scrap scrap = new Papelitos.Scrap();
        private int drawn;

        public Air(ViewFrame view, Papelitos model) {
            super(SystemPriority.DRAW_VFX + 1);
            this.view = view;
            this.model = model;
        }

        @Override
        public void draw(FrameContext frame) {
            drawn = 0;
            if (view.draws() && view.quality().on(ParticlePass.MODULE)) {
                drawn = render(view, model, scrap, view.viewSeconds(), true);
            }
        }

        public int drawn() {
            return drawn;
        }
    }

    /** The era's allowance for this match (0 with no context, no date, or a ground with no papelitos). */
    static double allowance(ViewFrame view) {
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null) {
            return 0;
        }
        String region = view.groundCountry() != null ? view.groundCountry() : ctx.region();
        return Papelitos.allowance(view.atmosphereEra(), ctx.day(), region, ctx.eventKinds());
    }

    /** A big goal: a cup climax, or one in the second half's last stretch that levels the score or takes a lead of one. */
    static boolean big(ViewFrame view) {
        if (view.cupClimax()) {
            return true;
        }
        int lead = view.homeGoals() - view.awayGoals();
        return view.period() >= 2 && view.matchProgress() >= CrowdMoments.LATE && (lead == 0 || lead == 1);
    }

    /** Draws the falling ({@code air}) or the settled scraps; returns how many were drawn. */
    static int render(ViewFrame view, Papelitos model, Papelitos.Scrap s, double now, boolean air) {
        var showers = model.showers();
        if (showers.isEmpty()) {
            return 0;
        }
        double cap = view.quality().knob(ParticlePass.MODULE, "cap");
        int budget = Papelitos.liveBudget(cap);
        ViewCamera cam = view.viewCamera();
        TextureRegion white = view.art().white();
        Batch batch = view.batch();
        double hl = view.pitch().halfLength();
        double hw = view.pitch().halfWidth();
        int home = view.sideColour(0);
        int drawn = 0;
        boolean begun = false;
        for (int g = 0; g < showers.size(); g++) {
            Papelitos.Shower sh = showers.get(g);
            int quota = model.quota(g, budget);
            double age = now - sh.start();
            for (int i = 0; i < quota; i++) {
                Papelitos.piece(view.vfxSeed(), sh.goal(), i, hl, hw, s);
                Papelitos.at(s, age);
                if (s.alpha <= 0 || s.landed == air) {
                    continue;
                }
                double sx = cam.screenX(s.x, s.y);
                if (sx < -4 || sx > cam.orthoWidth() + 4) {
                    continue;
                }
                if (!begun) {
                    batch.begin();
                    begun = true;
                }
                double px = Math.max(1, s.size * cam.scale(s.y));
                ViewColors.set(batch, Papelitos.colour(s.kind, home), (float) s.alpha);
                float sy = (float) cam.screenY(s.y, s.z);
                if (s.landed) {
                    // flat on the ground: foreshortened by the camera, turned by its own angle (wide or narrow)
                    float w = (float) (px * (1 + 0.6 * Math.abs(Math.cos(s.angle))));
                    batch.draw(white, (float) sx - w / 2, sy, w, (float) Math.max(1, px * 0.45));
                } else {
                    // falling: it tumbles, so it is wide, then thin, as it turns
                    double tilt = Math.abs(Math.sin(now * 5 + s.phase));
                    float w = (float) Math.max(1, px * (0.4 + 0.8 * tilt));
                    float h = (float) Math.max(1, px * (1.2 - 0.6 * tilt));
                    batch.draw(white, (float) sx - w / 2, sy, w, h);
                }
                drawn++;
            }
        }
        if (begun) {
            ViewColors.white(batch);
            batch.end();
        }
        return drawn;
    }
}
