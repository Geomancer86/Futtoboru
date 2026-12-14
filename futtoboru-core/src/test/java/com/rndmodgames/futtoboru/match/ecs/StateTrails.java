package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * A-02 test helper: plays a match keeping its per-minute {@link StateTrail}, says where two runs part, and checks a
 * run against a stored golden trail so a golden failure reads "first bad minute N" instead of only a final-hash
 * mismatch.
 *
 * <p>Golden trails live in {@code src/test/resources/ecs-golden/<name>.trail}. When a change is meant to move the
 * simulation (re-pin), run the golden test once with {@code -Dfuttoboru.golden.write=true} from the module directory:
 * the trails are rewritten (the final-hash check then still fails until the constants are set to each trail's last
 * line).
 */
public final class StateTrails {

    static final String WRITE_PROPERTY = "futtoboru.golden.write";
    private static final Path DIR = Paths.get("src", "test", "resources", "ecs-golden");

    /** A finished match and its trail. */
    public record Run(EcsMatchResult result, StateTrail trail) {
    }

    private StateTrails() {
    }

    public static Run play(EcsMatchEngine engine, EcsMatchInput input, RandomSource rng) {
        return play(engine, input, rng, -1, null);
    }

    /**
     * Plays the match; when {@code atTick >= 0}, {@code poke} touches the world once {@code atTick} ticks are played
     * (tests use it to make a run diverge on purpose).
     */
    static Run play(EcsMatchEngine engine, EcsMatchInput input, RandomSource rng, long atTick,
            Consumer<MatchWorld> poke) {
        EcsMatchEngine.Live live = engine.start(input, rng);
        while (!live.finished()) {
            if (poke != null && live.ticksDone() == atTick) {
                poke.accept(live.world());
            }
            live.tick();
        }
        return new Run(live.result(), live.trail());
    }

    /** The first minute where the two runs diverge, -1 when they never do. */
    static int firstBadMinute(Run expected, Run actual) {
        return StateTrail.firstDivergence(expected.trail(), actual.trail());
    }

    /** {@link StateTrail#report} for two runs: null when they agree. */
    static String report(Run expected, Run actual) {
        return StateTrail.report(expected.trail(), actual.trail());
    }

    /**
     * Checks {@code run} against the golden trail {@code name} and the golden final hash. On a mismatch the message
     * names the first bad minute.
     */
    public static void assertGolden(String name, long goldenFinalHash, Run run) {
        StateTrail actual = run.trail();
        if (Boolean.getBoolean(WRITE_PROPERTY)) {
            write(name, actual);
        }
        StateTrail golden = load(name);
        assertEquals(goldenFinalHash, golden.at(golden.size() - 1),
                () -> name + ".trail does not end on the golden final hash " + Long.toHexString(goldenFinalHash)
                        + " (re-pin both)");
        String bad = StateTrail.report(golden, actual);
        if (bad != null) {
            fail(name + ": " + bad + "; final " + Long.toHexString(run.result().finalStateHash()) + ", golden "
                    + Long.toHexString(goldenFinalHash) + " " + run.result());
        }
        assertEquals(goldenFinalHash, run.result().finalStateHash(), name + ": final hash");
    }

    /**
     * As {@link #assertGolden} for a match with added time (1898 on): its trail stops at the last whole minute, before
     * the final whistle, so the trail is checked minute by minute and the final hash on its own (CAL-STEP-GOLD).
     */
    public static void assertGoldenWithAddedTime(String name, long goldenFinalHash, Run run) {
        if (Boolean.getBoolean(WRITE_PROPERTY)) {
            write(name, run.trail());
        }
        String bad = StateTrail.report(load(name), run.trail());
        if (bad != null) {
            fail(name + ": " + bad + "; final " + Long.toHexString(run.result().finalStateHash()) + ", golden "
                    + Long.toHexString(goldenFinalHash) + " " + run.result());
        }
        assertEquals(goldenFinalHash, run.result().finalStateHash(),
                () -> name + ": final hash " + Long.toHexString(run.result().finalStateHash()));
    }

    /** The golden trail, from the source tree when run from the module directory, else from the classpath. */
    static StateTrail load(String name) {
        Path file = DIR.resolve(name + ".trail");
        try {
            if (Files.isRegularFile(file)) {
                return StateTrail.decode(Files.readString(file, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try (InputStream in = StateTrails.class.getResourceAsStream("/ecs-golden/" + name + ".trail")) {
            if (in == null) {
                throw new AssertionError("no golden trail " + name + ".trail; run once with -D" + WRITE_PROPERTY
                        + "=true from futtoboru-core");
            }
            return StateTrail.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(String name, StateTrail trail) {
        try {
            Files.createDirectories(DIR);
            Files.writeString(DIR.resolve(name + ".trail"), trail.encode(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
