package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * VIEW-ENGRAVE (FUT-03 D-14): the data and the pixels of the small engraving cards of the match stats (a shot map, a
 * possession bar, tally gates for shots, saves and fouls). Read-only: it reads the stored event log (a SHOT keeps where
 * it was kicked, a GOAL where it crossed), never the simulation. The cards are painted on the CPU, one RGBA8888 int an
 * art pixel, row by row from the top, in three theme colours (paper, ink, soft ink) and the goal accent, like a
 * newsprint woodcut: a hatched ground, ink rules, and every mark knocked out of the hatching by a paper halo.
 */
public final class StatEngraving {

    /** shot map, art pixels */
    public static final int MAP_W = 88, MAP_H = 56;
    /** the pitch inside the map's frame, art pixels */
    static final int PITCH_X0 = 4, PITCH_Y0 = 4, PITCH_W = 80, PITCH_H = 48;
    /** possession bar, art pixels */
    public static final int BAR_W = 88, BAR_H = 7;
    /** tally gates: a gate of five is {@link #GATE_W} wide, gates {@link #GATE_GAP} apart, at most {@link #MAX_GATES} */
    static final int GATE_W = 8, GATE_GAP = 1, MAX_GATES = 4, TALLY_H = 7;
    /** a tally's art width: room for every gate and a plus beyond them */
    public static final int TALLY_W = MAX_GATES * (GATE_W + GATE_GAP) + 5;
    /** the half pitch in metres the map is scaled to at least (a match's events stretch it when they go further) */
    static final double MIN_HALF_LENGTH_M = 50.0, MIN_HALF_WIDTH_M = 32.0;
    /** a goal follows a shot of its side within this many seconds to ring that shot (else it is a mark of its own) */
    static final double GOAL_AFTER_SHOT_S = 8.0;

    private StatEngraving() {
    }

    /**
     * One shot on the map, normalised: {@code u} along the length, 0 the halfway line, +1 the goal line the home side
     * attacks on the map (right; the away side's shots are on the left, at -1), {@code v} across, -1..+1.
     */
    public record ShotMark(boolean home, double u, double v, boolean goal) {
    }

    // ---- data ------------------------------------------------------------------------------------------------------

    /**
     * The shots of a stored log as marks: each SHOT where it was kicked, ringed when a goal of its side followed
     * within {@link #GOAL_AFTER_SHOT_S}; a goal no shot led to (a scrimmage, a rebound off a man) is a ringed mark
     * where it crossed. Own goals are no shot of anyone's and are left off. The ends come from the toss and change at
     * half-time; a log without a toss takes the end nearer the shot.
     *
     * @return the marks in log order, empty for a null log
     */
    public static List<ShotMark> shotMarks(MatchEventLog log) {
        List<ShotMark> out = new ArrayList<>();
        if (log == null) {
            return out;
        }
        double halfL = MIN_HALF_LENGTH_M;
        double halfW = MIN_HALF_WIDTH_M;
        for (int i = 0; i < log.size(); i++) {
            MatchEventType t = log.type(i);
            if (t == MatchEventType.SHOT || t == MatchEventType.GOAL) {
                MatchEvent e = log.get(i);
                halfL = Math.max(halfL, Math.abs(e.x()));
                halfW = Math.max(halfW, Math.abs(e.y()));
            }
        }
        int homeAttacks = 0; // +1 east, -1 west, 0 unknown (no toss)
        int[] lastShot = { -1, -1 };
        long[] lastShotTick = { 0, 0 };
        long window = Math.round(GOAL_AFTER_SHOT_S * log.tickHz());
        for (int i = 0; i < log.size(); i++) {
            MatchEventType t = log.type(i);
            if (t == null) {
                continue;
            }
            switch (t) {
                case TOSS: {
                    MatchEvent e = log.get(i);
                    PitchEnd[] ends = PitchEnd.values();
                    int defends = e.data() >= 0 && e.data() < ends.length ? ends[e.data()].sign() : 0;
                    homeAttacks = e.side() == Team.HOME ? -defends : defends;
                    break;
                }
                case HALF_TIME:
                    homeAttacks = -homeAttacks;
                    break;
                case SHOT: {
                    MatchEvent e = log.get(i);
                    if (e.side() == null) {
                        break;
                    }
                    boolean home = e.side() == Team.HOME;
                    out.add(mark(home, e.x(), e.y(), homeAttacks, halfL, halfW, false));
                    lastShot[e.side().ordinal()] = out.size() - 1;
                    lastShotTick[e.side().ordinal()] = e.tick();
                    break;
                }
                case GOAL: {
                    MatchEvent e = log.get(i);
                    if (e.side() == null || e.ownGoal()) {
                        break;
                    }
                    int s = e.side().ordinal();
                    int idx = lastShot[s];
                    if (idx >= 0 && e.tick() - lastShotTick[s] <= window && !out.get(idx).goal()) {
                        ShotMark m = out.get(idx);
                        out.set(idx, new ShotMark(m.home(), m.u(), m.v(), true));
                    } else {
                        out.add(mark(e.side() == Team.HOME, e.x(), e.y(), homeAttacks, halfL, halfW, true));
                    }
                    lastShot[s] = -1;
                    break;
                }
                default:
                    break;
            }
        }
        return out;
    }

