package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CharityRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Def;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Rules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * CHARITY-01: a local charity cup is invited, answered, drawn on free days, played with the gate for its charity, and
 * won; the AI clubs answer by the same rule as the manager's club's committee would.
 */
class CharityCupsTests extends BaseTest {

    private static final LocalDate FIRST = CharityCups.firstRound(1889, 4);
    private static final Rules RULES = CharityCupData.DEFAULTS;

    private EngineTestWorld world;
    private Def def;
    private MessageManager messages;
    private RandomSource root;

    @BeforeEach
    void world() {
        world = new EngineTestWorld(application, 6);
        world.game.setGameDate(LocalDateTime.of(1889, 3, 10, 12, 0));
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            world.club(i).setDataId("club-" + i);
            world.club(i).setStature(40.0);
            world.club(i).setClubBalance(BigDecimal.ZERO);
            world.club(i).setSeasonExpenditure(BigDecimal.ZERO);
            world.club(i).setMonthExpenditure(BigDecimal.ZERO);
            ids.add("club-" + i);
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        def = new Def("test-cup", "Test Charity Cup", "Testshire", "the Test infirmary", null, ids, 4, 1888, null);
        messages = world.engine.getMessageManager();
        root = Futtoboru.randomOf(application);
    }

    private CharityRecord invited() {
        return CharityCups.invite(world.game, RULES, def, 1888, FIRST, LocalDate.of(1889, 3, 10), messages);
    }

