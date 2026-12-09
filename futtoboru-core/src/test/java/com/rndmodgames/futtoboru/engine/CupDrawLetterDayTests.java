package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;

/**
 * FIX-DRAW (INV-01, seed 1888, 7 Jan 1889): the cup drawn on its calendar day scheduled its mandatory letter for the
 * next day, while Continue already stopped on "Draw" for any scheduled draw letter: a Draw with nothing in the inbox
 * to open. The letter arrives on the draw day, so the Draw always has a letter to open.
 */
class CupDrawLetterDayTests extends BaseTest {

    @Test
    void theCupDrawLetterArrivesOnTheDrawDay() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        world.game.setGameDate(LocalDateTime.of(1888, 5, 1, 12, 0));
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        cup.edition.setName("1888-89 Test Cup");
        cup.edition.setChampionsId(world.club(0).getId());
        world.game.setGameDate(LocalDateTime.of(1889, 10, 5, 4, 0));
        world.authorityManager.checkCompetitionsSchedule(); // the 1889-90 edition opens, undrawn

        LocalDateTime drawDay = LocalDateTime.of(1890, 1, 6, 4, 0);
        world.game.setGameDate(drawDay);
        world.authorityManager.checkCompetitionsSchedule();

        int inInbox = 0;
        for (Message m : world.game.getAllMessages()) {
            if ("CUP_DRAW".equals(m.getMessageType()) && Boolean.TRUE.equals(m.getIsMandatory())
                    && !Boolean.TRUE.equals(m.getIsRead())) {
                inInbox++;
            }
        }
        assertEquals(1, inInbox, "the draw letter is in the inbox on the draw day");
        if (world.game.getScheduledMessages() != null) {
            for (Message m : world.game.getScheduledMessages()) {
                if ("CUP_DRAW".equals(m.getMessageType())) {
                    LocalDate due = m.getScheduledDate().toLocalDate();
                    assertTrue(!due.isAfter(drawDay.toLocalDate()), "a draw letter waits until " + due);
                }
            }
        }
        assertEquals(FuttoboruGameEngine.DRAW_ACTION, world.engine.getNextGameAction(), "Continue stops on the Draw");
    }
}
