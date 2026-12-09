package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-18 (REGENS.md section 12, P5 youth): a boy of the youth list can be the subject of hype. The paper of his country
 * raises the claim first (stored), and the paper's line is printed from that stored claim only; the claim keeps its
 * subject id when he comes to the pools at 17; hype Off says nothing; a country with no club the game simulates hears
 * nothing; the cost stays one pass over the boys.
 */
class BoyHypeTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1889, 9, 2);
    private static final long FIRST_BOY = 700L;

    private static Boy boy(long id, String country) {
        Boy b = new Boy();
        b.setPlayer(HypeTests.youngMan(id, 1873, 0.80));
        b.setAge(16);
        b.setYearNoted(1889);
        b.setHomeCountry(country);
        b.setHomeArea("lancashire");
        return b;
    }

    private static SaveGame worldWithBoys(int boys, String country) {
        SaveGame g = HypeTests.world(false);
        for (int i = 0; i < boys; i++) {
            g.getBoys().add(boy(FIRST_BOY + i, country));
        }
        return g;
    }

    private static boolean isBoy(SaveGame g, HypeClaim c) {
        return g.getBoys().stream().anyMatch(b -> b.getId().equals(c.getSubject()));
    }

    /** runs Mondays until a claim about a boy is stored; returns it (null after {@code weeks}) */
    private static HypeClaim untilBoyClaim(SaveGame g, int weeks, long seed) {
        RandomSource root = RandomSource.seeded(seed);
        for (int w = 0; w < weeks; w++) {
            Hype.weekly(g, MONDAY.plusWeeks(w).atStartOfDay(), root);
            for (HypeClaim c : g.getHypeClaims()) {
                if (isBoy(g, c)) {
                    return c;
                }
            }
        }
        return null;
    }

    @Test
    void aHypedBoyHasAStoredClaimAndExactlyOnePaperLineFromIt() {
        SaveGame g = worldWithBoys(6, null);
        HypeClaim c = untilBoyClaim(g, 60, 5L);
        assertNotNull(c, "the paper hears of a boy at school");
        assertEquals(HypeClaim.BY_PRESS, c.getByKind(), "a boy is spoken of by the paper");
        assertEquals(HypeClaim.NEXT, c.getKind());
        assertTrue(g.getHypeClaims().contains(c), "stored first");

        List<HypeLines.Line> lines = HypeLines.paperLines(g, c.getDate().minusDays(7), c.getDate(), HypeLinesTests.TEXT,
                x -> "The Sheffield Telegraph", true);
        List<HypeLines.Line> about = lines.stream().filter(l -> l.claim() == c).toList();
        assertEquals(1, about.size(), "exactly one line for the claim");
        String t = about.get(0).text();
        assertTrue(t.contains("Sheffield Telegraph") && t.contains("Lancashire") && t.contains(c.getComparedLabel()), t);
        assertTrue(t.contains("stars"), "a word with its stars: " + t);
        assertFalse(t.contains("{") || t.contains("?hype_"), "no raw placeholder or key: " + t);
        assertFalse(t.replaceAll("Man[0-9]+", "").replaceAll("\\d+(\\.\\d)?( to \\d+(\\.\\d)?)? stars", "").matches(".*\\d.*"), "no number: " + t);
        assertTrue(lines.size() <= HypeLines.PAPER_LINES, "the paper's own budget holds");
    }

    @Test
    void noStoredClaimNoLine() {
        SaveGame g = worldWithBoys(6, null);
        assertNotNull(untilBoyClaim(g, 60, 5L));
        g.getHypeClaims().clear();
        assertTrue(HypeLines.paperLines(g, MONDAY.minusYears(1), MONDAY.plusYears(2), HypeLinesTests.TEXT,
                x -> "The Sheffield Telegraph", true).isEmpty(), "boys alone print nothing");
    }

    @Test
    void theClaimSurvivesTheBoyComingToThePoolsAtSeventeen() {
        SaveGame g = worldWithBoys(6, null);
        HypeClaim c = untilBoyClaim(g, 60, 5L);
        assertNotNull(c);
        Long id = c.getSubject();
        Boy b = g.getBoys().stream().filter(x -> id.equals(x.getId())).findFirst().orElseThrow();
        PoolRegion region = new PoolRegion("r", 1L, "r", "england", "england-other", List.of(), List.of(), 300, 1,
                List.of(), List.of(), List.of(), new TreeMap<>(),
                new PoolRegion.Upbringing("x", new TreeMap<>(), 0.0), List.of());
        g.getBoys().remove(b);
        g.getCandidates().add(CandidatePools.fromBoy(b, region, 1889, LocalDateTime.of(1889, 9, 1, 0, 0), null));
        HypeTests.mondays(g, 1, 99L); // the next Monday re-reads the claim: the man is a candidate now, not gone
        assertTrue(c.live(), "the claim lives on with the same subject id");
        assertEquals(id, c.getSubject());
        assertNull(c.getFadedOn());
    }

    @Test
    void hypeOffSaysNothingAboutBoys() {
        SaveGame g = worldWithBoys(6, null);
        WorldOptions.recordHype(g, false);
        assertNull(untilBoyClaim(g, 60, 5L));
        assertTrue(g.getHypeClaims().isEmpty());
    }

    @Test
    void aCountryWithNoSimulatedClubHearsNothingOfItsBoys() {
        SaveGame g = worldWithBoys(6, "elsewhere"); // the clubs are of no country: "elsewhere" has none that talk
        assertNull(untilBoyClaim(g, 60, 5L));
    }

    @Test
    void theSameSeedGivesTheSameBoyClaims() {
        SaveGame a = worldWithBoys(6, null);
        SaveGame b = worldWithBoys(6, null);
        HypeTests.mondays(a, 30, 3L);
        HypeTests.mondays(b, 30, 3L);
        assertEquals(a.getHypeClaims(), b.getHypeClaims());
    }

    @Test
    void fourMondaysOfFourHundredClubsAndFiveHundredBoysTakeSeconds() {
        SaveGame g = HypeTests.world(false);
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 400; i++) {
            clubs.add(HypeTests.club(i, 1000 + i, 12));
        }
        g.setAllClubs(clubs);
        for (int i = 0; i < 500; i++) {
            g.getBoys().add(boy(FIRST_BOY + i, null));
        }
        assertTimeoutPreemptively(Duration.ofSeconds(4), () -> HypeTests.mondays(g, 4, 1965L),
                "four Mondays, 400 clubs, 500 boys");
        assertFalse(g.getHypeClaims().isEmpty());
    }
}
