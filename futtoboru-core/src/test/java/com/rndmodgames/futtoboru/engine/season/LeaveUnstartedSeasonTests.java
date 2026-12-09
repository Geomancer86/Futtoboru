package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-L1892 (D31): seed 1888, the Alliance met and drew up 1893-94 on 25 April with twelve clubs; the Second Division
 * elected one of them in May; the Alliance listed eleven while its 1893-94 season still seated (and fixtured) twelve.
 */
class LeaveUnstartedSeasonTests {

    private final SaveGame game = new SaveGame();
    private long nextId = 1;

    private Club club(String name) {
        Club c = new Club(name);
        c.setId(nextId++);
        game.getAllClubs().add(c);
        return c;
    }

    private League league(String name, Club... clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(name);
        l.setDataId("test-" + name);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        l.setEditions(new ArrayList<>());
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        return l;
    }

    private CompetitionEdition edition(League l, Club... clubs) {
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(nextId++);
        List<Long> ids = new ArrayList<>();
        for (Club c : clubs) {
            ids.add(c.getId());
        }
        ed.setParticipantClubsIds(ids);
        ed.setParticipantClubs(ids.size());
        l.getEditions().add(ed);
        return ed;
    }

    private Match fixture(CompetitionEdition ed, Club home, Club away, boolean played) {
        Match m = new Match();
        m.setId(nextId++);
        m.setCompetitionEditionId(ed.getId());
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setIsPlayed(played);
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void aClubElectedAwayAfterItsOldLeagueDrewUpNextSeasonIsStruckFromIt() {
        Club stoke = club("Stoke");
        Club crewe = club("Crewe");
        Club forest = club("Forest");
        League alliance = league("alliance", stoke, crewe, forest);
        League second = league("second");
        CompetitionEdition next = edition(alliance, stoke, crewe, forest);
        fixture(next, stoke, crewe, false);
        Match kept = fixture(next, crewe, forest, false);

        Leagues.join(game, second, stoke);

        assertEquals(alliance.getLeagueClubs().size(), next.getParticipantClubsIds().size(),
                "the league and its season seat the same clubs");
        assertFalse(next.getParticipantClubsIds().contains(stoke.getId()));
        assertEquals(2, next.getParticipantClubs());
        assertTrue(stoke.getScheduledMatches().isEmpty(), "no fixture left in the old league");
        assertEquals(List.of(kept), crewe.getScheduledMatches(), "the others keep their own fixtures");
    }

    @Test
    void aSeasonTheClubHasPlayedInKeepsItsRecord() {
        Club stoke = club("Stoke");
        Club crewe = club("Crewe");
        League alliance = league("alliance", stoke, crewe);
        League second = league("second");
        CompetitionEdition running = edition(alliance, stoke, crewe);
        fixture(running, stoke, crewe, true);

        Leagues.join(game, second, stoke);

        assertTrue(running.getParticipantClubsIds().contains(stoke.getId()), "a played season stands");
        assertEquals(1, crewe.getScheduledMatches().size());
    }
}
