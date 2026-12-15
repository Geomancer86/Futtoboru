package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ER66-06b (Q-ER66-7): a 1965 Argentine career (Boca Juniors) rolled headless to 1968: each level's 1965 and 1966 tables
 * are set final (as Argentina1965RolloverTests), then 1967 and 1968 are split years. Every Metropolitano and Nacional
 * match is given a score and recorded through the one result path (MatchResultRecorder), the engine's daily schedule
 * runs between: two zones, semi-finals, a neutral-ground final and one champion; a Nacional of 16 clubs, 120 matches,
 * one champion; both in the history; and 1968 rolls over and splits again with no error.
 */
@Tag("slow") // a 1965 Argentine world and three rollovers, ~15 s
class SplitYearCareerTests extends BaseTest {

    private static final long SEED = 1967L;

    static Futtoboru app;
    static SaveGame game;
    static MatchResultRecorder recorder;
    static final Map<Integer, Year> years = new LinkedHashMap<>();
    /** ARG67-14: the years 1970-72 (one Metropolitano table, the Nacional in zones) */
    static final Map<Integer, Late> late = new LinkedHashMap<>();
    static List<HistoryEntry> history;
    /** ARG67-05a: the 1967 Torneo Regional's matches, played by hand like the rest */
    static List<Match> regional1967 = new ArrayList<>();
    /** ARG67-05b: every year's Torneo Regional matches (1967-72) */
    static final Map<Integer, List<Match>> regional = new LinkedHashMap<>();

    /** what one split year showed */
    record Year(int clubs, List<Integer> zoneSizes, LocalDate opening, LocalDate lastZoneDay, int zoneMatches,
            List<LocalDate> semiDays, LocalDate finalDay, String finalVenue, Long metroChampion, int metroTable,
            int nacionalClubs, int nacionalMatches, LocalDate nacionalOpening, LocalDate nacionalLast,
            Long nacionalChampion, boolean nacionalBeforeFinal, boolean playerClubPlays, int playoffMatches) {
    }

    /** what one 1970-72 year showed */
    record Late(int metroSections, int metroClubs, int metroMatches, LocalDate metroLast, Long metroChampion,
            int petitMatches, int nacClubs, List<Integer> nacZones, int nacZoneMatches, List<LocalDate> semiDays,
            LocalDate finalDay, Long nacChampion, Long nacRunnerUp) {
    }

    @BeforeAll
    static void run() {
        app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        final DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
        recorder = new MatchResultRecorder(app, app.getGameEngine().getMessageManager());
        game.setGameDate(LocalDateTime.of(1965, 4, 17, 20, 0));
        app.getScriptsManager().checkGameScripts();
        for (int year = 1965; year <= 1966; year++) {
            finishByHand(year, true);
            rollInto(year + 1);
        }
        for (int year = 1967; year <= 1972; year++) {
            if (year == 1967) {
                // ARG67-10b: the board's objectives of 1967, set as the season opens, for a Metropolitano club and the interior
                for (String d : List.of("boca-juniors", INTERIOR)) {
                    Club club = db.getClubByDataId(d);
                    Club inGame = club != null ? game.getClubById(club.getId()) : null;
                    if (inGame != null) {
                        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(game, inGame,
                                Futtoboru.randomOf(app));
                        com.rndmodgames.futtoboru.engine.committee.RouteGoals.assign(game, inGame, inGame.getCommittee(), 1967);
                    }
                }
            }
            if (year <= 1969) {
                years.put(year, playSplitYear(year));
            } else {
                late.put(year, playLate(year));
            }
            finishByHand(year, false);
            if (year < 1972) {
                rollInto(year + 1);
            }
        }
        history = HistoryProvider.forGame(game, db.getGameData());
        // ARGD-09: the Libertadores of 1967, 1969 and 1971 made as the day loop makes them (the feeding tables are in the save)
        for (int year : List.of(1967, 1969, 1971)) {
            game.setGameDate(LocalDate.of(year, 1, 10).atTime(12, 0));
            com.rndmodgames.futtoboru.engine.cup.ContinentalCups.daily(game, LocalDate.of(year, 1, 10),
                    Futtoboru.randomOf(app));
            libertadores.put(year, com.rndmodgames.futtoboru.engine.cup.ContinentalCups.edition(game,
                    "copa-libertadores", String.valueOf(year)));
        }
    }

    /** ARGD-09: the Libertadores editions made in the roll, by year */
    static final Map<Integer, CompetitionEdition> libertadores = new LinkedHashMap<>();

    private static List<String> names(CompetitionEdition e) {
        List<String> out = new ArrayList<>();
        for (Long id : e.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            out.add(c != null ? c.getName() : null);
        }
        return out;
    }

    private static List<Long> topTwo(CompetitionEdition e) {
        List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
        rows.sort(java.util.Comparator.comparing(LeagueStandingRow::getPosition));
        return List.of(rows.get(0).getClubId(), rows.get(1).getClubId());
    }

