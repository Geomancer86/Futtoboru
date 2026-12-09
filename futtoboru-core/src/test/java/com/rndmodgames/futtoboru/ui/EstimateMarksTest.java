package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.finances.FinanceEstimates;
import com.rndmodgames.futtoboru.engine.grounds.GroundEstimates;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HON-a + POL-24 (D82 Q-7): which ground, finance and contract figures are estimates, read from the data; the
 * "Show estimate marks" switch (on by default) hides every one of them.
 */
class EstimateMarksTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static GameData data() {
        DatabaseLoader.chooseStartSeason(null);
        return DatabaseLoader.getInstance().getGameData();
    }

    private static Stadium ground(String dataId) {
        Stadium s = new Stadium();
        s.setDataId(dataId);
        return s;
    }

    @Test
    void theLabelsOfTheSettingAndTheWhyLinesExist() {
        for (String key : List.of("settings_estimate_marks", "settings_estimate_marks_help", "record_estimated",
                "record_estimated_ground_tip", "record_estimated_costs_tip", "record_estimated_fares_tip",
                "record_estimated_wages_tip", "record_estimated_gate_tip", "ground_record_gate")) {
            String text = LanguageModLoader.getValue(key);
            assertNotNull(text, key);
            assertFalse(text.isBlank() || text.equals(key), key + " has a text");
        }
    }

    @Test
    void theSwitchIsOnByDefaultAndRestores() {
        assertTrue(GameOptions.DEFAULT_RECORD_MARKS, "default on");
        boolean before = GameOptions.recordMarks();
        try {
            GameOptions.setRecordMarks(false);
            assertFalse(RecordMarks.enabled());
            GameOptions.setRecordMarks(true);
            assertTrue(RecordMarks.enabled());
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }

    @Test
    void aGroundFigureTheDataCallsAnEstimateIsMarkedAndASourcedOneIsNot() {
        GameData data = data();
        // the data lists the rent (and the capacity) of Wellington Road as game estimates
        assertTrue(RecordMarks.groundEstimated(data, ground("wellington-road"), GroundEstimates.RENT, true));
        assertTrue(RecordMarks.groundEstimated(data, ground("wellington-road"), GroundEstimates.CAPACITY, true));
        // the value of that ground is not listed: no mark
        assertFalse(RecordMarks.groundEstimated(data, ground("wellington-road"), GroundEstimates.VALUE, true));
        // a rent the notes source (Stoney Lane) is not marked
        assertFalse(RecordMarks.groundEstimated(data, ground("stoney-lane"), GroundEstimates.RENT, true));
        // Deepdale's 1965 capacity step is a placeholder, but it is not in force in the 1888 career
        assertFalse(RecordMarks.groundEstimated(data, ground("deepdale"), GroundEstimates.CAPACITY, true));
        DataRecord deepdale = data.get(GameData.GROUND, "deepdale");
        assertTrue(GroundEstimates.estimated(deepdale, GroundEstimates.CAPACITY, 1965), "in force in a 1965 career");
        assertFalse(GroundEstimates.estimated(deepdale, GroundEstimates.CAPACITY, 1888));
        // an unknown ground or none: no mark, never a failure
        assertFalse(RecordMarks.groundEstimated(data, ground("no-such-ground"), GroundEstimates.RENT, true));
        assertFalse(RecordMarks.groundEstimated(data, null, GroundEstimates.RENT, true));
        assertFalse(RecordMarks.groundEstimated(null, ground("deepdale"), GroundEstimates.RENT, true));
    }

    @Test
    void theSwitchOffHidesEveryGroundMark() {
        GameData data = data();
        assertFalse(RecordMarks.groundEstimated(data, ground("wellington-road"), GroundEstimates.RENT, false));
        assertFalse(RecordMarks.capacityEstimated(data, ground("wellington-road"), false));
        assertFalse(RecordMarks.recordGateEstimated(data, ground("wellington-road"), false));
    }

    @Test
    void everyEstimatesEntryOfTheShippedGroundsNamesAFigure() {
        GameData data = data();
        List<String> figures = List.of(GroundEstimates.CAPACITY, GroundEstimates.VALUE, "landValue",
                GroundEstimates.RENT);
        int marked = 0;
        for (DataRecord g : data.all(GameData.GROUND)) {
            for (String f : g.strs(GroundEstimates.FIELD)) {
                assertTrue(figures.contains(f), g.id() + ": " + f);
                marked++;
            }
        }
        assertTrue(marked > 0, "some figure is marked");
    }

    @Test
    void theRunningCostsAndFaresOfTheShippedDataAreEstimates() {
        GameData data = data();
        assertTrue(FinanceEstimates.runningCosts(data), "placeholder finance rules");
        assertTrue(FinanceEstimates.secretary(data));
        assertTrue(FinanceEstimates.fares(data), "placeholder travel fares");
        assertFalse(FinanceEstimates.runningCosts(null), "no data: no claim");
    }

    @Test
    void aWageBandAndAGateAreEstimatesUnlessTheyAreSourced() {
        ContractBand sourced = new ContractBand();
        sourced.setConfidence("high");
        sourced.setSources(List.of("https://example.org/wages"));
        assertFalse(FinanceEstimates.wageBand(sourced));
        ContractBand guess = new ContractBand();
        guess.setConfidence("placeholder");
        guess.setSources(List.of());
        assertTrue(FinanceEstimates.wageBand(guess));
        assertTrue(FinanceEstimates.wageBand(null), "no band: an estimate");
        ClubEconomy economy = new ClubEconomy();
        economy.setConfidence("high");
        economy.setSources(List.of("https://example.org/gates"));
        assertFalse(FinanceEstimates.gate(economy));
        economy.setConfidence("placeholder");
        economy.setSources(List.of());
        assertTrue(FinanceEstimates.gate(economy));
        assertEquals(true, FinanceEstimates.gate(null));
    }
}
