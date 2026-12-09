package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.SeasonFacts;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;

/** AN-01: the season page's facts: table, best gate, top scorer, the eleven most picked. */
public class SeasonPageTests {

    private static final LocalDateTime FROM = LocalDateTime.of(1888, 9, 1, 0, 0);
    private static final LocalDateTime TO = LocalDateTime.of(1889, 4, 28, 12, 0);

    private static Player man(Club club, long id, String name) {
        Person person = new Person();
        person.setId(1000 + id);
        person.setName(name);
        person.setLastname("Smith");
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        club.getPlayers().add(p);
        return p;
    }

    private static Match match(Club club, long id, int day, int type, boolean home, long[] sheetIds, long... scorers) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(type);
        m.setMatchDateTime(FROM.plusDays(day));
        m.setHomeClubId(home ? club.getId() : 99L);
        m.setAwayClubId(home ? 99L : club.getId());
        TeamSheet sheet = new TeamSheet();
        for (int s = 0; s < sheetIds.length; s++) {
            sheet.setPlayerId(s, sheetIds[s]);
        }
        List<Long> scored = new ArrayList<>();
        for (long s : scorers) {
            scored.add(s);
        }
        if (home) {
            m.setHomeSheet(sheet);
            m.setHomeScorerIds(scored);
        } else {
            m.setAwaySheet(sheet);
            m.setAwayScorerIds(scored);
        }
        club.getPlayedMatches().add(m);
        return m;
    }

    private static Club club() {
        Club club = new Club("Preston");
        club.setId(7L);
        for (long i = 1; i <= 13; i++) {
            man(club, i, "Man" + (char) ('A' + i));
        }
        return club;
    }

    @Test
    void bestGateTopScorerAndTheEleven() {
        Club club = club();
        long[] first = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };
        long[] second = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12 };
        match(club, 1, 10, Match.LEAGUE_MATCH, true, first, 1001 + 3, 1001 + 3);
        match(club, 2, 20, Match.LEAGUE_MATCH, false, second, 1001 + 4);
        match(club, 3, 30, Match.CUP_MATCH, true, second, 1001 + 4, 1001 + 4);
        match(club, 4, 40, Match.FRIENDLY_MATCH, true, new long[] { 13 }, 1001 + 13, 1001 + 13, 1001 + 13);
        match(club, 5, 400, Match.LEAGUE_MATCH, true, new long[] { 13 }, 1001 + 13); // another year
        club.addMatchIncome(new MatchIncome(1L, 7L, new BigDecimal(300), 4000, FROM.plusDays(10), Match.LEAGUE_MATCH));
        club.addMatchIncome(new MatchIncome(3L, 7L, new BigDecimal(500), 6500, FROM.plusDays(30), Match.CUP_MATCH));
        club.addMatchIncome(new MatchIncome(9L, 7L, new BigDecimal(900), 9000, FROM.minusDays(30), Match.LEAGUE_MATCH));

        SeasonFacts f = SeasonPage.facts(club, null, FROM, TO, null);

        assertEquals(6500, f.getBestGate());
        assertEquals(FROM.plusDays(30), f.getBestGateDate());
        assertEquals(3, f.getTopScorerGoals(), "one in the League, two in the cup; the friendly and next year do not count");
        assertEquals("ManF Smith", f.getTopScorer());
        assertEquals(SeasonPage.ELEVEN, f.getEleven().size());
        assertEquals(3, f.getEleven().get(0).getGames());
        assertTrue(f.getEleven().stream().noneMatch(p -> p.getName().startsWith("ManN")), "the friendly-only man is out");
        assertTrue(f.getEleven().stream().noneMatch(p -> p.getName().startsWith("ManL")), "one match is not enough for the eleven");
    }

    @Test
    void theTableKeepsTheFinalOrder() {
        Club club = club();
        LeagueStandingRow row = new LeagueStandingRow();
        List<LeagueStandingRow> table = new ArrayList<>();
        table.add(row);
        table.add(LeagueStandingRow.of(2, club));

        SeasonFacts f = SeasonPage.facts(club, table, FROM, TO, null);

        assertEquals(2, f.getTable().size());
        assertEquals(1, f.getTable().get(0).getPosition());
        assertEquals(2, f.getTable().get(1).getPosition());
    }

    @Test
    void aClubWithNoMatchHasAnEmptyPage() {
        SeasonFacts f = SeasonPage.facts(new Club("Nobody"), null, FROM, TO, null);
        assertNull(f.getBestGate());
        assertNull(f.getTopScorer());
        assertTrue(f.getEleven().isEmpty());
    }

    @Test
    void anOldRecordWithoutFactsHasNoPage() {
        Club club = club();
        SaveGame game = new SaveGame();
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(7L);
        r.setSeasonYear(1888);
        game.getAnnualMeetings().add(r);
        assertNull(SeasonPage.of(game, club, 1888));
        assertTrue(SeasonPage.years(game, club).isEmpty());

        r.setSeasonFacts(SeasonPage.facts(club, null, FROM, TO, game));
        assertEquals(List.of(1888), SeasonPage.years(game, club));
        assertEquals("Preston", SeasonPage.of(game, club, 1888).clubName);
    }
}
