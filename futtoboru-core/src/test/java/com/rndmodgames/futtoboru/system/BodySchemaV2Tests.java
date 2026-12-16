package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/** GBH-02/03: body schema v2 at load, and the core bodies of 1888-93 Britain. */
class BodySchemaV2Tests {

    private static final String OLD = """
            {"bodies": [{"id": "x", "name": "X", "meets": "06-02", "from": "1886-06-02",
              "members": [{"id": "a", "weight": 2}], "majority": 0.75, "seats": 3}]}""";

    private static final String NEW = """
            {"bodies": [{"id": "y", "name": "Y", "from": "1880-01-01", "kind": "national", "country": "wales",
              "authority": "fa-wales", "parents": [{"id": "x", "from": "1886-06-02", "until": "1900-01-01"}],
              "members": [{"id": "a", "weight": 1, "from": "1881-01-01", "until": "1890-01-01"}, {"id": "b", "weight": 1}],
              "powers": [{"power": "laws", "from": "1886-06-02", "until": "1892-01-01", "note": "n"}],
              "offices": [{"id": "council", "seats": 0}, {"id": "president", "seats": 1}],
              "dissolved": "1905-01-01", "founding": {"anchor": "1880-01-01", "by": "clubs", "pressure": null},
              "majority": {"default": 0.5, "laws": 0.667}, "memberClubs": "*"}]}""";

    private static Body parse(String json, String id) {
        return LivingHistoryData.parse(List.of(json), null).body(id);
    }

    @Test
    void anOldShapeBodyParsesAsBefore() {
        Body b = parse(OLD, "x");
        assertEquals(new Body("x", "X", 6, 2, LocalDate.of(1886, 6, 2),
                List.of(new LivingHistoryData.Member("a", 2)), null, 3, 0.75, null), b);
        assertNull(b.kind());
        assertNull(b.authority());
        assertTrue(b.parents().isEmpty() && b.powers().isEmpty() && b.offices().isEmpty());
        assertNull(b.dissolved());
        assertNull(b.founding());
        assertEquals(0.75, b.majority("laws"));
        assertEquals(LocalDate.of(1900, 6, 2), b.meeting(1900));
        assertTrue(b.alive(LocalDate.of(2000, 1, 1)));
    }

    @Test
    void everyNewFieldIsRead() {
        Body b = parse(NEW, "y");
        assertEquals("national", b.kind());
        assertEquals("wales", b.country());
        assertEquals("fa-wales", b.authority());
        assertEquals("x", b.parentOn(LocalDate.of(1890, 1, 1)));
        assertNull(b.parentOn(LocalDate.of(1900, 1, 1)));
        assertEquals(List.of("a", "b"), b.membersOn(LocalDate.of(1885, 1, 1)).stream().map(m -> m.id()).toList());
        assertEquals(List.of("b"), b.membersOn(LocalDate.of(1895, 1, 1)).stream().map(m -> m.id()).toList());
        assertEquals(List.of("laws"), b.powersOn(LocalDate.of(1890, 1, 1)));
        assertTrue(b.powersOn(LocalDate.of(1892, 1, 1)).isEmpty());
        assertEquals("n", b.powers().get(0).note());
        assertEquals(2, b.offices().size());
        assertEquals(1, b.offices().get(1).seats());
        assertEquals(LocalDate.of(1905, 1, 1), b.dissolved());
        assertFalse(b.alive(LocalDate.of(1905, 1, 1)));
        assertEquals(LocalDate.of(1880, 1, 1), b.founding().anchor());
        assertEquals("clubs", b.founding().by());
        assertNull(b.founding().pressure());
        assertEquals(0.5, b.majority());
        assertEquals(0.667, b.majority("laws"));
        assertEquals(0.5, b.majority("eligibility"));
        assertFalse(b.meets());
        assertNull(b.meeting(1890));
    }

