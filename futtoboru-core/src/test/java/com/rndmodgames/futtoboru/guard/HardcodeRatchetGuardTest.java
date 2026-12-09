package com.rndmodgames.futtoboru.guard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * DC-01 (D80): a new country is data only. Counts, per main-Java file, the hardcoded country/competition data-id
 * string literals (every id in gamedata countries.json and every competitions.json / pyramids.json) and the era
 * constants (static final fields built with {@code LocalDate.of(18xx..20xx}, or named *_YEAR / *_FROM / *_DAY with a
 * bare year value). The counts may only go DOWN against {@code hardcode-baseline.json}: a higher count or a new
 * file fails; a lower count also fails until the baseline is lowered (so the ratchet only tightens).
 * Lower it with {@code -Dhardcode.write=true} (writes src/test/resources/hardcode-baseline.json), then commit it.
 */
class HardcodeRatchetGuardTest {

    private static final Path ROOT = Paths.get("src", "main", "java");
    private static final Path DATA = Paths.get("src", "main", "resources", "gamedata");
    private static final Path BASELINE = Paths.get("src", "test", "resources", "hardcode-baseline.json");

    /** View-only era constants (looks, not rules): never counted. */
    private static final Set<String> EXCLUDED_FILES = Set.of(
            "com/rndmodgames/futtoboru/match/ecs/view/EraLook.java");

    private static final Pattern LOCAL_DATE = Pattern.compile("LocalDate\\s*\\.\\s*of\\s*\\(\\s*(1[89]|20)\\d\\d\\b");
    private static final Pattern ERA_NAME = Pattern.compile("[A-Z0-9_]*_(YEAR|FROM|DAY)");
    private static final Pattern YEAR_VALUE = Pattern.compile("=\\s*(1[89]|20)\\d\\d\\s*;");
    private static final Pattern STATIC_FINAL = Pattern.compile(
            "static\\s+final\\s+[\\w.<>\\[\\]]+\\s+([A-Z][A-Z0-9_]*)\\s*=([^;]*;)");

    @Test
    void hardcodeCountsOnlyGoDown() throws IOException {
        if (!Files.isDirectory(ROOT)) {
            return; // not run from the module directory
        }
        Set<String> ids = dataIds();
        assertTrue(ids.contains("england") && ids.contains("football-league"), "id list not built: " + ids.size());
        Map<String, Integer> now = scan(ids);
        if (Boolean.getBoolean("hardcode.write")) {
            write(now);
            return;
        }
        Map<String, Integer> base = readBaseline();
        List<String> up = new ArrayList<>();
        List<String> down = new ArrayList<>();
        for (Map.Entry<String, Integer> e : now.entrySet()) {
            int was = base.getOrDefault(e.getKey(), 0);
            if (e.getValue() > was) {
                up.add(e.getKey() + ": " + was + " -> " + e.getValue());
            } else if (e.getValue() < was) {
                down.add(e.getKey() + ": " + was + " -> " + e.getValue());
            }
        }
        for (Map.Entry<String, Integer> e : base.entrySet()) {
            if (!now.containsKey(e.getKey())) {
                down.add(e.getKey() + ": " + e.getValue() + " -> 0 (file gone)");
            }
        }
        assertTrue(up.isEmpty(), "Hardcoded country/competition ids or era constants went UP (D80: put it in data, "
                + "read it through the country's rows):\n" + String.join("\n", up));
        assertTrue(down.isEmpty(), "Good: hardcodes went down. Lower the baseline so it cannot creep back: run\n"
                + "  ./mvnw -B -q -pl futtoboru-core -Dtest=HardcodeRatchetGuardTest -Dhardcode.write=true "
                + "-Dsurefire.failIfNoSpecifiedTests=false test\nand commit futtoboru-core/src/test/resources/"
                + "hardcode-baseline.json:\n" + String.join("\n", down));
    }

    private static Set<String> dataIds() throws IOException {
        Set<String> ids = new HashSet<>();
        JsonReader reader = new JsonReader();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(DATA)) {
            walk.filter(p -> {
                String n = p.getFileName().toString();
                return n.equals("countries.json") || n.equals("competitions.json") || n.equals("pyramids.json");
            }).forEach(files::add);
        }
        for (Path f : files) {
            JsonValue root = reader.parse(Files.readString(f, StandardCharsets.UTF_8));
            for (JsonValue v = root.child; v != null; v = v.next) {
                String id = v.getString("id", null);
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    private static Map<String, Integer> scan(Set<String> ids) throws IOException {
        Map<String, Integer> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(ROOT)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String rel = ROOT.relativize(file).toString().replace('\\', '/');
                if (EXCLUDED_FILES.contains(rel)) {
                    continue;
                }
                int n = count(Files.readString(file, StandardCharsets.UTF_8), ids);
                if (n > 0) {
                    out.put(rel, n);
                }
            }
        }
        return out;
    }

    /** Counts id literals plus era fields in one source text (comments skipped). */
    static int count(String src, Set<String> ids) {
        StringBuilder code = new StringBuilder(src.length());
        int count = 0;
        int i = 0;
        int n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int end = src.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
            } else if (c == '"') {
                int j = i + 1;
                while (j < n && src.charAt(j) != '"' && src.charAt(j) != '\n') {
                    j += src.charAt(j) == '\\' ? 2 : 1;
                }
                String lit = src.substring(i + 1, Math.min(j, n));
                if (ids.contains(lit)) {
                    count++;
                }
                code.append("\"\"");
                i = j + 1;
            } else if (c == '\'') {
                int j = i + 1;
                while (j < n && src.charAt(j) != '\'' && src.charAt(j) != '\n') {
                    j += src.charAt(j) == '\\' ? 2 : 1;
                }
                code.append("''");
                i = j + 1;
            } else {
                code.append(c);
                i++;
            }
        }
        Matcher m = STATIC_FINAL.matcher(code);
        while (m.find()) {
            String name = m.group(1);
            String init = "=" + m.group(2);
            if (LOCAL_DATE.matcher(init).find() || ERA_NAME.matcher(name).matches() && YEAR_VALUE.matcher(init).find()) {
                count++;
            }
        }
        return count;
    }

    private static Map<String, Integer> readBaseline() throws IOException {
        Map<String, Integer> out = new TreeMap<>();
        JsonValue root = new JsonReader().parse(Files.readString(BASELINE, StandardCharsets.UTF_8));
        for (JsonValue v = root.get("files").child; v != null; v = v.next) {
            out.put(v.name, v.asInt());
        }
        return out;
    }

    private static void write(Map<String, Integer> now) throws IOException {
        int total = now.values().stream().mapToInt(Integer::intValue).sum();
        StringBuilder sb = new StringBuilder("{\n  \"note\": \"DC-01 ratchet: per-file hardcode counts, may only go down. "
                + "Lower with -Dhardcode.write=true.\",\n  \"total\": " + total + ",\n  \"files\": {\n");
        List<String> keys = new ArrayList<>(now.keySet());
        Collections.sort(keys);
        for (int k = 0; k < keys.size(); k++) {
            sb.append("    \"").append(keys.get(k)).append("\": ").append(now.get(keys.get(k)))
                    .append(k + 1 < keys.size() ? ",\n" : "\n");
        }
        sb.append("  }\n}\n");
        Files.writeString(BASELINE, sb.toString(), StandardCharsets.UTF_8);
    }
}
