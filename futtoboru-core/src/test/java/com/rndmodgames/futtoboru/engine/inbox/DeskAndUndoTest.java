package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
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
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01c (docs/design/INBOX_DELEGATION.md §6.3, §7, §11 Q3): the desk overview's rows follow the standing policies
 * (who answers, his stars for the kind, this month's counts); a delegated answer can be taken back only inside the
 * window and only where the engine can undo it (a recruitment letter yes, a friendly no), and a letter taken back is
 * never answered again by a policy; the "Why he chose" list holds every option he weighed with its stars, and it
 * survives a save.
 */
@Tag("slow")
class DeskAndUndoTest extends BaseTest {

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
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, mine, root); // its committee men
        com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.ensure(g, g.getGameDate(), root); // their judgements
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
            }
        }
        assertNotNull(trainer, "the player's club has a trainer");
    }

    @AfterEach
    void clearPolicies() {
        g.getDelegationPolicies().clear();
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static LocalDate today() {
        return g.getGameDate().toLocalDate();
    }

    // ------------------------------------------------------------------------------------------ overview rows

    @Test
    void theDeskHasARowPerDelegableKindAndFollowsThePolicies() {
        List<DeskRows.Row> rows = DeskRows.of(g, mine, root);
        // TRAIN-AUTO / PRICE-AI: standing-only rules (training, admission: no letters) are not desk rows
        long letterRules = DelegationCatalog.rules().stream()
                .filter(r -> com.rndmodgames.futtoboru.data.DelegationPolicy.SCOPE_CATEGORY.equals(r.str("scope"))
                        || com.rndmodgames.futtoboru.data.DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(r.str("scope")))
                .count();
        assertEquals(letterRules, rows.size(), "one row per delegable kind of letter");
        DeskRows.Row recruitment = row(rows, "recruitment");
        assertNull(recruitment.delegate(), "no policy: the secretary answers them himself");
        assertNull(recruitment.policy());
        assertFalse(recruitment.judging().seen(), "no delegate, no stars");
        assertTrue(recruitment.eligible().stream().anyMatch(o -> o.key().equals(trainer.key())),
                "the trainer may be handed recruitment");
        assertTrue(row(rows, "friendly-invitation").eligible().stream()
                .allMatch(o -> Observers.COMMITTEE.equals(o.role())), "friendlies go to the committee only");

        InboxDelegate.setPolicy(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT", trainer, g.getGameDate());
        recruitment = row(DeskRows.of(g, mine, root), "recruitment");
        assertNotNull(recruitment.policy(), "the standing order shows");
        assertEquals(trainer.key(), recruitment.delegate().key(), "the trainer answers them now");
        assertTrue(recruitment.judging().seen(), "his eye for the kind, in stars");
        assertFalse(recruitment.judging().exact(), "as the secretary sees him: a range, not the truth");
        assertFalse(recruitment.lapsed());
    }

    @Test
    void theDeskCountsThisMonthsLettersByHimAndByYou() {
        int[] before = counts("recruitment");
        Message byHim = candidateLetter(strongest(1));
        ReplyMarks.mark(byHim, today().plusDays(14));
        InboxDelegate.handleNow(g, mine, trainer, byHim, root);
        Message byYou = candidateLetter(strongest(2));
        ReplyMarks.mark(byYou, today().plusDays(14));
        for (ShortlistEntry e : Shortlists.ofLetter(g, byYou.getId())) {
            Shortlists.ignore(e); // the secretary's own Ignore
        }
        int[] after = counts("recruitment");
        assertEquals(before[0] + 1, after[0], "one answered by the trainer");
        assertEquals(before[1] + 1, after[1], "one answered by the secretary");
    }

    @Test
    void judgingStarsReadTheEyeTheKindNeeds() {
        Observer sharp = new Observer("p-x", Observers.COMMITTEE, "Sharp",
                new com.rndmodgames.futtoboru.data.StaffJudgement(5, 5, 21, 5,
                        com.rndmodgames.futtoboru.data.StaffJudgement.BIAS_LOCAL, List.of()));
        PerceptionStars.Rating fixtures = DeskRows.judging(sharp, "friendly-invitation");
        PerceptionStars.Rating trainers = DeskRows.judging(sharp, "trainer-applicants");
        assertTrue(fixtures.lo() > trainers.hi(), "a sharp mental eye, a poor physical one: " + fixtures + " vs "
                + trainers);
    }

    // --------------------------------------------------------------------------------------------------- undo

    @Test
    void aDelegatedRecruitmentAnswerCanBeTakenBackTheSameDay() {
        Message letter = candidateLetter(strongest(3));
        ReplyMarks.mark(letter, today().plusDays(14));
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        assertTrue(letter.wasDelegated());
        assertFalse(ReplyMarks.awaiting(g, letter, today()), "answered");
        assertNull(DelegateUndo.whyNot(g, letter, today()), "the same day, the man still to be had: undoable");

        assertTrue(DelegateUndo.undo(g, letter, today()));
        assertFalse(letter.wasDelegated(), "the stamp is gone");
        assertTrue(Boolean.TRUE.equals(letter.getDelegationTakenBack()));
        for (ShortlistEntry e : Shortlists.ofLetter(g, letter.getId())) {
            assertEquals(ShortlistEntry.OFFERED, e.getStatus(), "the man is back in the letter");
        }
        assertTrue(ReplyMarks.awaiting(g, letter, today()), "the letter waits for the secretary's own buttons");

        // a standing policy leaves a letter taken back to the secretary
        InboxDelegate.setPolicy(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT", trainer, g.getGameDate());
        InboxDelegate.applyStandingPolicies(g, today(), root);
        assertFalse(letter.wasDelegated(), "not answered again behind his back");
        assertTrue(ReplyMarks.awaiting(g, letter, today()));
    }

    @Test
    void anAnswerCannotBeTakenBackAfterTheWindow() {
        Message letter = candidateLetter(strongest(4));
        ReplyMarks.mark(letter, today().plusDays(14));
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        letter.setHandledOn(g.getGameDate().minusDays(1)); // answered yesterday: the next day step has come
        assertEquals(DelegateUndo.WHY_WINDOW, DelegateUndo.whyNot(g, letter, today()));
        assertFalse(DelegateUndo.undo(g, letter, today()));
        assertTrue(letter.wasDelegated(), "the stamp stays");
    }

    @Test
    void anAcceptedFriendlyCannotBeTakenBack() {
        Message invite = friendlyInvitation(anAiClub(), g.getGameDate().plusDays(14));
        InboxDelegate.handleNow(g, mine, aCommitteeMan(), invite, root);
        assertTrue(invite.wasDelegated());
        assertEquals(DelegateUndo.WHY_FRIENDLY, DelegateUndo.whyNot(g, invite, today()),
                "the other club has the answer, even inside the window");
        assertFalse(DelegateUndo.undo(g, invite, today()));
    }

    @Test
    void aLetterTheSecretaryAnsweredHasNothingToUndo() {
        Message letter = candidateLetter(strongest(5));
        assertEquals(DelegateUndo.WHY_NOT_DELEGATED, DelegateUndo.whyNot(g, letter, today()));
    }

    // ------------------------------------------------------------------------------------------ why he chose

    @Test
    void theWhyListHoldsEveryOptionHeWeighedAndSurvivesASave() {
        Message invite = friendlyInvitation(anAiClub(), g.getGameDate().plusDays(21));
        InboxDelegate.Choice c = InboxDelegate.handleNow(g, mine, aCommitteeMan(), invite, root);
        List<InboxDelegate.Weighed> weighed = InboxDelegate.weighedOf(invite);
        assertEquals(2, weighed.size(), "accept and decline: " + weighed);
        assertEquals(1, weighed.stream().filter(InboxDelegate.Weighed::chosen).count(), "one is his pick");
        assertEquals(InboxDelegate.OPT_ACCEPT.equals(c.optionId()), weighed.get(0).chosen(),
                "the marked option is the one he took");
        assertTrue(weighed.get(0).rating().seen(), "accept carries the visitors' stars as he sees them");
        assertFalse(weighed.get(0).text().isEmpty(), "in words");

        String text = SaveCodec.encode(g, "DEL-01c", g.getGameDate());
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Message back = null;
        for (Message m : loaded.getGame().getAllMessages()) {
            if (invite.getId().equals(m.getId())) {
                back = m;
            }
        }
        assertNotNull(back, "the letter is on the loaded save");
        assertEquals(invite.getHandledWeighed(), back.getHandledWeighed(), "his reasons survive a save");
        assertEquals(invite.getHandledOn(), back.getHandledOn(), "so does the day he answered");
    }

    @Test
    void theWhyListOfARecruitmentLetterNamesEachMan() {
        Message letter = candidateLetter(strongest(6));
        ShortlistEntry second = new ShortlistEntry(mine.getId(), strongest(7).getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, g.getGameDate());
        second.setLetter(letter.getId());
        g.getShortlist().add(second);
        List<InboxDelegate.Weighed> preview = InboxDelegate.weigh(g, mine, trainer, letter, root);
        assertEquals(2, preview.size(), "one line per man in the letter");
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        assertEquals(preview, InboxDelegate.weighedOf(letter), "the stored list is the one he weighed");
    }

    @Test
    void aWeighedOptionRoundTripsItsStoredForm() {
        InboxDelegate.Weighed w = new InboxDelegate.Weighed(WhyLine.of("inbox_deleg_weigh_man", "Smith",
                WhyLine.rated("inbox_deleg_choice_add", new PerceptionStars.Rating(true, 5, 7))),
                new PerceptionStars.Rating(true, 4, 6), true);
        assertEquals(w, InboxDelegate.Weighed.decode(w.encode()));
        InboxDelegate.Weighed none = new InboxDelegate.Weighed("inbox_deleg_weigh_decline_free", PerceptionStars.NONE,
                false);
        assertEquals(none, InboxDelegate.Weighed.decode(none.encode()));
        assertNull(InboxDelegate.Weighed.decode("garbage"));
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static DeskRows.Row row(List<DeskRows.Row> rows, String id) {
        for (DeskRows.Row r : rows) {
            if (id.equals(r.ruleId())) {
                return r;
            }
        }
        throw new AssertionError("no desk row " + id);
    }

    private static int[] counts(String id) {
        DeskRows.Row r = row(DeskRows.of(g, mine, root), id);
        return new int[] { r.byHim(), r.byYou() };
    }

    /** @return the n-th strongest candidate not of the club (1 = the best), watched by the trainer */
    private static Player strongest(int n) {
        List<Player> men = new java.util.ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)) {
                men.add(p);
            }
        }
        men.sort((a, b) -> Double.compare(ContractTerms.ability(b), ContractTerms.ability(a)));
        assertTrue(men.size() >= n, "enough candidates in the pools");
        Player p = men.get(n - 1);
        Perception.watch(g, trainer.key(), p, WatchTrips.MINUTES);
        return p;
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
        ReplyMarks.mark(letter, today().plusDays(7));
        g.getAllMessages().add(letter);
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
        throw new AssertionError("the player's club has a committee man");
    }
}
