package com.rndmodgames.futtoboru.match.ecs.ai.bt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * The behaviour trees of the match AI (B-06H S2-02, MATCH_AI_HYBRID 5): every {@code engine/trees/*.json} file the
 * core pack lists in its {@code pack.json}, compiled once and indexed by when they run (restart type and side, or the
 * keeper holding the ball). At most one tree per slot. Immutable; carried by {@code AiParams#trees} so a test can pass
 * its own ({@link #NONE}: the engine's built-in routines everywhere).
 */
public final class BtLibrary {

    public static final String PACK = "gamedata/core/pack.json";
    public static final String DIR = "engine/trees/";

    /** No trees: every restart and the keeper play the engine's built-in routines. */
    public static final BtLibrary NONE = new BtLibrary(List.of());

    private final List<BtTree> trees;
    /** [restart ordinal][side] -> tree index, -1 none. */
    private final int[][] byRestart = new int[RestartType.values().length][2];
    /** TAC66-12: [restart ordinal][side][routine code] -> the side's routine tree index, -1 none (TAC66-27: by side). */
    private final int[][][] byRoutine = new int[RestartType.values().length][2][BtLeaves.MAX_ROUTINES + 1];
    private final int keeper;

    public BtLibrary(List<BtTree> trees) {
        this.trees = List.copyOf(trees);
        for (int[] row : byRestart) {
            Arrays.fill(row, -1);
        }
        for (int[][] rows : byRoutine) {
            for (int[] row : rows) {
                Arrays.fill(row, -1);
            }
        }
        int k = -1;
        for (int t = 0; t < this.trees.size(); t++) {
            BtTree tree = this.trees.get(t);
            int prev;
            if (tree.restart == BtTree.KEEPER) {
                prev = k;
                k = t;
            } else if (tree.routine > 0) {
                prev = byRoutine[tree.restart][tree.side][tree.routine];
                byRoutine[tree.restart][tree.side][tree.routine] = t;
            } else {
                prev = byRestart[tree.restart][tree.side];
                byRestart[tree.restart][tree.side] = t;
            }
            if (prev >= 0) {
                throw new IllegalArgumentException("trees: " + this.trees.get(prev).id + " and " + tree.id
                        + " run at the same moment");
            }
        }
        this.keeper = k;
    }

    /** The core pack's trees, read once on first use (class holder: no mutable static state). */
    private static final class Default {
        static final BtLibrary TREES = load();

        private static BtLibrary load() {
            String pack = read(PACK);
            if (pack == null) {
                return NONE;
            }
            List<BtTree> list = new ArrayList<>();
            JsonValue files = new JsonReader().parse(pack).get("files");
            for (JsonValue f = files == null ? null : files.child; f != null; f = f.next) {
                String name = f.asString();
                if (name.startsWith(DIR)) {
                    String json = read("gamedata/core/" + name);
                    if (json == null) {
                        throw new IllegalStateException("missing tree file " + name);
                    }
                    BtTree tree = BtCompiler.compile(json);
                    String expected = name.substring(DIR.length(), name.length() - ".json".length());
                    if (!tree.id.equals(expected)) {
                        throw new IllegalArgumentException(name + ": id `" + tree.id + "` differs from the file name");
                    }
                    list.add(tree);
                }
            }
            return new BtLibrary(list);
        }
    }

    /** The trees of the core pack (read once); {@link #NONE} without the pack. */
    public static BtLibrary loadDefault() {
        return Default.TREES;
    }

    public List<BtTree> trees() {
        return trees;
    }

    public BtTree tree(int index) {
        return trees.get(index);
    }

    /** The tree index for a restart type (ordinal) and side ({@link BtTree#SIDE_FOR}/{@code AGAINST}), -1 none. */
    public int find(int restart, int side) {
        return restart < 0 ? -1 : byRestart[restart][side];
    }

    /**
     * TAC66-12: the tree index for a restart and side when the side's tactic picks routine {@code routine} (0: none):
     * the side's routine tree when there is one (TAC66-27: the defending side's set-up too), else
     * {@link #find(int, int)}.
     */
    public int find(int restart, int side, int routine) {
        if (restart >= 0 && routine > 0 && routine <= BtLeaves.MAX_ROUTINES) {
            int t = byRoutine[restart][side][routine];
            if (t >= 0) {
                return t;
            }
        }
        return find(restart, side);
    }

    /** The keeper's tree index (holding the ball), -1 none. */
    public int keeper() {
        return keeper;
    }

    /** The largest number of named positions in any tree. */
    public int maxPositions() {
        int m = 0;
        for (BtTree t : trees) {
            m = Math.max(m, t.positions.size());
        }
        return m;
    }

    private static String read(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = BtLibrary.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
