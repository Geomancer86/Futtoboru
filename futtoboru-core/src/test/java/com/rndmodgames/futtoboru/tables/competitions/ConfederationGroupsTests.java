package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.era.Bodies;
import com.rndmodgames.futtoboru.system.data.GameData;

/** W65-14: the Competitions screen's confederation groups and tier badges, from data alone. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ConfederationGroupsTests {

    private static Bodies.Table table;

    @BeforeAll
    static void load() {
        table = Bodies.table(GameData.loadDefault());
    }

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(id);
        return c;
    }

    private static CompetitionListing.Row row(String name, Country c) {
        return new CompetitionListing.Row(name, 10, c, null, () -> { });
    }

    @Test
    void confederationsComeFromTheDatedMemberships() {
        LocalDate y1965 = LocalDate.of(1965, 8, 21);
        assertEquals("uefa", ConfederationGroups.confederationOf(table, "england", y1965));
        assertEquals("conmebol", ConfederationGroups.confederationOf(table, "argentina", y1965));
        assertEquals("concacaf", ConfederationGroups.confederationOf(table, "mexico", y1965));
        LocalDate y1888 = LocalDate.of(1888, 10, 18);
        assertNull(ConfederationGroups.confederationOf(table, "england", y1888), "no UEFA before 1954");
        assertNull(ConfederationGroups.confederationOf(table, "argentina", y1888), "no CONMEBOL before 1916");
        assertNull(ConfederationGroups.confederationOf(table, null, y1965));
    }

    @Test
    void anEighteenEightyEightWorldIsNotGrouped() {
        LocalDate day = LocalDate.of(1888, 10, 18);
        Function<Country, String> conf = c -> ConfederationGroups.confederationOf(table, c.getDataId(), day);
        assertFalse(ConfederationGroups.anyConfederation(
                List.of(row("League", country("england")), row("Scottish Cup", country("scotland"))), conf));
    }

    @Test
    void rowsGoByConfederationHomeFirstAndTheRestLast() {
        Map<String, String> conf = Map.of("england", "uefa", "italy", "uefa", "argentina", "conmebol",
                "mexico", "concacaf");
        Function<Country, String> of = c -> conf.get(c.getDataId());
        Country eng = country("england");
        List<CompetitionListing.Row> rows = List.of(row("Primera", country("argentina")), row("Elsewhere",
                country("japan")), row("League", eng), row("Mexican", country("mexico")), row("Serie A",
                        country("italy")));
        assertTrue(ConfederationGroups.anyConfederation(rows, of));
        List<String> names = ConfederationGroups.ordered(rows, of, country("argentina")).stream()
                .map(CompetitionListing.Row::name).toList();
        assertEquals(List.of("Primera", "League", "Serie A", "Mexican", "Elsewhere"), names,
                "home's CONMEBOL first, then UEFA, CONCACAF, the countries in none last; order kept within");
        names = ConfederationGroups.ordered(rows, of, eng).stream().map(CompetitionListing.Row::name).toList();
        assertEquals(List.of("League", "Serie A", "Primera", "Mexican", "Elsewhere"), names);
    }

    @Test
    void tiersAreOnlyTheFourKnownOnes() {
        Map<String, String> tiers = Map.of("england", "T1", "italy", "T2", "peru", "T9");
        assertEquals("T1", ConfederationGroups.tierOf(tiers, country("england")));
        assertEquals("T2", ConfederationGroups.tierOf(tiers, country("italy")));
        assertNull(ConfederationGroups.tierOf(tiers, country("peru")), "an unknown tier shows no badge");
        assertNull(ConfederationGroups.tierOf(tiers, country("mexico")));
        assertNull(ConfederationGroups.tierOf(null, country("england")));
    }

    @Test
    void aTestsTiersStandInForThePacksAndGoBack() {
        try {
            ConfederationGroups.useTiers(Map.of("england", "T1"));
            assertEquals(Map.of("england", "T1"), ConfederationGroups.tiers(null));
        } finally {
            ConfederationGroups.useTiers(null);
        }
        assertTrue(ConfederationGroups.tiers(null).isEmpty(), "no data: no tiers");
    }
}
