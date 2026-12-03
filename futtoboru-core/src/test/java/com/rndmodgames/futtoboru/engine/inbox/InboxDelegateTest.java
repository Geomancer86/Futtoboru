package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §6.4): the chooser picks the best option for each December category; a
 * weaker-judgement delegate is less sure (a wider confidence band); a {@link DelegationPolicy} survives a save; and a
 * standing policy answers the next matching letter the day it arrives. No new draw (the scorers read ranges only).
 */
@Tag("slow")
class InboxDelegateTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;
    private static Observer trainer;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        assertNotNull(mine);
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
            }
        }
        assertNotNull(trainer, "the player's club has a trainer");
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    // ------------------------------------------------------------------------------------- recruitment scorer

    @Test
    void recruitmentDelegateAddsAStrongManAndIgnoresAWeakOne() {
        Player strong = pick(true);
        Player weak = pick(false);
        Perception.watch(g, trainer.key(), strong, WatchTrips.MINUTES);
        Perception.watch(g, trainer.key(), weak, WatchTrips.MINUTES);

        Message strongLetter = candidateLetter(strong);
        InboxDelegate.Choice add = InboxDelegate.choose(g, mine, trainer, strongLetter, root);
        assertNotNull(add);
        assertEquals(InboxDelegate.OPT_ADD, add.optionId(), "a strong man is worth a place: " + add.score());
        assertTrue(add.score().seen(), "the trainer has seen him, so he has an opinion in stars");

        Message weakLetter = candidateLetter(weak);
        InboxDelegate.Choice ignore = InboxDelegate.choose(g, mine, trainer, weakLetter, root);
        assertEquals(InboxDelegate.OPT_IGNORE, ignore.optionId(), "a weak man is left: " + ignore.score());
    }

    // --------------------------------------------------------------------------------------- friendly scorer

    @Test
    void friendlyDelegateAcceptsAFreeDateAndDeclinesACongestedOne() {
        LocalDateTime day = g.getGameDate().plusDays(14);
        Club opponent = anAiClub();
        Message free = friendlyInvitation(opponent, day);
        Observer committee = aCommitteeMan();

        InboxDelegate.Choice accept = InboxDelegate.choose(g, mine, committee, free, root);
        assertEquals(InboxDelegate.OPT_ACCEPT, accept.optionId(), "a free Saturday is taken");

        // a league match already fixed that day: the fixture is congested, so he declines
        Match clash = new Match();
        clash.setId(g.getIdAllocator().nextId());
        clash.setMatchType(Match.LEAGUE_MATCH);
        clash.setHomeClubId(mine.getId());
        clash.setAwayClubId(opponent.getId());
        clash.setMatchDateTime(day);
        mine.getScheduledMatches().add(clash);
        InboxDelegate.Choice decline = InboxDelegate.choose(g, mine, committee, free, root);
        assertEquals(InboxDelegate.OPT_DECLINE, decline.optionId(), "a congested day is declined");
        mine.getScheduledMatches().remove(clash);
    }

    @Test
    void aWeakerJudgementDelegateIsLessSure() {
        LocalDateTime day = g.getGameDate().plusDays(14);
        Message invite = friendlyInvitation(anAiClub(), day);
        Observer sharp = committeeObserver(23); // a shrewd eye: narrow stars
        Observer vague = committeeObserver(3); // a poor eye: a wide, doubtful band

        InboxDelegate.Choice sharpChoice = InboxDelegate.choose(g, mine, sharp, invite, root);
        InboxDelegate.Choice vagueChoice = InboxDelegate.choose(g, mine, vague, invite, root);
        int sharpWidth = sharpChoice.score().hi() - sharpChoice.score().lo();
        int vagueWidth = vagueChoice.score().hi() - vagueChoice.score().lo();
        assertTrue(vagueWidth > sharpWidth, "the poorer judge is less sure: " + vagueChoice.score() + " vs "
                + sharpChoice.score());
    }

    // ------------------------------------------------------------------------------------------- save + policy

    @Test
    void aDelegationPolicySurvivesASave() {
        g.getDelegationPolicies().clear();
        g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_CATEGORY,
                "RECRUITMENT", DelegationPolicy.ROLE_TRAINER, null, g.getGameDate()));
        String text = SaveCodec.encode(g, "DELEG-01", g.getGameDate());
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        List<DelegationPolicy> loaded = result.getGame().getDelegationPolicies();
        assertEquals(1, loaded.size(), "the policy is on the loaded save");
        DelegationPolicy p = loaded.get(0);
        assertEquals("RECRUITMENT", p.getKey());
        assertEquals(DelegationPolicy.ROLE_TRAINER, p.getRole());
        assertEquals(DelegationPolicy.SCOPE_CATEGORY, p.getScope());
        assertTrue(p.isEnabled());
        g.getDelegationPolicies().clear();
    }

    @Test
    void aStandingPolicyAnswersTheNextMatchingLetter() {
        Player strong = pick(true);
        Perception.watch(g, trainer.key(), strong, WatchTrips.MINUTES);
        Message letter = candidateLetter(strong);
        ReplyMarks.mark(letter, g.getGameDate().toLocalDate().plusDays(14));
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()), "the letter awaits an answer");

        g.getDelegationPolicies().clear();
        g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_CATEGORY,
                "RECRUITMENT", DelegationPolicy.ROLE_TRAINER, null, g.getGameDate()));

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the policy answered the letter");
        assertEquals(DelegationPolicy.ROLE_TRAINER, letter.getHandledByRole(), "the thread is stamped with the trainer");
        assertNotNull(letter.getHandledChoiceKey(), "the stamp names the option he took");
        assertTrue(letter.wasDelegated());
        g.getDelegationPolicies().clear();
    }

    @Test
    void aBusyWeekNeverFoldsALetterTheDelegateMustAnswer() {
        // NP-03: a week flooded with notices; the letter awaiting an answer stays in the tray and the policy answers it
        java.time.LocalDate today = g.getGameDate().toLocalDate();
        List<Message> notices = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Message n = new Message();
            n.setId(g.getIdAllocator().nextId());
            n.setCategory(MessageCategory.AUTHORITY);
            n.setMessageType("AUTHORITY_ANNOUNCEMENT");
            n.setTitle("Notice " + i);
            n.setMessageTime(g.getGameDate());
            n.setIsRead(false);
            g.getAllMessages().add(n);
            notices.add(n);
        }
        Player strong = pick(true);
        Perception.watch(g, trainer.key(), strong, WatchTrips.MINUTES);
        Message letter = candidateLetter(strong);
        ReplyMarks.mark(letter, today.plusDays(14));

        com.rndmodgames.futtoboru.engine.messages.InboxBudget.daily(g, today);
        assertTrue(notices.stream().anyMatch(n -> n.getFoldedInto() != null), "the flood folded into a digest");
        assertTrue(letter.getFoldedInto() == null && !Boolean.TRUE.equals(letter.getIsFiled()),
                "the letter wanting an answer is never folded");
        assertTrue(ReplyMarks.awaiting(g, letter, today));

        g.getDelegationPolicies().clear();
        g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_CATEGORY,
                "RECRUITMENT", DelegationPolicy.ROLE_TRAINER, null, g.getGameDate()));
        assertTrue(InboxDelegate.applyStandingPolicies(g, today, root) >= 1, "the policy still answers it");
        assertTrue(letter.wasDelegated());
        com.rndmodgames.futtoboru.engine.messages.InboxBudget.daily(g, today);
        assertTrue(letter.getFoldedInto() == null, "an answered (stamped) letter is not folded either");
        g.getDelegationPolicies().clear();
        g.getAllMessages().removeAll(notices);
        g.getAllMessages().removeIf(m -> com.rndmodgames.futtoboru.engine.messages.InboxBudget.MSG_DIGEST
                .equals(m.getMessageType()));
    }

    // --------------------------------------------------------------------------------------- AI-club path (DELEG-02)

    @Test
    void anAiClubAnswersItsOwnRecruitmentByItsDefaultTrainer() {
        g.getDelegationPolicies().clear();
        StaffRoles.ensure(g, g.getGameDate(), root); // the AI clubs have their trainer (idempotent)
        Club ai = anAiClubWithObserver(Observers.TRAINER);
        assertNotNull(ai, "an AI club with a trainer to deputise");

        Message letter = aiCandidateLetter(ai, pick(true));
        ReplyMarks.mark(letter, g.getGameDate().toLocalDate().plusDays(14));
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));
        // no policy was set for the AI club: it falls back to the data default role (design §8)
        assertEquals(DelegationPolicy.ROLE_TRAINER, DelegationCatalog.defaultRole(letter));

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the AI club answered its own letter on the one chooser path (D31)");
        assertTrue(letter.wasDelegated(), "the thread is stamped");
        assertEquals(DelegationPolicy.ROLE_TRAINER, letter.getHandledByRole(), "its default trainer answered it");
        for (ShortlistEntry e : Shortlists.ofLetter(g, letter.getId())) {
            assertTrue(!ShortlistEntry.OFFERED.equals(e.getStatus()), "the man was added or ignored, not left open");
        }
        g.getDelegationPolicies().clear();
    }

    @Test
    void anAiClubAnswersAFriendlyInvitationByItsDefaultCommittee() {
        g.getDelegationPolicies().clear();
        Club invited = anAiClubWithEleven(null);
        Club proposer = anAiClubWithEleven(invited);
        assertNotNull(invited);
        assertNotNull(proposer);
        // the invited AI club's default friendly delegate is its committee: give it one with a judgement
        CommitteeManager.ensure(g, invited, root);
        StaffRoles.ensure(g, g.getGameDate(), root);
        boolean hasCommittee = false;
        for (Observer o : Observers.of(g, invited, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                hasCommittee = true;
            }
        }
        assertTrue(hasCommittee, "the invited AI club has a committee man to deputise");
        Message probe = new Message();
        probe.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, DelegationCatalog.defaultRole(probe),
                "the data default for friendlies is the committee");

        LocalDateTime day = g.getGameDate().plusDays(14);
        Message letter = aiFriendlyInvitation(proposer, invited, day);
        ReplyMarks.mark(letter, ReplyMarks.invitationReplyBy(day.toLocalDate().atStartOfDay()));
        long matchId = ((Number) letter.getActionData()).longValue();
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the AI club answered the invitation on its own desk, not the player's");
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, letter.getHandledByRole(), "a committee man answered for it");
        boolean scheduled = false;
        for (Match mm : invited.getScheduledMatches()) {
            if (mm != null && mm.getId() != null && mm.getId() == matchId) {
                scheduled = true;
            }
        }
        assertTrue(scheduled, "the committee accepted and the friendly is on the AI club's calendar");
        g.getDelegationPolicies().clear();
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static Player pick(boolean strongest) {
        Player best = null;
        double bestAbility = strongest ? -1 : 2;
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p == null || p.getId() == null || p.getPerson() == null || Perception.isOwn(g, p)) {
                continue;
            }
            double a = ContractTerms.ability(p);
            if (strongest ? a > bestAbility : a < bestAbility) {
                best = p;
                bestAbility = a;
            }
        }
        assertNotNull(best, "a candidate in the pools");
        return best;
    }

    private static Message candidateLetter(Player man) {
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.RECRUITMENT);
        letter.setMessageType("RECRUIT_LETTER");
        letter.setMessageTime(g.getGameDate());
        ShortlistEntry e = new ShortlistEntry(mine.getId(), man.getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, g.getGameDate());
        e.setLetter(letter.getId());
        g.getShortlist().add(e);
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Message friendlyInvitation(Club opponent, LocalDateTime day) {
        Match match = new Match();
        match.setId(g.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(opponent.getId());
        match.setAwayClubId(mine.getId());
        match.setMatchDateTime(day);
        match.setIsProposed(true);
        opponent.getProposedMatches().add(match);
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setMessageTime(g.getGameDate());
        return letter;
    }

    private static Club anAiClub() {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(mine.getId()) && c.getPlayers() != null
                    && c.getPlayers().size() >= 11) {
                return c;
            }
        }
        throw new AssertionError("an AI club with an eleven");
    }

    private static Observer aCommitteeMan() {
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        return committeeObserver(12);
    }

    private static Observer committeeObserver(int mental) {
        return new Observer("p-test-" + mental, Observers.COMMITTEE, "Test Deputy",
                new StaffJudgement(12, 12, mental, 10, StaffJudgement.BIAS_LOCAL, List.of()));
    }

    /** @return the first AI club that has an observer of {@code role}, or null */
    private static Club anAiClubWithObserver(String role) {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() == null || c.getId().equals(mine.getId())) {
                continue;
            }
            for (Observer o : Observers.of(g, c, root)) {
                if (role.equals(o.role())) {
                    return c;
                }
            }
        }
        return null;
    }

    /** @return the first AI club with an eleven that is not {@code except} */
    private static Club anAiClubWithEleven(Club except) {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() == null || c.getId().equals(mine.getId()) || (except != null && c == except)
                    || c.getPlayers() == null || c.getPlayers().size() < 11) {
                continue;
            }
            return c;
        }
        return null;
    }

    private static Message aiCandidateLetter(Club club, Player man) {
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.RECRUITMENT);
        letter.setMessageType("RECRUIT_LETTER");
        letter.setMessageTime(g.getGameDate());
        ShortlistEntry e = new ShortlistEntry(club.getId(), man.getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, g.getGameDate());
        e.setLetter(letter.getId());
        g.getShortlist().add(e);
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Message aiFriendlyInvitation(Club proposer, Club invited, LocalDateTime day) {
        Match match = new Match();
        match.setId(g.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(proposer.getId());
        match.setAwayClubId(invited.getId());
        match.setMatchDateTime(day);
        match.setIsProposed(true);
        proposer.getProposedMatches().add(match);
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setMessageTime(g.getGameDate());
        g.getAllMessages().add(letter);
        return letter;
    }
}
