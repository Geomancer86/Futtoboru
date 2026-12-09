package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/** U-20c: the load window's list logic (headless) */
class SaveListTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 12, 0);

    private static SaveSummary save(String file, LocalDateTime savedAt, LoadResult.Status status) {
        return new SaveSummary(new File(file), status == LoadResult.Status.OK ? SaveCodec.SAVE_VERSION : null, file,
                null, null, null, savedAt, status);
    }

    @Test
    void newestFirstUnknownTimeLast() {
        SaveSummary old = save("a.json", NOW.minusDays(2), LoadResult.Status.OK);
        SaveSummary none = save("b.json", null, LoadResult.Status.UNREADABLE);
        SaveSummary fresh = save("c.json", NOW, LoadResult.Status.OK);
        SaveSummary sameTime = save("0.json", NOW, LoadResult.Status.OK);
        assertEquals(List.of(sameTime, fresh, old, none), SaveList.newestFirst(List.of(old, none, fresh, sameTime)));
    }

    @Test
    void badgesSayAutosaveAndWhyNotLoadable() {
        SaveSummary auto = new SaveSummary(new File(SaveLoadSystem.AUTOSAVE_FILE_NAME), SaveCodec.SAVE_VERSION,
                "Autosave", null, null, null, NOW, LoadResult.Status.OK);
        assertEquals(List.of(SaveList.Badge.AUTO), SaveList.badges(auto));
        assertEquals(List.of(), SaveList.badges(save("x.json", NOW, LoadResult.Status.OK)));
        assertEquals(List.of(SaveList.Badge.DAMAGED), SaveList.badges(save("x.json", NOW, LoadResult.Status.UNREADABLE)));
        assertEquals(List.of(SaveList.Badge.OLDER), SaveList.badges(save("x.json", NOW, LoadResult.Status.OLDER_VERSION)));
        assertEquals(List.of(SaveList.Badge.NEWER), SaveList.badges(save("x.json", NOW, LoadResult.Status.NEWER_VERSION)));
    }

    @Test
    void selectionStaysInsideTheList() {
        assertEquals(1, SaveList.move(0, 1, 3));
        assertEquals(2, SaveList.move(2, 1, 3));
        assertEquals(0, SaveList.move(0, -1, 3));
        assertEquals(-1, SaveList.move(0, 1, 0));
    }

    @Test
    void selectionFindsTheSameFileOrTheFirstRow() {
        List<SaveSummary> saves = List.of(save("a.json", NOW, LoadResult.Status.OK),
                save("b.json", NOW, LoadResult.Status.OK));
        assertEquals(1, SaveList.indexOf(saves, new File("b.json")));
        assertEquals(0, SaveList.indexOf(saves, new File("gone.json")));
        assertEquals(0, SaveList.indexOf(saves, null));
        assertEquals(-1, SaveList.indexOf(List.of(), null));
    }

    @Test
    void afterADeleteTheSelectionStaysWhereTheSaveWas() {
        assertEquals(1, SaveList.afterDelete(1, 3), "the next save moved up into the row");
        assertEquals(1, SaveList.afterDelete(2, 2), "the last row went: the new last one");
        assertEquals(-1, SaveList.afterDelete(0, 0));
    }

    @Test
    void seasonRunsMayToApril() {
        assertEquals("1888-89", SaveList.season(LocalDateTime.of(1888, 9, 8, 15, 0)));
        assertEquals("1888-89", SaveList.season(LocalDateTime.of(1889, 4, 30, 15, 0)));
        assertEquals("1889-90", SaveList.season(LocalDateTime.of(1889, 5, 1, 15, 0)));
        assertNull(SaveList.season(null));
    }
}
