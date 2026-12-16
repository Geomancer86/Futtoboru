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
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** DIS-03: the rule book: fines by scale, the third offence to the committee, the rule motion, spirits, AI clubs. */
@Tag("slow") // D111: 49 s, over the 2 s of a per-merge test
class RuleBookTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private LocalDateTime wednesday;
    private Map<String, Double> sure;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setTemperament(50.0); // VH-3a: the pins are for a man of ordinary temper
            p.setInjury(null);
            p.setSuspendedUntil(null);
        }
        wednesday = game.getGameStartDate().plusDays(90).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        sure = DisciplineCases.defaults();
        sure.put("man-week-rate", 1000.0);
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private static void members(Club club, double generosity) {
        for (CommitteeMember m : club.getCommittee().getMembers()) {
            m.setGenerosity(generosity);
        }
    }

    private static BigDecimal pounds(String s) {
        return new BigDecimal(s);
    }

    @Test
    void theFineFollowsThePostedScale() {
        preston.getCommittee().setRuleScale(RuleBook.SOFT);
        assertEquals(0, pounds("0.10").compareTo(RuleBook.fineFor(preston, DisciplineCases.LATE_TRAIN)));
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        assertEquals(0, pounds("0.50").compareTo(RuleBook.fineFor(preston, DisciplineCases.DRINK)));
        assertEquals(0, pounds("0.50").compareTo(RuleBook.fineFor(preston, DisciplineCases.INSOLENCE)));
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        assertEquals(0, pounds("1.00").compareTo(RuleBook.fineFor(preston, DisciplineCases.DRINK)));
        // the temperance rule of TRN-03a makes a drink offence dearer
        assertTrue(TrainingMethods.set(preston, "temperance", 1888));
        assertEquals(0, pounds("1.25").compareTo(RuleBook.fineFor(preston, DisciplineCases.DRINK)));
        assertEquals(0, pounds("0.50").compareTo(RuleBook.fineFor(preston, DisciplineCases.ABSENCE)));
    }

    @Test
    void anOffenceIsFinedByTheScaleAndTheLetterSaysWhy() {
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        DisciplineCase c = DisciplineCases.offence(game, preston, wednesday, sure, application.random(), messages());
        assertNotNull(c);
        assertEquals(0, RuleBook.fineFor(preston, c.getKind()).compareTo(c.getFine()));
        assertEquals(1, c.getNth());
        Message letter = game.getAllMessages().stream().filter(m -> c.getLetterId() != null
                && c.getLetterId().equals(m.getId())).findFirst().orElseThrow();
        assertTrue(letter.getPlainTextMessage().contains("strict"), letter.getPlainTextMessage());
        BigDecimal before = preston.getClubBalance();
        DisciplineCases.answer(game, c, DisciplineCases.Answer.FINE, wednesday, messages());
        assertEquals(0, before.add(c.getFine()).compareTo(preston.getClubBalance()));
    }

    @Test
    void aThirdOffenceInTheSeasonGoesToTheCommittee() {
        members(preston, 0.1); // a hard committee
        DisciplineCase one = DisciplineCases.offence(game, preston, wednesday, sure, application.random(), messages());
        DisciplineCases.answer(game, one, DisciplineCases.Answer.ACCEPT, wednesday, messages());
        DisciplineCase two = DisciplineCases.offence(game, preston, wednesday.plusDays(7), sure, application.random(),
                messages());
        DisciplineCases.answer(game, two, DisciplineCases.Answer.ACCEPT, wednesday, messages());
        assertEquals(2, two.getNth());
        assertEquals(one.getPlayerId(), two.getPlayerId());
        DisciplineCase three = DisciplineCases.offence(game, preston, wednesday.plusDays(14), sure,
                application.random(), messages());
        assertNotNull(three);
        assertEquals(3, three.getNth());
        assertEquals("COMMITTEE", three.getAnswer(), "no scale fine, the committee heard it");
        assertNotNull(three.getDecision());
        assertTrue(RuleBook.LIST.equals(three.getDecision()) || RuleBook.RELEASE.equals(three.getDecision()),
                "a hard committee does not let it pass: " + three.getDecision());
        Message letter = game.getAllMessages().stream().filter(m -> three.getLetterId() != null
                && three.getLetterId().equals(m.getId())).findFirst().orElseThrow();
        String name = preston.getCommittee().getMembers().get(0).getFullName();
        assertTrue(letter.getPlainTextMessage().contains(name), "votes by name: " + letter.getPlainTextMessage());
    }

    @Test
    void aSoftCommitteeOnlySuspendsHim() {
        members(preston, 0.95);
        DisciplineCase last = null;
        for (int i = 0; i < 3; i++) {
            last = DisciplineCases.offence(game, preston, wednesday.plusDays(7 * i), sure, application.random(), messages());
            if (last.isOpen()) {
                DisciplineCases.answer(game, last, DisciplineCases.Answer.ACCEPT, wednesday, messages());
            }
        }
        assertEquals(RuleBook.SUSPEND, last.getDecision());
        Player man = DisciplineCases.playerOf(game, last);
        assertNotNull(man.getSuspendedUntil());
    }

    @Test
    void aRuleMotionIsVotedByNameAndPostsTheScale() {
        members(preston, 0.0);
        preston.getCommittee().setConfidence(100);
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        CommitteeMotion m = Motions.put(game, preston, CommitteeMotion.RULES_STRICTER, wednesday, application.random());
        assertNotNull(m);
        assertTrue(m.isPassed(), "close-fisted men want the firmer hand");
        assertEquals(RuleBook.STRICT, preston.getCommittee().getRuleScale());
        assertEquals(preston.getCommittee().getMembers().size(), m.getVotes().size());
        assertEquals(preston.getCommittee().getMembers().get(0).getFullName(), m.getVotes().get(0).getName());
        assertEquals(wednesday, preston.getCommittee().getRuleChangedOn());
        // one motion a month, and there is no stricter than strict
        assertEquals("motion_this_month", Motions.whyNot(game, preston, CommitteeMotion.RULES_SOFTER, wednesday));
        assertEquals("motion_rules_end", Motions.whyNot(game, preston, CommitteeMotion.RULES_STRICTER,
                wednesday.plusDays(40)));
    }

    @Test
    void aSoftMotionFallsWithAHardCommittee() {
        members(preston, 0.0);
        preston.getCommittee().setConfidence(50);
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        CommitteeMotion m = Motions.put(game, preston, CommitteeMotion.RULES_SOFTER, wednesday, application.random());
        assertNotNull(m);
        assertFalse(m.isPassed());
        assertEquals(RuleBook.STRICT, preston.getCommittee().getRuleScale());
    }

    @Test
    void theMenTakeTheRuleToHeart() {
        LocalDateTime monday = wednesday.with(DayOfWeek.MONDAY);
        Player p = preston.getPlayers().get(5);
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        assertTrue(RuleBook.weeklySpirits(preston, monday) < 0);
        double before = Spirits.of(p);
        RuleBook.weekly(preston, monday);
        assertEquals(before + RuleBook.STRICT_SPIRITS, Spirits.of(p), 0.0001);
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        assertTrue(RuleBook.weeklySpirits(preston, monday) > 0, "a fair voted rule calms");
        preston.getCommittee().setRuleChangedOn(monday.minusDays(7));
        assertTrue(RuleBook.weeklySpirits(preston, monday) < RuleBook.FAIR_SPIRITS, "just changed: unsettled");
        assertEquals("rules_why_changed", RuleBook.whyKey(preston, monday));
        preston.getCommittee().setRuleScale(RuleBook.SOFT);
        preston.getCommittee().setRuleChangedOn(null);
        assertEquals(0, RuleBook.weeklySpirits(preston, monday), 0.0001);
        assertTrue(RuleBook.rate(preston) > 1 && RuleBook.drinkWeight(preston) > 1, "a soft book lets drink spread");
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        assertTrue(RuleBook.rate(preston) < 1 && RuleBook.drinkWeight(preston) < 1);
    }

    @Test
    void anAiClubKeepsABookByItsCommitteesCharacterAndAppliesIt() {
        Club other = game.getAllClubs().stream().filter(x -> !x.getId().equals(preston.getId())
                && x.getCommittee() != null && !x.getCommittee().getMembers().isEmpty()).findFirst().orElseThrow();
        other.getCommittee().setRuleScale(null);
        members(other, 0.1);
        assertEquals(RuleBook.STRICT, RuleBook.scaleOf(other));
        assertFalse(RuleBook.isVoted(other));
        members(other, 0.9);
        assertEquals(RuleBook.SOFT, RuleBook.scaleOf(other));
        members(other, 0.5);
        assertEquals(RuleBook.FAIR, RuleBook.scaleOf(other));
        members(other, 0.1);
        for (Player p : other.getPlayers()) {
            p.setSpirits(null);
            p.setTemperament(50.0); // VH-3a: the pins are for a man of ordinary temper
            p.setInjury(null);
        }
        DisciplineCase c = DisciplineCases.offence(game, other, wednesday, sure, application.random(), messages());
        assertNotNull(c);
        assertFalse(c.isOpen(), "answered at once, like the player's club");
        assertEquals(0, RuleBook.fineFor(other, c.getKind()).compareTo(c.getFine()));
        assertEquals(DisciplineCases.Answer.FINE, DisciplineCases.byRule(other, c), "a strict book fines");
        assertNotNull(c.getAnswer(), "answered by advise, which may be lenient in one case in five");
        assertNull(c.getLetterId());
    }

    @Test
    void theRuleBookSurvivesASave() {
        ClubCommittee com = preston.getCommittee();
        com.setRuleScale(RuleBook.STRICT);
        com.setRuleChangedOn(wednesday);
        DisciplineCase c = new DisciplineCase();
        c.setId(1L);
        c.setClubId(preston.getId());
        c.setPlayerId(preston.getPlayers().get(2).getId());
        c.setKind(DisciplineCases.INSOLENCE);
        c.setOffenceDate(wednesday.minusDays(1));
        c.setNth(3);
        c.setDecision(RuleBook.LIST);
        c.setAnswer("COMMITTEE");
        game.getDisciplineCases().add(c);
        String text = SaveCodec.encode(game, "DIS-03", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        ClubCommittee b = back.getCurrentClub().getCommittee();
        assertEquals(RuleBook.STRICT, b.getRuleScale());
        assertEquals(wednesday, b.getRuleChangedOn());
        DisciplineCase bc = back.getDisciplineCases().get(0);
        assertEquals(3, bc.getNth());
        assertEquals(RuleBook.LIST, bc.getDecision());
        assertEquals(DisciplineCases.INSOLENCE, bc.getKind());
        NewGameFixture.bind(application, game);
    }

    // ------------------------------------------------------------------------------------------------ DIS-03b

    private void aiClub() {
        preston.setClubBalance(new BigDecimal("5000"));
        preston.getCommittee().getMotions().clear();
    }

    private void offences(LocalDateTime day, int n) {
        for (int i = 0; i < n; i++) {
            DisciplineCase c = new DisciplineCase();
            c.setClubId(preston.getId());
            c.setPlayerId(preston.getPlayers().get(i).getId());
            c.setKind(DisciplineCases.DRINK);
            c.setOffenceDate(day);
            game.getDisciplineCases().add(c);
        }
    }

    @Test
    void anAiSecretaryTablesStricterWhenOffencesSpreadAndTheCommitteeVotesByName() {
        aiClub();
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        assertNull(RuleBook.aiProposal(game, preston, wednesday));
        offences(wednesday.minusDays(5), 3);
        assertEquals(CommitteeMotion.RULES_STRICTER, RuleBook.aiProposal(game, preston, wednesday));
        // close-fisted men carry it, open-handed ones throw it out: the vote decides
        preston.getCommittee().setConfidence(60);
        members(preston, 0.0);
        CommitteeMotion yes = Motions.put(game, preston, RuleBook.aiProposal(game, preston, wednesday), wednesday,
                application.random());
        assertTrue(yes.isPassed());
        assertFalse(yes.getVotes().isEmpty());
        assertEquals(RuleBook.STRICT, RuleBook.scaleOf(preston));
    }

    @Test
    void aStricterMotionFallsWhenTheMenAreOpenHanded() {
        aiClub();
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        offences(wednesday.minusDays(2), 3);
        preston.getCommittee().setConfidence(40);
        members(preston, 1.0);
        CommitteeMotion m = Motions.put(game, preston, RuleBook.aiProposal(game, preston, wednesday), wednesday,
                application.random());
        assertFalse(m.isPassed());
        assertEquals(RuleBook.FAIR, RuleBook.scaleOf(preston));
    }

    @Test
    void anAiSecretaryTablesSofterWhenSpiritsSinkUnderAStrictBook() {
        aiClub();
        preston.getCommittee().setRuleScale(RuleBook.STRICT);
        assertNull(RuleBook.aiProposal(game, preston, wednesday));
        for (Player p : preston.getPlayers()) {
            p.setSpirits(20.0);
        }
        assertEquals(CommitteeMotion.RULES_SOFTER, RuleBook.aiProposal(game, preston, wednesday));
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        assertNull(RuleBook.aiProposal(game, preston, wednesday), "only a strict book is softened");
    }

    @Test
    void noSecondRuleMotionWithinTheChangeWindow() {
        aiClub();
        preston.getCommittee().setRuleScale(RuleBook.FAIR);
        offences(wednesday.minusDays(1), 4);
        preston.getCommittee().setRuleChangedOn(wednesday.minusDays(10));
        assertNull(RuleBook.aiProposal(game, preston, wednesday));
        assertEquals(CommitteeMotion.RULES_STRICTER, RuleBook.aiProposal(game, preston, wednesday.plusDays(20)));
    }

    @Test
    void aThirdOffenceHearingAlsoMovesAnAiSecretary() {
        aiClub();
        preston.getCommittee().setRuleScale(RuleBook.SOFT);
        offences(wednesday.minusDays(3), 1);
        game.getDisciplineCases().get(game.getDisciplineCases().size() - 1).setDecision(RuleBook.SUSPEND);
        assertEquals(CommitteeMotion.RULES_STRICTER, RuleBook.aiProposal(game, preston, wednesday));
    }
}
