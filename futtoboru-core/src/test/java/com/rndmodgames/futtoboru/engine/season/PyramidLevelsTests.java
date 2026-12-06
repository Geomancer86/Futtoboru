package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * C2-05a (D73, COMPETITIONS_V2 §3): {@link Leagues#levelOf}, {@link Leagues#mayApplyFrom} and
 * {@link Leagues#inPyramid} read {@code pyramids.json} (England's {@code england-fl}, C2-03): levels are per pyramid,
 * applications never cross pyramids, and a league outside every pyramid keeps its own level.
 */
class PyramidLevelsTests {

    private final SaveGame game = new SaveGame();
    private long nextId = 1;

    private Club club(String name) {
        Club c = new Club(name);
        c.setId(nextId++);
        game.getAllClubs().add(c);
        return c;
    }

    private League league(String dataId, Integer level, Club... clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(dataId);
        l.setDataId(dataId);
        l.setLevel(level);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        return l;
    }

    @Test
    void theDataNamesEnglandsDivisionsAndTheirLevels() {
        assertEquals(Leagues.ENGLAND_FL, Pyramids.ofDivision(Leagues.FOOTBALL_LEAGUE));
        assertEquals(Leagues.ENGLAND_FL, Pyramids.ofDivision(SecondDivision.DATA_ID));
        assertEquals(Leagues.ENGLAND_FL, Pyramids.ofDivision("football-league-third-north"));
        assertNull(Pyramids.ofDivision("football-alliance"), "the Alliance is a feeder, not a division");
        assertEquals("scotland-sl", Pyramids.ofDivision("scottish-league"), "C2-17: its own pyramid");
        assertEquals(List.of(Leagues.FOOTBALL_LEAGUE), Pyramids.tops(Leagues.ENGLAND_FL));
        assertEquals(Integer.valueOf(2), Leagues.pyramidLevel(SecondDivision.DATA_ID));
        assertEquals(Integer.valueOf(3), Leagues.pyramidLevel("football-league-third-south"));
        assertTrue(Pyramids.isFeeder(Leagues.ENGLAND_FL, "football-alliance"));
        assertFalse(Pyramids.isFeeder(Leagues.ENGLAND_FL, "scottish-league"));
    }

    @Test
    void levelOfReadsThePyramidThenTheLeaguesOwnLevel() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, null);
        League second = league(SecondDivision.DATA_ID, null);
        League north = league("football-league-third-north", null);
        League alliance = league("football-alliance", 3);
        League scottish = league("scottish-league", 1);
        League bare = league("some-friendly-league", null);

        assertEquals(1, Leagues.levelOf(game, fl));
        assertEquals(2, Leagues.levelOf(game, second), "from the pyramid, no stored level needed");
        assertEquals(3, Leagues.levelOf(game, north));
        assertEquals(3, Leagues.levelOf(game, alliance), "outside every pyramid: its own level");
        assertEquals(1, Leagues.levelOf(game, scottish), "the top of its own league, not England's level 2");
        assertEquals(2, Leagues.levelOf(game, bare), "no pyramid, no level: 2 as before");
    }

    @Test
    void anOldSavesLeagueWithoutIdIsTheTopOfEnglandsPyramid() {
        League first = league(null, null, club("Preston"));
        assertSame(first, Leagues.topOf(game, Leagues.ENGLAND_FL));
        assertEquals(Leagues.ENGLAND_FL, Leagues.pyramidOf(game, first));
        assertEquals(1, Leagues.levelOf(game, first));
        Leagues.fillPyramids(game);
        assertEquals(Leagues.ENGLAND_FL, first.getPyramidId(), "a loaded save stores it");
    }

    @Test
    void inPyramidAsksAnyDivisionOfThePyramid() {
        Club preston = club("Preston");
        Club darwen = club("Darwen");
        Club bootle = club("Bootle");
        Club rangers = club("Rangers");
        league(Leagues.FOOTBALL_LEAGUE, null, preston);
        league(SecondDivision.DATA_ID, 2, darwen);
        league("football-alliance", 3, bootle);
        league("scottish-league", 1, rangers);

        assertTrue(Leagues.inPyramid(game, preston, Leagues.ENGLAND_FL));
        assertTrue(Leagues.inPyramid(game, darwen, Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(game, bootle, Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(game, rangers, Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(game, club("Leagueless"), Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(game, preston, null));
        assertTrue(Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), preston));
        assertFalse(Leagues.lists(Leagues.topOf(game, Leagues.ENGLAND_FL), darwen), "the top level only");
    }

    @Test
    void mayApplyFromComparesOnePyramidOrAFeederNeverAcrossPyramids() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, null);
        League second = league(SecondDivision.DATA_ID, 2);
        League third = league("football-league-third", 3);
        League alliance = league("football-alliance", 3);
        League scottish = league("scottish-league", 1);
        League argentine = league("argentine-primera-division", 5); // a made-up deep level: still no

        assertTrue(Leagues.mayApplyFrom(game, null, fl), "a club in no league may apply");
        assertTrue(Leagues.mayApplyFrom(game, second, fl));
        assertTrue(Leagues.mayApplyFrom(game, third, second));
        assertFalse(Leagues.mayApplyFrom(game, fl, second), "not downwards");
        assertFalse(Leagues.mayApplyFrom(game, second, second), "not to its own league");
        assertTrue(Leagues.mayApplyFrom(game, alliance, second), "the Alliance is England's feeder");
        assertTrue(Leagues.mayApplyFrom(game, alliance, fl));
        assertFalse(Leagues.mayApplyFrom(game, argentine, second), "an Argentine club does not outrank an English one");
        assertFalse(Leagues.mayApplyFrom(game, scottish, second));
        assertFalse(Leagues.mayApplyFrom(game, second, alliance), "a League club does not apply to the Alliance");
        assertFalse(Leagues.mayApplyFrom(game, alliance, scottish), "C2-17: the Scottish League is its own pyramid");
        League bare = league("some-friendly-league", 1);
        assertTrue(Leagues.mayApplyFrom(game, alliance, bare), "two leagues outside every pyramid: by level, as before");
    }
}
