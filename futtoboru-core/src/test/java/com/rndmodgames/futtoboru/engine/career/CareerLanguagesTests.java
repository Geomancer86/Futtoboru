package com.rndmodgames.futtoboru.engine.career;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.system.SaveGame;

/** CAREER-11: the four uses of a secretary's languages, each with and without the language, and AI parity. */
@Tag("slow") // D111: 44 s, over the 2 s of a per-merge test
class CareerLanguagesTests extends BaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(1888, 9, 3, 0, 0);

    private SaveGame game;
    private Club mine;
    private Person me;
    private Person german;

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private static void speaks(Person p, String language, int level) {
        List<LanguageSkill> list = new ArrayList<>(p.getLanguages());
        list.removeIf(s -> language.equals(s.getLanguage()));
        list.add(new LanguageSkill(language, level, level, 0));
        p.setLanguages(list);
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        me = game.getOwner();
        me.setHomeLanguage("english");
        speaks(me, "english", 4);
        german = new Person();
        german.setHomeLanguage("german");
        speaks(german, "german", 4);
    }

    // ------------------------------------------------------------------------------------------- 1. signing

    @Test
    void talksAreHarderWithoutTheMansTongueAndAnInterpreterOrHisSecretaryHelps() {
        assertTrue(CareerLanguages.barrier(game, mine, german));
        double alone = CareerLanguages.talksFactor(game, mine, german, null);
        double between = CareerLanguages.talksFactor(game, mine, german, CareerLanguages.SECRETARY);
        assertTrue(alone < between && between < 1, "alone " + alone + ", through a secretary " + between);
        assertEquals(1.0, CareerLanguages.talksFactor(game, mine, german, CareerLanguages.INTERPRETER));
        assertTrue(CareerLanguages.interpreterFee(game, mine, german) > 0);
        // with the language there is no barrier and no fee
        speaks(me, "german", 2);
        assertFalse(CareerLanguages.barrier(game, mine, german));
        assertEquals(1.0, CareerLanguages.talksFactor(game, mine, german, null));
        assertEquals(0, CareerLanguages.interpreterFee(game, mine, german));
        // a man who speaks the club's tongue needs none either
        speaks(me, "german", 0);
        speaks(german, "english", 3);
        assertFalse(CareerLanguages.barrier(game, mine, german));
    }

    @Test
    void theInterpreterFeeIsChargedAtTheSend() {
        BigDecimal before = mine.getClubBalance();
        Offer o = new Offer(mine.getId(), 1L, Offer.PROFESSIONAL);
        o.setGoBetween(CareerLanguages.INTERPRETER);
        int fee = CareerLanguages.settle(game, mine, o, german, true, NOW);
        assertTrue(fee > 0);
        assertTrue(mine.getClubBalance().compareTo(before) < 0, "the club paid");
        // a go-between costs nothing; a man who needs none clears the choice
        Offer free = new Offer(mine.getId(), 1L, Offer.PROFESSIONAL);
        free.setGoBetween(CareerLanguages.INTERPRETER);
        assertEquals(0, CareerLanguages.settle(game, mine, free, me, true, NOW));
        assertNull(free.getGoBetween());
    }

    /**
     * FIX-SOAK4 (soak #136, GameplayLong seed 101: "an unexplained one-off payment of 2.5000"): the interpreter's and the
     * classes' fees are tagged administrative one-offs, which the money audit knows, not untagged "other" expenses.
     */
    @Test
    void languageFeesAreTaggedLedgerLinesTheMoneyAuditKnows() {
        Offer o = new Offer(mine.getId(), 1L, Offer.PROFESSIONAL);
        o.setGoBetween(CareerLanguages.INTERPRETER);
        int fee = CareerLanguages.settle(game, mine, o, german, true, NOW);
        CareerLanguages.setClasses(me, "german");
        CareerLanguages.weekly(game, NOW.toLocalDate());
        int tagged = 0;
        for (com.rndmodgames.futtoboru.data.ClubExpenses e : mine.getExpensesHistory()) {
            if (CareerLanguages.TAG_LANGUAGE.equals(e.getTag())) {
                tagged++;
                assertEquals(0, e.getOtherExpenses().signum(), "never an 'other' expense");
                assertTrue(e.getAdministrativeExpenses().signum() > 0);
            }
        }
        assertEquals(2, tagged, "the interpreter (" + fee + "d) and a week of classes");
        com.rndmodgames.futtoboru.autotest.GameInvariants.training("FIX-SOAK4", game);
    }

    @Test
    void anAiClubOfTheSameRulesHiresAnInterpreterWhenItCanPay() {
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && CareerLanguages.topPostOf(game, c) != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai, "an AI club has a secretary");
        Person sec = CareerLanguages.topPostOf(game, ai);
        sec.setLanguages(new ArrayList<>());
        speaks(sec, "english", 4);
        ai.setClubBalance(new BigDecimal("500"));
        Offer o = new Offer(ai.getId(), 1L, Offer.PROFESSIONAL);
        assertTrue(CareerLanguages.barrier(game, ai, german));
        assertTrue(CareerLanguages.settle(game, ai, o, german, false, NOW) > 0);
        assertEquals(CareerLanguages.INTERPRETER, o.getGoBetween());
        ai.setClubBalance(BigDecimal.ONE);
        Offer poor = new Offer(ai.getId(), 1L, Offer.PROFESSIONAL);
        assertEquals(0, CareerLanguages.settle(game, ai, poor, german, false, NOW));
        assertNull(poor.getGoBetween());
        assertTrue(CareerLanguages.talksFactor(game, ai, german, poor.getGoBetween()) < 1);
    }

    // ------------------------------------------------------------------------------------------- 2. a post abroad

    @Test
    void aClubAbroadWeighsHisLanguageAndTheFirstSeasonCarriesAHandicap() {
        Club abroad = new Club();
        abroad.setCountry(country("germany"));
        assertTrue(CareerLanguages.fit(abroad, me) < 0, "no German: weighs less");
        assertTrue(CareerLanguages.firstSeasonHandicap(abroad, me) > 0);
        assertEquals(CareerLanguages.fit(abroad, me), CareerLanguages.fit(abroad, new Person() {
            {
                setHomeLanguage("english");
                speaks(this, "english", 4);
            }
        }), "an AI secretary is weighed by the same rule");
        speaks(me, "german", 3);
        assertEquals(0, CareerLanguages.fit(abroad, me));
        assertEquals(0, CareerLanguages.firstSeasonHandicap(abroad, me));
        // British-only: nothing fires
        Club home = new Club();
        home.setCountry(country("england"));
        assertEquals(0, CareerLanguages.fit(home, me));
        assertEquals(0, CareerLanguages.firstSeasonHandicap(home, me));
    }

    // ------------------------------------------------------------------------------------------- 3. a tour abroad

    @Test
    void aJourneyAbroadCostsMoreWithoutTheLanguage() {
        Club home = new Club();
        home.setCountry(country("germany"));
        mine.setCountry(country("england"));
        assertTrue(CareerLanguages.tourFactor(game, mine, home) > 1.0);
        speaks(me, "german", 2);
        assertEquals(1.0, CareerLanguages.tourFactor(game, mine, home));
        speaks(me, "german", 0);
        Club same = new Club();
        same.setCountry(country("england"));
        assertEquals(1.0, CareerLanguages.tourFactor(game, mine, same), "at home nothing changes");
    }

    // ------------------------------------------------------------------------------------------- 4. learning

    @Test
    void livingAbroadRaisesTheLevelAndTheWhyLineSaysSo() {
        mine.setCountry(country("germany"));
        assertEquals(0, CareerLanguages.speak(me, "german"));
        for (int m = 1; m <= 12; m++) {
            CareerLanguages.monthly(game, LocalDate.of(1888, 6, 1).plusMonths(m));
        }
        assertEquals(1, CareerLanguages.speak(me, "german"));
        assertEquals(4, CareerLanguages.speak(me, "english"), "his own tongue is untouched");
        assertTrue(CraftLearning.whyLines(me, 3).get(0).startsWith("lang_why_living"));
        CareerLanguages.monthly(game, LocalDate.of(1889, 7, 15)); // not the 1st: nothing
        assertEquals(1, CareerLanguages.speak(me, "german"));
    }

    @Test
    void anAiSecretaryAbroadLearnsToo() {
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && CareerLanguages.topPostOf(game, c) != null) {
                ai = c;
                break;
            }
        }
        Person sec = CareerLanguages.topPostOf(game, ai);
        ai.setCountry(country("germany"));
        sec.setLanguages(new ArrayList<>());
        speaks(sec, "english", 4);
        sec.setHomeLanguage("english");
        for (int m = 1; m <= 12; m++) {
            CareerLanguages.monthly(game, LocalDate.of(1888, 6, 1).plusMonths(m));
        }
        assertEquals(1, CareerLanguages.speak(sec, "german"));
    }

    @Test
    void britishOnlyLearningFiresNothingButTheClassesStillWork() {
        for (int m = 1; m <= 24; m++) {
            CareerLanguages.monthly(game, LocalDate.of(1888, 6, 1).plusMonths(m));
        }
        assertNull(me.getCraft() == null ? null : me.getCraft().getClassesLanguage());
        assertEquals(0, CareerLanguages.speak(me, "german"));
        CareerLanguages.setClasses(me, "german");
        BigDecimal before = mine.getClubBalance();
        LocalDate monday = LocalDate.of(1888, 9, 3);
        for (int w = 0; w < 48; w++) {
            CareerLanguages.weekly(game, monday.plusWeeks(w));
        }
        assertEquals(1, CareerLanguages.speak(me, "german"), "48 weeks of classes: a level");
        BigDecimal paid = before.subtract(mine.getClubBalance());
        assertTrue(paid.signum() > 0, "the fee was charged every week");
        assertTrue(CareerLanguages.learning(me));
    }

    @Test
    void classesStopWhenTheLanguageIsMastered() {
        speaks(me, "german", 4);
        CareerLanguages.setClasses(me, "german");
        BigDecimal before = mine.getClubBalance();
        CareerLanguages.weekly(game, LocalDate.of(1888, 9, 3));
        assertEquals(before, mine.getClubBalance());
        assertNull(me.getCraft().getClassesLanguage());
    }

    @Test
    void anOldSaveWithoutTheNewFieldsLoadsWithTheDefaults() throws Exception {
        SecretaryCraft craft = new SecretaryCraft();
        for (String name : new String[] { "classesLanguage", "languageCredit", "languageRate" }) {
            java.lang.reflect.Field f = SecretaryCraft.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(craft, null);
        }
        assertNull(craft.getClassesLanguage());
        assertTrue(craft.getLanguageCredit().isEmpty());
        assertEquals(1.0, craft.getLanguageRate());
        assertNull(new Offer().getGoBetween());
    }

    @Test
    void aBornLinguistLearnsTwiceAsFast() {
        mine.setCountry(country("germany"));
        me.craft().setLanguageRate(2.0);
        for (int m = 1; m <= 6; m++) {
            CareerLanguages.monthly(game, LocalDate.of(1888, 6, 1).plusMonths(m));
        }
        assertEquals(1, CareerLanguages.speak(me, "german"));
    }
}
