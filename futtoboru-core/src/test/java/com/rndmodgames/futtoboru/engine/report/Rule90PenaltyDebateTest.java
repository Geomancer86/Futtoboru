package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * RULE-90: the 1890 IFAB meeting put McCrum's penalty kick off for a year (core ifab-1890-mccrum-penalty-deferred,
 * {@code rules.penaltyKickProposed}). 1890-91 is played without the kick, and now and then a close match's report
 * carries the cry for it; never before the proposal, never once the kick is law, never in a lopsided match, and the
 * rest of the report reads as it did.
 */
class Rule90PenaltyDebateTest {

    private static final Pattern DEBATE = Pattern.compile("penalty kick|McCrum");

    private static final Function<String, String> EN = BundleFragments.builtIn("en_uk")::getProperty;

    @Test
    void theProposalIsOnTheTableOnlyIn1890To91() {
        assertFalse(EraRules.penaltyKickDebated(null), "1888-89 baseline");
        assertFalse(EraRules.penaltyKickDebated(LocalDate.of(1889, 11, 2)), "before the 1890 meeting");
        assertFalse(EraRules.penaltyKickDebated(LocalDate.of(1890, 8, 1)), "announced, the season not begun");
        assertTrue(EraRules.penaltyKickDebated(LocalDate.of(1890, 9, 6)), "1890-91 opening day");
        assertTrue(EraRules.penaltyKickDebated(LocalDate.of(1891, 2, 14)), "Notts County v Stoke, the famous handball");
        assertFalse(EraRules.penaltyKickDebated(LocalDate.of(1891, 10, 3)), "1891-92: the kick is law");
    }

    @Test
    void theEventIsInCoreWithItsEffect() {
        EraProfile.Event mccrum = EraRules.loadedProfile().events().stream()
                .filter(e -> e.id().equals("ifab-1890-mccrum-penalty-deferred")).findFirst().orElseThrow();
        assertEquals(LocalDate.of(1890, 6, 2), mccrum.announced());
        assertEquals("E", mccrum.activation(), "a dated fact, not a vote");
        assertTrue(EraRules.at(LocalDate.of(1890, 12, 1)).getBoolean(EraRules.PENALTY_KICK_PROPOSED));
        assertFalse(EN.apply("era.ifab-1890-mccrum-penalty-deferred.title") == null, "the inbox item has its title");
    }

    @Test
    void closeMatchesOf1890To91SometimesCryForTheKick() {
        int cried = 0;
        int n = 400;
        for (int i = 0; i < n; i++) {
            String with = report("m" + i, 2, 1, LocalDate.of(1890, 11, 1));
            String before = report("m" + i, 2, 1, LocalDate.of(1889, 11, 2));
            assertFalse(DEBATE.matcher(before).find(), "no cry before the proposal: " + before);
            if (!with.equals(before)) {
                cried++;
                assertTrue(DEBATE.matcher(with).find(), with);
                assertOneSentenceAdded(before, with);
            }
        }
        double share = cried / (double) n;
        assertTrue(share > 0.05 && share < 0.30, "share of close 1890-91 reports with the cry: " + share);
    }

    @Test
    void neverOnceTheKickIsLawNorInALopsidedMatch() {
        for (int i = 0; i < 300; i++) {
            assertFalse(DEBATE.matcher(report("m" + i, 2, 1, LocalDate.of(1891, 11, 7))).find(), "1891-92");
            assertFalse(DEBATE.matcher(report("m" + i, 4, 0, LocalDate.of(1890, 11, 1))).find(), "a 4-0 rout");
            assertFalse(DEBATE.matcher(report("m" + i, 0, 0, LocalDate.of(1890, 11, 1))).find(), "goalless");
        }
    }

    @Test
    void theWrongedSideIsTheOneAGoalDown() {
        int seen = 0;
        for (int i = 0; i < 400; i++) {
            String text = report("m" + i, 2, 1, LocalDate.of(1890, 11, 1));
            if (DEBATE.matcher(text).find()) {
                seen++;
                // Everton lost 2-1: they are {0}, the side that cried for the kick
                assertTrue(text.contains("A shot from Everton") || text.contains("Everton had a man tripped")
                        || text.contains("held the Everton centre forward"), text);
                assertFalse(text.contains("A shot from Preston") || text.contains("Preston North End had a man")
                        || text.contains("held the Preston"), text);
            }
        }
        assertTrue(seen > 0);
    }

    private static void assertOneSentenceAdded(String before, String with) {
        String added = added(before, with);
        assertEquals(before.length() + added.length(), with.length());
    }

    /** The chunk {@code with} has that {@code before} lacks (one contiguous insertion). */
    private static String added(String before, String with) {
        int i = 0;
        while (i < before.length() && before.charAt(i) == with.charAt(i)) {
            i++;
        }
        int tail = before.length() - i;
        assertEquals(before.substring(i), with.substring(with.length() - tail), "the rest reads as before");
        return with.substring(i, with.length() - tail);
    }

    private static String report(String key, int home, int away, LocalDate day) {
        List<MatchFacts.Goal> goals = new java.util.ArrayList<>();
        for (int g = 0; g < home; g++) {
            goals.add(new MatchFacts.Goal(10 + g * 20, true, "Ross"));
        }
        for (int g = 0; g < away; g++) {
            goals.add(new MatchFacts.Goal(15 + g * 20, false, "Chadwick"));
        }
        goals.sort((x, y) -> Integer.compare(x.minute(), y.minute()));
        MatchFacts facts = new MatchFacts(key, 1890L, "Preston North End", "Everton", home, away, goals, true,
                Match.LEAGUE_MATCH, null, 0, 0, false, false, "Deepdale", 6000, day, null, null);
        return MatchReport.write(facts, EN).getParagraph();
    }
}
