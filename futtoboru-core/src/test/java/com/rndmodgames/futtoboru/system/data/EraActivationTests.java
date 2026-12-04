package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

/** W-02: the activation fields of era events, and the Historical identity guard (WORLD_SETTINGS section 3). */
class EraActivationTests {

    private static final String BASE = "{\"date\":\"1888-09-08\",\"parameters\":{\"rules\":{\"offsideOpponents\":3},"
            + "\"ball\":{\"massMinG\":0},\"kit\":{\"shinPadShare\":0.6},\"league\":{\"maxWagePerWeek\":0}}}";

    private static EraProfile.Event one(String extra) {
        String ev = "[{\"id\":\"x\",\"kind\":\"rule\",\"authority\":\"ifab\",\"announced\":\"1890-01-01\","
                + "\"effective\":\"1890-09-01\",\"effects\":[],\"message\":{\"key\":\"era.x\"}" + extra + "}]";
        return EraProfile.parse(BASE, List.of(ev)).events().get(0);
    }

    @Test
    void absentFieldsDefaultToEventNotCoded() {
        EraProfile.Event e = one("");
        assertEquals("E", e.activation());
        assertNull(e.earliest());
        assertNull(e.pressure());
        assertFalse(e.coded());
    }

    @Test
    void fieldsAreParsed() {
        EraProfile.Event e = one(
                ",\"activation\":\"V\",\"earliest\":\"1889-01-01\",\"pressure\":\"scoring\",\"coded\":true");
        assertEquals("V", e.activation());
        assertEquals(LocalDate.of(1889, 1, 1), e.earliest());
        assertEquals("scoring", e.pressure());
        assertTrue(e.coded());
        EraProfile.Event n = one(",\"earliest\":null,\"pressure\":null");
        assertNull(n.earliest());
        assertNull(n.pressure());
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> one(",\"activation\":\"Z\""));
        assertThrows(IllegalArgumentException.class, () -> one(",\"earliest\":\"soon\""));
    }

    @Test
    void shippedEventsAreClassified() {
        List<EraProfile.Event> events = EraProfile.loadDefault().events();
        long classified = events.stream().filter(e -> !e.activation().equals("E") || e.coded()).count();
        assertTrue(classified >= 30, "ACT-01 merged: " + classified);
        for (EraProfile.Event e : events) {
            if (e.activation().equals("T")) {
                assertNotNull(e.earliest(), e.id() + " is a T event without earliest");
            }
        }
        assertEquals(Set.of("Q", "V", "T", "E"),
                events.stream().map(EraProfile.Event::activation).collect(Collectors.toSet()));
    }

    /** Historical identity: the shipped events with every activation field stripped resolve exactly the same. */
    @Test
    void historicalResolvesTheSameWithAndWithoutTheFields() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String with = read("gamedata/core/era/events.json");
        JsonValue stripped = new JsonReader().parse(with);
        for (JsonValue e = stripped.child; e != null; e = e.next) {
            for (String k : new String[] { "activation", "earliest", "pressure", "coded" }) {
                e.remove(k);
            }
        }
        String without = stripped.toJson(JsonWriter.OutputType.json);
        EraProfile a = EraProfile.parse(base, List.of(with));
        EraProfile b = EraProfile.parse(base, List.of(without));
        assertEquals(a.events().size(), b.events().size());
        for (LocalDate d = LocalDate.of(1888, 9, 1); d.isBefore(LocalDate.of(1930, 1, 1)); d = d.plusDays(17)) {
            assertEquals(b.at(d).asMap(), a.at(d).asMap(), "params on " + d);
            assertEquals(b.at(d).appliedEvents(), a.at(d).appliedEvents(), "applied on " + d);
            assertEquals(b.at(d, "england", "football-league").asMap(),
                    a.at(d, "england", "football-league").asMap());
        }
        for (int i = 0; i < a.events().size(); i++) {
            EraProfile.Event x = a.events().get(i);
            EraProfile.Event y = b.events().get(i);
            assertEquals(y.id(), x.id());
            assertEquals(y.effects(), x.effects());
            assertEquals(y.effective(), x.effective());
        }
    }

    private static String read(String path) throws IOException {
        try (var in = EraActivationTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
