package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;
import com.rndmodgames.futtoboru.system.SaveGame;

/** W65-06: ForeignLeagues over a two-league test manifest: each league its own seasons, cache and fork; one paper cap. */
class ForeignLeaguesMultiTests {

    private static final String DUMMY = "dummy-primera";
    private static final long SEED = 42L;
    private static final Function<String, String> TEXT = key -> switch (key) {
    case "paper_abroad_row" -> "{0}: {1} {2}-{3} {4}";
    case "paper_abroad_champions" -> "{0} champions of {1} {2}";
    case "paper_abroad_sim" -> " (sim)";
    default -> key;
    };

    @BeforeEach
    void twoLeagues() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/leagues.json"));
    }

    @AfterEach
    void gameManifest() {
        ForeignLeagues.useManifest(null);
    }

    @Test
    void eachLeagueHasItsOwnSeasonsAndNames() {
        assertEquals(List.of(ForeignLeagues.ARGENTINA, DUMMY), ForeignLeagues.leagues());
        assertEquals(1900, ForeignLeagues.lastRealYear(DUMMY));
        assertEquals(1950, ForeignLeagues.lastRealYear(ForeignLeagues.ARGENTINA));
        Season d = ForeignLeagues.season(DUMMY, SEED, 1900);
        assertFalse(d.generated());
        assertEquals("dummy-a", d.champion());
        assertEquals("Dummy Alpha", ForeignLeagues.clubName(DUMMY, "dummy-a", 1900));
        assertEquals("dummy-a", ForeignLeagues.clubName(ForeignLeagues.ARGENTINA, "dummy-a", 1900), "not Argentina's club");
        assertEquals(List.of(1900), ForeignLeagues.yearsOn(DUMMY, LocalDate.of(1900, 12, 31), SEED));
        assertTrue(ForeignLeagues.yearsOn(DUMMY, LocalDate.of(1899, 12, 31), SEED).isEmpty(), "before its first year");
        assertThrows(IllegalArgumentException.class, () -> ForeignLeagues.season("nope", SEED, 1900));
    }

    @Test
    void generatedSeasonsAreKeyedAndForkedByLeague() {
        assertEquals("foreign:argentine-primera-division:1951", ForeignLeagues.forkName(ForeignLeagues.ARGENTINA, 1951),
                "Argentina's fork name never changes");
        assertEquals("foreign:dummy-primera:1901", ForeignLeagues.forkName(DUMMY, 1901));
        Season d = ForeignLeagues.season(DUMMY, SEED, 1901);
        Season a = ForeignLeagues.season(ForeignLeagues.ARGENTINA, SEED, 1951);
        assertTrue(d.generated() && a.generated());
        assertEquals(List.of("dummy-a", "dummy-d", "dummy-c", "dummy-b"), d.clubs(), "members of its own season before");
        assertFalse(a.clubs().contains("dummy-a"));
        assertEquals(1901, d.year());
        // the same seed and year in two leagues are two seasons; Argentina's is the one its old overload returns
        Season a1901 = ForeignLeagues.season(ForeignLeagues.ARGENTINA, SEED, 1901);
        assertNotEquals(a1901, d);
        assertEquals(a, ForeignLeagues.season(SEED, 1951));
        assertEquals(d.results(), ForeignLeagues.season(DUMMY, SEED, 1901).results(), "seeded");
    }

    @Test
    void thePaperCapsTheResultLinesAcrossLeagues() {
        LocalDate from = LocalDate.of(1900, 6, 11);
        LocalDate to = LocalDate.of(1900, 6, 18);
        List<String> arg = ForeignLeagues.weekLines(List.of(ForeignLeagues.ARGENTINA), SEED, from, to, TEXT);
        List<String> dummy = ForeignLeagues.weekLines(List.of(DUMMY), SEED, from, to, TEXT);
        assertEquals(3, arg.size());
        assertEquals(ForeignLeagues.PAPER_LINES, dummy.size(), "six of its own");
        assertEquals(arg, ForeignLeagues.weekLines(SEED, from, to, TEXT), "Argentina's old overload is the same column");

        List<String> both = ForeignLeagues.weekLines(List.of(ForeignLeagues.ARGENTINA, DUMMY), SEED, from, to, TEXT);
        assertEquals(ForeignLeagues.PAPER_LINES, both.size(), "one cap for all leagues");
        assertEquals(3, both.stream().filter(l -> l.startsWith("foreign_uruguay_name")).count(), "each league in turn");
        assertEquals(3, both.stream().filter(l -> l.startsWith("foreign_argentina_name")).count());
        assertEquals(arg.get(0), both.get(0));
        assertEquals(dummy.get(0), both.get(1));

        // the week its season ended: its champions after the results, outside the cap
        List<String> end = ForeignLeagues.weekLines(List.of(ForeignLeagues.ARGENTINA, DUMMY), SEED,
                LocalDate.of(1900, 6, 25), LocalDate.of(1900, 7, 2), TEXT);
        assertTrue(end.get(end.size() - 1).startsWith("Dummy Alpha champions of foreign_uruguay_name 1900"), end.toString());
    }

    @Test
    void aLeagueRunsFromItsOwnFirstYear() {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(1895, 6, 1, 0, 0));
        assertEquals(List.of(ForeignLeagues.ARGENTINA), ForeignLeagues.running(game));
        game.setGameDate(LocalDateTime.of(1900, 6, 1, 0, 0));
        assertEquals(List.of(ForeignLeagues.ARGENTINA, DUMMY), ForeignLeagues.running(game));
        assertTrue(ForeignLeagues.runs(game, DUMMY));
    }
}
