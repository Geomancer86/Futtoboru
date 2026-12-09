package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/** ARG67-01b: a {@code perSection} LEAGUE_PLACE edge, and a season with no record of its own reading the first one. */
class QualificationPerSectionTests {

    @AfterEach
    void clear() {
        Qualification.testRules(null);
    }

    /** two zones of a league (1-5 and 11-15, top first); the whole table interleaves them */
    private static final class Zones implements Qualification.Outcomes {
        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Long club(String dataId) {
            return dataId.startsWith("club-") ? Long.parseLong(dataId.substring(5)) : null;
        }

        @Override
        public String town(Long club) {
            return null;
        }

        @Override
        public List<List<Long>> sections(String competition, LocalDate by) {
            return "zl".equals(competition) ? List.of(List.of(1L, 2L, 3L, 4L, 5L), List.of(11L, 12L, 13L, 14L, 15L))
                    : List.of();
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return "zl".equals(competition) ? List.of(11L, 1L, 12L, 2L, 13L, 3L, 14L, 4L, 15L, 5L) : List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return Set.of();
        }
    }

    @Test
    void perSectionTakesThePlacesOfEachZoneInTurnThenTheEdgesAfter() {
        Qualification.Rule r = Qualification.parse(new JsonReader().parse("{\"to\": \"t\", \"from\": \"1967\", \"count\": 7,"
                + " \"edges\": [ {\"source\": \"LEAGUE_PLACE\", \"competition\": \"zl\", \"perSection\": true,"
                + " \"places\": [1, 2]}, {\"source\": \"INVITATION\", \"clubs\": [\"club-99\"]},"
                + " {\"source\": \"LEAGUE_PLACE\", \"competition\": \"zl\", \"places\": [1], \"fill\": true} ]}"));
        assertTrue(r.edges().get(0).perSection());
        List<Long> got = Qualification.resolve(r, new Zones(), 1967, id -> true, 0).clubs();
        assertEquals(List.of(1L, 2L, 11L, 12L, 99L, 13L, 3L), got, "zone 1's two, zone 2's two, the invitee, then the table");
    }

    @Test
    void aPlainOutcomesReadsTheWholeTableAsOneSection() {
        QualificationTests.Fake w = new QualificationTests.Fake();
        w.tables.put("l", List.of(5L, 6L, 7L));
        Qualification.Rule r = Qualification.parse(new JsonReader().parse("{\"to\": \"t\", \"from\": \"1967\", \"edges\":"
                + " [ {\"source\": \"LEAGUE_PLACE\", \"competition\": \"l\", \"perSection\": true, \"places\": [1, 2]} ]}"));
        assertEquals(List.of(5L, 6L), Qualification.resolve(r, w, 1967, id -> true, 0).clubs());
    }

    /** the shipped Nacional rows: no row for 1973, so the target's first (1967) row; nothing for an unknown target */
    @Test
    void aSeasonWithNoRecordReadsTheFirstRecord() throws IOException {
        List<Qualification.Rule> rules = new ArrayList<>();
        try (InputStream in = getClass().getResourceAsStream("/gamedata/season-1965/qualification.json")) {
            for (JsonValue v = new JsonReader().parse(in).child; v != null; v = v.next) {
                rules.add(Qualification.parse(v));
            }
        }
        Qualification.testRules = rules;
        assertNull(Qualification.at("argentine-nacional", 1973));
        Qualification.Rule first = Qualification.first("argentine-nacional");
        assertNotNull(first);
        assertEquals(first, Qualification.at("argentine-nacional", 1967));
        assertEquals(16, first.count());
        assertEquals(4, first.edges(Qualification.STAGE).get(0).count()); // ARG67-05a: the Regional's four group winners
        assertNull(Qualification.first("no-such-cup"));
    }
}
