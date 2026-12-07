package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.Kind;

/**
 * CONT-06 (CONTINENTAL_CUPS 3.1): the Fairs Cup's {@code INVITATION} with a city list (one club per city, the
 * best-placed free club takes the city, a club in the European Cup or Cup Winners' Cup is passed over) and the Mitropa
 * Cup's {@code REGIONAL} national slots.
 */
class ContinentalEntryFairsMitropaTests {

    /** History by hand, with towns and top flights by country. */
    static final class Fake extends ContinentalEntryTests.Fake {
        final Map<String, String> towns = new HashMap<>();
        final Map<String, List<String>> topFlights = new HashMap<>();

        @Override
        public String town(String club) {
            return towns.get(club);
        }

        @Override
        public List<String> topFlight(String country, String seasonKey) {
            return topFlights.getOrDefault(country + "@" + seasonKey, List.of());
        }
    }

    private static final String COMPS = "{\"id\": \"%s\", \"name\": \"x\", \"organiser\": \"uefa\","
            + " \"scope\": {\"continents\": [\"europe\"]}, \"kind\": \"playable\", \"from\": \"%s\","
            + " \"seasonKey\": \"%s\", \"editions\": []}";

    private static final ContinentalCompetitions CONTINENTAL = ContinentalCompetitions.parse(List.of(
            String.format(COMPS, "test-ec", "1955-56", "split"), String.format(COMPS, "test-cwc", "1960-61", "split"),
            String.format(COMPS, "test-fairs", "1955-56", "split"),
            String.format(COMPS, "test-mitropa", "1927", "calendar")));

    private static final String CITIES = "\"cities\": [{\"id\": \"london\", \"clubs\": [\"chelsea\", \"spurs\","
            + " \"arsenal\"]}, {\"id\": \"leeds\", \"clubs\": [\"leeds\"]}, {\"id\": \"liverpool\", \"clubs\":"
            + " [\"liverpool\", \"everton\"]}, {\"id\": \"manchester\", \"clubs\": [\"man-utd\"]}]";

    private static Qualification.Rule rule(String to, String from, String edges, String extra) {
        return Qualification.parse(new JsonReader().parse("{\"to\": \"" + to + "\", \"from\": \"" + from + "\","
                + " \"closed\": true, \"edges\": [" + edges + "], \"fallback\": \"NONE\"" + extra + "}"));
    }

    private static Fake england() {
        Fake h = new Fake();
        h.tables.put("eng@1964-65",
                List.of("man-utd", "leeds", "chelsea", "everton", "forest", "spurs", "liverpool", "arsenal"));
        return h;
    }

    private static List<String> fairs(Fake h, String extraEdge) {
        Qualification.Rule r = rule("test-fairs", "1955-56",
                "{\"source\": \"INVITATION\", \"competition\": \"eng\", " + CITIES + "}" + extraEdge, "");
        return ContinentalEntry.clubs(ContinentalEntry.resolve(List.of(r), "1965-66", CONTINENTAL, h, null)
                .get("test-fairs"));
    }

    @Test
    void oneClubPerCityTheBestPlacedTakesIt() {
        assertEquals(List.of("man-utd", "leeds", "chelsea", "everton"), fairs(england(), ""),
                "a club outside the city list (Forest) is never invited; each listed city once, best place first");
    }

    @Test
    void aCitysSecondClubIsSkipped() {
        List<String> out = fairs(england(), "");
        assertTrue(!out.contains("spurs") && !out.contains("arsenal"), "London is Chelsea's: " + out);
        assertTrue(!out.contains("liverpool"), "Liverpool is Everton's: " + out);
    }

    @Test
    void aClubsTownFromTheWorldCountsAsItsCity() {
        Fake h = england();
        h.towns.put("forest", "leeds"); // a town that is a listed city, from the club's own data
        h.tables.put("eng@1964-65", List.of("forest", "leeds", "chelsea"));
        assertEquals(List.of("forest", "chelsea"), fairs(h, ""), "Forest takes the Leeds city before Leeds United");
    }

    @Test
    void theCountCapsTheInvitations() {
        Qualification.Rule r = rule("test-fairs", "1955-56",
                "{\"source\": \"INVITATION\", \"competition\": \"eng\", \"count\": 2, " + CITIES + "}", "");
        assertEquals(List.of("man-utd", "leeds"), ContinentalEntry.clubs(
                ContinentalEntry.resolve(List.of(r), "1965-66", CONTINENTAL, england(), null).get("test-fairs")));
    }

