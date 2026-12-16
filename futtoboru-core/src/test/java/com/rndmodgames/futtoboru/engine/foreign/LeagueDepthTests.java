package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-16 (COMPETITIONS_V2 section 3): a league's dated depth (full, quick, digest), and ForeignLeagues as the generic
 * digest reader: a second league from its own test CSV runs only in its digest seasons; Argentina stays a digest.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class LeagueDepthTests {

    private static final String TWO = "digest-two";
    private static final long SEED = 7L;

    @AfterEach
    void gameManifest() {
        ForeignLeagues.useManifest(null);
    }

    private static SaveGame gameOn(int year, int month, int day) {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(year, month, day, 0, 0));
        return game;
    }

    @Test
    void wordsParseAndTheLatestCoveringBlockWins() {
        assertEquals(LeagueDepth.FULL, LeagueDepth.parse("full"));
        assertEquals(LeagueDepth.QUICK, LeagueDepth.parse(" Quick "));
        assertEquals(LeagueDepth.DIGEST, LeagueDepth.parse("DIGEST"));
        assertNull(LeagueDepth.parse("scores"));
        List<LeagueDepth.Block> blocks = List.of(new LeagueDepth.Block(1901, 1903, LeagueDepth.DIGEST),
                new LeagueDepth.Block(1904, Integer.MAX_VALUE, LeagueDepth.QUICK),
                new LeagueDepth.Block(1906, 1906, LeagueDepth.DIGEST));
        assertNull(LeagueDepth.at(blocks, 1900));
        assertEquals(LeagueDepth.DIGEST, LeagueDepth.at(blocks, 1903));
        assertEquals(LeagueDepth.QUICK, LeagueDepth.at(blocks, 1905));
        assertEquals(LeagueDepth.DIGEST, LeagueDepth.at(blocks, 1906));
        assertEquals(LeagueDepth.QUICK, LeagueDepth.at(blocks, 1907));
    }

    @Test
    void theGameManifestKeepsArgentinaADigestAndOtherLeaguesFull() {
        assertEquals(LeagueDepth.DIGEST, LeagueDepth.of(ForeignLeagues.ARGENTINA, 1893));
        assertEquals(LeagueDepth.DIGEST, LeagueDepth.of(ForeignLeagues.ARGENTINA, 1966));
        assertEquals(1, ForeignLeagues.entry(ForeignLeagues.ARGENTINA).depth().size());
        assertEquals(LeagueDepth.FULL, LeagueDepth.of("football-league", 1888), "a league outside the manifest is full");
        assertTrue(ForeignLeagues.runs(gameOn(1895, 6, 1)));
    }

    @Test
    void aSecondDigestLeagueReadsItsOwnCsvAndRunsOnlyInItsDigestSeasons() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/depth.json"));
        assertEquals(List.of(ForeignLeagues.ARGENTINA, TWO), ForeignLeagues.leagues());

        Season real = ForeignLeagues.season(TWO, SEED, 1901);
        assertFalse(real.generated());
        assertEquals("two-a", real.champion());
        assertEquals("Two Alpha", ForeignLeagues.clubName(TWO, "two-a", 1901));
        assertEquals(1901, ForeignLeagues.lastRealYear(TWO));
        assertTrue(ForeignLeagues.season(TWO, SEED, 1902).generated());

        assertTrue(ForeignLeagues.runs(gameOn(1902, 6, 1), TWO));
        assertEquals(LeagueDepth.QUICK, LeagueDepth.of(TWO, 1904));
        assertFalse(ForeignLeagues.runs(gameOn(1904, 6, 1), TWO), "a quick season is not a digest");
        assertTrue(ForeignLeagues.runs(gameOn(1906, 6, 1), TWO));
        assertFalse(ForeignLeagues.runs(gameOn(1907, 6, 1), TWO));
        assertEquals(List.of(ForeignLeagues.ARGENTINA), ForeignLeagues.running(gameOn(1905, 6, 1)));
        assertEquals(List.of(1901, 1902, 1903), ForeignLeagues.yearsOn(TWO, LocalDate.of(1903, 12, 31), SEED));
    }

    @Test
    void anAutumnSpringLeagueBeforeItsOpeningIsInTheSeasonBefore() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/leagues.json"));
        assertEquals(1899, ForeignLeagues.seasonOn("dummy-primera", LocalDate.of(1900, 6, 1)));
        assertEquals(1900, ForeignLeagues.seasonOn("dummy-primera", LocalDate.of(1900, 9, 1)));
        assertEquals(1900, ForeignLeagues.seasonOn(ForeignLeagues.ARGENTINA, LocalDate.of(1900, 1, 2)));
    }

    @Test
    void theGameDataSpecAcceptsADepthBlockAndRefusesABadOne() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String good = "\"depth\": [{\"from\": \"1888-89\", \"depth\": \"full\", \"confidence\": \"placeholder\"}],";
        String bad = "\"depth\": [{\"from\": \"1890-91\", \"until\": \"1889-90\", \"depth\": \"deep\"}],";
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                return path.equals("core/competitions.json")
                        ? text.replaceFirst("\"id\": \"football-league\",", "\"id\": \"football-league\", " + good)
                                .replaceFirst("\"id\": \"fa-cup\",", "\"id\": \"fa-cup\", " + bad)
                        : text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
        String errors = data.getReport().errorsText();
        assertFalse(errors.contains("football-league."), errors);
        assertEquals(LeagueDepth.FULL, LeagueDepth.at(LeagueDepth.blocks(
                data.get(GameData.COMPETITION, "football-league").raw("depth"), "test"), 1888));
        assertTrue(errors.contains("is before"), errors);
        assertTrue(errors.contains("one of [digest, full, quick]"), errors);
    }
}
