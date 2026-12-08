package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * STANDS-01 (docs/design/MATCH_CROWD_POLISH.md §1): the ground's own stands from {@link ViewFrame#stands()}, drawn as
 * simple period structures in flat palette blocks: a raked bank of earth, an open wooden stand (back boards, front
 * rail), a covered stand or grandstand (back wall, side boards, a slate roof line and its posts), a pavilion (cream
 * walls, a gable, a verandah). Three depth slots (MATCH_VIEWER_PLAN 2.2):
 * <ul>
 * <li>this pass, behind the far crowd: banks, back walls, side boards and roofs of the far side and both ends (the
 * crowd is then drawn under the roof);</li>
 * <li>{@link Front}, after the far crowd: the posts, front rails and eave boards in front of the people;</li>
 * <li>{@link Near}, before the near line: low posts and a rail along a near-side structure (no roof: it would hide
 * the play).</li>
 * </ul>
 * No layout (a ground without an entry): nothing, the generic look stays. Module {@code touchline} off: nothing. A
 * pure function of the view state (no random source); all sizes are placeholders (D30).
 */
public class StandsPass extends EntitySystem implements DrawPass {

    /** The stands belong to the ground furniture: the touchline module switches them with the props. */
    public static final String MODULE = TouchlinePass.MODULE;

    static final int BACK = 0;
    static final int FRONT = 1;
    static final int NEAR = 2;

    /** Heights, metres (placeholders, D30). */
    static final double GRAND_EAVE_M = 4.2;
    static final double GRAND_BACK_M = 6.0;
    static final double STAND_EAVE_M = 3.0;
    static final double STAND_BACK_M = 3.8;
    static final double OPEN_GRAND_BACK_M = 2.4;
    static final double OPEN_STAND_BACK_M = 1.6;
    static final double PAVILION_WALL_M = 4.0;
    static final double PAVILION_PEAK_M = 6.5;
    static final double VERANDAH_M = 2.8;
    static final double BANK_TOP_M = 1.2;
    static final double RAIL_M = 1.0;
    static final double POST_M = 0.22;
    /** Post spacing along a stand front, metres. */
    static final double POST_STEP_M = 5.0;
    /** Slice length along an end, metres. */
    static final double SLICE_M = 1.0;

    static final int ROOF = ArtMath.SLATE;
    static final int ROOF_EDGE = ArtMath.SLATE_HI;
    static final int SHADE = ArtMath.COAL;
    static final int BOARDS = ArtMath.WOOD_DK;
    static final int TIMBER = ArtMath.WOOD;
    static final int WALL = ArtMath.CREAM;
    static final int TILES = ArtMath.BRICK_DK;
    static final int EARTH = ArtMath.GRASS_DK;
    static final int GLASS = ArtMath.GLASS;
    static final int DOOR = ArtMath.INK;

    protected final ViewFrame view;
    private final int slot;
    private int pieces;
    private int draws;
    /** GALA-02: bunting pennants and flags drawn (or, headless, that would be) in the last frame. */
    private int galaPieces;
    /** VIEW-ADVERTS: signs drawn in the last frame, and the era's share of places filled, the ground key, the season. */
    private int advertPieces;
    private double advertFill;
    private long advertKey;
    private int advertSeason;
    private GalaDressing.Plan gala = GalaDressing.Plan.NONE;
    private int[] galaColours;
    /** VIEW-GANTRY: this match's camera platform, and the pieces drawn (or, headless, that would be) in the last frame. */
    private TvGantry.Plan tv = TvGantry.Plan.NONE;
    private int tvPieces;
    private Batch batch;
    private TextureRegion white;
    private ViewCamera cam;

    /** Banks, walls and roofs behind the far crowd. */
    public StandsPass(ViewFrame view) {
        this(view, BACK, SystemPriority.DRAW_STANDS_BACK);
    }

    protected StandsPass(ViewFrame view, int slot, int priority) {
        super(priority);
        this.view = view;
        this.slot = slot;
    }

    /** Posts, rails and eave boards in front of the far crowd. */
    public static final class Front extends StandsPass {
        public Front(ViewFrame view) {
            super(view, FRONT, SystemPriority.DRAW_STANDS_FRONT);
        }
    }

