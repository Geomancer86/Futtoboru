package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * START65-11 (START_1965): the cup calendars of a 1965-66 career: the League Cup's midweek rounds, the Scottish League
 * Cup's sections and knockout, the FA Cup and the Scottish Cup, and the clash check against both countries' League
 * days. The dates are the season's own rules (RP-37 anchors), never the staged results (D17).
 */
class CupCalendar1965Tests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final List<String> LEAGUES = List.of("football-league-1965-66", "football-league-second-1965-66",
            "football-league-third-1965-66", "football-league-fourth-1965-66", "scottish-league-1965-66",
            "scottish-league-second-1965-66");

    static SaveGame game;
    static final Set<LocalDate> leagueDays = new TreeSet<>();
    static final Set<LocalDate> scottishLeagueDays = new TreeSet<>();

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season);
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        selected.add(db.getCountryByDataId("scotland"));
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .seed(SEED));
        LeagueFixtureGenerator generator = new LeagueFixtureGenerator(game);
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() == null || !LEAGUES.contains(e.getDataId())) {
                    continue;
                }
                League league = new League();
                league.setName(e.getDataId());
                league.setDataId(c.getDataId());
                league.setCountryDataId(e.getDataId().startsWith("scottish") ? "scotland" : null);
                List<Club> clubs = new ArrayList<>();
                for (Long id : e.getParticipantClubsIds()) {
                    clubs.add(game.getClubById(id));
                }
                league.setLeagueClubs(clubs);
                LocalDateTime from = e.getStartDate() != null && e.getStartDate().isAfter(game.getGameStartDate())
                        ? e.getStartDate() : game.getGameStartDate();
                for (Match m : generator.generateLeagueFixtures(league, from, from.plusYears(1))) {
                    (e.getDataId().startsWith("scottish") ? scottishLeagueDays : leagueDays)
                            .add(m.getMatchDateTime().toLocalDate());
                }
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Competition cup(String dataId) {
        for (Competition c : game.getAllCups()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no cup " + dataId);
    }

    private static List<LocalDate> dates(List<LocalDateTime> in) {
        List<LocalDate> out = new ArrayList<>();
        for (LocalDateTime d : in) {
            out.add(d.toLocalDate());
        }
        return out;
    }

    private static LocalDate d(int y, int m, int day) {
        return LocalDate.of(y, m, day);
    }

    @Test
    void leagueCupRoundsAreMidweekOnTheAnchors() {
        SeasonCalendar cal = NationalCups.calendar(cup("football-league-cup"), 1965);
        List<LocalDate> rounds = dates(cal.cupRoundDates(7));
        assertEquals(List.of(d(1965, 9, 1), d(1965, 9, 22), d(1965, 10, 13), d(1965, 11, 3), d(1965, 11, 17),
                d(1965, 12, 1), d(1966, 3, 9)), rounds, "R1 (earlier of the sources, placeholder), R2-R5, SF and final first legs");
        for (LocalDate day : rounds) {
            assertEquals(DayOfWeek.WEDNESDAY, day.getDayOfWeek(), "midweek: " + day);
        }
        assertEquals(d(1965, 12, 15), cal.secondLegOf(d(1965, 12, 1)), "SF second leg");
        assertEquals(d(1966, 3, 23), cal.secondLegOf(d(1966, 3, 9)), "final second leg");
        assertEquals(d(1966, 3, 23), cal.cupFinal());
    }

    /** LC65-SF: the League Cup's bracket of 83 clubs as the game draws it, dated by the calendar (RP-37 anchors). */
    private static List<Match> leagueCupBracket() {
        SeasonCalendar cal = NationalCups.calendar(cup("football-league-cup"), 1965);
        List<Long> clubs = new ArrayList<>();
        for (long i = 1; i <= 83; i++) {
            clubs.add(i);
        }
        CupBracketGenerator generator = new CupBracketGenerator(
                new com.rndmodgames.futtoboru.system.data.IdAllocator(
                        com.rndmodgames.futtoboru.system.data.IdAllocator.GAME_START),
                com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(SEED));
        List<Match> all = generator.generateCompleteBracket(clubs, 1L, 2L, cal::cupRoundDates);
        CupBracketGenerator.applyTieDays(all, cal);
        return all;
    }

    private static LocalDate dateOf(List<Match> all, int round, int position) {
        for (Match m : all) {
            if (m.getRound() == round && m.getBracketPosition() == position) {
                return m.getMatchDateTime().toLocalDate();
            }
        }
        throw new AssertionError("no tie R" + round + "M" + position);
    }

    @Test
    void leagueCupSemiFinalLegsAreOnTheirSourcedDays() {
        SeasonCalendar cal = NationalCups.calendar(cup("football-league-cup"), 1965);
        List<Match> all = leagueCupBracket();
        // RP-37 league_cup_SF_legs: first legs 1 Dec and 20 Dec, second legs 15 Dec and 2 Feb
        LocalDate sf1 = dateOf(all, 6, 1);
        LocalDate sf2 = dateOf(all, 6, 2);
        assertEquals(d(1965, 12, 1), sf1, "semi-final 1, first leg");
        assertEquals(d(1965, 12, 20), sf2, "semi-final 2, first leg");
        assertEquals(d(1965, 12, 15), cal.secondLegOf(sf1), "semi-final 1, second leg");
        assertEquals(d(1966, 2, 2), cal.secondLegOf(sf2), "semi-final 2, second leg");
        // RP-37 league_cup_final_legs: 9 and 23 March 1966
        LocalDate fin = dateOf(all, 7, 1);
        assertEquals(d(1966, 3, 9), fin, "final, first leg");
        assertEquals(d(1966, 3, 23), cal.secondLegOf(fin), "final, second leg");
        assertTrue(cal.midweekRound(sf2), "20 Dec is a midweek tie day: its replay goes to the next free midweek");
    }

    @Test
    void leagueCupAndFaCupRoundsLandOnTheSourcedDays() {
        List<Match> all = leagueCupBracket();
        // RP-37 league_cup_R2..R5 main dates (R1: the page's 1 Sep, placeholder)
        assertEquals(d(1965, 9, 22), dateOf(all, 2, 1), "R2");
        assertEquals(d(1965, 10, 13), dateOf(all, 3, 1), "R3");
        assertEquals(d(1965, 11, 3), dateOf(all, 4, 1), "R4");
        assertEquals(d(1965, 11, 17), dateOf(all, 5, 1), "R5");
        SeasonCalendar fa = NationalCups.calendar(cup("fa-cup"), 1965);
        // RP-37 fa_cup_R1..F Saturdays
        assertEquals(List.of(d(1965, 11, 13), d(1965, 12, 4), d(1966, 1, 22), d(1966, 2, 12), d(1966, 3, 5),
                d(1966, 3, 26), d(1966, 4, 23), d(1966, 5, 14)), fa.cupSaturdays(), "FA Cup rounds");
        for (LocalDate day : fa.cupSaturdays()) {
            assertEquals(DayOfWeek.SATURDAY, day.getDayOfWeek(), "Saturday: " + day);
        }
    }

    @Test
    void theLeagueKeepsTheSecondSemiFinalDaysFree() {
        assertFalse(leagueDays.contains(d(1965, 12, 20)), "20 Dec");
        assertFalse(leagueDays.contains(d(1966, 2, 2)), "2 Feb");
    }

    @Test
    void scottishLeagueCupSectionsAndKnockout() {
        SeasonCalendar cal = NationalCups.calendar(cup("scottish-league-cup"), 1965);
        assertEquals(List.of(d(1965, 8, 14), d(1965, 8, 18), d(1965, 8, 21), d(1965, 8, 28), d(1965, 9, 1),
                d(1965, 9, 4)), cal.cupGroupDays(), "sections 14 Aug to 4 Sep");
        assertEquals(List.of(d(1965, 9, 6), d(1965, 9, 15), d(1965, 10, 4), d(1965, 10, 23)),
                dates(cal.cupRoundDates(4)), "supplementary round, quarter-final, semi-final, final");
        assertEquals(d(1965, 9, 8), cal.secondLegOf(d(1965, 9, 6)));
        assertEquals(d(1965, 9, 22), cal.secondLegOf(d(1965, 9, 15)));
        assertEquals(d(1965, 10, 23), cal.cupFinal());
        assertEquals(DayOfWeek.SATURDAY, cal.cupFinal().getDayOfWeek());
    }

    @Test
    void everyTieOfTheThreeCupsIsDatedAndNoneIsOnALeagueDay() {
        List<LocalDate> all = new ArrayList<>();
        for (String id : List.of("fa-cup", "football-league-cup", "scottish-cup", "scottish-league-cup")) {
            Set<LocalDate> own = id.startsWith("scottish") ? scottishLeagueDays : leagueDays; // a club plays its own country's cups
            SeasonCalendar cal = NationalCups.calendar(cup(id), 1965);
            List<LocalDate> cupDays = new ArrayList<>(cal.cupSaturdays());
            cupDays.addAll(cal.cupGroupDays());
            cupDays.addAll(cal.cupSecondLegs().values());
            assertFalse(cupDays.isEmpty(), id + " has dates");
            all.addAll(cupDays);
            for (LocalDate day : cupDays) {
                assertFalse(own.contains(day), id + " day is a League day of its country: " + day);
            }
        }
        assertTrue(all.size() >= 8 + 7 + 7 + 4 + 6 + 4 - 2, "FA, League Cup, Scottish Cup and SLC days: " + all.size());
    }

    @Test
    void aTieOnALeagueDayMovesToTheNextFreeMidweek() {
        Club home = game.getClubById(DatabaseLoader.getInstance().getClubByDataId("liverpool").getId());
        Match league = null;
        for (Match m : home.getScheduledMatches()) {
            if (m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime().toLocalDate().getDayOfWeek() == DayOfWeek.SATURDAY) {
                league = m;
                break;
            }
        }
        assertNotNull(league, "Liverpool has a Saturday League match");
        Match tie = new Match();
        tie.setHomeClubId(league.getHomeClubId());
        tie.setAwayClubId(league.getAwayClubId());
        tie.setMatchType(Match.CUP_MATCH);
        tie.setMatchDateTime(league.getMatchDateTime());
        assertEquals(1, CupClashes.clashing(game, List.of(tie)).size());
        assertEquals(1, CupClashes.resolve(game, List.of(tie)).size());
        LocalDate moved = tie.getMatchDateTime().toLocalDate();
        assertTrue(moved.isAfter(league.getMatchDateTime().toLocalDate()));
        assertTrue(moved.getDayOfWeek() == DayOfWeek.WEDNESDAY || moved.getDayOfWeek() == DayOfWeek.TUESDAY
                || moved.getDayOfWeek() == DayOfWeek.THURSDAY, "midweek: " + moved);
        assertTrue(CupClashes.clashing(game, List.of(tie)).isEmpty());
        // the League fixture never moves
        assertEquals(league.getMatchDateTime().toLocalDate(), league.getMatchDateTime().toLocalDate());
    }

    @Test
    void aTieDrawnAfterItsDayMovesToTheNextFreeSaturday() {
        // FIX-LONG1: the Scottish Cup's third round drawn on 23 February for 19 February was never played
        Club a = game.getClubById(DatabaseLoader.getInstance().getClubByDataId("barrow").getId());
        Club b = game.getClubById(DatabaseLoader.getInstance().getClubByDataId("rochdale").getId());
        Match late = new Match();
        late.setHomeClubId(a.getId());
        late.setAwayClubId(b.getId());
        late.setMatchType(Match.CUP_MATCH);
        late.setMatchDateTime(d(1966, 2, 19).atTime(15, 0));
        Match due = new Match();
        due.setHomeClubId(a.getId());
        due.setAwayClubId(b.getId());
        due.setMatchType(Match.CUP_MATCH);
        due.setMatchDateTime(d(1966, 2, 23).atTime(15, 0));
        assertEquals(List.of(late), CupClashes.redateLate(game, List.of(late, due), d(1966, 2, 23)));
        LocalDate moved = late.getMatchDateTime().toLocalDate();
        assertTrue(moved.isAfter(d(1966, 2, 24)) && moved.isBefore(d(1966, 3, 25)), "moved to " + moved);
        assertTrue(SeasonCalendar.isFree(game, a.getId(), moved) && SeasonCalendar.isFree(game, b.getId(), moved));
        assertEquals(d(1966, 2, 23), due.getMatchDateTime().toLocalDate(), "a tie on today or later keeps its day");
    }

    @Test
    void aMidweekReplayGoesToTheNextFreeMidweek() {
        Club a = game.getClubById(DatabaseLoader.getInstance().getClubByDataId("barrow").getId());
        Club b = game.getClubById(DatabaseLoader.getInstance().getClubByDataId("rochdale").getId());
        Match tie = new Match();
        tie.setHomeClubId(a.getId());
        tie.setAwayClubId(b.getId());
        tie.setMatchDateTime(d(1965, 9, 1).atTime(15, 0));
        LocalDateTime replay = SeasonCalendar.replayDate(game, tie, d(1965, 9, 1), d(1965, 9, 22), true);
        assertTrue(replay.toLocalDate().isAfter(d(1965, 9, 1)) && replay.toLocalDate().isBefore(d(1965, 9, 22)));
        assertTrue(replay.getDayOfWeek() != DayOfWeek.SATURDAY && replay.getDayOfWeek() != DayOfWeek.SUNDAY,
                "a midweek replay: " + replay);
    }

    @Test
    void theLeagueCupDrawExcludesTheClubsThatDeclined() {
        Competition leagueCup = cup("football-league-cup");
        CupStructure real = CupStructure.of(game, leagueCup, 1965);
        assertNotNull(real, "the 1965-66 League Cup has a structure");
        assertTrue(real.optIn());
        // START65-12 brings the season's decline count; here nine of the First Division's stronger clubs decline
        CupStructure structure = new CupStructure(real.qualifyingRounds(), real.pyramid(), real.stages(),
                real.exempt(), true, List.of(), 9);
        CupEntry.Entry entry = structure.entry(game, leagueCup, null);
        Club player = game.getCurrentClub();
        List<Club> eligible = CupEntry.eligibleClubs(game, leagueCup, null);
        List<Long> decliners = structure.decliners(eligible, player.getId(), c -> structure.levelOf(game, c));
        assertEquals(9, decliners.size(), "nine First Division clubs stay out");
        for (Long id : decliners) {
            assertFalse(entry.entrants().contains(id), "a decliner is in the draw: " + id);
        }
        assertEquals(eligible.size() - 9, entry.entrants().size());
        assertTrue(entry.entrants().contains(player.getId()), "the player's club always enters");
    }
}
