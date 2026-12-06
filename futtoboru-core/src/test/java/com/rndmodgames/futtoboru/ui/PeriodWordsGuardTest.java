package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * WORD-PASS (FUT-04 M7, D57): the English text a player reads in an 1888-1900 career uses the words of the time. Inside
 * a career the player's role is the club secretary, the crowd are supporters, and there is no transfer window, agent's
 * fee, striker, midfielder, coach, stadium, clean sheet, assist, team talk or substitution.
 * <p>
 * Scans every value of the en_uk and en_us base bundles and their fragments. Not scanned: era messages dated after
 * 1900 ({@code era.<body>-<year>-...}), and the keys of {@link #EXCEPTIONS}, each with the reason it may keep the word.
 */
class PeriodWordsGuardTest {

    private static final Path BUNDLES = Paths.get("src/main/resources/mods/language");
    private static final String[] LANGUAGES = { "en_uk", "en_us" };

    /** The last year of the careers this guard speaks for (the 1.0 seasons and the decade after). */
    private static final int LAST_YEAR = 1900;

    /** The banned words, as case-insensitive whole-word patterns. */
    private static final List<Pattern> BANNED = List.of(
            word("managers?"),
            word("fans?"),
            word("transfer windows?"),
            word("agent'?s? fees?"),
            word("strikers?"),
            word("midfielders?"),
            word("coach(es|ing)?"),
            word("stadium?s?|stadia"),
            word("clean sheets?"),
            word("assists?"),
            word("team talks?"),
            word("tactics board"),
            word("substitut(e|es|ed|ion|ions)"));

    /** A key prefix any key of which may keep a banned word, and why. */
    private static final Map<String, String> EXCEPTION_PREFIXES = Map.of(
            "newcareer_bg_", "the later-era backgrounds (manager, agent...): not selectable in 1.0 (professions.json)",
            "match_sub_", "SUB-06: line-ups and report lines written only for a match that named a bench (1965-66 on)",
            "sub_news_", "SUB-06: the first-substitute news, sent only when a substitute comes on (1965-66 on)",
            "player_sub_", "SUB-06: a man's substitute appearances, shown only when he has any (1965-66 on)");

    /** A key that may keep a banned word, and why. */
    private static final Map<String, String> EXCEPTIONS = Map.ofEntries(
            Map.entry("finances_msg_limit_near_body", "the bank manager: a period word, not the player's role"),
            Map.entry("msg_injury_no_substitutes", "says there are no substitutes (true in 1888)"),
            Map.entry("interval_hurt_line", "says there are no substitutes (true in 1888)"),
            Map.entry("voices_press_down_2", "says there are no substitutes (true in 1888)"),
            Map.entry("preview_bench_heading", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("team_sheet_bench", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("tip_team_sheet_bench_keeper", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("hurt_call_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("hurt_tip_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("hurt_advice_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_keeper_only", "SUB-04: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_none_left", "SUB-04: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_quota", "FIX-QUOTA: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("msg_injury_sub_none", "SUB-04: written only when the era allows a substitute (1965-66 on)"));

    private static final Pattern ERA_YEAR = Pattern.compile("^era\\.[a-z]+-(\\d{4})-");

    private static Pattern word(String regex) {
        return Pattern.compile("\\b(" + regex + ")\\b", Pattern.CASE_INSENSITIVE);
    }

    /** Whether a key is not shown in an 1888-1900 career, or keeps its word for a documented reason. */
    static boolean exempt(String key) {
        if (EXCEPTIONS.containsKey(key)) {
            return true;
        }
        for (String prefix : EXCEPTION_PREFIXES.keySet()) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        Matcher era = ERA_YEAR.matcher(key);
        return era.find() && Integer.parseInt(era.group(1)) > LAST_YEAR;
    }

    /** The banned word a value carries, or null. */
    static String bannedWordIn(String value) {
        for (Pattern p : BANNED) {
            Matcher m = p.matcher(value);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }

    private static List<Path> files(String language) throws IOException {
        List<Path> out = new ArrayList<>();
        out.add(BUNDLES.resolve("BaseBundle_" + language + ".properties"));
        Path fragments = BUNDLES.resolve("fragments").resolve(language);
        if (Files.isDirectory(fragments)) {
            try (Stream<Path> files = Files.list(fragments)) {
                files.filter(f -> f.toString().endsWith(".properties")).sorted().forEach(out::add);
            }
        }
        return out;
    }

    @Test
    void noModernWordsInTheEnglishText() throws IOException {
        List<String> found = new ArrayList<>();
        for (String language : LANGUAGES) {
            for (Path file : files(language)) {
                Properties values = new Properties();
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    values.load(in);
                }
                Map<String, String> sorted = new TreeMap<>();
                values.forEach((k, v) -> sorted.put((String) k, (String) v));
                sorted.forEach((key, value) -> {
                    String banned = exempt(key) ? null : bannedWordIn(value);
                    if (banned != null) {
                        found.add(BUNDLES.relativize(file) + ": " + key + " (\"" + banned + "\")");
                    }
                });
            }
        }
        assertTrue(found.isEmpty(), "modern words in 1888-career text (use the period word, or add a documented"
                + " exception): " + found);
    }

    @Test
    void theGuardCatchesAndExemptsWhatItShould() {
        assertTrue(bannedWordIn("Create a new manager") != null);
        assertTrue(bannedWordIn("The Fans cheer") != null);
        assertTrue(bannedWordIn("the transfer window opens") != null);
        assertTrue(bannedWordIn("Half-time team talk") != null);
        assertTrue(bannedWordIn("Supporters") == null);
        assertTrue(bannedWordIn("The club secretary") == null);
        assertTrue(bannedWordIn("a fanfare") == null);
        assertTrue(exempt("era.league-1908-transfer-fee-cap.title"));
        assertTrue(!exempt("era.league-1890-something.title"));
        assertTrue(exempt("newcareer_bg_agent"));
        assertTrue(!exempt("squad_col_fan"));
    }
}
