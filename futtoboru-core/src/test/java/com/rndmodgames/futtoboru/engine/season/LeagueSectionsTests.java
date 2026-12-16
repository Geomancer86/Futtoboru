package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;

/**
 * RS-01: a fictional division of seven clubs in two sections (four and three), all from a data edition's JSON:
 * fixtures only inside a section (home and away), two tables, and the play-off rule between the section winners
 * (a drawn play-off is replayed, the winner is champion).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
public class LeagueSectionsTests extends BaseTest {

    static final String DATA = "{ \"sections\": ["
            + " { \"id\": \"north\", \"name\": \"North Section\", \"clubs\": [\"c0\", \"c1\", \"c2\", \"c3\"] },"
            + " { \"id\": \"south\", \"name\": \"South Section\", \"clubs\": [\"c4\", \"c5\", \"c6\"] } ],"
            + " \"sectionOutcome\": { \"champion\": \"play-off\", \"confidence\": \"placeholder\" } }";

    public static final LocalDateTime START = LocalDateTime.of(1888, 9, 8, 0, 0);

    /** a world of seven clubs c0..c6 in one league whose season's edition holds the data's sections */
    public static EngineTestWorld world() {
        EngineTestWorld w = new EngineTestWorld(application, 7);
        w.league.setDataId("fictional-division");
        for (int i = 0; i < 7; i++) {
            w.club(i).setDataId("c" + i);
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setId(w.game.getIdAllocator().nextId());
        e.setName("Fictional Division");
        e.setStartDate(START);
        e.setEndDate(START.plusMonths(8));
        w.league.getEditions().add(e);
        JsonValue data = new JsonReader().parse(DATA);
        assertTrue(LeagueSections.attach(e, w.league, LeagueSections.parse(data.get("sections"),
                data.get("sectionOutcome"))), "the edition is in sections");
        return w;
    }

    @Test
    void aDivisionInSectionsPlaysEachSectionAsItsOwnTable() {
        EngineTestWorld w = world();
        List<Match> fixtures = new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, START,
                START.plusMonths(8));
        assertEquals(4 * 3 + 3 * 2, fixtures.size(), "home and away inside each section only");
        Set<Long> north = Set.of(w.club(0).getId(), w.club(1).getId(), w.club(2).getId(), w.club(3).getId());
        Set<String> pairs = new HashSet<>();
        for (Match m : fixtures) {
            assertEquals(north.contains(m.getHomeClubId()), north.contains(m.getAwayClubId()),
                    "no match between the sections");
            assertTrue(pairs.add(m.getHomeClubId() + "-" + m.getAwayClubId()), "each pair once each way");
            assertNotNull(m.getMatchDateTime());
        }
        Set<String> clubDays = new HashSet<>();
        for (Match m : fixtures) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            assertTrue(clubDays.add(m.getHomeClubId() + "@" + d) && clubDays.add(m.getAwayClubId() + "@" + d),
                    "no club twice on one day");
        }
        assertEquals(6, w.club(0).getScheduledMatches().size());
        assertEquals(4, w.club(4).getScheduledMatches().size());

        w.game.setGameDate(START.plusDays(1));
        List<LeagueTableData.Section> tables = LeagueTableData.sections(w.league, null, w.game.getGameDate());
        assertEquals(2, tables.size(), "two tables");
        assertEquals("North Section", tables.get(0).name());
        assertEquals(4, tables.get(0).rows().size());
        assertEquals("South Section", tables.get(1).name());
        assertEquals(3, tables.get(1).rows().size());
        assertEquals(1, tables.get(1).rows().get(0).position(), "positions count inside the section");
    }

    @Test
    void theSectionWinnersPlayOffForTheTitle() {
        EngineTestWorld w = world();
        LeagueStandingsManager manager = new LeagueStandingsManager();
        w.game.setGameDate(START.plusMonths(7));
        // every club has played its section's round robin: c1 tops the north, c5 the south
        int[] points = { 4, 9, 3, 2, 1, 7, 3 };
        for (int i = 0; i < 7; i++) {
            Club c = w.club(i);
            c.setMatchesPlayed(i < 4 ? 6 : 4);
            c.setPoints(points[i]);
        }
        assertTrue(manager.isLeagueComplete(w.league, w.game.getGameDate()), "both sections are played out");
        assertTrue(LeagueSections.waitsForPlayOff(w.game, w.league, manager), "the season waits for its play-off");
        CompetitionEdition e = w.league.getEditions().get(0);
        Long first = e.getSectionPlayOffMatchId();
        Match playOff = w.club(1).getScheduledMatches().get(w.club(1).getScheduledMatches().size() - 1);
        assertEquals(first, playOff.getId());
        assertEquals(w.club(1).getId(), playOff.getHomeClubId());
        assertEquals(w.club(5).getId(), playOff.getAwayClubId());
        assertTrue(playOff.getMatchDateTime().isAfter(w.game.getGameDate()));

        EngineTestWorld.score(playOff, 1, 1);
        assertTrue(LeagueSections.waitsForPlayOff(w.game, w.league, manager), "a draw is replayed");
        assertNotEquals(first, e.getSectionPlayOffMatchId());
        Match replay = w.club(5).getScheduledMatches().get(w.club(5).getScheduledMatches().size() - 1);
        EngineTestWorld.score(replay, 0, 2);
        assertFalse(LeagueSections.waitsForPlayOff(w.game, w.league, manager), "won: the season completes");
        Club[] decided = LeagueSections.champions(w.game, w.league, manager);
        assertSame(w.club(5), decided[0], "the play-off winner is champion");
        assertSame(w.club(1), decided[1]);
        List<Club> order = LeagueSections.finalOrder(w.league, w.game.getGameDate(), manager);
        assertEquals(List.of(w.club(1), w.club(0), w.club(2), w.club(3), w.club(5), w.club(6), w.club(4)), order,
                "the final order: each section's table in turn");
    }

    @Test
    void aSeasonWithoutSectionsIsOneTable() {
        EngineTestWorld w = new EngineTestWorld(application, 4);
        League league = w.league;
        assertTrue(LeagueSections.groups(league, w.game.getGameDate()).isEmpty());
        assertTrue(LeagueTableData.sections(league, null, w.game.getGameDate()).isEmpty());
        assertEquals(12, new LeagueFixtureGenerator(w.game).generateLeagueFixtures(league, START, START.plusMonths(8))
                .size());
    }
}