    @Test
    void europeanCupAndCupWinnersCupEntrantsAreExcludedAndTheirCityFallsToTheNextClub() {
        Fake h = england();
        h.finals.put("fa@1964-65", List.of("liverpool", "leeds"));
        Qualification.Rule ec = rule("test-ec", "1955-56", "{\"source\": \"CHAMPION\", \"competition\": \"eng\"}", "");
        Qualification.Rule cwc = rule("test-cwc", "1955-56",
                "{\"source\": \"CUP_WINNER\", \"competition\": \"fa\", \"fallback\": \"RUNNER_UP\"}",
                ", \"excludeIfIn\": [\"test-ec\"]");
        Qualification.Rule fairs = rule("test-fairs", "1955-56",
                "{\"source\": \"INVITATION\", \"competition\": \"eng\", " + CITIES + "}",
                ", \"excludeIfIn\": [\"test-ec\", \"test-cwc\"]");
        // given Fairs first on purpose: it is still resolved last (EC > CWC > Fairs)
        Map<String, List<ContinentalEntry.Entry>> out = ContinentalEntry.resolve(List.of(fairs, cwc, ec), "1965-66",
                CONTINENTAL, h, null);
        assertEquals(List.of("test-ec", "test-cwc", "test-fairs"), List.copyOf(out.keySet()));
        assertEquals(List.of("man-utd"), ContinentalEntry.clubs(out.get("test-ec")));
        assertEquals(List.of("liverpool"), ContinentalEntry.clubs(out.get("test-cwc")));
        assertEquals(List.of("leeds", "chelsea", "everton"), ContinentalEntry.clubs(out.get("test-fairs")),
                "Manchester has no other listed club; Everton take Liverpool's city from the Cup Winners' Cup entrant");
    }

    @Test
    void anInvitationWithoutCitiesIsStillTheNamedClubs() {
        Qualification.Rule r = rule("test-fairs", "1955-56",
                "{\"source\": \"INVITATION\", \"clubs\": [\"barcelona\", \"zaragoza\"]}", "");
        assertEquals(List.of("barcelona", "zaragoza"), ContinentalEntry.clubs(
                ContinentalEntry.resolve(List.of(r), "1965-66", CONTINENTAL, england(), null).get("test-fairs")));
    }

    @Test
    void regionalSlotsAreTheTopClubsOfEachMembersTopFlight() {
        Fake h = new Fake();
        // each country read in its season that feeds the 1955 edition (ContinentalSeasonKeys, CONT-04)
        String split = ContinentalSeasonKeys.feedingSeason("1955", Kind.SPLIT);
        h.topFlights.put("austria@" + split, List.of("vienna", "rapid", "austria-wien"));
        h.topFlights.put("hungary@" + split, List.of("honved", "mtk", "vasas"));
        h.kinds.put("italy", Kind.CALENDAR);
        h.topFlights.put("italy@" + ContinentalSeasonKeys.feedingSeason("1955", Kind.CALENDAR), List.of("milan"));
        Qualification.Rule r = rule("test-mitropa", "1955", "{\"source\": \"REGIONAL\", \"country\": \"austria\","
                + " \"count\": 2}, {\"source\": \"regional\", \"country\": \"hungary\", \"count\": 2},"
                + " {\"source\": \"REGIONAL\", \"country\": \"italy\"},"
                + " {\"source\": \"REGIONAL\", \"country\": \"england\", \"count\": 2}", "");
        Map<String, List<ContinentalEntry.Entry>> out = ContinentalEntry.resolve(List.of(r), "1955", CONTINENTAL, h,
                null);
        assertEquals(List.of("vienna", "rapid", "honved", "mtk", "milan"), ContinentalEntry.clubs(out.get("test-mitropa")),
                "two slots each, one by default; a country with no table (no member) gives nobody");
        assertTrue(out.get("test-mitropa").stream().allMatch(e -> Qualification.REGIONAL.equals(e.edge().source())));
    }

    @Test
    void aRegionalSlotPassesOverAClubAlreadyInAndCanReadALeagueOfTheGame() {
        Fake h = new Fake();
        h.tables.put("ita@1964-65", List.of("inter", "milan", "torino"));
        Qualification.Rule ec = rule("test-ec", "1955-56", "{\"source\": \"CHAMPION\", \"competition\": \"ita\"}", "");
        Qualification.Rule m = rule("test-mitropa", "1955", "{\"source\": \"REGIONAL\", \"country\": \"italy\","
                + " \"competition\": \"ita\", \"count\": 2}", ", \"excludeIfIn\": [\"test-ec\"]");
        Map<String, List<ContinentalEntry.Entry>> out = ContinentalEntry.resolve(List.of(m, ec), "1965-66",
                CONTINENTAL, h, null);
        assertEquals(List.of("milan", "torino"), ContinentalEntry.clubs(out.get("test-mitropa")));
    }
}