    /** Posts and rails of a near-side structure, before the near line. */
    public static final class Near extends StandsPass {
        public Near(ViewFrame view) {
            super(view, NEAR, SystemPriority.DRAW_STANDS_NEAR);
        }
    }

    @Override
    public void draw(FrameContext frame) {
        pieces = 0;
        draws = 0;
        galaPieces = 0;
        advertPieces = 0;
        tvPieces = 0;
        GroundStands.Layout layout = view.stands();
        if (!view.quality().on(MODULE)) {
            return;
        }
        gala = GalaDressing.plan(view);
        galaColours = gala.any() ? GalaDressing.palette(view.sideColour(0)) : null;
        adverts();
        PitchGeometry pitch = view.pitch();
        tv = slot == BACK ? TvGantry.plan(view, pitch) : TvGantry.Plan.NONE;
        if (layout == null && !(gala.bunting() && slot == FRONT) && tv.kind() != TvGantry.Kind.TOWER) {
            return;
        }
        cam = view.viewCamera();
        if (view.draws()) {
            batch = view.batch();
            white = view.art().white();
            batch.begin();
        } else {
            batch = null;
        }
        if (layout == null) {
            // a ground with no stands of its own: the gala bunting runs along the rope between two poles
            galaRope(pitch);
            tvTower(pitch, CrowdLayout.MAX_ROWS_TOUCHLINE);
            if (batch != null) {
                ViewColors.white(batch);
                batch.end();
                batch = null;
            }
            return;
        }
        // banks (open parts) first, under the structures that stand on them
        for (int pass = 0; pass < 2; pass++) {
            for (GroundStands.Section s : layout.sections()) {
                if (slot == NEAR ? s.side != GroundStands.Side.NEAR : s.side == GroundStands.Side.NEAR) {
                    continue;
                }
                if (s.open() != (pass == 0) || (s.open() && (s.kind != GroundStands.Kind.BANK || slot != BACK))) {
                    continue;
                }
                pieces++;
                if (batch == null) {
                    continue;
                }
                if (s.side.end()) {
                    end(s, pitch);
                } else if (s.side == GroundStands.Side.FAR) {
                    far(s, pitch);
                } else {
                    near(s, pitch);
                }
            }
        }
        if (tv.kind() == TvGantry.Kind.TOWER) {
            int rows = CrowdLayout.MAX_ROWS_TOUCHLINE;
            GroundStands.Section open = layout.open(GroundStands.Side.FAR);
            for (GroundStands.Section s : layout.structures(GroundStands.Side.FAR)) {
                rows = Math.max(rows, s.maxRows());
            }
            tvTower(pitch, open == null ? rows : Math.max(rows, open.maxRows()));
        }
        if (batch != null) {
            ViewColors.white(batch);
            batch.end();
            batch = null;
        }
    }

    // ---- VIEW-65: the build of the ground by era (EraLook.Stands) ---------------------------------------------------

    private EraLook.Stands build() {
        return view.eraLook().stands();
    }

    /** Earth bank, or the grey of concrete terracing. */
    private int bank() {
        return switch (build()) {
            case TIMBER -> EARTH;
            case CONCRETE -> ArtMath.STONE;
            case MODERN -> ArtMath.STONE_HI;
        };
    }

    /** Timber boards, or concrete and brick walls. */
    private int boards() {
        return switch (build()) {
            case TIMBER -> BOARDS;
            case CONCRETE -> ArtMath.BRICK;
            case MODERN -> ArtMath.STONE;
        };
    }

    /** Timber posts, or steel columns. */
    private int posts() {
        return build() == EraLook.Stands.TIMBER ? TIMBER : ArtMath.SLATE;
    }

    /** The eave board: timber boards, then a white cantilever fascia. */
    private int fascia() {
        return build() == EraLook.Stands.MODERN ? ArtMath.WHITE : boards();
    }

    /** A cantilever roof stands on no posts in front of the people. */
    private boolean cantilever(GroundStands.Section s) {
        return build() == EraLook.Stands.MODERN && (s.covered || s.kind == GroundStands.Kind.PAVILION);
    }

