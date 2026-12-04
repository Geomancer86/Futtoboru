package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * DELEG-EXT (playtest 2026-12-03): the extended delegation. A standing policy auto-answers a signing proposal
 * (contracts) and a friendly invitation on the one chooser path, deterministically; the per-letter toggle writes a
 * standing policy that survives a save. Friendlies handed to a deputy are also arranged into the club's gaps.
 */
@Tag("slow")
class DelegExtTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;
    private static int season;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        assertNotNull(mine);
        season = new ContractManager(application, null).runningSeason(g);
        CommitteeManager.ensure(g, mine, root); // the player's club has a committee man to deputise
        StaffRoles.ensure(g, g.getGameDate(), root);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    // ------------------------------------------------------------------------------------- contracts (a)

    @Test
    void aStandingPolicyAnswersASigningProposalWithinBudgetDeterministically() {
        g.getDelegationPolicies().clear();
        // isolate the inbox: no stray signing-proposal letter may share the one global proposal
        g.getAllMessages().removeIf(m -> m != null
                && ContractManager.MESSAGE_SIGNING_PROPOSAL.equals(m.getMessageType()));
        List<Player> men = twoFreeAgents();
        SigningProposal proposal = proposalFor(men);
        g.setProposedSignings(proposal);

        // the committee's budget rule is deterministic: the same men are struck each time it is read
        Set<Long> struck1 = ContractManager.unaffordable(g, mine, proposal, g.getGameDate().toLocalDate());
        Set<Long> struck2 = ContractManager.unaffordable(g, mine, proposal, g.getGameDate().toLocalDate());
        assertEquals(struck1, struck2, "the budget rule is deterministic");

        Message letter = proposalLetter();
        g.getAllMessages().add(letter);
        assertTrue(InboxDelegate.canDelegate(g, letter), "the signing proposal is delegable");
        g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_MESSAGE_TYPE,
                ContractManager.MESSAGE_SIGNING_PROPOSAL, DelegationPolicy.ROLE_COMMITTEE, null, g.getGameDate()));

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the policy answered the proposal");
        assertNull(g.getProposedSignings(), "the proposal is settled, not left open");
        assertTrue(letter.wasDelegated(), "the thread is stamped");
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, letter.getHandledByRole(), "a committee man answered it");
        assertNotNull(letter.getHandledChoiceKey());

        // the men the club could afford were engaged; the men it struck were not
        for (Player p : men) {
            boolean signed = inSquad(mine, p.getId());
            if (struck1.contains(p.getId())) {
                assertFalse(signed, "a man the club cannot afford is not engaged");
            } else {
                assertTrue(signed, "a man within the budget is engaged");
            }
        }
        g.getDelegationPolicies().clear();
    }

    // ------------------------------------------------------------------------------------- friendlies (b)

    @Test
    void aStandingPolicyAnswersAFriendlyInvitationDeterministically() {
        g.getDelegationPolicies().clear();
        Observer committee = aCommitteeMan();
        assertNotNull(committee, "the player's club has a committee man");

        LocalDateTime day = g.getGameDate().plusDays(21);
        Club opponent = anAiClub();
        Message letter = friendlyInvitation(opponent, day);
        long matchId = ((Number) letter.getActionData()).longValue();
        ReplyMarks.mark(letter, ReplyMarks.invitationReplyBy(day.toLocalDate().atStartOfDay()));
        assertTrue(ReplyMarks.awaiting(g, letter, g.getGameDate().toLocalDate()));

        // the same chooser twice gives the same answer (no new draw)
        InboxDelegate.Choice a = InboxDelegate.choose(g, mine, committee, letter, root);
        InboxDelegate.Choice b = InboxDelegate.choose(g, mine, committee, letter, root);
        assertEquals(a.optionId(), b.optionId(), "the friendly answer is deterministic");
        assertEquals(InboxDelegate.OPT_ACCEPT, a.optionId(), "a free Saturday is taken");

        g.getDelegationPolicies().add(new DelegationPolicy(mine.getId(), DelegationPolicy.SCOPE_MESSAGE_TYPE,
                FriendlyArranger.MESSAGE_INVITATION, DelegationPolicy.ROLE_COMMITTEE, null, g.getGameDate()));
        assertTrue(FriendlyArranger.friendliesDelegated(g, mine), "friendlies are handed to a deputy");

        int handled = InboxDelegate.applyStandingPolicies(g, g.getGameDate().toLocalDate(), root);
        assertTrue(handled >= 1, "the policy answered the invitation");
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, letter.getHandledByRole());
        boolean scheduled = false;
        for (Match m : mine.getScheduledMatches()) {
            if (m != null && m.getId() != null && m.getId() == matchId) {
                scheduled = true;
            }
        }
        assertTrue(scheduled, "the committee accepted and the friendly is on the calendar");
        g.getDelegationPolicies().clear();
    }

    // ------------------------------------------------------------------------------------- the toggle survives a save

    @Test
    void theToggleWritesAPolicyThatSurvivesASave() {
        g.getDelegationPolicies().clear();
        Observer committee = aCommitteeMan();
        assertNotNull(committee);
        Message letter = proposalLetter();

        // the same call the "handle this kind from now on" check makes under the "Hand to…" picker
        InboxDelegate.setPolicy(g, mine, letter, committee, g.getGameDate());
        assertNotNull(InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_MESSAGE_TYPE,
                ContractManager.MESSAGE_SIGNING_PROPOSAL), "the toggle wrote a standing policy");

        String text = SaveCodec.encode(g, "DELEG-EXT", g.getGameDate());
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        List<DelegationPolicy> loaded = result.getGame().getDelegationPolicies();
        DelegationPolicy found = null;
        for (DelegationPolicy p : loaded) {
            if (ContractManager.MESSAGE_SIGNING_PROPOSAL.equals(p.getKey())) {
                found = p;
            }
        }
        assertNotNull(found, "the policy is on the loaded save");
        assertEquals(DelegationPolicy.SCOPE_MESSAGE_TYPE, found.getScope());
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, found.getRole());
        assertTrue(found.isEnabled());
        g.getDelegationPolicies().clear();
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static List<Player> twoFreeAgents() {
        List<Player> men = new ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p == null || p.getId() == null || p.getPosition() == null || inSquad(mine, p.getId())) {
                continue;
            }
            if (!g.getFreeAgents().contains(p)) {
                g.getFreeAgents().add(p);
            }
            men.add(p);
            if (men.size() == 2) {
                break;
            }
        }
        assertTrue(men.size() >= 1, "at least one candidate to propose");
        return men;
    }

    private static SigningProposal proposalFor(List<Player> men) {
        SigningProposal proposal = new SigningProposal();
        proposal.setClub(mine.getId());
        proposal.setSeason(season);
        for (Player p : men) {
            proposal.getPlayers().add(p.getId());
        }
        return proposal;
    }

    private static Message proposalLetter() {
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.SYSTEM);
        letter.setMessageType(ContractManager.MESSAGE_SIGNING_PROPOSAL);
        letter.setPriority(MessagePriority.NORMAL);
        letter.setActionData(mine.getId());
        letter.setMessageTime(g.getGameDate());
        ReplyMarks.mark(letter, g.getGameDate().toLocalDate().plusDays(14));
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
        g.getAllMessages().add(letter);
        return letter;
    }

    private static boolean inSquad(Club club, Long playerId) {
        if (club.getPlayers() == null || playerId == null) {
            return false;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && playerId.equals(p.getId())) {
                return true;
            }
        }
        return false;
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
        return null;
    }
}
