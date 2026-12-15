package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UX-VOICE: every primary-action label and why line (the Home desk's first thing to do, and the screens' primary
 * buttons, found by scanning the sources near {@code button.primary}) resolved for three careers, written to
 * {@code target/ux-voice.txt}; no off-era word in any of them. Reads in the game's own lookup order (country, rung).
 */
class UxVoiceTest extends BaseTest {

    private static final Path SOURCES = Paths.get("src/main/java");
    private static final Pattern KEY = Pattern.compile("\"([a-z][a-z0-9]*(?:_[a-z0-9]+)+)\"");
    private static final Pattern OLD = Pattern.compile("committee|secretar", Pattern.CASE_INSENSITIVE);
    /** a real body's own words stay (history supports them) */
    private static final Pattern REAL_BODY = Pattern.compile(
            "(management|selection|normalisation|cup|alliance|league|association|disciplinary|appeals?|referees'?|football|international"
                    + "|executive)\\s+committee|(league|association|FA|alliance)\\s+secretar"
                    + "|secretar\\w*\\s+of\\s+the\\s+(league|association|football|FA|alliance)",
            Pattern.CASE_INSENSITIVE);
    /** the Home desk's primary and its why lines (HomeScreenTable.primaryCard) */
    private static final String[] HOME_PREFIXES = { "uxp09_go_", "uxp09_why_", "fhlite_go_match", "tip_uxp09_", "desk_letter", "desk_sheet_", "desk_offer", "desk_retained_list_", "desk_due", "desk_nothing" };

    /** key -> where it was found */
    private static Map<String, String> primaryKeys(Properties en) throws IOException {
        Map<String, String> out = new TreeMap<>();
        for (String k : en.stringPropertyNames()) {
            for (String p : HOME_PREFIXES) {
                if (k.startsWith(p) && k.indexOf('@') < 0) {
                    out.put(k, "Home desk");
                }
            }
        }
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (!lines.get(i).contains("button.primary")) {
                        continue;
                    }
                    for (int j = Math.max(0, i - 4); j <= Math.min(lines.size() - 1, i + 1); j++) {
                        Matcher m = KEY.matcher(lines.get(j));
                        while (m.find()) {
                            String key = m.group(1);
                            if (en.containsKey(key)) {
                                out.putIfAbsent(key, file.getFileName().toString().replace(".java", ""));
                                // its why / tip companions
                                for (String sib : new String[] { key + "_why", "tip_" + key, key + "_tip" }) {
                                    if (en.containsKey(sib)) {
                                        out.putIfAbsent(sib, file.getFileName().toString().replace(".java", ""));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    private static String offEra(String career, String value) {
        if (career.startsWith("1888")) {
            return PeriodWordsGuardTest.bannedWordIn(value);
        }
        if (REAL_BODY.matcher(value).find()) {
            return null;
        }
        Matcher m = OLD.matcher(value);
        return m.find() ? m.group() : null;
    }

    @Test
    void primaryActionsReadInTheirEra() throws IOException {
        Properties en = BundleFragments.builtIn("en_uk");
        Map<String, String> keys = primaryKeys(en);
        assertTrue(keys.size() >= 20, "keys found: " + keys.size());
        String[] careers = { "1888 England", "1965 England manager", "1967 Argentina" };
        List<String> bad = new ArrayList<>();
        StringBuilder report = new StringBuilder();
        try {
            for (String career : careers) {
                if (career.startsWith("1888")) {
                    LanguageModLoader.useCountry("england");
                    LanguageModLoader.useRungSource(() -> null);
                } else {
                    LanguageModLoader.useCountry(career.contains("Argentina") ? "argentina" : "england");
                    LanguageModLoader.useRungSource(() -> "manager");
                }
                report.append("== ").append(career).append(" (").append(keys.size()).append(" keys)\n");
                TreeSet<String> stems = new TreeSet<>();
                for (Map.Entry<String, String> e : keys.entrySet()) {
                    String value = LanguageModLoader.getValue(e.getKey());
                    report.append(e.getKey()).append(" [").append(e.getValue()).append("] = ").append(value).append('\n');
                    String[] words = value.split("\\s+");
                    stems.add((words.length > 1 ? words[0] + " " + words[1] : words[0]).toLowerCase());
                    String word = offEra(career, value);
                    if (word != null && !PeriodWordsGuardTest.exempt(e.getKey())) {
                        bad.add(career + ": " + e.getKey() + " (" + word + ")");
                    }
                }
            }
        } finally {
            LanguageModLoader.useCountry(null);
            LanguageModLoader.useRungSource(null);
        }
        Path out = Paths.get("target/ux-voice.txt");
        Files.createDirectories(out.getParent());
        Files.writeString(out, report.toString(), StandardCharsets.UTF_8);
        assertTrue(bad.isEmpty(), "off-era words on primary actions: " + bad);
    }
}
