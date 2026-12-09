package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.system.SaveGame;

/** PT-FIX-RECRUIT: when "Offer a trial" is on, and the reason when it is off. */
class TrialEnablementTests {

    private static final LocalDateTime NOW = LocalDateTime.of(1888, 9, 1, 0, 0);

    private static Player man(long id) {
        Player p = new Player();
        p.setId(id);
        return p;
    }

    private static Club club() {
        Club c = new Club();
        c.setId(1L);
        return c;
    }

    private static Match friendly(Club c, long id, int inDays) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(c.getId());
        m.setAwayClubId(2L);
        m.setMatchDateTime(NOW.plusDays(inDays));
        c.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void offAndWhyWithNoFriendly() {
        assertEquals("trial_none", Trials.whyNot(new SaveGame(), club(), man(9), NOW));
    }

    @Test
    void onWithAFriendlyInThreeWeeks() {
        Club c = club();
        friendly(c, 100, 21);
        assertNull(Trials.whyNot(new SaveGame(), c, man(9), NOW), "within the four weeks");
    }

    @Test
    void offWhenTheFriendlyIsTooFarOrAlreadyHasATrialist() {
        Club c = club();
        SaveGame g = new SaveGame();
        friendly(c, 100, Trials.WINDOW_DAYS + 3);
        assertEquals("trial_none", Trials.whyNot(g, c, man(9), NOW));
        Match near = friendly(c, 101, 5);
        assertNull(Trials.whyNot(g, c, man(9), NOW));
        g.getTrials().add(new Trial(c.getId(), 8L, near.getId(), near.getMatchDateTime(), NOW));
        assertEquals("trial_taken", Trials.whyNot(g, c, man(9), NOW));
    }

    @Test
    void offForOneOfOurOwnMen() {
        Club c = club();
        Player own = man(7);
        c.getPlayers().add(own);
        friendly(c, 100, 3);
        assertEquals("trial_own_man", Trials.whyNot(new SaveGame(), c, own, NOW));
    }
}
