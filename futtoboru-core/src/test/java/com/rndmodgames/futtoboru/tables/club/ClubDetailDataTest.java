package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.data.GameData;

/** F-18: the facts behind the club front page. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ClubDetailDataTest {

    private static Club club(long id, String name) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setMatchesPlayed(0);
        c.setMatchesWon(0);
        c.setMatchesDrawn(0);
        c.setMatchesLost(0);
        c.setGoalsScored(0);
        c.setGoalsConceded(0);
        c.setPoints(0);
        c.setPlayedMatches(new ArrayList<>());
        return c;
    }

    private static Player player(long id, String last) {
        Person person = new Person();
        person.setId(id);
        person.setLastname(last);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    private static void play(Club own, Club other, boolean home, int day, int mine, int theirs) {
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home ? own.getId() : other.getId());
        m.setAwayClubId(home ? other.getId() : own.getId());
        m.setHomeGoals(home ? mine : theirs);
        m.setAwayGoals(home ? theirs : mine);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(day));
        own.getPlayedMatches().add(m);
        other.getPlayedMatches().add(m);
    }

    @Test
    void stripResultsAndPositionOfAScriptedClub() {
        Club own = club(1, "Aston");
        Club other = club(2, "Bolton");
        play(own, other, true, 0, 2, 0);
        play(own, other, false, 7, 1, 1);
        play(own, other, true, 14, 0, 3);
        Player a = player(10, "A");
        Player b = player(11, "B");
        Player c = player(12, "C");
        own.setPlayers(new ArrayList<>(List.of(a, b, c)));
        Map<Long, Integer> tier = Map.of(10L, 1, 11L, 4, 12L, 4);
        League league = new League();
        league.setLeagueClubs(new ArrayList<>(List.of(own, other)));
        own.setCurrentLeague(league);
        own.setMatchesPlayed(3); // ENGREV-19: no place before a match has been played

        ClubDetailData d = ClubDetailData.of(own, p -> tier.get(p.getId()), id -> id == 2 ? other : own, id -> null, null);

        assertEquals(List.of(11L, 12L, 10L), d.strip.stream().map(Player::getId).toList()); // tier desc, then id
        assertEquals(List.of('L', 'D', 'W'), d.results.stream().map(ClubDetailData.Result::outcome).toList()); // latest first
        assertEquals("Bolton", d.results.get(0).opponent());
        assertEquals(0, d.results.get(0).goalsFor());
        assertEquals(3, d.results.get(0).goalsAgainst());
        assertEquals(2, d.leagueSize);
        assertTrue(d.position >= 1 && d.position <= 2);
        assertTrue(d.legends.isEmpty()); // no data given
    }

    @Test
    void legendsAreOrderedByFanTier() {
        Club preston = club(1, "Preston");
        preston.setDataId("preston-north-end");
        List<ClubDetailData.Legend> legends = ClubDetailData.legends(preston, GameData.loadDefault());
        assertTrue(legends.size() > 1);
        assertEquals("fred-dewhurst-1863", legends.stream().filter(l -> l.tier() == 4).findFirst().orElseThrow().personDataId());
        for (int i = 1; i < legends.size(); i++) {
            assertTrue(legends.get(i - 1).tier() >= legends.get(i).tier());
        }
    }
}
