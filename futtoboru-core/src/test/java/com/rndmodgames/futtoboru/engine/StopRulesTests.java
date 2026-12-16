package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.StopRule;
import com.rndmodgames.futtoboru.system.SaveGame;

/** DESK-01d: a stop rule switched off lets that kind of letter pass a "Continue to next event" run. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class StopRulesTests extends BaseTest {

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
    }

    private Message letter(SaveGame game, String type) {
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setTitle(type);
        m.setMessageType(type);
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, game.getGameDate().toLocalDate().plusDays(7));
        application.getGameEngine().getMessageManager().deliverMessage(m);
        return m;
    }

    @Test
    void lettersFallUnderTheirRule() {
        Message m = new Message();
        m.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        assertEquals(StopRule.FIXTURES, GameOptions.kindOf(m));
        m.setMessageType(InjuryManager.MSG_INJURY);
        assertEquals(StopRule.INJURIES, GameOptions.kindOf(m));
        m.setMessageType("JOB_OFFER");
        assertNull(GameOptions.kindOf(m));
        m.setMessageType(InjuryManager.MSG_INJURY);
        m.setIsMandatory(true);
        assertNull(GameOptions.kindOf(m), "a mandatory letter always stops");
    }

    @Test
    void aRuleSwitchedOffDoesNotStopTheRun() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDate.of(1888, 9, 3).atStartOfDay());
        Set<Object> baseline = application.getGameEngine().attentionSnapshot();
        Message hurt = letter(game, InjuryManager.MSG_INJURY);

        AutoAdvanceStop stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertNotNull(stop);
        assertSame(hurt, stop.letter());

        GameOptions.setStop(StopRule.INJURIES, false);
        assertFalse(GameOptions.stops(hurt));
        stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertTrue(stop == null || stop.letter() != hurt, String.valueOf(stop));
    }

    @Test
    void anotherRuleStillStops() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDate.of(1888, 9, 3).atStartOfDay());
        Set<Object> baseline = application.getGameEngine().attentionSnapshot();
        GameOptions.setStop(StopRule.INJURIES, false);
        Message other = letter(game, "TEST_OTHER");
        AutoAdvanceStop stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertNotNull(stop);
        assertSame(other, stop.letter());
    }

    @Test
    void showFiguresIsOffByDefault() {
        assertFalse(GameOptions.showFigures());
        GameOptions.setShowFigures(true);
        assertTrue(GameOptions.showFigures());
    }
}
