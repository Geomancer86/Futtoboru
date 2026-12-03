package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DEL-01b (docs/design/INBOX_DELEGATION.md §5, §10 item 6): a man's unrest (MOR-02) and the trainer applicants (TRN-01)
 * handed to a delegate: each scorer picks by the delegate's own judgement (words + stars), a poor judge does worse than
 * a shrewd one over seeded cases, and a standing policy answers the letter through the existing engine call with the
 * stamp's one-line reason.
 */
@Tag("slow")
class InboxDelegateUnrestTrainerTest extends BaseTest {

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

    // ------------------------------------------------------------------------------------------- unrest

    @Test
    void theUnrestScorerMendsAKeyMansComplaintAndLetsAPoorManGo() {
        List<Player> men = contracted(mine);
        Observer sharp = committee("u-sharp", 23);
        men.get(0).setLastWordOn(null); // no word with him this week (another test may have had one)
        Message best = unrestLetter(men.get(0), UnrestRequests.LEFT_OUT, UnrestRequest.RELEASE, false);
        InboxDelegate.Choice keep = InboxDelegate.choose(g, mine, sharp, best, root);
        assertNotNull(keep);
        UnrestRequest br = UnrestRequests.ofLetter(g, best);
        assertTrue(UnrestScorer.feasible(g, mine, br, men.get(0), InboxDelegate.OPT_MEND), "a place can be promised: "
                + com.rndmodgames.futtoboru.engine.morale.Words.whyNotPromise(g, mine, men.get(0), g.getGameDate()));
        assertEquals(InboxDelegate.OPT_MEND, UnrestScorer.truthBest(g, mine, br), "the truth keeps the best man: "
                + UnrestScorer.worth(DelegateEyes.trueQuality(men.get(0)), DelegateEyes.squadMean(mine)));
        assertEquals(InboxDelegate.OPT_MEND, keep.optionId(), "the best man left out is promised his place: " + keep);
        assertEquals("inbox_deleg_choice_unrest_promise", keep.whyKey(), "left out: mended by a promised place");
        assertTrue(keep.score().seen(), "his pick carries stars");
        assertFalse(WhyLine.text(keep.why()).contains("{"), WhyLine.text(keep.why()));

        Message worst = unrestLetter(men.get(men.size() - 1), UnrestRequests.WAGE, UnrestRequest.RELEASE, false);
        InboxDelegate.Choice go = InboxDelegate.choose(g, mine, sharp, worst, root);
        assertNotEquals(InboxDelegate.OPT_MEND, go.optionId(), "the poorest man's wage is not raised: " + go);
        assertTrue(InboxDelegate.OPT_RELEASE.equals(go.optionId()) || InboxDelegate.OPT_LIST.equals(go.optionId()),
                "he is let go or listed: " + go);
    }

    @Test
    void aPoorDelegateDoesWorseOverSeededUnrestLetters() {
        double sharpRegret = 0;
        double poorRegret = 0;
        int sharpWrong = 0;
        int poorWrong = 0;
        List<Observer> sharps = List.of(committee("us1", 23), committee("us2", 23), committee("us3", 23));
        List<Observer> poors = List.of(committee("up1", 3), committee("up2", 3), committee("up3", 3));
        for (Player man : contracted(mine)) {
            for (String reason : new String[] { UnrestRequests.LEFT_OUT, UnrestRequests.GENERAL }) {
                for (String kind : new String[] { UnrestRequest.RELEASE, UnrestRequest.HOME }) {
                    Message letter = unrestLetter(man, reason, kind, false);
                    UnrestRequest r = UnrestRequests.ofLetter(g, letter);
                    String truth = UnrestScorer.truthBest(g, mine, r);
                    double bestValue = UnrestScorer.truthValue(g, mine, r, truth);
                    for (Observer o : sharps) {
                        String pick = InboxDelegate.choose(g, mine, o, letter, root).optionId();
                        sharpRegret += bestValue - UnrestScorer.truthValue(g, mine, r, pick);
                        sharpWrong += pick.equals(truth) ? 0 : 1;
                    }
                    for (Observer o : poors) {
                        String pick = InboxDelegate.choose(g, mine, o, letter, root).optionId();
                        poorRegret += bestValue - UnrestScorer.truthValue(g, mine, r, pick);
                        poorWrong += pick.equals(truth) ? 0 : 1;
                    }
                    r.setAnswer(UnrestRequests.Answer.VOID.name()); // closed: it does not count against the next
                }
            }
        }
        assertTrue(poorRegret > sharpRegret, "the poor judge costs the club more: " + poorRegret + " vs " + sharpRegret);
        assertTrue(poorWrong > sharpWrong, "and picks wrong more often: " + poorWrong + " vs " + sharpWrong);
    }

