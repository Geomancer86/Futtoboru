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

import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;

/**
 * WORD-PASS (FUT-04 M7, D57): the English text a player reads in an 1888-1900 career uses the words of the time. Inside
 * a career the player's role is the club secretary, the crowd are supporters, and there is no transfer window, agent's
 * fee, striker, midfielder, coach, stadium, clean sheet, assist, team talk or substitution.
 * <p>
 * Scans every value of the en_uk and en_us base bundles and their fragments. Not scanned: era messages dated after
 * 1900 ({@code era.<body>-<year>-...}), and the keys of {@link #EXCEPTIONS}, each with the reason it may keep the word.
 */
public class PeriodWordsGuardTest {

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
    private static final Map<String, String> EXCEPTION_PREFIXES = Map.ofEntries(
            Map.entry("nat19_", "NAT-19: the national match day, played only by the holder of a manager-mode national post"),
            Map.entry("nat_aim_", "NAT-20: the Association's aims, set only for a manager-mode national post"),
            Map.entry("watch_board_","TB-10b: the board pop-out of the substitute picker, which no match before 1965 opens"),
            Map.entry("nat_post_","NAT-14a: the national post letters, written only for a manager-mode selection row (committee years have no post)"),
            Map.entry("nat_desk_", "NAT-14a: the national desk, shown only to a holder of a manager-mode national post"),
            Map.entry("dashboard_national", "NAT-14a: Home line of a national post holder (manager-mode rows only)"),
            Map.entry("jobs_national_", "NAT-14b: national vacancies, opened only for manager-mode selection rows"),
            Map.entry("nat_offer_", "NAT-14b: national post offers, sent only for manager-mode selection rows"),
            Map.entry("nat_start_why_open", "NAT-24: shown only for a side whose start-date row offers a manager post"),
            Map.entry("nat_start_exclusive", "NAT-24: shown only when an offered (manager-mode) post and a club are both picked"),
            Map.entry("newcareer_bg_", "the later-era backgrounds (manager, agent...): not selectable in 1.0 (professions.json)"),
            Map.entry("match_sub_", "SUB-06: line-ups and report lines written only for a match that named a bench (1965-66 on)"),
            Map.entry("sub_news_", "SUB-06: the first-substitute news, sent only when a substitute comes on (1965-66 on)"),
            Map.entry("player_sub_", "SUB-06: a man's substitute appearances, shown only when he has any (1965-66 on)"),
            Map.entry("mgr12_", "MGR-12: the Argentine entrenador lever and the comision, not in an English 1888-1900 career"),
            Map.entry("staff_posts_", "MGR-09: names the later posts to say that no club keeps them yet (true in 1888)"),
            Map.entry("tip_shape_", "TAC65-02: the 1958-70 shapes, offered (and shown) only from 1958 (TacticWords hides them)"),
            Map.entry("watch_sub_count", "MATCH-UX-5: the Substitute button's count and why, hidden when the side has no bench (before 1965)"),
            Map.entry("position_place_", "POS-a: the modern places (Striker, Midfielder...), read only for a later position set (Place.modern)"),
            Map.entry("view_subs_caption", "VIEW-SUBS: the viewer's caption of a substitution, which no match before 1965 has"));

