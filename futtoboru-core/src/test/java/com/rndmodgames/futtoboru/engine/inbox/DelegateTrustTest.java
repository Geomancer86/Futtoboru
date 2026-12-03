package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegateRecord;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.data.TeamSheet;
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
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-01d (docs/design/INBOX_DELEGATION.md §10 item 10): trust drift. Good outcomes narrow the secretary's view of a
 * delegate's judging stars for a kind, poor ones widen it and pull it down; a delegated signing who holds his place or
 * is released is judged once by the day step; the Desk row gives the one-line why; the undo puts back only the men the
 * delegate settled; the record survives a save.
 */
@Tag("slow")
class DelegateTrustTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;
    private static Observer trainer;

    private static final Observer EYE = new Observer("p-eye", Observers.COMMITTEE, "Eye",
            new StaffJudgement(12, 12, 12, 12, StaffJudgement.BIAS_LOCAL, List.of()));

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, mine, root);
        com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.ensure(g, g.getGameDate(), root);
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
            }
        }
        assertNotNull(trainer, "the player's club has a trainer");
    }

    @AfterEach
    void clear() {
        g.getDelegationPolicies().clear();
        g.getDelegateRecords().clear();
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static LocalDate today() {
        return g.getGameDate().toLocalDate();
    }

    // ------------------------------------------------------------------------------------------ the drift

    @Test
    void goodOutcomesNarrowTheView() {
        PerceptionStars.Rating base = DeskRows.judging(EYE, "recruitment");
        PerceptionStars.Rating trusted = DeskRows.judging(EYE, "recruitment",
                DelegateTrust.drift(List.of(DelegateTrust.HELD, DelegateTrust.HELD, DelegateTrust.HELD)));
        assertTrue(width(trusted) < width(base), "three held places: " + trusted + " narrower than " + base);
        assertTrue(trusted.lo() >= base.lo() && trusted.hi() <= base.hi(), "inside the old range");
    }

    @Test
    void poorOutcomesWidenAndLowerTheView() {
        PerceptionStars.Rating base = DeskRows.judging(EYE, "recruitment");
        PerceptionStars.Rating doubted = DeskRows.judging(EYE, "recruitment",
                DelegateTrust.drift(List.of(DelegateTrust.DROPPED, DelegateTrust.DROPPED, DelegateTrust.DROPPED)));
        assertTrue(width(doubted) > width(base), "three let go: " + doubted + " wider than " + base);
        assertTrue(doubted.lo() + doubted.hi() < base.lo() + base.hi(), "and lower: " + doubted + " vs " + base);
    }

    @Test
    void theRecordKeepsOnlyTheNewestOutcomes() {
        for (int i = 0; i < DelegateTrust.RECENT + 3; i++) {
            DelegateTrust.note(g, mine.getId(), "committee", "discipline",
                    i < 3 ? DelegateTrust.REPEAT : DelegateTrust.REFORMED);
        }
        DelegateRecord r = DelegateTrust.recordOf(g, mine.getId(), "committee", "discipline");
        assertEquals(DelegateTrust.RECENT, r.getRecent().size());
        assertTrue(r.getRecent().stream().allMatch(DelegateTrust.REFORMED::equals), "the old repeats fell off");
        DelegateTrust.note(g, mine.getId(), "committee", "discipline", DelegateTrust.NONE);
        assertEquals(DelegateTrust.RECENT, r.getRecent().size(), "nothing to learn is not kept");
    }

    // ------------------------------------------------------------------------------------------ the why line

    @Test
    void theWhyLineNamesHisRun() {
        assertNull(DelegateTrust.why(List.of()));
        String run = DelegateTrust.why(List.of(DelegateTrust.DROPPED, DelegateTrust.HELD, DelegateTrust.HELD,
                DelegateTrust.HELD));
        assertEquals(WhyLine.of("desk_trust_run_held", WhyLine.word("desk_trust_n3")), run);
        assertEquals("His last three signings all held their places.", WhyLine.text(run));
        assertEquals("desk_trust_one_repeat", DelegateTrust.why(List.of(DelegateTrust.REPEAT)));
        assertEquals("1 of his last 2 answers of this kind turned out well.",
                WhyLine.text(DelegateTrust.why(List.of(DelegateTrust.CALMED, DelegateTrust.ANGERED))));
    }

    @Test
    void theDeskRowCarriesTheWhyAndTheDriftedStars() {
        InboxDelegate.setPolicy(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT", trainer, g.getGameDate());
        DeskRows.Row before = row("recruitment");
        assertNull(before.trustWhy(), "nothing of his judged yet");
        for (int i = 0; i < 3; i++) {
            DelegateTrust.note(g, mine.getId(), DelegateTrust.keyOf(trainer), "recruitment", DelegateTrust.HELD);
        }
        DeskRows.Row after = row("recruitment");
        assertEquals("His last three signings all held their places.", WhyLine.text(after.trustWhy()));
        assertTrue(width(after.judging()) < width(before.judging()), after.judging() + " vs " + before.judging());
        assertEquals(after.judging(), DeskRows.judging(g, mine.getId(), trainer, "recruitment"),
                "the picker and the card read the same view");
    }

    // ------------------------------------------------------------------------------------------ outcomes

    @Test
    void aDelegatedSigningWhoHoldsHisPlaceIsAGoodPick() {
        Player man = strongest(1);
        Message letter = candidateLetter(man);
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        assertEquals(List.of(man.getId()), letter.getHandledMen(), "the man his answer settled");
        assertNull(DelegateTrust.judge(g, mine, letter, today()), "not plain yet");

        Long wasAt = man.getPerson().getCurrentClubId();
        Long wasBefore = man.getPerson().getPreviousClubId();
        List<Match> played = mine.getPlayedMatches();
        List<Match> backup = played == null ? null : new ArrayList<>(played);
        if (played == null) {
            played = new ArrayList<>();
            mine.setPlayedMatches(played);
        }
        try {
            man.getPerson().setCurrentClubId(mine.getId()); // he signed
            for (int i = 1; i <= DelegateTrust.REGULAR_APPS; i++) {
                played.add(matchWith(man, g.getGameDate().plusDays(i)));
            }
            assertTrue(DelegateTrust.daily(g, today().plusDays(DelegateTrust.REGULAR_APPS + 1)) >= 1);
            assertEquals(DelegateTrust.HELD, letter.getHandledVerdict());
            assertTrue(DelegateTrust.recent(g, mine.getId(), trainer, "recruitment").contains(DelegateTrust.HELD));
            man.getPerson().setCurrentClubId(anAiClub().getId());
            man.getPerson().setPreviousClubId(mine.getId());
            DelegateTrust.daily(g, today().plusDays(30));
            assertEquals(DelegateTrust.HELD, letter.getHandledVerdict(), "judged once");
        } finally {
            man.getPerson().setCurrentClubId(wasAt);
            man.getPerson().setPreviousClubId(wasBefore);
            mine.setPlayedMatches(backup);
        }
    }

    @Test
    void aDelegatedSigningReleasedWithinTheSeasonIsAPoorPick() {
        Player man = strongest(2);
        Message letter = candidateLetter(man);
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        Long wasAt = man.getPerson().getCurrentClubId();
        Long wasBefore = man.getPerson().getPreviousClubId();
        try {
            man.getPerson().setPreviousClubId(mine.getId()); // signed, then let go
            man.getPerson().setCurrentClubId(anAiClub().getId());
            DelegateTrust.daily(g, today().plusDays(40));
            assertEquals(DelegateTrust.DROPPED, letter.getHandledVerdict());
            assertTrue(DelegateTrust.recent(g, mine.getId(), trainer, "recruitment").contains(DelegateTrust.DROPPED));
        } finally {
            man.getPerson().setCurrentClubId(wasAt);
            man.getPerson().setPreviousClubId(wasBefore);
        }
    }

    @Test
    void aPetitionAnswerIsJudgedByTheMoodAfterIt() {
        Message letter = new Message();
        letter.setHandledMark(50);
        Club club = anAiClub();
        SupportersMood was = club.getSupporters();
        try {
            SupportersMood s = new SupportersMood();
            s.setMood(58);
            club.setSupporters(s);
            assertNull(DelegateTrust.petition(club, letter, DelegateTrust.PETITION_DAYS - 1), "too soon to tell");
            assertEquals(DelegateTrust.CALMED, DelegateTrust.petition(club, letter, DelegateTrust.PETITION_DAYS));
            s.setMood(41);
            assertEquals(DelegateTrust.ANGERED, DelegateTrust.petition(club, letter, DelegateTrust.PETITION_DAYS));
        } finally {
            club.setSupporters(was);
        }
    }

    // ------------------------------------------------------------------------------------------ undo (D31)

    @Test
    void theUndoPutsBackOnlyTheMenTheDelegateSettled() {
        Player byHand = strongest(3);
        Player byHim = strongest(4);
        Message letter = candidateLetter(byHand);
        ShortlistEntry second = new ShortlistEntry(mine.getId(), byHim.getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, g.getGameDate());
        second.setLetter(letter.getId());
        g.getShortlist().add(second);
        ShortlistEntry first = entry(letter, byHand);
        Shortlists.accept(first, g.getGameDate()); // the secretary answered this one himself
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        assertEquals(List.of(byHim.getId()), letter.getHandledMen(), "only the man left waiting was his");

        assertTrue(DelegateUndo.undo(g, letter, today()));
        assertEquals(ShortlistEntry.LISTED, first.getStatus(), "the secretary's own answer stands");
        assertEquals(ShortlistEntry.OFFERED, second.getStatus(), "the delegate's man is back in the letter");
        assertNull(letter.getHandledMen(), "nothing of his kept on the letter");
    }

    // ------------------------------------------------------------------------------------------ save

    @Test
    void theRecordAndTheLetterMarksSurviveASave() {
        Message letter = candidateLetter(strongest(5));
        InboxDelegate.handleNow(g, mine, trainer, letter, root);
        letter.setHandledMark(47);
        letter.setHandledVerdict(DelegateTrust.HELD);
        DelegateTrust.note(g, mine.getId(), DelegateTrust.keyOf(trainer), "recruitment", DelegateTrust.HELD);
        DelegateTrust.note(g, mine.getId(), "committee", "discipline", DelegateTrust.REPEAT);

        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "DEL-01d", g.getGameDate()));
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(List.of(DelegateTrust.HELD),
                DelegateTrust.recordOf(back, mine.getId(), DelegateTrust.keyOf(trainer), "recruitment").getRecent());
        assertEquals(List.of(DelegateTrust.REPEAT),
                DelegateTrust.recordOf(back, mine.getId(), "committee", "discipline").getRecent());
        Message m = null;
        for (Message x : back.getAllMessages()) {
            if (letter.getId().equals(x.getId())) {
                m = x;
            }
        }
        assertNotNull(m);
        assertEquals(letter.getHandledMen(), m.getHandledMen());
        assertEquals(Integer.valueOf(47), m.getHandledMark());
        assertEquals(DelegateTrust.HELD, m.getHandledVerdict());
    }

    // ------------------------------------------------------------------------------------------ helpers

    private static int width(PerceptionStars.Rating r) {
        return r.hi() - r.lo();
    }

    private static DeskRows.Row row(String id) {
        for (DeskRows.Row r : DeskRows.of(g, mine, root)) {
            if (id.equals(r.ruleId())) {
                return r;
            }
        }
        throw new AssertionError("no desk row " + id);
    }

    private static ShortlistEntry entry(Message letter, Player man) {
        for (ShortlistEntry e : Shortlists.ofLetter(g, letter.getId())) {
            if (man.getId().equals(e.getPlayer())) {
                return e;
            }
        }
        throw new AssertionError("no entry");
    }

    private static Match matchWith(Player man, LocalDateTime day) {
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(anAiClub().getId());
        m.setMatchDateTime(day);
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        TeamSheet sheet = new TeamSheet();
        sheet.setPlayerId(0, man.getId());
        m.setHomeSheet(sheet);
        return m;
    }

    /** @return the n-th strongest candidate not of the club (1 = the best), watched by the trainer */
    private static Player strongest(int n) {
        List<Player> men = new ArrayList<>();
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
        ReplyMarks.mark(letter, today().plusDays(14));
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
}
