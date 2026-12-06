package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * ARG-PLAY-2 guard over all of {@code futtoboru-core/src/main/java}: a season window ("this season from 1 August",
 * "September to April", "the 1st of May review") is asked of {@link SeasonWindow} (or {@link ContractCalendar}), never
 * written as an English month, so an Argentine calendar-year career gets its own dates. Flagged in game code: a
 * month compared with a number ({@code getMonthValue() >= 8}, {@code getMonth() == Month.MAY}), a date built from a
 * year expression and a fixed month ({@code LocalDate.of(year, 9, 1)}) and a {@code MonthDay.of}. The allow-list
 * holds the sources themselves, the true England-only historical events, the climate (winter months) and the
 * calendar maths that are not season windows, each with its reason; one line may carry {@value #MARK} in a comment
 * with its reason instead.
 */
class SeasonWindowGuardTest {

    private static final Path ROOT = Paths.get("src", "main", "java");
    private static final String P = "com/rndmodgames/futtoboru/";
    /** a line comment marking one allowed line, followed by its reason */
    static final String MARK = "SEASON-WINDOW-OK";

    /** file (path under src/main/java) -> why its month literals are not a season window */
    static final Map<String, String> ALLOWED = Map.ofEntries(
            // the sources
            Map.entry(P + "engine/contracts/SeasonWindow.java", "the season-window source"),
            Map.entry(P + "engine/contracts/ContractCalendar.java", "the engagements' calendar (England and calendar year)"),
            Map.entry(P + "engine/temporal/CalendarRules.java", "the data calendars (season.json calendar blocks)"),
            Map.entry(P + "engine/temporal/SeasonCalendar.java", "the league/cup calendar read from the data"),
            Map.entry(P + "history/HistoryProvider.java", "a season label's end date, both calendars handled"),
            // England-only historical events
            Map.entry(P + "engine/contracts/ContractYears.java", "the era rule read at 1 September, as WageCap reads its"),
            Map.entry(P + "engine/contracts/WageCap.java", "the Football League's maximum wage, an England-only rule"),
            Map.entry(P + "engine/grounds/LimitedCompanies.java", "English company law: directors elected in June"),
            Map.entry(P + "engine/grounds/GroundMoves.java", "an English landowner's lease renews at midsummer (15 June)"),
            Map.entry(P + "engine/foreign/ForeignLeagues.java", "Argentina's own AI league opening (23 April), sourced"),
            // the climate: northern-hemisphere winter, not the season
            Map.entry(P + "engine/finances/Holidays.java", "bank holidays (Christmas, New Year)"),
            Map.entry(P + "engine/temporal/Climate.java", "the climate source (ARG-PLAY-2b: hemisphere by country)"),
            // calendar maths that are not season windows
            Map.entry(P + "match/ecs/view/AtmosphereEra.java", "first/last day of a calendar year"),
            Map.entry(P + "system/newgame/NewCareerBuilder.java", "April start option of an England season"),
            Map.entry(P + "tables/authority/RuleBookPanel.java", "a law's year picked as 1 September of that year"));

    private static final Pattern MONTH_COMPARED = Pattern.compile(
            "getMonthValue\\s*\\(\\s*\\)\\s*(>=|<=|==|!=|>|<)\\s*\\d"
                    + "|\\d\\s*(>=|<=|==|!=|>|<)\\s*[\\w.()]*getMonthValue\\s*\\("
                    + "|getMonth\\s*\\(\\s*\\)\\s*(==|!=)\\s*(java\\s*\\.\\s*time\\s*\\.\\s*)?Month\\s*\\.");
    private static final Pattern FIXED_MONTH_DATE = Pattern.compile(
            "\\bLocalDate(Time)?\\s*\\.\\s*of\\s*\\(\\s*[A-Za-z_(][^,;]*,\\s*(\\d{1,2}|(java\\s*\\.\\s*time\\s*\\.\\s*)?Month\\s*\\.\\s*[A-Z]+)\\s*,");
    private static final Pattern MONTH_DAY = Pattern.compile("\\bMonthDay\\s*\\.\\s*of\\s*\\(");

    @Test
    void noEnglishSeasonWindowOutsideTheSource() throws IOException {
        if (!Files.isDirectory(ROOT)) {
            return; // not run from the module directory
        }
        List<String> hits = new ArrayList<>();
        int scanned = 0;
        try (Stream<Path> files = Files.walk(ROOT)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String rel = ROOT.relativize(file).toString().replace('\\', '/');
                scanned++;
                if (!ALLOWED.containsKey(rel)) {
                    hits.addAll(find(rel, Files.readString(file)));
                }
            }
        }
        assertTrue(scanned >= 100, "scanned " + scanned);
        assertTrue(hits.isEmpty(), "English month windows outside SeasonWindow (use SeasonWindow, or allow-list a true"
                + " England-only event with its reason):\n" + String.join("\n", hits));
    }

    @Test
    void everyAllowedFileStillExists() {
        if (!Files.isDirectory(ROOT)) {
            return;
        }
        for (String rel : ALLOWED.keySet()) {
            assertTrue(Files.isRegularFile(ROOT.resolve(rel)), "allow-listed file gone: " + rel);
        }
    }

    @Test
    void detectorFindsTheEnglishWindows() {
        String src = String.join("\n",
                "class A {",
                "  int a(LocalDate d) { return d.getMonthValue() >= 8 ? d.getYear() : d.getYear() - 1; }",
                "  LocalDate b(int season) { return LocalDate.of(season, 9, 1); }",
                "  MonthDay c = MonthDay.of(Month.MAY, 1);",
                "  boolean e(LocalDate d) { return d.getMonth() == Month.MAY; }",
                "  LocalDate f() { return LocalDate.of(1888, 9, 1); }",
                "  // d.getMonthValue() >= 9 in a comment",
                "  String g = \"LocalDate.of(year, 5, 1)\";",
                "  int h(LocalDate d) { return SeasonWindow.yearOf(d, Month.JULY); }",
                "  LocalDate i(int y) { return LocalDate.of(y, 6, 15); } // SEASON-WINDOW-OK: midsummer",
                "}");
        List<String> hits = find("A.java", src);
        assertEquals(4, hits.size(), String.join("\n", hits));
        assertTrue(hits.get(0).startsWith("A.java:2 "), hits.get(0));
        assertTrue(hits.get(1).startsWith("A.java:3 "), hits.get(1));
        assertTrue(hits.get(2).startsWith("A.java:4 "), hits.get(2));
        assertTrue(hits.get(3).startsWith("A.java:5 "), hits.get(3));
    }

    static List<String> find(String rel, String source) {
        String[] lines = blank(source).split("\n", -1);
        String[] raw = source.split("\n", -1);
        List<String> hits = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            if (raw[i].contains("// " + MARK) || raw[i].contains("(" + MARK)) {
                continue;
            }
            for (Pattern p : List.of(MONTH_COMPARED, FIXED_MONTH_DATE, MONTH_DAY)) {
                Matcher m = p.matcher(lines[i]);
                if (m.find()) {
                    hits.add(rel + ":" + (i + 1) + " " + raw[i].trim());
                    break;
                }
            }
        }
        return hits;
    }

    /** the source with comments and string/char literals blanked (line breaks kept) */
    static String blank(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int n = s.length();
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                while (i < n && s.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
                if (i < n) {
                    out.append('\n');
                }
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int end = s.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                for (; i < end; i++) {
                    out.append(s.charAt(i) == '\n' ? '\n' : ' ');
                }
                i--;
            } else if (c == '"' || c == '\'') {
                out.append(' ');
                i++;
                while (i < n && s.charAt(i) != c && s.charAt(i) != '\n') {
                    if (s.charAt(i) == '\\') {
                        out.append(' ');
                        i++;
                    }
                    out.append(' ');
                    i++;
                }
                out.append(' ');
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
