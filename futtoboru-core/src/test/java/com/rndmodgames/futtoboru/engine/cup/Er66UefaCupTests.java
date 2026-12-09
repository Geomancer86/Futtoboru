package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/**
 * ER66-04: the Inter-Cities Fairs Cup is the UEFA Cup from 1971-72, the same competition id under a dated name and
 * organiser; its entry is by league place from that season (shipped data, a fake world).
 */
class Er66UefaCupTests {

    private static ContinentalCompetitions shipped;
    private static LivingHistoryData bodies;
    private static List<Qualification.Rule> rules;

    @BeforeAll
    static void load() {
        GameData.Source core = new GameData.ClasspathSource("gamedata");
        shipped = ContinentalCompetitions.parse(List.of(core.read("core/continental/fairs-cup.json"),
                core.read("core/continental/european-cup.json"), core.read("core/continental/cup-winners-cup.json")));
        bodies = LivingHistoryData.loadDefault();
        rules = new ArrayList<>();
        for (JsonValue v = new JsonReader().parse(core.read("core/qualification.json")).child; v != null; v = v.next) {
            rules.add(Qualification.parse(v));
        }
    }

    @Test
    void oneCompetitionIdTwoNamesAndOrganisers() {
        ContinentalCompetitions.Competition c = shipped.get("fairs-cup");
        assertNull(shipped.get("uefa-cup"), "never a second competition");
        assertEquals("Inter-Cities Fairs Cup", c.at("1970-71").name());
        assertEquals("fairs-cup-committee", c.at("1970-71").organiser());
        assertEquals("UEFA Cup", c.at("1971-72").name());
        assertEquals("uefa", c.at("1971-72").organiser());
        assertEquals("UEFA Cup", c.at("1975-76").name());
        assertEquals("fairs-cup", c.at("1971-72").id());
        assertSame(c, c.at("1960-61"), "no block before 1971-72: the record itself");
        assertEquals("committee", shipped.organiser("fairs-cup", bodies, "1970-71").kind());
        assertEquals("confederation", shipped.organiser("fairs-cup", bodies, "1971-72").kind());
    }

    @Test
    void theLetterNamesTheRightBodyBySeason() {
        ContinentalCompetitions.Competition c = shipped.get("fairs-cup");
        assertEquals("The Fairs Cup Committee", ContinentalPress.organiser(c.at("1970-71")));
        assertEquals("UEFA", ContinentalPress.organiser(c.at("1971-72")));
        assertEquals("Inter-Cities Fairs Cup", c.renamedFrom("1971-72"), "the first UEFA Cup edition says what it was");
        assertNull(c.renamedFrom("1972-73"));
        assertNull(c.renamedFrom("1970-71"));
    }

    private static ContinentalEntryTests.Fake world() {
        ContinentalEntryTests.Fake h = new ContinentalEntryTests.Fake();
        h.tables.put("football-league@1970-71", List.of("arsenal", "leeds", "tottenham", "wolves", "liverpool",
                "chelsea", "southampton", "man-utd"));
        h.tables.put("scottish-league@1970-71", List.of("celtic", "aberdeen", "st-johnstone", "rangers", "dundee",
                "dunfermline"));
        h.finals.put("fa-cup@1970-71", List.of("arsenal", "liverpool"));
        h.finals.put("football-league-cup@1970-71", List.of("tottenham", "aston-villa"));
        h.finals.put("cup-winners-cup@1970-71", List.of("chelsea", "real-madrid"));
        h.finals.put("scottish-cup@1970-71", List.of("celtic", "rangers"));
        return h;
    }

    @Test
    void the1971LeaguePlaceEdgeNamesTheTakenPlacesPassedDown() {
        List<ContinentalEntry.Entry> out = ContinentalEntry.resolve(rules, "1971-72", shipped, world(), null)
                .get("fairs-cup");
        assertNotNull(out);
        List<String> clubs = ContinentalEntry.clubs(out);
        assertTrue(clubs.containsAll(List.of("leeds", "tottenham", "wolves", "southampton")), clubs.toString());
        assertTrue(clubs.containsAll(List.of("aberdeen", "st-johnstone", "dundee")), clubs.toString());
        assertEquals(7, clubs.size(), clubs.toString());
        assertEquals(Qualification.LEAGUE_PLACE, out.get(0).edge().source());
    }

    @Test
    void the1970EntryStaysTheInvitation() {
        Qualification.Rule r = null;
        for (Qualification.Rule x : rules) {
            if ("fairs-cup".equals(x.to()) && x.from() <= 1970 && (r == null || x.from() >= r.from())) {
                r = x;
            }
        }
        assertNotNull(r);
        assertTrue(r.edges().stream().anyMatch(e -> Qualification.INVITATION.equals(e.source())));
        assertTrue(r.edges().stream().noneMatch(e -> Qualification.LEAGUE_PLACE.equals(e.source())));
    }

    @Test
    void theTrophyPlayoffIsHistoryData() {
        GameData.Source core = new GameData.ClasspathSource("gamedata");
        JsonValue p = new JsonReader().parse(core.read("core/continental/fairs-cup.json")).get("trophyPlayoffs").child;
        assertEquals("1971-09-22", p.getString("date"));
        assertEquals("Barcelona", p.getString("winner"));
        assertEquals("2-1", p.getString("score"));
    }
}
