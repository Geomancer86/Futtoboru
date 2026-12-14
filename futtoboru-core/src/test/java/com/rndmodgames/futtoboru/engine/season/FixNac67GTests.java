package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;

/**
 * FIX-NAC67-G (D85, D31): NAC67-18 the Nacional's page and row show its own 16 clubs and their table; NAC67-19 its
 * final table and champion stay until the next edition opens; NAC67-20 the Reclasificatorio plays on its sourced days
 * when its inputs are known in time; NAC67-21 a stage league shows its members; NAC67-22 the Reclasificatorio's result
 * letter; NAC67-23 the Nacional champion letter's prize, runner-up and continental places.
 */
class FixNac67GTests {

    private static final String PRIMERA = ForeignLeagues.ARGENTINA;

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club" + id);
        c.setPlayedMatches(new ArrayList<>());
        c.setScheduledMatches(new ArrayList<>());
        return c;
    }

    /** a world of 22 Primera clubs (1..22) and 4 interior clubs (101..104), the Nacional of 1967 with 16 of them */
    private static SaveGame world(CompetitionEdition[] nacOut, League[] primeraOut) {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        List<Club> primeraClubs = new ArrayList<>();
        for (long i = 1; i <= 22; i++) {
            Club c = club(i);
            all.add(c);
            primeraClubs.add(c);
        }
        for (long i = 101; i <= 104; i++) {
            all.add(club(i));
        }
        game.setAllClubs(all);
        League primera = new League();
        primera.setName("Argentine Primera Division");
        primera.setDataId(PRIMERA);
        primera.setLeagueClubs(primeraClubs);
        Authority afa = new Authority();
        afa.setLeagues(new ArrayList<>(List.of(primera)));
        game.setMainAuthority(afa);
        Competition record = new Competition();
        record.setId(5000L);
        record.setName("Nacional");
        record.setDataId(SplitYear.nacionalId(PRIMERA, 1967));
        CompetitionEdition nac = new CompetitionEdition();
        nac.setId(5001L);
        nac.setName("Nacional 1967");
        nac.setStartDate(LocalDateTime.of(1967, 9, 10, 0, 0));
        for (long i = 1; i <= 12; i++) {
            nac.getParticipantClubsIds().add(i);
        }
        for (long i = 101; i <= 104; i++) {
            nac.getParticipantClubsIds().add(i);
        }
        record.setEditions(new ArrayList<>(List.of(nac)));
        game.setAllLeagues(new ArrayList<>(List.of(record)));
        Match m = new Match();
        m.setId(9001L);
        m.setHomeClubId(1L);
        m.setAwayClubId(101L);
        m.setHomeGoals(2);
        m.setAwayGoals(0);
        m.setIsPlayed(true);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setCompetitionId(5000L);
        m.setCompetitionEditionId(5001L);
        m.setBracketPath(SplitYear.NAC + "1");
        m.setMatchDateTime(LocalDateTime.of(1967, 9, 10, 15, 30));
        game.getClubById(1L).getPlayedMatches().add(m);
        game.getClubById(101L).getPlayedMatches().add(m);
        nacOut[0] = nac;
        primeraOut[0] = primera;
        return game;
    }

    @Test
    void nac6718TheNacionalPageCountsAndTablesItsOwnSixteen() {
        CompetitionEdition[] nac = new CompetitionEdition[1];
        League[] primera = new League[1];
        SaveGame game = world(nac, primera);
        LocalDate today = LocalDate.of(1967, 9, 12);
        StageTables.View v = StageTables.of(game, primera[0], today);
        assertNotNull(v, "the Primera plays the Nacional");
        assertEquals(16, v.clubs().size());
        assertEquals(16, SplitYear.playingSize(game, primera[0], today), "the Competitions row counts 16");
        List<LeagueTableData.Row> rows = LeagueTableData.rows(game, v.rows(), game.getClubById(101L));
        assertEquals(16, rows.size(), "16 rows, not 22");
        assertTrue(rows.stream().anyMatch(r -> r.club().getId() == 101L && r.own()), "the interior club is in it");
        assertEquals(1L, rows.get(0).club().getId(), "the winner of the first match leads");
        assertEquals(2, rows.get(0).points());
        assertEquals(1, rows.get(0).played());
        assertFalse(rows.stream().anyMatch(r -> r.club().getId() == 20L), "a Primera club not in the Nacional is not listed");
        assertNull(StageTables.of(game, primera[0], LocalDate.of(1967, 9, 1)), "before the Nacional: the division's table");
    }

    @Test
    void nac6719TheDecidedNacionalStaysUntilTheNextEditionOpens() {
        CompetitionEdition[] nac = new CompetitionEdition[1];
        League[] primera = new League[1];
        SaveGame game = world(nac, primera);
        List<LeagueStandingRow> fin = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            long id = nac[0].getParticipantClubsIds().get(i);
            fin.add(LeagueStandingRow.of(i + 1, id, 15, 0, 0, 0, 20 - i, 10, 26 - i));
        }
        nac[0].setFinalStandings(fin);
        nac[0].setChampionsId(1L);
        LocalDate january = LocalDate.of(1968, 1, 20);
        StageTables.View v = StageTables.of(game, primera[0], january);
        assertNotNull(v, "after the final, into the next year");
        assertTrue(v.finished());
        assertEquals(1L, v.champion());
        assertEquals(26, v.rows().get(0).getPoints(), "the final table, not 22 rows at zero");
        assertEquals("Nacional", SplitYear.playingName(game, primera[0], january), "the page still names the Nacional");
        CompetitionEdition metro68 = new CompetitionEdition();
        metro68.setName("Primera 1968");
        metro68.setStartDate(LocalDateTime.of(1968, 3, 3, 0, 0));
        List<CupSection> zones = new ArrayList<>();
        for (int z = 0; z < SplitYear.zones(PRIMERA, 1968); z++) {
            zones.add(new CupSection(z + 1, new ArrayList<>(), 2, 2));
        }
        metro68.setSections(zones);
        primera[0].getEditions().add(metro68);
        assertNotNull(StageTables.of(game, primera[0], LocalDate.of(1968, 3, 2)), "the day before the next opens");
        assertNull(StageTables.of(game, primera[0], LocalDate.of(1968, 3, 3)), "the next edition is under way");
    }

    @Test
    void nac6720TheStagePlaysItsSourcedDaysWhenItsInputsAreKnownInTime() {
        SaveGame game = new SaveGame();
        ReclassificationStage.Window sourced = new ReclassificationStage.Window(LocalDate.of(1967, 8, 13),
                LocalDate.of(1967, 12, 23));
        List<LocalDate> days = ReclassificationStage.days(game, List.of(), LocalDate.of(1967, 8, 6), 18, sourced);
        assertEquals(18, days.size());
        assertEquals(LocalDate.of(1967, 8, 13), days.get(0), "opens on its sourced day");
        for (int i = 1; i < days.size(); i++) {
            assertEquals(DayOfWeek.SUNDAY, days.get(i).getDayOfWeek());
            assertEquals(7, java.time.temporal.ChronoUnit.DAYS.between(days.get(i - 1), days.get(i)), "a round a week");
        }
        assertFalse(days.get(17).isAfter(LocalDate.of(1967, 12, 23)), "done by the sourced closing day");
        List<LocalDate> late = ReclassificationStage.days(game, List.of(), LocalDate.of(1967, 12, 18), 18, sourced);
        assertEquals(LocalDate.of(1967, 12, 24), late.get(0), "formed late: three days on, the next Sunday");
        assertTrue(late.stream().anyMatch(d -> d.getDayOfWeek() == DayOfWeek.WEDNESDAY), "then twice a week");
        assertEquals(LocalDate.of(1967, 12, 24), ReclassificationStage.days(game, List.of(), LocalDate.of(1967, 12, 18),
                18, ReclassificationStage.Window.NONE).get(0), "no sourced days: three days on");
    }

    @Test
    void nac6721AStageLeagueShowsTheMembersOfItsLatestEdition() {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            all.add(club(i));
            ids.add(i);
        }
        game.setAllClubs(all);
        League stageLeague = new League();
        stageLeague.setName("Reclasificatorio");
        stageLeague.setDataId("test-stage");
        stageLeague.setLeagueClubs(new ArrayList<>());
        Competition record = new Competition();
        record.setId(7000L);
        record.setName("Reclasificatorio");
        record.setDataId("test-stage");
        CompetitionEdition ed = new CompetitionEdition();
        ed.setName("Reclasificatorio 1967");
        ed.getParticipantClubsIds().addAll(ids);
        CupSection table = new CupSection(1, ids, 2, 6);
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            rows.add(LeagueStandingRow.of(i + 1, ids.get(i), 0, 0, 0, 0, 0, 0, 0));
        }
        table.setRows(rows);
        ed.setSections(new ArrayList<>(List.of(table)));
        record.setEditions(new ArrayList<>(List.of(ed)));
        game.setAllLeagues(new ArrayList<>(List.of(record)));
        LocalDate day = LocalDate.of(1967, 12, 20);
        StageTables.View v = StageTables.of(game, stageLeague, day);
        assertNotNull(v);
        assertEquals(10, v.clubs().size());
        assertEquals(10, SplitYear.playingSize(game, stageLeague, day), "the Competitions row counts its 10");
        assertEquals(10, LeagueTableData.rows(game, v.rows(), null).size(), "its page lists the 10");
        record.setEditions(new ArrayList<>());
        assertNull(StageTables.of(game, stageLeague, day), "not formed yet: nothing to show");
    }

    @Test
    void nac6722TheResultLetterSaysWhoGoesUpAndDownAndWhy() {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        for (long i = 1; i <= 11; i++) {
            all.add(club(i));
        }
        game.setAllClubs(all);
        Country home = new Country();
        home.setDataId("testland");
        League upper = new League();
        upper.setName("Primera");
        upper.setCountry(home);
        upper.setLeagueClubs(new ArrayList<>());
        League lower = new League();
        lower.setName("Primera B");
        lower.setLeagueClubs(new ArrayList<>());
        CompetitionEdition ed = new CompetitionEdition();
        ed.setName("Reclasificatorio 1967");
        List<LeagueStandingRow> fin = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            fin.add(LeagueStandingRow.of(i + 1, (long) (i + 1), 18, 0, 0, 0, 0, 0, 20 - i));
            ed.getParticipantClubsIds().add((long) (i + 1));
        }
        ed.setFinalStandings(fin);
        ed.setChampionsId(1L);
        ReclassificationStage.Levels lv = new ReclassificationStage.Levels(upper, lower, null, null);
        PyramidSeason.Mechanism m = new PyramidSeason.Mechanism("reclassification", 6, null, null);
        ReclassificationStage.Outcome o = new ReclassificationStage.Outcome(List.of(2L, 4L), List.of(7L, 9L));
        String text = ReclassificationStage.decidedText(game, ed, lv, m, o, game.getClubById(4L));
        for (String s : List.of("Club2 (", "Club4 (", "Club7 (", "Club9 (", "first 6", "Primera B", "go up")) {
            assertTrue(text.contains(s), "the letter says " + s + ": " + text);
        }
        assertTrue(ReclassificationStage.decidedText(game, ed, lv, m, o, game.getClubById(11L))
                .contains("did not play in it"), "a club outside it is told so");
        Club elsewhere = game.getClubById(11L);
        elsewhere.setCountry(home);
        assertTrue(ReclassificationStage.concerns(game, elsewhere, ed, lv), "a club of the country gets the letter");
        Country abroad = new Country();
        abroad.setDataId("otherland");
        elsewhere.setCountry(abroad);
        assertFalse(ReclassificationStage.concerns(game, elsewhere, ed, lv), "a club abroad does not");
    }

    @Test
    void nac6723TheChampionLetterNamesThePrizeTheRunnerUpAndTheContinentalPlaces() throws Exception {
        SaveGame game = new SaveGame();
        game.setAllClubs(new ArrayList<>(List.of(club(1), club(2), club(3))));
        Competition cup = new Competition();
        cup.setName("Copa Test");
        cup.setDataId("test-continental");
        game.setAllCups(new ArrayList<>(List.of(cup)));
        String nacional = SplitYear.nacionalId(PRIMERA, 1967);
        Field f = Qualification.class.getDeclaredField("testRules");
        f.setAccessible(true);
        Object saved = f.get(null);
        try {
            f.set(null, List.of(Qualification.parse(new JsonReader().parse("{\"to\": \"test-continental\", \"from\": "
                    + "\"1968\", \"until\": \"1968\", \"closed\": true, \"edges\": [{\"source\": \"CHAMPION\", "
                    + "\"competition\": \"" + nacional + "\"}, {\"source\": \"RUNNER_UP\", \"competition\": \"" + nacional
                    + "\"}], \"fallback\": \"NONE\"}"))));
            List<LeagueStandingRow> rows = List.of(LeagueStandingRow.of(1, 1L, 15, 12, 2, 1, 30, 10, 26),
                    LeagueStandingRow.of(2, 2L, 15, 11, 2, 2, 28, 12, 24));
            String text = SplitYear.nacionalText(game, nacional, 1967, rows,
                    new Leagues.Prizes(new BigDecimal("500"), new BigDecimal("200")));
            for (String s : List.of("Club1", "26", "Club2", "Copa Test", "1968", "(champions)", "(runners-up)",
                    "prize")) {
                assertTrue(text.contains(s), "the letter says " + s + ": " + text);
            }
            assertTrue(SplitYear.places(game, nacional, 1968, 1L, 2L).isEmpty(), "no rule for 1969: no places");
        } finally {
            f.set(null, saved);
        }
    }
}
