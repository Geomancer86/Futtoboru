package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.engine.era.VisionQuiz;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;

/** ASM-12 (D46): headless at 1280x720 and 960x540: the questionnaire fits, goes one question at a time and states the vision. */
@Tag("slow")
class VisionQuizLayoutTest extends SaveScreenHarness {

    private void run(int w, int h) {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        openScreen(w, h);
        String body = null;
        String office = null;
        for (var b : Meetings.data().bodies()) {
            if (Presidency.officeOf(b) != null) {
                body = b.id();
                office = Presidency.officeOf(b).id();
            }
        }
        assertNotNull(body, "the data has a chair");
        PoliticsState.of(game).presidencies().put(body + "/" + office, "1969-01-01");
        Message letter = new Message();
        letter.setMessageType(Presidency.MSG_VISION);
        letter.setSender(body);
        letter.setActionData(body + "|" + office);
        final String bodyId = body;
        VisTable[] shown = new VisTable[1];
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            if (shown[0] != null) {
                shown[0].remove();
            }
            shown[0] = CommitteeLetterActions.of(game, letter, refresh[0]);
            stage().addActor(shown[0]);
            shown[0].pack();
            shown[0].setPosition(10, 10);
            frame();
            assertTrue(shown[0].getX() + shown[0].getWidth() <= w + EPS, "fits the width at " + w);
            assertTrue(shown[0].getY() + shown[0].getHeight() <= h + EPS, "fits the height at " + h);
        };
        refresh[0].run();
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            assertNotNull(shown[0].findActor(CommitteeLetterActions.VISION_TEXT_NAME), "the question is shown");
            assertNull(shown[0].findActor(CommitteeLetterActions.DONE_NAME));
            press((Button) shown[0].findActor(CommitteeLetterActions.VISION_NAME + q.id() + "-a"));
        }
        assertNotNull(shown[0].findActor(CommitteeLetterActions.DONE_NAME), "the stated vision is shown");
        assertEquals(java.util.List.of("lower", "fair"), VisionQuiz.stated(game, bodyId));
    }

    @Test
    void theQuestionnaireFitsAt1280x720() {
        run(1280, 720);
    }

    @Test
    void theQuestionnaireFitsAt960x540() {
        run(960, 540);
    }
}
