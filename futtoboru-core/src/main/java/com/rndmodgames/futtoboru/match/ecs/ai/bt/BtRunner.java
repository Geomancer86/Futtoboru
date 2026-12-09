package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;

/**
 * Steps a compiled {@link BtTree} for one man (B-06H S2-01, MATCH_AI_HYBRID 5). The cursor ({@code btNode}, the leaf
 * he is on, and {@code btSince}, the tick he reached it) lives in his {@link BrainComponent}, hashed. One tick resumes
 * at the cursor and walks on through finished leaves (a sequence goes on after a success, a selector after a
 * failure, {@code not} inverts) until a leaf is RUNNING or the root finishes. Parent links instead of a stack: no
 * recursion, no allocation. Draws only for {@code chance} nodes, one per evaluation, from the man's own fork.
 */
public final class BtRunner {

    private final double tickHz;

    public BtRunner(double tickHz) {
        this.tickHz = tickHz;
    }

    /**
     * Steps {@code tree} from {@code root} for {@code agent}. A cursor of another tree or root starts at the root's
     * first leaf. Returns RUNNING (the cursor stays), or SUCCESS / FAILURE (the root finished; the cursor is cleared,
     * so the next call starts over).
     */
    public int tick(BtTree tree, int treeIndex, int root, BrainComponent br, BtLeaves.Host host, int agent, long tick,
            RandomSource rng) {
        int n = br.btNode;
        if (br.btTree != treeIndex || br.btRoot != root || n < 0) {
            br.btTree = treeIndex;
            br.btRoot = root;
            n = descend(tree, root);
            br.btSince = tick;
        }
        int status = leaf(tree, n, br, host, agent, tick, rng);
        while (true) {
            if (status == BtLeaves.RUNNING) {
                br.btNode = n;
                return status;
            }
            boolean next = false;
            while (!next) {
                if (n == root) {
                    br.btNode = -1;
                    return status;
                }
                int p = tree.parent[n];
                int k = tree.kind[p];
                int sibling = tree.nth[n] + 1;
                boolean more = sibling < tree.childCount[p];
                if (k == BtTree.NOT) {
                    status = status == BtLeaves.SUCCESS ? BtLeaves.FAILURE : BtLeaves.SUCCESS;
                    n = p;
                } else if (more && (k == BtTree.SEQ ? status == BtLeaves.SUCCESS : status == BtLeaves.FAILURE)) {
                    n = descend(tree, tree.children[tree.firstChild[p] + sibling]);
                    br.btSince = tick;
                    next = true;
                } else {
                    n = p;
                }
            }
            status = leaf(tree, n, br, host, agent, tick, rng);
        }
    }

    /** The first leaf under {@code node}. */
    private static int descend(BtTree tree, int node) {
        int n = node;
        while (tree.childCount[n] > 0) {
            n = tree.children[tree.firstChild[n]];
        }
        return n;
    }

    private int leaf(BtTree tree, int n, BrainComponent br, BtLeaves.Host host, int agent, long tick,
            RandomSource rng) {
        switch (tree.kind[n]) {
            case BtTree.COND:
            case BtTree.ACT:
                return host.leaf(tree.leaf[n], tree.arg[n], agent);
            case BtTree.WAIT: {
                long waited = tick - br.btSince;
                if (tree.leaf[n] >= 0) {
                    if (host.leaf(tree.leaf[n], tree.arg[n], agent) == BtLeaves.SUCCESS) {
                        return BtLeaves.SUCCESS;
                    }
                    return waited >= Math.round(tree.num2[n] * tickHz) ? BtLeaves.SUCCESS : BtLeaves.RUNNING;
                }
                return waited >= Math.round(tree.num[n] * tickHz) ? BtLeaves.SUCCESS : BtLeaves.RUNNING;
            }
            case BtTree.CHANCE:
                return rng.nextDouble() < tree.num[n] ? BtLeaves.SUCCESS : BtLeaves.FAILURE;
            default:
                throw new IllegalStateException("not a leaf: node " + n + " of " + tree.id);
        }
    }
}
