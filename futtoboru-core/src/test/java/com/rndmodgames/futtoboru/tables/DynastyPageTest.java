package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.Dynasty;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.tables.person.DynastyPage;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.futtoboru.tables.person.SuccessionChoiceScreen;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-09: the line of a save (order and links follow the predecessors), an ended save lists as finished, and the
 * dynasty page of a three-man line fits at 960x540 and 1280x720, from Personal details and on a finished save.
 */
@Tag("slow")
class DynastyPageTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;

    private static Predecessor man(String name, int year, String reason, String kindOfNext) {
        Predecessor p = new Predecessor();
        p.setName(name);
        p.setYear(year);
        p.setReason(reason);
        p.setSeasons(9);
        p.setCups(2);
        p.setMenSigned(31);
        p.setFame(70);
        p.setSuccessorKind(kindOfNext);
        return p;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        save.getPredecessors().clear();
        save.getPredecessors().add(man("Alfred Old", 1899, "retired", Inheritance.HEIR));
        save.getPredecessors().add(man("Bertram Old", 1911, "died", Inheritance.PROTEGE));
    }

    @Test
    void theLineFollowsThePredecessorsInOrderWithItsLinks() {
        List<Dynasty.Man> line = Dynasty.line(save);
        assertEquals(3, line.size());
        assertEquals("Alfred Old", line.get(0).name());
        assertEquals("Bertram Old", line.get(1).name());
        assertTrue(line.get(2).last());
        assertNull(line.get(0).followed());
        assertEquals("Alfred Old", line.get(1).followed());
        assertEquals(Inheritance.HEIR, line.get(1).kind());
        assertEquals("Bertram Old", line.get(2).followed());
        assertEquals(Inheritance.PROTEGE, line.get(2).kind());
        assertEquals(1899, line.get(1).fromYear());
        assertEquals(1911, line.get(2).fromYear());
        assertEquals(0, line.get(2).toYear());
        assertEquals("retired", line.get(0).how());
        assertNull(line.get(2).how());
        assertEquals("Heir of Alfred Old", DynastyPage.linkLine(line.get(1)));
        assertTrue(DynastyPage.linkLine(line.get(2)).startsWith("Protege of Bertram Old"));
    }

    @Test
    void anEndedSaveListsAsFinished() {
        LocalDateTime at = LocalDateTime.of(1888, 9, 1, 0, 0);
        SaveSummary open = SaveLoadSystem.readSummary(new File("a.json"), SaveCodec.encode(save, "a", at));
        assertFalse(open.isFinished());
        SuccessionOffer offer = new SuccessionOffer(SuccessionOffer.RETIRED, save.getGameDate(),
                save.getOwner().getId(), null, false);
        offer.setEnded(true);
        save.setSuccession(offer);
        SaveSummary ended = SaveLoadSystem.readSummary(new File("b.json"), SaveCodec.encode(save, "b", at));
        assertTrue(ended.isFinished());
    }

    @Test
    void theLineOfThreeFitsFromPersonalDetailsAndOnAFinishedSave() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(save.getOwner());
                place(stage, size, screen);
                String where = where("dynasty from details", size);
                assertNotNull(screen.findActor(DynastyPage.OPEN_NAME), where + ": the way in");
                screen.findActor(DynastyPage.OPEN_NAME).fire(new ChangeListener.ChangeEvent());
                settle(stage);
                assertNotNull(screen.findActor(DynastyPage.PAGE_NAME), where + ": the page");
                for (int i = 0; i < 3; i++) {
                    assertNotNull(screen.findActor(DynastyPage.MAN_NAME + i), where + ": man " + i);
                }
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertTrue(text(screen).contains("Alfred Old"), where);
                screen.findActor(DynastyPage.BACK_NAME).fire(new ChangeListener.ChangeEvent());
                settle(stage);
                assertNotNull(screen.findActor(DynastyPage.OPEN_NAME), where + ": back on the page");
            } finally {
                stage.dispose();
            }
        }
        SuccessionOffer offer = new SuccessionOffer(SuccessionOffer.RETIRED, save.getGameDate(),
                save.getOwner().getId(), null, false);
        offer.setEnded(true);
        save.setSuccession(offer);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                SuccessionChoiceScreen screen = new SuccessionChoiceScreen(save, application.random(), null, () -> {
                }, () -> {
                });
                stage.getViewport().update((int) size[0], (int) size[1], true);
                stage.addActor(screen);
                settle(stage);
                String where = where("dynasty on a finished save", size);
                assertNotNull(screen.findActor(DynastyPage.PAGE_NAME), where + ": opens on the line");
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("dynasty_title")), where);
            } finally {
                stage.dispose();
            }
        }
    }
}