    /** Crush barriers across a concrete bank: three rails, a metre above the steps. */
    private void barriers(double x0, double x1, double yFront, double yBack) {
        if (build() == EraLook.Stands.TIMBER) {
            return;
        }
        ViewColors.set(batch, ArtMath.SLATE_HI, 1f);
        for (int i = 1; i <= 3; i++) {
            double t = i / 4.0;
            double y = yFront + (yBack - yFront) * t;
            double l = cam.screenX(x0, y);
            double r = cam.screenX(x1, y);
            rect(l, cam.screenY(y, BANK_TOP_M * t + RAIL_M), r - l, 1);
        }
    }

    // ---- far touchline ---------------------------------------------------------------------------------------------

    private void far(GroundStands.Section s, PitchGeometry pitch) {
        double hw = pitch.halfWidth();
        double yFront = hw + CrowdPass.FAR_FRONT_M - 0.35;
        double yBack = hw + CrowdPass.FAR_FRONT_M + (s.maxRows() - 1) * CrowdPass.ROW_M + 0.45;
        double x0;
        double x1;
        if (s.open()) {
            double half = GroundStands.halfSpan(s.side, pitch);
            x0 = -half;
            x1 = half;
        } else {
            x0 = s.from(pitch);
            x1 = s.to(pitch);
        }
        if (cam.screenX(x1, yFront) < 0 || cam.screenX(x0, yFront) > cam.orthoWidth()) {
            return;
        }
        if (s.kind == GroundStands.Kind.BANK) {
            ViewColors.set(batch, bank(), 1f);
            slope(x0, x1, yFront, 0, yBack, BANK_TOP_M);
            barriers(x0, x1, yFront, yBack);
            advertRun(GroundAdverts.Site.HOARDING, farBase(s), x0, x1, yBack + 0.1, BANK_TOP_M, BANK_TOP_M + 1.9, 0.8);
            return;
        }
        boolean pavilion = s.kind == GroundStands.Kind.PAVILION;
        boolean grand = s.kind == GroundStands.Kind.GRANDSTAND;
        double eave = pavilion ? VERANDAH_M : grand ? GRAND_EAVE_M : STAND_EAVE_M;
        double top = pavilion ? PAVILION_WALL_M
                : s.covered ? (grand ? GRAND_BACK_M : STAND_BACK_M) : (grand ? OPEN_GRAND_BACK_M : OPEN_STAND_BACK_M);
        if (slot == BACK) {
            if (pavilion) {
                pavilionBody(x0, x1, yBack);
                ViewColors.set(batch, ROOF, 1f);
                slope(x0, x1, yBack, VERANDAH_M + 0.2, yFront, eave);
                double mid = (x0 + x1) / 2;
                double half = (x1 - x0) / 2;
                galaFlags(mid - half * 0.5, mid + half * 0.5, yBack, PAVILION_PEAK_M - 0.3);
                tvGantry(s, yFront, yBack, VERANDAH_M + 0.2, eave);
                return;
            }
            ViewColors.set(batch, s.covered ? SHADE : boards(), 1f);
            wall(x0, x1, yBack, 0, top);
            if (!s.covered && top >= 1.5) {
                // an open stand: a hoarding painted across its back boards
                advertRun(GroundAdverts.Site.HOARDING, farBase(s), x0, x1, yBack - 0.05, 0.25, top - 0.15, 0.85);
            }
            ViewColors.set(batch, boards(), 1f);
            side(x0, yFront, yBack, s.covered ? eave : RAIL_M, top);
            side(x1, yFront, yBack, s.covered ? eave : RAIL_M, top);
            if (s.covered) {
                ViewColors.set(batch, ROOF, 1f);
                slope(x0, x1, yBack, top + 0.2, yFront, eave);
                ViewColors.set(batch, ROOF_EDGE, 1f);
                wall(x0, x1, yBack, top + 0.1, top + 0.3);
                galaFlags(x0 + 1, x1 - 1, yBack, top + 0.3);
                if (!gala.flags()) {
                    advertRun(GroundAdverts.Site.ROOF, farBase(s), x0 + 1, x1 - 1, yBack, top + 0.3, top + 1.9, 0.55);
                }
                tvGantry(s, yFront, yBack, top + 0.2, eave);
            }
            return;
        }
        // front: posts (to the eave when covered, to the rail when open), the rail, the eave board
        double postTop = s.covered || pavilion ? eave : RAIL_M + 0.15;
        ViewColors.set(batch, posts(), 1f);
        int posts = Math.max(1, (int) Math.round((x1 - x0) / POST_STEP_M));
        for (int i = 0; i <= posts && !cantilever(s); i++) {
            post(x0 + (x1 - x0) * i / posts, yFront, postTop);
        }
        wall(x0, x1, yFront, RAIL_M - 0.1, RAIL_M);
        if (s.covered || pavilion) {
            ViewColors.set(batch, fascia(), 1f);
            wall(x0, x1, yFront, eave - 0.25, eave);
        }
        if ((s.covered || pavilion) && !gala.bunting()) {
            advertRun(GroundAdverts.Site.FASCIA, farBase(s), x0, x1, yFront, eave - 1.3, eave - 0.1, 0.7);
        }
        // GALA-02: bunting along the stand front, under the eave
        galaBunting(s.index, x0, x1, yFront, s.covered || pavilion ? eave - 0.6 : RAIL_M + 0.9);
    }

