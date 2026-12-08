package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DarkGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.finances.DarkGates;
import com.rndmodgames.futtoboru.engine.finances.SeasonTickets;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-DARKGATE: the gate of a match stopped for bad light and replayed: keep it (the crowd's mood and next gates
 * suffer), hand it back (goodwill holds), or pass-out checks (today's money kept, the replay's paying sale smaller).
 * The player's club gets the committee's letter the morning after and the committee's choice when it does not answer;
 * AI clubs choose at once by the same rule. No draw.
 */
public class DarkGatesTests extends BaseTest {

    private static final LocalDate DEC_1889 = LocalDate.of(1889, 12, 14);
    private static final BigDecimal TAKEN = new BigDecimal("80.00");

    /** A home club with 80 taken from a crowd of 4,000 at a stopped match, the gate snapped and open. */
    private static Match stoppedGate(Club home, Club away, BigDecimal balance, int mood) {
        Match m = new Match();
        m.setId(424242L);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DEC_1889.atTime(15, 0));
        m.setAttendance(4000);
        m.setMatchRevenue(TAKEN);
        home.getScheduledMatches().add(m);
        home.getMatchIncomes().add(new MatchIncome(m.getId(), home.getId(), TAKEN, 4000, m.getMatchDateTime(),
                Match.LEAGUE_MATCH));
        home.setClubBalance(balance);
        home.setSeasonIncome(new BigDecimal("500.00"));
        home.setMonthIncome(new BigDecimal("120.00"));
        Supporters.of(home).setMood(mood);
        DarkGate gate = DarkGates.snapshot(m, home);
        assertNotNull(gate, "the home club took a gate");
        gate.setStoppedOn(DEC_1889.atStartOfDay());
        gate.setReplyBy(DEC_1889.plusDays(2).atTime(23, 59, 59));
        m.setDarkGate(gate);
        return m;
    }

    private static Club club(long id) {
        Club c = new Club("Club " + id);
        c.setId(id);
        return c;
    }

    @Test
    void keepingTheGateKeepsTheMoneyButTheCrowdTurnsAndTheNextGatesSuffer() {
        Club home = club(1);
        Match m = stoppedGate(home, club(2), new BigDecimal("1000.00"), 50);
        double crowdBefore = Supporters.crowdFactor(home);
        assertTrue(DarkGates.choose(null, m, home, DarkGates.Policy.KEEP, DEC_1889.atTime(18, 0), false));
        assertEquals(0, new BigDecimal("1000.00").compareTo(home.getClubBalance()), "every penny kept");
        assertEquals(44, home.getSupporters().getMood(), "placeholder: the crowd's mood drops 6");
        assertTrue(Supporters.crowdFactor(home) < crowdBefore, "the next gates draw fewer");
        assertEquals(0, DarkGates.checksAt(home, m), "no checks");
        assertEquals(5, DarkGates.moneyStars(null, m, DarkGates.Policy.KEEP), "all kept: five stars");
        assertEquals(1, DarkGates.goodwillStars(DarkGates.effect(null, m, DarkGates.Policy.KEEP).mood()));
        assertFalse(DarkGates.choose(null, m, home, DarkGates.Policy.REFUND, DEC_1889.atTime(19, 0), false),
                "chosen once");
    }

    @Test
    void handingItBackTakesTheMoneyOffTheBooksAndGoodwillHolds() {
        Club home = club(1);
        Match m = stoppedGate(home, club(2), new BigDecimal("1000.00"), 50);
        assertTrue(DarkGates.choose(null, m, home, DarkGates.Policy.REFUND, DEC_1889.atTime(18, 0), false));
        assertEquals(0, new BigDecimal("920.00").compareTo(home.getClubBalance()));
        assertEquals(0, new BigDecimal("420.00").compareTo(home.getSeasonIncome()));
        assertEquals(0, new BigDecimal("40.00").compareTo(home.getMonthIncome()));
        assertEquals(0, BigDecimal.ZERO.compareTo(home.getMatchIncomes().get(0).getTicketRevenue()),
                "the stopped gate's entry is emptied (the replay sells on it afresh)");
        assertEquals(0, BigDecimal.ZERO.compareTo(m.getMatchRevenue()));
        assertEquals(51, home.getSupporters().getMood(), "placeholder: goodwill holds (+1)");
        assertEquals(1, DarkGates.moneyStars(null, m, DarkGates.Policy.REFUND));
        assertEquals(5, DarkGates.goodwillStars(DarkGates.effect(null, m, DarkGates.Policy.REFUND).mood()));
    }

    @Test
    void passOutChecksKeepTodaysMoneyAndTheReplaySellsLess() {
        Club home = club(1);
        Club away = club(2);
        Match m = stoppedGate(home, away, new BigDecimal("1000.00"), 50);
        DarkGates.Effect e = DarkGates.effect(null, m, DarkGates.Policy.CHECKS);
        assertEquals(2400, e.checks(), "placeholder: 60% of the 4,000 come back on a check");
        assertEquals(0, new BigDecimal("48.00").compareTo(e.replayLoss()));
        assertTrue(DarkGates.choose(null, m, home, DarkGates.Policy.CHECKS, DEC_1889.atTime(18, 0), false));
        assertEquals(0, new BigDecimal("1000.00").compareTo(home.getClubBalance()), "today's money kept");
        assertEquals(49, home.getSupporters().getMood(), "placeholder: goodwill mostly holds (-1)");
        assertEquals(2400, DarkGates.checksAt(home, m), "the replay's sale counts the checks like holders");
        assertEquals(0, DarkGates.checksAt(away, m), "only the home club sells");
        // the replay's paying sale: an eighth of the checks come in on each selling day instead of buying
        assertEquals(700, SeasonTickets.payingToday(1000, DarkGates.checksAt(home, m), 3));
        assertEquals(3, DarkGates.moneyStars(null, m, DarkGates.Policy.CHECKS), "40% of the money net");
        assertEquals(3, DarkGates.goodwillStars(-1));
    }

    @Test
    void theAiRuleReadsTheBooksAndTheFans() {
        Club home = club(1);
        Club away = club(2);
        assertEquals(DarkGates.Policy.KEEP, DarkGates.advise(null,
                stoppedGate(home, away, new BigDecimal("200.00"), 30), home), "thin books keep the gate");
        assertEquals(DarkGates.Policy.REFUND, DarkGates.advise(null,
                stoppedGate(home, away, new BigDecimal("1000.00"), 30), home), "a cross crowd gets its money back");
        assertEquals(DarkGates.Policy.CHECKS, DarkGates.advise(null,
                stoppedGate(home, away, new BigDecimal("1000.00"), 55), home), "otherwise pass-out checks");
    }

    @Test
    void noGateTakenNothingToDecide() {
        Club home = club(1);
        Match m = new Match();
        m.setId(5L);
        m.setHomeClubId(1L);
        assertNull(DarkGates.snapshot(m, home), "a gate that went to the Association or a charity");
    }

    // ------------------------------------------------------------------------------------------------ the day

    private static AtmosphereEra era() {
        return application.getDatabase().getGameData().atmosphere();
    }

    private static long seedStopping(EngineTestWorld world, Match match) {
        for (long seed = 1; seed < 500; seed++) {
            int minute = DarkStops.decide(era(), match, world.game.getClubById(match.getHomeClubId()), false, null,
                    RandomSource.seeded(seed).fork("darkstop:" + MatchSimulator.matchKeyOf(match)));
            if (minute > 0 && minute < 60) {
                return seed;
            }
        }
        throw new AssertionError("no seed stops the match early");
    }

    /** A December 1889 League match at {@code home} with 80 taken at its gate, stopped early by the referee. */
    private static Match playStopped(EngineTestWorld world, Club home, Club away) {
        world.game.setGameDate(DEC_1889.atTime(9, 0));
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(DEC_1889.atTime(16, 0));
        match.setAttendance(4000);
        match.setMatchRevenue(TAKEN);
        home.getMatchIncomes().add(new MatchIncome(match.getId(), home.getId(), TAKEN, 4000,
                match.getMatchDateTime(), Match.LEAGUE_MATCH));
        home.setClubBalance(new BigDecimal("1000.00"));
        home.setSeasonIncome(new BigDecimal("500.00"));
        home.setMonthIncome(new BigDecimal("120.00"));
        Supporters.of(home).setMood(55);
        long seed = seedStopping(world, match);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(seed), new InstantMatchEngine());
        new MatchResultRecorder(application, world.engine.getMessageManager()).play(match, sim);
        assertFalse(match.getIsPlayed(), "stopped and voided");
        assertNotNull(match.getDarkGate(), "the stopped gate is put to the home club");
        return match;
    }

    @Test
    void anAiClubChoosesAtOnceThroughTheSameCode() {
        EngineTestWorld world = new EngineTestWorld(application, 3);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(2).getId());
        world.game.setOwner(owner);
        Match match = playStopped(world, world.club(0), world.club(1));
        assertEquals(DarkGates.Policy.CHECKS.name(), match.getDarkGate().getPolicy(), "sound books, a warm crowd");
        assertFalse(match.getDarkGate().isLapsed());
        int crowd = match.getDarkGate().getCrowd();
        assertTrue(crowd > 0, "the crowd read before the void cleared it");
        assertEquals(0, match.getAttendance(), "the replay sells afresh");
        assertEquals(Math.round(crowd * 0.6), DarkGates.checksAt(world.club(0), match));
        assertEquals(0, TAKEN.compareTo(match.getDarkGate().getTaken()));
    }

    @Test
    void thePlayerGetsTheLetterTheMorningAfterAndTheCommitteeDecidesIfHeDoesNot() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        Club home = world.club(0);
        Match match = playStopped(world, home, world.club(1));
        DarkGate gate = match.getDarkGate();
        assertTrue(gate.isOpen(), "the player's secretary chooses");
        Message letter = null;
        for (Message s : world.game.getScheduledMessages()) {
            if (DarkGates.MSG_LETTER.equals(s.getMessageType())) {
                letter = s;
            }
        }
        assertNotNull(letter, "the committee's letter waits for the morning after");
        assertEquals(DEC_1889.plusDays(1), letter.getScheduledDate().toLocalDate());
        world.engine.getMessageManager().deliverScheduledMessages(DEC_1889.plusDays(1).atTime(9, 0));
        assertTrue(world.game.getAllMessages().contains(letter));
        assertEquals(match, DarkGates.ofLetter(world.game, letter));
        assertTrue(ReplyMarks.awaiting(world.game, letter, DEC_1889.plusDays(1)), "it asks for an answer");
        assertTrue(letter.getPlainTextMessage().contains(
                com.rndmodgames.localization.GameFormat.integer(gate.getCrowd())), letter.getPlainTextMessage());

        DarkGates.daily(world.game, gate.getReplyBy()); // the reply day itself: still open
        assertTrue(gate.isOpen());
        DarkGates.daily(world.game, gate.getReplyBy().plusDays(1));
        assertFalse(gate.isOpen(), "unanswered: the committee's choice");
        assertTrue(gate.isLapsed());
        assertEquals(DarkGates.Policy.CHECKS.name(), gate.getPolicy(), "the same rule as the AI clubs");
        assertTrue(DarkGates.answered(world.game, letter));
    }

    @Test
    void theSameStopGivesTheSameGateAndChoice() {
        String[] runs = new String[2];
        for (int i = 0; i < 2; i++) {
            EngineTestWorld world = new EngineTestWorld(application, 3);
            Person owner = new Person();
            owner.setCurrentClubId(world.club(2).getId());
            world.game.setOwner(owner);
            Match match = playStopped(world, world.club(0), world.club(1));
            DarkGate g = match.getDarkGate();
            runs[i] = g.getPolicy() + "/" + g.getTaken() + "/" + g.getChecks() + "/" + g.getMoodDelta() + "/"
                    + world.club(0).getClubBalance() + "/" + world.club(0).getSupporters().getMood() + "/"
                    + match.getMatchDateTime();
        }
        assertEquals(runs[0], runs[1]);
    }

    @Test
    void theNumbersComeFromTheDatedEraData() {
        SaveGame game = new SaveGame();
        assertEquals(-6, DarkGates.rules(game, new Match(), DEC_1889).getInt(DarkGates.KEEP_MOOD));
        assertEquals(0.6, DarkGates.rules(game, new Match(), DEC_1889).getDouble(DarkGates.CHECKS_RETURN), 1e-9);
    }
}
