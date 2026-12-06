package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Playtest 4 Dec, sitting 3 (bugs 3 and 4, and 3 Dec bug 4): wrapped text read one word or letter per line because
 * libGDX gives a wrapped label no width, and each screen was fixed by hand until the next new one. Every label in the
 * game is a {@link WrapLabel}, which keeps a real width when wrapped: a raw {@code new VisLabel(} or
 * {@code new Label(} in the game's sources fails here. Use {@code new WrapLabel(...)} (same constructors).
 */
class WrapLabelGuardTest {

    static final Pattern RAW_LABEL = Pattern.compile("\\bnew\\s+(?:Vis)?Label\\s*\\(|\\bextends\\s+(?:Vis)?Label\\b");

    static List<String> scan(String file, List<String> lines) {
        List<String> found = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String code = lines.get(i).trim();
            if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) {
                continue;
            }
            int comment = code.indexOf("//");
            String statement = comment >= 0 ? code.substring(0, comment) : code;
            if (RAW_LABEL.matcher(statement).find()) {
                found.add(file + ":" + (i + 1) + ": " + code);
            }
        }
        return found;
    }

    @Test
    void everyLabelIsAWrapLabel() throws IOException {
        Path src = Paths.get("src", "main", "java");
        if (!Files.isDirectory(src)) {
            return; // not run from the module directory
        }
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(src)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                String rel = src.relativize(file).toString().replace('\\', '/');
                if (rel.endsWith("ui/WrapLabel.java")) {
                    continue;
                }
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                // FIX-UI65: a class of its own named Label (Ladder's data record) is not a widget: only files that
                // touch scene2d or VisUI can build one
                if (lines.stream().anyMatch(l -> l.contains("scenes.scene2d") || l.contains("kotcrab"))) {
                    found.addAll(scan(rel, lines));
                }
            }
        }
        assertTrue(found.isEmpty(), "raw labels: a wrapped one collapses to one word per line; use new WrapLabel(...)"
                + ":\n  " + String.join("\n  ", found));
    }

    @Test
    void theGuardCatchesRawLabels() {
        assertEquals(4, scan("X.java", List.of(
                "VisLabel l = new VisLabel(text);",
                "Label l = new Label(text, skin.dimStyle);",
                "class Chip extends VisLabel {",
                "x.add(new VisLabel(\"a\")).row();")).size());
        assertTrue(scan("X.java", List.of(
                "VisLabel l = new WrapLabel(text);",
                "// new VisLabel(text) in a comment",
                "class Chip extends WrapLabel {",
                "VisLabelStyle s = style;")).isEmpty());
    }
}
