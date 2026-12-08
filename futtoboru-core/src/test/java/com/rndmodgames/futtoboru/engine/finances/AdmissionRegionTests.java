package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

/** ADM-REGION: a region- or club-scoped admission row beats the country's, from data alone. */
class AdmissionRegionTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1965, 10, 2);

    private static AdmissionTables.Price row(String region, List<String> clubs, String price, LocalDate from,
            LocalDate until) {
        return new AdmissionTables.Price("england", "gbp", from, new BigDecimal(price), false, region, clubs, until);
    }

    @Test
    void shippedLondonRowReadsFourShillingsForLondonOnly() {
        List<AdmissionTables.Price> rows = AdmissionTables.scopedPrices("england");
        AdmissionTables.Price london = AdmissionTables.scopedOn(rows, "chelsea", "london-65", DAY);
        assertNotNull(london);
        assertEquals(0, new BigDecimal("0.2").compareTo(london.price()), "4s");
        assertNull(AdmissionTables.scopedOn(rows, "burnley", "lancashire-65", DAY), "other regions: national minimum");
        assertNull(AdmissionTables.scopedOn(rows, "burnley", null, DAY));
        assertEquals(0, new BigDecimal("0.125").compareTo(AdmissionTables.priceOn("england", DAY).price()),
                "the national row is untouched");
    }

    @Test
    void aFictionalRegionAndClubListWorkFromDataAlone() {
        List<AdmissionTables.Price> rows = List.of(
                row("testregion", List.of(), "0.3", LocalDate.of(1960, 1, 1), null),
                row(null, List.of("test-club"), "0.4", LocalDate.of(1960, 1, 1), null),
                row("testregion", List.of(), "0.35", LocalDate.of(1965, 8, 1), LocalDate.of(1965, 12, 31)));
        assertEquals(0, new BigDecimal("0.35")
                .compareTo(AdmissionTables.scopedOn(rows, "other", "testregion", DAY).price()),
                "latest region row in its window");
        assertEquals(0, new BigDecimal("0.3").compareTo(AdmissionTables.scopedOn(rows, "other", "testregion",
                LocalDate.of(1966, 3, 1)).price()), "the window closed");
        assertEquals(0, new BigDecimal("0.4")
                .compareTo(AdmissionTables.scopedOn(rows, "test-club", "testregion", DAY).price()),
                "club list beats region");
        assertNull(AdmissionTables.scopedOn(rows, "other", "elsewhere", DAY));
        assertNull(AdmissionTables.scopedOn(rows, "other", "testregion", LocalDate.of(1959, 1, 1)), "before from");
    }
}
