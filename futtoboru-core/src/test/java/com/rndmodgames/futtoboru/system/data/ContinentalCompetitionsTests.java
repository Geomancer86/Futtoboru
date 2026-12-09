package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * CONT-01 (CONTINENTAL_CUPS 2.1): continental/<id>.json parses as history only (European Cup finals 1955-56 to
 * 1964-65). CONT-03: the organiser resolves to its confederation body (UEFA, CONMEBOL) in era/bodies.json. GameData's
 * own wiring is pinned in GameDataTests (it already loads the shipped data).
 */
class ContinentalCompetitionsTests {

    private static ContinentalCompetitions shipped;
    private static LivingHistoryData bodies;

    private static final String CUP = "{\"id\": \"test-cup\", \"name\": \"Test Cup\", \"organiser\": \"%s\","
            + " \"scope\": {\"countries\": [\"england\", \"scotland\"]}, \"kind\": \"news\", \"from\": \"1913\","
            + " \"confidence\": \"placeholder\", \"sources\": [], \"editions\": [%s]}";

    /** The shipped core files straight from the classpath. */
    @BeforeAll
    static void load() {
        GameData.Source core = new GameData.ClasspathSource("gamedata");
        shipped = ContinentalCompetitions.parse(List.of(core.read("core/continental/european-cup.json"),
                core.read("core/continental/copa-libertadores.json")));
        bodies = LivingHistoryData.loadDefault();
    }

    @Test
    void europeanCupHistoryHoldsTheFinalsBeforeA1965Start() {
        ContinentalCompetitions.Competition ec = shipped.get("european-cup");
        assertEquals("1955-56", ec.from());
        assertEquals("uefa", ec.organiser());
        assertEquals(List.of("europe"), ec.continents());
        assertEquals(10, ec.editions().size());
        ContinentalCompetitions.Final first = ec.edition("1955-56").fin();
        assertEquals("Real Madrid", first.winner());
        assertEquals("Reims", first.runnerUp());
        assertEquals("4-3", first.score());
        assertEquals(LocalDate.of(1956, 6, 13), first.date());
        assertEquals("Parc des Princes", first.venue());
        assertTrue(ec.edition("1957-58").fin().extraTime());
        assertEquals("Internazionale", ec.edition("1964-65").fin().winner());
        assertNull(ec.edition("1965-66"), "the 1965-66 edition is played, not history");
        // CONT-16a: the 1965 final (the holders of 1966) and the 1966 entrants
        assertEquals("Independiente", shipped.get("copa-libertadores").edition("1965").fin().winner());
        assertEquals(14, shipped.get("copa-libertadores").edition("1966").entries().size());
    }

    @Test
    void organiserResolvesToItsConfederation() {
        LivingHistoryData.Body uefa = shipped.organiser("european-cup", bodies);
        assertEquals("uefa", uefa.id());
        assertEquals("confederation", uefa.kind());
        LivingHistoryData.Body conmebol = shipped.organiser("copa-libertadores", bodies);
        assertEquals("conmebol", conmebol.id());
        assertEquals("confederation", conmebol.kind());
        assertNull(shipped.organiser("no-such-cup", bodies));
    }

    @Test
    void laterFileReplacesByIdAndUnknownOrganiserIsNull() {
        String fin = "{\"season\": \"1913\", \"final\": {\"date\": \"1913-08-01\", \"winner\": \"A\","
                + " \"runnerUp\": \"B\", \"score\": \"2-1\"}, \"confidence\": \"placeholder\", \"sources\": []}";
        ContinentalCompetitions c = ContinentalCompetitions.parse(
                List.of(String.format(CUP, "uefa", ""), String.format(CUP, "nobody", fin)));
        assertEquals(1, c.all().size());
        ContinentalCompetitions.Competition cup = c.get("test-cup");
        assertEquals(List.of("england", "scotland"), cup.countries());
        assertTrue(cup.continents().isEmpty());
        assertEquals("A", cup.edition("1913").fin().winner());
        assertFalse(cup.edition("1913").fin().extraTime());
        assertNull(c.organiser("test-cup", bodies));
        assertNull(c.organiser("test-cup", null));
    }

    @Test
    void emptyWhenNoFiles() {
        assertTrue(ContinentalCompetitions.EMPTY.all().isEmpty());
        assertNull(ContinentalCompetitions.EMPTY.get("european-cup"));
    }
}
