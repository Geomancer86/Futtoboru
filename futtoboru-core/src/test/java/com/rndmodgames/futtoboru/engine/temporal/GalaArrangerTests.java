package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.GalaArranger.Refusal;
import com.rndmodgames.futtoboru.engine.temporal.GalaKinds.Kind;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GALA-01: the gala kinds' era window, the gates, the booked cost and bonus, and the AI side with its cap. */
@Tag("slow") // D111: 49 s, over the 2 s of a per-merge test
public class GalaArrangerTests extends BaseTest {

    /** A Saturday in June, six weeks after the game's start. */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 6, 9);

    private SaveGame game;
    private Club preston;
    private Club visitors;
    private GameData data;
    private GalaKinds shipped;
    private Kind sports;
    private FriendlyArranger arranger;

    @BeforeEach
    void setUp() {
        game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1888, 5, 14, 9, 0));
        preston = game.getCurrentClub();
        arranger = new FriendlyArranger(application, 1.0);
        visitors = arranger.possibleOpponents(preston).get(0);
        data = DatabaseLoader.getInstance().getGameData();
        shipped = data.galas();
        sports = shipped.kind("athletic-sports");
        preston.setClubBalance(new BigDecimal("500"));
    }

    @AfterEach
    void restore() {
        data.setGalas(shipped);
    }

    @Test
    void theEraWindowOpensAndCloses() {
        assertNotNull(sports, "occasions.json is loaded");
        assertTrue(shipped.availableOn(LocalDate.of(1887, 6, 4)).isEmpty(), "before the first season");
        assertEquals(2, shipped.availableOn(LocalDate.of(1888, 6, 9)).size(), "sports and the band day in 1888");
        assertEquals(3, shipped.availableOn(LocalDate.of(1890, 6, 7)).size(), "the cycling meeting from 1890");
        assertTrue(shipped.availableOn(LocalDate.of(1888, 11, 3)).isEmpty(), "no gala in November");
        assertTrue(shipped.availableOn(LocalDate.of(1901, 6, 8)).isEmpty(), "past 1900 none");
        assertEquals(Refusal.NOT_OFFERED, GalaArranger.check(game, data, preston, LocalDate.of(1901, 6, 8), sports, true));
        assertEquals(Refusal.NONE, GalaArranger.check(game, data, preston, SATURDAY, sports, true));
    }

    @Test
    void refusesTheWrongDayNoticeHostAndPurse() {
        assertEquals(Refusal.WRONG_DAY, GalaArranger.check(game, data, preston, LocalDate.of(1888, 6, 8), sports, true),
                "a Friday");
        assertEquals(Refusal.SHORT_NOTICE, GalaArranger.check(game, data, preston, LocalDate.of(1888, 5, 19), sports, true));
        assertEquals(Refusal.NOT_HOST, GalaArranger.check(game, data, preston, SATURDAY, sports, false));
        preston.setClubBalance(new BigDecimal("49.99")); // 1000 shillings = 50 pounds
        assertEquals(Refusal.NO_MONEY, GalaArranger.check(game, data, preston, SATURDAY, sports, true));
        preston.setClubBalance(new BigDecimal("50"));
        assertEquals(Refusal.NONE, GalaArranger.check(game, data, preston, SATURDAY, sports, true));
    }

    @Test
    void aGalaBooksItsCostOnceUnderItsOwnTag() {
        Match m = arranger.propose(preston, visitors, SATURDAY, true, sports);
        assertNotNull(m);
        assertEquals("gala", m.getOccasion());
        assertEquals("athletic-sports", m.getGalaKind());
        BigDecimal before = preston.getClubBalance();
        game.setGameDate(game.getGameDate().plusDays(1));
        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerProposals(preston).get(m.getId()));
        assertEquals(1000, m.getGalaCostShillings());
        assertEquals(0, before.subtract(preston.getClubBalance()).compareTo(new BigDecimal("50.00")), "50 pounds");
        ClubExpenses tagged = null;
        for (ClubExpenses e : preston.getExpensesHistory()) {
            if (GalaArranger.TAG.equals(e.getTag())) {
                tagged = e;
            }
        }
        assertNotNull(tagged, "a ledger line tagged GALA");
        assertEquals(0, tagged.getMatchdayExpenses().compareTo(new BigDecimal("50.00")));
        GalaArranger.onAccepted(game, data, m);
        assertEquals(0, before.subtract(preston.getClubBalance()).compareTo(new BigDecimal("50.00")), "booked once");
    }

    @Test
    void aDeclinedOfferCostsNothing() {
        Match m = arranger.propose(preston, visitors, SATURDAY, true, sports);
        BigDecimal before = preston.getClubBalance();
        assertNotNull(m);
        assertEquals(0, before.compareTo(preston.getClubBalance()));
        assertNull(m.getGalaCostShillings(), "not booked before the answer");
    }

    @Test
    void theBonusLiftsTheForecastAndIsKeptOnceTheMatchIsPlayed() {
        ExpectedGate plain = GateBook.forecastFriendly(game, preston, SATURDAY);
        ExpectedGate gala = GateBook.forecastGala(game, preston, SATURDAY, sports);
        assertTrue(gala.getHigh().compareTo(plain.getHigh()) > 0, "a gala draws more than a plain friendly");
        GalaArranger.Outlook outlook = GalaArranger.outlook(game, preston, SATURDAY, sports);
        assertTrue(outlook.extra().signum() > 0);
        assertEquals(0, outlook.cost().compareTo(new BigDecimal("50.00")));

        Match m = arranger.propose(preston, visitors, SATURDAY, true, sports);
        game.setGameDate(game.getGameDate().plusDays(1));
        arranger.answerProposals(preston);
        m.setIsPlayed(true);
        m.setMatchRevenue(new BigDecimal("125.00"));
        GalaArranger.afterMatch(data, m);
        assertEquals(0, m.getGalaBonusTaken().compareTo(new BigDecimal("25.00")), "125 x 0.25 / 1.25");
        GateBook.Row row = GateBook.of(game, preston).rows().stream().filter(r -> r.matchId().equals(m.getId()))
                .findFirst().orElseThrow();
        assertTrue(row.gala());
        assertEquals(0, row.galaBonus().compareTo(new BigDecimal("25.00")));
        assertEquals(0, row.galaCost().compareTo(new BigDecimal("50.00")));
        assertTrue(GateBook.galaLine(row).contains("Athletic sports"));
    }

    @Test
    void anOrdinaryMatchKeepsItsCrowd() {
        Match plain = new Match();
        assertEquals(1.0, GalaArranger.crowdFactor(plain));
        plain.setGalaKind("athletic-sports");
        assertEquals(1.25, GalaArranger.crowdFactor(plain), 1e-9);
    }

    @Test
    void oneAGalaPerClubAndALeagueCap() {
        assertNotNull(arranger.propose(preston, visitors, SATURDAY, true, sports));
        assertEquals(Refusal.HAS_ONE, GalaArranger.check(game, data, preston, SATURDAY.plusDays(7), sports, true));
        List<Club> others = arranger.possibleOpponents(preston);
        for (int i = 1; i <= 3; i++) {
            others.get(i).getScheduledMatches().add(galaOf(others.get(i), SATURDAY.plusDays(7L * i)));
        }
        Club fresh = others.get(4);
        fresh.setClubBalance(new BigDecimal("500"));
        assertEquals(Refusal.LEAGUE_CAP, GalaArranger.check(game, data, fresh, SATURDAY.plusDays(7), sports, true));
    }

    private Match galaOf(Club host, LocalDate day) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(host.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        GalaArranger.attach(m, sports);
        return m;
    }

    @Test
    void theAiCapHolds() {
        data.setGalas(shipped.withAiChance(1.0));
        RandomSource root = RandomSource.seeded(7L);
        List<Club> hosts = new ArrayList<>(arranger.possibleOpponents(preston));
        hosts.add(preston);
        int held = 0;
        for (Club host : hosts) {
            host.setClubBalance(new BigDecimal("500"));
            Kind kind = GalaArranger.aiRoll(game, data, root, host, SATURDAY);
            if (kind != null) {
                host.getScheduledMatches().add(galaOf(host, SATURDAY));
                held++;
            }
        }
        assertEquals(data.galas().rules().leagueWidePerSeason(), held, "a chance of 1 fills the cap and no more");
        assertEquals(held, GalaArranger.count(game, ContractSeason.of(SATURDAY), null));
        Club late = hosts.stream().filter(c -> c.getScheduledMatches().stream().noneMatch(x -> x.getGalaKind() != null))
                .findFirst().orElseThrow();
        late.setClubBalance(new BigDecimal("500"));
        assertNull(GalaArranger.aiRoll(game, data, root, late, SATURDAY.plusDays(7)), "capped for the season");
    }

    private static final class ContractSeason {
        static int of(LocalDate d) {
            return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(d);
        }
    }

    @Test
    void aChanceOfZeroNeverRollsAndTheRollIsOnItsOwnFork() {
        data.setGalas(shipped.withAiChance(0));
        for (long seed = 0; seed < 200; seed++) {
            assertNull(GalaArranger.aiRoll(game, data, RandomSource.seeded(seed), preston, SATURDAY));
        }
        data.setGalas(shipped.withAiChance(1.0));
        RandomSource root = RandomSource.seeded(3L);
        double before = root.nextDouble();
        RandomSource same = RandomSource.seeded(3L);
        GalaArranger.aiRoll(game, data, same, preston, SATURDAY);
        assertEquals(before, same.nextDouble(), 0.0, "the roll draws from a fork: the root stream does not move");
    }

    private SaveGame lastGame;

    /** The AI friendlies of a stretch of Mondays on a seeded game, as the encoded save. */
    private String aiFriendliesEncoded(GalaKinds galas) {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        lastGame = g;
        data = DatabaseLoader.getInstance().getGameData(); // a new game may load its own data
        data.setGalas(galas);
        FriendlyArranger a = new FriendlyArranger(application);
        List<LocalDate> mondays = new ArrayList<>();
        for (LocalDate d = LocalDate.of(1888, 4, 2); d.isBefore(LocalDate.of(1888, 5, 1)); d = d.plusWeeks(1)) {
            mondays.add(d);
        }
        for (LocalDate d = LocalDate.of(1888, 9, 3); d.isBefore(LocalDate.of(1888, 11, 1)); d = d.plusWeeks(1)) {
            mondays.add(d);
        }
        for (LocalDate monday : mondays) {
            g.setGameDate(monday.atStartOfDay());
            a.arrangeAiFriendlies();
        }
        return SaveCodec.encode(g, "gala", LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void withTheAiChanceAtZeroTheFixturesAreExactlyWhatTheyWere() {
        String without = aiFriendliesEncoded(GalaKinds.EMPTY);
        String atZero = aiFriendliesEncoded(shipped.withAiChance(0));
        assertEquals(without, atZero, "a chance of 0 changes no fixture, gate forecast or stream");
        assertFalse(without.contains("galaKind"));
    }

    @Test
    void aShippedChanceMakesAiGalasWithTheirCostBooked() {
        String text = aiFriendliesEncoded(shipped.withAiChance(1.0));
        long friendlies = lastGame.getAllClubs().stream().flatMap(c -> c.getScheduledMatches().stream()).distinct()
                .filter(m -> m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH).count();
        long rich = lastGame.getAllClubs().stream().filter(c -> c.getClubBalance() != null
                && c.getClubBalance().compareTo(new BigDecimal("50")) >= 0).count();
        assertTrue(friendlies > 0, "AI friendlies were fixed: " + friendlies + ", clubs able to pay " + rich);
        SaveGame g = lastGame;
        int galas = 0;
        for (Club c : g.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getGalaKind() != null && c.getId().equals(m.getHomeClubId())) {
                    galas++;
                    assertNotNull(m.getGalaCostShillings(), "the host paid on acceptance");
                    assertTrue(c.getExpensesHistory().stream().anyMatch(e -> GalaArranger.TAG.equals(e.getTag())));
                }
            }
        }
        assertTrue(galas > 0 && galas <= 2 * data.galas().rules().leagueWidePerSeason(), "the cap holds in each of the two seasons: " + galas + ", friendlies " + friendlies + ", rich " + rich + ", days " + lastGame.getAllClubs().stream().flatMap(c -> c.getScheduledMatches().stream()).distinct().filter(m -> m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH).map(m -> m.getMatchDateTime().getDayOfWeek() + " " + m.getMatchDateTime().toLocalDate()).limit(6).toList());
    }
}
