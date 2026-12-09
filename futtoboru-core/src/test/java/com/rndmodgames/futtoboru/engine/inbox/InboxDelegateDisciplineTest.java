package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.FaCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-01a (docs/design/INBOX_DELEGATION.md §5, §6.4, §10 item 6): the discipline and supporters'-petition scorers pick
 * by the delegate's own judgement (word + stars), a standing policy answers the letter the day it comes, a poor delegate
 * does worse than a shrewd one over seeded cases, and the petition itself arrives for unhappy supporters (the AI clubs'
 * answered at once).
 */
@Tag("slow")
class InboxDelegateDisciplineTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        assertNotNull(mine);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    // ------------------------------------------------------------------------------------------- discipline

    @Test
    void theDisciplineScorerForgivesAKeyManAndLeavesOutAPoorRepeatDrinker() {
        List<Player> men = byQuality(mine);
        Observer sharp = committee("sharp", 23);
        Message slip = caseLetter(men.get(0), DisciplineCases.LATE_TRAIN, false);
        InboxDelegate.Choice c = InboxDelegate.choose(g, mine, sharp, slip, root);
        assertNotNull(c);
        assertEquals(InboxDelegate.OPT_PARDON, c.optionId(), "the best man's first late train is forgiven: " + c);
        assertTrue(c.score().seen(), "his pick carries stars");
        assertNotNull(c.why(), "and a one-line reason");

        Message drink = caseLetter(men.get(men.size() - 1), DisciplineCases.DRINK, true);
        InboxDelegate.Choice out = InboxDelegate.choose(g, mine, sharp, drink, root);
        assertEquals(InboxDelegate.OPT_LEAVE_OUT, out.optionId(), "the poorest man drunk again is left out: " + out);
    }

    @Test
    void anFaCommissionPendingMakesTheCaseGraver() {
        Player man = byQuality(mine).get(byQuality(mine).size() / 2);
        DisciplineCase c = DisciplineCases.ofLetter(g, caseLetter(man, DisciplineCases.ABSENCE, false));
        double before = DisciplineScorer.gravity(g, c);
        FaCase fa = new FaCase();
        fa.setPlayerId(man.getId());
        fa.setHeard(false);
        g.getFaCases().add(fa);
        try {
            assertTrue(DisciplineScorer.gravity(g, c) > before, "DIS-02: a complaint before the FA weighs on the case");
        } finally {
            g.getFaCases().remove(fa);
        }
    }

    @Test
    void aPoorDelegateDoesWorseOverSeededDisciplineCases() {
        double sharpRegret = 0;
        double poorRegret = 0;
        int sharpWrong = 0;
        int poorWrong = 0;
        List<Observer> sharps = List.of(committee("s1", 23), committee("s2", 23), committee("s3", 23));
        List<Observer> poors = List.of(committee("p1", 3), committee("p2", 3), committee("p3", 3));
        for (Player man : byQuality(mine)) {
            for (String kind : DisciplineCases.KINDS) {
                for (boolean repeat : new boolean[] { false, true }) {
                    Message letter = caseLetter(man, kind, repeat);
                    DisciplineCase c = DisciplineCases.ofLetter(g, letter);
                    String truth = DisciplineScorer.truthBest(g, mine, c);
                    for (Observer o : sharps) {
                        String pick = InboxDelegate.choose(g, mine, o, letter, root).optionId();
                        sharpRegret -= DisciplineScorer.truthValue(g, mine, c, pick);
                        sharpWrong += pick.equals(truth) ? 0 : 1;
                    }
                    for (Observer o : poors) {
                        String pick = InboxDelegate.choose(g, mine, o, letter, root).optionId();
                        poorRegret -= DisciplineScorer.truthValue(g, mine, c, pick);
                        poorWrong += pick.equals(truth) ? 0 : 1;
                    }
                }
            }
        }
        assertTrue(poorRegret > sharpRegret, "the poor judge costs the club more: " + poorRegret + " vs " + sharpRegret);
        assertTrue(poorWrong > sharpWrong, "and picks wrong more often: " + poorWrong + " vs " + sharpWrong);
    }

    @Test
    void aStandingPolicyAnswersADisciplineLetterWithItsReason() {
        g.getDelegationPolicies().clear();
        Observer committeeMan = firstCommitteeMan(mine);
        Message letter = caseLetter(byQuality(mine).get(0), DisciplineCases.DRINK, false);
        DisciplineCase c = DisciplineCases.ofLetter(g, letter);
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "the letter awaits an answer");
        InboxDelegate.setPolicy(g, mine, letter, committeeMan, g.getGameDate());
        assertEquals(DelegationPolicy.SCOPE_MESSAGE_TYPE, g.getDelegationPolicies().get(0).getScope());

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the committee man answered it");
        assertFalse(c.isOpen(), "the case is answered through DisciplineCases.answer");
        assertTrue(letter.wasDelegated());
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, letter.getHandledByRole());
        assertNotNull(letter.getHandledWhy(), "the stamp carries his reason");
        String why = WhyLine.text(letter.getHandledWhy());
        assertFalse(why.isEmpty(), "the reason reads in words: " + why);
        assertFalse(why.contains("{"), "every argument filled: " + why);
        assertFalse(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "no longer awaiting");
        g.getDelegationPolicies().clear();
    }

    @Test
    void theReasonSurvivesASave() {
        Message letter = caseLetter(byQuality(mine).get(0), DisciplineCases.ABSENCE, false);
        InboxDelegate.handleNow(g, mine, committee("save", 18), letter, root);
        String text = SaveCodec.encode(g, "DEL-01a", g.getGameDate());
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        Message loaded = null;
        for (Message m : result.getGame().getAllMessages()) {
            if (letter.getId().equals(m.getId())) {
                loaded = m;
            }
        }
        assertNotNull(loaded, "the letter is on the loaded save");
        assertEquals(letter.getHandledWhy(), loaded.getHandledWhy());
    }

    // ------------------------------------------------------------------------------------------- petitions

    @Test
    void thePetitionScorerStandsByAStrongSideAndPromisesMenToAWeakOne() {
        List<Club> clubs = clubsByStrength();
        Club strong = clubs.get(0);
        Club weak = clubs.get(clubs.size() - 1);
        Observer sharpStrong = committee("ps", 23);
        InboxDelegate.Choice stand = InboxDelegate.choose(g, strong, sharpStrong, petitionLetter(strong), root);
        assertEquals(SupportersPetitions.advise(g, strong).name(), PetitionScorer.answerOf(stand.optionId()).name(),
                "a shrewd man answers as the truth would");
        assertEquals(InboxDelegate.OPT_STAND, stand.optionId(), "the League's best eleven is stood by: " + stand);
        InboxDelegate.Choice promise = InboxDelegate.choose(g, weak, committee("pw", 23), petitionLetter(weak), root);
        assertEquals(InboxDelegate.OPT_PROMISE, promise.optionId(), "the poorest eleven is promised new men: " + promise);
        assertTrue(promise.score().seen());
        assertFalse(WhyLine.text(promise.why()).contains("{"), WhyLine.text(promise.why()));
        close(strong);
        close(weak);
    }

    @Test
    void aPoorDelegateDoesWorseOverSeededPetitions() {
        double sharpRegret = 0;
        double poorRegret = 0;
        for (Club club : clubsByStrength()) {
            Message letter = petitionLetter(club);
            double standing = SupportersPetitions.trueStanding(g, club);
            double best = SupportersPetitions.gain(SupportersPetitions.best(standing), standing);
            for (int k = 0; k < 4; k++) {
                String s = InboxDelegate.choose(g, club, committee("ss" + k, 23), letter, root).optionId();
                String p = InboxDelegate.choose(g, club, committee("pp" + k, 3), letter, root).optionId();
                sharpRegret += best - SupportersPetitions.gain(PetitionScorer.answerOf(s), standing);
                poorRegret += best - SupportersPetitions.gain(PetitionScorer.answerOf(p), standing);
            }
            close(club);
        }
        assertTrue(poorRegret >= sharpRegret, "the poor judge does no better: " + poorRegret + " vs " + sharpRegret);
        assertTrue(sharpRegret < 1e-9 || poorRegret > sharpRegret, "the shrewd man is right, or the poor one worse");
    }

    @Test
    void unhappySupportersPetitionOnAMondayAndAnAiClubAnswersAtOnce() {
        LocalDateTime monday = g.getGameDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        Club ai = null;
        for (Club c : clubsByStrength()) {
            if (ai == null && !c.getId().equals(mine.getId())) {
                ai = c;
            }
        }
        assertNotNull(ai, "an AI club");
        SupportersMood s = Supporters.of(ai);
        s.setMood(15); // angry
        s.setPetitionOn(null);
        s.setPetitionAnswer(null);
        SupportersMood own = Supporters.of(mine);
        own.setMood(30); // discontented
        own.setPetitionOn(null);
        own.setPetitionAnswer(null);
        SupportersPetitions.daily(g, monday, null);
        assertNotNull(s.getPetitionOn(), "the AI club's supporters petitioned");
        assertNotNull(s.getPetitionAnswer(), "and its secretary answered at once (D31, no letter)");
        assertEquals(SupportersPetitions.advise(g, ai).name(), s.getPetitionAnswer());
        assertTrue(own.isPetitionOpen(), "the player's petition waits for his answer");
        int before = own.getMood();
        // a week after the reply day it lapses, and the silence costs
        SupportersPetitions.daily(g, own.getPetitionReplyBy().plusDays(1), null);
        assertEquals(SupportersPetitions.Answer.LAPSED.name(), own.getPetitionAnswer());
        assertTrue(own.getMood() < before, "the unanswered petition cost the mood");
        // a second Monday soon after: no new petition (the gap)
        SupportersPetitions.daily(g, monday.plusDays(14), null);
        assertEquals(SupportersPetitions.Answer.LAPSED.name(), own.getPetitionAnswer(), "no new petition so soon");
        own.setMood(SupportersMood.EVEN);
        s.setMood(SupportersMood.EVEN);
    }

    @Test
    void aStandingPolicyAnswersAPetition() {
        g.getDelegationPolicies().clear();
        Message letter = petitionLetter(mine);
        Observer committeeMan = firstCommitteeMan(mine);
        InboxDelegate.setPolicy(g, mine, letter, committeeMan, g.getGameDate());
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));
        assertTrue(InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root) >= 1);
        assertTrue(letter.wasDelegated());
        assertNotNull(Supporters.of(mine).getPetitionAnswer(), "the petition is answered through its engine call");
        assertFalse(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));
        assertTrue(LanguageModLoader.getValue(letter.getHandledChoiceKey()).length() > 0);
        g.getDelegationPolicies().clear();
        Supporters.of(mine).setMood(SupportersMood.EVEN);
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static Observer committee(String key, int skill) {
        return new Observer("c:test:" + key, Observers.COMMITTEE, "Test " + key,
                new StaffJudgement(skill, skill, skill, skill, null, List.of()));
    }

    private static Observer firstCommitteeMan(Club club) {
        for (Observer o : InboxDelegate.eligibleDelegates(g, club, petitionProbe(), root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, club, root);
        com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.ensure(g, g.getGameDate(), root);
        for (Observer o : InboxDelegate.eligibleDelegates(g, club, petitionProbe(), root)) {
            return o;
        }
        throw new AssertionError("the club has a committee man");
    }

    private static Message petitionProbe() {
        Message m = new Message();
        m.setMessageType(SupportersPetitions.MSG_PETITION);
        return m;
    }

    /** the club's men, best first (true quality) */
    private static List<Player> byQuality(Club club) {
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null) {
                men.add(p);
            }
        }
        men.sort(Comparator.comparingDouble((Player p) -> -DelegateEyes.trueQuality(p)));
        assertTrue(men.size() >= 11, "a squad to judge");
        return men;
    }

    private static List<Club> clubsByStrength() {
        List<Club> clubs = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && c.getPlayers() != null && c.getPlayers().size() >= 11) {
                clubs.add(c);
            }
        }
        clubs.sort(Comparator.comparingDouble((Club c) -> -DelegateEyes.trueSideStrength(c)));
        return clubs;
    }

    private static Message caseLetter(Player man, String kind, boolean repeat) {
        DisciplineCase c = new DisciplineCase();
        long max = 0;
        for (DisciplineCase o : g.getDisciplineCases()) {
            max = Math.max(max, o.getId() == null ? 0 : o.getId());
        }
        c.setId(max + 1);
        c.setClubId(mine.getId());
        c.setPlayerId(man.getId());
        c.setKind(kind);
        c.setRepeat(repeat);
        c.setFine(new BigDecimal("0.50"));
        c.setOffenceDate(g.getGameDate().minusDays(1));
        c.setReplyBy(g.getGameDate().plusDays(4));
        g.getDisciplineCases().add(c);
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(DisciplineCases.MSG_CASE);
        letter.setTitle("Case " + c.getId());
        letter.setActionData(c.getId());
        letter.setMessageTime(g.getGameDate());
        ReplyMarks.mark(letter, c.getReplyBy().toLocalDate());
        c.setLetterId(letter.getId());
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Message petitionLetter(Club club) {
        SupportersMood s = Supporters.of(club);
        s.setPetitionOn(g.getGameDate());
        s.setPetitionAnswer(null);
        s.setPetitionReplyBy(g.getGameDate().plusDays(7));
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(SupportersPetitions.MSG_PETITION);
        letter.setTitle("Petition " + letter.getId());
        letter.setActionData(club.getId());
        letter.setMessageTime(g.getGameDate());
        ReplyMarks.mark(letter, s.getPetitionReplyBy().toLocalDate());
        s.setPetitionLetter(letter.getId());
        if (club == mine) {
            g.getAllMessages().add(letter);
        }
        return letter;
    }

    private static void close(Club club) {
        SupportersMood s = Supporters.of(club);
        s.setPetitionAnswer(SupportersPetitions.Answer.HEAR.name());
    }
}
