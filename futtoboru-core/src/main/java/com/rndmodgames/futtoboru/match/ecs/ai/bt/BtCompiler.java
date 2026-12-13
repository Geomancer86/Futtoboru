package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * Compiles one tree file of {@code gamedata/core/engine/trees/} into a {@link BtTree} (B-06H S2-01/S2-02,
 * MATCH_AI_HYBRID 5). Runs at load only (recursion and lists are fine here, never in a tick). Throws on anything the
 * runner cannot play: an unknown node kind, leaf, argument, position, rating or slot line, a condition used as an
 * action or the reverse, numbers out of range. {@code tools/data/validate.py} checks the same rules.
 *
 * <p>Node forms: {@code {"seq": [..]}}, {@code {"sel": [..]}}, {@code {"not": node}}, {@code {"cond": "name[:arg]"}},
 * {@code {"act": "name[:arg]"}}, {@code {"wait": {"s": 1.0}}} or {@code {"wait": {"until": "cond", "maxS": 6}}} (on
 * {@code maxS} the wait succeeds: the routine goes on), {@code {"chance": {"p": 0.5}}} (one draw each evaluation).
 */
public final class BtCompiler {

    /** The ratings a taker or a position may be picked by ({@code SkillComponent} field names). */
    public static final List<String> RATINGS = List.of("kicking", "technique", "heading", "handling", "dribbling",
            "tackling", "concentration", "jumping", "courage", "determination", "leadership", "perception",
            "positioning", "teamwork", "longShots", "trickShots", "oneTwos", "freeKicks", "cornerKicks",
            "penaltyKicks", "throwIns", "marking", "areaControl", "punching", "rushingOut", "areaPositioning");
    /** Slot lines of a taker pool ({@code Position.Line} names). */
    public static final List<String> LINES = List.of("GOAL", "BACK", "HALF", "FORWARD");

    private final List<Integer> kind = new ArrayList<>();
    private final List<Integer> parent = new ArrayList<>();
    private final List<Integer> nth = new ArrayList<>();
    private final List<Integer> leaf = new ArrayList<>();
    private final List<Integer> arg = new ArrayList<>();
    private final List<Double> num = new ArrayList<>();
    private final List<Double> num2 = new ArrayList<>();
    private final List<List<Integer>> kids = new ArrayList<>();
    private List<String> positions = List.of();
    private String id = "?";

    private BtCompiler() {
    }

    /** Compiles the text of one tree file. */
    public static BtTree compile(String json) {
        return compile(new JsonReader().parse(json));
    }

    public static BtTree compile(JsonValue root) {
        return new BtCompiler().tree(root);
    }

