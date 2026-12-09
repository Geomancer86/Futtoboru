package com.rndmodgames.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Q-01 smoke tier: the UI playthrough ({@link PlaythroughTour}) against the real jar of this build, in its own JVM
 * and window (Linux CI: under xvfb-run). Fails with the tour's problem lines: an uncaught exception, a
 * {@code Log.error}, a missing button or a stuck screen. Skipped when there is no display.
 */
@Tag("smoke")
class PlaythroughIT {

    /** a season tour (ARG-PLAYTOUR) plays months: -Dfuttoboru.playthrough.timeoutMinutes sets both this and the tour's */
    private static final long TIMEOUT_MINUTES = Long.getLong("futtoboru.playthrough.timeoutMinutes", 20L);

    @Test
    void aPlayerStartsBothWaysGetsAJobAndWatchesTheFirstMatch() throws IOException, InterruptedException {
        boolean linux = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("linux");
        assumeTrue(!linux || System.getenv("DISPLAY") != null || System.getenv("WAYLAND_DISPLAY") != null,
                "no display (run under xvfb-run)");

        File module = new File(System.getProperty("basedir", "."));
        File jar = DesktopSmokeIT.findJar(new File(module, "target"));
        assertNotNull(jar, "no *-jar-with-dependencies.jar in " + module + "/target (run the package phase first)");
        File testClasses = new File(module, "target/test-classes");

        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        java.util.List<String> command = new java.util.ArrayList<>();
        command.add(java);
        // ARG-PLAYTOUR: the tour's -Dfuttoboru.playthrough.* (start season, club, until, seed...) go to its JVM
        for (String name : System.getProperties().stringPropertyNames()) {
            if (name.startsWith(SeasonTourPlan.PREFIX)) {
                command.add("-D" + name + "=" + System.getProperty(name));
            }
        }
        if (System.getProperty(SeasonTourPlan.REPORT_DIR) == null) {
            command.add("-D" + SeasonTourPlan.REPORT_DIR + "=" + new File(module, "target/playthrough").getAbsolutePath());
        }
        command.add("-cp");
        command.add(testClasses.getAbsolutePath() + File.pathSeparator + jar.getAbsolutePath());
        command.add(PlaythroughTour.class.getName());
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(module.getAbsoluteFile().getParentFile()); // the repo root, as run-game does
        builder.redirectErrorStream(true);
        File log = new File(module, "target/playthrough.log");
        builder.redirectOutput(log);
        long start = System.currentTimeMillis();
        Process process = builder.start();
        process.getOutputStream().close();
        boolean finished = process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            process.waitFor(10, TimeUnit.SECONDS);
        }
        String output = new String(Files.readAllBytes(log.toPath()), StandardCharsets.UTF_8);
        System.out.println("playthrough: " + (System.currentTimeMillis() - start) / 1000 + " s, exit "
                + (finished ? process.exitValue() : "timeout") + ", log " + log);

        assertTrue(finished, "the playthrough did not end within " + TIMEOUT_MINUTES + " min" + summary(output));
        assumeTrue(process.exitValue() != SmokeRun.EXIT_NO_DISPLAY, "no display: GLFW could not start");
        assertEquals(0, process.exitValue(), "playthrough problems" + summary(output));
        assertTrue(output.contains(PlaythroughTour.OK_LINE), "no OK line" + summary(output));
    }

    /** the tour's problem lines and its last steps */
    private static String summary(String output) {
        String problems = output.lines().filter(l -> l.startsWith(PlaythroughTour.PROBLEM_PREFIX))
                .collect(Collectors.joining(System.lineSeparator()));
        java.util.List<String> all = output.lines()
                .filter(l -> l.startsWith("[playthrough]") && !l.endsWith(" settle")).collect(Collectors.toList());
        String steps = String.join(System.lineSeparator(), all.subList(Math.max(0, all.size() - 15), all.size()));
        return System.lineSeparator() + problems + System.lineSeparator() + "--- last steps ---"
                + System.lineSeparator() + steps;
    }
}
