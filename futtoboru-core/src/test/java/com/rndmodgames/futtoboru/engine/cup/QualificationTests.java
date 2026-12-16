package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-13: the qualification graph ({@link Qualification}): a test graph seeds a fake European cup (the league champion
 * and the cup winner; the cup's runner-up when one club won both), the Cup Winners' Cup's double rule, table
 * fallbacks, the per-edge qualification day, and the shipped FA Cup records (the old exemption rule as edges).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class QualificationTests {

    @AfterEach
    void clear() {
        Qualification.testRules(null);
        CupStructure.testBlocks(null, null);
    }

    /** Outcomes by hand: one league table, one cup's finalists, entrants of other cups; days recorded. */
    static class Fake implements Qualification.Outcomes {
        final Map<String, List<Long>> tables = new HashMap<>();
        final Map<String, List<Long>> finals = new HashMap<>();
        final Map<String, Set<Long>> entered = new HashMap<>();
        final Map<Long, String> towns = new HashMap<>();
        final List<LocalDate> days = new ArrayList<>();

        @Override
        public Long holder(String competition, LocalDate by) {
            days.add(by);
            List<Long> f = finals.getOrDefault(competition, List.of());
            return f.isEmpty() ? null : f.get(0);
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            days.add(by);
            return finals.getOrDefault(competition, List.of());
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            days.add(by);
            return tables.getOrDefault(competition, List.of());
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return table(pyramid + "/" + level, by);
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return entered.getOrDefault(competition, Set.of());
        }

        @Override
        public Long club(String dataId) {
            return dataId.startsWith("club-") ? Long.parseLong(dataId.substring(5)) : null;
        }

        @Override
        public String town(Long club) {
            return towns.get(club);
        }
    }

    private static Qualification.Rule rule(String json) {
        return Qualification.parse(new com.badlogic.gdx.utils.JsonReader().parse(json));
    }

    private static final String FAKE_EC = "{\"to\": \"test-european-cup\", \"from\": \"1955-56\", \"closed\": true,"
            + " \"edges\": [ {\"source\": \"LEAGUE_PLACE\", \"competition\": \"test-league\", \"places\": [1]},"
            + " {\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\"} ],"
            + " \"constraints\": [\"notAlreadyIn\"], \"fallback\": \"RUNNER_UP\"}";

    @Test
    void aFakeEuropeanCupTakesTheChampionAndTheCupWinner() {
        Fake w = new Fake();
        w.tables.put("test-league", List.of(1L, 2L, 3L, 4L));
        w.finals.put("test-cup", List.of(5L, 6L));
        Qualification.Result r = Qualification.resolve(rule(FAKE_EC), w, 1955, id -> true, 0);
        assertEquals(List.of(1L, 5L), r.clubs());
        assertEquals(Qualification.LEAGUE_PLACE, r.picks().get(1L).source());
        assertEquals(Qualification.CUP_WINNER, r.picks().get(5L).source());
    }

    @Test
    void theCupWinnerAlsoChampionPassesTheCupPlaceToTheRunnerUp() {
        Fake w = new Fake();
        w.tables.put("test-league", List.of(1L, 2L, 3L));
        w.finals.put("test-cup", List.of(1L, 6L)); // the double
        assertEquals(List.of(1L, 6L), Qualification.resolve(rule(FAKE_EC), w, 1955, id -> true, 0).clubs(),
                "one entry per club: the champion once, the cup's runner-up in the cup winner's place");

        Qualification.Rule none = rule(FAKE_EC.replace("RUNNER_UP", "NONE"));
        assertEquals(List.of(1L), Qualification.resolve(none, w, 1955, id -> true, 0).clubs(),
                "fallback NONE: nobody takes the place");

        Qualification.Rule nextPlace = rule(FAKE_EC.replace("\"fallback\": \"RUNNER_UP\"", "\"fallback\": \"NONE\"")
                .replace("{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\"}",
                        "{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\", \"fallback\": \"NEXT_PLACE\"}"));
        assertEquals(List.of(1L, 6L), Qualification.resolve(nextPlace, w, 1955, id -> true, 0).clubs(),
                "an edge's own fallback beats the record's");
    }

    @Test
    void cupWinnersCupDoubleRuleAndExcludeIfIn() {
        Fake w = new Fake();
        w.finals.put("test-cup", List.of(1L, 6L));
        w.entered.put("test-european-cup", Set.of(1L));
        Qualification.Rule cwc = rule("{\"to\": \"test-cwc\", \"from\": \"1960-61\", \"excludeIfIn\": [\"test-european-cup\"],"
                + " \"edges\": [ {\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\"},"
                + " {\"source\": \"CUP_RUNNER_UP_IF_DOUBLE\", \"competition\": \"test-cup\"} ], \"fallback\": \"NONE\"}");
        assertEquals(List.of(6L), Qualification.resolve(cwc, w, 1960, id -> true, 0).clubs(),
                "the winner is in the European Cup: the runner-up goes");
        assertEquals(Qualification.CUP_RUNNER_UP_IF_DOUBLE,
                Qualification.resolve(cwc, w, 1960, id -> true, 0).picks().get(6L).source());

        w.entered.put("test-european-cup", Set.of(9L));
        assertEquals(List.of(1L), Qualification.resolve(cwc, w, 1960, id -> true, 0).clubs(),
                "no double: the winner only");
    }

    @Test
    void tablePlacesWalkDownFillAndCaps() {
        Fake w = new Fake();
        w.tables.put("england-fl/1", List.of(11L, 12L, 13L, 14L, 15L, 16L));
        w.finals.put("fa-cup", List.of(12L, 15L));
        Qualification.Rule r = rule("{\"to\": \"x\", \"from\": \"1900-01\", \"edges\": ["
                + " {\"source\": \"HOLDER\", \"competition\": \"fa-cup\"},"
                + " {\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"england-fl\", \"level\": 1, \"places\": [1, 2]} ],"
                + " \"fallback\": \"NEXT_PLACE\"}");
        assertEquals(List.of(12L, 11L, 13L), Qualification.resolve(r, w, 1900, id -> true, 0).clubs(),
                "place 2 is the holders already: the third-placed club takes it");
        assertEquals(List.of(12L, 11L), Qualification.resolve(r, w, 1900, id -> id != 13L, 2).clubs(),
                "the caller's limit caps the total");
        assertEquals(List.of(12L, 11L, 14L), Qualification.resolve(r, w, 1900, id -> id != 13L, 0).clubs(),
                "a club that cannot enter passes its place down");

        Qualification.Rule fill = rule("{\"to\": \"x\", \"from\": \"1900-01\", \"count\": 4, \"edges\": ["
                + " {\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"england-fl\", \"level\": 1, \"places\": [1], \"fill\": true} ]}");
        assertEquals(List.of(11L, 12L, 13L, 14L), Qualification.resolve(fill, w, 1900, id -> true, 0).clubs(),
                "fill: down the table to the record's count");

        w.towns.put(11L, "london");
        w.towns.put(12L, "london");
        Qualification.Rule city = rule("{\"to\": \"fairs\", \"from\": \"1955-56\", \"constraints\": [\"oneClubPerCity\"],"
                + " \"edges\": [ {\"source\": \"INVITATION\", \"clubs\": [\"club-11\", \"club-12\", \"club-13\"]} ]}");
        assertEquals(List.of(11L, 13L), Qualification.resolve(city, w, 1955, id -> true, 0).clubs(),
                "one club per city");
    }

    @Test
    void eachEdgeReadsItsSourceOnItsQualificationDay() {
        Fake w = new Fake();
        w.tables.put("test-league", List.of(1L));
        w.finals.put("test-cup", List.of(5L, 6L));
        Qualification.Rule r = rule(FAKE_EC.replace("\"closed\": true,", "\"closed\": true, \"qualificationDay\": \"08-01\",")
                .replace("{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\"}",
                        "{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\", \"qualificationDay\": \"06-30\"}"));
        Qualification.resolve(r, w, 1955, id -> true, 0);
        assertEquals(List.of(LocalDate.of(1955, 8, 1), LocalDate.of(1955, 6, 30)), w.days,
                "the record's day for the table, the edge's own for the cup");
        assertNull(rule(FAKE_EC).qualificationDate(1955), "no day: the last finished edition");
    }

    @Test
    void theShippedFaCupRecordsAreTheOldExemptionRule() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        List<Qualification.Rule> rules = new ArrayList<>();
        for (DataRecord rec : data.records("qualification", null)) {
            rules.add(Qualification.parse(rec::raw));
        }
        Qualification.testRules = rules;
        Qualification.Rule early = Qualification.at("fa-cup", 1888);
        assertNotNull(early);
        assertEquals(early, Qualification.at("fa-cup", 1926));
        assertEquals(16, early.count());
        assertEquals(List.of(Qualification.HOLDER, Qualification.STAGE, Qualification.LEAGUE_PLACE),
                early.edges().stream().map(Qualification.Edge::source).toList());
        Qualification.Rule def = Qualification.defaultExemptions();
        assertEquals(def.edges().get(1).stage(), early.edges().get(1).stage(), "the last sixteen");
        assertTrue(early.edges().get(2).fill(), "topped up from the table");
        Qualification.Rule late = Qualification.at("fa-cup", 1927);
        assertNotNull(late);
        assertEquals(List.of(Qualification.HOLDER), late.edges().stream().map(Qualification.Edge::source).toList());
        assertNull(Qualification.at("scottish-cup", 1900), "no record: the default rule");
    }

    // ------------------------------------------------------------------------------------------------ in a save

    private static Club club(SaveGame game, String name) {
        Club c = new Club(name);
        c.setId(game.getIdAllocator().nextId());
        c.setStadium(new Stadium());
        for (int p = 0; p < 11; p++) {
            Player player = new Player();
            player.setPerson(new Person());
            c.getPlayers().add(player);
        }
        game.getAllClubs().add(c);
        return c;
    }

    /**
     * A save with a league (final table) and a national cup (winner, runner-up): the fake European cup enters only the
     * clubs its edges name, at the round its edge gives, through {@link CupStructure#entry}.
     */
    @Test
    void aTestGraphSeedsAFakeEuropeanCupInASave() {
        SaveGame game = new SaveGame();
        List<Club> clubs = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            clubs.add(club(game, "Club " + i));
        }
        League league = new League();
        league.setName("Test League");
        league.setDataId("test-league");
        league.setLeagueClubs(new ArrayList<>(clubs));
        CompetitionEdition table = new CompetitionEdition();
        table.setEndDate(LocalDateTime.of(1956, 4, 30, 0, 0));
        for (int i = 0; i < clubs.size(); i++) {
            table.getFinalStandings().add(LeagueStandingRow.of(i + 1, clubs.get(i)));
        }
        league.getEditions().add(table);
        Authority body = new Authority();
        body.getLeagues().add(league);
        game.setMainAuthority(body);

        Competition cup = new Competition();
        cup.setDataId("test-cup");
        CompetitionEdition fin = new CompetitionEdition();
        fin.setChampionsId(clubs.get(3).getId());
        fin.setRunnersUpId(clubs.get(7).getId());
        fin.setEndDate(LocalDateTime.of(1956, 5, 5, 0, 0));
        cup.getEditions().add(fin);
        Competition ec = new Competition();
        ec.setDataId("test-european-cup");
        game.setAllCups(new ArrayList<>(List.of(cup, ec)));

        Qualification.testRules("[" + FAKE_EC.replace("{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\"}",
                "{\"source\": \"CUP_WINNER\", \"competition\": \"test-cup\", \"round\": \"2\"}") + "]");
        CupStructure.testBlocks("test-european-cup", "[{\"from\": \"1955-56\", \"stages\": [{\"rounds\": \"1-F\", \"draw\": \"open\"}]}]");
        CupStructure s = CupStructure.at(1956, "test-european-cup");
        assertNotNull(s);
        CupEntry.Entry entry = s.entry(game, ec, null);
        assertEquals(new HashSet<>(List.of(clubs.get(0).getId(), clubs.get(3).getId())), new HashSet<>(entry.entrants()),
                "the champion and the cup winner, nobody else");
        assertEquals(List.of(clubs.get(3).getId()), entry.exempt(), "the cup winner's edge enters at round 2");

        // the double: the champion also won the cup, so the cup's runner-up  takes that place
        fin.setChampionsId(clubs.get(0).getId());
        entry = s.entry(game, ec, null);
        assertEquals(new HashSet<>(List.of(clubs.get(0).getId(), clubs.get(7).getId())), new HashSet<>(entry.entrants()));
        assertEquals(List.of(clubs.get(7).getId()), entry.exempt(), "in the cup winner's place, at its round");
        assertFalse(entry.entrants().contains(clubs.get(1).getId()), "the league's runner-up is not in");

        // a qualification day before the cup final: the cup has no finished edition, nobody takes the cup place
        Qualification.testRules("[" + FAKE_EC.replace("\"closed\": true,", "\"closed\": true, \"qualificationDay\": \"05-01\",") + "]");
        CupStructure.testBlocks("test-european-cup", "[{\"from\": \"1955-56\", \"stages\": [{\"rounds\": \"1-F\", \"draw\": \"open\"}]}]");
        entry = CupStructure.at(1956, "test-european-cup").entry(game, ec, null);
        assertEquals(List.of(clubs.get(0).getId()), entry.entrants(), "the league finished by 1 May, the cup not yet");
    }
}
