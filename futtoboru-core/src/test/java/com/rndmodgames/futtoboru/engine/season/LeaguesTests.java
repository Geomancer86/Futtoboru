package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ALL-01a: league data ids, the Football League by id, the one-league rule and the player's league (pure, no
 * database: every league here is declared by its own id or its game competition).
 */
class LeaguesTests {

    private final SaveGame game = new SaveGame();
    private long nextId = 1;

    private Club club(String name) {
        Club c = new Club(name);
        c.setId(nextId++);
        game.getAllClubs().add(c);
        return c;
    }

    private League league(String name, String dataId, Club... clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(name);
        l.setDataId(dataId);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        return l;
    }

    private Competition competition(String name, String dataId) {
        Competition c = new Competition();
        c.setId(nextId++);
        c.setName(name);
        c.setDataId(dataId);
        c.setCompetitionType(Competition.COMPETITION_LEAGUE);
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        game.getAllLeagues().add(c);
        return c;
    }

    @Test
    void theFootballLeagueIsFoundByIdNotByPlace() {
        League alliance = league("Football Alliance", "football-alliance", club("Bootle"));
        League fl = league("The Football League", Leagues.FOOTBALL_LEAGUE, club("Preston"));

        assertSame(fl, Leagues.topOf(game, Leagues.ENGLAND_FL), "by id, though it is not the first league");
        assertSame(alliance, Leagues.byDataId(game, "football-alliance"));
        assertTrue(Leagues.isTopOf(game, fl, Leagues.ENGLAND_FL));
        assertFalse(Leagues.isTopOf(game, alliance, Leagues.ENGLAND_FL));
        assertEquals("football-alliance", Leagues.dataIdOf(game, alliance));
    }

    @Test
    void anOldLeagueWithoutAnIdIsMatchedByItsCompetitionElseItIsTheFootballLeague() {
        Competition record = competition("The Football League", Leagues.FOOTBALL_LEAGUE);
        League named = league("The Football League", null, club("Preston"));
        assertEquals(Leagues.FOOTBALL_LEAGUE, Leagues.declaredIdOf(game, named), "by the game's competition name");
        assertSame(named, Leagues.topOf(game, Leagues.ENGLAND_FL));
        assertSame(record, Leagues.competitionOf(game, named));
        assertEquals(record.getId(), Leagues.competitionIdOf(game, named));

        SaveGame old = new SaveGame(); // a save of one league with neither an id nor a matching competition
        old.setMainAuthority(new Authority());
        League only = new League();
        only.setLeagueClubs(new ArrayList<>());
        old.getMainAuthority().getLeagues().add(only);
        assertSame(only, Leagues.topOf(old, Leagues.ENGLAND_FL), "the first league of an old save is the Football League");
        assertSame(only, Leagues.ofMatchCompetition(old, null), "a match without a competition id is the League's");
        assertNull(Leagues.topOf(new SaveGame(), Leagues.ENGLAND_FL), "none before it is founded");
    }

    @Test
    void aClubIsInOneLeagueAtATime() {
        Club stoke = club("Stoke");
        League fl = league("The Football League", Leagues.FOOTBALL_LEAGUE, stoke, club("Preston"));
        League alliance = league("Football Alliance", "football-alliance", club("Bootle"));
        stoke.setCurrentLeague(fl);

        Leagues.join(game, alliance, stoke);
        assertFalse(Leagues.lists(fl, stoke), "joining the Alliance takes Stoke out of the League");
        assertTrue(Leagues.lists(alliance, stoke));
        assertSame(alliance, stoke.getCurrentLeague());
        assertSame(alliance, Leagues.of(game, stoke));
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());

        Leagues.join(game, alliance, stoke); // twice: listed once
        assertEquals(2, alliance.getLeagueClubs().size());

        fl.getLeagueClubs().add(stoke); // a broken world: the check names it
        assertEquals(List.of(stoke), Leagues.inTwoLeagues(game));

        Leagues.leave(alliance, stoke);
        assertNull(stoke.getCurrentLeague());
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());
    }

    @Test
    void aClubOfAnotherLeagueIsNotALeagueClub() {
        Club preston = club("Preston");
        Club bootle = club("Bootle");
        Club outsider = club("Halliwell");
        league("Football Alliance", "football-alliance", bootle);
        league("The Football League", Leagues.FOOTBALL_LEAGUE, preston);

        assertTrue(ContractManager.isLeagueClub(game, preston));
        assertFalse(ContractManager.isLeagueClub(game, bootle), "an Alliance club is not in the Football League");
        assertFalse(ContractManager.isLeagueClub(game, outsider));
        assertTrue(Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), preston));
        assertTrue(Leagues.formed(game, Leagues.ENGLAND_FL));
    }

    @Test
    void thePlayersLeagueGetsTheSeasonLetters() {
        Club preston = club("Preston");
        Club bootle = club("Bootle");
        Club outsider = club("Halliwell");
        League alliance = league("Football Alliance", "football-alliance", bootle);
        League fl = league("The Football League", Leagues.FOOTBALL_LEAGUE, preston);
        Person owner = new Person();
        owner.setId(nextId++);
        game.setOwner(owner);

        owner.setCurrentClubId(preston.getId());
        assertTrue(Leagues.isPlayersLeague(game, fl));
        assertFalse(Leagues.isPlayersLeague(game, alliance));

        owner.setCurrentClubId(bootle.getId());
        assertFalse(Leagues.isPlayersLeague(game, fl));
        assertTrue(Leagues.isPlayersLeague(game, alliance));

        owner.setCurrentClubId(outsider.getId()); // a club in no league follows the Football League, as before
        assertTrue(Leagues.isPlayersLeague(game, fl));
        assertFalse(Leagues.isPlayersLeague(game, alliance));
    }

    @Test
    void prizesFallBackToTheLeaguesEstimate() {
        Leagues.Prizes p = Leagues.prizesOf(null, "a-league-without-a-record", new BigDecimal("500"),
                new BigDecimal("250"));
        assertEquals(new BigDecimal("500"), p.champion());
        assertEquals(new BigDecimal("250"), p.runnerUp());
        // ALL-01c: the Alliance's rule file gives no money (a flag)
        Leagues.Prizes a = Leagues.prizesOf(null, "football-alliance", new BigDecimal("500"), new BigDecimal("250"));
        assertEquals(0, a.champion().signum());
    }
}
