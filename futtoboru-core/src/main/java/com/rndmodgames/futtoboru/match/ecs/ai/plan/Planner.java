package com.rndmodgames.futtoboru.match.ecs.ai.plan;

/**
 * GOAP short plans (B-06H stage 3, S3-01; MATCH_AI_HYBRID 6): forward A* over a {@code long} of symbols, the port of
 * DarkBlade's planner cut down for a per-think budget. Heuristic: goal symbols still missing times the cheapest allowed
 * action (admissible). Ties go by (f, g, insertion order), and children are inserted in action order, so the earlier
 * action wins a tie.
 *
 * <p>Limits: depth at most {@link #MAX_DEPTH} (and the caller's, from his Football sense), at most {@link #MAX_NODES}
 * nodes created: when the pool fills before a goal is reached there is no plan. One instance per decision system, used
 * serially: a node pool, a binary heap of node indices and an open-addressing closed table of {@link #CLOSED} keys
 * with a generation stamp (no clearing). No collections, no boxing, no allocation per plan, no random draws.
 */
public final class Planner {

    public static final int MAX_NODES = 128;
    public static final int MAX_DEPTH = 3;
    /** Closed table size (a power of two, twice the pool). */
    public static final int CLOSED = 256;

    private final long[] pre;
    private final long[] neg;
    private final long[] add;
    private final long[] del;
    private final int actions;

    // node pool
    private final long[] state = new long[MAX_NODES];
    private final int[] parent = new int[MAX_NODES];
    private final int[] action = new int[MAX_NODES];
    private final double[] g = new double[MAX_NODES];
    private final double[] f = new double[MAX_NODES];
    private final int[] depth = new int[MAX_NODES];
    private int nodes;
    // open heap of node indices (a node's index is its insertion order)
    private final int[] heap = new int[MAX_NODES];
    private int heapSize;
    // closed table
    private final long[] closedKey = new long[CLOSED];
    private final int[] closedGen = new int[CLOSED];
    private int gen;

    private final int[] result = new int[MAX_DEPTH];
    private int resultLength;
    private double resultCost;
    private int expanded;

    /**
     * @param pre  per action, the symbols that must be set
     * @param neg  per action, the symbols that must be clear
     * @param add  per action, the symbols it sets
     * @param del  per action, the symbols it clears
     */
    public Planner(long[] pre, long[] neg, long[] add, long[] del) {
        if (pre.length != neg.length || pre.length != add.length || pre.length != del.length || pre.length > 63) {
            throw new IllegalArgumentException("action tables");
        }
        this.pre = pre.clone();
        this.neg = neg.clone();
        this.add = add.clone();
        this.del = del.clone();
        this.actions = pre.length;
    }

    /** The planner over {@link FootballActions}. */
    public static Planner football() {
        return new Planner(FootballActions.PRE, FootballActions.NEG, FootballActions.ADD, FootballActions.DEL);
    }

    /** Whether action {@code k} applies in {@code s}. */
    public boolean applies(int k, long s) {
        return (s & pre[k]) == pre[k] && (s & neg[k]) == 0;
    }

    /** The state after action {@code k} in {@code s}. */
    public long apply(int k, long s) {
        return (s & ~del[k]) | add[k];
    }

    /**
     * Plans from {@code start} to a state holding every {@code goal} symbol, using only actions whose bit is set in
     * {@code allowed}, at most {@code maxDepth} steps, action {@code k} costing {@code cost[k]} (positive). Returns the
     * plan's length (0: no plan, or the goal already holds), the steps in {@link #step}.
     */
    public int plan(long start, long goal, int maxDepth, long allowed, double[] cost) {
        resultLength = 0;
        resultCost = 0;
        expanded = 0;
        int limit = Math.min(maxDepth, MAX_DEPTH);
        if (limit <= 0 || (start & goal) == goal) {
            return 0;
        }
        double hStep = Double.MAX_VALUE;
        for (int k = 0; k < actions; k++) {
            if ((allowed >>> k & 1L) != 0 && cost[k] < hStep) {
                hStep = cost[k];
            }
        }
        if (hStep == Double.MAX_VALUE) {
            return 0;
        }
        if (++gen == 0) {
            java.util.Arrays.fill(closedGen, 0);
            gen = 1;
        }
        nodes = 0;
        heapSize = 0;
        push(start, -1, -1, 0, h(start, goal, hStep), 0);
        while (heapSize > 0) {
            int n = pop();
            long s = state[n];
            if ((s & goal) == goal) {
                return reconstruct(n);
            }
            if (!close(s)) {
                continue;
            }
            expanded++;
            if (depth[n] >= limit) {
                continue;
            }
            for (int k = 0; k < actions; k++) {
                if ((allowed >>> k & 1L) == 0 || !applies(k, s)) {
                    continue;
                }
                long t = apply(k, s);
                if (t == s) {
                    continue;
                }
                if (nodes == MAX_NODES) {
                    return 0; // the node cap: no plan
                }
                double gc = g[n] + cost[k];
                push(t, n, k, gc, gc + h(t, goal, hStep), depth[n] + 1);
            }
        }
        return 0;
    }

    /** Step {@code k} of the last plan (a {@link FootballActions} index). */
    public int step(int k) {
        return result[k];
    }

    public int length() {
        return resultLength;
    }

    /** Cost of the last plan. */
    public double cost() {
        return resultCost;
    }

    /** Nodes created by the last call. */
    public int nodes() {
        return nodes;
    }

    /** Nodes expanded by the last call. */
    public int expanded() {
        return expanded;
    }

    private static double h(long s, long goal, double hStep) {
        return Long.bitCount(goal & ~s) * hStep;
    }

    private int reconstruct(int n) {
        int len = depth[n];
        resultLength = len;
        resultCost = g[n];
        for (int m = n, k = len - 1; k >= 0; m = parent[m], k--) {
            result[k] = action[m];
        }
        return len;
    }

    /** Adds {@code s} to the closed table; false if it was already there. */
    private boolean close(long s) {
        long z = s * 0x9E3779B97F4A7C15L;
        int i = (int) (z >>> 56) & (CLOSED - 1);
        while (closedGen[i] == gen) {
            if (closedKey[i] == s) {
                return false;
            }
            i = (i + 1) & (CLOSED - 1);
        }
        closedGen[i] = gen;
        closedKey[i] = s;
        return true;
    }

    private void push(long s, int par, int act, double gc, double fc, int d) {
        int n = nodes++;
        state[n] = s;
        parent[n] = par;
        action[n] = act;
        g[n] = gc;
        f[n] = fc;
        depth[n] = d;
        int i = heapSize++;
        while (i > 0) {
            int up = (i - 1) >> 1;
            if (!less(n, heap[up])) {
                break;
            }
            heap[i] = heap[up];
            i = up;
        }
        heap[i] = n;
    }

    private int pop() {
        int top = heap[0];
        int last = heap[--heapSize];
        int i = 0;
        while (true) {
            int l = 2 * i + 1;
            if (l >= heapSize) {
                break;
            }
            int r = l + 1;
            int m = r < heapSize && less(heap[r], heap[l]) ? r : l;
            if (!less(heap[m], last)) {
                break;
            }
            heap[i] = heap[m];
            i = m;
        }
        if (heapSize > 0) {
            heap[i] = last;
        }
        return top;
    }

    /** Order of the open list: f, then g, then insertion order. */
    private boolean less(int a, int b) {
        if (f[a] != f[b]) {
            return f[a] < f[b];
        }
        if (g[a] != g[b]) {
            return g[a] < g[b];
        }
        return a < b;
    }
}
