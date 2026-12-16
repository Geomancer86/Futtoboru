package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.api.Tag;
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
@Tag("slow") // D111: 37 s, over the 2 s of a per-merge test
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
    static void loadBundles() {
        for (String name : BUNDLES) {
            // BUNDLE-FRAG: the bundle as the game sees it (base bundle plus the language fragments)
            Properties p = com.rndmodgames.localization.BundleFragments.builtIn(name.substring("BaseBundle_".length()));
            assertNotNull(p, name);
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
        assertTrue(body.contains("Ross of Preston North End") && body.contains("Great"), body); // D46: a word, not 8.5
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

    /** ALL-01f: another league's table is printed under its own name and never mixed into the player's League table. */
    @Test
    void anotherLeaguesTableStaysItsOwn() {
        play(LocalDate.of(1888, 10, 6), week());
        Club darwen = club("Darwen", "Smith", "Brown");
        Club sheffield = club("Sheffield Wednesday", "Jones", "Green");
        darwen.setPoints(5);
        darwen.setMatchesPlayed(3);
        sheffield.setPoints(2);
        sheffield.setMatchesPlayed(3);
        League alliance = new League();
        alliance.setId(game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setLeagueClubs(new ArrayList<>(List.of(darwen, sheffield)));
        game.getMainAuthority().getLeagues().add(alliance);

        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();

        int leagueAt = body.indexOf(WeeklyPaper.HEADING + "The Football League Table");
        int allianceAt = body.indexOf(WeeklyPaper.HEADING + "The Football Alliance Table");
        assertTrue(leagueAt >= 0 && allianceAt > leagueAt, body);
        String league = body.substring(leagueAt, allianceAt);
        String other = body.substring(allianceAt);
        assertTrue(league.contains("Preston North End") && !league.contains("Darwen") && !league.contains("Sheffield"), league);
        assertTrue(other.contains("1. Darwen") && other.contains("2. Sheffield Wednesday"), other);
        assertFalse(other.substring(0, other.indexOf("\n\n")).contains("Preston"), other);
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
        assertEquals("The Northern Football Gazette — lunes 8 de octubre de 1888", es.getTitle()); // a masthead is a name, in data
        assertTrue(es.getPlainTextMessage().contains("Los Resultados de la Semana"), es.getPlainTextMessage());
    }

    /** GAPS-1: a move between two AI clubs is a line of the week's transfers section, the fee in the seller's money */
    @Test
    void anAiToAiMoveIsPrintedInTheTransfersSection() {
        play(LocalDate.of(1888, 10, 6), week());
        Club blackpool = club("Blackpool", "Ball");
        Club everton = club("Everton", "Dick");
        Player ball = blackpool.getPlayers().get(0);
        Registration r = new Registration(ball.getId(), everton.getId(), 1888, LocalDateTime.of(1888, 10, 3, 11, 0));
        r.setFromClub(blackpool.getId());
        r.setStatus(Registration.APPROVED);
        r.setApproval(LocalDateTime.of(1888, 10, 3, 11, 0));
        game.getRegistrations().add(r);
        com.rndmodgames.futtoboru.data.recruitment.Approach a = new com.rndmodgames.futtoboru.data.recruitment.Approach(
                everton.getId(), blackpool.getId(), ball.getId(), 1000, r.getSigned(), r.getSigned());
        a.setFeePence(26_400_000);
        game.getApproaches().add(a);

        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();

        assertTrue(body.contains(WeeklyPaper.HEADING + "Transfers"), body);
        assertTrue(body.contains("Ball (Blackpool) to Everton, £110,000"), body);
        r.setApproval(LocalDateTime.of(1888, 9, 20, 11, 0)); // old news
        assertFalse(WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage()
                .contains("Transfers"));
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
        assertTrue(body.contains("Preston North End v Burnley: 4,200 through the turnstiles, \u00a3105."), body);
        assertTrue(body.contains("In all, 1 League matches drew 4,200 people and \u00a3105."), body);
        assertTrue(body.contains("The committee of Burnley is pleased with its secretary."), body);
        assertTrue(body.contains("Talk in the room was of the win"), body);
        assertTrue(body.contains(WeeklyPaper.HEADING + "Elsewhere"), body);
        // PRESS-FIN: a signing heard of is a rumour, with the reader's judgement of the paper (no numbers read yet)
        assertTrue(body.contains("Preston North End are said to have signed Robertson this week \u2014 a rumour; you count "
                + "this paper trustworthy (3 to 5 stars)."), body);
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

    @Test
    void anAiSecretarysMoveIsPrintedFromTheStoredMove() {
        play(LocalDate.of(1888, 10, 6), week());
        Club bolton = club("Bolton Wanderers", "Roberts");
        Club everton = club("Everton", "Dick");
        Person smith = new Person();
        smith.setId(game.getIdAllocator().nextId());
        smith.setName("J.");
        smith.setLastname("Smith");
        game.getAllPersons().add(smith);
        game.getSecretaryMoves().add(new com.rndmodgames.futtoboru.data.jobs.SecretaryMove(
                LocalDateTime.of(1888, 10, 3, 0, 0), smith.getId(), bolton.getId(), everton.getId()));
        // a move of the week before is old news
        game.getSecretaryMoves().add(new com.rndmodgames.futtoboru.data.jobs.SecretaryMove(
                LocalDateTime.of(1888, 9, 26, 0, 0), smith.getId(), everton.getId(), bolton.getId()));

        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();

        assertTrue(body.contains("Mr Smith leaves Bolton Wanderers for Everton; the Bolton Wanderers committee seeks a "
                + "secretary."), body);
        assertFalse(body.contains("leaves Everton"), body);
    }

    /** CAREER-06: an approach to the player's secretary that the paper heard of is printed; one it did not is not */
    @Test
    void anApproachThePaperHeardOfIsPrinted() {
        play(LocalDate.of(1888, 10, 6), week());
        Club everton = club("Everton", "Dick");
        Person owner = game.getOwner();
        owner.setId(game.getIdAllocator().nextId());
        owner.setLastname("Holt");
        com.rndmodgames.futtoboru.data.jobs.JobOpening opening = new com.rndmodgames.futtoboru.data.jobs.JobOpening();
        opening.setId(game.getIdAllocator().nextId());
        opening.setClubId(everton.getId());
        game.getActiveJobOpenings().add(opening);
        com.rndmodgames.futtoboru.data.jobs.JobOffer offer = new com.rndmodgames.futtoboru.data.jobs.JobOffer();
        offer.setId(game.getIdAllocator().nextId());
        offer.setApproach(true);
        offer.setRecipientId(owner.getId());
        offer.setJobOpeningId(opening.getId());
        offer.setOfferDate(LocalDateTime.of(1888, 10, 3, 0, 0));
        game.getPendingOffers().add(offer);

        String quiet = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();
        assertFalse(quiet.contains("Everton have written"), quiet);

        offer.setReported(true);
        String body = WeeklyPaper.build(game, MONDAY, text("BaseBundle_en_uk")).getPlainTextMessage();
        assertTrue(body.contains("It is said that Everton have written to Mr Holt of Burnley."), body);
    }

    // ------------------------------------------------------------------------------------- NP-04 regional papers

    private static Press.Paper paper(String id, String tone, List<String> favours, List<String> needles, int appetite) {
        return new Press.Paper(id, "The " + id + " Review", "A tagline", List.of(), tone, "newsprint", "heavy",
                "heading", "center", 1, "plain", favours, needles, appetite,
                List.of("{0} won {1}-{3} against {2}."), List.of("{0} drew {1}-{3} with {2}."),
                List.of("{0} lost {1}-{3} to {2}."), List.of("{0} took it {1}-{3} from {2}."),
                List.of("{0} lost it {1}-{3} to {2}."));
    }

    private Press threePapers() {
        preston.setDataId("preston-north-end");
        burnley.setDataId("burnley");
        return Press.of(List.of(paper("sober-one", "sober", List.of(), List.of(), 0),
                paper("loud-two", "partisan", List.of("preston-north-end"), List.of("burnley"), 1),
                paper("shout-three", "sensational", List.of("burnley"), List.of(), 2)));
    }

    private List<Message> issues(Press press) {
        return WeeklyPaper.buildAll(game, MONDAY, text("BaseBundle_en_uk"), press, press.all().get(0));
    }

    private static String section(String body, String heading) {
        int at = body.indexOf(WeeklyPaper.HEADING + heading);
        if (at < 0) {
            return "";
        }
        int end = body.indexOf("\n\n", at);
        return body.substring(at, end < 0 ? body.length() : end);
    }

    /** the numbers of a text, line by line: the facts that must not change from paper to paper */
    private static String numerals(String s) {
        return s.replaceAll("[^0-9\n]", "");
    }

    @Test
    void aSeededWeekGivesTheSamePaperEachTime() {
        play(LocalDate.of(1888, 10, 6), week());
        Press press = threePapers();
        List<Message> a = issues(press);
        List<Message> b = issues(press);
        assertEquals(3, a.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).getTitle(), b.get(i).getTitle());
            assertEquals(a.get(i).getPlainTextMessage(), b.get(i).getPlainTextMessage());
        }
    }

    @Test
    void twoPapersTellTheSameStoredFactsInDifferentWords() {
        play(LocalDate.of(1888, 10, 6), week());
        List<Message> all = issues(threePapers());
        String sober = all.get(0).getPlainTextMessage();
        String partisan = all.get(1).getPlainTextMessage();
        String sensational = all.get(2).getPlainTextMessage();

        // different words: the headings and the result lines are in each paper's tone
        assertTrue(sober.contains("The Week's Results"), sober);
        assertTrue(partisan.contains("The Week's Results, As We Saw Them"), partisan);
        assertTrue(sensational.contains("The Week's Great Battles!"), sensational);
        assertTrue(partisan.contains("Preston North End (1) against Burnley (1)."), partisan);
        assertTrue(sensational.contains("Preston North End 1, Burnley 1!"), sensational);

        // the same facts: the same clubs, goals, scorers and minutes in each paper's result section, the same table
        String soberResults = section(sober, "The Week's Results");
        for (String[] paperAndHeading : new String[][] { { partisan, "The Week's Results, As We Saw Them" },
                { sensational, "The Week's Great Battles!" } }) {
            String body = paperAndHeading[0];
            String results = section(body, paperAndHeading[1]);
            assertTrue(results.contains("Goals by Gordon (12'), Yates"), results);
            assertEquals(numerals(soberResults), numerals(results));
            assertEquals(section(sober, "The Football League Table"), section(body, "The Football League Table"));
            assertEquals(section(sober, "Leading Goal-Getters"), section(body, "Leading Goal-Getters"));
        }
        // the best man's mark is the one stored mark, in a word (D46), never the figure
        for (String body : List.of(sober, partisan, sensational)) {
            assertTrue(body.contains("Ross of Preston North End"), body);
            assertFalse(body.contains("8.5"), body);
        }
    }

    @Test
    void noPaperPrintsAHouseFactThatIsNotStored() {
        play(LocalDate.of(1888, 10, 6), week());
        List<Message> all = issues(threePapers());
        // a paper that favours or needles no club prints no house section
        assertFalse(all.get(0).getPlainTextMessage().contains("Of the Clubs We Follow"));
        // loud-two favours Preston and needles Burnley: each house line is the stored 1-1 draw, seen from its club
        String house = section(all.get(1).getPlainTextMessage(), "Our Own Clubs");
        assertTrue(house.contains("Preston North End drew 1-1 with Burnley."), house);
        // shout-three favours Burnley only
        String shout = section(all.get(2).getPlainTextMessage(), "THE CLUBS THAT MATTER!");
        assertTrue(shout.contains("Burnley drew 1-1 with Preston North End."), shout);
        for (Message m : all) {
            assertFalse(m.getPlainTextMessage().contains("{"), m.getPlainTextMessage());
        }
    }

    /** PRESS-01: the player's club (Burnley) lost 0-3 at Preston; the paper's relation with it is {@code relation}. */
    private String houseAboutADefeat(int relation, int needled) {
        Match m = play(LocalDate.of(1888, 10, 6), week());
        m.setHomeGoals(3);
        m.setAwayGoals(0);
        ClubCommittee committee = new ClubCommittee();
        committee.press().entry("sober-one").setRelation(relation);
        committee.press().entry("sober-one").setNeedled(needled);
        burnley.setCommittee(committee);
        return section(issues(threePapers()).get(0).getPlainTextMessage(), "Of the Clubs We Follow");
    }

    @Test
    void aPaperSouredAgainstTheClubNeedlesItsDefeatAndAWarmOneGoesEasy() {
        // no standing: the sober paper favours and needles nobody, so it prints no house line
        assertEquals("", houseAboutADefeat(0, 0));
        assertTrue(houseAboutADefeat(-40, 0).contains("Burnley lost it 0-3 to Preston North End."),
                "sour: the needle phrase after a defeat");
        assertTrue(houseAboutADefeat(0, 4).contains("Burnley lost it 0-3 to Preston North End."),
                "put out often and not won round: sharp too");
        String warm = houseAboutADefeat(40, 0);
        assertTrue(warm.contains("Burnley lost 0-3 to Preston North End."), warm);
        assertFalse(warm.contains("lost it"), warm);
    }

    @Test
    void theAppetiteForGossipPrintsMoreOfTheStoredLinesAndNeverAnInventedOne() {
        play(LocalDate.of(1888, 10, 6), week());
        Club bolton = club("Bolton Wanderers", "Roberts");
        Club derby = club("Derby County", "Spilsbury");
        game.getMainAuthority().getLeagues().get(0).getLeagueClubs().addAll(List.of(bolton, derby));
        Match other = new Match();
        other.setId(game.getIdAllocator().nextId());
        other.setMatchType(Match.LEAGUE_MATCH);
        other.setHomeClubId(bolton.getId());
        other.setAwayClubId(derby.getId());
        other.setMatchDateTime(LocalDate.of(1888, 10, 6).atTime(15, 30));
        other.setIsPlayed(true);
        other.setHomeGoals(3);
        other.setAwayGoals(0);
        bolton.getPlayedMatches().add(other);
        derby.getPlayedMatches().add(other);
        game.getRegistrations().add(new Registration(preston.getPlayers().get(3).getId(), preston.getId(), 1888,
                LocalDateTime.of(1888, 10, 4, 11, 0)));

        List<Message> all = issues(threePapers());
        List<String> quiet = List.of(section(all.get(0).getPlainTextMessage(), "Elsewhere").split("\n"));
        List<String> chatty = List.of(section(all.get(2).getPlainTextMessage(), "Elsewhere").split("\n"));
        assertEquals(2, quiet.size(), quiet.toString()); // the heading and one line
        assertEquals(3, chatty.size(), chatty.toString()); // the heading and two lines
        assertTrue(bare(chatty).containsAll(bare(quiet)), "the quiet paper's line is one of the chatty paper's: " + chatty);
        assertTrue(chatty.get(1).startsWith("Preston North End are said to have signed Robertson this week \u2014 a rumour;"),
                chatty.toString());
        assertTrue(chatty.get(1).contains("not to be trusted"), "the sensational paper's own word: " + chatty);
    }

    /** the lines without the rumour mark (each paper adds its own reliability to it) */
    private static List<String> bare(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String l : lines) {
            int at = l.indexOf(" \u2014 a rumour");
            out.add(at < 0 ? l : l.substring(0, at));
        }
        return out;
    }

    @Test
    void aRumourIsMarkedWithTheReadersJudgementWhichNarrowsWithEveryNumberKept() {
        play(LocalDate.of(1888, 10, 6), week());
        game.getRegistrations().add(new Registration(preston.getPlayers().get(3).getId(), preston.getId(), 1888,
                LocalDateTime.of(1888, 10, 4, 11, 0)));
        Press press = threePapers();
        Press.Paper loud = press.byId("loud-two");
        String first = section(WeeklyPaper.buildAll(game, MONDAY, text("BaseBundle_en_uk"), press, loud).get(0)
                .getPlainTextMessage(), "Elsewhere");
        assertTrue(first.contains("signed Robertson this week \u2014 a rumour; you count this paper fair (1.5 to "
                + "4.5 stars)."), first);
        // a season of numbers of the same paper kept: the reader knows it, the stars are exact
        for (int w = 0; w < 20; w++) {
            Message old = new Message();
            old.setMessageType(WeeklyPaper.MSG_TYPE);
            old.setActionData("loud-two");
            old.setMessageTime(MONDAY.minusWeeks(w + 1L).atStartOfDay());
            game.getAllMessages().add(old);
        }
        String later = section(WeeklyPaper.buildAll(game, MONDAY, text("BaseBundle_en_uk"), press, loud).get(0)
                .getPlainTextMessage(), "Elsewhere");
        assertTrue(later.contains("a rumour; you count this paper fair (3 stars)."), later);
    }

    @Test
    void theOtherPapersNumbersAreKeptAsBackNumbers() {
        play(LocalDate.of(1888, 10, 6), week());
        Press press = threePapers();
        List<Message> all = issues(press);
        assertEquals("sober-one", all.get(0).getActionData());
        assertEquals("loud-two", all.get(1).getActionData());
        assertEquals("shout-three", all.get(2).getActionData());
        all.get(0).setId(game.getIdAllocator().nextId());
        game.getAllMessages().add(all.get(0)); // the player's own, as the inbox delivers it
        for (Message m : all.subList(1, all.size())) {
            BackNumbers.archive(game, m, () -> game.getIdAllocator().nextId());
            assertTrue(Boolean.TRUE.equals(m.getIsDeleted()), "out of the tray");
        }
        for (Press.Paper p : press.all()) {
            List<BackNumbers.Issue> back = BackNumbers.issues(game, press, p.id());
            assertEquals(1, back.size(), p.id());
            assertEquals(MONDAY, back.get(0).date());
        }
        // a year later the other papers' numbers go, the player's own stays
        Message late = issues(press).get(1);
        late.setMessageTime(MONDAY.plusDays(BackNumbers.KEEP_DAYS + 7).atStartOfDay());
        BackNumbers.archive(game, late, () -> game.getIdAllocator().nextId());
        assertEquals(1, BackNumbers.issues(game, press, "loud-two").size());
        assertEquals(1, BackNumbers.issues(game, press, "sober-one").size());
        // an issue from before NP-04 (no paper id) belongs to the fallback paper
        all.get(0).setActionData(null);
        assertEquals("sober-one", BackNumbers.paperIdOf(all.get(0), press));
    }

    @Test
    void aPaperIsDataAndTheShippedOnesLoad() {
        Press press = Press.from(com.rndmodgames.futtoboru.system.data.GameData.loadDefault());
        assertTrue(press.all().size() >= 5, "five regional papers ship");
        Press.Paper lancashire = press.forRegion("lancashire");
        assertEquals("partisan", lancashire.tone());
        assertTrue(lancashire.favours().contains("preston-north-end"));
        assertEquals("sensational", press.forRegion("liverpool").tone());
        // a place no paper covers reads the fallback paper; the fallback has no region
        assertTrue(press.forRegion("scotland-west").regions().isEmpty());
        assertTrue(press.forRegion(null).regions().isEmpty());
        for (Press.Paper p : press.all()) {
            assertTrue(List.of("sober", "partisan", "sensational").contains(p.tone()), p.id());
            assertFalse(p.phrasesWin().isEmpty(), p.id());
        }
    }
}
