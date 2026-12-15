package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.Log;

/** POL-29: a healthy 1965-66 / Argentina 1965 start writes nothing to stderr (no "left out" lines) and keeps every club. */
@Tag("slow")
class CleanStartStderrTest extends BaseTest {

    private static String stderrOf(Supplier<Career1965> start, List<String> errors, List<Career1965> out) {
        PrintStream real = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        Log.ErrorListener listener = (category, tag, message, error) -> errors.add(category + ": " + message);
        Log.addErrorListener(listener);
        System.setErr(new PrintStream(captured, true));
        try {
            out.add(start.get());
        } finally {
            System.setErr(real);
            Log.removeErrorListener(listener);
        }
        return captured.toString();
    }

    @Test
    void aHeadless1965StartWritesNothingToStderrAndLoadsEveryClub() {
        List<String> errors = new ArrayList<>();
        List<Career1965> run = new ArrayList<>();
        try {
            String err = stderrOf(Career1965::start, errors, run);
            assertEquals(List.of(), errors, "errors logged on the 1965 start");
            assertEquals("", err, "stderr of the 1965 start");
            assertTrue(run.get(0).game.getAllClubs().size() > 90, "clubs in the world: " + run.get(0).game.getAllClubs().size());
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void anArgentina1965StartWritesNothingToStderr() {
        List<String> errors = new ArrayList<>();
        List<Career1965> run = new ArrayList<>();
        try {
            String err = stderrOf(() -> Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false),
                    errors, run);
            assertEquals(List.of(), errors, "errors logged on the Argentina 1965 start");
            assertEquals("", err, "stderr of the Argentina 1965 start");
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void anEnglandOnlyAndAScotlandOnly1965StartWriteNothingToStderr() {
        for (String[] pick : new String[][] { { "england", "liverpool" }, { "scotland", "celtic" } }) {
            List<String> errors = new ArrayList<>();
            List<Career1965> run = new ArrayList<>();
            try {
                String err = stderrOf(() -> Career1965.start("1965-66", pick[0], pick[1], List.of(pick[0]), false),
                        errors, run);
                assertEquals(List.of(), errors, "errors logged on the " + pick[0] + " only start");
                assertEquals("", err, "stderr of the " + pick[0] + " only start");
            } finally {
                Career1965.finish();
            }
        }
    }

    @Test
    void an1888StartWritesNothingToStderr() {
        List<String> errors = new ArrayList<>();
        List<Career1965> run = new ArrayList<>();
        try {
            String err = stderrOf(() -> Career1965.start("1888-89", "england", "preston-north-end", List.of("england"),
                    false, java.time.LocalDateTime.of(1850, 7, 14, 0, 0)), errors, run);
            assertEquals(List.of(), errors, "errors logged on the 1888-89 start");
            assertEquals("", err, "stderr of the 1888-89 start");
        } finally {
            Career1965.finish();
        }
    }
}
