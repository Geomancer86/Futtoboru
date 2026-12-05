package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL2-U8, headless: the Candidates screen has one-line rows (at most 48 px), a side panel with the full views that
 * stays inside the viewport at 1280x720 and 2560x1440, a "?" for the long help, a row click that opens that man, and
 * an arrival age of 0 is not printed.
 */
@Tag("slow")
class CandidatesCompactTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
    }

    @Test
    void anArrivalAgeOfZeroIsNotPrinted() {
        Person person = new Person();
        Candidate c = new Candidate();
        c.setArrivedAge(0);
        assertEquals("-", CandidatesScreenTable.origin(c, person), "age 0 means unknown");
        c.setArrivedAge(null);
        assertEquals("-", CandidatesScreenTable.origin(c, person));
        c.setArrivedAge(6);
        assertEquals(LanguageModLoader.format("candidates_came_over", "-", 6), CandidatesScreenTable.origin(c, person));
    }

    @Test
    void rowsAreOneLineAndThePanelStaysInTheViewport() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("candidates compact", size);
                assertFits(stage, screen, where);
                Table rows = screen.findActor("cand-rows");
                assertNotNull(rows, where + ": the rows");
                assertTrue(rows.getRows() > 2, where + ": men are listed");
                for (int i = 0; i < rows.getRows(); i++) {
                    assertTrue(rows.getRowHeight(i) <= 48f + EPS, where + ": row " + i + " is " + rows.getRowHeight(i));
                }
                Actor panel = screen.findActor("cand-panel");
                assertNotNull(panel, where + ": the detail panel");
                ScrollPane side = null;
                for (Group g = panel.getParent(); g != null && side == null; g = g.getParent()) {
                    side = g instanceof ScrollPane ? (ScrollPane) g : null;
                }
                assertNotNull(side, where + ": the panel scrolls inside its own pane");
                Vector2 lo = side.localToStageCoordinates(new Vector2(0, 0));
                Vector2 hi = side.localToStageCoordinates(new Vector2(side.getWidth(), side.getHeight()));
                assertTrue(lo.x >= -EPS && lo.y >= -EPS && hi.x <= stage.getWidth() + EPS
                        && hi.y <= stage.getHeight() + EPS, where + ": the panel is inside the viewport");
                assertTrue(screen.findActor("u8-help") != null, where + ": the ? toggle");
                assertFalse(text(screen).contains(LanguageModLoader.getValue("candidates_pick_hint")),
                        where + ": the long help is folded");
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aRowClickOpensThatMansPanelAndTheHelpToggleOpensTheText() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertTrue(men.size() >= 2);
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = new CandidatesScreenTable(application);
            screen.setCurrentClub(mine);
            screen.updateDynamicComponents();
            place(stage, SIZES[0], screen);
            Table rows = screen.findActor("cand-rows");
            List<com.badlogic.gdx.scenes.scene2d.ui.Label> names = new java.util.ArrayList<>();
            for (com.badlogic.gdx.scenes.scene2d.ui.Label l : collect(rows, com.badlogic.gdx.scenes.scene2d.ui.Label.class)) {
                if ("cand-row".equals(l.getName())) {
                    names.add(l);
                }
            }
            assertTrue(names.size() >= 2);
            String other = names.get(names.size() - 1).getText().toString();
            for (var l : names.get(names.size() - 1).getListeners()) {
                if (l instanceof ClickListener) {
                    ((ClickListener) l).clicked(null, 0, 0);
                }
            }
            settle(stage);
            Group panel = screen.findActor("cand-panel");
            assertNotNull(panel);
            assertTrue(text(panel).contains(other.trim().split(" ")[0]), "the panel shows the man clicked: " + other);
            press((Button) screen.findActor("u8-help"));
            settle(stage);
            assertTrue(text(screen).contains(LanguageModLoader.getValue("candidates_pick_hint")), "? opens the help");
            assertFits(stage, screen, "help open");
        } finally {
            stage.dispose();
        }
    }
}
