package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;

/** GP-08a: scorers, the six-match form strip and the crowd figures counted from played fixtures. */
class LeagueStatsDataTest {

    static final LocalDate TODAY = LocalDate.of(1888, 12, 1);

    static Club club(long id, String name, long playerId, String last) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setPlayedMatches(new ArrayList<>());
        Person person = new Person();
        person.setId(playerId);
        person.setName("Joe");
        person.setLastname(last);
        Player p = new Player();
        p.setId(playerId);
        p.setPerson(person);
        c.getPlayers().add(p);
        return c;
    }

    static void play(long id, int day, Club h, Club a, int hg, int ag, int crowd, List<Long> homeScorers) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(h.getId());
        m.setAwayClubId(a.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setIsPlayed(true);
        m.setAttendance(crowd);
        m.setHomeScorerIds(new ArrayList<>(homeScorers));
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(day));
        h.getPlayedMatches().add(m);
        a.getPlayedMatches().add(m);
    }

    @Test
    void countsScorersFormAndCrowds() {
        Club a = club(1, "Alpha", 101, "Adams");
        Club b = club(2, "Beta", 201, "Brown");
        League l = new League();
        l.setLeagueClubs(new ArrayList<>(List.of(a, b)));
        for (int i = 0; i < 8; i++) { // Alpha wins at home, Beta wins at home, alternately
            if (i % 2 == 0) {
                play(10 + i, i * 7, a, b, 2, 0, 4000 + 1000 * (i / 2), List.of(101L, 101L));
            } else {
                play(10 + i, i * 7, b, a, 1, 0, 2000, List.of(201L));
            }
        }
        LeagueStatsData.Stats s = LeagueStatsData.of(l, TODAY);
        assertEquals("Joe Adams", s.scorers().get(0).name());
        assertEquals(8, s.scorers().get(0).goals());
        assertEquals(4, s.scorers().get(1).goals());
        assertEquals(6, s.form().get(0).results().size(), "the strip is the last six");
        assertEquals(List.of('W', 'L', 'W', 'L', 'W', 'L'), s.form().get(0).results());
        LeagueStatsData.Crowd alpha = s.crowds().get(0);
        assertEquals("Alpha", alpha.club().getName());
        assertEquals(5500, alpha.average());
        assertEquals(7000, alpha.highest());
        assertEquals(4000, alpha.lowest());
        assertFalse(s.hasDiscipline(), "no match counted fouls");
    }
}
