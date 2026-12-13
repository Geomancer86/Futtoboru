package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import java.util.List;

/**
 * One compiled behaviour tree of {@code gamedata/core/engine/trees/} (B-06H stage 2, MATCH_AI_HYBRID 5), flattened
 * by {@link BtCompiler} into int and double arrays so {@link BtRunner} resumes and steps it without recursion or
 * allocation. A file holds two roots, the taker's and everybody else's ({@link #takerRoot}, {@link #othersRoot}),
 * plus who takes and where the others stand. Immutable after compiling.
 */
public final class BtTree {

    /** Node kinds. */
    public static final int SEQ = 0, SEL = 1, NOT = 2, COND = 3, ACT = 4, WAIT = 5, CHANCE = 6;

    /** {@link #side}: the tree runs for the restart side, its opponents, or the keeper holding the ball. */
    public static final int SIDE_FOR = 0, SIDE_AGAINST = 1;
    /** {@link #restart}: a {@code RestartType} ordinal, or this for the keeper's tree. */
    public static final int KEEPER = -2;

    public final String id;
    public final int restart;
    public final int side;
    /**
     * TAC66-12: the set-piece routine this tree plays (0: the restart's base tree; else the index + 1 of
     * {@link BtLeaves#routines(int)} for its restart). A routine tree runs instead of the base tree for a side whose
     * tactic picks that routine.
     */
    public final int routine;
    /** Taker: rating name ({@code BtRatings}) or null for the engine's rule; pool of slot lines; search radius, m. */
    public final String takerRating;
    public final List<String> takerPool;
    public final double takerNearM;
    /** Named positions (metres out from the goal line, across with + toward the ball's flank), and who goes there. */
    public final List<String> positions;
    public final double[] posOut, posAcross;
    /** Per position: the rating that picks the man ("best:heading" -> "heading"). */
    public final List<String> assign;
    /**
     * TAC66-27: per position, where the man's planned run starts ([out, across] as the positions; NaN: no run, he
     * stands on his position).
     */
    public final double[] runOut, runAcross;

    // flattened nodes
    final int[] kind;
    final int[] parent;
    final int[] firstChild;
    final int[] childCount;
    /** Index among the parent's children. */
    final int[] nth;
    final int[] leaf;
    final int[] arg;
    /** WAIT: seconds (-1 none) and max seconds; CHANCE: p. */
    final double[] num;
    final double[] num2;
    final int[] children;
    public final int takerRoot;
    public final int othersRoot;

    BtTree(String id, int restart, int side, String takerRating, List<String> takerPool, double takerNearM,
            List<String> positions, double[] posOut, double[] posAcross, List<String> assign, int[] kind,
            int[] parent, int[] firstChild, int[] childCount, int[] nth, int[] leaf, int[] arg, double[] num,
            double[] num2, int[] children, int takerRoot, int othersRoot, int routine, double[] runOut,
            double[] runAcross) {
        this.id = id;
        this.restart = restart;
        this.side = side;
        this.routine = routine;
        this.takerRating = takerRating;
        this.takerPool = List.copyOf(takerPool);
        this.takerNearM = takerNearM;
        this.positions = List.copyOf(positions);
        this.posOut = posOut;
        this.posAcross = posAcross;
        this.assign = List.copyOf(assign);
        this.kind = kind;
        this.parent = parent;
        this.firstChild = firstChild;
        this.childCount = childCount;
        this.nth = nth;
        this.leaf = leaf;
        this.arg = arg;
        this.num = num;
        this.num2 = num2;
        this.children = children;
        this.takerRoot = takerRoot;
        this.othersRoot = othersRoot;
        this.runOut = runOut;
        this.runAcross = runAcross;
    }

    /** TAC66-27: position {@code q} has a planned run. */
    public boolean hasRun(int q) {
        return q >= 0 && q < runOut.length && !Double.isNaN(runOut[q]);
    }

    /** Number of nodes (both roots). */
    public int size() {
        return kind.length;
    }

    public int kind(int node) {
        return kind[node];
    }

    public int leaf(int node) {
        return leaf[node];
    }

    public int arg(int node) {
        return arg[node];
    }

    public int parent(int node) {
        return parent[node];
    }

    public int childCount(int node) {
        return childCount[node];
    }

    /** The {@code k}-th child of {@code node}. */
    public int child(int node, int k) {
        return children[firstChild[node] + k];
    }

    /** A canonical text of the compiled nodes (round-trip and change tests). */
    public String dump() {
        StringBuilder sb = new StringBuilder(id).append(':');
        for (int n = 0; n < kind.length; n++) {
            sb.append(' ').append(n).append('[').append(kind[n]).append(',').append(parent[n]).append(',')
                    .append(childCount[n]).append(',').append(leaf[n]).append(',').append(arg[n]).append(',')
                    .append(num[n]).append(',').append(num2[n]).append(']');
        }
        return sb.toString();
    }
}