    /** A pavilion's front wall at ground line {@code y}: cream walls, a tiled gable, a door and two windows. */
    private void pavilionBody(double x0, double x1, double y) {
        ViewColors.set(batch, WALL, 1f);
        wall(x0, x1, y, 0, PAVILION_WALL_M);
        ViewColors.set(batch, TILES, 1f);
        double mid = (x0 + x1) / 2;
        double half = (x1 - x0) / 2;
        double s0 = cam.screenY(y, PAVILION_WALL_M);
        double s1 = cam.screenY(y, PAVILION_PEAK_M);
        int steps = Math.max(1, (int) Math.ceil(s1 - s0));
        for (int i = 0; i < steps; i++) {
            double t = i / (double) steps;
            double w = half * (1 - t);
            double l = cam.screenX(mid - w, y);
            double r = cam.screenX(mid + w, y);
            rect(l, s0 + i, r - l, 1);
        }
        ViewColors.set(batch, boards(), 1f);
        wall(x0, x1, y, PAVILION_WALL_M - 0.2, PAVILION_WALL_M);
        ViewColors.set(batch, DOOR, 1f);
        wall(mid - 0.6, mid + 0.6, y, 0, 2.2);
        ViewColors.set(batch, GLASS, 1f);
        wall(mid - half * 0.5 - 0.7, mid - half * 0.5 + 0.7, y, 1.5, 2.8);
        wall(mid + half * 0.5 - 0.7, mid + half * 0.5 + 0.7, y, 1.5, 2.8);
    }

    // ---- ends ------------------------------------------------------------------------------------------------------

    private void end(GroundStands.Section s, PitchGeometry pitch) {
        double dir = s.side == GroundStands.Side.LEFT ? -1 : 1;
        double hl = pitch.halfLength();
        double front = dir * (hl + CrowdPass.GOAL_FRONT_M - 0.3);
        double back = dir * (hl + CrowdPass.GOAL_FRONT_M + (s.maxRows() - 1) * CrowdPass.PLACE_M + 0.4);
        double y0;
        double y1;
        if (s.open()) {
            y0 = -pitch.halfWidth();
            y1 = pitch.halfWidth();
        } else {
            y0 = s.from(pitch);
            y1 = s.to(pitch);
        }
        double near = Math.min(cam.screenX(front, y0), cam.screenX(back, y0));
        double far = Math.max(cam.screenX(front, y0), cam.screenX(back, y0));
        if (far < 0 || near > cam.orthoWidth()) {
            return;
        }
        if (s.kind == GroundStands.Kind.BANK) {
            ViewColors.set(batch, bank(), 1f);
            endSlices(front, back, y0, y1, BANK_TOP_M * 0.5);
            advertEnd(s, back, y0, y1, BANK_TOP_M * 0.5, BANK_TOP_M * 0.5 + 1.8);
            return;
        }
        boolean pavilion = s.kind == GroundStands.Kind.PAVILION;
        boolean grand = s.kind == GroundStands.Kind.GRANDSTAND;
        double eave = pavilion ? VERANDAH_M : grand ? GRAND_EAVE_M : STAND_EAVE_M;
        double top = pavilion ? PAVILION_WALL_M
                : s.covered ? (grand ? GRAND_BACK_M : STAND_BACK_M) : (grand ? OPEN_GRAND_BACK_M : OPEN_STAND_BACK_M);
        if (slot == BACK) {
            ViewColors.set(batch, pavilion ? WALL : s.covered ? SHADE : boards(), 1f);
            endWall(back, y0, y1, 0, top);
            if (!pavilion && top >= 1.5) {
                advertEnd(s, back, y0, y1, 0.3, Math.min(top - 0.15, 2.6));
            }
            if (s.covered || pavilion) {
                ViewColors.set(batch, pavilion ? TILES : ROOF, 1f);
                endSlices(front, back, y0, y1, (eave + top) / 2);
            }
            return;
        }
        double postTop = s.covered || pavilion ? eave : RAIL_M + 0.15;
        ViewColors.set(batch, posts(), 1f);
        int posts = Math.max(1, (int) Math.round((y1 - y0) / POST_STEP_M));
        for (int i = posts; i >= 0 && !cantilever(s); i--) {
            post(front, y0 + (y1 - y0) * i / posts, postTop);
        }
        endWall(front, y0, y1, RAIL_M - 0.1, RAIL_M);
    }

