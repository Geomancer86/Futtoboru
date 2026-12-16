package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * ARG67-INT-B (D85): the real men of the ARG67-INT research (RSSSF 1967 line-ups) stand in the interior clubs' 1967 squads;
 * every one reads as on the record (a source, not generated), and the filler men beside them (and the whole of Talleres and
 * Belgrano, which no source prints for 1967) read as generated, so the game marks them (FILLER-MARK, QM-01).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class Arg67InteriorSquadTests {

    private static GameData data;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
    }

    private static List<DataRecord> men(String club) {
        DataRecord sq = data.records("squad", "1967").stream().filter(s -> club.equals(s.str("club"))).findFirst().orElseThrow();
        return sq.strs("players").stream().map(id -> data.get("person", id)).toList();
    }

    private static long real(List<DataRecord> men) {
        return men.stream().filter(m -> !Provenance.madeUp(data, m.id())).count();
    }

    private static boolean has(List<DataRecord> men, String surname) {
        return men.stream().anyMatch(m -> surname.equals(m.str("lastName")) && !Provenance.madeUp(data, m.id()));
    }

    @Test
    void theSourcedMendozaMenAndTheRsssfMenAreOnRecord() {
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        List<DataRecord> sm = men("club-atletico-san-martin-mendoza");
        assertTrue(has(sm, "Altolaguirre") && has(sm, "Ambroggi"), "the 16 sourced men stay");
        assertTrue(sm.stream().anyMatch(m -> m.str("id").endsWith("-1967") && "Montero".equals(m.str("lastName"))), "an RSSSF-only man joined");
        assertTrue(real(sm) >= 37, "23 AFA men + 14 RSSSF-only men: " + real(sm));
        assertTrue(sm.stream().noneMatch(m -> "A.".equals(m.str("firstName")) && "Molina".equals(m.str("lastName"))),
                "A.Molina is the AFA's Americo Molina (same-man check), not a second man");
    }

    @Test
    void instituteIndependienteRivadaviaAndEstudiantesHoldTheirPrintedMen() {
        assertTrue(has(men("instituto-atletico-central-cordoba"), "Balverdi"));
        assertEquals(24, real(men("instituto-atletico-central-cordoba")), "24 printed men replace the 20 fillers");
        List<DataRecord> ir = men("club-sportivo-independiente-rivadavia");
        assertTrue(has(ir, "Merlos") && has(ir, "Villarroel"));
        assertEquals(12, real(ir), "12 printed men");
        assertTrue(ir.size() >= 20 && real(ir) < ir.size(), "the rest of the squad is generated filler, so it reads as generated");
        assertEquals(20, real(men("estudiantes-san-luis")), "20 printed men; the bare Mormina is the printed J. Mormina");
    }

    @Test
    void aGeneratedManReadsAsGeneratedAndTallerosAndBelgranoStayGenerated() {
        for (String club : List.of("talleres-cordoba", "club-atletico-belgrano")) {
            List<DataRecord> m = men(club);
            assertTrue(m.size() >= 20, club);
            assertEquals(0, real(m), club + ": no 1967 squad survives online, every man is invented");
            for (DataRecord p : m) {
                assertTrue(Provenance.madeUp(data, p.id()), p.id() + " is marked");
            }
        }
        DataRecord real = men("instituto-atletico-central-cordoba").get(0);
        assertNotNull(real.strs("sources"));
        assertFalse(real.strs("sources").isEmpty(), "a printed man names his source");
        assertFalse(Provenance.madeUp(data, real.id()), "a printed man with a placeholder birth is not 'generated'");
    }
}