    /**
     * A mark on the map. The side's attacked end is turned to its side of the map (home right, away left); turning an
     * end round is a half turn, so the width flips with it and a shot from the left wing stays on the left wing.
     */
    static ShotMark mark(boolean home, double x, double y, int homeAttacks, double halfL, double halfW, boolean goal) {
        int attacks = homeAttacks == 0 ? (x < 0 ? -1 : 1) : home ? homeAttacks : -homeAttacks;
        int wanted = home ? 1 : -1;
        int turn = attacks == wanted ? 1 : -1;
        double u = clamp(x * turn / halfL);
        double v = clamp(y * turn / halfW);
        return new ShotMark(home, u, v, goal);
    }

    private static double clamp(double d) {
        return Math.max(-1.0, Math.min(1.0, d));
    }

    /**
     * The home side's share of a possession bar {@code inner} art pixels wide, in whole pixels: the two shares are
     * taken in proportion (so 49% / 50% after rounding still fills the bar), a side with any share keeps at least one
     * pixel and a side with none gets none.
     *
     * @return home pixels 0..inner, or -1 when either share is unknown (negative)
     */
    public static int homePixels(int homePct, int awayPct, int inner) {
        if (homePct < 0 || awayPct < 0 || inner <= 0) {
            return -1;
        }
        int total = homePct + awayPct;
        if (total == 0) {
            return inner / 2;
        }
        int px = (int) Math.round((double) homePct * inner / total);
        if (homePct > 0 && px == 0) {
            px = 1;
        }
        if (awayPct > 0 && px == inner) {
            px = inner - 1;
        }
        return px;
    }

    // ---- pixels ----------------------------------------------------------------------------------------------------

    /** The card's colours, RGBA8888: paper, ink, soft ink (hatching), the goal accent. */
    public record Inks(int paper, int ink, int soft, int goal) {
    }

    /** the ring of a goal mark, centred, {@code #} = ink */
    static final String[] RING = {
            "..###..",
            ".#...#.",
            "#.....#",
            "#..#..#",
            "#.....#",
            ".#...#.",
            "..###..",
    };
    /** a shot mark */
    static final String[] DOT = {
            ".#.",
            "###",
            ".#.",
    };

    /** the woodcut ground: a sparse diagonal hatch */
    static boolean hatch(int x, int y) {
        return (x + y) % 4 == 0;
    }

    /** the shot map: a framed, hatched pitch with its halfway line, centre spot and goals, the marks over it */
    public static int[] shotMap(List<ShotMark> marks, Inks c) {
        int[] px = new int[MAP_W * MAP_H];
        java.util.Arrays.fill(px, c.paper());
        // the card's frame: a rule on the edge
        rect(px, MAP_W, 0, 0, MAP_W, MAP_H, c.ink());
        // the ground
        for (int y = PITCH_Y0; y < PITCH_Y0 + PITCH_H; y++) {
            for (int x = PITCH_X0; x < PITCH_X0 + PITCH_W; x++) {
                if (hatch(x, y)) {
                    px[y * MAP_W + x] = c.soft();
                }
            }
        }
        rect(px, MAP_W, PITCH_X0, PITCH_Y0, PITCH_W, PITCH_H, c.ink());
        int mid = PITCH_X0 + PITCH_W / 2;
        for (int y = PITCH_Y0; y < PITCH_Y0 + PITCH_H; y++) {
            px[y * MAP_W + mid] = c.ink();
        }
        int cy = PITCH_Y0 + PITCH_H / 2;
        fill(px, MAP_W, mid - 1, cy - 1, 3, 2, c.ink());
        // the goals: 8 yards of a pitch about 70 wide, drawn outside the line
        int goal = 6;
        fill(px, MAP_W, PITCH_X0 - 2, cy - goal / 2, 2, goal, c.ink());
        fill(px, MAP_W, PITCH_X0 + PITCH_W, cy - goal / 2, 2, goal, c.ink());
        // shots first, goals over them
        for (int pass = 0; pass < 2; pass++) {
            for (ShotMark m : marks) {
                if (m.goal() != (pass == 1)) {
                    continue;
                }
                int x = mapX(m.u());
                int y = mapY(m.v());
                stamp(px, m.goal() ? RING : DOT, x, y, m.goal() ? c.goal() : c.ink(), c.paper());
            }
        }
        return px;
    }

    /** art column of a mark's {@code u} (inside the pitch's lines) */
    static int mapX(double u) {
        int mid = PITCH_X0 + PITCH_W / 2;
        return Math.max(PITCH_X0 + 1, Math.min(PITCH_X0 + PITCH_W - 2, mid + (int) Math.round(u * (PITCH_W / 2 - 1))));
    }

