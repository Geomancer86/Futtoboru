package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.Kind;

/**
 * CONT-05 (CONTINENTAL_CUPS 3.1): one test per continental entry edge ({@code CHAMPION}, {@code HOLDER},
 * {@code CUP_WINNER} with the runner-up fallback, {@code RUNNER_UP}, {@code WINNER_OF}, {@code WITHDRAWAL}), the
 * one-UEFA-cup collision order and the season mapping of {@link ContinentalEntry}.
 */
class ContinentalEntryTests {

    /** History by hand: tables and finals keyed {@code competition@season}; calendar-year competitions listed. */
    static final class Fake implements ContinentalEntry.History {
        final Map<String, List<String>> tables = new HashMap<>();
        final Map<String, List<String>> finals = new HashMap<>();
        final Map<String, Kind> kinds = new HashMap<>();

        @Override
        public List<String> table(String competition, String seasonKey) {
            return tables.getOrDefault(competition + "@" + seasonKey, List.of());
        }

        @Override
        public List<String> finalists(String competition, String seasonKey) {
            return finals.getOrDefault(competition + "@" + seasonKey, List.of());
        }

        @Override
        public Kind kind(String competition) {
            return kinds.getOrDefault(competition, Kind.SPLIT);
        }
    }

    private static final String COMPS = "{\"id\": \"%s\", \"name\": \"x\", \"organiser\": \"uefa\","
            + " \"scope\": {\"continents\": [\"europe\"]}, \"kind\": \"playable\", \"from\": \"%s\","
            + " \"seasonKey\": \"%s\", \"editions\": []}";

    private static final ContinentalCompetitions CONTINENTAL = ContinentalCompetitions.parse(List.of(
            String.format(COMPS, "test-ec", "1955-56", "split"), String.format(COMPS, "test-cwc", "1960-61", "split"),
            String.format(COMPS, "test-lib", "1960", "calendar"),
            String.format(COMPS, "test-ic", "1960", "calendar")));

    private static Qualification.Rule rule(String to, String edges, String extra) {
        return Qualification.parse(new JsonReader().parse("{\"to\": \"" + to + "\", \"from\": \"1955-56\","
                + " \"closed\": true, \"edges\": [" + edges + "], \"fallback\": \"NONE\"" + extra + "}"));
    }

    private static List<String> entry(Qualification.Rule r, String edition, Fake h) {
        return ContinentalEntry.clubs(ContinentalEntry.resolve(List.of(r), edition, CONTINENTAL, h, null).get(r.to()));
    }

    @Test
    void championIsPlaceOneOfTheFeedingSeason() {
        Fake h = new Fake();
        h.tables.put("eng@1964-65", List.of("man-utd", "leeds"));
        h.tables.put("eng@1965-66", List.of("liverpool", "leeds"));
        h.kinds.put("swe", Kind.CALENDAR);
        h.tables.put("swe@1964", List.of("djurgarden", "malmo"));
        Qualification.Rule r = rule("test-ec", "{\"source\": \"CHAMPION\", \"competition\": \"eng\"},"
                + " {\"source\": \"champion\", \"competition\": \"swe\"}", "");
        assertEquals(List.of("man-utd", "djurgarden"), entry(r, "1965-66", h),
                "England 1964-65 and Sweden 1964 feed UEFA 1965-66; the lower-case design word parses too");
    }

    @Test
    void holderIsTheTargetsPreviousWinnerAndTheChampionSlotIsNotDoubled() {
        Fake h = new Fake();
        h.finals.put("test-ec@1964-65", List.of("inter", "benfica"));
        h.tables.put("ita@1964-65", List.of("inter", "milan"));
        Qualification.Rule r = rule("test-ec", "{\"source\": \"HOLDER\"},"
                + " {\"source\": \"CHAMPION\", \"competition\": \"ita\", \"fallback\": \"NONE\"}", "");
        Map<String, List<ContinentalEntry.Entry>> out = ContinentalEntry.resolve(List.of(r), "1965-66", CONTINENTAL, h,
                null);
        assertEquals(List.of("inter"), ContinentalEntry.clubs(out.get("test-ec")), "Milan do not take Italy's slot");
        assertEquals(Qualification.HOLDER, out.get("test-ec").get(0).edge().source());
    }

    @Test
    void cupWinnerFallsBackToTheRunnerUpWhenTheWinnerIsAlreadyIn() {
        Fake h = new Fake();
        h.finals.put("test-cwc@1964-65", List.of("west-ham", "munich"));
        h.finals.put("fa@1964-65", List.of("west-ham", "preston"));
        h.finals.put("sco@1964-65", List.of("celtic", "dunfermline"));
        Qualification.Rule r = rule("test-cwc", "{\"source\": \"HOLDER\"},"
                + " {\"source\": \"CUP_WINNER\", \"competition\": \"fa\", \"fallback\": \"RUNNER_UP\"},"
                + " {\"source\": \"CUP_WINNER\", \"competition\": \"sco\", \"fallback\": \"RUNNER_UP\"}", "");
        assertEquals(List.of("west-ham", "preston", "celtic"), entry(r, "1965-66", h));
    }