    /**
     * ARGD-09 (D87): the 1967 edition holds the 1966 Primera's top two; 1968-72 read the Nacional of the year before
     * (a split-year competition record: champion and runner-up); 1969 has no Argentine league place; each edition
     * carries the printed names-only foreign clubs.
     */
    @Test
    void theLibertadoresEntrantsOf1967And1969And1971AreTheSourcedArgentineClubsAndNamedForeignClubs() {
        CompetitionEdition l67 = libertadores.get(1967);
        assertNotNull(l67, "the Libertadores 1967 is made in January");
        CompetitionEdition primera1966 = edition(Leagues.byDataId(game, ForeignLeagues.ARGENTINA), 1966);
        List<Long> top = topTwo(primera1966);
        assertTrue(l67.getParticipantClubsIds().containsAll(top), "1967: the 1966 Primera's champion and runner-up");
        assertTrue(names(l67).containsAll(List.of("Cerro Porteño", "Universitario", "Deportivo Galicia")),
                "1967: the printed foreign clubs are in: " + names(l67));
        CompetitionEdition l69 = libertadores.get(1969);
        assertNotNull(l69, "the Libertadores 1969 is made in January");
        for (Long id : l69.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            assertTrue(c == null || c.getCountry() == null || !"argentina".equals(c.getCountry().getDataId()),
                    "1969: no Argentine league place (en Wikipedia: None)");
        }
        CompetitionEdition l71 = libertadores.get(1971);
        assertNotNull(l71, "the Libertadores 1971 is made in January");
        CompetitionEdition nac1970 = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, 1970);
        assertTrue(l71.getParticipantClubsIds().contains(nac1970.getChampionsId()), "1971: the 1970 Nacional's champion");
        assertTrue(l71.getParticipantClubsIds().contains(nac1970.getRunnersUpId()), "1971: and its runner-up");
        assertTrue(names(l71).containsAll(List.of("Fluminense", "Chaco Petrolero", "The Strongest")),
                "1971: with the printed foreign clubs, names only: " + names(l71));
    }

    private static final String INTERIOR = "club-atletico-san-martin-mendoza";

    /** ARG67-10b: the 1967 objectives of a Metropolitano club and an interior club (a Regional winner) are set and settled */
    @Test
    void the1967RouteObjectivesOfAMetropolitanoClubAndAnInteriorClubSettle() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        for (String d : List.of("boca-juniors", INTERIOR)) {
            Club c = game.getClubById(db.getClubByDataId(d).getId());
            com.rndmodgames.futtoboru.data.RouteGoalState s = c.getCommittee().getRoute();
            assertNotNull(s, d + ": a 1967 objective");
            assertEquals(SplitYear.nacionalId(ForeignLeagues.ARGENTINA, 1967), s.target, d);
            assertNotNull(s.result, d + ": settled by its target's entry, not left dangling");
        }
        Club inland = game.getClubById(db.getClubByDataId(INTERIOR).getId());
        boolean in = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, 1967).getParticipantClubsIds().contains(inland.getId());
        assertEquals(in ? com.rndmodgames.futtoboru.engine.committee.RouteGoals.QUALIFIED
                : com.rndmodgames.futtoboru.engine.committee.RouteGoals.MISSED, inland.getCommittee().getRoute().result,
                "ARG67-17: the group is played by every printed entrant, so the goal settles by the club's place in the Nacional");
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static final List<String> LEVELS = List.of("argentine-primera-division", "argentine-primera-b",
            "argentine-primera-c", "argentine-primera-d");

    /** every level's edition of {@code year} gets a final table (the Primera too unless the split year sets it) */
    private static void finishByHand(int year, boolean primera) {
        for (String division : LEVELS) {
            if (!primera && division.equals(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA)) {
                continue;
            }
            League l = Leagues.byDataId(game, division);
            CompetitionEdition ed = edition(l, year);
            assertNotNull(ed, division + " " + year);
            List<LeagueStandingRow> rows = new ArrayList<>();
            List<Club> clubs = new ArrayList<>(l.getLeagueClubs());
            for (int i = 0; i < clubs.size(); i++) {
                rows.add(LeagueStandingRow.of(i + 1, clubs.get(i).getId(), 30, 0, 0, 0, 0, 0, clubs.size() - i));
            }
            ed.setFinalStandings(rows);
            // FIX-NAC67-H: a division in zones (Primera B 1967) keeps each zone's own table, as the real close does
            for (CupSection zone : ed.getSections()) {
                List<LeagueStandingRow> zoneRows = new ArrayList<>();
                for (Long id : zone.getClubIds()) {
                    zoneRows.add(LeagueStandingRow.of(zoneRows.size() + 1, id, 30, 0, 0, 0, 0, 0,
                            zone.getClubIds().size() - zoneRows.size()));
                }
                zone.setRows(zoneRows);
            }
        }
    }

    private static CompetitionEdition edition(League l, int year) {
        CompetitionEdition found = null;
        for (CompetitionEdition e : l.getEditions()) {
            if (e.getName() != null && e.getName().contains(String.valueOf(year))) {
                found = e;
            }
        }
        return found;
    }

    /** FIX-NAC67-E: each year's Reclasificatorio matches (1967, 1968), played by hand */
    static final Map<Integer, List<Match>> reclass = new LinkedHashMap<>();
    /** FIX-NAC67-E: the Primera's and Primera B's clubs of each year before its roll */
    static final Map<Integer, Set<Long>> primeraOf = new LinkedHashMap<>();
    static final Map<Integer, Set<Long>> primeraBOf = new LinkedHashMap<>();

    private static void rollInto(int year) {
        primeraOf.put(year - 1, new HashSet<>(ids(Leagues.byDataId(game, ForeignLeagues.ARGENTINA).getLeagueClubs())));
        primeraBOf.put(year - 1, new HashSet<>(ids(Leagues.byDataId(game, "argentine-primera-b").getLeagueClubs())));
        if (year - 1 == 1967 || year - 1 == 1968) {
            // FIX-NAC67-E: the Reclasificatorio opens once every final table is in and is played before the roll
            game.setGameDate(LocalDateTime.of(year - 1, 12, 20, 0, 0));
            app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
            List<Match> stage = playUntil(LocalDate.of(year, 12, 31), ReclassificationStage.PATH);
            reclass.put(year - 1, stage);
            if (!stage.isEmpty()) {
                day(lastOf(stage));
            }
        }
        game.setGameDate(LocalDateTime.of(year, 1, 2, 0, 0));
        for (int i = 0; i < 3; i++) {
            app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        }
    }

    private static List<Long> ids(List<Club> clubs) {
        List<Long> out = new ArrayList<>();
        for (Club c : clubs) {
            out.add(c.getId());
        }
        return out;
    }

    private static void day(LocalDate d) {
        game.setGameDate(d.atTime(23, 0));
        app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
    }

    /** gives every split-year match of the Primera's clubs on or before {@code until} a score and records it */
    private static List<Match> playUntil(LocalDate until, String prefix) {
        List<Match> played = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : new ArrayList<>(game.getAllClubs())) {
            for (Match m : new ArrayList<>(c.getScheduledMatches() != null ? c.getScheduledMatches() : List.<Match>of())) {
                if (m.getBracketPath() == null || !m.getBracketPath().startsWith(prefix) || !seen.add(m.getId())
                        || m.getMatchDateTime().toLocalDate().isAfter(until) || Boolean.TRUE.equals(m.getIsPlayed())) {
                    continue;
                }
                long h = Math.floorMod(m.getId() * 7919L + m.getHomeClubId(), 5L);
                long a = Math.floorMod(m.getId() * 104729L + m.getAwayClubId(), 4L);
                m.setHomeGoals((int) h);
                m.setAwayGoals((int) a);
                m.setIsPlayed(true);
                recorder.record(m);
                played.add(m);
            }
        }
        return played;
    }

    private static Year playSplitYear(int year) {
        League primera = Leagues.byDataId(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA);
        CompetitionEdition metro = SplitYear.metropolitanoOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, year);
        assertNotNull(metro, "the " + year + " Primera opens as the Metropolitano");
        List<Integer> sizes = new ArrayList<>();
        for (CupSection s : metro.getSections()) {
            sizes.add(s.getClubIds().size());
        }
        Long own = game.getCurrentClub().getId();
        List<Match> zone = playUntil(LocalDate.of(year, 12, 31), SplitYear.ZONE);
        LocalDate opening = zone.stream().map(m -> m.getMatchDateTime().toLocalDate()).min(LocalDate::compareTo).get();
        LocalDate last = zone.stream().map(m -> m.getMatchDateTime().toLocalDate()).max(LocalDate::compareTo).get();
        regional.put(year, playUntil(LocalDate.of(year, 12, 31), SplitYear.REGIONAL));
        if (year == 1967) {
            regional1967 = regional.get(year);
        }
        boolean ownPlays = zone.stream().anyMatch(m -> own.equals(m.getHomeClubId()) || own.equals(m.getAwayClubId()));
        day(last);
        List<Match> semis = new ArrayList<>(playUntil(LocalDate.of(year, 12, 31), SplitYear.SEMI));
        semis.sort(java.util.Comparator.comparing(Match::getBracketPath)); // semi 1 first: the list is in play order
        List<LocalDate> semiDays = new ArrayList<>();
        for (Match m : semis) {
            semiDays.add(m.getMatchDateTime().toLocalDate());
        }
        day(semiDays.isEmpty() ? last : semiDays.get(0));
        List<Match> fin = playUntil(LocalDate.of(year, 12, 31), SplitYear.FINAL);
        LocalDate finalDay = fin.isEmpty() ? null : fin.get(0).getMatchDateTime().toLocalDate();
        boolean nacionalBefore = SplitYear.nacionalOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, year) != null;
        day(finalDay != null ? finalDay : last);
        CompetitionEdition nacional = SplitYear.nacionalOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, year);
        assertNotNull(nacional, "the Nacional opens after the final");
        List<Match> nac = playUntil(LocalDate.of(year, 12, 31), SplitYear.NAC);
        LocalDate nacOpening = nac.stream().map(m -> m.getMatchDateTime().toLocalDate()).min(LocalDate::compareTo).get();
        LocalDate nacLast = nac.stream().map(m -> m.getMatchDateTime().toLocalDate()).max(LocalDate::compareTo).get();
        day(nacLast);
        // ARG67-13: a tied position goes to the year's playoff stage (a tie is not forced: the scores are fixed by id)
        List<Match> playoff = playUntil(LocalDate.of(year, 12, 31), SplitYear.PLAYOFF);
        if (!playoff.isEmpty()) {
            day(playoff.stream().map(m -> m.getMatchDateTime().toLocalDate()).max(LocalDate::compareTo).get());
        }
        return new Year(primera.getLeagueClubs().size(), sizes, opening, last, zone.size(), semiDays, finalDay,
                fin.isEmpty() ? null : fin.get(0).getVenue(), metro.getChampionsId(), metro.getFinalStandings().size(),
                nacional.getParticipantClubsIds().size(), nac.size(), nacOpening, nacLast, nacional.getChampionsId(),
                nacionalBefore, ownPlays, playoff.size());
    }

    private static LocalDate lastOf(List<Match> list) {
        return list.stream().map(m -> m.getMatchDateTime().toLocalDate()).max(LocalDate::compareTo).get();
    }

    /** ARG67-14: one Metropolitano table (+ the 1970 Petit), then the zoned Nacional, every match scored and recorded */
    private static Late playLate(int year) {
        String arg = ForeignLeagues.ARGENTINA;
        CompetitionEdition metro = SplitYear.metropolitanoOf(game, arg, year);
        assertNotNull(metro, "the " + year + " Primera opens as the Metropolitano");
        int sections = metro.getSections().size();
        int clubs = metro.getSections().get(0).getClubIds().size();
        List<Match> zone = playUntil(LocalDate.of(year, 12, 31), SplitYear.ZONE);
        LocalDate last = lastOf(zone);
        regional.put(year, playUntil(LocalDate.of(year, 12, 31), SplitYear.REGIONAL));
        day(last);
        List<Match> petit = playUntil(LocalDate.of(year, 12, 31), SplitYear.MINI);
        if (!petit.isEmpty()) {
            day(lastOf(petit));
        }
        // ARG67-28: a bracket year's Regional (1970) fixes its stages one after another, the next once one is played
        for (int stage = 0; stage < 8; stage++) {
            List<Match> legs = playUntil(LocalDate.of(year, 12, 31), RegionalBracket.PATH);
            if (legs.isEmpty()) {
                break;
            }
            regional.get(year).addAll(legs);
            LocalDate end = lastOf(legs);
            day(end.isAfter(game.getGameDate().toLocalDate()) ? end : game.getGameDate().toLocalDate());
        }
        CompetitionEdition nac = SplitYear.nacionalOf(game, arg, year);
        assertNotNull(nac, "the Nacional opens once the table (and the Petit) is done");
        List<Integer> zones = new ArrayList<>();
        for (CupSection z : nac.getSections()) {
            zones.add(z.getClubIds().size());
        }
        List<Match> nz = playUntil(LocalDate.of(year, 12, 31), SplitYear.NAC_ZONE);
        day(lastOf(nz));
        List<Match> semis = playUntil(LocalDate.of(year, 12, 31), SplitYear.NAC_SEMI);
        List<LocalDate> semiDays = new ArrayList<>();
        for (Match m : semis) {
            semiDays.add(m.getMatchDateTime().toLocalDate());
        }
        day(semis.isEmpty() ? lastOf(nz) : lastOf(semis));
        List<Match> fin = playUntil(LocalDate.of(year, 12, 31), SplitYear.NAC_FINAL);
        LocalDate finalDay = fin.isEmpty() ? null : lastOf(fin);
        day(finalDay != null ? finalDay : lastOf(nz));
        return new Late(sections, clubs, zone.size(), last, metro.getChampionsId(), petit.size(),
                nac.getParticipantClubsIds().size(), zones, nz.size(), semiDays, finalDay, nac.getChampionsId(),
                nac.getRunnersUpId());
    }

    /** ARG67-14: 1970 one table of 21 and the Petit; 1971 and 1972 double round robins; each Nacional in two zones */
    @Test
    void the1970To1972EditionsMatchTheirStageBlocks() {
        assertEquals(List.of(1970, 1971, 1972), new ArrayList<>(late.keySet()));
        for (Map.Entry<Integer, Late> e : late.entrySet()) {
            int year = e.getKey();
            Late y = e.getValue();
            ForeignLeagues.Split split = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year);
            ForeignLeagues.Split.Stage table = split.first(year, ForeignLeagues.Split.ROUND_ROBIN);
            assertEquals(1, y.metroSections(), year + ": one table");
            assertEquals(table.clubs(), y.metroClubs(), year + ": the block's clubs (" + table.clubs() + ")");
            assertEquals(y.metroClubs() * (y.metroClubs() - 1) * table.legs() / 2, y.metroMatches(), year + " matches");
            assertNotNull(y.metroChampion(), year + " Metropolitano champion decided");
            assertEquals(year == 1970 ? 6 : 0, y.petitMatches(), "only 1970 has the Petit: 4 clubs, 6 matches");
            ForeignLeagues.Split.Stage zones = split.second(year, ForeignLeagues.Split.ZONES);
            assertEquals(2, y.nacZones().size(), year + ": two Nacional zones");
            int clubs = y.nacZones().get(0) + y.nacZones().get(1);
            assertEquals(y.nacClubs(), clubs);
            assertTrue(clubs <= zones.clubs() && clubs >= zones.clubs() - 8,
                    year + ": " + clubs + " clubs of the block's " + zones.clubs() + " (interior clubs not yet in the world)");
            int matches = 0;
            for (int n : y.nacZones()) {
                matches += n * (n - 1) / 2 * Math.max(1, zones.legs());
            }
            assertEquals(matches, y.nacZoneMatches(), year + " zone matches (odd zones rest a club a round)");
            assertEquals(year == 1970 ? 2 : 1, Math.max(1, zones.legs()), year + ": legs as the block says");
            assertEquals(year == 1972 ? 1 : 2, y.semiDays().size(), year + " semi-finals");
            assertNotNull(y.finalDay(), year + " final");
            assertNotNull(y.nacChampion(), year + " Nacional champion decided");
            assertNotEquals(y.nacChampion(), y.nacRunnerUp());
        }
    }

    /** ARG67-15: the zones are the printed ones (data), the zone tables' places are readable by the knock-out */
    @Test
    void theNacionalZonesAreThePrintedGroupsAndTheirFinalPlacesAreReadable() {
        for (int year = 1970; year <= 1972; year++) {
            ForeignLeagues.Split.Stage stage = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year)
                    .second(year, ForeignLeagues.Split.ZONES);
            CompetitionEdition nac = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, year);
            List<List<Long>> places = SplitYear.zonePlaces(nac);
            assertEquals(2, places.size(), year + ": two zone tables");
            for (int z = 0; z < 2; z++) {
                assertEquals(nac.getSections().get(z).getClubIds().size(), places.get(z).size(), year + " zone " + z);
                for (Long id : nac.getSections().get(z).getClubIds()) {
                    String dataId = game.getClubById(id).getDataId();
                    boolean printedHere = stage.members().get(z).contains(dataId);
                    boolean printedThere = stage.members().get(1 - z).contains(dataId);
                    assertTrue(printedHere || !printedThere, year + ": " + dataId + " sits in its printed zone");
                }
            }
            assertEquals(places.get(0).get(0), nac.getSections().get(0).getRows().stream()
                    .filter(r -> r.getPosition() != null && r.getPosition() == 1).findFirst().get().getClubId());
        }
    }

    /** ARG67-16: the knock-out is the printed pairings read from the zone places and the data, a champion is crowned */
    @Test
    void theNacionalKnockOutPairsTheZonePlacesAsTheDataPrintsAndCrownsTheChampion() {
        for (int year = 1970; year <= 1972; year++) {
            ForeignLeagues.Split split = ForeignLeagues.split(ForeignLeagues.ARGENTINA, year);
            ForeignLeagues.Split.Stage semiStage = split.second(year, ForeignLeagues.Split.SEMI_FINALS) != null
                    ? split.second(year, ForeignLeagues.Split.SEMI_FINALS)
                    : split.second(year, ForeignLeagues.Split.SEMI_FINAL);
            ForeignLeagues.Split.Stage finalStage = split.second(year, ForeignLeagues.Split.FINAL);
            assertFalse(semiStage.pairs().isEmpty(), year + ": the semi-finals print their pairings");
            assertEquals("extra-time+penalties", semiStage.tie(), year + ": the tie rule is read from data");
            CompetitionEdition nac = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, year);
            List<List<Long>> places = SplitYear.zonePlaces(nac);
            Map<String, Match> ko = new LinkedHashMap<>();
            for (CupSection sec : nac.getSections()) {
                for (Long id : sec.getClubIds()) {
                    Club c = game.getClubById(id);
                    for (Match m : c.getPlayedMatches()) {
                        if (m.getBracketPath() != null && nac.getId().equals(m.getCompetitionEditionId())
                                && (m.getBracketPath().startsWith(SplitYear.NAC_SEMI)
                                        || m.getBracketPath().equals(SplitYear.NAC_FINAL))) {
                            ko.put(m.getBracketPath(), m);
                        }
                    }
                }
            }
            int n = 1;
            for (String pair : semiStage.pairs()) {
                Match m = ko.get(SplitYear.NAC_SEMI + n++);
                assertNotNull(m, year + " semi-final " + pair);
                assertEquals(place(places, pair.split("-")[0]), m.getHomeClubId(), year + " " + pair + " home");
                assertEquals(place(places, pair.split("-")[1]), m.getAwayClubId(), year + " " + pair + " away");
                assertNotNull(m.getVenue(), year + ": the semi-final is on a neutral ground");
            }
            Match fin = ko.get(SplitYear.NAC_FINAL);
            assertNotNull(fin, year + " final");
            String fp = finalStage.pairs().get(0);
            for (int side = 0; side < 2; side++) {
                String t = fp.split("-")[side];
                Long expected = t.startsWith("SF")
                        ? SplitYear.knockOutWinner(ko.get(SplitYear.NAC_SEMI + t.substring(2)), null,
                                ForeignLeagues.Split.TIE_PENALTIES)
                        : place(places, t);
                assertEquals(expected, side == 0 ? fin.getHomeClubId() : fin.getAwayClubId(), year + " final " + fp);
            }
            assertNotNull(fin.getVenue(), year + ": the final is on a neutral ground");
            assertEquals(SplitYear.knockOutWinner(fin, null, ForeignLeagues.Split.TIE_PENALTIES), nac.getChampionsId(),
                    year + ": the final's winner is the champion");
            assertEquals(nac.getChampionsId(), late.get(year).nacChampion());
        }
    }

    private static Long place(List<List<Long>> places, String token) {
        return places.get(token.charAt(0) - 'A').get(Integer.parseInt(token.substring(1)) - 1);
    }

    @Test
    void the1970PetitTorneoFeedsTheNacionalAndTheTableCrownsTheMetropolitano() {
        Late y = late.get(1970);
        CompetitionEdition metro = SplitYear.metropolitanoOf(game, ForeignLeagues.ARGENTINA, 1970);
        assertEquals(metro.getFinalStandings().get(0).getClubId(), y.metroChampion(), "the table's first");
        List<Long> nac = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, 1970).getParticipantClubsIds();
        List<Long> table = new ArrayList<>();
        for (LeagueStandingRow r : metro.getFinalStandings()) {
            table.add(r.getClubId());
        }
        for (int i = 0; i < 12; i++) {
            assertTrue(nac.contains(table.get(i)), "place " + (i + 1) + " goes to the Nacional");
        }
        long fromPetit = table.subList(12, 16).stream().filter(nac::contains).count();
        assertEquals(2, fromPetit, "two of places 13-16 (the Petit's best) join");
        for (Long c : table.subList(16, table.size())) {
            assertTrue(!nac.contains(c), "places 17-21 do not");
        }
    }

    @Test
    void the1967MetropolitanoHasTwoZonesOnTheSourcedDays() {
        Year y = years.get(1967);
        assertEquals(2, y.zoneSizes().size());
        assertEquals(22, y.clubs(), "ER66-06c: 20 of 1966 and two up from Primera B (Union, Deportivo Espanol)");
        assertEquals(List.of(11, 11), y.zoneSizes(), "two zones of 11 (es Wikipedia)");
        int expected = 0;
        for (int n : y.zoneSizes()) {
            expected += n * (n - 1); // home and away inside the zone
        }
        expected += 22; // ER66-06c: one interzonal match a round, 22 rounds (RSSSF arg67)
        assertEquals(expected, y.zoneMatches());
        assertEquals(LocalDate.of(1967, 3, 5), y.opening(), "the first Sunday on or after 3 March 1967");
        assertEquals(LocalDate.of(1967, 8, 6), y.finalDay(), "the final on 6 August 1967 (sourced)");
        assertTrue(y.playerClubPlays(), "Boca Juniors play their zone");
    }

    @Test
    void theZonesTopTwoPlaySemiFinalsThenANeutralFinalWithOneChampion() {
        for (Map.Entry<Integer, Year> e : years.entrySet()) {
            Year y = e.getValue();
            assertEquals(2, y.semiDays().size());
            // PACK-ARG67Z: the semi-finals fall on their printed days (data) when those come after the zones, else 3 days on
            ForeignLeagues.Split.Stage st = ForeignLeagues.split(ForeignLeagues.ARGENTINA, e.getKey())
                    .first(e.getKey(), ForeignLeagues.Split.SEMI_FINALS);
            LocalDate printed = LocalDate.of(e.getKey(), Integer.parseInt(st.dayOf(0).substring(0, 2)),
                    Integer.parseInt(st.dayOf(0).substring(3)));
            assertEquals(printed.isAfter(y.lastZoneDay()) ? printed : y.lastZoneDay().plusDays(3), y.semiDays().get(0));
            assertNotNull(y.finalDay());
            assertNotNull(y.finalVenue(), "the final is on a neutral ground");
            assertNotNull(y.metroChampion());
            assertEquals(y.clubs(), y.metroTable(), "the Primera's final table holds every club (the pyramid reads it)");
            assertTrue(!y.nacionalBeforeFinal(), "the Nacional waits for the Metropolitano's champion");
        }
    }

    @Test
    void theNacionalMatchesItsStageBlockAndHasOneChampion() {
        for (Map.Entry<Integer, Year> e : years.entrySet()) {
            Year y = e.getValue();
            ForeignLeagues.Split split = ForeignLeagues.split(ForeignLeagues.ARGENTINA, e.getKey());
            int clubs = split.second(e.getKey(), ForeignLeagues.Split.ROUND_ROBIN).clubs(); // ARG67-13: 16, 16, 18
            assertEquals(clubs, y.nacionalClubs(), e.getKey() + " clubs");
            assertEquals(clubs * (clubs - 1) / 2, y.nacionalMatches(), "one round of " + clubs);
            assertNotNull(y.nacionalChampion(), e.getKey() + " champion decided");
            ForeignLeagues.Split.Stage po = split.second(e.getKey(), ForeignLeagues.Split.PLAYOFF);
            assertTrue(po != null || y.playoffMatches() == 0, "no playoff stage, no playoff match");
            CompetitionEdition ed = SplitYear.nacionalOf(game, ForeignLeagues.ARGENTINA, e.getKey());
            assertEquals(clubs, ed.getFinalStandings().size());
            assertEquals(ed.getFinalStandings().get(0).getClubId(), y.nacionalChampion());
            assertEquals(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.split(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, e.getKey())
                    .secondOpening(e.getKey()), y.nacionalOpening(), "the year's printed opening (ER66-06c)");
        }
        assertEquals(LocalDate.of(1968, 3, 3), years.get(1968).opening(), "1 March 1968 -> the Sunday (ER66-06c)");
        assertEquals(LocalDate.of(1967, 12, 17), years.get(1967).nacionalLast(), "17 December 1967 (sourced)");
    }

    /**
     * ARG67-05b: every year's Torneo Regional 1967-72 is played from its rows' clubs that are in the world, group by
     * group; the Nacional takes each group's winner, the plazas fijas of 1970-72 (FIXED edges) and the play-off
     * edges' clubs (1969's fifth place, 1972's repechaje), and no club that lost its group otherwise.
     */
    @Test
    void theRegionalsOf1967To1972FeedTheNacionalsInteriorClubs() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        String arg = ForeignLeagues.ARGENTINA;
        for (int year = 1967; year <= 1972; year++) {
            CompetitionEdition rg = SplitYear.regionalOf(game, "argentine-torneo-regional", year);
            assertNotNull(rg, year + ": the Regional's edition");
            assertFalse(rg.getFinalStandings().isEmpty(), year + ": its groups are played");
            com.rndmodgames.futtoboru.engine.cup.Qualification.Rule regionalRow = com.rndmodgames.futtoboru.engine.cup.Qualification
                    .at("argentine-torneo-regional", year);
            int groups = 0;
            for (com.rndmodgames.futtoboru.engine.cup.Qualification.Edge e : regionalRow
                    .edges(com.rndmodgames.futtoboru.engine.cup.Qualification.INVITATION)) {
                groups++;
                // ARG67-28 (D31): ARG67-25 names Sportivo Guzman in 1967 group A, a club of the 1967 world only (ARG67-17
                // holds it out of the 1965 one): the group is played by the clubs this world holds
                assertTrue(e.clubs().stream().anyMatch(d -> db.getClubByDataId(d) != null), year + " " + e.stage() + ": clubs exist");
            }
            if (RegionalBracket.at("argentine-torneo-regional", year) == null) {
                assertEquals(groups, rg.getSections().size(), year + ": one section per printed group with a club in the world");
            }
            List<Long> nacional = SplitYear.nacionalOf(game, arg, year).getParticipantClubsIds();
            com.rndmodgames.futtoboru.engine.cup.Qualification.Rule nacionalRow = SplitYear.nacionalRule(SplitYear.nacionalId(arg, year), year);
            Set<Long> allowedLosers = new HashSet<>();
            for (com.rndmodgames.futtoboru.engine.cup.Qualification.Edge e : nacionalRow.edges()) {
                if (com.rndmodgames.futtoboru.engine.cup.Qualification.FIXED.equals(e.source())
                        || com.rndmodgames.futtoboru.engine.cup.Qualification.PLAYOFF.equals(e.source())) {
                    for (String d : e.clubs()) {
                        Club c = db.getClubByDataId(d);
                        assertNotNull(c, d + " is in the world");
                        allowedLosers.add(c.getId());
                        if (com.rndmodgames.futtoboru.engine.cup.Qualification.FIXED.equals(e.source())) {
                            assertTrue(nacional.contains(c.getId()), year + " plaza fija " + d);
                        }
                    }
                }
            }
            for (CupSection sec : rg.getSections()) {
                assertTrue(nacional.contains(sec.getRows().get(0).getClubId()), year + " group winner is in the Nacional");
                for (int i = 1; i < sec.getRows().size(); i++) {
                    Long loser = sec.getRows().get(i).getClubId();
                    assertTrue(!nacional.contains(loser) || allowedLosers.contains(loser), year + ": a group's loser is out");
                }
            }
            for (Long id : nacional) {
                assertTrue(game.getClubById(id).getPlayers() != null && !game.getClubById(id).getPlayers().isEmpty(),
                        year + ": every entrant has a squad");
            }
        }
        // ARG67-28: 1970 is a four-stage bracket of 18 clubs (4 + 6 + 4 + 2 two-legged ties); its sections are the final
        // stage's two ties, winner first
        assertEquals(2, SplitYear.regionalOf(game, "argentine-torneo-regional", 1970).getSections().size(), "1970: two winners");
        assertEquals(2 * (4 + 6 + 4 + 2), regional.get(1970).size(), "1970: every tie's two legs are played");
        assertTrue(regional.get(1970).stream().allMatch(m -> m.getBracketPath().startsWith(RegionalBracket.PATH)));
        assertEquals(7, SplitYear.regionalOf(game, "argentine-torneo-regional", 1971).getSections().size(), "1971: seven groups");
        assertEquals(3, SplitYear.regionalOf(game, "argentine-torneo-regional", 1972).getSections().size(), "1972: three groups");
        assertTrue(regional.get(1968).stream().allMatch(m -> m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1968, 8, 18))),
                "1968: the Regional ends with the printed final stage (11-17 August)");
    }

    /**
     * ARG67-05a: the 1967 Torneo Regional is played from the rows' clubs that are in the world (groups A and C of two,
     * B and D of one), on Sundays before the Nacional's qualification day; its four group winners, whoever they are,
     * play the Nacional, and the clubs that lost a group do not.
     */
    @Test
    void the1967RegionalIsPlayedAndItsGroupWinnersEnterTheNacional() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        CompetitionEdition rg = SplitYear.regionalOf(game, "argentine-torneo-regional", 1967);
        assertNotNull(rg, "the Regional's edition");
        assertEquals(4, rg.getSections().size());
        List<Integer> sizes = new ArrayList<>();
        List<Long> winners = new ArrayList<>();
        Set<Long> losers = new HashSet<>();
        for (CupSection s : rg.getSections()) {
            sizes.add(s.getClubIds().size());
            winners.add(s.getRows().get(0).getClubId());
            for (int i = 1; i < s.getRows().size(); i++) {
                losers.add(s.getRows().get(i).getClubId());
            }
        }
        // ARG67-17: the printed entrants that have a sourced club record are in the world: groups of 3, 4, 6 and 6
        // (ARG67-27: Sportivo Guzman is in the 1965 world too, group A: 4; Tesorieri joins group B: 5)
        assertEquals(List.of(4, 5, 6, 6), sizes, "groups A to D: the sourced clubs that are in the world");
        assertEquals(4 * 3 + 5 * 4 + 6 * 5 + 6 * 5, regional1967.size(), "every group home and away");
        for (Match m : regional1967) {
            assertEquals(java.time.DayOfWeek.SUNDAY, m.getMatchDateTime().getDayOfWeek());
            assertTrue(m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1967, 8, 20)), "before the 20 August");
            assertTrue(m.getBracketPath().startsWith(SplitYear.REGIONAL));
        }
        assertEquals(4, new HashSet<>(winners).size());
        assertFalse(rg.getFinalStandings().isEmpty(), "done once every group is played");
        List<Long> nacional = SplitYear.nacionalOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967)
                .getParticipantClubsIds();
        assertEquals(16, nacional.size());
        assertEquals(winners, nacional.subList(12, 16), "the group winners, group A first, after the twelve");
        for (Long loser : losers) {
            assertFalse(nacional.contains(loser), "a club that lost its group is out of the Nacional");
        }
    }

    /**
     * FIX-NAC67-E (D85, RSSSF arg67/arg68): after the 1967 and 1968 Metropolitano the 9th to 11th of each zone and
     * Primera B's first four play the Reclasificatorio, one table home and away; its first six play the Primera next
     * year, the other four Primera B, from the game's own results
     */
    @Test
    void theReclasificatorioOf1967And1968IsPlayedAndItsFirstSixPlayThePrimera() {
        for (int year : List.of(1967, 1968)) {
            CompetitionEdition metro = SplitYear.metropolitanoOf(game, ForeignLeagues.ARGENTINA, year);
            CompetitionEdition stage = null;
            for (com.rndmodgames.futtoboru.data.Competition c : game.getAllLeagues()) {
                if ("argentine-reclasificatorio".equals(c.getDataId())) {
                    for (CompetitionEdition e : c.getEditions()) {
                        if (e.getName().endsWith(" " + year)) {
                            stage = e;
                        }
                    }
                }
            }
            assertNotNull(stage, year + ": the Reclasificatorio is played");
            assertEquals(10, stage.getParticipantClubsIds().size(), year + ": ten clubs");
            assertEquals(90, reclass.get(year).size(), year + ": home and away, 90 matches");
            for (CupSection z : metro.getSections()) {
                List<LeagueStandingRow> rows = new ArrayList<>(z.getRows());
                rows.sort(java.util.Comparator.comparing(LeagueStandingRow::getPosition));
                for (int place = 9; place <= 11; place++) {
                    assertTrue(stage.getParticipantClubsIds().contains(rows.get(place - 1).getClubId()),
                            year + ": the zone's " + place + "th plays it");
                }
                assertFalse(stage.getParticipantClubsIds().contains(rows.get(7).getClubId()), "the 8th does not");
            }
            assertEquals(10, stage.getFinalStandings().size(), year + ": its final table");
            Set<Long> next = new HashSet<>();
            for (CupSection z : SplitYear.metropolitanoOf(game, ForeignLeagues.ARGENTINA, year + 1).getSections()) {
                next.addAll(z.getClubIds());
            }
            assertEquals(22, next.size(), year + 1 + ": 22 clubs");
            int up = 0;
            for (LeagueStandingRow r : stage.getFinalStandings()) {
                boolean upper = primeraOf.get(year).contains(r.getClubId());
                boolean lower = primeraBOf.get(year).contains(r.getClubId());
                assertTrue(upper != lower, "an entrant of one level");
                assertEquals(r.getPosition() <= 6, next.contains(r.getClubId()),
                        year + ": place " + r.getPosition() + " of the Reclasificatorio decides the Primera");
                up += r.getPosition() <= 6 && lower ? 1 : 0;
            }
            for (Long id : primeraOf.get(year)) {
                assertTrue(next.contains(id) || stage.getParticipantClubsIds().contains(id),
                        "a club not in the stage keeps its place");
            }
            for (Long id : next) {
                assertTrue(primeraOf.get(year).contains(id) || primeraBOf.get(year).contains(id), "no club of C or D");
            }
            System.out.println("FIX-NAC67-E " + year + ": " + up + " up from Primera B through the Reclasificatorio");
        }
    }

    /** FIX-SQUADTARGET, FIX-NAC67-E: the player's club sent down by the Reclasificatorio reads its place there (D46) */
    @Test
    void aRelegatedPlayerClubsLetterSaysWhyWithTheRuleAndThePlace() {
        CompetitionEdition stage = null;
        for (com.rndmodgames.futtoboru.data.Competition c : game.getAllLeagues()) {
            if ("argentine-reclasificatorio".equals(c.getDataId())) {
                stage = c.getEditions().get(0);
            }
        }
        assertNotNull(stage);
        List<LeagueStandingRow> rows = new ArrayList<>(stage.getFinalStandings());
        rows.sort(java.util.Comparator.comparing(LeagueStandingRow::getPosition));
        Long was = game.getOwner().getCurrentClubId();
        Club down = null;
        for (LeagueStandingRow r : rows) {
            if (r.getPosition() > 6 && primeraOf.get(1967).contains(r.getClubId()) && !r.getClubId().equals(was)) {
                down = game.getClubById(r.getClubId());
            }
        }
        org.junit.jupiter.api.Assumptions.assumeTrue(down != null, "a Primera club went down through the stage");
        League primera = Leagues.byDataId(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA);
        int before = game.getAllMessages().size();
        game.getOwner().setCurrentClubId(down.getId());
        try {
            PyramidRollCall.ownLetter(game, primera, 1968, down, app.getGameEngine().getMessageManager());
        } finally {
            game.getOwner().setCurrentClubId(was);
        }
        List<com.rndmodgames.futtoboru.data.Message> sent = game.getAllMessages().subList(before, game.getAllMessages().size())
                .stream().filter(m -> PyramidRollCall.MSG_MOVES.equals(m.getMessageType())).toList();
        assertEquals(1, sent.size(), "one letter, to the player's club");
        String text = sent.get(0).getPlainTextMessage();
        assertTrue(sent.get(0).getTitle().contains("relegated"), sent.get(0).getTitle());
        assertTrue(text.contains("Reclasificatorio sends its first six to the "), text);
        assertTrue(text.contains(" of ten"), "the place of the stage's table, in words: " + text);
        assertTrue(!text.contains("move_why") && !text.contains("{") && !text.contains("argentina-afa"), text);
    }

    @Test
    void bothChampionsOfEachYearAreInTheHistory() {
        for (int year : years.keySet()) {
            boolean metro = false;
            boolean nacional = false;
            for (HistoryEntry h : history) {
                if (!String.valueOf(year).equals(h.season) || h.winner == null) {
                    continue;
                }
                metro |= h.winner.equals(game.getClubById(years.get(year).metroChampion()).getName()) && !h.cup
                        && !h.competition.startsWith("Nacional");
                nacional |= h.competition.startsWith("Nacional")
                        && h.winner.equals(game.getClubById(years.get(year).nacionalChampion()).getName());
            }
            assertTrue(metro, year + " Metropolitano champion in the history");
            assertTrue(nacional, year + " Nacional champion in the history");
        }
    }

    @Test
    void the1968YearRollsOverAndSplitsAgain() {
        assertTrue(years.containsKey(1968));
        CompetitionEdition m67 = SplitYear.metropolitanoOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967);
        CompetitionEdition m68 = SplitYear.metropolitanoOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1968);
        assertNotEquals(m67.getId(), m68.getId());
        assertNotNull(SplitYear.nacionalOf(game, com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1968));
        assertTrue(Leagues.inTwoLeagues(game).isEmpty(), "the one-league rule holds");
        assertNull(Leagues.byDataId(game, SplitYear.nacionalId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1968)), "the Nacional is a competition, not a league");
    }
}
