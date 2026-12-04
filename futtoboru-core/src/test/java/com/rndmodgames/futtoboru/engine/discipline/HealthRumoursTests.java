package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.ViceMode;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-6b: rumours of a hidden knock or cold: the hidden share, truth by state, the three answers (and the worsening),
 * the rate limit shared with the drink rumours, AI clubs, the "softened" setting leaving them alone, saves.
 */
@Tag("slow")
class HealthRumoursTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Player smith;
    private LocalDateTime tuesday;

    @BeforeEach
    void newGame() {
        GameOptions.reset();
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        smith = preston.getPlayers().get(3);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setInjury(null);
            p.setConstitution(60.0);
            p.setHiddenComplaint(null, null);
        }
        tuesday = game.getGameStartDate().plusDays(60).with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
    }

    @AfterEach
    void restore() {
        GameOptions.reset();
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private DrinkRumour health(Club club, Player p, boolean real, String symptom) {
        DrinkRumour d = new DrinkRumour();
        d.setId((long) game.getDrinkRumours().size() + 1);
        d.setClubId(club.getId());
        d.setPlayerId(p.getId());
        d.setKind("health");
        d.setSymptom(symptom);
        d.setSource(DrinkRumours.REPORTER);
        d.setTrust(2);
        d.setReal(real ? Boolean.TRUE : null);
        d.setHeardOn(tuesday);
        d.setReplyBy(tuesday.plusDays(7));
        game.getDrinkRumours().add(d);
        return d;
    }

    /** the first mixed-kind rumour a club hears over many seeds; wanted = health or drink */
    private DrinkRumour hear(Club club, MessageManager mm, boolean wantHealth) {
        for (long seed = 1; seed < 3000; seed++) {
            game.getDrinkRumours().clear();
            DrinkRumour d = DrinkRumours.hear(game, club, tuesday, RandomSource.seeded(seed), mm, true);
            if (d != null && d.isHealth() == wantHealth) {
                return d;
            }
        }
        return null;
    }

    private static Player withInjuryCleared(Player p) {
        p.setInjury(null);
        return p;
    }

    // ------------------------------------------------------------------------------------------------ the state

    @Test
    void aSmallShareOfWhatAManPicksUpGoesUnreported() {
        assertEquals(0.15, HealthRumours.hiddenShare(), 1e-9, "placeholder share in the tuning data");
        int manWeeks = 0;
        int hidden = 0;
        LocalDateTime monday = game.getGameStartDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        for (int w = 0; w < 120; w++) {
            for (Club c : ContractManager.uniqueClubs(game)) {
                for (Player p : c.getPlayers()) {
                    p.setHiddenComplaint(null, null);
                    p.setInjury(null);
                    p.setConstitution(50.0);
                }
            }
            HealthRumours.weekly(game, monday.plusWeeks(w), RandomSource.seeded(7));
            for (Club c : ContractManager.uniqueClubs(game)) {
                for (Player p : c.getPlayers()) {
                    manWeeks++;
                    hidden += p.getHiddenComplaint() != null ? 1 : 0;
                }
            }
        }
        double rate = hidden / (double) manWeeks;
        // onset 0.12 x share 0.15 = 0.018, a little more in wet weeks
        assertTrue(rate > 0.012 && rate < 0.04, "hidden complaints per man-week: " + rate);
    }

    @Test
    void aHiddenComplaintFadesOrEndsWhenHeIsHurt() {
        LocalDateTime monday = tuesday.minusDays(1);
        smith.setHiddenComplaint(HealthRumours.KNOCK, monday.minusDays(30));
        HealthRumours.weekly(game, monday, RandomSource.seeded(1));
        assertNull(smith.getHiddenComplaint(), "after 21 days it passed");
        smith.setHiddenComplaint(HealthRumours.ILLNESS, monday.minusDays(3));
        HealthRumours.weekly(game, monday, RandomSource.seeded(1));
        assertEquals(HealthRumours.ILLNESS, smith.getHiddenComplaint(), "a fresh one stays");
    }

    @Test
    void aWetSpellIsTheClubsGroundHeavyOnMostOfTheLastWeekByTheRealWeather() {
        RandomSource root = RandomSource.seeded(3);
        int wet = 0;
        int dry = 0;
        for (LocalDate d = LocalDate.of(1888, 10, 1); d.isBefore(LocalDate.of(1889, 3, 31)); d = d.plusDays(1)) {
            int heavy = 0;
            for (int i = 1; i <= 7; i++) {
                heavy += com.rndmodgames.futtoboru.engine.training.Fatigue.groundOn(root, preston, d.minusDays(i))
                        == com.rndmodgames.futtoboru.engine.training.Fatigue.Ground.HEAVY ? 1 : 0;
            }
            boolean spell = HealthRumours.wetSpell(root, preston, d);
            assertEquals(heavy >= 4, spell, "wet when the ground was heavy on 4 of the past 7 days: " + d);
            wet += spell ? 1 : 0;
            dry += spell ? 0 : 1;
        }
        assertTrue(wet > 0 && dry > 0, "a winter has both: " + wet + " wet, " + dry + " dry days");
        assertFalse(HealthRumours.wetSpell(null, preston, LocalDate.of(1888, 11, 1)));
    }

    @Test
    void aRumourIsTrueForAHiddenComplaintOrADelicateManInAWetSpell() {
        boolean wet = true;
        boolean dry = false;
        Player hardy = preston.getPlayers().get(4);
        hardy.setConstitution(70.0);
        smith.setConstitution(10.0);
        assertFalse(HealthRumours.isReal(hardy, wet), "a hardy man with nothing hidden");
        assertTrue(HealthRumours.isReal(smith, wet), "delicate in a wet spell");
        assertFalse(HealthRumours.isReal(smith, dry), "delicate but dry");
        hardy.setHiddenComplaint(HealthRumours.KNOCK, tuesday);
        assertTrue(HealthRumours.isReal(hardy, dry), "a hidden knock");
        assertEquals("knee", HealthRumours.symptomOf(hardy));
        hardy.setHiddenComplaint(HealthRumours.ILLNESS, tuesday);
        assertEquals("cough", HealthRumours.symptomOf(hardy));
    }

    @Test
    void aFaithfulSourceNamesTheAilingManAndRumoursAreTrueExactlyThen() {
        smith.setHiddenComplaint(HealthRumours.ILLNESS, tuesday.minusDays(2));
        int about = 0;
        int n = 0;
        for (int week = 0; week < 25; week++) {
            tuesday = tuesday.plusDays(70);
            DrinkRumour d = hear(preston, null, true);
            assertNotNull(d);
            smith.setHiddenComplaint(HealthRumours.ILLNESS, tuesday.minusDays(2));
            n++;
            assertEquals(d.getPlayerId().equals(smith.getId()) || HealthRumours.isReal(
                    DrinkRumours.playerOf(game, d), false), d.isReal()); // constitution 60: never delicate
            about += d.getPlayerId().equals(smith.getId()) ? 1 : 0;
        }
        assertTrue(about >= n / 4, "named far above chance: " + about + " of " + n);
    }

    // ------------------------------------------------------------------------------------------------ the answers

    @Test
    void aWordToATrueRumourHasHimOwnUpAndOutAFewDaysNoWorse() {
        smith.setHiddenComplaint(HealthRumours.ILLNESS, tuesday);
        DrinkRumour d = health(preston, smith, true, "cough");
        DrinkRumours.answer(game, d, DrinkRumours.Answer.WORD, tuesday, messages());
        assertEquals("WORD", d.getAnswer());
        assertNull(smith.getHiddenComplaint(), "owned up");
        assertNotNull(smith.getInjury());
        assertEquals(InjuryKind.INFLUENZA, smith.getInjury().getKindEnum());
        assertEquals(3, smith.getInjury().getDaysOut().intValue(), "a few days at a middling constitution");
        assertEquals(Spirits.defaults().get(Spirits.LEVEL), Spirits.of(smith), 1e-9, "goodwill untouched");
        String text = lastReport();
        assertTrue(text.contains("3 days"), text);
    }

    @Test
    void aKneeIsAKnockAndAWordToAFalseRumourCostsGoodwill() {
        Player jones = preston.getPlayers().get(5);
        jones.setHiddenComplaint(HealthRumours.KNOCK, tuesday);
        DrinkRumours.answer(game, health(preston, jones, true, "knee"), DrinkRumours.Answer.WORD, tuesday, null);
        assertEquals(InjuryKind.KNOCK, jones.getInjury().getKindEnum());

        DrinkRumours.answer(game, health(preston, smith, false, "cough"), DrinkRumours.Answer.WORD, tuesday, null);
        assertNull(smith.getInjury(), "a sound man is not laid up");
        assertEquals(Spirits.defaults().get(Spirits.LEVEL) - 6.0, Spirits.of(smith), 1e-9);
    }

    @Test
    void aWatchReportsTheTruthAFortnightLaterAndTreatsATrueOne() {
        Player other = preston.getPlayers().get(4);
        smith.setHiddenComplaint(HealthRumours.ILLNESS, tuesday);
        DrinkRumour real = health(preston, smith, true, "cough");
        DrinkRumour fake = health(preston, other, false, "knee");
        DrinkRumours.answer(game, real, DrinkRumours.Answer.WATCH, tuesday, messages());
        DrinkRumours.answer(game, fake, DrinkRumours.Answer.WATCH, tuesday, messages());
        assertEquals(tuesday.plusDays(14), real.getWatchUntil());
        assertNull(smith.getInjury(), "a watch alone changes nothing");
        assertEquals(Spirits.defaults().get(Spirits.LEVEL) - 1.0, Spirits.of(other), 1e-9, "he feels watched");
        DrinkRumours.daily(game, tuesday.plusDays(13), RandomSource.seeded(1), messages());
        assertNotNull(real.getWatchUntil(), "not yet");
        DrinkRumours.daily(game, tuesday.plusDays(14), RandomSource.seeded(1), messages());
        assertNull(real.getWatchUntil());
        assertNull(fake.getWatchUntil());
        assertNotNull(smith.getInjury(), "the truth came out and he is treated");
        assertNull(smith.getHiddenComplaint());
        assertNull(other.getInjury());
        String smithName = TeamSheets.nameOf(smith);
        String otherName = TeamSheets.nameOf(other);
        assertTrue(game.getAllMessages().stream().anyMatch(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())
                && m.getPlainTextMessage().contains(LanguageModLoader.format("health_report_true", smithName,
                        smith.getInjury().getDaysOut()))));
        assertTrue(game.getAllMessages().stream().anyMatch(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())
                && m.getPlainTextMessage().contains(LanguageModLoader.format("health_report_false", otherName, 0))));
    }

    @Test
    void aTrueRumourLetBeMayWorsenIntoALongerInjuryAFalseOneNeverDoes() {
        smith.setHiddenComplaint(HealthRumours.KNOCK, tuesday);
        DrinkRumour worse = null;
        DrinkRumour fine = null;
        for (int i = 0; i < 60 && (worse == null || fine == null); i++) {
            DrinkRumour d = health(preston, smith, true, "knee");
            if (HealthRumours.worsens(d, smith)) {
                worse = worse == null ? d : worse;
            } else {
                fine = fine == null ? d : fine;
            }
        }
        assertNotNull(worse);
        assertNotNull(fine);
        DrinkRumours.answer(game, fine, DrinkRumours.Answer.IGNORE, tuesday, null);
        assertNull(smith.getInjury(), "this one passed by itself");
        assertEquals(HealthRumours.KNOCK, smith.getHiddenComplaint(), "still hidden");
        DrinkRumours.answer(game, worse, DrinkRumours.Answer.IGNORE, tuesday, messages());
        assertNotNull(smith.getInjury());
        assertEquals(InjuryKind.KNOCK, smith.getInjury().getKindEnum());
        assertEquals(13, smith.getInjury().getDaysOut().intValue(), "14 days x his constitution (0.94): longer than a word's three");
        assertNull(smith.getHiddenComplaint());

        Player other = preston.getPlayers().get(4);
        for (int i = 0; i < 20; i++) {
            DrinkRumours.answer(game, health(preston, other, false, "cough"), DrinkRumours.Answer.IGNORE, tuesday, null);
        }
        assertNull(other.getInjury());
        assertEquals(Spirits.defaults().get(Spirits.LEVEL), Spirits.of(other), 1e-9);
    }

    @Test
    void anUnansweredHealthRumourLapsesAsLetBe() {
        DrinkRumour d = health(preston, smith, false, "cough");
        DrinkRumours.daily(game, tuesday.plusDays(8), RandomSource.seeded(1), messages());
        assertEquals("IGNORE", d.getAnswer());
    }

    // ------------------------------------------------------------------------------------------------ hearing

    @Test
    void healthAndDrinkRumoursShareTheFortnightAndTheSixWeeks() {
        DrinkRumour first = hear(preston, null, true);
        assertNotNull(first);
        for (long seed = 1; seed < 300; seed++) {
            assertNull(DrinkRumours.hear(game, preston, tuesday.plusDays(7), RandomSource.seeded(seed), null, true),
                    "a week on: too soon for the club, whatever the kind");
        }
        DrinkRumour drinkNext = null;
        for (long seed = 1; seed < 3000 && drinkNext == null; seed++) {
            DrinkRumour d = DrinkRumours.hear(game, preston, tuesday.plusDays(21), RandomSource.seeded(seed), null, false);
            if (d != null) {
                drinkNext = d;
            }
        }
        assertNotNull(drinkNext, "a fortnight later a drink rumour may come");
        assertTrue(!drinkNext.getPlayerId().equals(first.getPlayerId()), "not the same man again within six weeks");
    }

    @Test
    void theLetterNamesTheComplaintAndShowsTrustAndAReplyMark() {
        DrinkRumour d = hear(preston, messages(), true);
        assertNotNull(d);
        assertNotNull(d.getLetterId());
        Message letter = game.getAllMessages().stream().filter(m -> d.getLetterId().equals(m.getId())).findFirst()
                .orElse(null);
        assertNotNull(letter);
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("cough") || text.contains("knee"), text);
        assertFalse(text.contains("health_") || text.contains("rumour_"), text);
        assertTrue(ReplyMarks.awaiting(game, letter, tuesday.toLocalDate()));
        assertSame(d, DrinkRumours.ofLetter(game, letter));
    }

    private static void assertSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertSame(a, b);
    }

    @Test
    void theSoftenedSettingDoesNotHideHealthRumours() {
        GameOptions.setViceMode(ViceMode.SOFTENED);
        DrinkRumour d = hear(preston, messages(), true);
        assertNotNull(d, "softened still hears health rumours");
        assertNotNull(d.getLetterId(), "and the letter is delivered: health is not a vice");
        assertNull(d.getAnswer(), "the secretary answers it");
        game.getDrinkRumours().clear();
        DrinkRumour drink = hear(preston, messages(), false);
        assertNotNull(drink);
        assertNull(drink.getLetterId(), "while the drink letter stays paused");
    }

    @Test
    void anAiClubAnswersByItsRuleBookAndTheManIsTreated() {
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers().size() > 11 && c.getCommittee() != null) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        other.getCommittee().setRuleScale(RuleBook.STRICT);
        for (Player p : other.getPlayers()) {
            p.setInjury(null);
            p.setConstitution(60.0);
            p.setHiddenComplaint(HealthRumours.ILLNESS, tuesday.minusDays(1)); // a rumour is true of every man
        }
        DrinkRumour d = hear(other, messages(), true);
        assertNotNull(d);
        assertNull(d.getLetterId(), "an AI club has no letter");
        assertEquals("WORD", d.getAnswer(), "a strict book has a word at once");
        assertTrue(d.isReal());
        Player man = DrinkRumours.playerOf(game, d);
        assertNotNull(man.getInjury(), "he owned up and is treated");
        assertNull(man.getHiddenComplaint());

        other.getCommittee().setRuleScale(RuleBook.FAIR);
        game.getDrinkRumours().clear();
        DrinkRumour w = hear(other, messages(), true);
        assertEquals("WATCH", w.getAnswer());
        assertNotNull(w.getWatchUntil());
        DrinkRumours.daily(game, w.getWatchUntil(), RandomSource.seeded(1), messages());
        assertNull(w.getWatchUntil(), "the AI's watch reports too");
    }

    @Test
    void healthRumoursAndHiddenComplaintsSurviveASaveAndLoad() {
        smith.setHiddenComplaint(HealthRumours.KNOCK, tuesday.minusDays(2));
        DrinkRumour d = health(preston, smith, true, "knee");
        d.setSource(DrinkRumours.TRAINER);
        d.setSourceName("Mr Hargreaves");
        String text = SaveCodec.encode(game, "VH-6b", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        DrinkRumour back = loaded.getGame().getDrinkRumours().get(0);
        assertTrue(back.isHealth());
        assertEquals("knee", back.getSymptom());
        assertTrue(back.isReal());
        Player man = DrinkRumours.playerOf(loaded.getGame(), back);
        assertEquals(HealthRumours.KNOCK, man.getHiddenComplaint());
        assertEquals(tuesday.minusDays(2), man.getHiddenSince());
    }

    private String lastReport() {
        Message last = null;
        for (Message m : game.getAllMessages()) {
            if (DrinkRumours.MSG_REPORT.equals(m.getMessageType())) {
                last = m;
            }
        }
        assertNotNull(last);
        return last.getPlainTextMessage();
    }
}
