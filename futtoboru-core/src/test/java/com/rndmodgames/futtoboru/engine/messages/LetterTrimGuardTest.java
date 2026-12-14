package com.rndmodgames.futtoboru.engine.messages;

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

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;

/**
 * NAT66C-ROOT guard: letter text may start with a link token (a leading U+0001 marker) and {@code String.trim()} drops
 * it, leaving a raw "P:713171Name". In any file that builds letters, a body must be finished with
 * {@code LetterTokens.tidy} (or {@code strip()}), never {@code .trim()}.
 */
class LetterTrimGuardTest {

    /** a built text trimmed: a StringBuilder's toString, a body/text/lines/letter variable, or a letter setter's argument */
    private static final Pattern BAD = Pattern.compile(
            "(toString\\(\\)|\\b(body|lines|letter|men|paragraph)|format\\([^;]*\\))\\s*\\.trim\\(\\)|(setPlainTextMessage|LetterTokens\\.(set|append))\\([^;]*\\.trim\\(\\)");

    @Test
    void noLetterBodyIsTrimmedWithTrim() throws IOException {
        Path root = Paths.get("src/main/java");
        assertTrue(Files.isDirectory(root), "run from futtoboru-core: " + root.toAbsolutePath());
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String src = Files.readString(f);
                if (!src.contains("LetterTokens") && !src.contains("setPlainTextMessage") && !src.contains("deliverMessage")) {
                    continue;
                }
                String[] lines = src.split("\n");
                for (int i = 0; i < lines.length; i++) {
                    boolean wrapped = i + 1 < lines.length && lines[i + 1].strip().startsWith(".trim()");
                    if (BAD.matcher(lines[i]).find() || wrapped && BAD.matcher(lines[i] + lines[i + 1].strip()).find()) {
                        found.add(f.getFileName() + ":" + (i + 1) + " " + lines[i].strip());
                    }
                }
            }
        }
        assertEquals(List.of(), found, "use LetterTokens.tidy(...) or strip() on letter text, never trim()");
    }

    @Test
    void tidyKeepsALeadingAndTrailingToken() {
        Club c = new Club("Jacinto");
        c.setId(713171L);
        String lines = "\n  " + LetterTokens.club(c) + ", late of x " + LetterTokens.club(c) + "\n\n";
        String tidy = LetterTokens.tidy(lines);
        assertTrue(tidy.startsWith("\u0001C:713171"), tidy);
        assertTrue(tidy.endsWith("\u0002"), tidy);
        Message m = LetterTokens.set(new Message(), LetterTokens.tidy("\n" + LetterTokens.club(c) + " is here \n"));
        assertEquals("Jacinto is here", m.getPlainTextMessage());
        assertEquals("", LetterTokens.tidy(null));
    }
}