    @Test
    void aStandingPolicyAnswersAnUnrestLetterWithItsReason() {
        g.getDelegationPolicies().clear();
        Player man = contracted(mine).get(1);
        Message letter = unrestLetter(man, UnrestRequests.LEFT_OUT, UnrestRequest.HOME, true);
        UnrestRequest r = UnrestRequests.ofLetter(g, letter);
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "the letter awaits an answer");
        InboxDelegate.setPolicy(g, mine, letter, firstCommitteeMan(mine, letter), g.getGameDate());
        assertEquals(DelegationPolicy.SCOPE_MESSAGE_TYPE, g.getDelegationPolicies().get(0).getScope());
        assertTrue(InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root) >= 1);
        assertFalse(r.isOpen(), "answered through UnrestRequests.answer: " + r.getAnswer());
        assertTrue(letter.wasDelegated());
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, letter.getHandledByRole());
        String why = WhyLine.text(letter.getHandledWhy());
        assertFalse(why.isEmpty(), "the stamp carries his reason");
        assertFalse(why.contains("{"), why);
        assertFalse(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "no longer awaiting");
        g.getDelegationPolicies().clear();
    }

    // ------------------------------------------------------------------------------------------- trainer applicants

    @Test
    void theTrainerScorerEngagesTheBestManAndDeclinesRawHands() {
        TrainerSearch s = search(mine, new int[] { 8, 20, 12 });
        Message letter = trainerLetter(mine, s);
        try {
            InboxDelegate.Choice c = InboxDelegate.choose(g, mine, committee("t-sharp", 23), letter, root);
            assertNotNull(c);
            assertEquals(InboxDelegate.OPT_ENGAGE, c.optionId(), c.toString());
            assertEquals(s.getApplicants().get(1), c.order().get(0), "the shrewd man picks the 20: " + c.order());
            assertTrue(c.score().seen(), "his pick carries stars");
            assertFalse(WhyLine.text(c.why()).contains("{"), WhyLine.text(c.why()));
        } finally {
            g.getTrainerSearches().remove(s);
        }

        TrainerSearch raw = search(mine, new int[] { 3, 3, 4 });
        Message rawLetter = trainerLetter(mine, raw);
        try {
            InboxDelegate.Choice no = InboxDelegate.choose(g, mine, committee("t-sharp2", 23), rawLetter, root);
            assertEquals(InboxDelegate.OPT_DECLINE, no.optionId(), "raw hands all: he declines them: " + no);
        } finally {
            g.getTrainerSearches().remove(raw);
        }
    }

    @Test
    void aPoorDelegateDoesWorseOverSeededTrainerApplicants() {
        double sharpRegret = 0;
        double poorRegret = 0;
        for (int k = 0; k < 16; k++) {
            int[] skills = new int[4];
            for (int i = 0; i < skills.length; i++) {
                skills[i] = 8 + (k * 7 + i * 5) % 14;
            }
            TrainerSearch s = search(mine, skills);
            Message letter = trainerLetter(mine, s);
            try {
                double best = Double.NEGATIVE_INFINITY;
                for (int i = 0; i < s.getApplicants().size(); i++) {
                    best = Math.max(best, TrainerApplicantScorer.truthValue(person(s.getApplicants().get(i)),
                            s.getAsks().get(i)));
                }
                for (int o = 0; o < 3; o++) {
                    sharpRegret += best - pickValue(s, InboxDelegate.choose(g, mine,
                            committee("ts" + k + "-" + o, 23), letter, root));
                    poorRegret += best - pickValue(s, InboxDelegate.choose(g, mine,
                            committee("tp" + k + "-" + o, 3), letter, root));
                }
            } finally {
                g.getTrainerSearches().remove(s);
            }
        }
        assertTrue(poorRegret > sharpRegret, "the poor judge engages worse men: " + poorRegret + " vs " + sharpRegret);
    }

    @Test
    void aStandingPolicyEngagesATrainerThroughTheEngageCall() {
        g.getDelegationPolicies().clear();
        Long post = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER).getId();
        Long before = mine.getStaffId(post);
        TrainerSearch s = search(mine, new int[] { 10, 16, 12 });
        Message letter = trainerLetter(mine, s);
        try {
            assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "the letter awaits an answer");
            InboxDelegate.setPolicy(g, mine, letter, firstCommitteeMan(mine, letter), g.getGameDate());
            assertTrue(InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root) >= 1);
            assertTrue(letter.wasDelegated(), "stamped: search " + (TrainerHiring.searchOf(g, mine) == s)
                    + ", awaiting " + ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()) + ", engaged "
                    + s.getEngaged() + ", voted " + s.getVoted() + ", needsReply " + letter.getNeedsReply());
            assertNotNull(s.getEngaged(), "a man is engaged through TrainerHiring.engage (or the letter declined)");
            assertFalse(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "no longer awaiting");
            assertFalse(WhyLine.text(letter.getHandledWhy()).contains("{"));
        } finally {
            g.getDelegationPolicies().clear();
            g.getTrainerSearches().remove(s);
            if (s.getEngaged() != null) {
                person(s.getEngaged()).setCurrentClubId(null);
            }
            mine.setStaffId(post, before);
            g.getTrainerWages().remove(String.valueOf(mine.getId()));
        }
    }

    @Test
    void aRecruitmentPolicyDoesNotSweepUpTheTrainerApplicants() {
        g.getDelegationPolicies().clear();
        TrainerSearch s = search(mine, new int[] { 10, 16 });
        Message letter = trainerLetter(mine, s);
        try {
            g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_CATEGORY,
                    MessageCategory.RECRUITMENT.name(), DelegationPolicy.ROLE_COMMITTEE, null, g.getGameDate()));
            assertEquals(null, InboxDelegate.resolvePolicy(g, mine, letter),
                    "the trainer's post has its own rule, not the recruitment one");
        } finally {
            g.getDelegationPolicies().clear();
            g.getTrainerSearches().remove(s);
        }
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static double pickValue(TrainerSearch s, InboxDelegate.Choice c) {
        if (!InboxDelegate.OPT_ENGAGE.equals(c.optionId()) || c.order().isEmpty()) {
            return TrainerApplicantScorer.value(Perception.MIN, 0); // declined: a raw man appointed for the club
        }
        int i = s.getApplicants().indexOf(c.order().get(0));
        return TrainerApplicantScorer.truthValue(person(c.order().get(0)), s.getAsks().get(i));
    }

    private static Observer committee(String key, int skill) {
        return new Observer("c:test:" + key, Observers.COMMITTEE, "Test " + key,
                new StaffJudgement(skill, skill, skill, skill, null, List.of()));
    }

    private static Observer firstCommitteeMan(Club club, Message letter) {
        for (Observer o : InboxDelegate.eligibleDelegates(g, club, letter, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, club, root);
        com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.ensure(g, g.getGameDate(), root);
        for (Observer o : InboxDelegate.eligibleDelegates(g, club, letter, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("the club has a committee man: roles " + DelegationCatalog.eligibleRoles(letter)
                + ", observers " + Observers.of(g, club, root));
    }

    /** the club's engaged men, best first (true quality) */
    private static List<Player> contracted(Club club) {
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null
                    && club.getContractForPlayer(p.getId()) != null) {
                men.add(p);
            }
        }
        men.sort(Comparator.comparingDouble((Player p) -> -DelegateEyes.trueQuality(p)));
        assertTrue(men.size() >= 12, "a squad of engaged men to judge: " + men.size());
        return men;
    }

    private static Message unrestLetter(Player man, String reason, String kind, boolean inInbox) {
        UnrestRequest r = new UnrestRequest();
        long max = 0;
        for (UnrestRequest o : g.getUnrestRequests()) {
            max = Math.max(max, o.getId() == null ? 0 : o.getId());
        }
        r.setId(max + 1);
        r.setClubId(mine.getId());
        r.setPlayerId(man.getId());
        r.setKind(kind);
        r.setReason(reason);
        r.setRaisedOn(g.getGameDate());
        r.setReplyBy(g.getGameDate().plusDays(5));
        g.getUnrestRequests().add(r);
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(UnrestRequests.MSG_REQUEST);
        letter.setTitle("Unrest " + r.getId());
        letter.setActionData(r.getId());
        letter.setMessageTime(g.getGameDate());
        ReplyMarks.mark(letter, r.getReplyBy().toLocalDate());
        r.setLetterId(letter.getId());
        if (inInbox) {
            g.getAllMessages().add(letter);
        }
        return letter;
    }

    /** an open search for {@code club} with one fresh applicant per skill, each asking a modest wage */
    private static TrainerSearch search(Club club, int[] skills) {
        TrainerSearch s = new TrainerSearch(club.getId(), g.getGameDate(), g.getGameDate().plusDays(21));
        for (int skill : skills) {
            Person p = new Person();
            p.setId(g.getIdAllocator().nextId());
            p.setName("Applicant");
            p.setLastname("No" + p.getId());
            p.setJudgement(new StaffJudgement(skill, skill, 10, 10, null, List.of()));
            g.getAllPersons().add(p);
            s.getApplicants().add(p.getId());
            s.getAsks().add(120 + skill * 6);
        }
        s.setApplicantsIn(true);
        g.getTrainerSearches().add(s);
        return s;
    }

    private static Message trainerLetter(Club club, TrainerSearch s) {
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.RECRUITMENT);
        letter.setMessageType(TrainerHiring.MSG_APPLICANTS);
        letter.setTitle("Applicants");
        letter.setActionData(club.getId());
        letter.setMessageTime(g.getGameDate());
        ReplyMarks.mark(letter, s.getCloses().toLocalDate());
        s.setLetter(letter.getId());
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Person person(Long id) {
        for (Person p : g.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        throw new AssertionError("no person " + id);
    }
}