    @Test
    void aBodyWithoutAMeetingNeverSits() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(OLD, NEW), null);
        assertEquals(2, d.bodies().size());
        assertEquals(List.of("x"), d.meetingBodies().stream().map(Body::id).toList());
    }

    @Test
    void theCoreHoldsTheBritishBodiesWithTheirPowersByDate() {
        LivingHistoryData d = LivingHistoryData.loadDefault();
        for (String id : List.of("ifab", "fa", "football-league", "sfa", "faw", "ifa", "scottish-league")) {
            assertNotNull(d.body(id), id);
            assertNotNull(d.body(id).authority(), id + " links its authority");
        }
        // the three that own V events sit, and the Argentine league on 15 April (ARG67-HB); the other four have no yearly meeting yet
        assertEquals(List.of("ifab", "fa", "football-league", "aafl"), d.meetingBodies().stream().map(Body::id).toList());

        Body ifab = d.body("ifab");
        assertEquals(List.of(), ifab.powersOn(LocalDate.of(1885, 1, 1)));
        assertEquals(List.of("laws"), ifab.powersOn(LocalDate.of(1888, 6, 1)));
        assertEquals(LocalDate.of(1886, 6, 2), d.body("fa").parents().get(0).from());

        Body fa = d.body("fa");
        assertEquals(List.of("discipline"), fa.powersOn(LocalDate.of(1880, 1, 1)).stream()
                .filter(p -> !p.equals("competition") && !p.equals("internationals")).toList());
        assertTrue(fa.powersOn(LocalDate.of(1888, 9, 1)).contains("eligibility"));
        assertFalse(fa.powersOn(LocalDate.of(1888, 9, 1)).contains("wages-transfers"));
        assertTrue(fa.powersOn(LocalDate.of(1902, 1, 1)).contains("wages-transfers"));

        Body fl = d.body("football-league");
        assertEquals(List.of(), fl.powersOn(LocalDate.of(1888, 1, 1)));
        assertEquals(List.of("competition"), fl.powersOn(LocalDate.of(1890, 1, 1)));
        assertEquals(List.of("competition", "wages-transfers"), fl.powersOn(LocalDate.of(1894, 1, 1)));

        // the router-to-be: who holds a power on a date in a country
        assertEquals("ifab", d.owner("laws", "england", LocalDate.of(1890, 1, 1)).id());
        assertEquals(List.of("competition"), d.body("scottish-league").powersOn(LocalDate.of(1891, 1, 1)));
    }

    @Test
    void theScottishLeagueHasItsOwnAuthority() {
        LivingHistoryData d = LivingHistoryData.loadDefault();
        Body sl = d.body("scottish-league");
        assertEquals("scottish-football-league", sl.authority());
        assertEquals("scotland", sl.country());
        assertEquals("sfa", sl.parentOn(LocalDate.of(1891, 1, 1)));
        assertFalse(sl.alive(LocalDate.of(1890, 4, 29)));
        assertTrue(sl.alive(LocalDate.of(1890, 4, 30)));
        assertEquals("scottish-fa", d.body("sfa").authority());
        assertEquals("fa-wales", d.body("faw").authority());
        assertEquals("irish-fa", d.body("ifa").authority());
        assertEquals("ifab", d.body("sfa").parentOn(LocalDate.of(1888, 1, 1)));
    }

    @Test
    void theScottishLeagueCompetitionLinksItsOwnAuthority() throws Exception {
        String json;
        try (var in = BodySchemaV2Tests.class.getClassLoader().getResourceAsStream("gamedata/core/competitions.json")) {
            json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        var root = new com.badlogic.gdx.utils.JsonReader().parse(json);
        String authority = null;
        for (var c = root.child; c != null; c = c.next) {
            if ("scottish-league".equals(c.getString("id"))) {
                authority = c.getString("authority");
            }
        }
        assertEquals("scottish-football-league", authority);
        assertEquals(authority, LivingHistoryData.loadDefault().body("scottish-league").authority());
    }
}
