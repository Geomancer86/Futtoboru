package com.rndmodgames.futtoboru.system;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * L-01 (ported from DarkBlade): an uncaught crash leaves its stack trace in the log and in
 * {@code <game folder>/logs/crash-<date>.txt}, with the build, seed, game date, current screen and the last 200 log
 * lines. No Gdx: it runs after the application is gone. The next start announces the file once ({@link #pending}).
 */
public final class CrashReport {

    public static final String PREFIX = "crash-";
    static final String SEEN_FILE = "crash-seen.marker";

    /** What the report says about the game at the moment of the crash. */
    public record Context(String version, String seed, String gameDate, String screen) {
    }

    private static Throwable recorded;
    private static File lastFile;
    private static Supplier<Context> contextSupplier = () -> new Context("unknown", "unknown", "no game", "unknown");

    private CrashReport() {
    }

    /** The application tells the report how to read its seed, date and screen. */
    public static synchronized void setContextSupplier(Supplier<Context> supplier) {
        contextSupplier = supplier;
    }

    /**
     * The crash of the game: to futtoboru.log and to a crash file in the logs folder.
     *
     * @return the crash file, or null when it could not be written or this crash was already recorded
     */
    public static synchronized File record(String where, Throwable crash) {
        if (crash == recorded) {
            return null;
        }
        recorded = crash;
        Context ctx;
        try {
            ctx = contextSupplier.get();
        } catch (RuntimeException e) {
            ctx = new Context("unknown", "unknown", "unknown", "unknown");
        }
        LogFile log = LogFile.game();
        lastFile = record(log, LogFile.folder(), where, crash, new Date(), ctx);
        return lastFile;
    }

    /** @return the file the last crash of this run left, or null */
    public static synchronized File lastFile() {
        return lastFile;
    }

    /**
     * @param log where the stack trace also goes and the last lines come from, can be null
     * @param folder where the crash file is written (created when missing)
     * @return the crash file, or null when it could not be written
     */
    public static File record(LogFile log, File folder, String where, Throwable crash, Date when, Context ctx) {
        List<String> lines = List.of();
        if (log != null) {
            lines = log.recentLines();
            log.write("ERROR", "Crash", where + " crashed", crash);
        }
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(when);
        File file = new File(folder, PREFIX + stamp + ".txt");
        // two crashes in the same second (the game and a thread) keep both
        for (int i = 2; file.exists() && i < 100; i++) {
            file = new File(folder, PREFIX + stamp + "-" + i + ".txt");
        }
        if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory()) {
            return null;
        }
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text(where, crash, when, ctx, lines).getBytes(StandardCharsets.UTF_8));
            return file;
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    static String text(String where, Throwable crash, Date when, Context ctx, List<String> lines) {
        String nl = System.lineSeparator();
        StringBuilder s = new StringBuilder();
        s.append("Futtoboru ").append(ctx.version()).append(" crashed (").append(where).append(')').append(nl)
                .append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(when)).append(nl)
                .append("Seed: ").append(ctx.seed()).append(nl)
                .append("Game date: ").append(ctx.gameDate()).append(nl)
                .append("Screen: ").append(ctx.screen()).append(nl)
                .append("Java: ").append(System.getProperty("java.version")).append(' ')
                .append(System.getProperty("java.vendor")).append(nl)
                .append("OS: ").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.version")).append(' ').append(System.getProperty("os.arch")).append(nl)
                .append(nl).append("Stack trace:").append(nl).append(LogFile.stackTrace(crash)).append(nl)
                .append("Last ").append(lines.size()).append(" log lines (futtoboru.log, in this folder):").append(nl);
        lines.forEach(l -> s.append(l).append(nl));
        return s.toString();
    }

    /** @return the newest crash file the menu has not announced yet, or null */
    public static File pending(File folder) {
        File[] files = folder.listFiles((d, n) -> n.startsWith(PREFIX) && n.endsWith(".txt"));
        if (files == null || files.length == 0) {
            return null;
        }
        Arrays.sort(files);
        File newest = files[files.length - 1];
        try {
            File seen = new File(folder, SEEN_FILE);
            if (seen.isFile() && Files.readString(seen.toPath()).trim().compareTo(newest.getName()) >= 0) {
                return null;
            }
        } catch (IOException ignored) {
            // unreadable marker: announce again
        }
        return newest;
    }

    /** Remembers that {@code crash} was announced, so the notice shows once. */
    public static void markSeen(File folder, File crash) {
        try {
            Files.writeString(new File(folder, SEEN_FILE).toPath(), crash.getName(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.warn(Log.SYSTEM_INIT, "CrashReport", "cannot remember seen crash " + crash);
        }
    }
}
