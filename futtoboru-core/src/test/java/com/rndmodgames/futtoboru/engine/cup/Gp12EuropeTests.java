package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * GP-12: a foreign entrant with sourced stars gets them in its squad (the rest generated), the Europe history rows
 * come from the continental pack up to the game's day, and a club's European record and honours read from them.
 */
class Gp12EuropeTests {

    private static final LocalDate AUTUMN_1965 = LocalDate.of(1965, 9, 1);

    @Test
    void anEntrantsSquadIsBuiltAroundItsNamedStarsAndTheRestIsGenerated() throws Exception {
        ContinentalCompetitions data = ContinentalCupsTests.fullData();
        SaveGame game = new SaveGame();
        Club inter = ContinentalCups.foreignClub(game, "internazionale-milano", "Internazionale", AUTUMN_1965,
                RandomSource.seeded(1L));
        List<ContinentalCompetitions.Star> stars = ContinentalCups.starsOf(data, inter, AUTUMN_1965);
        assertEquals(11, stars.size(), "found by the slug of the club's name when its record id differs");
        ContinentalCups.ensureSquad(game, inter, AUTUMN_1965, RandomSource.seeded(1L), stars);
        assertEquals(ContinentalCups.SQUAD.length, inter.getPlayers().size());
        long named = inter.getPlayers().stream().filter(p -> !p.getPerson().getName().startsWith("No. ")).count();
        assertEquals(11, named, "eleven named men");
        assertTrue(inter.getPlayers().stream().anyMatch(p -> "Facchetti".equals(p.getPerson().getLastname())));
        assertTrue(inter.getPlayers().stream().anyMatch(p -> p.getPerson().getName().startsWith("No. ")),
                "the men below are generated and marked so");
        float star = inter.getPlayers().stream().filter(p -> "Mazzola".equals(p.getPerson().getLastname()))
                .findFirst().orElseThrow().getPassing();
        assertTrue(star > ContinentalCups.FOREIGN_LEVEL, "a star stands above the generated level");

        // a club with no sourced stars keeps a wholly generated squad
        Club other = ContinentalCups.foreignClub(game, "european-cup-poland", "Champions of Poland", AUTUMN_1965,
                RandomSource.seeded(2L));
        assertTrue(ContinentalCups.starsOf(data, other, AUTUMN_1965).isEmpty());
        ContinentalCups.ensureSquad(game, other, AUTUMN_1965, RandomSource.seeded(2L), List.of());
        assertTrue(other.getPlayers().stream().allMatch(p -> p.getPerson().getName().startsWith("No. ")));
    }

    @Test
    void theHistoryRowsStopAtTheGamesDayAndTheClubsRecordAndHonoursReadFromThem() throws Exception {
        ContinentalCompetitions data = ContinentalCupsTests.fullData();
        List<EuropeHistory.Row> rows = EuropeHistory.rows(data, AUTUMN_1965);
        assertFalse(rows.isEmpty());
        assertEquals("1964-65", rows.get(0).season(), "newest first");
        assertTrue(rows.stream().noneMatch(r -> r.season().compareTo("1965-66") >= 0), "no final in the future");
        assertTrue(rows.stream().anyMatch(r -> "Real Madrid".equals(r.winner()) && "1955-56".equals(r.season())));

        Club real = new Club("Real Madrid");
        real.setId(5L);
        Match m = new Match();
        m.setHomeClubId(5L);
        m.setAwayClubId(6L);
        m.setHomeGoals(3);
        m.setAwayGoals(1);
        m.setIsPlayed(true);
        m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        real.getPlayedMatches().add(m);
        EuropeHistory.Record rec = EuropeHistory.recordOf(real, rows);
        assertEquals(1, rec.played());
        assertEquals(1, rec.won());
        assertEquals(3, rec.goalsFor());
        assertTrue(rec.titles().size() >= 5, "Real Madrid's five consecutive European Cups are club honours");
        assertTrue(rec.finals() >= rec.titles().size());
    }
}
