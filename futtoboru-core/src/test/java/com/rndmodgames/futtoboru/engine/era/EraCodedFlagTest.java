package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * RULE-EFF1: an era event is {@code coded} exactly when it has effects and every effect parameter has a reader in
 * {@code futtoboru-core/src/main/java}: the parameter's name as a string literal ({@code "rules.dangerousPlay"}), the
 * same literal grep as the ACT-01 triage. So the flag cannot drift again when a lane adds or removes a reader: the lane
 * that does either fixes the flag here.
 */
class EraCodedFlagTest {

    private static String sources() throws IOException {
        StringBuilder all = new StringBuilder();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                all.append(Files.readString(f, StandardCharsets.UTF_8)).append('\n');
            }
        }
        return all.toString();
    }

    @Test
    void codedMeansEveryEffectParameterHasAReader() throws IOException {
        String code = sources();
        JsonValue events;
        try (InputStream in = EraCodedFlagTest.class.getResourceAsStream("/gamedata/core/era/events.json")) {
            events = new JsonReader().parse(in);
        }
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        int codedCount = 0;
        for (JsonValue e = events.child; e != null; e = e.next) {
            JsonValue effects = e.get("effects");
            boolean any = effects != null && effects.size > 0;
            List<String> unread = new ArrayList<>();
            for (JsonValue ef = any ? effects.child : null; ef != null; ef = ef.next) {
                String param = ef.getString("param");
                if (!code.contains("\"" + param + "\"")) {
                    unread.add(param);
                }
            }
            // ER66-08: a club op (club.dissolved) is an effect too, read by its op name
            JsonValue ops = e.get("clubOps");
            for (JsonValue op = ops != null ? ops.child : null; op != null; op = op.next) {
                any = true;
                if (!code.contains("\"" + op.getString("op") + "\"")) {
                    unread.add(op.getString("op"));
                }
            }
            boolean coded = any && unread.isEmpty();
            boolean flag = e.getBoolean("coded", false);
            if (coded != flag) {
                wrong.add(e.getString("id") + ": coded " + flag + ", readers say " + coded
                        + (unread.isEmpty() ? "" : " (no reader: " + unread + ")"));
            }
            checked++;
            if (coded) {
                codedCount++;
            }
        }
        assertTrue(checked > 50, "the core events were read: " + checked);
        // RULE-EFF2: 36 -> 38 (added time 1898, the advantage 1903); RULE-90: 39 (McCrum penalty put off, 1890-91);
        // RULE-91: 41 (the League levy 1891, the club majority rule 1892);
        // a lane that removes a reader lowers this on purpose
        assertTrue(codedCount >= 41, "coded events: " + codedCount);
        assertTrue(wrong.isEmpty(), "set `coded` in gamedata/core/era/events.json:\n" + String.join("\n", wrong));
    }
}
