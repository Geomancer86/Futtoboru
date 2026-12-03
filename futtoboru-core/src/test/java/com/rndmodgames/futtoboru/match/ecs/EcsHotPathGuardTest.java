package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.TickProfiles;

/**
 * A-13 (FUT-03, DarkBlade-style hot-path guards, seed-neutral): (1) a full unwatched match stepped after warm-up
 * allocates about nothing per tick, measured on this thread (min of rounds, so one-off JIT/probe noise does not
 * count, a real per-tick allocation shows in every round); (2) the {@code update()} of every simulation system has no
 * boxing, streams, lambdas or new collections (offenders are allow-listed with a TODO, never edited here); (3) A-14A
 * reports the dead-ball share of each clock for A-14B to measure the fast path against.
 */
class EcsHotPathGuardTest {

    private static final Path ROOT = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru", "match",
            "ecs");

    /** Ceiling of bytes per tick (min over rounds); the measured value is printed. */
    private static final double MAX_BYTES_PER_TICK = 16;

    private static EcsMatchEngine.Live unwatched(String id) {
        TickProfiles data = TickProfiles.loadDefault();
        EcsMatchEngine engine = new EcsMatchEngine(data.apply(new PhysicsParams(), data.unwatched(null)));
        return engine.start(new EcsMatchInput(id, new UniformPitch(Surface.DRY, PitchConditions.DRY)),
                RandomSource.seeded(1888L).fork("match:" + id));
    }

    @Test
    void anUnwatchedMatchAllocatesAlmostNothingPerTickAfterWarmUp() {
        EcsMatchEngine.Live live = unwatched("hot");
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long warm = live.totalTicks() / 10;
        for (long t = 0; t < warm; t++) {
            live.tick();
        }
        for (int i = 0; i < 100; i++) {
            mx.getThreadAllocatedBytes(tid); // the probe's first calls allocate
        }
        int rounds = 8;
        long per = Math.min(2000, (live.totalTicks() - warm) / rounds);
        long min = Long.MAX_VALUE;
        long max = 0;
        for (int r = 0; r < rounds; r++) {
            long before = mx.getThreadAllocatedBytes(tid);
            for (long t = 0; t < per; t++) {
                live.tick();
            }
            long bytes = mx.getThreadAllocatedBytes(tid) - before;
            min = Math.min(min, bytes);
            max = Math.max(max, bytes);
        }
        double perTick = min / (double) per;
        System.out.println(String.format(Locale.ROOT,
                "A-13 hot path: %.2f bytes/tick (min of %d rounds of %d ticks; max round %.2f)", perTick, rounds, per,
                max / (double) per));
        assertTrue(perTick <= MAX_BYTES_PER_TICK, "allocated " + perTick + " bytes per tick");
    }

    @Test
    void deadBallShareIsReportedPerClock() {
        TickProfiles data = TickProfiles.loadDefault();
        for (TickProfile p : new TickProfile[] { data.watched(), data.unwatched(null) }) {
            EcsMatchEngine engine = new EcsMatchEngine(data.apply(new PhysicsParams(), p));
            EcsMatchEngine.Live live = engine.start(
                    new EcsMatchInput("dead", new UniformPitch(Surface.DRY, PitchConditions.DRY)),
                    RandomSource.seeded(1888L).fork("match:dead"));
            while (!live.finished()) {
                live.tick();
            }
            System.out.println("A-14A " + live.tickStats() + ", " + live.throwIns() + " throw-ins");
            assertTrue(live.deadBallTicks() > 0 && live.deadBallTicks() < live.ticksDone(), live.tickStats());
        }
    }

    // ---- source guard -------------------------------------------------------------------------------------------

    private static final Pattern UPDATE = Pattern
            .compile("\\bpublic\\s+void\\s+update\\s*\\(\\s*float\\s+\\w+\\s*\\)\\s*\\{");

    private static final String[][] RULES = {
            { "lambda", "->" },
            { "method reference", "::" },
            { "stream", "\\.\\s*stream\\s*\\(|\\bStream\\s*\\.|\\bIntStream\\b|\\.forEach\\s*\\(" },
            { "new collection",
                    "\\bnew\\s+(Array|Linked|Tree|Concurrent)?(List|Map|Set|Deque|Queue|HashMap|HashSet|ArrayList|ArrayDeque)\\b" },
            { "immutable collection factory",
                    "\\b(List|Set|Map)\\s*\\.\\s*(of|copyOf)\\s*\\(|\\bArrays\\s*\\.\\s*asList\\s*\\(" },
            { "boxing",
                    "\\bnew\\s+(Integer|Long|Double|Float|Short|Byte|Boolean|Character)\\s*\\(|\\b(Integer|Long|Double|Float)\\s*\\.\\s*valueOf\\s*\\(" },
            { "String.format", "String\\s*\\.\\s*format\\s*\\(" },
    };

    /**
     * Existing offenders as {@code File.java:rule}. TODO(A-13): clean the update() and remove its entry; the guard
     * also fails on a stale entry, so the list can only shrink.
     */
    private static final Set<String> ALLOWED = Set.of();

    @Test
    void systemUpdateMethodsHaveNoBoxingStreamsLambdasOrNewCollections() throws IOException {
        if (!Files.isDirectory(ROOT)) {
            return; // not run from the module directory
        }
        Set<String> found = new TreeSet<>();
        int updates = 0;
        try (Stream<Path> files = Files.walk(ROOT)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String rel = ROOT.relativize(file).toString().replace('\\', '/');
                if (rel.startsWith("view/")) {
                    continue; // draw passes are not the sim hot path
                }
                String code = EcsDeterminismGuardTest.blankCommentsAndStrings(Files.readString(file));
                Matcher m = UPDATE.matcher(code);
                while (m.find()) {
                    updates++;
                    String body = body(code, m.end());
                    for (String[] rule : RULES) {
                        if (Pattern.compile(rule[1]).matcher(body).find()) {
                            found.add(file.getFileName() + ":" + rule[0]);
                        }
                    }
                }
            }
        }
        assertTrue(updates >= 8, "scanned " + updates + " update() methods");
        System.out.println("A-13 source guard: " + updates + " update() methods, offenders " + found);
        List<String> fresh = new ArrayList<>();
        for (String f : found) {
            if (!ALLOWED.contains(f)) {
                fresh.add(f);
            }
        }
        List<String> stale = new ArrayList<>();
        for (String a : ALLOWED) {
            if (!found.contains(a)) {
                stale.add(a);
            }
        }
        assertTrue(fresh.isEmpty(), "hot-path offenders in update() (fix, or allow-list with a TODO): " + fresh);
        assertTrue(stale.isEmpty(), "stale allow-list entries, remove them: " + stale);
    }

    /** The text from just after an opening brace to its match. */
    private static String body(String code, int from) {
        int depth = 1;
        int i = from;
        while (i < code.length() && depth > 0) {
            char c = code.charAt(i++);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
            }
        }
        return code.substring(from, i);
    }
}