    private BtTree tree(JsonValue root) {
        id = root.getString("id", null);
        if (id == null || id.isEmpty()) {
            throw err("a tree needs an `id`");
        }
        for (JsonValue k = root.child; k != null; k = k.next) {
            if (!List.of("id", "when", "taker", "positions", "assign", "runs", "taker_tree", "others_tree",
                    "confidence", "sources", "notes").contains(k.name)) {
                throw err("unknown field `" + k.name + "`");
            }
        }
        JsonValue when = root.get("when");
        if (when == null) {
            throw err("a tree needs `when`");
        }
        int restart;
        int side;
        int routine = 0;
        if (when.has("keeper")) {
            if (!"holding".equals(when.getString("keeper"))) {
                throw err("`when.keeper` must be `holding`");
            }
            restart = BtTree.KEEPER;
            side = BtTree.SIDE_FOR;
        } else {
            String r = when.getString("restart", "");
            restart = -1;
            for (RestartType t : RestartType.values()) {
                if (t.name().equals(r)) {
                    restart = t.ordinal();
                }
            }
            if (restart < 0) {
                throw err("`when.restart` must be a restart type, not `" + r + "`");
            }
            String s = when.getString("side", "");
            side = "for".equals(s) ? BtTree.SIDE_FOR : "against".equals(s) ? BtTree.SIDE_AGAINST : -1;
            if (side < 0) {
                throw err("`when.side` must be `for` or `against`");
            }
            String rt = when.getString("routine", null);
            if (rt != null) {
                List<String> allowed = BtLeaves.routines(restart, side); // TAC66-27: the defending side's set-ups too
                if (!allowed.contains(rt)) {
                    throw err("`when.routine` `" + rt + "` must be one of " + allowed + " on this side");
                }
                routine = allowed.indexOf(rt) + 1;
            }
        }
        for (JsonValue w = when.child; w != null; w = w.next) {
            if (!List.of("keeper", "restart", "side", "routine").contains(w.name)) {
                throw err("unknown field `when." + w.name + "`");
            }
        }
        String takerRating = null;
        List<String> pool = new ArrayList<>();
        double nearM = 0;
        JsonValue tk = root.get("taker");
        if (tk != null) {
            if (side != BtTree.SIDE_FOR || restart == BtTree.KEEPER) {
                throw err("only a restart side's tree names a taker");
            }
            takerRating = rating(tk.getString("rating", ""), "taker.rating");
            JsonValue pl = tk.get("pool");
            if (pl == null || pl.child == null) {
                throw err("`taker.pool` must list slot lines");
            }
            for (JsonValue l = pl.child; l != null; l = l.next) {
                if (!LINES.contains(l.asString())) {
                    throw err("unknown slot line `" + l.asString() + "` in taker.pool");
                }
                pool.add(l.asString());
            }
            nearM = number(tk.get("nearM"), 1, 200, "taker.nearM");
        }
        List<String> names = new ArrayList<>();
        JsonValue ps = root.get("positions");
        double[] out = new double[ps == null ? 0 : ps.size];
        double[] across = new double[out.length];
        for (JsonValue p = ps == null ? null : ps.child; p != null; p = p.next) {
            if (!p.isArray() || p.size != 2) {
                throw err("position `" + p.name + "` must be [out, across]");
            }
            out[names.size()] = number(p.get(0), 0, 60, "positions." + p.name + "[0]");
            across[names.size()] = number(p.get(1), -45, 45, "positions." + p.name + "[1]");
            names.add(p.name);
        }
        positions = names;
        List<String> assign = new ArrayList<>();
        JsonValue as = root.get("assign");
        for (String n : names) {
            String a = as == null ? null : as.getString(n, null);
            if (a == null || !a.startsWith("best:")) {
                throw err("position `" + n + "` needs `assign` \"best:<rating>\"");
            }
            assign.add(rating(a.substring(5), "assign." + n));
        }
        for (JsonValue a = as == null ? null : as.child; a != null; a = a.next) {
            if (!names.contains(a.name)) {
                throw err("assign names unknown position `" + a.name + "`");
            }
        }
        // TAC66-27: a named position's planned run starts here ([out, across], as the positions)
        double[] runOut = new double[out.length];
        double[] runAcross = new double[out.length];
        java.util.Arrays.fill(runOut, Double.NaN);
        java.util.Arrays.fill(runAcross, Double.NaN);
        JsonValue rs = root.get("runs");
        for (JsonValue p = rs == null ? null : rs.child; p != null; p = p.next) {
            int q = names.indexOf(p.name);
            if (q < 0) {
                throw err("runs names unknown position `" + p.name + "`");
            }
            if (!p.isArray() || p.size != 2) {
                throw err("run `" + p.name + "` must be [out, across]");
            }
            runOut[q] = number(p.get(0), 0, 60, "runs." + p.name + "[0]");
            runAcross[q] = number(p.get(1), -45, 45, "runs." + p.name + "[1]");
        }
        JsonValue tt = root.get("taker_tree");
        JsonValue ot = root.get("others_tree");
        if (tt == null && ot == null) {
            throw err("a tree needs `taker_tree` or `others_tree`");
        }
        if (restart == BtTree.KEEPER && ot != null) {
            throw err("the keeper's tree has only `taker_tree` (the man holding the ball)");
        }
        int takerRoot = tt == null ? -1 : node(tt, -1, 0);
        int othersRoot = ot == null ? -1 : node(ot, -1, 0);
        int n = kind.size();
        int[] k = ints(kind);
        int[] first = new int[n];
        int[] count = new int[n];
        List<Integer> flat = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            first[i] = flat.size();
            count[i] = kids.get(i).size();
            flat.addAll(kids.get(i));
        }
        return new BtTree(id, restart, side, takerRating, pool, nearM, names, out, across, assign, k, ints(parent),
                first, count, ints(nth), ints(leaf), ints(arg), doubles(num), doubles(num2), ints(flat), takerRoot,
                othersRoot, routine, runOut, runAcross);
    }

    private int node(JsonValue v, int par, int index) {
        if (v == null || !v.isObject() || v.size != 1) {
            throw err("a node is an object with one key (seq, sel, not, cond, act, wait, chance)");
        }
        JsonValue body = v.child;
        int me = kind.size();
        kind.add(0);
        parent.add(par);
        nth.add(index);
        leaf.add(-1);
        arg.add(-1);
        num.add(-1.0);
        num2.add(-1.0);
        kids.add(new ArrayList<>());
        switch (body.name) {
            case "seq":
            case "sel": {
                kind.set(me, "seq".equals(body.name) ? BtTree.SEQ : BtTree.SEL);
                if (!body.isArray() || body.size == 0) {
                    throw err("`" + body.name + "` needs a non-empty list");
                }
                int k = 0;
                for (JsonValue c = body.child; c != null; c = c.next) {
                    kids.get(me).add(node(c, me, k++));
                }
                break;
            }
            case "not":
                kind.set(me, BtTree.NOT);
                kids.get(me).add(node(body, me, 0));
                break;
            case "cond":
            case "act": {
                boolean cond = "cond".equals(body.name);
                kind.set(me, cond ? BtTree.COND : BtTree.ACT);
                int[] la = leafRef(body.asString());
                if (BtLeaves.isCondition(la[0]) != cond) {
                    throw err("`" + body.asString() + "` is " + (cond ? "an action" : "a condition") + ", not "
                            + (cond ? "a condition" : "an action"));
                }
                leaf.set(me, la[0]);
                arg.set(me, la[1]);
                break;
            }
            case "wait": {
                kind.set(me, BtTree.WAIT);
                if (body.has("s")) {
                    num.set(me, number(body.get("s"), 0, 60, "wait.s"));
                } else if (body.has("until")) {
                    int[] la = leafRef(body.getString("until"));
                    if (!BtLeaves.isCondition(la[0])) {
                        throw err("wait.until needs a condition, not `" + body.getString("until") + "`");
                    }
                    leaf.set(me, la[0]);
                    arg.set(me, la[1]);
                    num2.set(me, number(body.get("maxS"), 0, 60, "wait.maxS"));
                } else {
                    throw err("`wait` needs `s` or `until` + `maxS`");
                }
                break;
            }
            case "chance":
                kind.set(me, BtTree.CHANCE);
                num.set(me, number(body.get("p"), 0, 1, "chance.p"));
                break;
            default:
                throw err("unknown node kind `" + body.name + "`");
        }
        return me;
    }

    /** {leaf id, argument index} of "name[:arg]". */
    private int[] leafRef(String text) {
        if (text == null) {
            throw err("a leaf name is a string");
        }
        int colon = text.indexOf(':');
        String name = colon < 0 ? text : text.substring(0, colon);
        String a = colon < 0 ? null : text.substring(colon + 1);
        int id = BtLeaves.id(name);
        if (id < 0) {
            throw err("unknown leaf `" + name + "`");
        }
        int kindOfArg = BtLeaves.argKind(id);
        if (kindOfArg == BtLeaves.ARG_NONE) {
            if (a != null) {
                throw err("leaf `" + name + "` takes no argument");
            }
            return new int[] {id, -1};
        }
        if (a == null) {
            throw err("leaf `" + name + "` needs an argument");
        }
        int idx = kindOfArg == BtLeaves.ARG_POSITION ? positions.indexOf(a) : BtLeaves.argValues(id).indexOf(a);
        if (idx < 0) {
            throw err("unknown " + (kindOfArg == BtLeaves.ARG_POSITION ? "position" : "argument") + " `" + a
                    + "` for `" + name + "`");
        }
        return new int[] {id, idx};
    }

    private String rating(String r, String what) {
        if (!RATINGS.contains(r)) {
            throw err(what + ": unknown rating `" + r + "`");
        }
        return r;
    }

    private double number(JsonValue v, double lo, double hi, String what) {
        if (v == null || !v.isNumber()) {
            throw err(what + " must be a number");
        }
        double d = v.asDouble();
        if (!(d >= lo && d <= hi)) {
            throw err(what + " = " + d + " outside " + lo + ".." + hi);
        }
        return d;
    }

    private IllegalArgumentException err(String msg) {
        return new IllegalArgumentException("trees/" + id + ".json: " + msg);
    }

    private static int[] ints(List<Integer> l) {
        int[] a = new int[l.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = l.get(i);
        }
        return a;
    }

    private static double[] doubles(List<Double> l) {
        double[] a = new double[l.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = l.get(i);
        }
        return a;
    }
}
