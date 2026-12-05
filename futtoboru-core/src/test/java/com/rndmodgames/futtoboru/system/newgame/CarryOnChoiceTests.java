package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveSummary;

/** CARRY-89b: which season card offers a carry-on, and which saves the picker lists. */
class CarryOnChoiceTests {

    private static SeasonOption option(int year) {
        Season s = new Season();
        s.setDataId(Season.label(year));
        LocalDateTime start = LocalDateTime.of(year, 4, 1, 4, 0);
        return new SeasonOption(s, Season.label(year), null, start, null, 1, null);
    }

    private static SaveSummary save(LocalDateTime gameDate, LoadResult.Status status) {
        return new SaveSummary(new File("x.json"), 7, "x", "Test Manager", "Preston North End", gameDate,
                LocalDateTime.of(2026, 12, 4, 12, 0), status);
    }

    @Test
    void onlyASeasonAfterAnotherStartSeasonOffersACarryOn() {
        SeasonOption first = option(1888);
        SeasonOption second = option(1889);
        SeasonOption far = option(1892);
        List<SeasonOption> all = new ArrayList<>(List.of(first, second, far));
        assertNull(NewCareerBuilder.carryFrom(all, first), "nothing before the first season");
        assertSame(first, NewCareerBuilder.carryFrom(all, second));
        assertNull(NewCareerBuilder.carryFrom(all, far), "no start season the year before 1892-93");
    }

    @Test
    void thePickerListsLoadableSavesDatedInTheSeasonBefore() {
        LoadResult.Status ok = LoadResult.Status.OK;
        assertTrue(NewCareerBuilder.savedIn(save(LocalDateTime.of(1888, 4, 1, 4, 0), ok), 1888));
        assertTrue(NewCareerBuilder.savedIn(save(LocalDateTime.of(1888, 11, 10, 9, 0), ok), 1888));
        assertTrue(NewCareerBuilder.savedIn(save(LocalDateTime.of(1889, 4, 30, 9, 0), ok), 1888), "before the rollover");
        assertFalse(NewCareerBuilder.savedIn(save(LocalDateTime.of(1889, 5, 1, 4, 0), ok), 1888), "the next season");
        assertFalse(NewCareerBuilder.savedIn(save(LocalDateTime.of(1888, 3, 31, 9, 0), ok), 1888));
        assertFalse(NewCareerBuilder.savedIn(save(LocalDateTime.of(1888, 11, 10, 9, 0),
                LoadResult.Status.NEWER_VERSION), 1888), "not loadable");
        assertFalse(NewCareerBuilder.savedIn(save(null, ok), 1888), "no date");
    }

    @Test
    void aCarriedSeasonReplacesTheRealOneInHistory() {
        com.rndmodgames.futtoboru.history.HistoryEntry ref = new com.rndmodgames.futtoboru.history.HistoryEntry(
                "1888-89", 1888, "Football League", false, com.rndmodgames.futtoboru.history.HistoryEntry.Source.REFERENCE,
                "Preston North End", "Aston Villa", new ArrayList<>(), new ArrayList<>());
        com.rndmodgames.futtoboru.history.HistoryEntry played = new com.rndmodgames.futtoboru.history.HistoryEntry(
                "1888-89", 1888, "Football League", false, com.rndmodgames.futtoboru.history.HistoryEntry.Source.PLAYED,
                "Everton", "Preston North End", new ArrayList<>(), new ArrayList<>());
        com.rndmodgames.futtoboru.history.HistoryEntry older = new com.rndmodgames.futtoboru.history.HistoryEntry(
                "1887-88", 1887, "FA Cup", true, com.rndmodgames.futtoboru.history.HistoryEntry.Source.REFERENCE,
                "West Bromwich Albion", "Preston North End", new ArrayList<>(), new ArrayList<>());
        List<com.rndmodgames.futtoboru.history.HistoryEntry> out = com.rndmodgames.futtoboru.history.HistoryProvider
                .withoutReplayed(List.of(ref, played, older));
        assertEquals(List.of(played, older), out);
    }
}
