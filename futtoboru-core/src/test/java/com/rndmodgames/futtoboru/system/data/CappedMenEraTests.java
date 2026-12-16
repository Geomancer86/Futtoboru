package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * NAT-ARG67: the 684 own records of the sourced capped men sit in core people.json, which every career loads. They are
 * only people of the data: no season's squad, staff or free-agent list names one, so no career builds a Player of
 * them, and their pool span is the 1960s to 1980s, so no call-up scan of an 1888 world sees one.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class CappedMenEraTests {

    @Test
    void noSeasonPackInstantiatesACappedManAndTheirBirthsAreDated() {
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        NationalData nat = NationalData.of(data);
        Set<String> own = new HashSet<>();
        for (NationalData.Capped c : nat.capped("argentina")) {
            own.add(c.person());
            DataRecord person = data.get("person", c.person());
            assertTrue(person != null && person.str("born") != null && person.str("born").length() == 10,
                    c.person() + " has a full placeholder birth date");
            if (person.str("notes") == null || !person.str("notes").contains("placeholder date")) {
                continue; // a birth the staging holds in full
            }
            LocalDate born = LocalDate.parse(person.str("born"));
            long years = java.time.temporal.ChronoUnit.DAYS.between(born, c.firstCap()) / 365;
            assertTrue(years >= 19 && years <= 25, c.person() + " is " + years + " at his first cap");
        }
        assertEquals(684, own.size());
        Set<String> named = new HashSet<>();
        for (String season : data.startableSeasons()) {
            for (DataRecord sq : data.records("squad", season)) {
                named.addAll(sq.strs("players"));
                named.add(sq.str("manager"));
                named.add(sq.str("president"));
            }
            DataRecord rec = data.get("season", season);
            if (rec != null) {
                named.addAll(rec.refs("freeAgents"));
            }
        }
        Set<String> clash = new HashSet<>(named);
        clash.retainAll(own);
        assertTrue(clash.isEmpty(), "no start season puts a capped man in a squad or a free list: " + clash);
    }

    @Test
    void noPoolOfAnEarlierEraHoldsThem() {
        NationalData nat = NationalData.of(GameData.loadDefault());
        for (LocalDate day : List.of(LocalDate.of(1889, 4, 13), LocalDate.of(1926, 6, 1), LocalDate.of(1960, 1, 1))) {
            assertTrue(nat.cappedOn("argentina", day).isEmpty(), "no capped man in the pool on " + day);
        }
        assertFalse(nat.cappedOn("argentina", LocalDate.of(1967, 6, 1)).isEmpty());
    }
}
