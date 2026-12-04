package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** VH-6a: rumours of a man's drinking: truth, source trust, the three answers, the watch, rate limits, AI clubs, saves. */
@Tag("slow")
class DrinkRumoursTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Player holmes;
    private LocalDateTime tuesday;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        holmes = preston.getPlayers().get(3);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setPledgeOn(null);
        }
        tuesday = game.getGameStartDate().plusDays(60).with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private DrinkRumour rumour(Club club, Player p, boolean real) {
        DrinkRumour d = new DrinkRumour();
        d.setId((long) game.getDrinkRumours().size() + 1);
        d.setClubId(club.getId());
        d.setPlayerId(p.getId());
        d.setSource(DrinkRumours.REPORTER);
        d.setTrust(2);
        d.setReal(real ? Boolean.TRUE : null);
        d.setHeardOn(tuesday);
        d.setReplyBy(tuesday.plusDays(7));
        game.getDrinkRumours().add(d);
        return d;
    }

    /** the first rumour a club hears over many seeds on one Tuesday (the chance is a fifth) */
    private DrinkRumour hearOne(Club club, MessageManager mm) {
        for (long seed = 1; seed < 400; seed++) {
            DrinkRumour d = DrinkRumours.hear(game, club, tuesday, RandomSource.seeded(seed), mm);
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    @Test
    void trustFollowsTheSourcesSkillAndTheWordsFollowTheStars() {
        double poor = DrinkRumours.reliability(DrinkRumours.TRAINER, 3);
        double good = DrinkRumours.reliability(DrinkRumours.TRAINER, 15);
        double best = DrinkRumours.reliability(DrinkRumours.COMMITTEE, 23);
        assertEquals(0.40, poor, 1e-9);
        assertEquals(0.76, good, 1e-9);
        assertEquals(0.95, best, 1e-9, "capped");
        assertEquals(1, DrinkRumours.trustStars(poor));
        assertEquals(4, DrinkRumours.trustStars(good));
        assertEquals(5, DrinkRumours.trustStars(best));
        assertTrue(DrinkRumours.reliability(DrinkRumours.REPORTER, 0) > DrinkRumours.reliability(DrinkRumours.SUPPORTER, 0));
        assertEquals("rumour_trust_3", DrinkRumours.trustKey(3));
        assertTrue(DrinkRumours.trustRating(4).seen());
    }

    @Test
    void aRumourIsTrueWhenTheMansRealHabitIsHeavy() {
        holmes.setDrinkHabit(10.0);
        assertFalse(DrinkRumours.isReal(holmes));
        holmes.setDrinkHabit(70.0);
        assertTrue(DrinkRumours.isReal(holmes));
        for (Player p : preston.getPlayers()) {
            p.setDrinkHabit(p == holmes ? 90.0 : 5.0);
        }
        int about = 0;
        int n = 0;
        for (int week = 0; week < 40; week++) {
            game.getDrinkRumours().clear();
            tuesday = tuesday.plusDays(7);
            DrinkRumour d = hearOne(preston, null);
            assertNotNull(d);
            n++;
            assertEquals(d.getPlayerId().equals(holmes.getId()), d.isReal(), "true exactly when the man is the drinker");
            about += d.getPlayerId().equals(holmes.getId()) ? 1 : 0;
        }
        assertTrue(about >= n / 5, "a source names the real drinker far above chance (one man in a squad): " + about + " of " + n);
    }

    @Test
    void aRumourComesAsALetterWithTrustStarsAndAReplyMark() {
        DrinkRumour d = hearOne(preston, messages());
        assertNotNull(d);
        assertTrue(d.getTrust() >= 1 && d.getTrust() <= 5);
        assertNotNull(d.getLetterId());
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (d.getLetterId().equals(m.getId())) {
                letter = m;
            }
        }
        assertNotNull(letter);
        assertEquals(DrinkRumours.MSG_RUMOUR, letter.getMessageType());
        assertSame(d, DrinkRumours.ofLetter(game, letter));
        assertTrue(ReplyMarks.awaiting(game, letter, tuesday.toLocalDate()));
        assertFalse(letter.getPlainTextMessage().contains("rumour_"), letter.getPlainTextMessage());
        DrinkRumours.answer(game, d, DrinkRumours.Answer.IGNORE, tuesday, messages());
        assertFalse(ReplyMarks.awaiting(game, letter, tuesday.toLocalDate()), "answered");
    }

    private static void assertSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertSame(a, b);
    }

    @Test
    void aWordEasesATrueHabitAndWrongsAnInnocentMan() {
        holmes.setDrinkHabit(70.0);
        DrinkRumour real = rumour(preston, holmes, true);
        DrinkRumours.answer(game, real, DrinkRumours.Answer.WORD, tuesday, null);
        assertEquals(66.0, holmes.getDrinkHabit(), 1e-9);
        assertEquals(Spirits.defaults().get(Spirits.LEVEL) - 1.0, Spirits.of(holmes), 1e-9);
        assertNull(DrinkRumours.answer(game, real, DrinkRumours.Answer.IGNORE, tuesday, null), "answered once");
        assertEquals("WORD", real.getAnswer());

        Player other = preston.getPlayers().get(4);
        other.setDrinkHabit(5.0);
        DrinkRumour false1 = rumour(preston, other, false);
        DrinkRumours.answer(game, false1, DrinkRumours.Answer.WORD, tuesday, null);
        assertEquals(5.0, other.getDrinkHabit(), 1e-9, "no habit to ease");
        assertEquals(Spirits.defaults().get(Spirits.LEVEL) - 8.0, Spirits.of(other), 1e-9, "a false accusation costs his goodwill");
    }

    @Test
    void ignoringATrueRumourLetsTheHabitGrowAFalseOneCostsNothing() {
        holmes.setDrinkHabit(70.0);
        DrinkRumours.answer(game, rumour(preston, holmes, true), DrinkRumours.Answer.IGNORE, tuesday, null);
        assertEquals(76.0, holmes.getDrinkHabit(), 1e-9);
        Player other = preston.getPlayers().get(4);
        other.setDrinkHabit(5.0);
        DrinkRumours.answer(game, rumour(preston, other, false), DrinkRumours.Answer.IGNORE, tuesday, null);
        assertEquals(5.0, other.getDrinkHabit(), 1e-9);
        assertEquals(Spirits.defaults().get(Spirits.LEVEL), Spirits.of(other), 1e-9);
    }

    @Test
    void aWatchReportsTheTruthAFortnightLater() {
        holmes.setDrinkHabit(70.0);
        Player other = preston.getPlayers().get(4);
        other.setDrinkHabit(5.0);
        DrinkRumour real = rumour(preston, holmes, true);
        DrinkRumour fake = rumour(preston, other, false);
        DrinkRumours.answer(game, real, DrinkRumours.Answer.WATCH, tuesday, messages());
        DrinkRumours.answer(game, fake, DrinkRumours.Answer.WATCH, tuesday, messages());
        assertEquals(tuesday.plusDays(14), real.getWatchUntil());
        assertEquals(70.0, holmes.getDrinkHabit(), 1e-9, "a watch alone changes nothing for a true rumour");
        assertEquals(Spirits.defaults().get(Spirits.LEVEL) - 1.5, Spirits.of(other), 1e-9, "he feels watched");
        long before = game.getAllMessages().stream().filter(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())).count();
        DrinkRumours.daily(game, tuesday.plusDays(13), RandomSource.seeded(1), messages());
        assertEquals(before, game.getAllMessages().stream()
                .filter(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())).count(), "not yet");
        DrinkRumours.daily(game, tuesday.plusDays(14), RandomSource.seeded(1), messages());
        assertNull(real.getWatchUntil());
        assertNull(fake.getWatchUntil());
        long reports = game.getAllMessages().stream().filter(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())
                && m.getTitle() != null && m.getTitle().contains(com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(holmes))
                && m.getPlainTextMessage().contains(com.rndmodgames.localization.LanguageModLoader
                        .format("rumour_report_true", com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(holmes))))
                .count();
        assertEquals(1, reports, "the trainer reports the truth about the real drinker");
        long falseReports = game.getAllMessages().stream().filter(m -> DrinkRumours.MSG_REPORT.equals(m.getMessageType())
                && m.getPlainTextMessage().contains(com.rndmodgames.localization.LanguageModLoader
                        .format("rumour_report_false", com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(other))))
                .count();
        assertEquals(1, falseReports, "and clears the innocent one");
    }

    @Test
    void anUnansweredRumourLapsesAsLetBe() {
        holmes.setDrinkHabit(70.0);
        DrinkRumour d = rumour(preston, holmes, true);
        DrinkRumours.daily(game, tuesday.plusDays(8), RandomSource.seeded(1), messages());
        assertEquals("IGNORE", d.getAnswer());
        assertEquals(76.0, holmes.getDrinkHabit(), 1e-9);
    }

    @Test
    void aClubHearsAtMostOneRumourAFortnightAndOnePerManSixWeeks() {
        DrinkRumour first = hearOne(preston, null);
        assertNotNull(first);
        for (long seed = 1; seed < 200; seed++) {
            assertNull(DrinkRumours.hear(game, preston, tuesday.plusDays(7), RandomSource.seeded(seed), null),
                    "a week on: too soon for the club");
        }
        LocalDateTime later = tuesday.plusDays(21);
        for (long seed = 1; seed < 400; seed++) {
            DrinkRumour d = DrinkRumours.hear(game, preston, later, RandomSource.seeded(seed), null);
            if (d != null) {
                assertTrue(!d.getPlayerId().equals(first.getPlayerId()), "not the same man again within six weeks");
                break;
            }
        }
    }

    @Test
    void anAiClubAnswersByItsRuleBook() {
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers().size() > 11 && c.getCommittee() != null) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        other.getCommittee().setRuleScale(RuleBook.STRICT);
        assertEquals(DrinkRumours.Answer.WORD, DrinkRumours.advise(other));
        other.getCommittee().setRuleScale(RuleBook.SOFT);
        assertEquals(DrinkRumours.Answer.IGNORE, DrinkRumours.advise(other));
        other.getCommittee().setRuleScale(RuleBook.FAIR);
        assertEquals(DrinkRumours.Answer.WATCH, DrinkRumours.advise(other));
        DrinkRumour d = hearOne(other, messages());
        assertNotNull(d);
        assertNull(d.getLetterId(), "an AI club has no letter");
        assertEquals("WATCH", d.getAnswer(), "answered at once");
        assertNotNull(d.getWatchUntil());
        // the weekly day loop reaches every club
        game.getDrinkRumours().clear();
        DrinkRumours.daily(game, tuesday, RandomSource.seeded(5), messages());
    }

    @Test
    void rumoursSurviveASaveAndLoad() {
        holmes.setDrinkHabit(70.0);
        DrinkRumour d = rumour(preston, holmes, true);
        d.setSource(DrinkRumours.TRAINER);
        d.setSourceName("Mr Hargreaves");
        d.setSeenDay(4);
        d.setLetterId(77L);
        String text = SaveCodec.encode(game, "VH-6a", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(1, loaded.getGame().getDrinkRumours().size());
        DrinkRumour back = loaded.getGame().getDrinkRumours().get(0);
        assertEquals(holmes.getId(), back.getPlayerId());
        assertTrue(back.isReal());
        assertEquals("Mr Hargreaves", back.getSourceName());
        assertEquals(2, back.getTrust());
        assertTrue(back.isOpen());
        assertEquals(tuesday.plusDays(7), back.getReplyBy());
    }
}
