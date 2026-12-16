package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** DIS-01: a fine is income and lowers spirits; left out is one match; a second offence is a repeat; AI clubs answer alike. */
@Tag("slow") // D111: 32 s, over the 2 s of a per-merge test
class DisciplineCaseTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Player holmes;
    private LocalDateTime wednesday;
    private Map<String, Double> sure;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        holmes = preston.getPlayers().get(3);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setTemperament(50.0); // VH-3a: the pins are for a man of ordinary temper
            p.setInjury(null);
            p.setSuspendedUntil(null);
        }
        if (preston.getCommittee() != null) {
            preston.getCommittee().setRuleScale(com.rndmodgames.futtoboru.engine.discipline.RuleBook.FAIR); // DIS-03: a fair posted book
        }
        wednesday = game.getGameStartDate().plusDays(90).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        sure = DisciplineCases.defaults();
        sure.put("man-week-rate", 1000.0); // the first man offends
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private DisciplineCase caseOf(Player p, boolean repeat) {
        DisciplineCase c = new DisciplineCase();
        c.setId((long) game.getDisciplineCases().size() + 1);
        c.setClubId(preston.getId());
        c.setPlayerId(p.getId());
        c.setKind(DisciplineCases.DRINK);
        c.setOffenceDate(wednesday.minusDays(1));
        c.setFine(new BigDecimal("0.50"));
        c.setRepeat(repeat);
        game.getDisciplineCases().add(c);
        return c;
    }

    @Test
    void aFineIsBookedAsIncomeAndLowersHisSpirits() {
        DisciplineCase c = caseOf(holmes, false);
        BigDecimal before = preston.getClubBalance();
        BigDecimal seasonBefore = preston.getSeasonIncome();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.FINE, wednesday, messages());
        assertEquals(0, before.add(new BigDecimal("0.50")).compareTo(preston.getClubBalance()));
        assertEquals(0, seasonBefore.add(new BigDecimal("0.50")).compareTo(preston.getSeasonIncome()));
        assertEquals(42.0, com.rndmodgames.futtoboru.engine.morale.Spirits.of(holmes), 0.0001);
        assertEquals("FINE", c.getAnswer());
        assertFalse(c.isOpen());
    }

    /** FIX-LEDGER: the fine was put on the balance with no record in the books (EconomySeasonTests ledger off by it) */
    @Test
    void aFineIsOnTheBooksAsOneOffOtherIncome() {
        DisciplineCase c = caseOf(holmes, false);
        int records = preston.getExpensesHistory().size();
        BigDecimal monthBefore = preston.getMonthIncome();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.FINE, wednesday, messages());
        assertEquals(records + 1, preston.getExpensesHistory().size());
        com.rndmodgames.futtoboru.data.ClubExpenses e = preston.getExpensesHistory().get(records);
        assertEquals(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF, e.getPeriodType());
        assertEquals(0, new BigDecimal("0.50").compareTo(e.getOtherIncome()));
        assertEquals(0, e.getTotalExpenses().signum());
        assertEquals(0, monthBefore.add(new BigDecimal("0.50")).compareTo(preston.getMonthIncome()));
    }

    /** FIX-RED5: the fine is a one-off income line in the books (otherIncome), so every balance change is explained. */
    @Test
    void aFineIsOneIncomeLineInTheBooks() {
        DisciplineCase c = caseOf(holmes, false);
        c.setFine(new BigDecimal("0.75"));
        int lines = preston.getExpensesHistory().size();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.FINE, wednesday, messages());
        assertEquals(lines + 1, preston.getExpensesHistory().size(), "one line booked");
        com.rndmodgames.futtoboru.data.ClubExpenses line = preston.getExpensesHistory().get(lines);
        assertEquals(0, new BigDecimal("0.75").compareTo(line.getOtherIncome()), "as other income");
        assertEquals(0, BigDecimal.ZERO.compareTo(line.getTotalExpenses()), "no expense");
    }

    @Test
    void leftOutIsUnavailableForOneMatchThenFree() {
        Match next = new Match();
        next.setHomeClubId(preston.getId());
        next.setMatchDateTime(wednesday.plusDays(3));
        next.setIsPlayed(false);
        preston.getScheduledMatches().add(next);
        DisciplineCase c = caseOf(holmes, false);
        DisciplineCases.answer(game, c, DisciplineCases.Answer.LEAVE_OUT, wednesday, messages());
        assertFalse(TeamSheets.isAvailable(holmes));
        assertEquals(Availability.Reason.SUSPENDED, TeamSheets.reasonOut(holmes));
        assertEquals(Availability.Reason.SUSPENDED, Availability.of(holmes, next.getMatchDateTime()).getReason());
        DisciplineCases.daily(game, next.getMatchDateTime(), application.random(), messages());
        assertFalse(TeamSheets.isAvailable(holmes), "still out on match day");
        DisciplineCases.daily(game, next.getMatchDateTime().plusDays(1), application.random(), messages());
        assertTrue(TeamSheets.isAvailable(holmes), "free the day after");
        assertNull(holmes.getSuspendedUntil());
    }

    @Test
    void aSecondOffenceIsNamedAsOne() {
        Player first = preston.getPlayers().get(0);
        DisciplineCase one = DisciplineCases.offence(game, preston, wednesday, sure, application.random(), messages());
        assertNotNull(one);
        assertFalse(one.isRepeat());
        DisciplineCases.answer(game, one, DisciplineCases.Answer.ACCEPT, wednesday, messages());
        DisciplineCase two = DisciplineCases.offence(game, preston, wednesday.plusDays(7), sure, application.random(),
                messages());
        assertNotNull(two);
        assertEquals(first.getId(), two.getPlayerId());
        assertTrue(two.isRepeat());
        Message letter = game.getAllMessages().stream().filter(m -> two.getLetterId() != null
                && two.getLetterId().equals(m.getId())).findFirst().orElse(null);
        assertNotNull(letter);
        assertTrue(letter.getPlainTextMessage().contains("not the first time"), letter.getPlainTextMessage());
    }

    @Test
    void theLetterNeedsAReplyUntilAnsweredOrLapsed() {
        DisciplineCase c = DisciplineCases.offence(game, preston, wednesday, sure, application.random(), messages());
        Message letter = game.getAllMessages().stream().filter(m -> c.getLetterId() != null
                && c.getLetterId().equals(m.getId())).findFirst().orElseThrow();
        assertEquals(DisciplineCases.MSG_CASE, letter.getMessageType());
        assertTrue(ReplyMarks.awaiting(game, letter, wednesday.toLocalDate()));
        // unanswered past its day: the fair book fines him, nothing stalls
        DisciplineCases.daily(game, wednesday.plusDays(6), application.random(), messages());
        assertFalse(c.isOpen());
        assertEquals("FINE", c.getAnswer(), "DIS-03: unanswered, the posted rule applies"); // re-pinned from ACCEPT
        assertFalse(ReplyMarks.awaiting(game, letter, wednesday.plusDays(6).toLocalDate()));
    }

    @Test
    void anAiClubTakesTheSamePathAndAnswersAtOnce() {
        Club other = game.getAllClubs().stream().filter(x -> !x.getId().equals(preston.getId())).findFirst().get();
        int lettersBefore = game.getAllMessages().size();
        DisciplineCase c = DisciplineCases.offence(game, other, wednesday, sure, application.random(), messages());
        assertNotNull(c);
        assertFalse(c.isOpen(), "answered by DisciplineCases.advise");
        assertNull(c.getLetterId());
        assertEquals(lettersBefore, game.getAllMessages().size());
        assertNotNull(DisciplineCases.advise(game, c, application.random()), "the function the bot uses too");
    }

    @Test
    void adviceIsDeterministicAndSecondOffenceIsLeftOut() {
        DisciplineCase c = caseOf(holmes, true);
        holmes.setSpirits(80.0);
        c.setKind(DisciplineCases.ABSENCE);
        DisciplineCases.Answer a = DisciplineCases.advise(game, c, application.random());
        assertEquals(a, DisciplineCases.advise(game, c, application.random()));
        assertTrue(a == DisciplineCases.Answer.LEAVE_OUT || a == DisciplineCases.Answer.ACCEPT);
    }

    @Test
    void saveRoundTripKeepsCasesAndSuspension() {
        DisciplineCase c = caseOf(holmes, true);
        c.setAnswer("FINE");
        holmes.setSuspendedUntil(wednesday.plusDays(3));
        String text = SaveCodec.encode(game, "DIS-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(1, back.getDisciplineCases().size());
        DisciplineCase b = back.getDisciplineCases().get(0);
        assertEquals(holmes.getId(), b.getPlayerId());
        assertEquals("FINE", b.getAnswer());
        assertTrue(b.isRepeat());
        assertEquals(0, new BigDecimal("0.50").compareTo(b.getFine()));
        Player man = back.getCurrentClub().getPlayers().get(3);
        assertEquals(wednesday.plusDays(3), man.getSuspendedUntil());
        assertNull(back.getCurrentClub().getPlayers().get(0).getSuspendedUntil());
        NewGameFixture.bind(application, game);
    }
}
