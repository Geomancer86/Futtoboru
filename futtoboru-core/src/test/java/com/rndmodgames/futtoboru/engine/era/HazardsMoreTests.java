package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.era.Hazards.Kind;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W-10: scandal, accident and riot (fraud is not rolled), the fold of a collapsed club, and the Sandbox tick. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class HazardsMoreTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 1);
    private static long ids = 900;

    private static Map<String, Kind> sure() {
        Map<String, Kind> m = new LinkedHashMap<>();
        m.put(Hazards.SCANDAL, new Kind(Hazards.SCANDAL, "discipline,solvency", Map.of("base", 1.0, "minDebtLevel", 1.0,
                "pointsOff", 2.0, "banDays", 90.0, "followUpDays", 30.0, "bump", 0.12, "windowMonths", 12.0)));
        m.put(Hazards.ACCIDENT, new Kind(Hazards.ACCIDENT, "injuries", Map.of("base", 1.0, "injuryDays", 90.0,
                "minMatches", 4.0, "baseline", 40.0, "minRatio", 1.0, "followUpDays", 30.0, "bump", 0.15,
                "windowMonths", 12.0)));
        m.put(Hazards.RIOT, new Kind(Hazards.RIOT, "officiating-disputes,crowd-safety", Map.of("base", 1.0,
                "gateDays", 60.0, "fullFrom", 0.8, "lossShare", 0.1, "fine", 30.0, "followUpDays", 30.0, "bump", 0.12,
                "windowMonths", 12.0)));
        m.put(Hazards.CLUB, new Kind(Hazards.CLUB, "solvency", Map.of("base", 1.0, "minDebtLevel", 2.0,
                "foldBalance", 300.0, "followUpDays", 30.0, "bump", 0.15, "windowMonths", 12.0)));
        return m;
    }

    private static Map<String, Kind> only(String id) {
        return Map.of(id, sure().get(id));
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
        c.setClubBalance(new BigDecimal("100"));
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

    private static Club indebted(SaveGame g, int level) {
        Club c = club(g, 12);
        c.setClubBalance(new BigDecimal(level == 3 ? "-900" : level == 2 ? "-60" : "-5"));
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        c.setBudget(b);
        return c;
    }

    /** a played match of {@code c} (home) with {@code days} injury days on its side, a month before DAY */
    private static void match(Club c, int days, int gate) {
        Match m = new Match();
        m.setId(++ids);
        m.setCompetitionId(1L);
        m.setHomeClubId(c.getId());
        m.setAwayClubId(1L);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1889, 2, 1, 15, 0));
        m.setAttendance(gate);
        if (days > 0) {
            MatchInjury i = new MatchInjury();
            i.setDaysOut(days);
            m.getHomeInjuries().add(i);
        }
        c.getPlayedMatches().add(m);
    }

    private static Club injured(SaveGame g, int daysPerMatch) {
        Club c = club(g, 12);
        for (int i = 0; i < 5; i++) {
            match(c, daysPerMatch, 100);
        }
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

    // ------------------------------------------------------------------------------------------ every kind

    @Test
    void noneOfTheNewKindsRollsInHistorical() {
        SaveGame g = world(WorldMode.HISTORICAL);
        indebted(g, 3);
        injured(g, 40);
        assertTrue(Hazards.daily(g, DAY, RandomSource.seeded(1), null, sure()).isEmpty());
        assertTrue(g.getHazardLog().isEmpty());
    }

    @Test
    void theNewKindsAreRolled() {
        assertEquals(List.of(Hazards.CROWD, Hazards.CLUB, Hazards.SCANDAL, Hazards.ACCIDENT, Hazards.RIOT, Hazards.FRAUD),
                Hazards.KINDS);
        for (String id : List.of(Hazards.SCANDAL, Hazards.ACCIDENT, Hazards.RIOT)) {
            Kind k = Hazards.data().get(id);
            assertNotNull(k, id);
            assertTrue(k.n().get("base") <= 0.01, id + " has a tiny placeholder base");
        }
        assertTrue(Hazards.data().containsKey("official-fraud"), "W-10b: the treasurer is the auditor");
    }

    @Test
    void theSameSeedGivesTheSameNewHazards() {
        Map<String, Kind> data = new LinkedHashMap<>();
        data.put(Hazards.SCANDAL, new Kind(Hazards.SCANDAL, "discipline,solvency",
                Map.of("base", 0.3, "minDebtLevel", 1.0, "pointsOff", 2.0, "banDays", 90.0, "followUpDays", 30.0)));
        String first = null;
        for (int run = 0; run < 2; run++) {
            ids = 900;
            SaveGame g = world(WorldMode.LIVING_HISTORY);
            for (int i = 0; i < 30; i++) {
                indebted(g, 2);
            }
            Hazards.daily(g, DAY, RandomSource.seeded(77), null, data);
            String log = g.getHazardLog().toString();
            if (first == null) {
                first = log;
            } else {
                assertEquals(first, log);
            }
        }
        assertFalse("{}".equals(first), "a middling chance over thirty debtors hits some");
    }

    // ------------------------------------------------------------------------------------------ scandal

    @Test
    void aDeeperDebtRaisesTheScandalChance() {
        Kind k = sure().get(Hazards.SCANDAL);
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        assertEquals(0, Hazards.scandalCause(club(g, 12), k));
        assertTrue(Hazards.scandalCause(indebted(g, 3), k) > Hazards.scandalCause(indebted(g, 2), k));
        assertTrue(Hazards.scandalCause(indebted(g, 2), k) > 0);
    }

    @Test
    void aScandalTakesPointsBansAManFeedsTwoWordsAndAnAiClubSuffersToo() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club ai = indebted(g, 2);
        ai.setPoints(10);
        List<Message> mail = new ArrayList<>();
        MessageManager mm = inbox(mail);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(5), mm, only(Hazards.SCANDAL));
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).endsWith(Hazards.SCANDAL + " " + ai.getId()), "the AI club, on the same terms");
        assertEquals(8, ai.getPoints());
        assertEquals(1, ai.getPlayers().stream().filter(p -> p.getFaBanUntil() != null).count());
        assertEquals(0.12, Hazards.bump(g, "discipline", DAY.minusYears(1), DAY.plusDays(1), only(Hazards.SCANDAL)), 1e-9);
        assertEquals(0.12, Hazards.bump(g, "solvency", DAY.minusYears(1), DAY.plusDays(1), only(Hazards.SCANDAL)), 1e-9);
        assertEquals(0, Hazards.bump(g, "injuries", DAY.minusYears(1), DAY.plusDays(1), only(Hazards.SCANDAL)));
        assertEquals(1, mail.size());
        assertTrue(mail.get(0).getPlainTextMessage().contains("2 points"), mail.get(0).getPlainTextMessage());
        // the follow-up, a month later, once
        Hazards.daily(g, DAY.plusDays(30), RandomSource.seeded(5), mm, only(Hazards.SCANDAL));
        assertEquals(2, mail.size());
        assertEquals(Hazards.MSG_FOLLOW_UP, mail.get(1).getMessageType());
    }

    // ------------------------------------------------------------------------------------------ accident

    @Test
    void moreInjuriesRaiseTheAccidentCause() {
        Kind k = sure().get(Hazards.ACCIDENT);
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        assertEquals(0, Hazards.accidentCause(injured(g, 0), DAY, k), "no injuries");
        assertEquals(0, Hazards.accidentCause(club(g, 12), DAY, k), "no matches");
        double some = Hazards.accidentCause(injured(g, 1), DAY, k);
        double many = Hazards.accidentCause(injured(g, 3), DAY, k);
        assertTrue(some >= 1 && many > some, some + " < " + many);
    }

    @Test
    void anAccidentKillsAManInjuredClubsFeedInjuriesAndTheInquestFollows() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club hit = injured(g, 60);
        List<Message> mail = new ArrayList<>();
        MessageManager mm = inbox(mail);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(9), mm, only(Hazards.ACCIDENT));
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).endsWith(Hazards.ACCIDENT + " " + hit.getId()));
        assertEquals(11, hit.getPlayers().size(), "a man is lost");
        assertEquals(1, g.getHazardLog().get(fired.get(0)).split("who=").length - 1);
        assertEquals(0.15, Hazards.bump(g, PressureLedger.INJURIES, DAY.minusYears(1), DAY.plusDays(1),
                only(Hazards.ACCIDENT)), 1e-9);
        assertEquals(1, mail.size());
        Hazards.daily(g, DAY.plusDays(30), RandomSource.seeded(9), mm, only(Hazards.ACCIDENT));
        assertEquals(2, mail.size(), "the inquest");
        assertTrue(g.getHazardLog().get(fired.get(0)).contains("follow=done"));
    }

    // ------------------------------------------------------------------------------------------ riot

    private SaveGame derbyWorld(int gate, String awayDataId) {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        Club home = DatabaseLoader.getInstance().getClubByDataId("burnley");
        Club away = DatabaseLoader.getInstance().getClubByDataId(awayDataId);
        home.getStadium().setCapacity(1000);
        home.getPlayedMatches().clear();
        Match m = new Match();
        m.setId(777000L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 20, 15, 0));
        m.setAttendance(gate);
        home.getPlayedMatches().add(m);
        return g;
    }

    @Test
    void aBigDerbyGateRaisesTheRiotCauseAndAPlainMatchDoesNot() {
        Kind k = sure().get(Hazards.RIOT);
        LocalDate day = LocalDate.of(1888, 11, 1);
        SaveGame derby = derbyWorld(1100, "preston-north-end");
        Club burnley = DatabaseLoader.getInstance().getClubByDataId("burnley");
        double big = Hazards.riotCause(derby, burnley, day, k);
        assertTrue(big > 0);
        burnley.getPlayedMatches().get(0).setAttendance(900);
        assertTrue(Hazards.riotCause(derby, burnley, day, k) < big, "a smaller gate, a smaller cause");
        SaveGame plain = derbyWorld(1500, "stoke");
        assertEquals(0, Hazards.riotCause(plain, DatabaseLoader.getInstance().getClubByDataId("burnley"), day, k),
                "no rivalry, no riot");
    }

    @Test
    void aRiotFinesClosesAnEndFeedsTwoWordsAndHitsAnAiClub() {
        SaveGame g = derbyWorld(1200, "preston-north-end");
        Club burnley = DatabaseLoader.getInstance().getClubByDataId("burnley"); // the player is Preston: an AI club
        LocalDate day = LocalDate.of(1888, 11, 1);
        BigDecimal before = burnley.getClubBalance();
        int records = burnley.getExpensesHistory().size();
        List<Message> mail = new ArrayList<>();
        MessageManager mm = inbox(mail);
        List<String> fired = Hazards.daily(g, day, RandomSource.seeded(2), mm, only(Hazards.RIOT));
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).endsWith(Hazards.RIOT + " " + burnley.getId()));
        assertEquals(900, burnley.getStadium().getCapacity());
        assertEquals(0, before.subtract(new BigDecimal("30")).compareTo(burnley.getClubBalance()));
        // FIX-ECOSEASON (D31): the fine has its record in the books
        assertEquals(records + 1, burnley.getExpensesHistory().size());
        assertEquals(0, new BigDecimal("30").compareTo(
                burnley.getExpensesHistory().get(records).getOtherExpenses()));
        LocalDate to = day.plusDays(1);
        assertEquals(0.12, Hazards.bump(g, "officiating-disputes", day.minusYears(1), to, only(Hazards.RIOT)), 1e-9);
        assertEquals(0.12, Hazards.bump(g, PressureLedger.CROWD_SAFETY, day.minusYears(1), to, only(Hazards.RIOT)), 1e-9);
        assertEquals(1, mail.size());
        Kind calm = sure().get(Hazards.RIOT);
        Map<String, Kind> quiet = Map.of(Hazards.RIOT, new Kind(Hazards.RIOT, calm.pressure(),
                Map.of("base", 0.0, "followUpDays", 30.0))); // no second riot on the 1st of the next month
        Hazards.daily(g, day.plusDays(30), RandomSource.seeded(2), mm, quiet);
        assertEquals(2, mail.size(), "the campaign a month later");
    }

    // ------------------------------------------------------------------------------------------ the fold

    private static League leagueOf(SaveGame g, Club... members) {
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
    void aDeepDebtFoldsAClubInALeagueAndThePlayersClubIsOnlyTakenOver() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = indebted(g, 3);
        owner(g, mine);
        Club ai = indebted(g, 3);
        League league = leagueOf(g, mine, ai);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(4), null, only(Hazards.CLUB));
        assertEquals(2, fired.size());
        assertTrue(g.getHazardLog().get(fired.stream().filter(s -> s.endsWith(" " + ai.getId())).findFirst().get())
                .contains("fold=pending"));
        assertFalse(g.getHazardLog().get(fired.stream().filter(s -> s.endsWith(" " + mine.getId())).findFirst().get())
                .contains("fold"), "the player's club is taken over, never folded");
        assertEquals(0, mine.getClubBalance().signum(), "taken over");
        assertTrue(Hazards.folded(g, ai));
        assertFalse(Hazards.folded(g, mine));
        assertTrue(Leagues.lists(league, ai), "still listed until the re-election opens");

        List<Club> gone = Hazards.takeFolds(g, league);
        assertEquals(List.of(ai), gone);
        assertFalse(Leagues.lists(league, ai));
        assertTrue(Leagues.lists(league, mine));
        assertTrue(Hazards.takeFolds(g, league).isEmpty(), "taken once");
    }

    @Test
    void aShallowDebtIsOnlyATakeoverEvenInALeague() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 12);
        owner(g, mine);
        Club ai = indebted(g, 3);
        ai.setClubBalance(new BigDecimal("-150")); // past the facility but not past the fold threshold
        leagueOf(g, mine, ai);
        Hazards.daily(g, DAY, RandomSource.seeded(4), null, only(Hazards.CLUB));
        assertFalse(Hazards.folded(g, ai));
        assertEquals(0, ai.getClubBalance().signum());
    }

    // ------------------------------------------------------------------------------------------ save and sandbox

    @Test
    void theNewLogLinesSurviveASave() throws Exception {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        g.getHazardLog().put("1889-03-01 bribery-scandal 901", "cause=2.00;who=Man No1;points=2;follow=done");
        g.getHazardLog().put("1889-03-01 club-collapse 902", "cause=1.00;fold=pending;follow=2889-03-31");
        LoadResult r = SaveCodec.decode(SaveCodec.encode(g, "W-10", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(r.isLoaded(), r.toString());
        assertEquals(g.getHazardLog(), r.getGame().getHazardLog());
    }

    @Test
    void theSandboxTickIsWrittenToTheWorldAndRolls() {
        SaveGame g = world(WorldMode.SANDBOX);
        SandboxRules.Picks picks = new SandboxRules.Picks();
        assertFalse(picks.hazards(), "off by default");
        SandboxRules.seed(g, picks);
        assertNull(g.getWorld().get(Hazards.SANDBOX_KEY));
        assertFalse(Hazards.active(g));
        SandboxRules.seed(g, picks.hazards(true));
        assertEquals("true", g.getWorld().get(Hazards.SANDBOX_KEY));
        assertTrue(Hazards.active(g));
        assertTrue(SandboxRules.picks(g).hazards(), "read back from the save");
        SandboxRules.seed(g, new SandboxRules.Picks());
        assertFalse(Hazards.active(g), "unticked again");
        SaveGame hist = world(WorldMode.HISTORICAL);
        SandboxRules.seed(hist, new SandboxRules.Picks().hazards(true));
        assertNull(hist.getWorld().get(Hazards.SANDBOX_KEY), "nothing written outside Sandbox");
    }
}
