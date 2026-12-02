package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * F-09: the Monday newspaper builds from a scripted week (results with scorers, a table extract, the leading
 * scorers, talking points chosen from the stored events and ratings, the week's authority news), is not printed
 * outside the season, and every key it uses resolves in all four bundles.
 */
class WeeklyPaperTests {

    private static final List<String> BUNDLES = List.of("BaseBundle_en_us", "BaseBundle_en_uk", "BaseBundle_sp_sp",
            "BaseBundle_sp_la");
    private static final Map<String, Properties> bundles = new LinkedHashMap<>();
    private static final int HZ = 30;
    private static final long MIN = 60L * HZ;
    private static final int H = 0, A = 1;
    /** Monday 8 October 1888: the week before it ran 1 to 7 October (the match is Saturday 6th). */
    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 8);

    private SaveGame game;
    private Club preston;
    private Club burnley;

    @BeforeAll
    static void loadBundles() throws IOException {
        for (String name : BUNDLES) {
            Properties p = new Properties();
            try (InputStream in = WeeklyPaperTests.class.getResourceAsStream("/mods/language/" + name
                    + ".properties")) {
                assertNotNull(in, name);
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            bundles.put(name, p);
        }
    }

    private static Function<String, String> text(String bundle) {
        Properties p = bundles.get(bundle);
        return key -> p.getProperty(key, key);
    }

    @BeforeEach
    void world() {
        game = new SaveGame();
        game.setSeed(1888L);
        preston = club("Preston North End", "Trainer", "Howarth", "Holmes", "Robertson", "Russell", "Graham",
                "Gordon", "Ross", "Goodall", "Dewhurst", "Drummond");
        burnley = club("Burnley", "Kay", "Bury", "Lang", "Abrahams", "Friel", "Keenan", "Brady", "McKay", "Yates",
                "Gallocher", "Haresnape");
        preston.setPoints(6);
        preston.setMatchesPlayed(3);
        burnley.setPoints(1);
        burnley.setMatchesPlayed(3);
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setName("Football League");
        league.setLeagueClubs(new ArrayList<>(List.of(preston, burnley)));
        Authority authority = new Authority();
        authority.getLeagues().add(league);
        game.setMainAuthority(authority);
        Person owner = new Person();
        owner.setCurrentClubId(burnley.getId());
        game.setOwner(owner);
        game.setAllMessages(new ArrayList<>());
    }

    private Club club(String name, String... surnames) {
        Club club = new Club(name);
        club.setId(game.getIdAllocator().nextId());
        Stadium stadium = new Stadium();
        stadium.setName(name + " ground");
        stadium.setCapacity(10000);
        club.setStadium(stadium);
        for (String surname : surnames) {
            Person person = new Person();
            person.setId(game.getIdAllocator().nextId());
            person.setName("J.");
            person.setLastname(surname);
            Player player = new Player();
            player.setId(game.getIdAllocator().nextId());
            player.setPerson(person);
            club.getPlayers().add(player);
        }
        game.getAllClubs().add(club);
        return club;
    }

    private static TeamSheet sheet(Club club) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            sheet.setPlayerId(s, club.getPlayers().get(s).getId());
        }
        return sheet;
    }

    /** Ross (Preston) scores, Burnley's disputed goal stands, the ball grows heavy, Friel (Burnley) sent off. */
    private static MatchEventLog week() {
        MatchEventLog log = new MatchEventLog(HZ, 45, Surface.WET.ordinal(), 360);
        log.add(0, MatchEventType.KICK_OFF, H, MatchEvent.ref(H, 8), -1, 0, 0, 1);
        log.add(11 * MIN, MatchEventType.GOAL, H, MatchEvent.ref(H, 6), -1, 50, 1, 0);
        log.add(29 * MIN, MatchEventType.DISPUTED_GOAL, H, -1, -1, -50, 2,
                MatchEvent.appeal(1, 0, true, 0, false, 0) | MatchEvent.GOAL_STOOD);
        log.add(29 * MIN, MatchEventType.GOAL, A, MatchEvent.ref(A, 8), -1, -50, 2, 2);
        log.add(31 * MIN, MatchEventType.HEAVY_BALL, -1, -1, -1, 0, 0, 470);
        log.add(55 * MIN, MatchEventType.FOUL, A, MatchEvent.ref(A, 4), MatchEvent.ref(H, 9), 10, 4,
                MatchEvent.appeal(1, 0, true, 1, true, 1));
        log.add(55 * MIN, MatchEventType.SENDING_OFF, A, MatchEvent.ref(A, 4), -1, 10, 4, 0);
        log.add(90 * MIN - 1, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, 1 | (1 << 8));
        return log;
    }

    private Match play(LocalDate day, MatchEventLog log) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(burnley.getId());
        m.setMatchDateTime(day.atTime(15, 30));
        m.setIsPlayed(true);
        m.setHomeSheet(sheet(preston));
        m.setAwaySheet(sheet(burnley));
        int hg = 0;
        int ag = 0;
        for (MatchEvent g : log.of(MatchEventType.GOAL)) {
            boolean home = g.side() == com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME;
            (home ? m.getHomeGoalMinutes() : m.getAwayGoalMinutes()).add(g.minute());
            if (!g.ownGoal()) {
                (home ? m.getHomeScorerIds() : m.getAwayScorerIds()).add(
                        com.rndmodgames.futtoboru.engine.report.MatchEvents.personId(game, m, g.actor()));
            }
            if (home) {
                hg++;
            } else {
                ag++;
            }
        }
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setEventLog(log.encode());
        // everyone 6.0, Goodall (home slot 7) the man of the match with 8.5
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < 2 * TeamShape.SLOTS; i++) {
            r.append(i == 0 ? "" : ",").append(i == 7 ? 85 : 60);
        }
        m.setRatings(r + ";7");
        preston.getPlayedMatches().add(m);
        burnley.getPlayedMatches().add(m);
        return m;
    }

    private Message authorityNews(LocalDate day) {
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.AUTHORITY);
        m.setTitle("The Association's circular on the offside rule");
        m.setMessageTime(day.atStartOfDay());
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
        return m;
    }

    @Test
    void aScriptedWeekMakesAPaper() {
        play(LocalDate.of(1888, 10, 6), week());
        authorityNews(LocalDate.of(1888, 10, 4));

        Message paper = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk"));

        assertNotNull(paper);
        assertEquals(WeeklyPaper.MSG_TYPE, paper.getMessageType());
        assertEquals("The Northern Football Gazette — Monday 8 October 1888", paper.getTitle());
        String body = paper.getPlainTextMessage();
        // the result and its scorers
        assertTrue(body.contains("Preston North End 1, Burnley 1."), body);
        assertTrue(body.contains("Goal"), body);
        assertTrue(body.contains("Goals by Gordon (12'), Yates"), body);
        // the table extract: both clubs, the leader first
        assertTrue(body.indexOf("1. Preston North End") >= 0 && body.indexOf("2. Burnley") > body.indexOf("1. Pre"),
                body);
        // talking points chosen from the events and ratings: the umpires' verdict, the sending-off, the heavy ball, the best man
        assertTrue(body.contains("umpires"), body);
        assertTrue(body.contains("Friel of Burnley was ordered off"), body);
        assertTrue(body.contains("470 grammes"), body);
        assertTrue(body.contains("Ross of Preston North End") && body.contains("8.5"), body);
        // 2 to 4 talking points
        String points = body.substring(body.indexOf(WeeklyPaper.HEADING + "Talking Points"));
        points = points.substring(points.indexOf('\n') + 1);
        points = points.substring(0, points.indexOf("\n\n"));
        int lines = points.split("\n").length;
        assertTrue(lines >= 2 && lines <= WeeklyPaper.MAX_POINTS, points);
        // the authority news of the week is linked by its title, not copied
        assertTrue(body.contains("- The Association's circular on the offside rule"), body);
        assertFalse(body.contains("{") || body.contains("paper_"), body);
    }

    @Test
    void noPaperOutsideTheSeasonOrWithoutAWeek() {
        play(LocalDate.of(1888, 10, 6), week());
        // not a Monday
        assertNull(WeeklyPaper.build(game, MONDAY.plusDays(1), text("BaseBundle_en_uk")));
        // a quiet Monday: nothing was played in the week before it
        assertNull(WeeklyPaper.build(game, MONDAY.plusDays(14), text("BaseBundle_en_uk")));
        // close season: a Monday in June, even with a match in the week gone
        play(LocalDate.of(1889, 6, 1), week());
        LocalDate june = LocalDate.of(1889, 6, 3);
        assertEquals(java.time.DayOfWeek.MONDAY, june.getDayOfWeek());
        assertNull(WeeklyPaper.build(game, june, text("BaseBundle_en_uk")));
    }

    @Test
    void theManagerDeliversItOnce() {
        play(LocalDate.of(1888, 10, 6), week());
        Message paper = WeeklyPaper.build(game, MONDAY);
        assertNotNull(paper); // the default language resolves from the classpath
        assertEquals(LocalDateTime.of(1888, 10, 8, 0, 0), paper.getMessageTime());
    }

    @Test
    void spanishAndEveryKeyResolve() {
        play(LocalDate.of(1888, 10, 6), week());
        for (String name : BUNDLES) {
            for (String key : WeeklyPaper.keys()) {
                String value = bundles.get(name).getProperty(key);
                assertNotNull(value, name + ": " + key);
                assertFalse(value.isBlank(), name + ": " + key);
            }
            Message paper = WeeklyPaper.build(game, MONDAY, text(name));
            assertNotNull(paper, name);
            String all = paper.getTitle() + "\n" + paper.getPlainTextMessage();
            assertFalse(all.contains("{") || all.contains("paper_") || all.contains("msg_month"), name + ": " + all);
        }
        Message es = WeeklyPaper.build(game, MONDAY, text("BaseBundle_sp_sp"));
        assertEquals("La Gaceta del Fútbol del Norte — lunes 8 de octubre de 1888", es.getTitle());
        assertTrue(es.getPlainTextMessage().contains("Los Resultados de la Semana"), es.getPlainTextMessage());
    }

    @Test
    void theWeekPrintsGatesCommitteeMoodAndOneLineAboutAnotherClub() {
        Match m = play(LocalDate.of(1888, 10, 6), week());
        m.setAttendance(4200);
        m.setMatchRevenue(new java.math.BigDecimal("105.00"));
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(70);
        c.addMovers(List.of(new CommitteeMover(LocalDateTime.of(1888, 10, 7, 0, 0), CommitteeMover.WIN, true, 5,
                m.getId())));
        burnley.setCommittee(c);
        // a man signed by Preston on Thursday 4 October
        Registration r = new Registration(preston.getPlayers().get(3).getId(), preston.getId(), 1888,
                LocalDateTime.of(1888, 10, 4, 11, 0));
        game.getRegistrations().add(r);

        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();

        assertTrue(body.contains(WeeklyPaper.HEADING + "The Gates"), body);
        assertTrue(body.contains("Preston North End v Burnley: 4,200 through the turnstiles, \u00a3105.00."), body);
        assertTrue(body.contains("In all, 1 League matches drew 4,200 people and \u00a3105.00."), body);
        assertTrue(body.contains("The committee of Burnley is pleased with its secretary."), body);
        assertTrue(body.contains("Talk in the room was of the win"), body);
        assertTrue(body.contains(WeeklyPaper.HEADING + "Elsewhere"), body);
        assertTrue(body.contains("Preston North End are said to have signed Robertson this week."), body);
        assertFalse(body.contains("{") || body.contains("paper_"), body);
        // deterministic: the same week prints the same paper
        assertEquals(body, WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage());
    }

    @Test
    void anotherClubsResultFillsTheLineWhenNothingElseHappened() {
        play(LocalDate.of(1888, 10, 6), week());
        Club bolton = club("Bolton Wanderers", "Roberts");
        Club derby = club("Derby County", "Spilsbury");
        League league = game.getMainAuthority().getLeagues().get(0);
        league.getLeagueClubs().addAll(List.of(bolton, derby));
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(bolton.getId());
        m.setAwayClubId(derby.getId());
        m.setMatchDateTime(LocalDate.of(1888, 10, 6).atTime(15, 30));
        m.setIsPlayed(true);
        m.setHomeGoals(3);
        m.setAwayGoals(0);
        bolton.getPlayedMatches().add(m);
        derby.getPlayedMatches().add(m);

        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();

        assertTrue(body.contains("In another ground of the League: Bolton Wanderers 3, Derby County 0."), body);
        // no committee, no gates: those sections are left out
        assertFalse(body.contains("The Committee Room") || body.contains("The Gates"), body);
    }
}