    // ---- near touchline ---------------------------------------------------------------------------------------------

    private void near(GroundStands.Section s, PitchGeometry pitch) {
        double y = -(pitch.halfWidth() + CrowdPass.NEAR_FRONT_M - 0.25);
        double x0 = s.from(pitch);
        double x1 = s.to(pitch);
        if (cam.screenX(x1, y) < 0 || cam.screenX(x0, y) > cam.orthoWidth()) {
            return;
        }
        ViewColors.set(batch, posts(), 1f);
        int posts = Math.max(1, (int) Math.round((x1 - x0) / POST_STEP_M));
        for (int i = 0; i <= posts; i++) {
            post(x0 + (x1 - x0) * i / posts, y, RAIL_M + 0.3);
        }
        wall(x0, x1, y, RAIL_M - 0.1, RAIL_M);
        galaBunting(s.index + 20, x0, x1, y, RAIL_M + 0.8);
    }

    // ---- VIEW-GANTRY: the television camera platform (TvGantry) ----------------------------------------------------

    /** The gantry on the roof of the main stand {@code s}, a little back from the eave on the slope from (yBack, zBack) to (yFront, zFront). */
    private void tvGantry(GroundStands.Section s, double yFront, double yBack, double zBack, double zFront) {
        if (tv.kind() != TvGantry.Kind.GANTRY || s != TvGantry.mainStand(view.stands())) {
            return;
        }
        double t = 0.15;
        double y = yFront + (yBack - yFront) * t;
        double z = zFront + (zBack - zFront) * t;
        if (batch == null) {
            tvPieces++;
        } else {
            tvPieces += TvGantry.gantry(batch, white, cam, tv, view.vfxSeed(), view.ballViewX(), view.viewSeconds(),
                    view.pitch().halfLength(), y, z);
        }
    }

    /** The scaffold tower behind the far bank of {@code rows} rows. */
    private void tvTower(PitchGeometry pitch, int rows) {
        if (tv.kind() != TvGantry.Kind.TOWER) {
            return;
        }
        double y = pitch.halfWidth() + CrowdPass.FAR_FRONT_M + rows * CrowdPass.ROW_M + 0.8;
        if (batch == null) {
            tvPieces++;
        } else {
            tvPieces += TvGantry.tower(batch, white, cam, tv, view.vfxSeed(), view.ballViewX(), view.viewSeconds(),
                    pitch.halfLength(), y);
        }
    }

    // ---- GALA-02: the dressing of a gala day (GalaDressing) --------------------------------------------------------

    /** Bunting along {@code x0..x1} at ground line {@code y}, hung from height {@code z}. */
    private void galaBunting(int strand, double x0, double x1, double y, double z) {
        if (!gala.bunting() || x1 <= x0) {
            return;
        }
        if (batch == null) {
            galaPieces += GalaDressing.pennants(x0, x1);
        } else {
            galaPieces += GalaDressing.bunting(batch, white, cam, galaColours, view.vfxSeed(), strand, x0, x1, y, z);
        }
    }

    /** Flags along a roof {@code x0..x1} standing at ground line {@code y}, poles rising from height {@code z}. */
    private void galaFlags(double x0, double x1, double y, double z) {
        if (!gala.flags() || x1 <= x0) {
            return;
        }
        if (batch == null) {
            galaPieces += GalaDressing.flagXs(view.vfxSeed(), x0, x1).length;
        } else {
            galaPieces += GalaDressing.flags(batch, white, cam, galaColours, view.vfxSeed(), view.viewSeconds(), x0, x1,
                    y, z, view.windX() < 0 ? -1 : 1);
        }
    }

