package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.engine.holiday.Milestones;
import com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-8 (D71 Q1/Q2/Q5, ARG-PRE part 1): New Game offers Argentina 1890, before any league. The world holds the two
 * clubs R-16 stages as founded in 1890 (St. Andrew's, Old Caledonians), strictly amateur (no wages; the under-the-table
 * lever open to both, AI alike); the secretary jumps ahead to the next milestone (the committee runs the club): the
 * Argentine Association Football League is founded on 7 March 1891 by its data with its five members (the other three
 * enter the world that day), and a second jump reaches the club's first League match, on or after 12 April 1891. No
 * real result is read to schedule it (D17): the fixtures are drawn by the generator on the league's calendar.
 */
@Tag("slow")
class StartSeason1890ArgentinaTests extends BaseTest {

    private static final long SEED = 1890L;
    private static final String SEASON = "1890";
    private static final List<String> FOUNDERS_1891 = List.of("st-andrews-athletic-ar", "old-caledonians",
            "buenos-aires-and-rosario-railway", "buenos-aires-football-club", "belgrano-football-club");

    static List<String> startable;
    static LocalDateTime gameStart;
    static List<String> argentineAtStart = new ArrayList<>();
    static Map<String, Integer> squads = new LinkedHashMap<>();
    static Map<String, String> paid = new LinkedHashMap<>();
    static Map<String, Boolean> strict = new LinkedHashMap<>();
    static Map<String, Boolean> leverOpen = new LinkedHashMap<>();
    static boolean leagueAtStart;
    static Milestones.Milestone first;
    static CommitteeHoliday.End firstEnd;
    static LocalDate afterFirstJump;
    static List<String> founders = new ArrayList<>();
    static LocalDate foundedLetterDay;
    static Milestones.Milestone second;
    static CommitteeHoliday.End secondEnd;
    static LocalDate afterSecondJump;
    static boolean leagueMatchToday;
    static String firstLetter;
    static String secondLetter;
    static int friendliesBeforeFounding;
    static boolean dissolvedBy1893;
    static boolean notDissolvedAtFounding;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, SEASON + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(SEASON, db.getStartSeason(), "the world is built for " + SEASON);
        startable = new ArrayList<>(db.getGameData().startableSeasons());
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("st-andrews-athletic-ar")).seed(SEED));
        gameStart = game.getGameStartDate();
        LocalDate day = gameStart.toLocalDate();
        for (Club club : game.getAllClubs()) {
            if (club.getCountry() == null || !"argentina".equals(club.getCountry().getDataId())) {
                continue;
            }
            argentineAtStart.add(club.getDataId());
            squads.put(club.getDataId(), club.getPlayers().size());
            strict.put(club.getDataId(), Amateurism.strict(game, club, day));
            leverOpen.put(club.getDataId(), AmateurismoMarron.openTo(game, club, day));
            for (PlayerContract pc : club.getPlayerContracts()) {
                if (pc.getWeeklyWage() != null && pc.getWeeklyWage().signum() > 0) {
                    paid.put(club.getDataId(), String.valueOf(pc.getWeeklyWage()));
                }
            }
        }
        leagueAtStart = Leagues.byDataId(game, "argentine-first-league") != null;
        dissolvedBy1893 = LeagueFoundingDay.dissolvedBy(db, "argentine-first-league", LocalDateTime.of(1893, 1, 1, 4, 0));
        notDissolvedAtFounding = !LeagueFoundingDay.dissolvedBy(db, "argentine-first-league",
                LocalDateTime.of(1891, 3, 7, 0, 0));

        // jump 1: to the founding of the league
        first = Milestones.next(game, db.getFoundedLeagues(), db::getCompetitionByDataId, day);
        assertNotNull(first, "a milestone after the start");
        CommitteeHoliday jump = app.getGameEngine().startHoliday(CommitteeHoliday.Until.MILESTONE, first.day());
        while ((firstEnd = jump.step()) == null) {
            // one day a step
        }
        afterFirstJump = game.getGameDate().toLocalDate();
        firstLetter = jump.finish().getPlainTextMessage(); // ARG-PLAY-8b: the digest letter
        friendliesBeforeFounding = friendlies(game, LocalDate.of(1891, 3, 7));
        // the founding day itself: Continue once, as the player would
        for (int i = 0; i < 6 && Leagues.byDataId(game, "argentine-first-league") == null; i++) {
            readMandatory(game);
            app.getGameEngine().continueGame();
        }
        League league = Leagues.byDataId(game, "argentine-first-league");
        if (league != null) {
            for (Long id : league.getEditions().get(0).getParticipantClubsIds()) {
                founders.add(game.getClubById(id).getDataId());
            }
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && LeagueFoundingDay.MSG_FOUNDED.equals(m.getMessageType()) && m.getMessageTime() != null
                    && m.getTitle() != null && m.getTitle().contains("Argentine")) {
                foundedLetterDay = m.getMessageTime().toLocalDate();
            }
        }

        // jump 2: to the club's first League match
        second = Milestones.next(game, db.getFoundedLeagues(), db::getCompetitionByDataId,
                game.getGameDate().toLocalDate());
        assertNotNull(second, "a milestone after the founding");
        CommitteeHoliday jump2 = app.getGameEngine().startHoliday(CommitteeHoliday.Until.MILESTONE, second.day());
        while ((secondEnd = jump2.step()) == null) {
            // one day a step
        }
        afterSecondJump = game.getGameDate().toLocalDate();
        secondLetter = jump2.finish().getPlainTextMessage();
        for (Match m : game.getCurrentClub().getScheduledMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime() != null
                    && m.getMatchDateTime().toLocalDate().equals(afterSecondJump)) {
                leagueMatchToday = true;
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static void readMandatory(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                m.setIsRead(true);
                m.setIsMandatory(false);
            }
        }
    }

    private static int friendlies(SaveGame game, LocalDate before) {
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH && seen.add(m.getId())
                        && m.getMatchDateTime().toLocalDate().isBefore(before)) {
                    // counted once
                }
            }
        }
        return seen.size();
    }

    @Test
    void newGameOffersArgentina1890BeforeAnyLeague() {
        assertTrue(startable.contains(SEASON), "startable: " + startable);
        assertEquals(LocalDateTime.of(1890, 1, 1, 4, 0), gameStart);
        assertEquals(new TreeSet<>(List.of("st-andrews-athletic-ar", "old-caledonians")),
                new TreeSet<>(argentineAtStart), "the two clubs R-16 stages as founded in 1890");
        assertFalse(leagueAtStart, "no league before 7 March 1891");
        for (Map.Entry<String, Integer> e : squads.entrySet()) {
            assertTrue(e.getValue() >= 11, e.getKey() + " has " + e.getValue() + " men");
        }
    }

    @Test
    void strictlyAmateurWithTheLeverForEveryClub() {
        assertTrue(paid.isEmpty(), "amateur clubs pay no wage: " + paid);
        assertFalse(strict.containsValue(false), "strictly amateur before the league: " + strict);
        assertFalse(leverOpen.containsValue(false), "the under-the-table lever, AI clubs too: " + leverOpen);
    }

    @Test
    void theDigestLetterNamesTheMilestoneReached() {
        assertTrue(firstLetter.contains("was founded on") && firstLetter.contains("1891")
                && firstLetter.contains(first.name()), "founding named: " + firstLetter);
        assertTrue(secondLetter.contains("first") && secondLetter.contains("match of"),
                "first League match named: " + secondLetter);
        assertFalse(secondLetter.contains("was founded on"), secondLetter);
    }

    @Test
    void theFirstJumpEndsOnTheFoundingDay() {
        assertEquals(Milestones.Kind.LEAGUE_FOUNDED, first.kind());
        assertEquals(LocalDate.of(1891, 3, 7), first.day());
        assertEquals(CommitteeHoliday.End.REACHED, firstEnd);
        assertEquals(LocalDate.of(1891, 3, 7), afterFirstJump);
        assertTrue(friendliesBeforeFounding > 0, "the two clubs played friendlies in 1890");
    }

    @Test
    void theLeagueIsFoundedOnItsDayWithItsFiveMembers() {
        assertEquals(LocalDate.of(1891, 3, 7), foundedLetterDay, "the founding letter");
        assertEquals(new TreeSet<>(FOUNDERS_1891), new TreeSet<>(founders));
        assertTrue(notDissolvedAtFounding, "its body stands in March 1891");
        assertTrue(dissolvedBy1893, "an 1893 start never founds it (its body is gone)");
    }

    @Test
    void theSecondJumpReachesTheFirstLeagueMatch() {
        assertEquals(Milestones.Kind.LEAGUE_MATCH, second.kind());
        assertFalse(second.day().isBefore(LocalDate.of(1891, 4, 12)), "not before 12 April 1891: " + second.day());
        assertEquals(CommitteeHoliday.End.REACHED, secondEnd);
        assertEquals(second.day(), afterSecondJump);
        assertTrue(leagueMatchToday, "the club's League match is today");
    }
}
