package com.rndmodgames.futtoboru.system;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * L-01 (ported from DarkBlade's LogFile): the packaged game has no console, so what {@link Log} writes also lands in
 * {@code <game folder>/logs/futtoboru.log}.
 *
 * <ul>
 * <li>Simple rotation: when a line does not fit in the size limit, futtoboru.log becomes futtoboru.1.log, .1 becomes
 * .2 and so on; the oldest one is deleted. The game keeps {@value #FILES} files of 2 MB.</li>
 * <li>Every line is flushed: a crash must not take the last lines with it.</li>
 * <li>Writing never throws. No Gdx.</li>
 * <li>The last {@value #RECENT} lines are kept in memory for the crash report.</li>
 * </ul>
 */
public final class LogFile {

    public static final String FOLDER = "logs";
    public static final String NAME = "futtoboru";
    public static final long MAX_BYTES = 2L * 1024 * 1024;
    public static final int FILES = 10;
    public static final int RECENT = 200;

    private static LogFile game;
    private static boolean gameEnabled;

    private final File folder;
    private final String name;
    private final long maxBytes;
    private final int files;
    private final SimpleDateFormat time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);
    private final Deque<String> recent = new ArrayDeque<>();

    private OutputStream out;
    private long size;

    /**
     * @param folder created when missing
     * @param name the file is name.log, the rotated ones name.1.log to name.(files - 1).log
     * @param maxBytes a file grows up to this size (a single longer line still goes in, alone)
     * @param files how many files are kept, the current one included (at least 1)
     */
    public LogFile(File folder, String name, long maxBytes, int files) {
        this.folder = folder;
        this.name = name;
        this.maxBytes = maxBytes;
        this.files = Math.max(1, files);
    }

    /** The launcher turns the game's log on; tests and tools never touch the player's folder. */
    public static synchronized void enableGame() {
        gameEnabled = true;
    }

    /** @return true when the launcher turned the game's log on */
    public static synchronized boolean isGameEnabled() {
        return gameEnabled;
    }

    /**
     * PT-B06: the level the game's file takes. Players get WARN and above (INFO/DEBUG filled four 2 MB files in minutes);
     * INFO and DEBUG only in a dev run ({@code -Dfuttoboru.dev=true}) or with {@code -Dfuttoboru.log.level=info|debug}.
     */
    public static boolean accepts(String level, boolean verbose) {
        return verbose || "WARN".equals(level) || "ERROR".equals(level);
    }

    /** True for a dev run or an explicit {@code -Dfuttoboru.log.level=info|debug}. */
    public static boolean verbose() {
        String level = System.getProperty("futtoboru.log.level", "");
        return Boolean.getBoolean("futtoboru.dev") || "info".equalsIgnoreCase(level) || "debug".equalsIgnoreCase(level);
    }

    /** The game's log, {@code <game folder>/logs/futtoboru.log}, opened on first use. */
    public static synchronized LogFile game() {
        if (game == null) {
            game = new LogFile(folder(), NAME, MAX_BYTES, FILES);
        }
        return game;
    }

    /** {@code <game folder>/logs}: the log and the crash reports. */
    public static File folder() {
        return new File(SaveLoadSystem.getGameFolder(), FOLDER);
    }

    /** The file being written. */
    public File file() {
        return file(0);
    }

    /** @param index 0 is the current file, 1 the one before it, up to files - 1 */
    public File file(int index) {
        return new File(folder, index == 0 ? name + ".log" : name + "." + index + ".log");
    }

    /** One line: "time level [tag] message", and the stack trace of the cause under it. */
    public synchronized void write(String level, String tag, String message, Throwable cause) {
        StringBuilder line = new StringBuilder(64 + (message == null ? 0 : message.length()));
        line.append(time.format(new Date())).append(' ').append(level).append(" [").append(tag).append("] ")
                .append(message).append(System.lineSeparator());
        if (cause != null) {
            line.append(stackTrace(cause));
        }
        write(line.toString());
    }

    /** Raw text, as it is (the caller ends its lines). */
    public synchronized void write(String text) {
        remember(text);
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        try {
            if (out == null) {
                open();
            }
            if (size > 0 && size + bytes.length > maxBytes) {
                rotate();
            }
            out.write(bytes);
            out.flush();
            size += bytes.length;
        } catch (IOException | SecurityException e) {
            // the line is lost; the next one tries again with the file opened anew
            closeQuietly();
        }
    }

    /** @return the last {@value #RECENT} lines written */
    public synchronized List<String> recentLines() {
        return new ArrayList<>(recent);
    }

    public synchronized void close() {
        closeQuietly();
    }

    public static String stackTrace(Throwable cause) {
        String nl = System.lineSeparator();
        StringBuilder text = new StringBuilder();
        for (Throwable t = cause; t != null && text.length() < 1_000_000; t = t.getCause()) {
            text.append(t == cause ? "" : "Caused by: ").append(t).append(nl);
            for (StackTraceElement frame : t.getStackTrace()) {
                text.append("\tat ").append(frame).append(nl);
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return text.toString();
    }

    private void remember(String text) {
        for (String line : text.split("\\R")) {
            if (recent.size() >= RECENT) {
                recent.removeFirst();
            }
            recent.addLast(line);
        }
    }

    private void open() throws IOException {
        if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory()) {
            throw new IOException("cannot create " + folder);
        }
        File current = file();
        size = current.isFile() ? current.length() : 0L;
        out = new FileOutputStream(current, true);
    }

    private void rotate() throws IOException {
        closeQuietly();
        File oldest = file(files - 1);
        if (oldest.exists() && !oldest.delete()) {
            throw new IOException("cannot delete " + oldest);
        }
        for (int i = files - 2; i >= 0; i--) {
            File from = file(i);
            if (from.exists() && !from.renameTo(file(i + 1))) {
                throw new IOException("cannot rename " + from);
            }
        }
        open();
    }

    private void closeQuietly() {
        if (out != null) {
            try {
                out.close();
            } catch (IOException e) {
                // closing what failed: nothing else to do
            }
        }
        out = null;
        size = 0L;
    }
}
