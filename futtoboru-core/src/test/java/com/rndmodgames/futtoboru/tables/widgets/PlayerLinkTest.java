package com.rndmodgames.futtoboru.tables.widgets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.recruitment.CandidatesScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.ShortlistScreenTable;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-PLAYERLINK, headless (D46): the player-name link builds, a click or Enter on it selects the player and opens the
 * detail screen; without a menu it is plain text; the screens that carry the links still fit at 1280x720 and 2560x1440.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class PlayerLinkTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, save.getGameDate(), Futtoboru.randomOf(application));
        }
    }

    @Test
    void aClickSelectsThePlayerAndOpensHisDetailScreen() {
        Player man = mine.getPlayers().get(0);
        List<Object> seen = new ArrayList<>();
        PlayerLink link = new PlayerLink("A. Man", () -> PlayerLink.open(seen::add, seen::add, man));
        assertEquals("A. Man", link.getText().toString());
        Stage stage = stage();
        try {
            stage.addActor(link);
            ClickListener click = null;
            for (EventListener l : link.getListeners()) {
                if (l instanceof ClickListener) {
                    click = (ClickListener) l;
                }
            }
            assertNotNull(click, "a click listener");
            click.clicked(new InputEvent(), 0, 0);
            assertEquals(2, seen.size());
            assertSame(man, seen.get(0));
            assertEquals(GameScreenId.PLAYER_DETAIL, seen.get(1));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void enterAndSpaceOpenItWhileItHasKeyboardFocus() {
        AtomicInteger opened = new AtomicInteger();
        PlayerLink link = new PlayerLink("A. Man", opened::incrementAndGet);
        Stage stage = stage();
        try {
            stage.addActor(link);
            stage.keyDown(Input.Keys.ENTER);
            assertEquals(0, opened.get(), "no focus, no key action");
            stage.setKeyboardFocus(link);
            stage.keyDown(Input.Keys.ENTER);
            stage.keyDown(Input.Keys.SPACE);
            assertEquals(2, opened.get());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void withoutAMenuOrAPlayerItIsPlainText() {
        VisLabel plain = PlayerLink.to(null, mine.getPlayers().get(0), "Nobody");
        assertFalse(plain instanceof PlayerLink);
        assertEquals("Nobody", plain.getText().toString());
    }

    @Test
    void theWiredScreensStillFitAtEverySize() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable candidates = new CandidatesScreenTable(application);
                candidates.setCurrentClub(mine);
                candidates.updateDynamicComponents();
                place(stage, size, candidates);
                String where = where("candidates", size);
                assertFits(stage, candidates, where);
                assertEveryButtonListens(candidates, where);
                TextButton report = buttonLabelled(candidates, LanguageModLoader.getValue("candidates_report"));
                assertNotNull(report, where + ": the Report button beside the name");
                String before = text(candidates);
                press(report);
                settle(stage);
                assertFalse(before.equals(text(candidates)), where + ": Report opens the inline report");
                stage.dispose();

                stage = stage();
                ShortlistScreenTable shortlist = new ShortlistScreenTable(application);
                shortlist.setCurrentClub(mine);
                shortlist.updateDynamicComponents();
                place(stage, size, shortlist);
                assertFits(stage, shortlist, where("shortlist", size));

                TeamSheetEditor sheet = new TeamSheetEditor();
                sheet.show(mine, com.rndmodgames.futtoboru.engine.team.TeamSheets.standing(mine), false, null);
                stage.dispose();
                stage = stage();
                place(stage, size, sheet);
                assertFits(stage, sheet, where("team sheet", size));
                assertTrue(text(sheet).length() > 0);
            } finally {
                stage.dispose();
            }
        }
    }
}
