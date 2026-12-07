package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * C2-15 guard (D73, COMPETITIONS_V2 section 3 and F15): competition code never reads the career's calendar. The
 * career's country ({@code ContractCalendar.country()}, and the helpers that read it: {@code SeasonCalendar.activeCountry},
 * {@code Climate.careerCountry}, the one-argument {@code SeasonCalendar.startYearOf/forDate/playedSeasonOf/rolloverOf}
 * and the country-less {@code ContractCalendar} season questions) stays the player's calendar for contracts and
 * wages; each league and cup asks its own country's calendar, so England and Argentina can both run in one career.
 */
class CompetitionCalendarGuardTest {

    private static final Path MAIN = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru", "engine");

    /** the competition packages and files: leagues, pyramids, cups, foreign leagues, the authority and its scripts */
    static final List<Path> SCOPE = List.of(MAIN.resolve("season"), MAIN.resolve("cup"), MAIN.resolve("foreign"),
            MAIN.resolve("AuthorityManager.java"), MAIN.resolve("ScriptsManager.java"),
            MAIN.resolve(Paths.get("team", "ReserveCompetitions.java")), MAIN.resolve(Paths.get("era", "TableRules.java")));

    /** one call argument with no top-level comma (nested calls allowed two deep) */
    private static final String ONE_ARG = "\\((?:[^(),]|\\((?:[^()]|\\([^()]*\\))*\\))*\\)";

    static final Pattern FORBIDDEN = Pattern.compile(
            "\\bContractCalendar\\s*\\.\\s*country\\s*\\(\\s*\\)"
                    + "|\\bactiveCountry\\s*\\(\\s*\\)|\\bcareerCountry\\s*\\(\\s*\\)"
                    + "|\\bContractCalendar\\s*\\.\\s*isCalendarYear\\s*\\(\\s*\\)"
                    + "|\\bSeasonCalendar\\s*\\.\\s*(startYearOf|forDate|playedSeasonOf|rolloverOf)\\s*" + ONE_ARG
                    + "|\\bContractCalendar\\s*\\.\\s*(seasonOf|seasonEnd|nextSeasonStart|retainedListOpens"
                    + "|isCloseSeason|seasonName)\\s*" + ONE_ARG);

    @Test
    void competitionCodeAsksItsOwnCountrysCalendar() throws IOException {
        List<String> hits = new ArrayList<>();
        int scanned = 0;
        for (Path root : SCOPE) {
            assertTrue(Files.exists(root), "the guard's scope exists: " + root);
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    scanned++;
                    String text = stripComments(Files.readString(f, StandardCharsets.UTF_8));
                    Matcher m = FORBIDDEN.matcher(text);
                    while (m.find()) {
                        int line = text.substring(0, m.start()).split("\n", -1).length;
                        hits.add(MAIN.relativize(f) + ":" + line + " " + m.group());
                    }
                }
            }
        }
        assertTrue(scanned > 40, "the guard scanned the competition code (" + scanned + " files)");
        assertTrue(hits.isEmpty(), "competition code asks its own country's calendar (Leagues.calendarCountry, "
                + "SeasonCalendar.startYearOf(date, country)), never the career's: " + hits);
    }

    @Test
    void thePatternCatchesTheCareerCalendar() {
        for (String bad : List.of("ContractCalendar.country()", "SeasonCalendar.activeCountry()",
                "Climate.careerCountry()", "SeasonCalendar.startYearOf(now.toLocalDate())",
                "SeasonCalendar.forDate(seasonStart)", "SeasonCalendar.playedSeasonOf(game.getGameDate().toLocalDate())",
                "SeasonCalendar.rolloverOf(year)", "ContractCalendar.seasonOf(day)", "ContractCalendar.nextSeasonStart(year - 1)",
                "ContractCalendar.seasonName(ContractCalendar.seasonOf(day))", "ContractCalendar.isCalendarYear()")) {
            assertTrue(FORBIDDEN.matcher(bad).find(), bad);
        }
        for (String ok : List.of("SeasonCalendar.startYearOf(now.toLocalDate(), country)",
                "SeasonCalendar.forDate(start.toLocalDate(), league.getCountryDataId())",
                "SeasonCalendar.playedSeasonOf(day, Leagues.calendarCountry(league))", "SeasonCalendar.forSeason(year)",
                "SeasonCalendar.defaultStartYearOf(date)", "ContractCalendar.nextSeasonStart(country, year - 1)",
                "ContractCalendar.seasonOf(COUNTRY, day)", "ContractCalendar.isCalendarYear(country)",
                "SeasonCalendar.forCupDate(date)")) {
            assertFalse(FORBIDDEN.matcher(ok).find(), ok);
        }
    }

    /** blanks block and line comments (newlines kept, so line numbers stay true) */
    static String stripComments(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        boolean str = false;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (str) {
                out.append(c);
                if (c == '\\' && i + 1 < text.length()) {
                    out.append(text.charAt(++i));
                } else if (c == '"') {
                    str = false;
                }
                i++;
            } else if (c == '\'') { // a char literal ('"', '\'')
                int end = text.charAt(i + 1) == '\\' ? text.indexOf('\'', i + 3) : text.indexOf('\'', i + 2);
                end = end < 0 ? text.length() : end + 1;
                out.append(text, i, end);
                i = end;
            } else if (c == '"') {
                str = true;
                out.append(c);
                i++;
            } else if (text.startsWith("//", i)) {
                while (i < text.length() && text.charAt(i) != '\n') {
                    i++;
                }
            } else if (text.startsWith("/*", i)) {
                int end = text.indexOf("*/", i + 2);
                end = end < 0 ? text.length() : end + 2;
                for (int k = i; k < end; k++) {
                    if (text.charAt(k) == '\n') {
                        out.append('\n');
                    }
                }
                i = end;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
