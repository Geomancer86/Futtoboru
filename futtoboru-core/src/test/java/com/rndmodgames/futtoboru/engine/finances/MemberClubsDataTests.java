package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * DC-06r (D80): the member-club rows and the league share-outs are data ({@code finances/member_clubs.json},
 * {@code finances/league_distributions.json}); a fictional country's row works from its fields alone.
 */
class MemberClubsDataTests {

    @Test
    void aFictionalRowReadsFromItsFields() {
        JsonValue v = new JsonReader().parse("{\"country\": \"testland\", \"from\": \"1920-04-01\", \"baseSocios\": 900,"
                + " \"duesPence\": 18, \"duesTop\": 40, \"confidence\": \"placeholder\"}");
        MemberClubs.Row r = MemberClubs.read(v::get);
        assertEquals(new MemberClubs.Row("testland", LocalDate.of(1920, 4, 1), 900, 18, "placeholder", 40), r);
    }

    @Test
    void shippedRowsKeepTheirValues() {
        assertEquals(7, MemberClubs.rows().size());
        assertEquals(100, MemberClubs.row("argentina", LocalDate.of(1966, 1, 1)).duesTop());
        assertEquals(1500, MemberClubs.row("west-germany", LocalDate.of(1950, 1, 1)).baseSocios());
        assertNull(MemberClubs.row("west-germany", LocalDate.of(1949, 5, 22)));
        assertNull(MemberClubs.row("england", LocalDate.of(1966, 1, 1)));
        assertEquals(3, LeagueDistributions.defaults().size());
        assertEquals(37, LeagueDistributions.defaults().get(1).members());
    }
}
