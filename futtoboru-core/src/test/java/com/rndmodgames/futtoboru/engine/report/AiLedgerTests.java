package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.CupSeam65;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.report.AiLedger.Kind;

/** AI-LEDGER-1: the AI ledger is off by default, counts each kind it is told of, and prints zero rows first. */
class AiLedgerTests {

    @AfterEach
    void off() {
        AiLedger.enable(false);
    }

    @Test
    void offByDefaultAndCountsOnlyWhenSwitchedOn() {
        Club c = new Club();
        c.setId(7L);
        assertFalse(AiLedger.on());
        AiLedger.hit(c, Kind.BID);
        AiLedger.eleven(c, List.of(1L, 2L));
        assertEquals(0, AiLedger.count(7L, Kind.BID));
        assertEquals(0, AiLedger.count(7L, Kind.ELEVEN));
        AiLedger.enable(true);
        AiLedger.eleven(c, List.of(1L, 2L));
        AiLedger.eleven(c, List.of(1L, 2L));
        AiLedger.eleven(c, List.of(1L, 3L));
        AiLedger.hit(c, Kind.TRIM);
        assertEquals(3, AiLedger.count(7L, Kind.ELEVEN));
        assertEquals(1, AiLedger.count(7L, Kind.CHANGED));
        assertEquals(1, AiLedger.count(7L, Kind.TRIM));
        assertEquals(0, AiLedger.count(7L, Kind.DEAL));
    }

    /** a few matchdays of England 1965 on the ECS: elevens are fielded, the table prints with zero rows first */
    @Test
    @Tag("slow")
    void aSeededRunCountsElevensAndPrintsZeroRowsFirst() {
        CupSeam65 seam = CupSeam65.start("liverpool", true);
        try {
            AiLedger.enable(true);
            LocalDate to = seam.today().plusDays(30);
            while (!seam.today().isAfter(to)) {
                seam.day(null);
            }
            Club mine = seam.run.game.getCurrentClub();
            String table = AiLedger.print(seam.run.game, c -> c == mine);
            System.out.println(table);
            int fielded = 0;
            for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(seam.run.game)) {
                fielded += AiLedger.count(c.getId(), Kind.ELEVEN);
            }
            assertTrue(fielded > 0, "AI clubs fielded elevens");
            assertTrue(table.contains("ZERO ROWS FIRST"));
        } finally {
            seam.finish();
        }
    }
}
