package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.history.SeasonHistory;

/**
 * GD-PACK: the season-pack fields of VAL-03 / SJ-89 / SJ-91 that core doesn't ship yet (D42): cup edition
 * {@code format}, a season's {@code history.json}, squad {@code moves} and the {@code football-league-second}
 * competition, loaded from the staged 1890-91 and 1892-93 files copied into test resources.
 */
@Tag("slow")
class GdPackTests {

    private static GameData data;

    @BeforeAll
    static void load() {
        data = StagedPackFixture.load("1890-91", "1892-93");
    }

    @Test
    void stagedSeasonsLoadWithoutErrors() {
        assertTrue(data.getReport().getErrors().isEmpty(), String.valueOf(data.getReport().getErrors()));
        assertNotNull(data.get(GameData.SEASON, "1892-93"));
        assertEquals(3, data.get(GameData.SEASON, "1892-93").children().size(), "First, Second, FA Cup");
    }

    @Test
    void cupFormatIsParsedAndAbsentIsNull() {
        CupFormat f = data.cupFormat(data.get(GameData.EDITION, "fa-cup-1890-91"));
        assertNotNull(f);
        assertEquals(4, f.qualifyingRounds());
        assertEquals(32, f.properClubs());
        assertEquals("previous-run", f.exemptRule());
        assertEquals("R2", f.exemptRound());
        assertTrue(f.plusLeague());
        assertEquals(22, f.exemptCount());
        assertEquals("placeholder", f.confidence());
        assertNull(data.cupFormat(data.get(GameData.EDITION, "football-league-1892-93")), "a League has none");
        assertNull(data.cupFormat(data.get(GameData.EDITION, "fa-cup-1888-89")), "core's cup has none");
        assertNull(data.cupFormat(null));
    }

    @Test
    void secondDivisionLoadsAsALeagueCompetition() {
        DataRecord c = data.get(GameData.COMPETITION, "football-league-second");
        assertNotNull(c);
        assertEquals("LEAGUE", c.str("type"));
        DataRecord e = data.get(GameData.EDITION, "football-league-second-1892-93");
        assertNotNull(e);
        assertEquals("football-league-second", e.ref("competition"));
        assertEquals(12, e.refs("participants").size());
    }

    @Test
    void historyLoadsAsReferenceRecords() {
        List<SeasonHistory> h = SeasonHistory.of(data, "1892-93");
        assertFalse(h.isEmpty());
        assertTrue(h.stream().anyMatch(x -> x.id().equals("history-league-table-1892-93-first")));
        assertEquals(3, SeasonHistory.testMatches(data, "1892-93").size());
        assertTrue(SeasonHistory.of(data, "1888-89").isEmpty(), "a season without history.json has none");
    }

    @Test
    void adjustmentHasEditionAndSignedPoints() {
        List<SeasonHistory> a = SeasonHistory.adjustments(data, "1890-91", "football-league-1890-91");
        assertEquals(1, a.size());
        assertEquals(-2, a.get(0).points());
        assertEquals(List.of("sunderland"), a.get(0).clubs());
        assertTrue(SeasonHistory.adjustments(data, "1890-91", "football-league-1892-93").isEmpty());
    }

    @Test
    void squadMovesPutTheManInBothSquads() {
        List<SquadMove> moves = data.squadMoves("1892-93");
        assertEquals(1, moves.size(), "declared in both squads, listed once");
        SquadMove m = moves.get(0);
        assertEquals("john-angus-1867", m.person());
        assertEquals("sunderland-albion", m.from());
        assertEquals("preston-north-end", m.to());
        assertEquals("1892-11", m.date());
        assertEquals(List.of("preston-north-end", "sunderland-albion"),
                data.squadClubsOf("john-angus-1867", "1892-93"));
        assertEquals(List.of("preston-north-end"), data.squadClubsOf("fred-dewhurst-1863", "1892-93"));
    }

    @Test
    void cupFormatOfTheSeasonIsLookedUpByCompetitionAndSeason() {
        CupFormat f = data.cupFormat("fa-cup", "1890-91");
        assertNotNull(f, "the staged edition's format reaches the rollover lookup");
        assertEquals(32, f.properClubs());
        assertNull(data.cupFormat("fa-cup", "1888-89"), "core's edition has none: the old draw");
        assertNull(data.cupFormat("fa-cup", "1999-00"));
        assertNull(data.cupFormat((String) null, "1890-91"));
    }

    @Test
    void levelFromTheCompetitionRecordWinsOverTheRuleFile() {
        assertEquals(2, data.competitionLevel("football-league-second"));
        assertNull(data.competitionLevel("fa-cup"));
        assertEquals(2, SecondDivision.level(data, 7), "data wins over a rule file's 7");
        assertEquals(7, SecondDivision.level(GameData.loadDefault(), 7), "core has no level: the rule file decides");
        assertEquals(7, SecondDivision.level(null, 7));
        assertEquals(2, SecondDivision.level(null, null));
    }

    @Test
    void sourcedMoveRegistersByDate() {
        SquadMove m = data.squadMoves("1892-93").get(0);
        List<SquadMove> mine = List.of(m);
        assertEquals("sunderland-albion", SquadMove.clubOn(mine, java.time.LocalDate.of(1892, 9, 1)));
        assertEquals("sunderland-albion", SquadMove.clubOn(mine, java.time.LocalDate.of(1892, 10, 31)));
        assertEquals("preston-north-end", SquadMove.clubOn(mine, java.time.LocalDate.of(1892, 11, 1)));
    }

    @Test
    void absentFieldsDefaultToNothingAndCoreLoadsUnchanged() {
        GameData core = GameData.loadDefault();
        assertTrue(core.getReport().getErrors().isEmpty());
        assertTrue(core.records("season_history", "1888-89").isEmpty()); // START-89 ships 1889-90 history
        assertTrue(core.squadMoves("1888-89").isEmpty());
        assertTrue(core.squadMoves((DataRecord) null).isEmpty());
        assertEquals(List.of("preston-north-end"), core.squadClubsOf("fred-dewhurst-1863", "1888-89"));
    }
}
