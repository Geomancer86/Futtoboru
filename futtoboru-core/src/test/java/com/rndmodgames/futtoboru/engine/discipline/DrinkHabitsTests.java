package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** VH-5a: the hidden drink habit, offences that follow it, the choice letter, relapse, AI choice, saves. */
@Tag("slow")
class DrinkHabitsTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Player holmes;
    private LocalDateTime wednesday;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        holmes = preston.getPlayers().get(3);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setInjury(null);
            p.setSuspendedUntil(null);
        }
        if (preston.getCommittee() != null) {
            preston.getCommittee().setRuleScale(RuleBook.FAIR);
        }
        wednesday = game.getGameStartDate().plusDays(90).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private DisciplineCase choiceCase(Player p) {
        DisciplineCase c = new DisciplineCase();
        c.setId((long) game.getDisciplineCases().size() + 1);
        c.setClubId(preston.getId());
        c.setPlayerId(p.getId());
        c.setKind(DisciplineCases.DRINK);
        c.setOffenceDate(wednesday.minusDays(1));
        c.setFine(new BigDecimal("0.50"));
        c.setDrinkChoice(true);
        game.getDisciplineCases().add(c);
        return c;
    }

    // ------------------------------------------------------------------------------------------------ the habit

    @Test
    void theHabitsSpreadLikeAnEra() {
        double sum = 0;
        int abstainers = 0;
        int heavy = 0;
        int n = 20000;
        for (long id = 1; id <= n; id++) {
            double h = DrinkHabits.generate(id);
            assertTrue(h >= 0 && h <= 100);
            sum += h;
            abstainers += h < 15 ? 1 : 0;
            heavy += h >= 60 ? 1 : 0;
        }
        assertEquals(31.0, sum / n, 2.0, "mean about 31");
        assertTrue(abstainers > n * 0.25 && abstainers < n * 0.5, "a good share seldom drink: " + abstainers);
        assertTrue(heavy > n * 0.08 && heavy < n * 0.25, "a few drink hard: " + heavy);
        assertEquals(DrinkHabits.generate(77), DrinkHabits.generate(77), "the same man, the same habit");
    }

    @Test
    void aPledgedManOffendsFarLessAndAHeavyOneMore() {
        holmes.setDrinkHabit(31.0);
        double plain = DrinkHabits.factor(holmes);
        holmes.setPledgeOn(wednesday);
        double pledged = DrinkHabits.factor(holmes);
        holmes.setPledgeOn(null);
        holmes.setDrinkHabit(90.0);
        assertEquals(1.0, plain, 0.001);
        assertEquals(0.3, pledged, 0.001);
        assertTrue(DrinkHabits.factor(holmes) > 2.5);
    }

    @Test
    void offencesFollowTheHabit() {
        Map<String, Double> sure = DisciplineCases.defaults();
        sure.put("man-week-rate", 1000.0); // the first available man offends
        int[] drink = new int[2];
        double[] habits = { 0.0, 100.0 };
        for (int h = 0; h < 2; h++) {
            for (Player p : preston.getPlayers()) {
                p.setDrinkHabit(habits[h]);
            }
            for (int w = 0; w < 80; w++) {
                game.getDisciplineCases().clear();
                DisciplineCase c = DisciplineCases.offence(game, preston, wednesday.plusDays(7L * w), sure,
                        application.random(), messages());
                assertNotNull(c);
                drink[h] += DisciplineCases.DRINK.equals(c.getKind()) ? 1 : 0;
            }
        }
        assertEquals(0, drink[0], "a man who never drinks is never drunk");
        assertTrue(drink[1] > 80 * 0.25, "a heavy drinker is often drunk: " + drink[1] + "/80");
    }

    /** Offence rate over the club-weeks of a season: the habits move it within a few percent of the flat chance. */
    @Test
    void theOverallRateStaysCloseToTheFlatChance() {
        Map<String, Double> rules = DisciplineCases.rules();
        int flat = offencesOverASeason(rules, true);
        int byHabit = offencesOverASeason(rules, false);
        System.out.println("VH-5a offence rate over 30 Wednesdays, all clubs: flat habit " + flat + ", by habit " + byHabit);
        assertTrue(flat > 20, "enough offences to compare: " + flat);
        assertEquals(flat, byHabit, flat * 0.3, "by habit " + byHabit + " against flat " + flat);
    }

    private int offencesOverASeason(Map<String, Double> rules, boolean flat) {
        game.getDisciplineCases().clear();
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Player p : club.getPlayers()) {
                p.setDrinkHabit(flat ? Double.valueOf(31.0) : null);
                p.setPledgeOn(null);
                p.setSuspendedUntil(null);
                p.setSpirits(null);
            }
        }
        for (int w = 0; w < 30; w++) {
            LocalDateTime day = wednesday.plusDays(7L * w);
            for (Club club : ContractManager.uniqueClubs(game)) {
                for (Player p : club.getPlayers()) {
                    p.setSuspendedUntil(null);
                }
                DisciplineCase c = DisciplineCases.offence(game, club, day, rules, application.random(),
                        club == preston ? null : messages());
                if (c != null) {
                    n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ the letter

    @Test
    void aSecondDrinkOffenceOfTheYearAsksForAChoice() {
        Map<String, Double> sure = DisciplineCases.defaults();
        sure.put("man-week-rate", 1000.0);
        sure.put("kind-absence", 0.0);
        sure.put("kind-late-train", 0.0);
        sure.put("kind-insolence", 0.0);
        for (Player p : preston.getPlayers()) {
            p.setDrinkHabit(40.0);
        }
        DisciplineCase one = DisciplineCases.offence(game, preston, wednesday, sure, application.random(), messages());
        assertEquals(DisciplineCases.DRINK, one.getKind());
        assertFalse(one.isDrinkChoice(), "the first is the usual letter");
        DisciplineCase two = DisciplineCases.offence(game, preston, wednesday.plusDays(7), sure, application.random(),
                messages());
        assertTrue(two.isDrinkChoice(), "the second asks for a choice");
        assertNotNull(two.getLetterId());
        assertNotNull(two.getReplyBy());
    }

    @Test
    void takingThePledgeIsCheapAndLowersTheHabit() {
        holmes.setDrinkHabit(70.0);
        DisciplineCase c = choiceCase(holmes);
        BigDecimal before = preston.getClubBalance();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.PLEDGE, wednesday, messages());
        assertEquals(50.0, holmes.getDrinkHabit(), 0.001);
        assertNotNull(holmes.getPledgeOn());
        assertEquals("pledge", holmes.getPledgeKind());
        assertEquals(0, before.subtract(new BigDecimal("0.05")).compareTo(preston.getClubBalance()), "a shilling");
        assertEquals(51.0, Spirits.of(holmes), 0.001);
        assertTrue(TeamSheetsAvailable(holmes), "he plays on");
        assertEquals("PLEDGE", c.getAnswer());
    }

    @Test
    void aFineByTheRuleBookBooksIncomeAndBarelyMovesTheHabit() {
        holmes.setDrinkHabit(70.0);
        DisciplineCase c = choiceCase(holmes);
        BigDecimal before = preston.getClubBalance();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.FINE, wednesday, messages());
        assertEquals(68.0, holmes.getDrinkHabit(), 0.001);
        assertEquals(0, before.add(new BigDecimal("0.50")).compareTo(preston.getClubBalance()));
        assertNull(holmes.getPledgeOn(), "no promise");
    }

    @Test
    void aRetreatCostsMoneyAndWeeksButDropsTheHabitFurther() {
        preston.setClubBalance(new BigDecimal("500"));
        holmes.setDrinkHabit(80.0);
        DisciplineCase c = choiceCase(holmes);
        BigDecimal before = preston.getClubBalance();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.RETREAT, wednesday, messages());
        assertEquals(40.0, holmes.getDrinkHabit(), 0.001);
        assertEquals(0, before.subtract(new BigDecimal("3")).compareTo(preston.getClubBalance()), "three pounds");
        assertEquals(Availability.Reason.IN_RETREAT, Availability.of(holmes, wednesday.plusDays(10)).getReason());
        assertEquals(Availability.Reason.AVAILABLE, Availability.of(holmes, wednesday.plusWeeks(7)).getReason());
        assertEquals("retreat", holmes.getPledgeKind());
        DrinkHabits.Offer retreat = DrinkHabits.offer(preston, holmes, c, DrinkHabits.Choice.RETREAT);
        assertEquals(6, retreat.weeksOut());
    }

    @Test
    void aRetreatThePurseCannotBearBecomesThePledge() {
        preston.setClubBalance(BigDecimal.ONE);
        holmes.setDrinkHabit(80.0);
        DisciplineCase c = choiceCase(holmes);
        DisciplineCases.answer(game, c, DisciplineCases.Answer.RETREAT, wednesday, messages());
        assertEquals("PLEDGE", c.getAnswer());
        assertNull(holmes.getRetreatUntil());
    }

    @Test
    void releaseSendsHimAwayOrFallsBackToTheFine() {
        DisciplineCase c = choiceCase(holmes);
        int men = preston.getPlayers().size();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.RELEASE, wednesday, messages());
        assertEquals(c.getAnswer().equals("RELEASE") ? men - 1 : men, preston.getPlayers().size());
        assertTrue(c.getAnswer().equals("RELEASE") || c.getAnswer().equals("FINE"));
        // a club at eleven men cannot release: the rule book's fine
        while (preston.getPlayers().size() > 11) {
            preston.getPlayers().remove(preston.getPlayers().size() - 1);
        }
        Player stays = preston.getPlayers().get(0);
        DisciplineCase d = choiceCase(stays);
        DisciplineCases.answer(game, d, DisciplineCases.Answer.RELEASE, wednesday, messages());
        assertEquals("FINE", d.getAnswer());
        assertEquals(11, preston.getPlayers().size());
    }

    // ------------------------------------------------------------------------------------------------ relapse

    @Test
    void relapseChanceFollowsHabitSpiritsAndTheClubsRule() {
        double steady = DrinkHabits.weeklyRelapse(preston, 30, 50, false);
        assertTrue(DrinkHabits.weeklyRelapse(preston, 80, 50, false) > steady, "a heavier habit");
        assertTrue(DrinkHabits.weeklyRelapse(preston, 30, 10, false) > steady, "low spirits");
        assertTrue(DrinkHabits.weeklyRelapse(preston, 30, 50, true) < steady, "a retreat holds better");
        double fair = DrinkHabits.weeklyRelapse(preston, 30, 50, false);
        assertTrue(com.rndmodgames.futtoboru.engine.training.TrainingMethods.set(preston, "temperance", 1888));
        assertTrue(RuleBook.temperance(preston));
        assertTrue(DrinkHabits.weeklyRelapse(preston, 30, 50, false) < fair, "the temperance rule helps");
    }

    @Test
    void aPledgedManMayBreakItAndThePlayerGetsALetter() {
        for (Player p : preston.getPlayers()) {
            p.setDrinkHabit(100.0);
            p.setSpirits(0.0);
            p.setPledgeOn(wednesday.minusWeeks(1));
            p.setPledgeKind("pledge");
        }
        LocalDateTime monday = wednesday.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        DisciplineCase relapse = null;
        for (int w = 0; w < 20 && relapse == null; w++) {
            DrinkHabits.weekly(game, monday.plusWeeks(w), application.random(), messages());
            for (DisciplineCase c : game.getDisciplineCases()) {
                if (c.isRelapse() && preston.getId().equals(c.getClubId())) {
                    relapse = c;
                }
            }
        }
        assertNotNull(relapse, "among eleven heavy men on a pledge someone breaks it");
        assertTrue(relapse.isDrinkChoice());
        assertNotNull(relapse.getLetterId(), "the secretary is written to");
        Player broke = DisciplineCases.playerOf(game, relapse);
        assertNull(broke.getPledgeOn(), "the pledge is gone");
    }

    @Test
    void aPledgeKeptRunsOutAndTheLowerHabitStays() {
        holmes.setDrinkHabit(10.0);
        holmes.setSpirits(80.0);
        holmes.setPledgeOn(wednesday);
        LocalDateTime monday = wednesday.plusWeeks(30).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        DrinkHabits.weekly(game, monday, application.random(), messages());
        assertNull(holmes.getPledgeOn(), "term over");
        assertTrue(holmes.getDrinkHabit() <= 10.0);
    }

    @Test
    void habitDriftsDownUnderTemperanceAndUpWhenLow() {
        // FIX-DRINKDRIFT: a man at his own base feels no pull, so only the drift shows
        double base = DrinkHabits.generate(holmes.getId());
        holmes.setDrinkHabit(base);
        holmes.setSpirits(20.0);
        LocalDateTime monday = wednesday.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        DrinkHabits.weekly(game, monday, application.random(), messages());
        assertTrue(holmes.getDrinkHabit() > base, "low spirits push it up");
        holmes.setDrinkHabit(50.0);
        holmes.setSpirits(80.0);
        holmes.setPledgeOn(monday);
        DrinkHabits.weekly(game, monday.plusWeeks(1), application.random(), messages());
        assertTrue(holmes.getDrinkHabit() < 50.0, "a pledge pulls it down");
    }

    // ------------------------------------------------------------------------------------------------ AI

    @Test
    void anAiClubChoosesByItsBookAndItsPurse() {
        List<Player> men = new ArrayList<>(preston.getPlayers());
        men.sort((a, b) -> Double.compare(ContractTerms.ability(b), ContractTerms.ability(a)));
        Player star = men.get(0);
        Player fringe = men.get(men.size() - 1);
        star.setDrinkHabit(80.0);
        fringe.setDrinkHabit(80.0);
        preston.setClubBalance(new BigDecimal("5000"));
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        assertEquals(DisciplineCases.Answer.RETREAT, DrinkHabits.advise(preston, star), "worth a cure, and can pay");
        assertEquals(DisciplineCases.Answer.PLEDGE, DrinkHabits.advise(preston, fringe), "a fair book: the pledge");
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        assertEquals(DisciplineCases.Answer.RELEASE, DrinkHabits.advise(preston, fringe), "a strict book: out");
        star.setDrinkHabit(20.0);
        assertEquals(DisciplineCases.Answer.FINE, DrinkHabits.advise(preston, star), "a strict book fines a light drinker");
        preston.setClubBalance(BigDecimal.ONE);
        star.setDrinkHabit(80.0);
        assertEquals(DisciplineCases.Answer.FINE, DrinkHabits.advise(preston, star), "no money for the cure");
    }

    @Test
    void anAiClubAnswersADrinkChoiceAtOnce() {
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers().size() > 11 && c.getCommittee() != null) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        other.getCommittee().setRuleScale(RuleBook.FAIR);
        Player p = other.getPlayers().get(2);
        p.setDrinkHabit(60.0);
        DisciplineCase c = new DisciplineCase();
        c.setId(900L);
        c.setClubId(other.getId());
        c.setPlayerId(p.getId());
        c.setKind(DisciplineCases.DRINK);
        c.setOffenceDate(wednesday.minusDays(1));
        c.setFine(new BigDecimal("0.50"));
        c.setDrinkChoice(true);
        game.getDisciplineCases().add(c);
        DisciplineCases.Answer a = DisciplineCases.advise(game, c, application.random());
        assertEquals(DrinkHabits.advise(other, p), a);
        DisciplineCases.answer(game, c, a, wednesday, null);
        assertFalse(c.isOpen());
        assertTrue(a == DisciplineCases.Answer.PLEDGE || a == DisciplineCases.Answer.RETREAT
                || a == DisciplineCases.Answer.RELEASE);
    }

    // ------------------------------------------------------------------------------------------------ observers, saves

    @Test
    void theTrainerSaysWordsNeverANumber() {
        holmes.setDrinkHabit(90.0);
        assertEquals("drink_note_2", DrinkHabits.noteKey(game, holmes), "one offence on the books: no heavier word yet");
        choiceCase(holmes);
        choiceCase(holmes);
        assertEquals("drink_note_4", DrinkHabits.noteKey(game, holmes));
    }

    @Test
    void saveRoundTripKeepsHabitPledgeRetreatAndCase() {
        holmes.setDrinkHabit(63.5);
        holmes.setPledgeOn(wednesday);
        holmes.setPledgeKind("retreat");
        holmes.setRetreatUntil(wednesday.plusWeeks(6));
        DisciplineCase c = choiceCase(holmes);
        c.setRelapse(true);
        String text = SaveCodec.encode(game, "VH-5a", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club club = loaded.getGame().getClubById(preston.getId());
        Player back = null;
        for (Player p : club.getPlayers()) {
            if (holmes.getId().equals(p.getId())) {
                back = p;
            }
        }
        assertNotNull(back);
        assertEquals(63.5, back.getDrinkHabit(), 0.0001);
        assertEquals("retreat", back.getPledgeKind());
        assertEquals(wednesday, back.getPledgeOn());
        assertEquals(wednesday.plusWeeks(6), back.getRetreatUntil());
        DisciplineCase cc = loaded.getGame().getDisciplineCases().get(loaded.getGame().getDisciplineCases().size() - 1);
        assertTrue(cc.isDrinkChoice() && cc.isRelapse());
    }

    @Test
    void anOldSaveWithoutHabitsGivesTheSameMenTheSameHabits() {
        Player p = preston.getPlayers().get(1);
        p.setDrinkHabit(null);
        double first = DrinkHabits.of(p);
        p.setDrinkHabit(null);
        assertEquals(first, DrinkHabits.of(p), 0.0);
        assertEquals(DrinkHabits.generate(p.getId()), first, 0.0);
    }

    private static boolean TeamSheetsAvailable(Player p) {
        return Availability.isAvailable(p);
    }
}
