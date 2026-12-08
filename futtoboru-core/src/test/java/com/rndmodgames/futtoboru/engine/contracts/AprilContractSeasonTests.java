package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-APRIL-CONTRACTS: a date in a running season's April counts in that season; a career's opening April is its own. */
class AprilContractSeasonTests {

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        return g;
    }

    @Test
    void anAprilSigningMidCareerCountsInTheRunningSeason() {
        assertEquals(1888, ContractManager.seasonOfDate(game(), LocalDateTime.of(1889, 4, 20, 12, 0)));
        assertEquals(1888, ContractManager.seasonOfDate(game(), LocalDateTime.of(1889, 4, 30, 23, 0)));
    }

    @Test
    void theCareersOpeningAprilIsTheSeasonItOpens() {
        assertEquals(1888, ContractManager.seasonOfDate(game(), LocalDateTime.of(1888, 4, 1, 4, 0)));
    }

    @Test
    void aSigningFromTheFirstOfMayCountsInTheNewSeason() {
        assertEquals(1889, ContractManager.seasonOfDate(game(), LocalDateTime.of(1889, 5, 1, 9, 0)));
        assertEquals(1889, ContractManager.seasonOfDate(game(), LocalDateTime.of(1889, 7, 1, 9, 0)));
    }
}
