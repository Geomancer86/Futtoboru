package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.era.Hazards.Kind;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * W-10b: fraud by an official (the treasurer's judgement), a death that puts the next match off, a riot that abandons
 * the derby, a scandal that bans a referee, and the league-size pressure reader.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class HazardsW10bTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 1);
    private static long ids = 5000;

    private static Map<String, Kind> data() {
        Map<String, Kind> m = new LinkedHashMap<>();
        m.put(Hazards.FRAUD, new Kind(Hazards.FRAUD, "solvency", Map.of("base", 1.0, "moneyFrom", 100.0, "lossShare", 0.4,
                "followUpDays", 30.0, "bump", 0.12, "windowMonths", 12.0)));
        m.put(Hazards.ACCIDENT, new Kind(Hazards.ACCIDENT, "injuries", Map.of("base", 1.0, "injuryDays", 90.0,
                "minMatches", 4.0, "baseline", 40.0, "minRatio", 1.0, "postponeDays", 7.0, "followUpDays", 30.0,
                "bump", 0.15, "windowMonths", 12.0)));
        m.put(Hazards.RIOT, new Kind(Hazards.RIOT, "officiating-disputes,crowd-safety", Map.of("base", 1.0,
                "gateDays", 60.0, "fullFrom", 0.8, "lossShare", 0.1, "fine", 30.0, "abandonMinute", 60.0,
                "followUpDays", 30.0, "bump", 0.12, "windowMonths", 12.0)));
        m.put(Hazards.SCANDAL, new Kind(Hazards.SCANDAL, "discipline,solvency", Map.of("base", 1.0, "minDebtLevel", 1.0,
                "pointsOff", 2.0, "banDays", 90.0, "officialBanDays", 180.0, "followUpDays", 30.0, "bump", 0.12,
                "windowMonths", 12.0)));
        return m;
    }

    private static Map<String, Kind> only(String id) {
        return Map.of(id, data().get(id));
    }

    private static SaveGame world(WorldMode mode) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(LocalDateTime.of(DAY, LocalTime.NOON));
        WorldOptions.recordWorldMode(g, mode);
        return g;
    }

    private static Club club(SaveGame g, int squad) {
        Club c = new Club();
        c.setId(++ids);
        c.setName("Club" + ids);
        Stadium s = new Stadium();
        s.setCapacity(5000);
        c.setStadium(s);
        c.setClubBalance(new BigDecimal("200"));
        c.setPlayedMatches(new ArrayList<>());
        for (int i = 0; i < squad; i++) {
            Person person = new Person();
            person.setId(++ids);
            person.setName("Man");
            person.setLastname("No" + ids);
            Player p = new Player();
            p.setPerson(person);
            c.getPlayers().add(p);
        }
        g.getAllClubs().add(c);
        return c;
    }

    /** a club whose treasurer judges character at {@code mental} (3..23) */
    private static Club treasured(SaveGame g, int mental) {
        Club c = club(g, 12);
        ClubCommittee cc = new ClubCommittee();
        for (String role : List.of(CommitteeMember.PRESIDENT, CommitteeMember.TREASURER, CommitteeMember.MEMBER)) {
            CommitteeMember m = new CommitteeMember();
            m.setName("A");
            m.setLastname(role);
            m.setRole(role);
            m.setJudgement(new StaffJudgement(10, 10, CommitteeMember.TREASURER.equals(role) ? mental : 12, 10, null, List.of()));
            cc.getMembers().add(m);
        }
        c.setCommittee(cc);
        return c;
    }

    private static void owner(SaveGame g, Club mine) {
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
    }

    private static MessageManager inbox(List<Message> out) {
        return new MessageManager(null) {
            @Override
            public void deliverMessage(Message message) {
                out.add(message);
            }
        };
    }

    private static Match fixture(Club home, Club away, LocalDate day, int type) {
        Match m = new Match();
        m.setId(++ids);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setIsPlayed(false);
        m.setMatchType(type);
        m.setMatchDateTime(day.atTime(15, 0));
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    // ------------------------------------------------------------------------------------------ fraud

    @Test
    void aWeakAuditorWithMoneyInTheChestRaisesTheFraudCause() {
        Kind k = data().get(Hazards.FRAUD);
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        double weak = Hazards.fraudCause(treasured(g, 3), k);
        double fair = Hazards.fraudCause(treasured(g, 13), k);
        assertTrue(weak > fair && fair > 0, weak + " > " + fair);
        assertEquals(0, Hazards.fraudCause(treasured(g, StaffJudgement.MAX), k), "a perfect auditor");
        Club broke = treasured(g, 3);
        broke.setClubBalance(new BigDecimal("-10"));
        assertEquals(0, Hazards.fraudCause(broke, k), "nothing to take");
        assertEquals(0, Hazards.fraudCause(club(g, 12), k), "no treasurer: no cause measure, not rolled");
    }

    @Test
    void fraudTakesMoneySacksTheTreasurerWritesAWhyLetterAndHitsAnAiClub() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club ai = treasured(g, 3);
        List<Message> mail = new ArrayList<>();
        MessageManager mm = inbox(mail);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(3), mm, only(Hazards.FRAUD));
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).endsWith(Hazards.FRAUD + " " + ai.getId()), "the AI club, on the same terms");
        assertTrue(ai.getClubBalance().compareTo(new BigDecimal("200")) < 0, "money is missing");
        assertEquals(2, ai.getCommittee().getMembers().size(), "the treasurer is sacked");
        assertTrue(ai.getCommittee().getMembers().stream().noneMatch(m -> CommitteeMember.TREASURER.equals(m.getRole())));
        assertEquals(0.12, Hazards.bump(g, "solvency", DAY.minusYears(1), DAY.plusDays(1), only(Hazards.FRAUD)), 1e-9);
        assertEquals(1, mail.size());
        String text = mail.get(0).getPlainTextMessage();
        assertTrue(text.contains("treasurer") && text.contains("little to check him"), "the why line: " + text);
        Hazards.daily(g, DAY.plusDays(30), RandomSource.seeded(3), mm, Map.of(Hazards.FRAUD,
                new Kind(Hazards.FRAUD, "solvency", Map.of("base", 0.0, "followUpDays", 30.0))));
        assertEquals(2, mail.size(), "the audit follows");
    }

    @Test
    void theLiveDataRollsFraudWithATinyBase() {
        assertTrue(Hazards.KINDS.contains(Hazards.FRAUD));
        Kind k = Hazards.data().get(Hazards.FRAUD);
        assertNotNull(k);
        assertTrue(k.n().get("base") <= 0.01);
    }

    // ------------------------------------------------------------------------------------------ modes

    @Test
    void nothingNewRollsInHistoricalAndSandboxNeedsItsTick() {
        for (WorldMode mode : List.of(WorldMode.HISTORICAL, WorldMode.SANDBOX)) {
            SaveGame g = world(mode);
            treasured(g, 3);
            assertTrue(Hazards.daily(g, DAY, RandomSource.seeded(1), null, data()).isEmpty(), mode.name());
            assertTrue(g.getHazardLog().isEmpty());
            assertTrue(g.getBannedOfficials().isEmpty());
        }
        SaveGame sandbox = world(WorldMode.SANDBOX);
        sandbox.getWorld().put(Hazards.SANDBOX_KEY, "true");
        Club c = treasured(sandbox, 3);
        assertEquals(1, Hazards.daily(sandbox, DAY, RandomSource.seeded(1), null, only(Hazards.FRAUD)).size());
        assertTrue(c.getClubBalance().compareTo(new BigDecimal("200")) < 0);
    }

    @Test
    void theHazardsOnlyRollOnTheFirstOfAMonth() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        treasured(g, 3);
        assertTrue(Hazards.daily(g, DAY.plusDays(1), RandomSource.seeded(1), null, only(Hazards.FRAUD)).isEmpty());
    }

    // ------------------------------------------------------------------------------------------ accident

    private static void injuredMatches(Club c, int daysPerMatch) {
        for (int i = 0; i < 5; i++) {
            Match m = new Match();
            m.setId(++ids);
            m.setCompetitionId(1L);
            m.setHomeClubId(c.getId());
            m.setAwayClubId(1L);
            m.setIsPlayed(true);
            m.setMatchDateTime(LocalDateTime.of(1889, 2, 1, 15, 0));
            m.setAttendance(100);
            MatchInjury inj = new MatchInjury();
            inj.setDaysOut(daysPerMatch);
            m.getHomeInjuries().add(inj);
            c.getPlayedMatches().add(m);
        }
    }

    @Test
    void anAccidentPutsOffTheNextLeagueMatchAndTheLetterSaysWhen() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club hit = club(g, 12);
        injuredMatches(hit, 60);
        Club other = club(g, 12);
        Match soon = fixture(hit, other, DAY.plusDays(3), Match.LEAGUE_MATCH);
        Match friendly = fixture(other, hit, DAY.plusDays(2), Match.FRIENDLY_MATCH);
        Match later = fixture(hit, other, DAY.plusDays(20), Match.LEAGUE_MATCH);
        List<Message> mail = new ArrayList<>();
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(9), inbox(mail), only(Hazards.ACCIDENT));
        assertEquals(1, fired.size());
        assertTrue(soon.getMatchDateTime().toLocalDate().isAfter(DAY.plusDays(3)), "put off");
        assertEquals(DAY.plusDays(3).atTime(15, 0), soon.getPostponedFrom());
        assertEquals("bereavement", soon.getPostponedWhy());
        assertEquals(DAY.plusDays(2).atTime(15, 0), friendly.getMatchDateTime(), "a friendly stays");
        assertEquals(DAY.plusDays(20).atTime(15, 0), later.getMatchDateTime(), "only the next match, inside the window");
        assertTrue(g.getHazardLog().get(fired.get(0)).contains("postponed=" + soon.getMatchDateTime().toLocalDate()));
        String text = mail.get(0).getPlainTextMessage();
        assertTrue(text.contains("put off until"), text);
    }

    @Test
    void anAccidentWithNoMatchSoonStillKillsAManAndPostponesNothing() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club hit = club(g, 12);
        injuredMatches(hit, 60);
        Club other = club(g, 12);
        Match far = fixture(hit, other, DAY.plusDays(30), Match.LEAGUE_MATCH);
        Hazards.daily(g, DAY, RandomSource.seeded(9), null, only(Hazards.ACCIDENT));
        assertEquals(11, hit.getPlayers().size());
        assertEquals(DAY.plusDays(30).atTime(15, 0), far.getMatchDateTime());
        assertNull(far.getPostponedFrom());
    }

    // ------------------------------------------------------------------------------------------ riot

    private SaveGame derbyWorld(int gate) {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        Club home = DatabaseLoader.getInstance().getClubByDataId("burnley");
        Club away = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        home.getStadium().setCapacity(1000);
        home.getPlayedMatches().clear();
        Match m = new Match();
        m.setId(777001L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 20, 15, 0));
        m.setAttendance(gate);
        m.getHomeGoalMinutes().add(30);
        m.getAwayGoalMinutes().add(80);
        home.getPlayedMatches().add(m);
        return g;
    }

    @Test
    void aRiotAbandonsTheDerbyItCameFromAndTheScoreStands() {
        SaveGame g = derbyWorld(1200);
        Club burnley = DatabaseLoader.getInstance().getClubByDataId("burnley");
        Match derby = burnley.getPlayedMatches().get(0);
        List<Message> mail = new ArrayList<>();
        List<String> fired = Hazards.daily(g, LocalDate.of(1888, 11, 1), RandomSource.seeded(2), inbox(mail),
                only(Hazards.RIOT));
        assertEquals(1, fired.size());
        assertEquals(80, derby.getAbandonedAtMinute(), "not before a goal that stands");
        assertTrue(g.getHazardLog().get(fired.get(0)).contains("abandoned=1888-10-20"));
        String text = mail.get(0).getPlainTextMessage();
        assertTrue(text.contains("abandoned") && text.contains("let the score stand"), text);
    }

    @Test
    void aRiotKindWithoutAnAbandonMinuteLeavesTheMatchAlone() {
        SaveGame g = derbyWorld(1200);
        Club burnley = DatabaseLoader.getInstance().getClubByDataId("burnley");
        Kind k = data().get(Hazards.RIOT);
        Map<String, Double> n = new LinkedHashMap<>(k.n());
        n.remove("abandonMinute");
        Hazards.daily(g, LocalDate.of(1888, 11, 1), RandomSource.seeded(2), null,
                Map.of(Hazards.RIOT, new Kind(Hazards.RIOT, k.pressure(), n)));
        assertNull(burnley.getPlayedMatches().get(0).getAbandonedAtMinute());
    }

    // ------------------------------------------------------------------------------------------ banned official

    private static Club indebted(SaveGame g) {
        Club c = club(g, 12);
        c.setClubBalance(new BigDecimal("-60"));
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        c.setBudget(b);
        return c;
    }

    @Test
    void aScandalBansAnOfficialWhoDoesNotStandInsideTheBanAndComesBackAfter() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club ai = indebted(g);
        List<Message> mail = new ArrayList<>();
        Hazards.daily(g, DAY, RandomSource.seeded(5), inbox(mail), only(Hazards.SCANDAL));
        assertEquals(1, g.getBannedOfficials().size());
        String id = g.getBannedOfficials().keySet().iterator().next();
        assertEquals(DAY.plusDays(180).toString(), g.getBannedOfficials().get(id));
        assertTrue(mail.get(0).getPlainTextMessage().contains("suspended the referee"), mail.get(0).getPlainTextMessage());

        // a fixture whose referee, with no ban, would be the banned man
        Match m = null;
        for (int i = 0; i < 400 && m == null; i++) {
            Match cand = new Match();
            cand.setId(++ids);
            cand.setHomeClubId(mine.getId());
            cand.setAwayClubId(ai.getId());
            cand.setMatchDateTime(DAY.plusDays(10 + i).atTime(15, 0));
            if (MatchOfficials.of(cand, mine, ai).referee().id().equals(id)) {
                m = cand;
            }
        }
        assertNotNull(m, "the banned man would have stood somewhere");
        m.setMatchDateTime(DAY.plusDays(20).atTime(15, 0));
        Match inside = m;
        assertNotEquals(id, MatchOfficials.of(g, inside, mine, ai).referee().id(), "banned inside the ban");
        assertTrue(MatchOfficials.bannedOn(g, DAY.plusDays(180)).contains(id));
        assertFalse(MatchOfficials.bannedOn(g, DAY.plusDays(181)).contains(id), "free the day after");
    }

    @Test
    void withNoBanTheCrewIsExactlyAsBefore() {
        SaveGame g = world(WorldMode.HISTORICAL);
        Club a = club(g, 12);
        Club b = club(g, 12);
        Match m = new Match();
        m.setId(++ids);
        m.setHomeClubId(a.getId());
        m.setAwayClubId(b.getId());
        m.setMatchDateTime(DAY.atTime(15, 0));
        assertEquals(MatchOfficials.of(m, a, b), MatchOfficials.of(g, m, a, b));
        assertTrue(g.getBannedOfficials().isEmpty());
    }

    // ------------------------------------------------------------------------------------------ league size

    private static League league(SaveGame g, Club... members) {
        League league = new League();
        league.setId(++ids);
        league.setName("League");
        league.setLeagueClubs(new ArrayList<>(List.of(members)));
        Authority fa = new Authority();
        fa.setLeagues(new ArrayList<>(List.of(league)));
        g.setMainAuthority(fa);
        return league;
    }

    @Test
    void moreClubsOutsideTheLeagueRaiseTheLeagueSizePressure() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club a = club(g, 1);
        Club b = club(g, 1);
        league(g, a, b);
        club(g, 1);
        double one = PressureLedger.level(g, PressureLedger.LEAGUE_SIZE, DAY.minusYears(1), DAY);
        assertEquals(0.5, one, 1e-9, "one outside two inside is the baseline");
        club(g, 1);
        club(g, 1);
        double three = PressureLedger.level(g, PressureLedger.LEAGUE_SIZE, DAY.minusYears(1), DAY);
        assertTrue(three > one, one + " < " + three);
        assertTrue(PressureLedger.WORDS.contains(PressureLedger.LEAGUE_SIZE));
    }

    @Test
    void noLeagueMeansNeutralAndTheLedgerKeepsTheWord() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        club(g, 1);
        assertEquals(PressureLedger.NEUTRAL, PressureLedger.level(g, PressureLedger.LEAGUE_SIZE, DAY.minusYears(1), DAY));
        Club a = club(g, 1);
        league(g, a);
        assertTrue(PressureLedger.monthly(g, DAY));
        assertEquals(1, PressureLedger.values(g, PressureLedger.LEAGUE_SIZE).size());
        SaveGame hist = world(WorldMode.HISTORICAL);
        club(hist, 1);
        assertFalse(PressureLedger.monthly(hist, DAY));
        assertTrue(hist.getPressureLedger().isEmpty(), "Historical never measures");
    }

    @Test
    void aClubCollapseOfTheLiveDataFeedsLeagueSize() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        g.getHazardLog().put(DAY + " club-collapse 901", "cause=1.00;follow=done");
        assertTrue(Hazards.bump(g, PressureLedger.LEAGUE_SIZE, DAY.minusDays(1), DAY.plusDays(1)) > 0);
    }

    // ------------------------------------------------------------------------------------------ save

    @Test
    void theBansAndTheNewLogLinesSurviveASaveAndAnOldSaveLoadsEmpty() throws Exception {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        g.getBannedOfficials().put("ref-1", "1889-09-01");
        g.getHazardLog().put("1889-03-01 official-fraud 901", "cause=1.00;who=A Treasurer;lost=00a380;follow=done");
        g.getHazardLog().put("1889-03-01 fatal-accident 902", "cause=2.00;postponed=1889-03-12;follow=done");
        LoadResult r = SaveCodec.decode(SaveCodec.encode(g, "W-10b", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(r.isLoaded(), r.toString());
        assertEquals(g.getBannedOfficials(), r.getGame().getBannedOfficials());
        assertEquals(g.getHazardLog(), r.getGame().getHazardLog());
        SaveGame old = new SaveGame();
        old.setBannedOfficials(null);
        assertTrue(old.getBannedOfficials().isEmpty(), "an older save has no bans");
    }
}