    /** art row of a mark's {@code v} (+1 at the top) */
    static int mapY(double v) {
        int cy = PITCH_Y0 + PITCH_H / 2;
        return Math.max(PITCH_Y0 + 1, Math.min(PITCH_Y0 + PITCH_H - 2, cy - (int) Math.round(v * (PITCH_H / 2 - 1))));
    }

    /** a stamp centred on (cx, cy): its ink, and a paper halo one pixel round it knocked out of the ground */
    private static void stamp(int[] px, String[] shape, int cx, int cy, int ink, int paper) {
        int h = shape.length;
        int w = shape[0].length();
        int x0 = cx - w / 2;
        int y0 = cy - h / 2;
        for (int y = -1; y <= h; y++) {
            for (int x = -1; x <= w; x++) {
                if (near(shape, x, y)) {
                    set(px, MAP_W, MAP_H, x0 + x, y0 + y, paper);
                }
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (shape[y].charAt(x) == '#') {
                    set(px, MAP_W, MAP_H, x0 + x, y0 + y, ink);
                }
            }
        }
    }

    private static boolean near(String[] shape, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int sx = x + dx;
                int sy = y + dy;
                if (sy >= 0 && sy < shape.length && sx >= 0 && sx < shape[sy].length() && shape[sy].charAt(sx) == '#') {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The possession bar: a ruled box, the home share solid ink from the left, the away share hatched, a paper notch
     * where they meet; null when the shares are unknown.
     */
    public static int[] possessionBar(int homePct, int awayPct, Inks c) {
        int inner = BAR_W - 2;
        int home = homePixels(homePct, awayPct, inner);
        if (home < 0) {
            return null;
        }
        int[] px = new int[BAR_W * BAR_H];
        java.util.Arrays.fill(px, c.paper());
        rect(px, BAR_W, 0, 0, BAR_W, BAR_H, c.ink());
        for (int y = 1; y < BAR_H - 1; y++) {
            for (int x = 1; x < BAR_W - 1; x++) {
                boolean homeSide = x - 1 < home;
                if (homeSide) {
                    px[y * BAR_W + x] = c.ink();
                } else if ((x + y) % 3 == 0) {
                    px[y * BAR_W + x] = c.soft();
                }
            }
        }
        if (home > 0 && home < inner) {
            for (int y = 1; y < BAR_H - 1; y++) {
                px[y * BAR_W + 1 + home] = c.paper();
            }
        }
        return px;
    }

    /**
     * A reporter's tally of {@code n}: gates of five (four strokes and a bar across), at most {@link #MAX_GATES}
     * gates and a plus beyond them, reading from the left; {@code rightAligned} packs them to the right (the home
     * side's, so both tallies grow away from the label between them).
     */
    public static int[] tally(int n, boolean rightAligned, Inks c) {
        int[] px = new int[TALLY_W * TALLY_H];
        int count = Math.max(0, Math.min(n, MAX_GATES * 5));
        int gates = (count + 4) / 5;
        boolean plus = n > MAX_GATES * 5;
        int used = gates == 0 ? 0 : gates * (GATE_W + GATE_GAP) - GATE_GAP;
        if (plus) {
            used += 5;
        }
        int x0 = rightAligned ? TALLY_W - used : 0;
        for (int g = 0; g < gates; g++) {
            int strokes = Math.min(5, count - g * 5);
            int gx = x0 + g * (GATE_W + GATE_GAP);
            for (int s = 0; s < Math.min(4, strokes); s++) {
                for (int y = 0; y < TALLY_H; y++) {
                    set(px, TALLY_W, TALLY_H, gx + 1 + s * 2, y, c.ink());
                }
            }
            if (strokes == 5) { // the bar across every stroke, bottom left to top right
                for (int y = 0; y < TALLY_H; y++) {
                    int dx = Math.round(y * (GATE_W - 1) / (float) (TALLY_H - 1));
                    set(px, TALLY_W, TALLY_H, gx + GATE_W - 1 - dx, y, c.ink());
                }
            }
        }
        if (plus) {
            int cx = x0 + used - 2;
            int cy = TALLY_H / 2;
            for (int d = -1; d <= 1; d++) {
                set(px, TALLY_W, TALLY_H, cx + d, cy, c.ink());
                set(px, TALLY_W, TALLY_H, cx, cy + d, c.ink());
            }
        }
        return px;
    }

    private static void rect(int[] px, int w, int x0, int y0, int rw, int rh, int c) {
        for (int x = x0; x < x0 + rw; x++) {
            px[y0 * w + x] = c;
            px[(y0 + rh - 1) * w + x] = c;
        }
        for (int y = y0; y < y0 + rh; y++) {
            px[y * w + x0] = c;
            px[y * w + x0 + rw - 1] = c;
        }
    }

    private static void fill(int[] px, int w, int x0, int y0, int rw, int rh, int c) {
        for (int y = y0; y < y0 + rh; y++) {
            for (int x = x0; x < x0 + rw; x++) {
                px[y * w + x] = c;
            }
        }
    }

    private static void set(int[] px, int w, int h, int x, int y, int c) {
        if (x >= 0 && x < w && y >= 0 && y < h) {
            px[y * w + x] = c;
        }
    }
}