    /** No stands: one strand along the rope of the far touchline, on a pole at each end. */
    private void galaRope(PitchGeometry pitch) {
        double hl = pitch.halfLength();
        double y = pitch.halfWidth() + TouchlinePass.ROPE_M;
        double x0 = -0.85 * hl;
        double x1 = 0.85 * hl;
        galaBunting(0, x0, x1, y, 2.3);
        if (batch != null) {
            ViewColors.set(batch, ArtMath.WOOD_DK, 1f);
            post(x0, y, 2.5);
            post(x1, y, 2.5);
        }
    }

    // ---- flat blocks ------------------------------------------------------------------------------------------------

    /** A face across the touchline direction at ground line {@code y}, from height z0 to z1. */
    private void wall(double x0, double x1, double y, double z0, double z1) {
        double l = cam.screenX(x0, y);
        double r = cam.screenX(x1, y);
        double b = cam.screenY(y, z0);
        double t = cam.screenY(y, z1);
        rect(l, b, r - l, Math.max(1, t - b));
    }

    /** A sloping face (roof, bank) from line (yA, zA) to line (yB, zB), x0..x1, drawn a screen row at a time. */
    private void slope(double x0, double x1, double yA, double zA, double yB, double zB) {
        double sA = cam.screenY(yA, zA);
        double sB = cam.screenY(yB, zB);
        int steps = Math.max(1, (int) Math.ceil(Math.abs(sB - sA)));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double y = yA + (yB - yA) * t;
            double z = zA + (zB - zA) * t;
            double l = cam.screenX(x0, y);
            double r = cam.screenX(x1, y);
            rect(l, cam.screenY(y, z), r - l, 1);
        }
    }

    /** A side board of a stand at x, from the front (height zFront) to the back (zBack). */
    private void side(double x, double yFront, double yBack, double zFront, double zBack) {
        int steps = 6;
        for (int i = 0; i < steps; i++) {
            double ya = yFront + (yBack - yFront) * i / steps;
            double yb = yFront + (yBack - yFront) * (i + 1) / steps;
            double z = zFront + (zBack - zFront) * (i + 0.5) / steps;
            double l = Math.min(cam.screenX(x, ya), cam.screenX(x, yb));
            double r = Math.max(cam.screenX(x, ya), cam.screenX(x, yb));
            double b = cam.screenY(ya, 0);
            rect(l, b, Math.max(1, r - l), Math.max(1, cam.screenY(yb, z) - b));
        }
    }

    /** A face along an end at x (the end's back wall or front rail), y0..y1, from z0 to z1, in slices. */
    private void endWall(double x, double y0, double y1, double z0, double z1) {
        for (double y = y1; y > y0; y -= SLICE_M) {
            double ya = Math.max(y0, y - SLICE_M);
            double l = Math.min(cam.screenX(x, ya), cam.screenX(x, y));
            double r = Math.max(cam.screenX(x, ya), cam.screenX(x, y));
            double b = cam.screenY(ya, z0);
            double t = cam.screenY(y, z1);
            rect(l, b, Math.max(1, r - l), Math.max(1, t - b));
        }
    }

    /** A flat cover (roof, bank top) over an end from the front to the back at height z, y0..y1, in slices. */
    private void endSlices(double front, double back, double y0, double y1, double z) {
        for (double y = y1; y > y0; y -= SLICE_M) {
            double ya = Math.max(y0, y - SLICE_M);
            double l = Math.min(Math.min(cam.screenX(front, ya), cam.screenX(back, ya)),
                    Math.min(cam.screenX(front, y), cam.screenX(back, y)));
            double r = Math.max(Math.max(cam.screenX(front, ya), cam.screenX(back, ya)),
                    Math.max(cam.screenX(front, y), cam.screenX(back, y)));
            double b = cam.screenY(ya, z);
            double t = cam.screenY(y, z);
            rect(l, b, r - l, Math.max(1, t - b));
        }
    }

    /** A post at (x, y) from the ground to height z. */
    private void post(double x, double y, double z) {
        double w = Math.max(1, POST_M * cam.scale(y));
        double sx = cam.screenX(x, y);
        double b = cam.screenY(y, 0);
        rect(sx - w / 2, b, w, Math.max(1, cam.screenY(y, z) - b));
    }

    private void rect(double x, double y, double w, double h) {
        if (x + w < 0 || x > cam.orthoWidth()) {
            return;
        }
        batch.draw(white, (float) x, (float) y, (float) w, (float) h);
        draws++;
    }

    // ---- VIEW-ADVERTS: painted signs (GroundAdverts) ---------------------------------------------------------------

    /** Reads the era's share of sign places, the ground key and the season for this frame (0 fill = no signs). */
    private void adverts() {
        advertFill = 0;
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null || ctx.day() == null) {
            return;
        }
        advertFill = AtmosphereEmitters.share(view, GroundAdverts.EFFECT);
        advertSeason = GroundAdverts.season(ctx.day());
        advertKey = ctx.groundId() != null ? GroundSeed.mix(ctx.groundId()) : view.groundSeed();
    }

    /** Sign slots of a far-side section: its own block of places. */
    private static int farBase(GroundStands.Section s) {
        return s.side.ordinal() * 100 + s.index * 12;
    }

    /**
     * Boards of {@code site} along {@code x0..x1} at ground line {@code y}, z0..z1: one per ~10 m, each {@code use} of its
     * cell wide. A place the hash leaves bare stays bare; none when the era has no signs.
     */
    private void advertRun(GroundAdverts.Site site, int base, double x0, double x1, double y, double z0, double z1,
            double use) {
        if (advertFill <= 0 || x1 - x0 < 3) {
            return;
        }
        int n = Math.max(1, (int) Math.round((x1 - x0) / 10.0));
        double cell = (x1 - x0) / n;
        for (int i = 0; i < n; i++) {
            GroundAdverts.Sign sign = GroundAdverts.shared().pick(advertKey, advertSeason, site, base + i, advertFill);
            if (sign == null) {
                continue;
            }
            double mid = x0 + cell * (i + 0.5);
            double half = cell * use / 2;
            if (batch == null) {
                advertPieces++;
            } else if (GroundAdverts.panel(batch, white, cam, sign, mid - half, mid + half, y, z0, z1)) {
                advertPieces++;
                draws++;
            }
        }
    }

    /** Boards on an end wall at x, seen edge-on: plain colour boards, one per ~10 m of the end. */
    private void advertEnd(GroundStands.Section s, double x, double y0, double y1, double z0, double z1) {
        if (advertFill <= 0 || y1 - y0 < 3) {
            return;
        }
        int n = Math.max(1, (int) Math.round((y1 - y0) / 10.0));
        double cell = (y1 - y0) / n;
        int base = s.side.ordinal() * 100 + s.index * 12;
        for (int i = 0; i < n; i++) {
            GroundAdverts.Sign sign = GroundAdverts.shared().pick(advertKey, advertSeason, GroundAdverts.Site.HOARDING,
                    base + i, advertFill);
            if (sign == null) {
                continue;
            }
            double mid = y0 + cell * (i + 0.5);
            double half = cell * 0.4;
            if (batch == null) {
                advertPieces++;
            } else if (GroundAdverts.endBoard(batch, white, cam, sign, x, mid - half, mid + half, z0, z1)) {
                advertPieces++;
                draws++;
            }
        }
    }

    /** VIEW-ADVERTS: signs drawn (or, headless, placed) in the last frame. */
    public int advertPieces() {
        return advertPieces;
    }

    // ---- inspection -------------------------------------------------------------------------------------------------

    /** Structures (and banks, behind the crowd) this pass drew, or would draw headless, in the last frame. */
    public int pieces() {
        return pieces;
    }

    /** GALA-02: bunting pennants and flags drawn (or, headless, that would be) in the last frame. */
    public int galaPieces() {
        return galaPieces;
    }

    /** VIEW-GANTRY: the camera platform of the last frame (a gantry or a tower counts 1; none 0; BACK slot only). */
    public int tvPieces() {
        return tvPieces;
    }

    /** VIEW-GANTRY: what carries the camera in the last frame. */
    public TvGantry.Plan tvPlan() {
        return tv;
    }

    /** Flat blocks drawn in the last frame (0 headless). */
    public int draws() {
        return draws;
    }
}
