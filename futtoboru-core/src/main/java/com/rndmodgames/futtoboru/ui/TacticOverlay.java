package com.rndmodgames.futtoboru.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;

/**
 * TACUI-DRAW: what the chosen steps of a tactic mean on the pitch, as plain shapes in metres of the pitch (x across from
 * the left touchline, y from the side's own goal line; the board's frame, {@link PitchGeometry}). It holds no libGDX and
 * draws nothing: {@link TacticBoard} draws the shapes, the sheet words the legend. A step is drawn only when the era
 * offers it ({@link TacticSteps#offered}, read from the step data, D80): no offer, nothing. Numbers are placeholders
 * (D30) except the press line and the line height, which read the step's own engine knobs.
 *
 * <ul>
 * <li>corner defence (zonal): a ring on each zone a man is assigned to (near post, far post, spot, six-yard line);
 * (man for man): a thin line from each marker's place to the spot of the man he marks;</li>
 * <li>closing: a dashed line across the pitch where the side starts to press; backs: the line height (a high line for
 * the offside trap);</li>
 * <li>the corner routine: the area it aims at.</li>
 * </ul>
 */
public final class TacticOverlay {

    public enum Kind {
        /** a ring: centre (x1, y1), radius x2 */
        ZONE,
        /** a thin line from the place of slot {@code slot} to (x2, y2), a dot at its end */
        LINK,
        /** a dashed line across the pitch at y1 */
        PRESS_LINE,
        /** a continuous thin line across the pitch at y1 */
        BACK_LINE,
        /** an outlined area (x1, y1) to (x2, y2) */
        TARGET
    }

    /** one thing drawn; {@code ink} is a board ink token ("board.ink", "board.ink.2"); {@code legend} the key of what it is */
    public record Shape(Kind kind, String legend, String ink, double x1, double y1, double x2, double y2, int slot) {
    }

    public static final TacticOverlay NONE = new TacticOverlay(List.of());

    // ----------------------------------------------------------------------------------- placeholder numbers (D30)

    /** the corner defended is the one on the right of the board (x = {@link PitchGeometry#WIDTH}) */
    static final double MID = PitchGeometry.WIDTH / 2.0, POST = PitchGeometry.GOAL_WIDTH / 2.0;
    static final double ZONE_R = 3.0;
    /** the marked men's spots in the box, ordered left to right */
    static final double[][] MARKED = { { 28, 11 }, { 30.5, 3 }, { 34, 7 }, { 37.5, 3 }, { 40, 11 }, { 34, 14.5 } };
    /** the zones, in the order they are filled: near post, far post, penalty spot, six-yard line */
    static final double[][] ZONES = { { MID + POST, 1.5 }, { MID - POST, 1.5 }, { MID, PitchGeometry.SPOT },
            { MID, PitchGeometry.SIX_DEPTH } };
    static final double OWN_THIRD = PitchGeometry.LENGTH / 3.0, HALFWAY = PitchGeometry.LENGTH / 2.0;
    /** a back line stands this far up before the step moves it, m */
    static final double LINE_BASE_M = 8;
    /** a man is a defender (assigned at a corner, part of the line) when his spot is within this depth of the keeper's */
    static final double DEFENDER_DEPTH = 0.45;

    private final List<Shape> shapes;

    TacticOverlay(List<Shape> shapes) {
        this.shapes = List.copyOf(shapes);
    }

    public List<Shape> shapes() {
        return shapes;
    }

    public boolean isEmpty() {
        return shapes.isEmpty();
    }

    /** the keys of what is drawn, once each, in order: the sheet words them as the legend line */
    public List<String> legend() {
        Set<String> keys = new LinkedHashSet<>();
        for (Shape s : shapes) {
            keys.add(s.legend());
        }
        return List.copyOf(keys);
    }

    /**
     * @param tactic the tactic whose steps are drawn
     * @param offers the steps the era offers ({@link TacticSteps#offered}); a setting or step not in them draws nothing
     * @param slots  the eleven places of the board (the men who defend a corner, the back line)
     */
    public static TacticOverlay of(Tactic tactic, List<TacticSteps.Offer> offers, List<TacticBoard.Slot> slots) {
        if (tactic == null || offers == null || offers.isEmpty()) {
            return NONE;
        }
        List<TacticBoard.Slot> defenders = new ArrayList<>();
        for (TacticBoard.Slot s : slots) {
            if (s.index() > 0 && s.depth() <= DEFENDER_DEPTH) {
                defenders.add(s);
            }
        }
        List<Shape> out = new ArrayList<>();
        for (TacticSteps.Offer o : offers) {
            Step step = held(tactic, o);
            if (step == null) {
                continue;
            }
            switch (o.setting().id()) {
            case "cornerDefence" -> cornerDefence(step, defenders, out);
            case "closing" -> closing(step, out);
            case "backs" -> backs(step, slots, out);
            case "corners" -> corner(step, out);
            default -> {
            }
            }
        }
        return out.isEmpty() ? NONE : new TacticOverlay(out);
    }