    /** A key that may keep a banned word, and why. */
    private static final Map<String, String> EXCEPTIONS = Map.ofEntries(
            Map.entry("finances_msg_limit_near_body", "the bank manager: a period word, not the player's role"),
            Map.entry("msg_injury_no_substitutes", "says there are no substitutes (true in 1888)"),
            Map.entry("interval_hurt_line", "says there are no substitutes (true in 1888)"),
            Map.entry("voices_press_down_2", "says there are no substitutes (true in 1888)"),
            Map.entry("preview_bench_heading", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("team_sheet_bench", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("tip_team_sheet_bench_keeper", "SUB-02: shown only when the era names a bench (1965-66 on)"),
            Map.entry("paper_intl_manager_in", "NAT-13: written only when a national side gets a manager (dated selection rows; committee-picked sides have none)"),
            Map.entry("paper_intl_manager_out", "NAT-13: written only when a national side dismisses its manager (dated selection rows; committee-picked sides have none)"),
            Map.entry("uxp21_pitch_1965_66", "UXP-21: the 1965-66 start pitch says it is the first League season with a substitute"),
            Map.entry("bench_advice_keeper", "GP-04: shown only when the dated laws allow a substitute (1965-66 on)"),
            Map.entry("hurt_law_any", "GP-04: shown only when the dated laws allow a substitute (1965-66 on)"),
            Map.entry("hurt_law_injury", "GP-04: shown only when the dated laws allow a substitute (1965-66 on)"),
            Map.entry("hurt_law_interval", "GP-04: shown only when the dated laws allow a substitute (1965-66 on)"),
            Map.entry("hurt_law_none_left", "GP-04: shown only when the dated laws allow a substitute (1965-66 on)"),
            Map.entry("hurt_call_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("hurt_tip_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("hurt_advice_substitute", "SUB-04: offered only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_keeper_only", "SUB-04: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_none_left", "SUB-04: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_quota", "FIX-QUOTA: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("msg_injury_sub_none", "SUB-04: written only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_used_line", "FIX-SUBORDER: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("interval_sub_tactical_line", "SUB-07: shown only when the laws allow a tactical change (1967 on)"),
            Map.entry("sub_advice_none", "SUB-07: shown only when the era allows a substitute (1965-66 on)"),
            Map.entry("tip_sub_tactical", "SUB-07: shown only when the laws allow a tactical change (1967 on)"),
            Map.entry("who_holder_coach", "MGR-05: the coach holds a power only once a club keeps one (later eras)"),
            Map.entry("who_why_coach", "MGR-05: the coach holds a power only once a club keeps one (later eras)"),
            Map.entry("brief_holder_coach", "BRIEF-01: the coach holds the fees power only once a club keeps one (later eras)"),
            Map.entry("handover_letter_secretary", "MGR-07: written only when a committee offers a manager's post"),
            Map.entry("handover_letter_secretary@argentina", "MGR-07: written only when a committee offers a manager's post (FIX-ARG-COMMITTEE)"),
            Map.entry("position_striker", "TAC65-01: a 1958-70 place, in the slots of the modern shapes only"),
            Map.entry("cont12_sub_why_competition", "CONT-12: a 1965-66 UEFA tie's bench line (substitutes exist from 1965)"),
            Map.entry("season_laws_subs_any", "POL-06: laws page line only in a season with substitutes (1965 on)"),
            Map.entry("season_laws_subs_injury", "POL-06: laws page line only in a season with substitutes (1965 on)"),
            Map.entry("season_laws_subs_keeper", "POL-06: laws page line only in a season with keeper substitutes (Argentina 1959 on)"),
            Map.entry("chairman_letter_default_name", "MGR65-DESK: the chairman's letter goes only to a player on the manager rung"),
            Map.entry("follow_ask_stops_tip", "SUB-INSTANT-STOP: the checkbox shows only on a day whose rule allows any substitute (1967-68 on)"),
            Map.entry("laws_subs_any", "START65-13: laws letter of a season with substitutes (1965 on); 1888 gets no letter"),
            Map.entry("laws_subs_goalkeeper_injury", "START65-13: laws letter of a season with substitutes (1965 on); 1888 gets no letter"),
            Map.entry("laws_subs_injury", "START65-13: laws letter of a season with substitutes (1965 on); 1888 gets no letter"),
            Map.entry("laws_subs_none", "START65-13: laws letter of a season with substitutes (1965 on); 1888 gets no letter"),
            Map.entry("watch_why_shape_four_four_two", "TAC65-05: a 1958-70 shape's order, offered from its season only"),
            Map.entry("watch_why_shape_four_three_three", "TAC65-05: a 1958-70 shape's order, offered from its season only"),
            Map.entry("watch_why_shape_catenaccio", "TAC65-06: a 1958-70 shape's order, offered from its season only"),
            Map.entry("watch_sub_button", "TAC65-09: the Substitute button, hidden when the side has no bench (every match before 1965)"),
            Map.entry("watch_sub_why_limit", "TAC65-09: the Substitute button's why line, hidden before 1965"),
            Map.entry("watch_sub_why_no_substitutes", "TAC65-09: the Substitute button's why line, hidden before 1965"),
            Map.entry("tac_counter_shape_fourtwofour", "TAC65-03: a 1958-70 shape step, hidden before 1958 (TacticWords)"),
            Map.entry("tac_does_shape_fourfourtwo", "TAC65-03: a 1958-70 shape step, hidden before 1958 (TacticWords)"),
            Map.entry("tac_does_shape_catenaccio", "TAC65-03: a 1958-70 shape step, hidden before 1958 (TacticWords)"),
            Map.entry("stats_subs", "INST-PAR: the stats row shows only once a substitute came on (MatchStats.shown, 1965 on)"),
            Map.entry("succession_kind_post_coach", "SUCC-03: the coach post is offered only once a club keeps one (Profession.COACH, later eras)"),
            Map.entry("newcareer_desk_manager", "FIX-DEV7: offered only to a start on the manager rung (DeskPreset.offered)"),
            Map.entry("sp_title_mgr", "REV65-03: the profile card of a club on the manager rung only (SecretaryProfileCard.rungKey)"),
            Map.entry("sp_aud_peers_mgr", "REV65-03: the profile card of a club on the manager rung only (SecretaryProfileCard.rungKey)"),
            Map.entry("committee_confidence@manager", "REV65-07: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("board_confidence@manager", "ENG-REV: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("committee_secretary@manager", "REV65-07: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("occ_title@manager", "ASM-11: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("occ_text@manager", "ASM-11: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("occ_why@manager", "ASM-11: the manager rung's words (key@manager, LanguageModLoader.useRungSource)"),
            Map.entry("sp_aud_peers_mgr@argentina", "REV65-03: the profile card of a club on the manager rung only (SecretaryProfileCard.rungKey)"));

    private static final Pattern ERA_YEAR = Pattern.compile("^era\\.[a-z]+-(\\d{4})-");

    private static Pattern word(String regex) {
        return Pattern.compile("\\b(" + regex + ")\\b", Pattern.CASE_INSENSITIVE);
    }

    /** Whether a key is not shown in an 1888-1900 career, or keeps its word for a documented reason. */
    static boolean exempt(String key) {
        if (key.endsWith(TacticWords.MODERN)) {
            return true; // TAC65-11: a modern-book variant, read only from the modern sheet (1958 on)
        }
        if (key.endsWith("@manager")) {
            return true; // ENGREV-12: the manager rung's words, read only by a career on that rung (useRungSource)
        }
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

    // ------------------------------------------------------------------------- TAC65-11: the tactics book by era

    /** Words of the 1888 book a 1965 tactics screen must not show (case-insensitive whole words). */
    public static final List<Pattern> OLD_ONLY = List.of(word("prowlers?"), word("rush(es)?"), word("backing up"),
            word("feeder"), word("Preston"), word("Blackburn Olympic"), word("rule of the day"),
            word("combination"), word("half-backs?"), word("wing forwards?"), word("charg(e|es|ing)"),
            word("independent"), word("hustle"));

    /** Words of the 1965 book an 1888 tactics screen must not show. */
    public static final List<Pattern> MODERN_ONLY = List.of(word("midfield(ers?)?"), word("strikers?"),
            word("overlap(s|ping)?"), word("sweepers?"), word("catenaccio"), word("wingers?"), word("zone marking"),
            word("man-to-man"), word("4-2-4"), word("4-3-3"), word("4-4-2"), word("byline"), word("the box"),
            word("back four"));

    /** The English (UK) base bundle with its fragments over it (the game's lookup order). */
    private static Properties englishUk() throws IOException {
        Properties all = new Properties();
        for (Path file : files("en_uk")) {
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                all.load(in);
            }
        }
        return all;
    }

    /** The shown keys of the plain tactics book of {@code season} whose text carries a {@code banned} word. */
    static List<String> offences(int season, List<Pattern> banned) throws IOException {
        Properties en = englishUk();
        List<String> found = new ArrayList<>();
        for (String key : TacticWords.shownKeys(TacticCatalogue.loadDefault(), season, null,
                k -> en.getProperty(k) != null)) {
            String value = en.getProperty(key);
            if (value == null) {
                found.add(key + " (missing)");
                continue;
            }
            for (Pattern p : banned) {
                Matcher m = p.matcher(value);
                if (m.find()) {
                    found.add(key + " (\"" + m.group(1) + "\")");
                }
            }
        }
        return found;
    }

    @Test
    void the1965TacticsBookShowsNoWordOf1888() throws IOException {
        List<String> found = offences(1965, OLD_ONLY);
        assertTrue(found.isEmpty(), "1888-only words on the 1965 tactics screen (add a _modern variant): " + found);
    }

    @Test
    void the1888TacticsBookShowsNoWordOf1965() throws IOException {
        List<String> found = offences(1888, MODERN_ONLY);
        assertTrue(found.isEmpty(), "1965-only words on the 1888 tactics screen: " + found);
    }

    @Test
    void the1888BookKeepsItsWordsAndThe1965BookHasItsOwn() throws IOException {
        Properties en = englishUk();
        java.util.function.Predicate<String> has = k -> en.getProperty(k) != null;
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        List<String> old = TacticWords.shownKeys(catalogue, 1888, null, has);
        for (String key : old) {
            assertTrue(!key.endsWith(TacticWords.MODERN), "1888 words unchanged: " + key);
        }
        assertTrue(!old.contains("tac_set_fullbacks"), "no full-backs' setting in 1888");
        List<String> modern = TacticWords.shownKeys(catalogue, 1965, null, has);
        assertTrue(modern.contains("tac_set_winghalves_modern"), "the wing halves read Midfield in 1965");
        assertTrue(modern.contains("tac_set_fullbacks"), "the full-backs' setting is shown in 1965");
        // every setting reads in 1965 words: its own variant, or a base label free of 1888 words
        for (TacticCatalogue.Setting s : catalogue.settings()) {
            String key = TacticWords.key(s.labelKey(), true, has);
            for (Pattern p : OLD_ONLY) {
                assertTrue(!p.matcher(en.getProperty(key)).find(), key);
            }
        }
    }
}
