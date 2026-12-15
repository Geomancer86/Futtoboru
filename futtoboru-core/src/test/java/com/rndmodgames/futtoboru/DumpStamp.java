package com.rndmodgames.futtoboru;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAL-STAMP (D101): the first line of every review dump and calibration report says what it measured: engine version,
 * save version, git commit, date and the settings (seed, pairs, ...) of that run. ReviewDumpGuardTest requires it in
 * every {@link ReviewDump} class.
 */
public final class DumpStamp {

    private static String commit;

    private DumpStamp() {
    }

    /** One line: {@code # name | engine X | save N | commit abc1234 | date D | settings k=v, ...}. */
    public static String line(String name, Map<String, ?> settings) {
        StringBuilder b = new StringBuilder("# ").append(name)
                .append(" | engine ").append(EcsMatchEngine.engineVersion())
                .append(" | save ").append(SaveCodec.SAVE_VERSION)
                .append(" | commit ").append(commit())
                .append(" | date ").append(LocalDate.now())
                .append(" | settings ");
        boolean first = true;
        for (Map.Entry<String, ?> e : new TreeMap<String, Object>(settings == null ? Map.of() : settings).entrySet()) {
            b.append(first ? "" : ", ").append(e.getKey()).append('=').append(e.getValue());
            first = false;
        }
        if (first) {
            b.append("none");
        }
        return b.toString();
    }

    /** The stamp followed by the text. */
    public static String stamped(String name, Map<String, ?> settings, CharSequence text) {
        return line(name, settings) + "\n" + text;
    }

    /** Writes {@code text} to {@code file} under a stamp; the settings are the run's -D futtoboru.* / cal* properties. */
    public static void write(Path file, CharSequence text) throws IOException {
        String caller = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(s -> s.map(f -> f.getDeclaringClass().getSimpleName()).filter(n -> !n.equals("DumpStamp"))
                        .findFirst().orElse("unknown"));
        write(file, caller, systemSettings(), text);
    }

    /** Writes {@code text} to {@code file} under a stamp with explicit settings (seed, pairs, ...). */
    public static void write(Path file, String name, Map<String, ?> settings, CharSequence text) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.writeString(file, stamped(name, settings, text), StandardCharsets.UTF_8);
    }

    /** The -D properties that steer a dump (futtoboru.*, cal*). */
    public static Map<String, String> systemSettings() {
        Map<String, String> m = new TreeMap<>();
        for (String k : System.getProperties().stringPropertyNames()) {
            if (k.startsWith("futtoboru.") || k.startsWith("cal")) {
                m.put(k, System.getProperty(k));
            }
        }
        return m;
    }

    static synchronized String commit() {
        if (commit == null) {
            commit = readCommit();
        }
        return commit;
    }

    private static String readCommit() {
        try {
            Process p = new ProcessBuilder("git", "rev-parse", "--short", "HEAD").redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (p.waitFor() == 0 && out.matches("[0-9a-f]{4,40}")) {
                return out;
            }
        } catch (IOException e) {
            // no git: unknown
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "unknown";
    }
}