    /** the step the tactic holds in the offered setting, only when the era offers that step */
    private static Step held(Tactic tactic, TacticSteps.Offer o) {
        String id = tactic.getStep(o.setting().id());
        if (id == null) {
            id = o.setting().defaultId();
        }
        for (Step s : o.steps()) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }

    private static void cornerDefence(Step step, List<TacticBoard.Slot> men, List<Shape> out) {
        double code = knob(step, "cornerDefence");
        if (code == 1 && !men.isEmpty()) { // zonal: a zone for each man assigned, up to the zones there are
            for (int i = 0; i < Math.min(men.size(), ZONES.length); i++) {
                out.add(new Shape(Kind.ZONE, "tb_ov_zonal", "board.ink", ZONES[i][0], ZONES[i][1], ZONE_R, 0, -1));
            }
        } else if (code == 2 && !men.isEmpty()) { // man for man: each marker to the spot of his man, left to right
            List<TacticBoard.Slot> byX = new ArrayList<>(men); // x grows as lateral falls
            byX.sort(Comparator.comparingDouble((TacticBoard.Slot s) -> -s.lateral()));
            int n = Math.min(byX.size(), MARKED.length);
            for (int i = 0; i < n; i++) {
                double[] spot = MARKED[spread(i, n, MARKED.length)];
                out.add(new Shape(Kind.LINK, "tb_ov_man", "board.ink", 0, 0, spot[0], spot[1], byX.get(i).index()));
            }
        }
    }

    /** the i-th of n men to the spots across the {@code total} marked spots, keeping their left-to-right order */
    private static int spread(int i, int n, int total) {
        return n >= total ? i : (int) Math.round(i * (total - 1) / (double) Math.max(1, n - 1));
    }

    private static void closing(Step step, List<Shape> out) {
        double from = knob(step, "pressFromM");
        double y = from > 0 ? PitchGeometry.LENGTH - from : "goToMan".equals(step.id()) ? OWN_THIRD : HALFWAY;
        out.add(new Shape(Kind.PRESS_LINE, "tb_ov_press", "board.ink", 0, y, 0, y, -1));
    }

    private static void backs(Step step, List<TacticBoard.Slot> slots, List<Shape> out) {
        double top = 0;
        int n = 0;
        for (TacticBoard.Slot s : slots) {
            if (s.index() > 0 && s.depth() <= DEFENDER_DEPTH) {
                top += s.depth();
                n++;
            }
        }
        if (n == 0) {
            return;
        }
        double base = PitchGeometry.LENGTH * (PitchGeometry.KEEPER_AT
                + top / n * (PitchGeometry.FRONT_AT - PitchGeometry.KEEPER_AT));
        double y = base + LINE_BASE_M + knob(step, "lineBiasM");
        out.add(new Shape(Kind.BACK_LINE, "tb_ov_line", "board.ink.2", 0, y, 0, y, -1));
    }

    private static void corner(Step step, List<Shape> out) {
        double r = knob(step, "cornerRoutine");
        double w = PitchGeometry.WIDTH;
        double[] a = switch ((int) r) { // x1, y1, x2, y2; the corner is taken from the right (x = width)
        case 1 -> new double[] { MID + 1, 0, MID + 9, 6 };
        case 2 -> new double[] { MID - 9, 0, MID - 1, 8 };
        case 3 -> new double[] { w - 10, 0, w, 12 };
        case 4 -> new double[] { MID - 8, PitchGeometry.AREA_DEPTH, MID + 8, PitchGeometry.AREA_DEPTH + 7 };
        default -> null;
        };
        if (a != null) {
            String key = switch ((int) r) {
            case 1 -> "tb_ov_corner_near";
            case 2 -> "tb_ov_corner_far";
            case 3 -> "tb_ov_corner_short";
            default -> "tb_ov_corner_edge";
            };
            out.add(new Shape(Kind.TARGET, key, "board.ink", a[0], a[1], a[2], a[3], -1));
        }
    }

    private static double knob(Step step, String name) {
        Double v = step.ecs().knobs().get(name);
        return v == null ? 0 : v;
    }
}
