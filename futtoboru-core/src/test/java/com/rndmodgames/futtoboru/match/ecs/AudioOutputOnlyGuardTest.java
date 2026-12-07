package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * SND-04a (docs/design/MATCH_SOUND.md §0 rule 1): sound is output only. No class under {@code match/ecs} (the
 * simulation and its view passes alike: the cue tap emits pure data) or {@code engine} may touch audio: not the game's
 * {@code futtoboru.audio} package, not libGDX audio, not {@code Gdx.audio}, not {@code javax.sound}. The match screen
 * (SND-05) is the only bridge from {@code SoundCues} to a speaker.
 */
class AudioOutputOnlyGuardTest {

    private static final Path BASE = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru");
    private static final Path[] ROOTS = { BASE.resolve(Paths.get("match", "ecs")), BASE.resolve("engine") };

    private static final Pattern AUDIO = Pattern.compile(
            "\\bcom\\s*\\.\\s*rndmodgames\\s*\\.\\s*futtoboru\\s*\\.\\s*audio\\b|\\bcom\\s*\\.\\s*badlogic\\s*\\.\\s*gdx\\s*\\.\\s*audio\\b"
                    + "|\\bGdx\\s*\\.\\s*audio\\b|\\bjavax\\s*\\.\\s*sound\\b");

    @Test
    void noAudioUnderTheMatchEngineOrTheGameEngine() throws IOException {
        if (!Files.isDirectory(ROOTS[0])) {
            return; // not run from the module directory
        }
        List<String> hits = new ArrayList<>();
        int scanned = 0;
        for (Path root : ROOTS) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    scanned++;
                    hits.addAll(find(BASE.relativize(file).toString().replace('\\', '/'), Files.readString(file)));
                }
            }
        }
        assertTrue(scanned >= 100, "scanned " + scanned);
        assertTrue(hits.isEmpty(), "audio in the match or the engine (output only):\n" + String.join("\n", hits));
    }

    @Test
    void detectorFindsAudioImportsButNotComments() {
        String src = String.join("\n",
                "import com.rndmodgames.futtoboru.audio.Mixer;",
                "import com.badlogic.gdx.audio.Sound;",
                "class A {",
                "  void f() { Gdx.audio.newSound(null); }",
                "  // com.rndmodgames.futtoboru.audio in a comment is fine",
                "  String s = \"javax.sound\";",
                "  com.rndmodgames.futtoboru.audioless.X ok;",
                "}");
        List<String> hits = find("A.java", src);
        assertEquals(3, hits.size(), String.join("\n", hits));
        assertTrue(hits.get(0).startsWith("A.java:1"), hits.get(0));
        assertTrue(hits.get(2).startsWith("A.java:4"), hits.get(2));
    }

    static List<String> find(String rel, String source) {
        String code = EcsDeterminismGuardTest.blankCommentsAndStrings(source);
        String[] lines = code.split("\n", -1);
        String[] raw = source.split("\n", -1);
        List<String> hits = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            if (AUDIO.matcher(lines[i]).find()) {
                hits.add(rel + ":" + (i + 1) + " " + raw[i].trim());
            }
        }
        return hits;
    }
}
