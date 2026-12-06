package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Row;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;

/**
 * W65-09 (D73): a generated league with {@code relegation.mode swap} sends its bottom clubs down and takes seeded picks
 * from its named pool; the same seed gives the same clubs; no relegation key keeps closed membership.
 */
class ForeignLeagueRelegationTests {

    private static final long SEED = 1965L;
    private static final String SWAP = "swap-league";
    private static final String TWO = "two-down-league";
    private static final String CLOSED = "closed-league";
    private static final String UNKNOWN = "unknown-mode-league";
    private static final Set<String> POOL = Set.of("pool-a", "pool-b", "pool-c", "pool-d");

    @BeforeEach
    void testManifest() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/relegation.json"));
    }

    @AfterEach
    void gameManifest() {
        ForeignLeagues.useManifest(null);
    }

    @Test
    void manifestReadsSwapAndPool() {
        ForeignLeagueManifest.Relegation rel = ForeignLeagues.entry(SWAP).relegation();
        assertTrue(rel.swaps());
        assertEquals(1, rel.count());
        assertEquals(List.of("pool-a", "pool-b", "pool-c"), rel.pool().stream().map(ForeignLeagueManifest.PoolClub::id).toList());
        assertEquals("Pool Beta", ForeignLeagues.clubName(SWAP, "pool-b", 1966), "a pool club's own name");
        assertEquals(ForeignLeagueManifest.Relegation.CLOSED_MEMBERSHIP, ForeignLeagues.entry(CLOSED).relegation());
        assertFalse(ForeignLeagues.entry(UNKNOWN).relegation().swaps(), "an unknown mode reads as closed");
    }

    @Test
    void swapSendsTheBottomClubDownAndPullsOneFromThePool() {
        Season real = ForeignLeagues.season(SWAP, SEED, 1964);
        assertFalse(real.generated());
        Season next = ForeignLeagues.season(SWAP, SEED, 1965);
        assertTrue(next.generated());
        assertMoved(real, next, 1);
        // every later season moves its own bottom club
        Season before = next;
        for (int y = 1966; y <= 1975; y++) {
            Season s = ForeignLeagues.season(SWAP, SEED, y);
            assertMoved(before, s, 1);
            before = s;
        }
    }

    @Test
    void twoDownTwoUp() {
        Season real = ForeignLeagues.season(TWO, SEED, 1964);
        Season next = ForeignLeagues.season(TWO, SEED, 1965);
        assertMoved(real, next, 2);
        assertEquals(4, next.clubs().size());
    }

    @Test
    void relegatedClubsCanComeBackLater() {
        Set<String> seen = new HashSet<>();
        for (int y = 1965; y <= 1990; y++) {
            seen.addAll(ForeignLeagues.season(SWAP, SEED, y).clubs());
        }
        Set<String> back = new HashSet<>();
        for (int y = 1966; y <= 1990; y++) {
            List<String> before = ForeignLeagues.season(SWAP, SEED, y - 1).clubs();
            for (String c : ForeignLeagues.season(SWAP, SEED, y).clubs()) {
                if (!before.contains(c) && c.startsWith("cal-")) {
                    back.add(c);
                }
            }
        }
        assertTrue(seen.containsAll(Set.of("pool-a", "pool-b", "pool-c")), "every pool club gets its turn: " + seen);
        assertFalse(back.isEmpty(), "a club sent down comes back up from the outside");
    }

    @Test
    void sameSeedSameClubsOtherSeedOtherClubs() {
        List<List<String>> first = members(SEED);
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/relegation.json")); // drop the cache
        assertEquals(first, members(SEED));
        assertNotEquals(first, membersOverSeeds());
    }

    @Test
    void absentModeKeepsClosedMembership() {
        List<String> real = ForeignLeagues.season(CLOSED, SEED, 1964).clubs();
        for (int y = 1965; y <= 1975; y++) {
            assertEquals(Set.copyOf(real), Set.copyOf(ForeignLeagues.season(CLOSED, SEED, y).clubs()), "closed in " + y);
            assertEquals(Set.copyOf(real), Set.copyOf(ForeignLeagues.season(UNKNOWN, SEED, y).clubs()));
        }
    }

    @Test
    void swapDoesNotTouchTheRealSeason() {
        assertEquals(ForeignLeagues.season(CLOSED, SEED, 1964).finalRows(), ForeignLeagues.season(SWAP, SEED, 1964).finalRows());
        assertEquals("world:swap:swap-league:1964", ForeignLeagues.swapForkName(SWAP, 1964));
    }

    private static void assertMoved(Season before, Season after, int n) {
        List<Row> rows = before.finalRows();
        List<String> down = new ArrayList<>();
        for (int i = rows.size() - n; i < rows.size(); i++) {
            down.add(rows.get(i).club());
        }
        for (String c : down) {
            assertFalse(after.clubs().contains(c), c + " went down after " + before.year());
        }
        List<String> up = new ArrayList<>(after.clubs());
        up.removeAll(before.clubs());
        assertEquals(n, up.size(), "as many come up as go down after " + before.year());
        for (String c : up) {
            assertFalse(down.contains(c), "a club just sent down does not come straight back");
        }
        assertEquals(before.clubs().size(), after.clubs().size());
        if (before.year() == 1964) {
            assertTrue(POOL.containsAll(up), "the first swap pulls from the pool: " + up);
        }
        assertEquals(after.clubs().size(), after.finalRows().size(), "the newcomers play the season");
    }

    private static List<List<String>> members(long seed) {
        List<List<String>> out = new ArrayList<>();
        for (int y = 1965; y <= 1980; y++) {
            out.add(ForeignLeagues.season(SWAP, seed, y).clubs());
        }
        return out;
    }

    /** the members of some other seeds: at least one differs from {@link #SEED}'s over 16 seasons */
    private static List<List<String>> membersOverSeeds() {
        List<List<String>> mine = members(SEED);
        for (long s = 1; s <= 20; s++) {
            List<List<String>> other = members(s);
            if (!other.equals(mine)) {
                return other;
            }
        }
        return mine;
    }
}
