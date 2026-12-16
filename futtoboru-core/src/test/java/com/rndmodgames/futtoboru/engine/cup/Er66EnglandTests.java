package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER66-03: the League Cup's Fairs Cup place (a {@code CUP_WINNER} edge with a {@code league}; a winner outside it passes
 * the place on, Q-ER66-1), the League Cup final's format by date, the re-election swaps as dated events, and the
 * {@code league.reelection} word (ER66-02).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Er66EnglandTests {

    private static final String COMPS = "{\"id\": \"%s\", \"name\": \"x\", \"organiser\": \"uefa\","
            + " \"scope\": {\"continents\": [\"europe\"]}, \"kind\": \"playable\", \"from\": \"%s\","
            + " \"seasonKey\": \"split\", \"editions\": []}";

    private static final ContinentalCompetitions CONTINENTAL = ContinentalCompetitions.parse(List.of(
            String.format(COMPS, "test-ec", "1955-56"), String.format(COMPS, "test-fairs", "1955-56")));

    private static final Qualification.Rule FAIRS = Qualification.parse(new JsonReader().parse("{\"to\": \"test-fairs\","
            + " \"from\": \"1967-68\", \"closed\": true, \"fallback\": \"NONE\", \"excludeIfIn\": [\"test-ec\"],"
            + " \"edges\": [{\"source\": \"CUP_WINNER\", \"competition\": \"lc\", \"league\": \"div1\"}]}"));

    private static final Qualification.Rule EC = Qualification.parse(new JsonReader().parse("{\"to\": \"test-ec\","
            + " \"from\": \"1955-56\", \"closed\": true, \"fallback\": \"NONE\","
            + " \"edges\": [{\"source\": \"CHAMPION\", \"competition\": \"div1\"}]}"));

    private static ContinentalEntryTests.Fake world(String cupWinner) {
        ContinentalEntryTests.Fake h = new ContinentalEntryTests.Fake();
        h.tables.put("div1@1966-67", List.of("man-utd", "nottm-forest", "tottenham", "leeds"));
        h.finals.put("lc@1966-67", List.of(cupWinner, "west-brom"));
        return h;
    }

    private static List<ContinentalEntry.Entry> fairs(ContinentalEntryTests.Fake h) {
        return ContinentalEntry.resolve(List.of(FAIRS, EC), "1967-68", CONTINENTAL, h, null).get("test-fairs");
    }

    @Test
    void aDivisionOneWinnerTakesTheFairsPlaceHimself() {
        List<ContinentalEntry.Entry> out = fairs(world("tottenham"));
        assertEquals(List.of("tottenham"), ContinentalEntry.clubs(out));
        assertNull(out.get(0).edge().fallback(), "not passed on: the winner's own place");
    }

    @Test
    void aLowerDivisionWinnerPassesThePlaceToTheBestFreeDivisionOneClub() {
        List<ContinentalEntry.Entry> out = fairs(world("qpr"));
        // Manchester United are in the European Cup (champions), so the next free club is Nottingham Forest
        assertEquals(List.of("nottm-forest"), ContinentalEntry.clubs(out));
        assertEquals(Qualification.PASSED_ON, out.get(0).edge().fallback(), "the why line says it was passed on");
    }

    @Test
    void aWinnerAlreadyInTheEuropeanCupAlsoPassesItOn() {
        List<ContinentalEntry.Entry> out = fairs(world("man-utd"));
        assertEquals(List.of("nottm-forest"), ContinentalEntry.clubs(out));
        assertEquals(Qualification.PASSED_ON, out.get(0).edge().fallback());
    }

    @Test
    void noCupWinnerNoPlace() {
        ContinentalEntryTests.Fake h = new ContinentalEntryTests.Fake();
        h.tables.put("div1@1966-67", List.of("man-utd", "leeds"));
        assertTrue(fairs(h).isEmpty());
    }

    @Test
    void theShippedFairsRuleHasTheLeagueCupPlaceFrom1967Only() {
        Qualification.Rule from1967 = Qualification.at("fairs-cup", 1967);
        Qualification.Edge e = from1967.edges(Qualification.CUP_WINNER).get(0);
        assertEquals("football-league-cup", e.competition());
        assertEquals("football-league", e.league());
        assertTrue(Qualification.at("fairs-cup", 1966).edges(Qualification.CUP_WINNER).isEmpty(),
                "the 1966-67 Fairs Cup has no League Cup place");
    }

    @Test
    void theLeagueCupFinalIsTwoLegsUntil1966AndOneMatchFrom1967() {
        assertEquals(2, TieRules.at(LocalDate.of(1966, 3, 23), "football-league-cup", "F").legs());
        assertEquals(1, TieRules.at(LocalDate.of(1967, 3, 4), "football-league-cup", "F").legs());
    }

    @Test
    void theEnglandEventsResolveOnTheirDays() {
        EraProfile era = EraProfile.loadDefault();
        Map<String, LocalDate> days = Map.of("league-1966-cup-single-final", LocalDate.of(1967, 3, 4),
                "league-1966-cup-fairs-place", LocalDate.of(1966, 8, 20), "league-1970-reelection-cambridge",
                LocalDate.of(1970, 6, 1), "league-1972-reelection-hereford", LocalDate.of(1972, 6, 1));
        for (Map.Entry<String, LocalDate> d : days.entrySet()) {
            EraProfile.Event ev = era.events().stream().filter(x -> x.id().equals(d.getKey())).findFirst().orElse(null);
            assertNotNull(ev, d.getKey());
            assertEquals(d.getValue(), ev.effective(), d.getKey());
            assertTrue(era.announcedBetween(d.getValue().minusDays(1), d.getValue()).stream()
                    .anyMatch(x -> x.id().equals(d.getKey())), d.getKey() + " is announced on its day");
            assertFalse(era.announcedBetween(d.getValue(), d.getValue().plusDays(30)).stream()
                    .anyMatch(x -> x.id().equals(d.getKey())), d.getKey() + " only once");
        }
    }

    @Test
    void reelectionIsAVoteBeforeAndAfter() {
        EraProfile era = EraProfile.loadDefault();
        assertEquals(PostwarRules.Reelection.VOTE, PostwarRules.reelection(era.at(LocalDate.of(1965, 9, 1))));
        assertEquals(PostwarRules.Reelection.VOTE, PostwarRules.reelection(era.at(LocalDate.of(1972, 9, 1))));
        assertEquals(PostwarRules.Reelection.VOTE, PostwarRules.reelection(null));
    }
}
