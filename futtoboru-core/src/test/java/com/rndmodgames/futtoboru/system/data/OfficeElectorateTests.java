package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;

/** ASM-01: an office's electorate, terms, mayHoldWith and generatedHolderFrom load from era/bodies.json (data only). */
class OfficeElectorateTests {

    private static final String BODY = "{\"bodies\":[{\"id\":\"t\",\"name\":\"T\",\"from\":\"1950-01-01\",\"majority\":0.6,"
            + "\"memberClubs\":\"*\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":[{\"id\":\"committee\",\"seats\":0},"
            + "{\"id\":\"president\",\"seats\":1,\"electorate\":[{\"from\":\"1960-01-01\",\"until\":\"1970-01-01\","
            + "\"voters\":[{\"kind\":\"club\",\"of\":\"top\",\"weight\":2},{\"kind\":\"delegate\",\"weight\":1}],"
            + "\"majority\":0.667,\"quorum\":0.5}],\"terms\":[{\"from\":\"1960-01-01\",\"years\":2}],"
            + "\"mayHoldWith\":[\"committee\"],\"generatedHolderFrom\":\"1990-01-01\"}]}]}";

    @Test
    void theNewFieldsLoad() {
        Office p = office(LivingHistoryData.parse(List.of(BODY), null), "president");
        LivingHistoryData.Electorate e = p.electorateOn(LocalDate.of(1965, 1, 1));
        assertNotNull(e);
        assertEquals(2, e.voters().size());
        assertEquals("club", e.voters().get(0).kind());
        assertEquals("top", e.voters().get(0).of());
        assertNull(e.voters().get(1).of());
        assertEquals(0.667, e.majority(), 1e-9);
        assertNull(p.electorateOn(LocalDate.of(1970, 1, 1)));
        assertEquals(2, p.terms().get(0).years());
        assertEquals(List.of("committee"), p.mayHoldWith());
        assertFalse(p.generatedOn(LocalDate.of(1989, 12, 31)));
        assertTrue(p.generatedOn(LocalDate.of(1990, 1, 1)));
    }

    @Test
    void anOldRowWithoutThemStaysEmpty() {
        Office c = office(LivingHistoryData.parse(List.of(BODY), null), "committee");
        assertTrue(c.electorate().isEmpty());
        assertTrue(c.terms().isEmpty());
        assertTrue(c.mayHoldWith().isEmpty());
        assertNull(c.generatedHolderFrom());
    }

    @Test
    void theAfaPlaceholderRowLoadsFromTheCorePack() {
        Office p = office(LivingHistoryData.loadDefault(), "president", "aafl");
        assertFalse(p.electorate().isEmpty());
        assertEquals(LocalDate.of(1990, 1, 1), p.generatedHolderFrom());
    }

    private static Office office(LivingHistoryData data, String id) {
        return office(data, id, "t");
    }

    private static Office office(LivingHistoryData data, String id, String body) {
        for (Office o : data.body(body).offices()) {
            if (o.id().equals(id)) {
                return o;
            }
        }
        throw new AssertionError(id);
    }
}
