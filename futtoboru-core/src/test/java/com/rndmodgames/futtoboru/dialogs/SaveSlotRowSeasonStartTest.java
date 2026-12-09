package com.rndmodgames.futtoboru.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.localization.LanguageModLoader;

/** QOL2-U3: the load dialog's league position reads the save's own numbers, "Season not started" before a match. */
class SaveSlotRowSeasonStartTest extends BaseTest {

    @Test
    void loadDetailSaysSeasonNotStartedBeforeAMatch() {
        SaveSummary s = new SaveSummary(new File("x.json"), 1, "x", "m", "c", LocalDateTime.of(1888, 9, 1, 0, 0),
                LocalDateTime.now(), LoadResult.Status.OK, null, null, null, 9, 12, "1888-89", null).withPlayed(0);
        assertEquals(LanguageModLoader.getValue("league_season_not_started"), SaveSlotRow.positionOf(s));
        SaveSummary mid = new SaveSummary(new File("x.json"), 1, "x", "m", "c", LocalDateTime.of(1888, 10, 18, 0, 0),
                LocalDateTime.now(), LoadResult.Status.OK, null, null, null, 1, 12, "1888-89", null).withPlayed(5);
        assertEquals(LanguageModLoader.format("load_position_value", 1, 12), SaveSlotRow.positionOf(mid));
    }
}
