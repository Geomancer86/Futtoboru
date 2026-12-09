package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-RIV (docs/design/INBOX_DELEGATION.md §10 item 9): a rival club's desk as the player's secretary sees it: who
 * answers its recruitment letters and friendly invitations, his eye in stars through a range wider the less the club is
 * known, the "lately" line from its registrations and its desk's list, and the AI desk's mark on the men it lists
 * surviving a save.
 */
@Tag("slow")
class RivalDeskTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;
    private static Club rival;

    private static final Observer EYE = new Observer("p-eye", Observers.COMMITTEE, "Eye",
            new StaffJudgement(12, 12, 12, 12, StaffJudgement.BIAS_LOCAL, List.of()));

    private final List<Runnable> undo = new ArrayList<>();

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        StaffRoles.ensure(g, g.getGameDate(), root);
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(mine.getId()) && StaffRoles.trainerOf(g, c) != null
                    && c.getPlayers().size() >= 2) {
                com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensure(g, c, root);
                rival = c;
                break;
            }
        }
        assertNotNull(rival, "an AI club with a trainer");
    }

    @AfterEach
    void putBack() {
        for (int i = undo.size() - 1; i >= 0; i--) {
            undo.get(i).run();
        }
        undo.clear();
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    // ------------------------------------------------------------------------------------------ the rows

    @Test
    void anAiClubsDeskNamesItsTrainerForRecruitmentAndACommitteeManForFriendlies() {
        RivalDesk.View view = RivalDesk.of(g, rival, root);
        assertEquals(2, view.rows().size(), "the two kinds an AI desk hands on: " + view.rows());
        RivalDesk.Row recruitment = row(view, "recruitment");
        assertNotNull(recruitment.man());
        assertEquals(Observers.TRAINER, recruitment.role(), "AI clubs default recruitment to the trainer");
        assertEquals(Observers.personKey(StaffRoles.trainerOf(g, rival)), recruitment.man().key());
        assertTrue(recruitment.eye().seen(), "his eye in stars");
        assertTrue(recruitment.wordKey().startsWith("perceive_band_"));
        assertEquals("inbox_category_recruitment", recruitment.categoryKey());

        RivalDesk.Row friendly = row(view, "friendly-invitation");
        assertNotNull(friendly.man());
        if (!Observers.committee(rival).isEmpty()) {
            assertEquals(Observers.COMMITTEE, friendly.role(), "friendlies go to a committee man");
        } else {
            assertEquals(Observers.SECRETARY, friendly.role(), "no committee man: the secretary answers");
        }
    }

    // ------------------------------------------------------------------------------------------ the spread

    @Test
    void theStarsAreWiderForAClubWeKnowLess() {
        PerceptionStars.Rating stranger = RivalDesk.eye(EYE, "recruitment", 0);
        PerceptionStars.Rating neighbour = RivalDesk.eye(EYE, "recruitment", RivalDesk.KNOW_MAX);
        assertTrue(stranger.hi() - stranger.lo() > neighbour.hi() - neighbour.lo(),
                stranger + " is wider than " + neighbour);
        assertTrue(RivalDesk.half(0) > RivalDesk.half(RivalDesk.KNOW_SOME));
        assertTrue(RivalDesk.half(RivalDesk.KNOW_SOME) > RivalDesk.half(RivalDesk.KNOW_MAX));
        assertEquals(PerceptionStars.NONE, RivalDesk.eye(null, "recruitment", 3), "no man, no stars");
    }

    @Test
    void aMeetingOnTheFieldMakesTheClubBetterKnown() {
        int before = RivalDesk.knowledge(g, rival);
        Match m = new Match();
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(rival.getId());
        m.setIsPlayed(true);
        if (rival.getPlayedMatches() == null) {
            rival.setPlayedMatches(new ArrayList<>());
        }
        rival.getPlayedMatches().add(m);
        undo.add(() -> rival.getPlayedMatches().remove(m));
        int after = RivalDesk.knowledge(g, rival);
        assertTrue(after > before || before == RivalDesk.KNOW_MAX, before + " -> " + after);
        assertEquals(RivalDesk.KNOW_MAX, RivalDesk.knowledge(g, mine), "the own club is known through and through");
        assertEquals("club_desk_known_well", RivalDesk.knowledgeKey(RivalDesk.KNOW_WELL));
        assertEquals("club_desk_known_little", RivalDesk.knowledgeKey(0));
    }

    // ------------------------------------------------------------------------------------------ lately

    @Test
    void theLatelyLineSaysWhatTheySignedAndFromWhere() {
        LocalDateTime now = g.getGameDate();
        String season = RivalDesk.seasonOf(RivalDesk.quarterStart(now.toLocalDate()));
        List<Registration> theirs = new ArrayList<>();
        for (Registration r : g.getRegistrations()) {
            if (rival.getId().equals(r.getClub())) {
                theirs.add(r);
            }
        }
        g.getRegistrations().removeAll(theirs); // only the two below
        undo.add(() -> g.getRegistrations().addAll(theirs));
        for (int i = 0; i < 2; i++) {
            Player p = rival.getPlayers().get(i);
            Position was = p.getPosition();
            p.setPosition(Position.HALF_BACK);
            undo.add(() -> p.setPosition(was));
            Registration r = new Registration(p.getId(), rival.getId(), now.getYear(), now);
            g.getRegistrations().add(r);
            undo.add(() -> g.getRegistrations().remove(r));
            ShortlistEntry e = new ShortlistEntry(rival.getId(), p.getId(), ShortlistEntry.ADVERT,
                    ShortlistEntry.IGNORED, now.minusDays(10));
            e.setRegion("lancashire");
            g.getShortlist().add(e);
            undo.add(() -> g.getShortlist().remove(e));
        }
        List<String> lines = RivalDesk.recent(g, rival);
        assertEquals("Signed two half-backs from Lancashire this " + season + ".", WhyLine.text(lines.get(0)));
    }

    @Test
    void aClubWithNothingDoneSaysSo() {
        Club quiet = null;
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && RivalDesk.recent(g, c).equals(List.of(WhyLine.of("club_desk_recent_none")))) {
                quiet = c;
                break;
            }
        }
        assertNotNull(quiet, "a club with no signing or listing lately");
        assertEquals("Nothing heard of their signings lately.", WhyLine.text(RivalDesk.recent(g, quiet).get(0)));
    }

    @Test
    void aManTheAiDeskListsIsMarkedWithWhoListedHimAndCountsLately() {
        Player man = freeMan();
        ShortlistEntry e = Shortlists.arrive(g, rival, man, ShortlistEntry.TIP, ShortlistEntry.LISTED,
                g.getGameDate());
        assertNotNull(e);
        undo.add(() -> g.getShortlist().remove(e));
        assertEquals(Observers.personKey(StaffRoles.trainerOf(g, rival)), e.getListedBy(),
                "the trainer answered the letter");
        assertEquals(RivalDesk.recruiterKey(g, rival), e.getListedBy());
        List<String> lines = RivalDesk.recent(g, rival);
        String listed = lines.get(lines.size() - 1);
        assertTrue(WhyLine.text(listed).startsWith("Their trainer has put "), WhyLine.text(listed));
    }

    @Test
    void thePlayersOwnListIsNotMarked() {
        Player man = freeMan();
        ShortlistEntry e = Shortlists.arrive(g, mine, man, ShortlistEntry.TIP, ShortlistEntry.OFFERED,
                g.getGameDate());
        assertNotNull(e);
        undo.add(() -> g.getShortlist().remove(e));
        assertNull(e.getListedBy(), "the player's letters wait on his desk");
    }

    // ------------------------------------------------------------------------------------------ save

    @Test
    void theRegionAndTheListedByMarkSurviveASave() {
        Player man = freeMan();
        ShortlistEntry e = Shortlists.arrive(g, rival, man, ShortlistEntry.TIP, ShortlistEntry.LISTED,
                g.getGameDate());
        assertNotNull(e);
        undo.add(() -> g.getShortlist().remove(e));
        e.setRegion("lancashire");
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "DEL-RIV", g.getGameDate()));
        assertTrue(loaded.isLoaded(), loaded.toString());
        ShortlistEntry back = Shortlists.entry(loaded.getGame(), rival.getId(), man.getId());
        assertNotNull(back);
        assertEquals("lancashire", back.getRegion());
        assertEquals(e.getListedBy(), back.getListedBy());
    }

    // ------------------------------------------------------------------------------------------ helpers

    private static RivalDesk.Row row(RivalDesk.View view, String ruleId) {
        for (RivalDesk.Row r : view.rows()) {
            if (ruleId.equals(r.ruleId())) {
                return r;
            }
        }
        throw new AssertionError("no row " + ruleId + " in " + view.rows());
    }

    /** a candidate of the pools no club has an entry for yet */
    private static Player freeMan() {
        for (com.rndmodgames.futtoboru.data.recruitment.Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && Shortlists.entry(g, rival.getId(), p.getId()) == null
                    && Shortlists.entry(g, mine.getId(), p.getId()) == null) {
                return p;
            }
        }
        throw new AssertionError("no free candidate");
    }
}
