package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARG68-C (D31): ARG68-11 the table a league shows once its first tournament is decided is that tournament's final
 * table (never rows cleared to played 0); ARG68-15 a zoned division's season letter names each zone's winner and the
 * reader's own zone place.
 */
class FixArg68CTests {

    private static final String PRIMERA = ForeignLeagues.ARGENTINA;

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club" + id);
        c.setPlayedMatches(new ArrayList<>());
        c.setScheduledMatches(new ArrayList<>());
        return c;
    }

    /** a Primera of 22 clubs whose 1967 first tournament (zones of 11) is decided, its rows back at zero */
    private static SaveGame decided(League[] primeraOut) {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        for (long i = 1; i <= 22; i++) {
            all.add(club(i));
        }
        game.setAllClubs(all);
        League primera = new League();
        primera.setName("Argentine Primera Division");
        primera.setDataId(PRIMERA);
        primera.setLeagueClubs(new ArrayList<>(all));
        Authority afa = new Authority();
        afa.setLeagues(new ArrayList<>(List.of(primera)));
        game.setMainAuthority(afa);
        CompetitionEdition metro = new CompetitionEdition();
        metro.setId(6001L);
        metro.setName("Metropolitano 1967");
        metro.setStartDate(LocalDateTime.of(1967, 3, 5, 0, 0));
        int zones = SplitYear.zones(PRIMERA, 1967);
        List<CupSection> sections = new ArrayList<>();
        List<LeagueStandingRow> merged = new ArrayList<>();
        for (int z = 0; z < zones; z++) {
            List<Long> ids = new ArrayList<>();
            List<LeagueStandingRow> rows = new ArrayList<>();
            for (int k = 0; k < 11; k++) {
                long id = z * 11L + k + 1;
                ids.add(id);
                LeagueStandingRow r = LeagueStandingRow.of(k + 1, id, 20, 10, 5, 5, 30, 20, 30 - k);
                rows.add(r);
                merged.add(r);
            }
            CupSection s = new CupSection(z + 1, ids, 2, 2);
            s.setRows(rows);
            sections.add(s);
        }
        metro.setSections(sections);
        metro.setFinalStandings(merged);
        metro.setChampionsId(1L);
        primera.setEditions(new ArrayList<>(List.of(metro)));
        game.setAllLeagues(new ArrayList<>());
        primeraOut[0] = primera;
        return game;
    }

    @Test
    void arg6811AfterTheFirstTournamentTheTableIsItsFinalTableUntilTheSecondOpens() {
        League[] primera = new League[1];
        SaveGame game = decided(primera);
        StageTables.View v = StageTables.of(game, primera[0], LocalDate.of(1967, 8, 14));
        assertNotNull(v, "the cleared division rows are not shown");
        assertTrue(v.finished());
        assertEquals(1L, v.champion());
        assertEquals(22, v.rows().size());
        assertEquals(20, v.rows().get(0).getPlayed(), "played 20, never 0");
        assertEquals(30, v.rows().get(0).getPoints());
    }

    @Test
    void arg6815AZonedDivisionsLetterNamesEachZoneWinnerAndTheReadersPlace() {
        League[] primera = new League[1];
        SaveGame game = decided(primera);
        CompetitionEdition metro = primera[0].getEditions().get(0);
        assertTrue(ZoneSummary.zoned(metro));
        List<String> lines = ZoneSummary.lines(game, primera[0], metro, game.getClubById(14L), 1967);
        assertTrue(lines.stream().anyMatch(l -> l.contains("Club1")), "zone one's winner: " + lines);
        assertTrue(lines.stream().anyMatch(l -> l.contains("Club12")), "zone two's winner: " + lines);
        assertTrue(lines.stream().anyMatch(l -> l.contains("Club14")), "the reader's own place: " + lines);
        CompetitionEdition plain = new CompetitionEdition();
        assertFalse(ZoneSummary.zoned(plain));
        assertTrue(ZoneSummary.lines(game, primera[0], plain, null, 1967).isEmpty(), "one table: nothing added");
    }
}
