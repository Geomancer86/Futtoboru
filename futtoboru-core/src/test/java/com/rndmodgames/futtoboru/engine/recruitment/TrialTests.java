package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** SCT-02: a trial in a practice match: the offer needs a near friendly, the judges there see him, he gets a mark. */
@Tag("slow")
class TrialTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

    private static Player stranger(SaveGame g, int skip) {
        int n = 0;
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p) && n++ >= skip) {
                return p;
            }
        }
        throw new AssertionError("no candidate");
    }

    private static Club other(SaveGame g, Club club) {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(club.getId())) {
                return c;
            }
        }
        throw new AssertionError("no other club");
    }

    private static Match friendly(SaveGame g, Club home, Club away, int inDays) {
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(g.getGameDate().plusDays(inDays));
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void theOfferNeedsAFriendlyInTheNextTwoWeeks() {
        SaveGame g = newGame(2001L);
        Club mine = g.getCurrentClub();
        Player a = stranger(g, 0);
        Player b = stranger(g, 1);
        LocalDateTime now = g.getGameDate();
        for (Match m : List.copyOf(mine.getScheduledMatches())) {
            if (m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH) {
                mine.getScheduledMatches().remove(m);
            }
        }
        assertNull(Trials.offer(g, mine, a, now), "no friendly");
        friendly(g, mine, other(g, mine), Trials.WINDOW_DAYS + 5);
        assertNull(Trials.offer(g, mine, a, now), "too far off");
        Match near = friendly(g, mine, other(g, mine), 3);
        Trial t = Trials.offer(g, mine, a, now);
        assertNotNull(t);
        assertEquals(near.getId(), t.getMatchId());
        assertNull(Trials.offer(g, mine, a, now), "already asked");
        assertNull(Trials.offer(g, mine, b, now), "the match has its trialist");
    }

    @Test
    void theJudgesThereHaveSeenNinetyMinutesAndHeGetsAMarkInWords() {
        SaveGame g = newGame(2002L);
        Club mine = g.getCurrentClub();
        RandomSource root = application.random();
        Player p = stranger(g, 0);
        Match m = friendly(g, mine, other(g, mine), 2);
        Trial t = Trials.offer(g, mine, p, g.getGameDate());
        assertNotNull(t);
        Observers.Observer trainer = WatchTrips.watchers(g, mine, root).get(0);
        assertFalse(WatchTrips.hasSeen(g, trainer, p));
        long letters = g.getAllMessages().stream().filter(x -> Trials.MSG_TRIAL.equals(x.getMessageType())).count();

        m.setIsPlayed(true);
        Trials.afterMatch(g, m, root);
        assertTrue(t.isPlayed());
        assertTrue(t.getMarkTenths() >= 10 && t.getMarkTenths() <= 100, "a mark: " + t.getMarkTenths());
        assertTrue(WatchTrips.hasSeen(g, trainer, p), "the trainer saw ninety minutes");
        for (Observers.Observer o : Observers.committee(mine)) {
            assertTrue(WatchTrips.hasSeen(g, o, p), "the committee at home saw him: " + o.key());
        }
        assertEquals(letters + 1, g.getAllMessages().stream()
                .filter(x -> Trials.MSG_TRIAL.equals(x.getMessageType())).count(), "one letter with his mark");
        Trials.afterMatch(g, m, root);
        assertEquals(letters + 1, g.getAllMessages().stream()
                .filter(x -> Trials.MSG_TRIAL.equals(x.getMessageType())).count(), "not twice");

        // the mark is the same on the same stream
        assertEquals(t.getMarkTenths(), Trials.mark(p, m, root));
        assertEquals("trial_mark_1", Trials.wordsKey(30));
        assertEquals("trial_mark_3", Trials.wordsKey(60));
        assertEquals("trial_mark_5", Trials.wordsKey(90));
    }

    @Test
    void aTrialWhoseFriendlyWasCalledOffLapses() {
        SaveGame g = newGame(2003L);
        Club mine = g.getCurrentClub();
        Player p = stranger(g, 0);
        friendly(g, mine, other(g, mine), 2);
        Trial t = Trials.offer(g, mine, p, g.getGameDate());
        Trials.daily(g, g.getGameDate().plusDays(1));
        assertTrue(t.isOpen());
        Trials.daily(g, g.getGameDate().plusDays(5));
        assertEquals(Trial.LAPSED, t.getStatus());
    }

    @Test
    void anAiClubAsksItsFirstChoiceThroughTheSamePath() {
        SaveGame g = newGame(2004L);
        RandomSource root = application.random();
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (!Shortlists.isHuman(g, c) && StaffRoles.trainerOf(g, c) != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        Player p = stranger(g, 0);
        LocalDateTime now = g.getGameDate();
        for (Match m : List.copyOf(ai.getScheduledMatches())) {
            if (m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH) {
                ai.getScheduledMatches().remove(m);
            }
        }
        assertFalse(Trials.aiTrial(g, ai, p, now, root, ClubJudges.of(g, ai, root)), "no friendly: the trainer goes");
        Match m = friendly(g, ai, other(g, ai), 4);
        assertTrue(Trials.aiTrial(g, ai, p, now, root, ClubJudges.of(g, ai, root)));
        assertNotNull(Trials.open(g, ai.getId(), p.getId()));
        m.setIsPlayed(true);
        Trials.afterMatch(g, m, root);
        Observers.Observer trainer = WatchTrips.watchers(g, ai, root).get(0);
        assertTrue(ClubJudges.of(g, ai, root).hasSeen(trainer, p), "his judges have seen him: the offer may go");
        assertFalse(Trials.aiTrial(g, ai, p, now, root, ClubJudges.of(g, ai, root)));
    }

    @Test
    void aSaveCarriesTheTrialsAndAnOldSaveReadsEmpty() {
        SaveGame g = newGame(2005L);
        Club mine = g.getCurrentClub();
        Player p = stranger(g, 0);
        friendly(g, mine, other(g, mine), 3);
        assertNotNull(Trials.offer(g, mine, p, g.getGameDate()));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "SCT-02", LocalDateTime.of(2026, 12, 2, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(1, loaded.getGame().getTrials().size());
        assertTrue(loaded.getGame().getTrials().get(0).isOpen());
        assertEquals(List.of(), new SaveGame().getTrials());
    }
}