    private Message letter() {
        for (Message m : world.game.getAllMessages()) {
            if (CharityCups.MSG_INVITATION.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void firstRoundIsTheFirstSaturdayOfTheMonth() {
        assertEquals(LocalDate.of(1889, 4, 6), FIRST);
        assertEquals(java.time.DayOfWeek.SATURDAY, CharityCups.firstRound(1890, 5).getDayOfWeek());
    }

    @Test
    void theManagersClubGetsALetterAndTheAiClubsAnswerByTheSameRule() {
        world.club(3).setBudget(new Budget());
        world.club(3).getBudget().setFacilityLimit(new BigDecimal("100"));
        world.club(3).setClubBalance(new BigDecimal("-80")); // in debt: declines
        for (int i = 0; i < 3; i++) { // three fixtures in the cup's weeks: congested, declines
            Match m = new Match();
            m.setId(world.game.getIdAllocator().nextId());
            m.setMatchType(Match.FRIENDLY_MATCH);
            m.setHomeClubId(world.club(2).getId());
            m.setAwayClubId(world.club(4).getId());
            m.setMatchDateTime(FIRST.plusDays(i + 1).atTime(15, 0));
            world.club(2).getScheduledMatches().add(m);
        }
        CharityRecord rec = invited();
        assertEquals(6, rec.getInvited().size());
        assertTrue(rec.getDeclined().contains(world.club(3).getId()), "in debt");
        assertTrue(rec.getDeclined().contains(world.club(2).getId()), "congested");
        assertTrue(rec.getAccepted().contains(world.club(1).getId()));
        assertTrue(rec.getAccepted().contains(world.club(4).getId()));
        assertFalse(rec.getAccepted().contains(world.club(0).getId()), "the manager's club answers by letter");
        assertTrue(rec.awaits(world.club(0).getId()));
        Message letter = letter();
        assertNotNull(letter);
        assertTrue(letter.getPlainTextMessage().contains("Test infirmary"));
        assertTrue(ReplyMarks.awaiting(world.game, letter, LocalDate.of(1889, 3, 11)));
        // the rule is the same for any club: the manager's club in the same case would decline too
        assertEquals(CharityCups.aiAccepts(world.game, RULES, world.club(1), FIRST),
                CharityCups.aiAccepts(world.game, RULES, world.club(0), FIRST));
        assertFalse(CharityCups.aiAccepts(world.game, RULES, world.club(2), FIRST));
    }

    @Test
    void acceptingEntersTheCupAndDecliningCostsALittleGoodwill() {
        invited();
        Message letter = letter();
        int mood = Supporters.of(world.club(0)).getMood();
        assertTrue(CharityCups.answer(world.game, null, letter, false));
        assertEquals(mood - RULES.declineMood(), Supporters.of(world.club(0)).getMood());
        assertEquals(CharityCups.CAUSE_DECLINED, Supporters.of(world.club(0)).getCauses().get(0).getCause());
        assertEquals(Boolean.FALSE, CharityCups.answerOf(world.game, letter));
        assertTrue(ReplyMarks.answered(world.game, letter), "answered");
        assertFalse(CharityCups.answer(world.game, null, letter, true), "once");

        EngineTestWorld other = new EngineTestWorld(application, 6);
        other.game.setGameDate(LocalDateTime.of(1889, 3, 10, 12, 0));
        for (int i = 0; i < 6; i++) {
            other.club(i).setDataId("club-" + i);
        }
        Person owner = new Person();
        owner.setCurrentClubId(other.club(0).getId());
        other.game.setOwner(owner);
        CharityRecord rec = CharityCups.invite(other.game, RULES, def, 1888, FIRST, LocalDate.of(1889, 3, 10),
                other.engine.getMessageManager());
        Message l2 = null;
        for (Message m : other.game.getAllMessages()) {
            if (CharityCups.MSG_INVITATION.equals(m.getMessageType())) {
                l2 = m;
            }
        }
        int before = Supporters.of(other.club(0)).getMood();
        assertTrue(CharityCups.answer(other.game, null, l2, true));
        assertTrue(rec.getAccepted().contains(other.club(0).getId()));
        assertEquals(before, Supporters.of(other.club(0)).getMood(), "accepting costs nothing");
    }

    @Test
    void anUnansweredLetterLapsesWithoutCostAndTheCupIsDrawnAmongTheOthers() {
        CharityRecord rec = invited();
        int mood = Supporters.of(world.club(0)).getMood();
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        assertEquals(CharityRecord.DRAWN, rec.getStage());
        assertTrue(rec.getDeclined().contains(world.club(0).getId()));
        assertEquals(mood, Supporters.of(world.club(0)).getMood(), "a lapsed letter costs nothing");
        assertEquals(5, rec.getAccepted().size());
    }

    @Test
    void theCupIsMadeAsACompetitionOfTheGameWithTheBracketAndTheCharityOnEveryTie() {
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        Competition cup = null;
        for (Competition c : world.game.getAllCups()) {
            if (CharityCups.isCharity(c)) {
                cup = c;
            }
        }
        assertNotNull(cup, "created in the game's cups");
        assertEquals("charity-test-cup", cup.getDataId());
        assertEquals(Competition.COMPETITION_CUP, cup.getCompetitionType());
        CompetitionEdition edition = cup.getEditions().get(0);
        assertEquals("Test Charity Cup 1888-89", edition.getName());
        assertEquals(6, edition.getParticipantClubsIds().size());
        List<Match> ties = new ArrayList<>();
        for (Club c : world.clubs) {
            for (Match m : c.getScheduledMatches()) {
                // a later round is held by every entrant until its clubs are known (as in the FA Cup)
                if (edition.getId().equals(m.getCompetitionEditionId()) && m.getRound() != null && m.getRound() == 1
                        && !ties.contains(m)) {
                    ties.add(m);
                }
            }
        }
        assertEquals(2, ties.size(), "6 clubs: 8 slots, two first-round ties and two byes");
        for (Match m : ties) {
            assertEquals("the Test infirmary", m.getCharity());
            assertEquals(Match.CUP_MATCH, m.getMatchType());
            assertEquals(1, m.getRound());
            assertEquals(FIRST, m.getMatchDateTime().toLocalDate());
        }
        assertEquals(CharityRecord.DRAWN, rec.getStage());
        assertEquals(edition.getId(), rec.getEditionId());
    }

    @Test
    void theFixturesNeverClashWithTheLeagueOrAnyOtherMatchOfTheClubs() {
        invited();
        CharityCups.answer(world.game, null, letter(), true);
        // League fixtures on the first two Saturdays for every club, a friendly on the third
        Set<LocalDate> busy = new HashSet<>();
        for (int w = 0; w < 3; w++) {
            LocalDate day = FIRST.plusWeeks(w);
            busy.add(day);
            for (int i = 0; i < 6; i += 2) {
                Match m = new Match();
                m.setId(world.game.getIdAllocator().nextId());
                m.setMatchType(w < 2 ? Match.LEAGUE_MATCH : Match.FRIENDLY_MATCH);
                m.setHomeClubId(world.club(i).getId());
                m.setAwayClubId(world.club(i + 1).getId());
                m.setMatchDateTime(day.atTime(15, 0));
                world.club(i).getScheduledMatches().add(m);
                world.club(i + 1).getScheduledMatches().add(m);
            }
        }
        CharityRecord rec = world.game.getCharityRecords().get(0);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        List<LocalDateTime> dates = CharityCups.roundDates(world.game, new ArrayList<>(rec.getAccepted()), FIRST, 3, 7);
        assertEquals(3, dates.size());
        LocalDate previous = null;
        for (LocalDateTime d : dates) {
            assertFalse(busy.contains(d.toLocalDate()), "not on a day the clubs play: " + d);
            assertTrue(d.getDayOfWeek() != java.time.DayOfWeek.SUNDAY);
            assertTrue(previous == null || !d.toLocalDate().isBefore(previous.plusDays(3)), "rounds apart");
            previous = d.toLocalDate();
        }
        // and no club has two matches on one day, whatever the type
        for (Club c : world.clubs) {
            Set<LocalDate> days = new HashSet<>();
            for (Match m : c.getScheduledMatches()) {
                if (m.getHomeClubId() == null || m.getAwayClubId() == null) {
                    continue; // a later round held until its clubs are known
                }
                assertTrue(days.add(m.getMatchDateTime().toLocalDate()), c.getName() + " twice on " + m.getMatchDateTime());
            }
        }
    }

    /** FIX-DEVREDS: a club busy every day for over three weeks pushed the round onto its base day, a double booking. */
    @Test
    void aRoundWaitsPastALongBusySpellInsteadOfDoubleBooking() {
        Club busyClub = world.club(1);
        for (int d = 0; d < 30; d++) {
            Match m = new Match();
            m.setId(world.game.getIdAllocator().nextId());
            m.setMatchType(Match.FRIENDLY_MATCH);
            m.setHomeClubId(busyClub.getId());
            m.setAwayClubId(world.club(2).getId());
            m.setMatchDateTime(FIRST.plusDays(d).atTime(15, 0));
            busyClub.getScheduledMatches().add(m);
        }
        List<Long> clubs = List.of(world.club(0).getId(), busyClub.getId());
        List<LocalDateTime> dates = CharityCups.roundDates(world.game, clubs, FIRST, 2, 7);
        assertEquals(FIRST.plusDays(30), dates.get(0).toLocalDate(), "the first day the busy club is free");
        assertTrue(dates.get(1).toLocalDate().isAfter(dates.get(0).toLocalDate().plusDays(2)), "rounds apart");
        for (LocalDateTime d : dates) {
            assertTrue(SeasonCalendar.isFree(world.game, busyClub.getId(), d.toLocalDate()), "never on a busy day: " + d);
        }
    }

    @Test
    void tooFewClubsAndTheCupIsNotHeld() {
        for (int i = 1; i < 6; i++) { // every AI club in debt
            world.club(i).setBudget(new Budget());
            world.club(i).getBudget().setFacilityLimit(new BigDecimal("100"));
            world.club(i).setClubBalance(new BigDecimal("-80"));
        }
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        assertEquals(CharityRecord.NOT_HELD, rec.getStage());
        assertTrue(world.game.getAllCups().isEmpty(), "no competition made");
        boolean told = false;
        for (Message m : world.game.getAllMessages()) {
            told |= CharityCups.MSG_NOT_HELD.equals(m.getMessageType());
        }
        assertTrue(told, "the manager's club is told");
    }

    @Test
    void theGateGoesToTheCharityAndTheHomeClubStillPaysItsCostsOnce() {
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        Match tie = null;
        for (Club c : world.clubs) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getCharity() != null && m.getHomeClubId() != null && m.getAwayClubId() != null && tie == null) {
                    tie = m;
                }
            }
        }
        assertNotNull(tie);
        Club home = world.game.getClubById(tie.getHomeClubId());
        Club away = world.game.getClubById(tie.getAwayClubId());
        BigDecimal balance = home.getClubBalance();
        assertTrue(CharityCups.takeGate(world.game, tie, new BigDecimal("12.50")));
        assertTrue(CharityCups.takeGate(world.game, tie, new BigDecimal("7.50")));
        assertEquals(0, new BigDecimal("20.00").compareTo(rec.getRaised()));
        assertEquals(0, balance.compareTo(home.getClubBalance()), "no club books the gate");
        tie.setMatchRevenue(new BigDecimal("20.00"));
        CharityCups.afterMatch(world.game, null, messages, tie, home, away);
        BigDecimal cost = com.rndmodgames.futtoboru.data.ClubEconomy.pounds(RULES.expensePence());
        assertEquals(0, balance.subtract(cost).compareTo(home.getClubBalance()), "the home club pays its costs");
        CharityCups.afterMatch(world.game, null, messages, tie, home, away);
        assertEquals(0, balance.subtract(cost).compareTo(home.getClubBalance()), "once");
        // FIX-ECOSEASON (D31): the cost has its record in the books, once
        BigDecimal booked = BigDecimal.ZERO;
        for (com.rndmodgames.futtoboru.data.ClubExpenses e : home.getExpensesHistory()) {
            if (e.getMatchdayExpenses() != null) {
                booked = booked.add(e.getMatchdayExpenses());
            }
        }
        assertEquals(0, cost.compareTo(booked), "the costs are booked as a match-day record");
        assertEquals(0, cost.compareTo(rec.getExpenses()));
        // an ordinary match: nothing taken for charity
        Match league = world.leagueMatch(world.club(0), world.club(1));
        assertFalse(CharityCups.takeGate(world.game, league, BigDecimal.TEN));
    }

