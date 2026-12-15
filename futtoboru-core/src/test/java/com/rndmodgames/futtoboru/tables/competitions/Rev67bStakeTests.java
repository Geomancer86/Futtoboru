package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** REV-NAC67-B (D31): a club outside a running stage is not told "the season has not begun". */
class Rev67bStakeTests {

    private static LeagueTableData.Row row(int played) {
        return new LeagueTableData.Row(1, null, played, 0, 0, 0, 0, 0, 0, 0, 0d, List.of(), 0, false);
    }

    @Test
    void aTableWhereAnyoneHasPlayedIsUnderWay() {
        assertTrue(CompetitionStand.othersPlayed(List.of(row(0), row(3))));
        assertFalse(CompetitionStand.othersPlayed(List.of(row(0), row(0))));
    }
}
