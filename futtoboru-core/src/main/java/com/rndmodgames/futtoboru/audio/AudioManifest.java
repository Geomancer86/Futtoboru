package com.rndmodgames.futtoboru.audio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * SND-03 (MATCH_SOUND §3-§4): the two sound manifests. Paths in both are relative to {@code audio/}.
 * <ul>
 * <li>{@code audio/sounds.json}: an object, cue id ({@link AudioCues}) to a list of entries; each entry holds
 * {@code files} (variants; with {@code layers: "by-strength"} ordered soft to hard), {@code bus}, {@code gain},
 * {@code pitch [min, max]}, {@code maxVoices}, {@code cooldownMs}, {@code priority}, optional {@code protected},
 * {@code loop}, {@code duck {bus, db, ms}}, {@code pan}, {@code wetFiles} + {@code wetPitchFactor}, {@code from} /
 * {@code until} (season start years, inclusive), {@code status}, and {@code durationMs} (file to length in ms, the
 * value {@link Mixer#play} needs; every one-shot file must have one). Era variants are several entries for one cue.</li>
 * <li>{@code audio/sources.json}: an array, one entry per audio file: {@code file}, {@code sha256}, {@code author},
 * {@code url}, {@code licence}, {@code fetched}, {@code edits}, optional {@code tool}. A fetched file needs a url; a
 * {@code generated} file names its script ({@code tool}, or a {@code tools/audio/} path in {@code edits}).</li>
 * </ul>
 * {@link #problems} is the check {@code AudioManifestTest} and {@code tools/audio/check_sources.py} both enforce. Pure
 * Java: no Gdx runtime needed (the JSON reader only).
 */
public final class AudioManifest {

    public static final String ROOT = "audio/";
    public static final String SOUNDS = ROOT + "sounds.json";
    public static final String SOURCES = ROOT + "sources.json";

    /** MATCH_SOUND §4 / D77 Q1 A: the only licences the public repo takes. */
    public static final Set<String> LICENCES = Set.of("CC0-1.0", "PD", "own-recording", "generated");

    /** One file of a cue entry with its length. */
    public record Variant(String file, long durationMs) {
    }

    /**
     * One entry of a cue; {@code fromYear}/{@code untilYear} are season start years, 0 = open. {@code layers} is
     * null or e.g. {@code "by-strength"}; {@code pan} null or e.g. {@code "touchline"}.
     */
    public record Entry(CueSpec spec, boolean loop, float gain, float pitchMin, float pitchMax, int fromYear,
            int untilYear, List<Variant> files, List<Variant> wetFiles, float wetPitchFactor, String layers,
            String pan, boolean placeholder) {

        public String id() {
            return spec.id();
        }

        /** True when the entry holds in the season starting in {@code year}. */
        public boolean activeIn(int year) {
            return (fromYear == 0 || year >= fromYear) && (untilYear == 0 || year <= untilYear);
        }
    }

    /** One entry of {@code sources.json}. */
    public record Source(String file, String sha256, String licence, String author, String url, String tool,
            String fetched, String edits) {
    }

    private final Map<String, List<Entry>> cues;
    private final Map<String, Source> sources;
    private final List<String> parseProblems;

    private AudioManifest(Map<String, List<Entry>> cues, Map<String, Source> sources, List<String> parseProblems) {
        this.cues = Collections.unmodifiableMap(cues);
        this.sources = Collections.unmodifiableMap(sources);
        this.parseProblems = List.copyOf(parseProblems);
    }

    /** The shipped manifests from the classpath; a missing file reads as an empty manifest plus a problem. */
    public static AudioManifest loadShipped() {
        return parse(resourceText(SOUNDS), resourceText(SOURCES));
    }

    /** Parses both manifests; a malformed entry is skipped and reported by {@link #problems}. */
    public static AudioManifest parse(String soundsJson, String sourcesJson) {
        List<String> problems = new ArrayList<>();
        Map<String, List<Entry>> cues = new LinkedHashMap<>();
        Map<String, Source> sources = new LinkedHashMap<>();
        JsonValue sounds = read(soundsJson, SOUNDS, problems);
        if (sounds != null) {
            if (!sounds.isObject()) {
                problems.add(SOUNDS + " must be an object of cue id to entries");
            } else {
                for (JsonValue cue = sounds.child; cue != null; cue = cue.next) {
                    List<Entry> entries = new ArrayList<>();
                    for (JsonValue row = cue.isArray() ? cue.child : null; row != null; row = row.next) {
                        try {
                            entries.add(entry(cue.name, row));
                        } catch (IllegalArgumentException | IllegalStateException e) {
                            problems.add("bad cue entry: " + e.getMessage());
                        }
                    }
                    if (!cue.isArray()) {
                        problems.add("cue " + cue.name + " must be a list of entries");
                    }
                    if (cues.put(cue.name, List.copyOf(entries)) != null) {
                        problems.add("duplicate cue: " + cue.name);
                    }
                }
            }
        }
        JsonValue src = read(sourcesJson, SOURCES, problems);
        if (src != null) {
            if (!src.isArray()) {
                problems.add(SOURCES + " must be an array of entries");
            }
            for (JsonValue row = src.isArray() ? src.child : null; row != null; row = row.next) {
                String file = row.getString("file", null);
                if (file == null || file.isBlank()) {
                    problems.add("source entry without a file");
                    continue;
                }
                Source s = new Source(file, row.getString("sha256", ""), row.getString("licence", ""),
                        row.getString("author", ""), row.getString("url", null), row.getString("tool", null),
                        row.getString("fetched", null), row.getString("edits", null));
                if (sources.put(file, s) != null) {
                    problems.add("duplicate source entry: " + file);
                }
            }
        }
        return new AudioManifest(cues, sources, problems);
    }

    /** Cue id to its entries, in file order. */
    public Map<String, List<Entry>> cues() {
        return cues;
    }

    /** The entry of {@code id} for the season starting in {@code year}, or null (no cue, or none that year). */
    public Entry entry(String id, int year) {
        for (Entry e : cues.getOrDefault(id, List.of())) {
            if (e.activeIn(year)) {
                return e;
            }
        }
        return null;
    }

    /** The mixer spec of {@code id} in that season, or null. */
    public CueSpec spec(String id, int year) {
        Entry e = entry(id, year);
        return e == null ? null : e.spec();
    }

    public Map<String, Source> sources() {
        return sources;
    }

    /**
     * Every rule broken, empty when the manifests are good: a cue {@link AudioCues} lacks (unknown cue), a cue the
     * code emits that the manifest lacks (missing cue), a cue file without a source entry, a licence outside
     * {@link #LICENCES}, a source without its origin, a source whose file is gone (orphan), a sha256 mismatch, and an
     * audio file present ({@code filesOnDisk}) with no source entry. {@code bytes} reads a path under {@code audio/}
     * and returns null when it does not exist.
     */
    public List<String> problems(Function<String, byte[]> bytes, Collection<String> filesOnDisk) {
        List<String> out = new ArrayList<>(parseProblems);
        for (String id : cues.keySet()) {
            if (!AudioCues.IDS.contains(id)) {
                out.add("unknown cue: " + id);
            }
        }
        for (String id : AudioCues.ALL) {
            if (cues.getOrDefault(id, List.of()).isEmpty()) {
                out.add("missing cue: " + id);
            }
        }
        for (List<Entry> entries : cues.values()) {
            for (Entry e : entries) {
                for (List<Variant> list : List.of(e.files(), e.wetFiles())) {
                    for (Variant v : list) {
                        if (!sources.containsKey(v.file())) {
                            out.add("missing source entry: " + v.file() + " (cue " + e.id() + ")");
                        }
                    }
                }
            }
        }
        for (Source s : sources.values()) {
            if (!LICENCES.contains(s.licence())) {
                out.add("bad licence: " + s.file() + " '" + s.licence() + "'");
            } else if ("generated".equals(s.licence())) {
                if (blank(s.tool()) && (s.edits() == null || !s.edits().contains("tools/audio/"))) {
                    out.add("generated file names no script: " + s.file());
                }
            } else if (!"own-recording".equals(s.licence()) && blank(s.url())) {
                out.add("no url: " + s.file());
            }
            if (blank(s.author())) {
                out.add("no author: " + s.file());
            }
            byte[] data = bytes.apply(s.file());
            if (data == null) {
                out.add("orphan source entry (no file): " + s.file());
            } else if (!sha256(data).equalsIgnoreCase(s.sha256())) {
                out.add("sha256 mismatch: " + s.file());
            }
        }
        for (String f : new TreeSet<>(filesOnDisk)) {
            if (!sources.containsKey(f)) {
                out.add("missing source entry: " + f);
            }
        }
        return out;
    }

    /** True for the file types that need a source entry. */
    public static boolean isAudioFile(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        return p.endsWith(".ogg") || p.endsWith(".wav") || p.endsWith(".mp3") || p.endsWith(".flac");
    }

    public static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Reads a classpath file under {@code audio/} (path relative to it), null when absent. */
    public static byte[] resourceBytes(String path) {
        try (InputStream in = AudioManifest.class.getClassLoader().getResourceAsStream(ROOT + path)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static Entry entry(String id, JsonValue row) {
        Bus bus = bus(row.getString("bus", ""), id);
        CueSpec spec = CueSpec.of(id, bus, row.getInt("priority", 0), row.getInt("maxVoices", 1),
                row.getLong("cooldownMs", 0L), row.getBoolean("protected", false));
        JsonValue duck = row.get("duck");
        if (duck != null) {
            spec = spec.ducking(bus(duck.getString("bus", ""), id), duck.getFloat("db", 0f), duck.getLong("ms", 0L));
        }
        float pitchMin = 1f;
        float pitchMax = 1f;
        JsonValue pitch = row.get("pitch");
        if (pitch != null && pitch.size == 2) {
            pitchMin = pitch.getFloat(0);
            pitchMax = pitch.getFloat(1);
        }
        if (pitchMin <= 0f || pitchMax < pitchMin) {
            throw new IllegalArgumentException("bad pitch range: " + id);
        }
        boolean loop = row.getBoolean("loop", false);
        JsonValue durations = row.get("durationMs");
        List<Variant> files = variants(row.get("files"), durations, loop, id);
        List<Variant> wet = variants(row.get("wetFiles"), durations, loop, id);
        int from = row.getInt("from", 0);
        int until = row.getInt("until", 0);
        if (until != 0 && from > until) {
            throw new IllegalArgumentException("from after until: " + id);
        }
        return new Entry(spec, loop, row.getFloat("gain", 1f), pitchMin, pitchMax, from, until, files, wet,
                row.getFloat("wetPitchFactor", 1f), row.getString("layers", null), row.getString("pan", null),
                "placeholder".equals(row.getString("status", null)));
    }

    private static List<Variant> variants(JsonValue list, JsonValue durations, boolean loop, String id) {
        List<Variant> out = new ArrayList<>();
        for (JsonValue f = list == null ? null : list.child; f != null; f = f.next) {
            String file = f.asString();
            long ms = durations == null ? -1L : durations.getLong(file, -1L);
            if (ms <= 0 && !loop) {
                throw new IllegalArgumentException("no durationMs for " + file + ": " + id);
            }
            out.add(new Variant(file, Math.max(0L, ms)));
        }
        return List.copyOf(out);
    }

    private static Bus bus(String name, String id) {
        try {
            return Bus.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown bus '" + name + "': " + id);
        }
    }

    private static JsonValue read(String json, String name, List<String> problems) {
        if (json == null) {
            problems.add("missing manifest: " + name);
            return null;
        }
        try {
            return new JsonReader().parse(json);
        } catch (RuntimeException e) {
            problems.add("unreadable manifest " + name + ": " + e.getMessage());
            return null;
        }
    }

    static String resourceText(String path) {
        try (InputStream in = AudioManifest.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