    @Test
    void theWinnerGainsALittleStatureAndMoodAndTheFinalistsAreTold() {
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        Competition cup = world.game.getAllCups().get(0);
        CompetitionEdition edition = cup.getEditions().get(0);
        Club winner = world.club(0);
        Club runnerUp = world.club(1);
        edition.setRunnersUpId(runnerUp.getId());
        int wMood = Supporters.of(winner).getMood();
        int rMood = Supporters.of(runnerUp).getMood();
        rec.setRaised(new BigDecimal("33.00"));
        CharityCups.onComplete(world.game, null, messages, cup, edition, winner);
        assertEquals(CharityRecord.DONE, rec.getStage());
        assertEquals(40.0 + RULES.winStature(), winner.getStature(), 0.0001);
        assertEquals(wMood + RULES.winMood(), Supporters.of(winner).getMood());
        assertEquals(rMood + RULES.finalMood(), Supporters.of(runnerUp).getMood());
        assertEquals(40.0, runnerUp.getStature(), 0.0001, "only the winner gains stature");
        boolean told = false;
        for (Message m : world.game.getAllMessages()) {
            told |= CharityCups.MSG_RESULT.equals(m.getMessageType()) && m.getPlainTextMessage().contains("Test infirmary");
        }
        assertTrue(told, "the manager's club was in the final");
    }

