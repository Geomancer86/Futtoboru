package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * B-06H S2-01/S2-02 (MATCH_AI_HYBRID 5, 11): the behaviour-tree compiler, runner and library with toy leaves:
 * round-trip, resuming mid-sequence, selector fallback, inversion, waits, chance determinism, load errors, the core
 * pack's trees, and no allocation per step.
 */
class BtRunnerTest {

    /** A toy host: each leaf answers from a script (a status per call, the last one repeated); counts calls. */
    static final class Toy implements BtLeaves.Host {
        final int[][] script = new int[64][];
        final int[] calls = new int[64];

        Toy on(String leaf, int... statuses) {
            script[BtLeaves.id(leaf)] = statuses;
            return this;
        }

        @Override
        public int leaf(int leaf, int arg, int agent) {
            int[] s = script[leaf];
            int k = calls[leaf]++;
            return s == null ? BtLeaves.SUCCESS : s[Math.min(k, s.length - 1)];
        }
    }

    private static final int R = BtLeaves.RUNNING, S = BtLeaves.SUCCESS, F = BtLeaves.FAILURE;

    private static BtTree toy(String takerTree) {
        return BtCompiler.compile("{\"id\":\"toy\",\"when\":{\"restart\":\"CORNER_KICK\",\"side\":\"for\"},"
                + "\"positions\":{\"a\":[5,2],\"b\":[6,-3]},\"assign\":{\"a\":\"best:heading\",\"b\":\"best:jumping\"},"
                + "\"taker_tree\":" + takerTree + "}");
    }

    private static int run(BtTree t, BrainComponent br, BtLeaves.Host host, long tick) {
        return new BtRunner(10).tick(t, 0, t.takerRoot, br, host, 0, tick, RandomSource.seeded(1));
    }

    @Test
    void theRunnerResumesMidSequenceWithoutReEvaluatingFinishedLeaves() {
        BtTree t = toy("{\"seq\":[{\"cond\":\"restartReady\"},{\"act\":\"goToBall\"},{\"act\":\"kick:shot\"}]}");
        Toy host = new Toy().on("goToBall", R, R, S);
        BrainComponent br = new BrainComponent();
        assertEquals(R, run(t, br, host, 1));
        int cursor = br.btNode;
        assertEquals(R, run(t, br, host, 2));
        assertEquals(cursor, br.btNode, "still on goToBall");
        assertEquals(S, run(t, br, host, 3), "goToBall done, the kick follows in the same step");
        assertEquals(1, host.calls[BtLeaves.C_RESTART_READY], "the condition before the running leaf ran once");
        assertEquals(3, host.calls[BtLeaves.A_GO_TO_BALL]);
        assertEquals(1, host.calls[BtLeaves.A_KICK]);
        assertEquals(-1, br.btNode, "finished: the next step starts over");
    }

    @Test
    void aSelectorFallsBackAndNotInverts() {
        BtTree t = toy("{\"sel\":[{\"seq\":[{\"cond\":\"mateFree:b\"},{\"act\":\"cornerTo:b\"}]},"
                + "{\"seq\":[{\"not\":{\"cond\":\"rules.penalties\"}},{\"act\":\"cornerTo:a\"}]}]}");
        Toy host = new Toy().on("mateFree", F).on("rules.penalties", F);
        assertEquals(S, run(t, new BrainComponent(), host, 1));
        assertEquals(1, host.calls[BtLeaves.A_CORNER_TO], "one corner, to a");
        Toy free = new Toy().on("mateFree", S);
        assertEquals(S, run(t, new BrainComponent(), free, 1));
        assertEquals(0, free.calls[BtLeaves.C_PENALTIES], "the first branch won: the second never ran");
        Toy gated = new Toy().on("mateFree", F).on("rules.penalties", S);
        assertEquals(F, run(t, new BrainComponent(), gated, 1), "both branches fail");
    }

    @Test
    void waitsCountTicksAtTheRunnersRateAndAnUntilWaitGoesOnAtItsLimit() {
        BtTree t = toy("{\"seq\":[{\"wait\":{\"s\":1.0}},{\"act\":\"goToBall\"}]}");
        BrainComponent br = new BrainComponent();
        Toy host = new Toy();
        for (long tick = 100; tick < 110; tick++) {
            assertEquals(R, run(t, br, host, tick), "tick " + tick);
        }
        assertEquals(S, run(t, br, host, 110), "1 s at 10 Hz");
        BtTree u = toy("{\"seq\":[{\"wait\":{\"until\":\"restartReady\",\"maxS\":0.5}},{\"act\":\"goToBall\"}]}");
        BrainComponent b2 = new BrainComponent();
        Toy never = new Toy().on("restartReady", F);
        for (long tick = 0; tick < 5; tick++) {
            assertEquals(R, run(u, b2, never, tick));
        }
        assertEquals(S, run(u, b2, never, 5), "the limit reached: the routine goes on");
        Toy ready = new Toy().on("restartReady", F, S);
        BrainComponent b3 = new BrainComponent();
        assertEquals(R, run(u, b3, ready, 0));
        assertEquals(S, run(u, b3, ready, 1));
    }