    @Test
    void runnerUpIsPlaceTwoAndWalksDownWhenTaken() {
        Fake h = new Fake();
        h.kinds.put("arg", Kind.CALENDAR);
        h.tables.put("arg@1965", List.of("boca", "river", "racing"));
        Qualification.Rule r = rule("test-lib", "{\"source\": \"CHAMPION\", \"competition\": \"arg\"},"
                + " {\"source\": \"RUNNER_UP\", \"competition\": \"arg\", \"fallback\": \"NEXT_PLACE\"}", "");
        assertEquals(List.of("boca", "river"), entry(r, "1966", h), "Argentina 1965 feeds the Libertadores 1966");
        Qualification.Rule holderToo = rule("test-lib", "{\"source\": \"HOLDER\"},"
                + " {\"source\": \"RUNNER_UP\", \"competition\": \"arg\", \"fallback\": \"NEXT_PLACE\"}", "");
        h.finals.put("test-lib@1965", List.of("river", "penarol"));
        assertEquals(List.of("river", "racing"), entry(holderToo, "1966", h), "a taken place passes down the table");
    }

    @Test
    void winnerOfReadsTheFeedingEditionOfAnotherCompetition() {
        Fake h = new Fake();
        h.finals.put("test-ec@1965-66", List.of("real-madrid", "partizan"));
        h.finals.put("test-ec@1966-67", List.of("celtic", "inter"));
        h.finals.put("test-lib@1966", List.of("penarol", "river"));
        Qualification.Rule r = rule("test-ic", "{\"source\": \"WINNER_OF\", \"competition\": \"test-ec\"},"
                + " {\"source\": \"winner-of\", \"competition\": \"test-lib\"}", "");
        assertEquals(List.of("real-madrid", "penarol"), entry(r, "1966", h),
                "EC 1965-66 and Libertadores 1966 feed the Intercontinental 1966");
    }

    @Test
    void withdrawalEmptiesTheSlotWithoutAFallback() {
        Fake h = new Fake();
        h.tables.put("eng@1954-55", List.of("chelsea", "wolves"));
        h.tables.put("sco@1954-55", List.of("aberdeen", "celtic"));
        h.kinds.put("bra", Kind.CALENDAR);
        h.tables.put("bra@1954", List.of("santos", "palmeiras"));
        Qualification.Rule r = rule("test-ec", "{\"source\": \"CHAMPION\", \"competition\": \"eng\","
                + " \"fallback\": \"NEXT_PLACE\"}, {\"source\": \"CHAMPION\", \"competition\": \"sco\"},"
                + " {\"source\": \"CHAMPION\", \"competition\": \"bra\"},"
                + " {\"source\": \"WITHDRAWAL\", \"clubs\": [\"chelsea\"], \"date\": \"1955-07-01\"},"
                + " {\"source\": \"WITHDRAWAL\", \"competition\": \"bra\"}", "");
        assertEquals(List.of("aberdeen"), entry(r, "1955-56", h),
                "Chelsea's slot is not passed to Wolves; a withdrawn source (Brazil) feeds nobody");
    }

    @Test
    void oneUefaCupOnlyTheChampionWhoWonTheCupLeavesItsSlotToTheBeatenFinalist() {
        Fake h = new Fake();
        h.tables.put("eng@1964-65", List.of("man-utd", "leeds"));
        h.finals.put("fa@1964-65", List.of("man-utd", "leeds"));
        Qualification.Rule ec = rule("test-ec", "{\"source\": \"CHAMPION\", \"competition\": \"eng\"}", "");
        Qualification.Rule cwc = rule("test-cwc",
                "{\"source\": \"CUP_WINNER\", \"competition\": \"fa\", \"fallback\": \"RUNNER_UP\"}",
                ", \"excludeIfIn\": [\"test-ec\"]");
        // given in the wrong order on purpose: the European Cup is still resolved first
        Map<String, List<ContinentalEntry.Entry>> out = ContinentalEntry.resolve(List.of(cwc, ec), "1965-66",
                CONTINENTAL, h, null);
        assertEquals(List.of("man-utd"), ContinentalEntry.clubs(out.get("test-ec")));
        assertEquals(List.of("leeds"), ContinentalEntry.clubs(out.get("test-cwc")));
        assertEquals(List.of("test-ec", "test-cwc"), List.copyOf(out.keySet()));
    }

    @Test
    void anIneligibleClubIsLeftOutAndTheUefaOrderIsTheDesigns() {
        Fake h = new Fake();
        h.tables.put("eng@1964-65", List.of("man-utd", "leeds"));
        Qualification.Rule r = rule("test-ec",
                "{\"source\": \"CHAMPION\", \"competition\": \"eng\", \"fallback\": \"NEXT_PLACE\"}", "");
        List<String> out = ContinentalEntry.clubs(ContinentalEntry
                .resolve(List.of(r), "1965-66", CONTINENTAL, h, c -> !c.equals("man-utd")).get("test-ec"));
        assertEquals(List.of("leeds"), out);
        assertEquals(List.of("european-cup", "cup-winners-cup", "fairs-cup"), ContinentalEntry.UEFA);
        assertTrue(ContinentalEntry.clubs(null).isEmpty());
    }
}
