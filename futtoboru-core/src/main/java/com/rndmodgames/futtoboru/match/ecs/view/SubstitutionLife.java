package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * VIEW-SUBS: the substitutes in the viewer (1965 on, where the season's Laws allow a substitute). Each side has a small
 * bench on the near touchline with its unused substitutes on it; when the engine records a substitution
 * ({@link MatchEventType#SUBSTITUTION}, at a dead ball) the replaced man walks off to his side's bench, the substitute
 * walks on from it, and a caption names the change. Before substitutes existed there is no bench at all.
 *
 * <p>The viewer only reads: the substitution comes from the event log the match screen already gives the viewer, the
 * bench men from the {@code BenchComponent} entities, the names from {@link ActorLabels.Names}. The engine puts the
 * substitute into the replaced man's body at the halfway touchline at once; the view hides that body while the
 * substitute walks on and draws the replaced man as a walker from where he last stood. Every place and motion is a
 * function of (event tick, view seconds): the same match draws the same walk, and the clock stops while paused. No
 * random source. Every length, speed and time here is {@code placeholder} (D30).
 */
public final class SubstitutionLife {

    /** Metres of the men's feet beyond the near touchline, and the back board and front rail around them. */
    public static final double SEAT_M = 1.8, BOARD_M = 1.3, RAIL_M = 2.1;
    /** Space between two men on the bench, m; the share of the half length each bench stands off the halfway line. */
    public static final double SEAT_GAP_M = 0.95, CENTRE_SHARE = 0.14;
    /** Walking pace off and on, m/s, and the shortest and longest a walk lasts, s. */
    public static final double OFF_MPS = 2.0, ON_MPS = 2.4, MIN_WALK_S = 1.5, MAX_WALK_S = 4.0;
    /** The caption stays this long after the change, s, and fades over its last {@link #FADE_S}. */
    public static final double CAPTION_S = 5.0, FADE_S = 1.0;
    /** Most places on a bench the view lays out. */
    public static final int MAX_PLACES = 12;
    static final int MAX_SLOTS = 32;

    /** Words, by key; {0} is the man coming on, {1} the man going off. */
    public static final String KEY_NAMED = "view_subs_caption";
    public static final String KEY_ON_UNNAMED = "view_subs_caption_unnamed_on";
    public static final String KEY_BARE = "view_subs_caption_bare";

    /** One man the pass draws beside the pitch: a walker, or a man sitting on a bench. */
    public static final class Figure {
        public int team;
        /** The slot he took (walkers) or the bench place (men on the bench). */
        public int slot;
        public int key;
        public boolean seated;
        /** True for a substitute who has not come on, sitting on his bench. */
        public boolean sitter;
        /** True for the substitute on his way on (his body is still hidden), false for the replaced man or a sitter. */
        public boolean comingOn;
        public double x, y, vx, vy;
        public int place;
    }

    private static final class Walk {
        int team;
        int slot;
        int place;
        double start;
        double fromX, fromY;
        double seatX, seatY;
        double offDur;
        double onDur;
        String off;
        String on;
    }

    private MatchEventLog log;
    private int read;
    private final List<Walk> walks = new ArrayList<>();
    private final double[][] lastX = new double[2][MAX_SLOTS];
    private final double[][] lastY = new double[2][MAX_SLOTS];
    private final boolean[][] seen = new boolean[2][MAX_SLOTS];
    private final int[] places = new int[2];
    private final int[][] benchKey = new int[2][MAX_PLACES];
    private final boolean[][] benchUsed = new boolean[2][MAX_PLACES];
    private int ghostBase = 64;
    private boolean rule;
    private boolean ruleKnown;
    private double halfLength = 52.5;
    private double halfWidth = 34;
    private final List<Figure> figures = new ArrayList<>();
    private int figureCount;

    /** The match's event log, read from its first event (null: no substitution is ever shown). */
    public void setEventLog(MatchEventLog log) {
        this.log = log;
        this.read = 0;
        this.walks.clear();
    }

    /** The season's rule: substitutes allowed. Unset, the bench is drawn when a side names men for it. */
    public void setRule(boolean substitutesAllowed) {
        this.rule = substitutesAllowed;
        this.ruleKnown = true;
    }

    /** The pitch the benches stand beside (view pitch, metres). */
    public void setPitch(double halfLength, double halfWidth) {
        this.halfLength = halfLength;
        this.halfWidth = halfWidth;
    }

    /** Starts a frame's bench list: nothing named yet. */
    public void clearBench() {
        places[0] = 0;
        places[1] = 0;
        figureCount = 0;
    }

    /** One named substitute of {@code team} on bench place {@code place}, his entity key, and whether he has come on. */
    public void addBench(int team, int place, int key, boolean used) {
        if (team < 0 || team > 1 || place < 0 || place >= MAX_PLACES) {
            return;
        }
        places[team] = Math.max(places[team], place + 1);
        ghostBase = Math.max(ghostBase, key + 1);
        benchKey[team][place] = key;
        benchUsed[team][place] = used;
    }

    /** True when a bench is drawn for this match: the era's rule allows substitutes and a side named some. */
    public boolean hasBench() {
        return (!ruleKnown || rule) && (places[0] > 0 || places[1] > 0);
    }

    /** Places laid out on the bench of {@code team} this frame (0: no bench). */
    public int places(int team) {
        return hasBench() ? places[team] : 0;
    }

    // ---- places (pure) ---------------------------------------------------------------------------------------------

    /** Ground y of the men on the benches (near touchline). */
    public static double seatY(double halfWidth) {
        return -(halfWidth + SEAT_M);
    }

    /** Ground x of bench place {@code place} of {@code n} for {@code team} (home west of the halfway line, away east). */
    public static double seatX(int team, int n, int place, double halfLength) {
        double centre = (team == 0 ? -1 : 1) * CENTRE_SHARE * halfLength;
        return centre + (place - (Math.max(1, n) - 1) / 2.0) * SEAT_GAP_M;
    }

    /** Length of a bench, m, and the x of its middle. */
    public static double benchLength(int n) {
        return Math.max(1, n) * SEAT_GAP_M + 0.6;
    }

    public static double benchCentre(int team, double halfLength) {
        return (team == 0 ? -1 : 1) * CENTRE_SHARE * halfLength;
    }

    static double walkSeconds(double dist, double mps) {
        return Math.max(MIN_WALK_S, Math.min(MAX_WALK_S, dist / mps));
    }

    // ---- the frame -------------------------------------------------------------------------------------------------

    /** Remembers where the body of (team, slot) stood this frame, to start the walk off from if he is replaced. */
    public void note(int team, int slot, double x, double y) {
        if (team < 0 || team > 1 || slot < 0 || slot >= MAX_SLOTS) {
            return;
        }
        lastX[team][slot] = x;
        lastY[team][slot] = y;
        seen[team][slot] = true;
    }

    /**
     * Reads the substitutions logged up to {@code tick}: each starts a walk at view time {@code now}. Call before
     * {@link #note} of the same frame, so the walk starts where the man stood before the engine moved him.
     */
    public void read(long tick, double now, ActorLabels.Names names) {
        if (log == null) {
            return;
        }
        for (; read < log.size() && log.tick(read) <= tick; read++) {
            if (log.type(read) == MatchEventType.SUBSTITUTION) {
                start(log.get(read), now, names);
            }
        }
    }

    private void start(MatchEvent e, double now, ActorLabels.Names names) {
        int team = e.side().ordinal();
        int slot = MatchEvent.refSlot(e.actor());
        int place = e.data() & 0xFF;
        if (slot < 0 || slot >= MAX_SLOTS || place >= MAX_PLACES) {
            return;
        }
        int n = Math.max(places[team], place + 1);
        Walk w = new Walk();
        w.team = team;
        w.slot = slot;
        w.place = place;
        w.start = now;
        w.seatX = seatX(team, n, place, halfLength);
        w.seatY = seatY(halfWidth);
        w.fromX = seen[team][slot] ? lastX[team][slot] : w.seatX;
        w.fromY = seen[team][slot] ? lastY[team][slot] : 0;
        w.offDur = walkSeconds(Math.hypot(w.fromX - w.seatX, w.fromY - w.seatY), OFF_MPS);
        w.off = names == null ? null : names.surname(team, slot);
        w.on = names == null ? null : names.benchSurname(team, place);
        w.onDur = MIN_WALK_S; // set from the body's place when it is drawn
        walks.add(w);
    }

    /** True while the substitute of (team, slot) is still walking on: his body stays out of the picture. */
    public boolean hides(int team, int slot, double now) {
        for (Walk w : walks) {
            if (w.team == team && w.slot == slot && now - w.start < w.onDur) {
                return true;
            }
        }
        return false;
    }

    /** The walkers and sitters of this frame at view time {@code now}; the objects are reused every frame. */
    public List<Figure> figures(double now) {
        figureCount = 0;
        if (!hasBench() && walks.isEmpty()) {
            return figures.subList(0, 0);
        }
        double sy = seatY(halfWidth);
        for (int team = 0; team < 2; team++) {
            for (int p = 0; p < places[team]; p++) {
                if (benchUsed[team][p]) {
                    continue; // his seat holds the replaced man, below
                }
                Figure f = next();
                f.team = team;
                f.slot = p;
                f.place = p;
                f.key = benchKey[team][p];
                f.seated = true;
                f.sitter = true;
                f.comingOn = false;
                f.x = seatX(team, places[team], p, halfLength);
                f.y = sy;
                f.vx = 0;
                f.vy = 0;
            }
        }
        for (Walk w : walks) {
            double since = Math.max(0, now - w.start);
            Figure off = next();
            off.team = w.team;
            off.slot = w.slot;
            off.place = w.place;
            off.key = ghostBase + w.team * MAX_PLACES + w.place; // his own chooser state, apart from the body's
            off.comingOn = false;
            off.sitter = false;
            if (since >= w.offDur) {
                off.seated = true;
                off.x = w.seatX;
                off.y = w.seatY;
                off.vx = 0;
                off.vy = 0;
            } else {
                double s = since / w.offDur;
                off.seated = false;
                off.x = w.fromX + (w.seatX - w.fromX) * s;
                off.y = w.fromY + (w.seatY - w.fromY) * s;
                off.vx = (w.seatX - w.fromX) / w.offDur;
                off.vy = (w.seatY - w.fromY) / w.offDur;
            }
            double tx = lastX[w.team][w.slot];
            double ty = lastY[w.team][w.slot];
            w.onDur = walkSeconds(Math.hypot(tx - w.seatX, ty - w.seatY), ON_MPS);
            if (since < w.onDur) {
                Figure on = next();
                on.team = w.team;
                on.slot = w.slot;
                on.place = w.place;
                on.key = benchKey[w.team][w.place];
                on.seated = false;
                on.comingOn = true;
                on.sitter = false;
                double s = since / w.onDur;
                on.x = w.seatX + (tx - w.seatX) * s;
                on.y = w.seatY + (ty - w.seatY) * s;
                on.vx = (tx - w.seatX) / w.onDur;
                on.vy = (ty - w.seatY) / w.onDur;
            }
        }
        return figures.subList(0, figureCount);
    }

    private Figure next() {
        if (figureCount == figures.size()) {
            figures.add(new Figure());
        }
        return figures.get(figureCount++);
    }

    // ---- the caption -----------------------------------------------------------------------------------------------

    /** The caption of the latest change within {@link #CAPTION_S} of {@code now}, or null. Words from {@code words}. */
    public String caption(double now, UnaryOperator<String> words) {
        Walk w = latest(now);
        if (w == null || words == null) {
            return null;
        }
        boolean off = w.off != null && !w.off.isBlank();
        boolean on = w.on != null && !w.on.isBlank();
        if (off && on) {
            return words.apply(KEY_NAMED).replace("{0}", w.on).replace("{1}", w.off);
        }
        if (off) {
            return words.apply(KEY_ON_UNNAMED).replace("{0}", w.off);
        }
        return words.apply(KEY_BARE);
    }

    /** 1 for the first {@link #CAPTION_S} - {@link #FADE_S} seconds of the caption, then fading to 0. */
    public float captionAlpha(double now) {
        Walk w = latest(now);
        if (w == null) {
            return 0;
        }
        double left = CAPTION_S - (now - w.start);
        return (float) Math.max(0, Math.min(1, left / FADE_S));
    }

    private Walk latest(double now) {
        for (int i = walks.size() - 1; i >= 0; i--) {
            Walk w = walks.get(i);
            double since = now - w.start;
            if (since >= 0 && since < CAPTION_S) {
                return w;
            }
        }
        return null;
    }

    /** Substitutions the view has begun to show. */
    public int changes() {
        return walks.size();
    }
}