    @Test
    void theStatureStaysUnderTheCeiling() {
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        Competition cup = world.game.getAllCups().get(0);
        world.club(2).setStature(75.0); // at the 1888 ceiling
        CharityCups.onComplete(world.game, null, messages, cup, cup.getEditions().get(0), world.club(2));
        assertEquals(75.0, world.club(2).getStature(), 0.0001);
    }

    @Test
    void theAiClubsPlayTheCupToTheEndByTheOrdinaryCupMachinery() {
        CharityRecord rec = invited();
        CharityCups.answer(world.game, null, letter(), true);
        CharityCups.draw(world.game, RULES, def, rec, root, messages);
        Competition cup = world.game.getAllCups().get(0);
        CompetitionEdition edition = cup.getEditions().get(0);
        com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder recorder =
                new com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder(application, messages);
        for (int guard = 0; guard < 10 && edition.getChampionsId() == null; guard++) {
            List<Match> due = new ArrayList<>();
            for (Club c : world.clubs) {
                for (Match m : c.getScheduledMatches()) {
                    if (edition.getId().equals(m.getCompetitionEditionId()) && m.getHomeClubId() != null
                            && m.getAwayClubId() != null && !due.contains(m)) {
                        due.add(m);
                    }
                }
            }
            assertFalse(due.isEmpty(), "a tie is always ready until the cup is won");
            for (Match m : due) {
                EngineTestWorld.score(m, 2, 1);
                recorder.record(m);
            }
        }
        assertNotNull(edition.getChampionsId(), "won");
        assertNotNull(edition.getRunnersUpId());
        assertEquals(CharityRecord.DONE, rec.getStage());
    }
}
