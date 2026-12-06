package com.rndmodgames.futtoboru.engine.season;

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
 * C2-05a/b guard (D73, COMPETITIONS_V2 F1/F5): all main code (core and desktop, engine, UI and tables) asks a pyramid
 * ({@code Leagues.topOf}, {@code isTopOf}, {@code inPyramid}, {@code levelOf}, {@code formed}), never the hard-wired
 * Football League: the F1/F5 helpers ({@code footballLeague}, {@code isFootballLeague}, {@code inFootballLeague},
 * {@code isFootballLeagueDivision}, {@code inFootballLeagueDivision}, {@code footballLeagueFormed}, the
 * two-argument {@code otherLeagueOf}, {@code dataLevel}) are gone and must not come back, and nothing compares with
 * {@code FOOTBALL_LEAGUE} or the literal {@code "football-league"}: those stay only as data ids (an era scope, a body
 * id, a lookup).
 */
class PyramidCallsGuardTest {

    private static final List<Path> ROOTS = List.of(Paths.get("src", "main", "java"),
            Paths.get("..", "futtoboru-desktop", "src", "main", "java"));

    static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(footballLeague|isFootballLeague|inFootballLeague|isFootballLeagueDivision|inFootballLeagueDivision"
                    + "|footballLeagueFormed|dataLevel)\\s*\\("
                    + "|\\botherLeagueOf\\s*\\([^(),]*(\\(\\))?\\s*,\\s*[^(),]*(\\(\\))?\\s*\\)"
                    + "|(FOOTBALL_LEAGUE|\"football-league\")\\s*\\.\\s*equals\\s*\\("
                    + "|equals\\s*\\(\\s*(([\\w.]*\\.)?FOOTBALL_LEAGUE|\"football-league\")\\s*\\)"
                    + "|(==|!=)\\s*([\\w.]*\\.)?FOOTBALL_LEAGUE\\b"
                    + "|case\\s+(([\\w.]*\\.)?FOOTBALL_LEAGUE|\"football-league\")\\s*[:\\-]");

    @Test
    void mainCodeAsksThePyramidNotTheFootballLeague() throws IOException {
        List<String> hits = new ArrayList<>();
        int scanned = 0;
        for (Path root : ROOTS) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    scanned++;
                    String text = Files.readString(f, StandardCharsets.UTF_8);
                    Matcher m = FORBIDDEN.matcher(text);
                    while (m.find()) {
                        int line = text.substring(0, m.start()).split("\n", -1).length;
                        hits.add(root.relativize(f) + ":" + line + " " + m.group());
                    }
                }
            }
        }
        assertTrue(scanned > 100, "the guard scanned the main tree (" + scanned + " files)");
        assertTrue(hits.isEmpty(), "main code asks Leagues.topOf/inPyramid/levelOf, not the Football League: " + hits);
    }

    @Test
    void thePatternCatchesTheOldHelpers() {
        for (String bad : List.of("Leagues.footballLeague(game)", "Leagues.isFootballLeague(g, l)",
                "inFootballLeague(g, c)", "Leagues.footballLeagueFormed(g)", "Leagues.otherLeagueOf(g, club)",
                "Leagues.FOOTBALL_LEAGUE.equals(id)", "id.equals(Leagues.FOOTBALL_LEAGUE)", "\"football-league\".equals(x)",
                "id == FOOTBALL_LEAGUE", "case \"football-league\":")) {
            assertTrue(FORBIDDEN.matcher(bad).find(), bad);
        }
        for (String ok : List.of("EraRules.at(day, Leagues.FOOTBALL_LEAGUE)", "Leagues.topOf(g, Leagues.ENGLAND_FL)",
                "Leagues.otherLeagueOf(g, club, Leagues.ENGLAND_FL)", "m.setSender(\"football-league\")")) {
            assertTrue(!FORBIDDEN.matcher(ok).find(), ok);
        }
    }
}
