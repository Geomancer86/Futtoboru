package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.Hall;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.HallPage;

/** SUCC-16: an ended career appends one record, the file survives a reload, a corrupt file is empty, the page fits. */
@Tag("slow")
class HallPageTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 960, 540, 1 }, { 1280, 720, 1 } };

    @TempDir
    File folder;

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        Hall.setFolder(folder);
    }

    @AfterEach
    void reset() {
        Hall.setFolder(null);
    }

    private void end() {
        save.setSuccession(new SuccessionOffer(SuccessionOffer.RETIRED, save.getGameDate(), save.getOwner().getId(),
                null, false));
        assertTrue(Succession.endCareer(save));
    }

    @Test
    void anEndedCareerAppendsOneRecordThatSurvivesAReload() {
        assertTrue(Hall.read().isEmpty());
        end();
        List<Hall.Entry> read = Hall.read();
        assertEquals(1, read.size());
        assertFalse(read.get(0).name.isEmpty());
        assertEquals(1888, read.get(0).startYear);
        assertEquals("historical", read.get(0).mode);
        assertEquals(1, read.get(0).dynastyMen);
        assertFalse(Hall.record(save), "the same ended career is not written twice");
        assertEquals(1, Hall.read().size());
        assertTrue(new File(folder, Hall.FILE_NAME).isFile());
        assertEquals(read.get(0).name, Hall.read().get(0).name);
    }

    @Test
    void aCorruptOrMissingFileIsAnEmptyHallAndTheNextWriteRepairsIt() throws Exception {
        File file = new File(folder, Hall.FILE_NAME);
        assertTrue(Hall.read().isEmpty());
        Files.write(file.toPath(), "{ not json [[".getBytes("UTF-8"));
        assertTrue(Hall.read().isEmpty());
        end();
        assertEquals(1, Hall.read().size());
    }

    private List<Hall.Entry> three() {
        List<Hall.Entry> list = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Hall.Entry e = new Hall.Entry();
            e.name = "Manager Number " + i;
            e.clubs.add("Preston North End");
            e.clubs.add("Aston Villa");
            e.seasons = 12 + i;
            e.cups = 2;
            e.honours = 4;
            e.fame = 60 + i * 10;
            e.dynastyMen = 3;
            e.dynastyFrom = 1888;
            e.endedYear = 1925;
            e.reason = "retired";
            e.startYear = 1888;
            list.add(e);
        }
        return list;
    }

    @Test
    void theHallFitsEmptyListedAndInDetail() {
        for (float[] size : WINDOWS) {
            for (List<Hall.Entry> entries : List.of(new ArrayList<Hall.Entry>(), three())) {
                Stage stage = stage();
                try {
                    HallPage page = new HallPage(entries, () -> {
                    });
                    place(stage, size, page);
                    String where = where("hall " + entries.size(), size);
                    assertNotNull(page.findActor(HallPage.BACK_NAME), where);
                    if (entries.isEmpty()) {
                        assertNotNull(page.findActor(HallPage.EMPTY_NAME), where);
                    } else {
                        assertNotNull(page.findActor(HallPage.ENTRY_NAME + 2), where);
                        assertFits(stage, page, where);
                        assertEveryButtonListens(page, where);
                        page.findActor(HallPage.OPEN_NAME + "0").fire(new ChangeListener.ChangeEvent());
                        settle(stage);
                        assertNotNull(page.findActor(HallPage.DETAIL_NAME), where + ": detail");
                        assertNull(page.findActor(HallPage.ENTRY_NAME + "1"), where);
                        assertTrue(text(page).contains("Manager Number 0"), where);
                        page.findActor(HallPage.DETAIL_BACK_NAME).fire(new ChangeListener.ChangeEvent());
                        settle(stage);
                        assertNotNull(page.findActor(HallPage.ENTRY_NAME + 1), where + ": back on the list");
                    }
                    assertFits(stage, page, where);
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
