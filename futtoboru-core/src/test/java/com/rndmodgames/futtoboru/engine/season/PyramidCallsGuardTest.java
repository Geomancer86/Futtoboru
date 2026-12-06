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
 * C2-05a guard (D73, COMPETITIONS_V2 F1/F5): engine code ({@code com/rndmodgames/futtoboru/engine/**}) asks a
 * pyramid ({@code Leagues.topOf}, {@code isTopOf}, {@code inPyramid}, {@code levelOf}, {@code formed}), never the
 * hard-wired Football League: no call of the F1/F5 helpers ({@code footballLeague}, {@code isFootballLeague},
 * {@code inFootballLeague}, {@code isFootballLeagueDivision}, {@code inFootballLeagueDivision},
 * {@code footballLeagueFormed}, the two-argument {@code otherLeagueOf}, {@code dataLevel}) and no comparison with
 * {@code FOOTBALL_LEAGUE}; the constant stays only as a data id (an era scope, a lookup). {@code Leagues.java} defines
 * the helpers (kept for UI/tables code until C2-05b) and is not scanned.
 */
class PyramidCallsGuardTest {

    private static final Path ENGINE = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru", "engine");

    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(footballLeague|isFootballLeague|inFootballLeague|isFootballLeagueDivision|inFootballLeagueDivision"
                    + "|footballLeagueFormed|dataLevel)\\s*\\("
                    + "|\\botherLeagueOf\\s*\\([^(),]*(\\(\\))?\\s*,\\s*[^(),]*(\\(\\))?\\s*\\)"
                    + "|FOOTBALL_LEAGUE\\s*\\.\\s*equals\\s*\\("
                    + "|equals\\s*\\(\\s*([\\w.]*\\.)?FOOTBALL_LEAGUE\\s*\\)"
                    + "|(==|!=)\\s*([\\w.]*\\.)?FOOTBALL_LEAGUE\\b");

    @Test
    void engineCodeAsksThePyramidNotTheFootballLeague() throws IOException {
        List<String> hits = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ENGINE)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (f.getFileName().toString().equals("Leagues.java")) {
                    continue;
                }
                String text = Files.readString(f, StandardCharsets.UTF_8);
                Matcher m = FORBIDDEN.matcher(text);
                while (m.find()) {
                    int line = text.substring(0, m.start()).split("\n", -1).length;
                    hits.add(ENGINE.relativize(f) + ":" + line + " " + m.group());
                }
            }
        }
        assertTrue(hits.isEmpty(), "engine code asks Leagues.topOf/inPyramid/levelOf, not the Football League: " + hits);
    }
}
