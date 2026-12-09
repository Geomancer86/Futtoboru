package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * VIEW-ADVERTS-2: the low advertising boards round the pitch, between the touchlines and goal lines and the crowd. They
 * come from the 1960s (the {@code adverts-boards} row of {@code era/atmosphere.json}; before it none, and the 1888 rule
 * "no boards, no bench" (D26) stays true), carry the same made-up brands as {@link GroundAdverts} (hoarding pool, so
 * never a brand outside its era window), and stand along both touchlines and behind both goals. They leave gaps where a
 * bench stands, where the press photographers crouch and where the players walk out; those bays are simply missing.
 * Which brand fills which bay is a pure hash of the ground and the season. Lettering is sized to the board by
 * {@link GroundAdverts#panel}; a bay too short for the name is a plain colour panel. The match never reads any of it
 * (D17). All sizes are placeholder (D30).
 */
public class PitchBoards extends EntitySystem implements DrawPass {

    public static final String EFFECT = "adverts-boards";
    public static final String MODULE = TouchlinePass.MODULE;

    /** Metres of a board beyond a touchline, and beyond a goal line (behind the photographers). placeholder (D30) */
    public static final double SIDE_OFFSET_M = 3.3, END_OFFSET_M = 4.4;
    /** Board height, m, the bay pitch along the line, m, and the share of a bay the board fills. placeholder (D30) */
    public static final double HEIGHT_M = 0.85, BAY_M = 6.0, USE = 0.94;
    /** Width of the opening where the players walk out, m, and the slack each side of a bench and of the men. */
    public static final double DOOR_GAP_M = 7.0, SLACK_M = 1.0;
    /** First slot number of a board bay (the stand signs use the low numbers). */
    static final int SLOT_BASE = 1000;

    /** The four runs of boards. */
    public enum Side {
        FAR, NEAR, WEST, EAST;

        /** True for the two goal-end runs (the board is seen edge-on). */
        public boolean end() {
            return this == WEST || this == EAST;
        }
    }

    /** A stretch along a run (x on a touchline, y behind a goal) that stays free of boards. */
    public record Gap(double from, double to) {
        boolean hits(double a, double b) {
            return a < to && b > from;
        }
    }

    /** One board place: its run, its index along it and its span along the run. */
    public record Bay(Side side, int index, double from, double to) {
        public double mid() {
            return (from + to) / 2;
        }
    }

    private final ViewFrame view;
    private final boolean near;
    private int pieces;

    /** The far side and the two ends (behind the far crowd's front, before the touchline strip). */
    public PitchBoards(ViewFrame view) {
        this(view, false, SystemPriority.DRAW_BOARDS_BACK);
    }

    protected PitchBoards(ViewFrame view, boolean near, int priority) {
        super(priority);
        this.view = view;
        this.near = near;
    }

    /** The near side, drawn in front of the players. */
    public static final class Near extends PitchBoards {
        public Near(ViewFrame view) {
            super(view, true, SystemPriority.DRAW_BOARDS_NEAR);
        }
    }

    // ---- layout (pure) ---------------------------------------------------------------------------------------------

    /** Ground line of a run: y for the touchline runs, x for the goal-end runs. */
    public static double line(Side side, double halfLength, double halfWidth) {
        return switch (side) {
            case FAR -> halfWidth + SIDE_OFFSET_M;
            case NEAR -> -(halfWidth + SIDE_OFFSET_M);
            case WEST -> -(halfLength + END_OFFSET_M);
            case EAST -> halfLength + END_OFFSET_M;
        };
    }

    /** Half the length of a run: the touchline runs span the pitch length, the end runs its width. */
    public static double halfRun(Side side, double halfLength, double halfWidth) {
        return side.end() ? halfWidth : halfLength;
    }

    /** The bays of a run, whole cells of about {@link #BAY_M}; a bay that would touch a gap is not there. */
    public static List<Bay> bays(Side side, double halfLength, double halfWidth, List<Gap> gaps) {
        double half = halfRun(side, halfLength, halfWidth);
        int n = Math.max(1, (int) Math.round(2 * half / BAY_M));
        double cell = 2 * half / n;
        List<Bay> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = -half + cell * i + cell * (1 - USE) / 2;
            double b = -half + cell * (i + 1) - cell * (1 - USE) / 2;
            boolean free = true;
            for (Gap g : gaps) {
                free &= !g.hits(a, b);
            }
            if (free) {
                out.add(new Bay(side, i, a, b));
            }
        }
        return out;
    }

    /**
     * The gaps of a run. The NEAR run opens at each bench that is laid out ({@code benchPlaces[team]} men, 0 = no
     * bench); the walk-out {@code door} (x, y) opens the run it stands on; the press photographers
     * ({@code photographersPerEnd} men at each goal line, 0 = none) open the middle of both end runs.
     */
    public static List<Gap> gaps(Side side, double halfLength, double halfWidth, int[] benchPlaces, double[] door,
            int photographersPerEnd) {
        List<Gap> out = new ArrayList<>();
        if (side == Side.NEAR && benchPlaces != null) {
            for (int team = 0; team < benchPlaces.length && team < 2; team++) {
                if (benchPlaces[team] > 0) {
                    double len = SubstitutionLife.benchLength(benchPlaces[team]) + 2 * SLACK_M;
                    double c = SubstitutionLife.benchCentre(team, halfLength);
                    out.add(new Gap(c - len / 2, c + len / 2));
                }
            }
        }
        if (door != null) {
            Side doorSide = Math.abs(door[0]) >= halfLength ? (door[0] < 0 ? Side.WEST : Side.EAST)
                    : (door[1] < 0 ? Side.NEAR : Side.FAR);
            if (doorSide == side) {
                double along = side.end() ? door[1] : door[0];
                out.add(new Gap(along - DOOR_GAP_M / 2, along + DOOR_GAP_M / 2));
            }
        }
        if (side.end() && photographersPerEnd > 0) {
            double half = (photographersPerEnd - 1) / 2.0 * PressPhotographers.STEP_M + 0.3 + SLACK_M;
            out.add(new Gap(-half, half));
        }
        return out;
    }

    /** The sign of a bay on a ground in a season, or null (bare bay, no brand in the era, a share of 0). Pure. */
    public static GroundAdverts.Sign sign(long groundKey, int season, Bay bay, double fill) {
        return GroundAdverts.shared().pick(groundKey, season, GroundAdverts.Site.HOARDING,
                SLOT_BASE + bay.side().ordinal() * 100 + bay.index(), fill);
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    @Override
    public void draw(FrameContext frame) {
        pieces = 0;
        if (!view.quality().on(MODULE)) {
            return;
        }
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null || ctx.day() == null) {
            return;
        }
        double fill = AtmosphereEmitters.share(view, EFFECT);
        if (fill <= 0) {
            return;
        }
        int season = GroundAdverts.season(ctx.day());
        long key = ctx.groundId() != null ? GroundSeed.mix(ctx.groundId()) : view.groundSeed();
        PitchGeometry pitch = view.pitch();
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        SubstitutionLife subs = view.subs();
        int[] bench = { subs.places(0), subs.places(1) };
        double[] door = PreMatchScene.entryFor(view.stands(), pitch);
        int photographers = PressPhotographers.plan(view).perEnd();
        boolean draws = view.draws();
        Batch batch = draws ? view.batch() : null;
        TextureRegion white = draws ? view.art().white() : null;
        ViewCamera cam = draws ? view.viewCamera() : null;
        if (batch != null) {
            batch.begin();
            ViewColors.white(batch);
        }
        // farthest first: the far run, then the ends, in front of it the near run
        for (Side side : near ? new Side[] { Side.NEAR } : new Side[] { Side.FAR, Side.WEST, Side.EAST }) {
            List<Gap> gaps = gaps(side, hl, hw, bench, door, photographers);
            double line = line(side, hl, hw);
            for (Bay bay : bays(side, hl, hw, gaps)) {
                GroundAdverts.Sign sign = sign(key, season, bay, fill);
                if (sign == null) {
                    continue;
                }
                if (batch == null) {
                    pieces++;
                } else if (side.end() ? GroundAdverts.endBoard(batch, white, cam, sign, line, bay.from(), bay.to(), 0,
                        HEIGHT_M) : GroundAdverts.panel(batch, white, cam, sign, bay.from(), bay.to(), line, 0,
                                HEIGHT_M)) {
                    pieces++;
                }
            }
        }
        if (batch != null) {
            batch.end();
        }
    }

    /** Boards drawn (or, headless, placed) in the last frame by this pass. */
    public int pieces() {
        return pieces;
    }
}
