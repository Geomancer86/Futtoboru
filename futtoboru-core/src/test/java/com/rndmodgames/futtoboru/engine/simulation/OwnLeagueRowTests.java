package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-NAC67-E (D31): a club's table row counts only its own league's matches. A Racing (Cordoba) 1967 career stopped on
 * 13 June: the Liga Cordobesa row held a Torneo Regional group match (a league match of another competition) that the
 * league's played matches did not. A split year's tournaments (the Metropolitano, the Nacional) are the Primera's own;
 * an interior club's Nacional match is not its provincial league's.
 */
class OwnLeagueRowTests {

    private final SaveGame game = new SaveGame();
    private long nextId = 1;

    private Club club(String name) {
        Club c = new Club(name);
        c.setId(nextId++);
        game.getAllClubs().add(c);
        return c;
    }

    private League league(String dataId, Club... clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(dataId);
        l.setDataId(dataId);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        record(dataId);
        return l;
    }

    private Competition record(String dataId) {
        Competition c = new Competition();
        c.setId(nextId++);
        c.setName(dataId);
        c.setDataId(dataId);
        c.setCompetitionType(Competition.COMPETITION_LEAGUE);
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        game.getAllLeagues().add(c);
        return c;
    }

    private static Match match(Club home, Club away, Long competition) {
        Match m = new Match();
        m.setId((long) (home.getId() * 100 + away.getId()));
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setCompetitionId(competition);
        m.setMatchDateTime(LocalDateTime.of(1967, 6, 11, 15, 0));
        return m;
    }

    @Test
    void aRegionalGroupMatchIsNotTheProvincialLeaguesButItsOwnLeagueMatchIs() {
        Club racing = club("Racing");
        Club talleres = club("Talleres");
        Club tucuman = club("San Martin");
        League cordobesa = league("liga-test-cordobesa", racing, talleres);
        league("liga-test-tucumana", tucuman);
        Competition regional = record("torneo-test-regional");
        Long liga = com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(game, cordobesa);

        assertTrue(MatchResultRecorder.countsInRow(game, match(racing, talleres, liga), racing), "its league's match");
        assertFalse(MatchResultRecorder.countsInRow(game, match(tucuman, racing, regional.getId()), racing),
                "a Regional match against a club of another league");
        assertFalse(MatchResultRecorder.countsInRow(game, match(racing, talleres, regional.getId()), talleres),
                "a Regional match between two clubs of the same league");
        assertTrue(MatchResultRecorder.countsInRow(game, match(racing, talleres, null), racing),
                "a match saved before ALL-01a (no competition id) counts as before");
    }

    @Test
    void theNacionalIsThePrimerasOwnButNotAnInteriorClubs() {
        Club boca = club("Boca");
        Club river = club("River");
        Club mendoza = club("San Martin (Mendoza)");
        league(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, boca, river);
        league("liga-test-mendocina", mendoza);
        String nacionalId = com.rndmodgames.futtoboru.engine.season.SplitYear
                .nacionalId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967);
        Competition nacional = record(nacionalId);
        Competition metro = record(com.rndmodgames.futtoboru.engine.season.SplitYear
                .metroId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967));

        assertTrue(MatchResultRecorder.countsInRow(game, match(boca, river, metro.getId()), boca), "the Metropolitano");
        Match interior = match(mendoza, boca, nacional.getId());
        assertTrue(MatchResultRecorder.countsInRow(game, interior, boca), "the Nacional in the Primera's row");
        assertFalse(MatchResultRecorder.countsInRow(game, interior, mendoza), "not in the Liga Mendocina's row");
    }
}
