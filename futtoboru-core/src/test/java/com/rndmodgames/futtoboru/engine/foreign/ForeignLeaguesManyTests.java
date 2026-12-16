package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/** W65-07: every league of the game's manifest has a real first season and a generated one after its last real year. */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class ForeignLeaguesManyTests {

    private static final long SEED = 42L;

    @Test
    void everyLeagueProducesRealAndGeneratedSeasons() {
        assertEquals(15, ForeignLeagues.leagues().size());
        for (String id : ForeignLeagues.leagues()) {
            ForeignLeagueManifest.Entry e = ForeignLeagues.entry(id);
            assertEquals(Detail.SCORES, e.detail(), id);
            int last = ForeignLeagues.lastRealYear(id);
            assertTrue(last >= e.firstYear(), id + " has real seasons");
            Season first = ForeignLeagues.season(id, SEED, e.firstYear());
            assertFalse(first.generated(), id);
            assertFalse(first.clubs().isEmpty(), id + " first season has clubs");
            Season made = ForeignLeagues.season(id, SEED, last + 1);
            assertTrue(made.generated(), id);
            assertTrue(made.clubs().size() >= 2, id + " generated season has clubs");
            int n = made.clubs().size();
            assertEquals(n * (n - 1), made.results().size(), id + " double round robin");
            assertNotNull(made.champion(), id);
        }
    }

    @Test
    void aTableOnlyYearIsReal() {
        // Uruguay 1982: a printed table, no dated match in the research (re-pin: research runs Uruguay to 1982)
        String uru = "uruguayan-primera-division";
        assertEquals(1982, ForeignLeagues.lastRealYear(uru));
        Season s = ForeignLeagues.season(uru, SEED, 1982);
        assertFalse(s.generated());
        assertTrue(s.results().isEmpty());
        assertFalse(s.finalRows().isEmpty());
        assertEquals(s.finalRows().get(0).club(), s.champion());
    }

    @Test
    void argentinaIsUnchanged() {
        assertEquals(1966, ForeignLeagues.lastRealYear(ForeignLeagues.ARGENTINA));
        assertEquals(1893, ForeignLeagues.entry(ForeignLeagues.ARGENTINA).firstYear());
    }
}
