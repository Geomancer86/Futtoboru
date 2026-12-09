package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;

/** ASM-13 (D46): headless at 1280x720 and 960x540: a president's desk shows the five axes in words + stars with a why; none without a chair. */
@Tag("slow")
class PresidentDeskLayoutTest extends SaveScreenHarness {

    private String chair() {
        for (var b : Meetings.data().bodies()) {
            if (Presidency.officeOf(b) != null) {
                PoliticsState.of(game).presidencies().put(b.id() + "/" + Presidency.officeOf(b).id(), "1969-01-01");
                return b.id();
            }
        }
        return null;
    }

    private void run(int w, int h) {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.getPressureLedger().put("solvency", "15");
        String body = chair();
        assertNotNull(body, "the data has a chair");
        // ASM-18: a format played a season ago shows its forecast against what came out
        PoliticsState.of(game).forecasts().put(body + "/some-league/1900", "money=2:0.5:3;travel=3::0");
        openScreen(w, h);
        open(GameScreenId.AUTHORITY);
        Actor desk = stage().getRoot().findActor(AuthorityScreenTable.DESK_NAME + body);
        assertNotNull(desk, "the desk");
        String page = text(desk);
        assertTrue(page.contains("Excellent") || page.contains("Good"), page);
        assertTrue(page.contains("steady"), page);
        assertTrue(page.contains("Money per club: forecast worse (2 stars)"), page);
        assertTrue(page.contains("better than forecast"), page);
        assertTrue(page.contains("Travel: forecast much as now (3 stars); no reading of it yet"), page);
        assertSound("Authorities, the president's desk at " + w);
    }

    @Test
    void theDeskFitsAt1280x720() {
        run(1280, 720);
    }

    @Test
    void theDeskFitsAt960x540() {
        run(960, 540);
    }

    @Test
    void noChairNoDesk() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        for (var b : Meetings.data().bodies()) {
            assertNull(stage().getRoot().findActor(AuthorityScreenTable.DESK_NAME + b.id()));
        }
    }
}