    @Test
    void chanceDrawsFromTheGivenForkOnlyAndRepeatsForTheSameSeed() {
        BtTree t = toy("{\"sel\":[{\"seq\":[{\"chance\":{\"p\":0.5}},{\"act\":\"cornerTo:b\"}]},{\"act\":\"cornerTo:a\"}]}");
        BtRunner runner = new BtRunner(10);
        StringBuilder a = new StringBuilder();
        StringBuilder b = new StringBuilder();
        for (StringBuilder sb : List.of(a, b)) {
            RandomSource rng = RandomSource.seeded(7).fork("ai:bt:3");
            Toy host = new Toy();
            BrainComponent br = new BrainComponent();
            for (int k = 0; k < 40; k++) {
                runner.tick(t, 0, t.takerRoot, br, host, 0, k, rng);
                sb.append(host.calls[BtLeaves.A_CORNER_TO]);
            }
        }
        assertEquals(a.toString(), b.toString(), "same fork, same choices");
        assertNotEquals(a.toString(), "0".repeat(40), "the tree played");
    }

    @Test
    void theCompilerRoundTripsAndRejectsWhatTheRunnerCannotPlay() {
        String text = "{\"seq\":[{\"cond\":\"zone:near\"},{\"act\":\"crossTo:a\"}]}";
        assertEquals(toy(text).dump(), toy(text).dump(), "the same file compiles to the same nodes");
        assertNotEquals(toy(text).dump(), toy("{\"act\":\"crossTo:a\"}").dump());
        BtTree t = toy(text);
        assertEquals(BtTree.SEQ, t.kind(t.takerRoot));
        assertEquals(2, t.childCount(t.takerRoot));
        assertEquals(BtLeaves.ZONE_NEAR, t.arg(t.child(t.takerRoot, 0)));
        assertEquals(0, t.arg(t.child(t.takerRoot, 1)), "position a");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"act\":\"dance\"}"), "unknown leaf");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"act\":\"cornerTo:c\"}"), "unknown position");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"act\":\"restartReady\"}"), "a condition as act");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"cond\":\"zone:far\"}"), "unknown argument");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"seq\":[]}"), "empty sequence");
        assertThrows(IllegalArgumentException.class, () -> toy("{\"chance\":{\"p\":2}}"), "p out of range");
        assertThrows(IllegalArgumentException.class, () -> BtCompiler.compile(
                "{\"id\":\"x\",\"when\":{\"restart\":\"CORNER\",\"side\":\"for\"},\"taker_tree\":{\"act\":\"goToBall\"}}"),
                "unknown restart");
        assertThrows(IllegalArgumentException.class, () -> BtCompiler.compile(
                "{\"id\":\"x\",\"when\":{\"restart\":\"CORNER_KICK\",\"side\":\"for\"},"
                        + "\"taker\":{\"rating\":\"charisma\",\"pool\":[\"HALF\"],\"nearM\":9},\"taker_tree\":{\"act\":\"goToBall\"}}"),
                "unknown rating");
    }

    @Test
    void theCorePackHasOneTreePerRoutine() {
        BtLibrary lib = BtLibrary.loadDefault();
        assertEquals(20, lib.trees().size()); // TAC66-12: 10 base trees + 7 set-piece routines; TAC66-27: + the edge corner, zonal and man set-ups
        assertEquals("corner_for", lib.tree(lib.find(RestartType.CORNER_KICK.ordinal(), BtTree.SIDE_FOR)).id);
        assertEquals("corner_against", lib.tree(lib.find(RestartType.CORNER_KICK.ordinal(), BtTree.SIDE_AGAINST)).id);
        assertEquals("penalty_against", lib.tree(lib.find(RestartType.PENALTY_KICK.ordinal(), BtTree.SIDE_AGAINST)).id);
        assertEquals("keeper_1888", lib.tree(lib.keeper()).id);
        assertEquals(-1, lib.find(RestartType.THROW_IN.ordinal(), BtTree.SIDE_AGAINST), "no tree: built-in");
        assertEquals(-1, BtLibrary.NONE.find(RestartType.KICK_OFF.ordinal(), BtTree.SIDE_FOR));
        BtTree corner = lib.tree(lib.find(RestartType.CORNER_KICK.ordinal(), BtTree.SIDE_FOR));
        assertEquals(List.of("near-post", "far-post", "edge"), corner.positions);
        assertEquals("cornerKicks", corner.takerRating);
        assertThrows(IllegalArgumentException.class, () -> new BtLibrary(List.of(corner, corner)), "two at once");
    }

    @Test
    void steppingATreeAllocatesNothing() {
        BtTree t = toy("{\"sel\":[{\"seq\":[{\"chance\":{\"p\":0.3}},{\"wait\":{\"s\":0.2}},{\"act\":\"cornerTo:b\"}]},"
                + "{\"seq\":[{\"not\":{\"cond\":\"mateFree:a\"}},{\"act\":\"cornerTo:a\"}]}]}");
        BtRunner runner = new BtRunner(30);
        RandomSource rng = RandomSource.seeded(5).fork("ai:bt:0");
        Toy host = new Toy().on("mateFree", F, S, F, F, S);
        BrainComponent br = new BrainComponent();
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        for (int k = 0; k < 20_000; k++) {
            runner.tick(t, 0, t.takerRoot, br, host, 0, k, rng); // warm up
        }
        for (int i = 0; i < 100; i++) {
            mx.getThreadAllocatedBytes(tid);
        }
        long min = Long.MAX_VALUE;
        for (int round = 0; round < 5; round++) {
            long before = mx.getThreadAllocatedBytes(tid);
            for (int k = 0; k < 20_000; k++) {
                runner.tick(t, 0, t.takerRoot, br, host, 0, k, rng);
            }
            min = Math.min(min, mx.getThreadAllocatedBytes(tid) - before);
        }
        assertTrue(min < 1024, "allocated " + min + " bytes over 20 000 steps");
    }
}
