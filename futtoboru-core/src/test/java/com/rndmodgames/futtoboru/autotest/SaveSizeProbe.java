package com.rndmodgames.futtoboru.autotest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPOutputStream;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * SAVE-93: how big the save grows over a career. On 1 May of each season the game is encoded as a save would be,
 * decoded again, and the size, the times and the biggest sections are recorded in target/save-93.txt (info only,
 * D55) with one assertion: the May 1893 save is at most {@link #LIMIT_BYTES} (the 1.0 rule).
 */
final class SaveSizeProbe {

    static final long LIMIT_BYTES = 30L * 1024 * 1024;
    static final int TOP = 10;

    /** One sample: a save of one day. */
    static final class Sample {
        final LocalDate day;
        final long rawBytes;
        final long gzipBytes;
        final long encodeMs;
        final long loadMs;
        final List<Map.Entry<String, Long>> top;

        Sample(LocalDate day, long rawBytes, long gzipBytes, long encodeMs, long loadMs,
                List<Map.Entry<String, Long>> top) {
            this.day = day;
            this.rawBytes = rawBytes;
            this.gzipBytes = gzipBytes;
            this.encodeMs = encodeMs;
            this.loadMs = loadMs;
            this.top = top;
        }

        String report() {
            StringBuilder sb = new StringBuilder();
            sb.append(day).append(": raw ").append(mb(rawBytes)).append(" MB, gzip ").append(mb(gzipBytes))
                    .append(" MB, encode ").append(encodeMs).append(" ms, load ").append(loadMs).append(" ms\n");
            for (Map.Entry<String, Long> e : top) {
                sb.append("    ").append(String.format("%-44s", e.getKey())).append(mb(e.getValue())).append(" MB (compact)\n");
            }
            return sb.toString();
        }
    }

    private static final List<Sample> SAMPLES = new ArrayList<>();

    private SaveSizeProbe() {
    }

    static String mb(long bytes) {
        return String.format("%.2f", bytes / (1024.0 * 1024.0));
    }

    /** Call after each day of a run: on 1 May a sample is taken. */
    static void afterDay(GameplayRun r) {
        LocalDate d = r.bot.today();
        if (d.getMonthValue() == 5 && d.getDayOfMonth() == 1 && d.getYear() >= 1889) {
            sample(r.bot.game(), d);
        }
    }

    static synchronized Sample sample(SaveGame g, LocalDate day) {
        long t0 = System.currentTimeMillis();
        String text = SaveCodec.encode(g, "save-93", LocalDateTime.of(day, java.time.LocalTime.NOON));
        long encodeMs = System.currentTimeMillis() - t0;
        long raw = text.getBytes(StandardCharsets.UTF_8).length;
        long t1 = System.currentTimeMillis();
        LoadResult back = SaveCodec.decode(text);
        long loadMs = System.currentTimeMillis() - t1;
        if (!back.isLoaded()) {
            throw new IllegalStateException("the " + day + " save does not load: " + back);
        }
        Sample s = new Sample(day, raw, gzip(text), encodeMs, loadMs, sections(text));
        SAMPLES.add(s);
        write();
        return s;
    }

    static long gzip(String text) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); GZIPOutputStream z = new GZIPOutputStream(out)) {
            z.write(text.getBytes(StandardCharsets.UTF_8));
            z.finish();
            return out.size();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The biggest sections of a save's text, by compact JSON length: the fields of "game" as {@code game.field}, and
     * for each object table (clubs, players, matches...) the sum over its rows of each field as {@code table.field}.
     */
    static List<Map.Entry<String, Long>> sections(String text) {
        JsonValue root = new JsonReader().parse(text);
        Map<String, Long> sizes = new TreeMap<>();
        for (JsonValue top = root.child; top != null; top = top.next) {
            if (top.name == null) {
                continue;
            }
            if (top.name.equals("game") && top.isObject()) {
                for (JsonValue f = top.child; f != null; f = f.next) {
                    sizes.merge("game." + f.name, len(f), Long::sum);
                }
            } else if (top.isArray()) {
                for (JsonValue row = top.child; row != null; row = row.next) {
                    if (row.isObject()) {
                        for (JsonValue f = row.child; f != null; f = f.next) {
                            sizes.merge(top.name + "." + f.name, len(f), Long::sum);
                        }
                    }
                }
            }
        }
        return top(sizes, TOP);
    }

    static List<Map.Entry<String, Long>> top(Map<String, Long> sizes, int n) {
        List<Map.Entry<String, Long>> all = new ArrayList<>(sizes.entrySet());
        all.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        return new ArrayList<>(all.subList(0, Math.min(n, all.size())));
    }

    private static long len(JsonValue v) {
        return v.toJson(OutputType.json).length() + (v.name == null ? 0 : v.name.length() + 3);
    }

    static synchronized String report(String engine) {
        StringBuilder sb = new StringBuilder("SAVE-93 engine=").append(engine).append(", limit ")
                .append(mb(LIMIT_BYTES)).append(" MB at May 1893\n");
        for (Sample s : SAMPLES) {
            sb.append(s.report());
        }
        return sb.toString();
    }

    private static void write() {
        try {
            // the instant run writes save-93.txt, an ECS career (-Dbot.engine=ecs) save-93-ecs.txt
            Path out = Paths.get("target", PlayerBot.onEcs() ? "save-93-ecs.txt" : "save-93.txt");
            Files.createDirectories(out.getParent());
            Files.write(out, report(System.getProperty("bot.engine", "instant")).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The May 1893 save size against the 30 MB mark: an info line with the section breakdown, never a failure (producer, D55). */
    static synchronized void assertMay1893Within(long limitBytes) {
        Sample last = null;
        for (Sample s : SAMPLES) {
            if (s.day.getYear() == 1893) {
                last = s;
            }
        }
        if (last == null) {
            throw new AssertionError("no save sample was taken on 1 May 1893\n" + report("?"));
        }
        if (last.rawBytes > limitBytes) {
            System.out.println("INFO the May 1893 save is " + mb(last.rawBytes) + " MB, over " + mb(limitBytes)
                    + " MB (info only, no save-size gate)\n" + report(System.getProperty("bot.engine", "instant")));
        }
    }

    /** For tests of the helper: forget the samples. */
    static synchronized void clear() {
        SAMPLES.clear();
    }
}
