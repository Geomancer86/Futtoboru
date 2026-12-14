package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/** CUP65-01: the result letter of a tie settled in extra time says so (it said "X won" as after ninety minutes) */
class Cup65LetterTests extends BaseTest {

    private static Message letter(EngineTestWorld world, boolean extraTime) {
        Club home = world.clubs.get(0);
        Club away = world.clubs.get(1);
        Match m = new Match();
        m.setId(world.game.getIdAllocator().nextId());
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(2);
        m.setAwayGoals(1);
        m.setExtraTime(extraTime);
        m.setMatchDateTime(world.game.getGameDate());
        return world.engine.getMessageManager().createMatchResultMessage(m, home, away);
    }

    @Test
    void theLetterNamesExtraTime() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        assertTrue(letter(world, true).getPlainTextMessage().contains("after extra time"));
        assertFalse(letter(world, false).getPlainTextMessage().contains("after extra time"));
    }
}
