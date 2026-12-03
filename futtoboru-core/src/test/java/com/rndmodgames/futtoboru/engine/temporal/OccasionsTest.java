package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;

/** E-06: a ground opening is a club's first home match of the season its ground opened; nothing else is. */
class OccasionsTest {

    private static Club club(long id, Integer opened) {
        Club c = new Club();
        c.setId(id);
        Stadium s = new Stadium();
        s.setBuiltYear(opened);
        c.setStadium(s);
        return c;
    }

    private static Match match(long home, long away, int day) {
        Match m = new Match();
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(LocalDateTime.of(1892, 9, day, 15, 0));
        return m;
    }

    @Test
    void onlyTheFirstHomeMatchAtANewGroundIsMarked() {
        Club everton = club(1, 1892);
        Club preston = club(2, 1875);
        Club noYear = club(3, null);
        Match later = match(1, 2, 20);
        Match first = match(1, 3, 10);
        Match other = match(2, 1, 12);
        Match unknown = match(3, 2, 14);
        List<Match> all = List.of(later, first, other, unknown);
        int n = Occasions.stampGroundOpenings(all, id -> id == 1 ? everton : id == 2 ? preston : noYear, 1892);
        assertEquals(1, n);
        assertEquals(Occasions.GROUND_OPENING, first.getOccasion());
        assertNull(later.getOccasion());
        assertNull(other.getOccasion());
        assertNull(unknown.getOccasion());
        assertEquals(0, Occasions.stampGroundOpenings(all, id -> everton, 1893), "another season: nothing");
    }
}
