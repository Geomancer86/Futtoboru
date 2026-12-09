package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.era.Council;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GB-3: a committee man answers an FA council question by its summed moves, through the buttons' own call. */
class CouncilScorerTests {

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1889, 9, 15, 4, 0));
        g.setGameDate(g.getGameStartDate());
        Club mine = new Club();
        mine.setId(1L);
        mine.setName("Ours");
        Club other = new Club();
        other.setId(2L);
        other.setName("Theirs");
        g.setAllClubs(new java.util.ArrayList<>(List.of(mine, other)));
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        g.getDelegateBook().put("office fa council", "1889");
        return g;
    }

    private static Message letter(String type) {
        Message m = new Message();
        m.setMessageType(type);
        m.setActionData("registration|1889|2");
        return m;
    }

    @Test
    void aCommitteeManAnswersTheCouncilsQuestion() {
        SaveGame g = game();
        CouncilScorer s = new CouncilScorer();
        Message m = letter(Council.FA.msgQuestion());
        assertTrue(s.handles(g, m));
        assertFalse(s.handles(g, letter(Committee.MSG_QUESTION)), "the League's questions are not this scorer's");
        assertEquals(1L, s.ownerClubId(g, m));

        InboxDelegate.Choice c = s.choose(g, g.getCurrentClub(), null, m, null);
        assertEquals("first", c.optionId(), "Fairness +6, Standing +1 sums best");
        assertEquals("council_q_registration_first", c.whyKey());
        assertTrue(c.score().seen());
        List<InboxDelegate.Weighed> w = s.weigh(g, g.getCurrentClub(), null, m, null, c);
        assertEquals(3, w.size());
        assertTrue(w.get(0).chosen());

        s.apply(g, g.getCurrentClub(), m, c, null, null);
        assertEquals("first", Council.FA.answer(g, 1889, "registration"));
        assertTrue(Council.FA.answered(g, m));
        assertEquals(56, Committee.reading(g, Committee.Index.FAIRNESS).points());
    }
}
