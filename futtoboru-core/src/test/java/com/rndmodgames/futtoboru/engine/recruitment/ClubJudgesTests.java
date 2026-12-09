package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** SCT-03: an AI club judges men through its own judges' ranges, as the player does, never by the truth. */
@Tag("slow")
class ClubJudgesTests extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club ai;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (!Shortlists.isHuman(g, c) && StaffRoles.trainerOf(g, c) != null && c.getPlayers().size() > 11) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Player strangerTo(Club club) {
        ClubJudges judges = ClubJudges.of(g, club, root);
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p == null || p.getId() == null || p.getPerson() == null || Perception.isOwn(g, p)) {
                continue;
            }
            boolean unseen = true;
            for (Observers.Observer o : judges.observers()) {
                unseen &= judges.minutes(o, p) <= 0;
            }
            if (unseen) {
                return p;
            }
        }
        throw new AssertionError("no unseen candidate");
    }

    @Test
    void aManNobodyHasSeenIsAGambleNotHisTrueAbility() {
        Player p = strangerTo(ai);
        double unseen = (CandidateOpinions.UNSEEN_ABILITY - 3) / 20.0;
        assertEquals(unseen, ClubJudges.of(g, ai, root).ability(p), 1e-9);
        assertEquals(unseen, ClubJudges.of(g, ai, root).clubAbility(p), 1e-9);
    }

    @Test
    void theTrainersTripGivesHisOwnEstimateTheSameEveryTime() {
        Player p = strangerTo(ai);
        Observers.Observer trainer = null;
        for (Observers.Observer o : ClubJudges.of(g, ai, root).observers()) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
            }
        }
        assertNotNull(trainer);
        Perception.watch(g, trainer.key(), p, WatchTrips.MINUTES);
        ClubJudges judges = ClubJudges.of(g, ai, root);
        assertTrue(judges.hasSeen(trainer, p));
        double est = judges.ability(p);
        assertEquals(est, ClubJudges.of(g, ai, root).ability(p), 0.0, "the same named draws: the same estimate");
        assertTrue(est != (CandidateOpinions.UNSEEN_ABILITY - 3) / 20.0);
        // his estimate is his own ranges' centres, and each range holds the truth
        Map<Attr, Range> view = judges.view(p, true);
        for (Map.Entry<Attr, Range> e : view.entrySet()) {
            Float truth = e.getKey().of(p);
            if (truth != null) {
                assertTrue(e.getValue().contains(truth), e.getKey() + " " + e.getValue() + " truth " + truth);
            }
        }
        assertEquals(ClubJudges.ability(view, p), est, 0.0);
    }

    @Test
    void ownMenAreSeenAtPracticeAndSomeAreMisjudged() {
        ClubJudges judges = ClubJudges.of(g, ai, root);
        boolean misjudged = false;
        for (Player p : ai.getPlayers()) {
            double est = judges.clubAbility(p);
            assertTrue(est != (CandidateOpinions.UNSEEN_ABILITY - 3) / 20.0 || p.getId() == null,
                    "an own man is seen at practice");
            misjudged |= Math.abs(est - ContractTerms.ability(p)) > 0.01;
        }
        assertTrue(misjudged, "the committee reads its men through ranges, not the truth");
    }

    @Test
    void thePlayersClubSeesTheSameRangesAsThePerceptionCard() {
        Club mine = g.getCurrentClub();
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p == null || p.getId() == null || p.getPerson() == null || Perception.isOwn(g, p)) {
                continue;
            }
            Map<Attr, Range> card = Perception.report(g, p, c, root).consensus();
            Map<Attr, Range> judged = ClubJudges.of(g, mine, root).view(p, false);
            for (Attr a : Perception.ATTRIBUTES) {
                assertEquals(card.get(a).toString(), judged.get(a).toString(), a.id());
            }
            return;
        }
        assertFalse(true, "no candidate");
    }
}
