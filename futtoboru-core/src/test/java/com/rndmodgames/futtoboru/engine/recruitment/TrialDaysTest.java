package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneResult;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * R-06b: a trial day on our ground: the drills run headless when it is held, the judges there see the man, the
 * trainer writes his report, the same scenes replay for the viewer the same day (watching = skipping), once a week,
 * never on a match day, and the day is kept in the save.
 */
@Tag("slow")
class TrialDaysTest extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

    private static Player stranger(SaveGame g) {
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)) {
                return p;
            }
        }
        throw new AssertionError("no candidate");
    }

    @Test
    void aTrialDayShowsTheManToTheJudgesAndWritesTheReport() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        Player man = stranger(g);
        LocalDateTime today = g.getGameDate();
        RandomSource root = RandomSource.seeded(42L);
        assertNull(TrialDays.whyNot(g, mine, man, today));
        int letters = g.getAllMessages().size();

        TrialDays.Session s = TrialDays.hold(g, mine, man, today, root);

        assertNotNull(s);
        assertEquals(TrialDays.drillsFor(man).size(), s.results().size());
        TrialDay day = s.day();
        assertEquals(1, g.getTrialDays().size());
        assertFalse(day.getObservers().isEmpty(), "the secretary, the trainer or the committee were there");
        assertTrue(day.getMinutes() > 0);
        for (String key : day.getObservers()) {
            assertTrue(g.knowledgeOf(key, man.getId(), false).getMinutes() >= day.getMinutes(), key);
        }
        assertEquals(s.scenes().size(), day.getReport().size(), "one report line per drill");
        assertEquals(letters + 1, g.getAllMessages().size(), "the trainer's letter");
        assertEquals(TrialDays.MSG_TRIAL_DAY, g.getAllMessages().get(g.getAllMessages().size() - 1).getMessageType());
        assertEquals("trialday_recent", TrialDays.whyNot(g, mine, man, today.plusDays(3)));
        assertNull(TrialDays.whyNot(g, mine, man, today.plusDays(TrialDays.GAP_DAYS)));
        assertEquals("trial_own_man", TrialDays.whyNot(g, mine, mine.getPlayers().get(0), today));
    }

    @Test
    void watchingTheDayAgainPlaysTheSameScenes() {
        SaveGame g = newGame(1889L);
        Club mine = g.getCurrentClub();
        Player man = stranger(g);
        LocalDateTime today = g.getGameDate();
        TrialDays.Session held = TrialDays.hold(g, mine, man, today, RandomSource.seeded(7L));
        assertTrue(TrialDays.canWatch(held.day(), today));
        assertFalse(TrialDays.canWatch(held.day(), today.plusDays(1)), "only the same day: the men change");

        TrialDays.Session again = TrialDays.replay(g, held.day(), today);
        assertNotNull(again);
        assertEquals(held.scenes(), again.scenes());
        for (int i = 0; i < again.scenes().size(); i++) {
            SceneInput in = again.scenes().get(i);
            TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(7L));
            while (!live.finished()) {
                live.tick();
            }
            SceneResult watched = live.result();
            assertEquals(held.results().get(i).finalStateHash(), watched.finalStateHash(), in.type().name());
            assertEquals(held.results().get(i).measures(), watched.measures(), in.type().name());
        }
    }

    @Test
    void noTrialDayOnAMatchDayAndTheDayIsSaved() {
        SaveGame g = newGame(1890L);
        Club mine = g.getCurrentClub();
        Player man = stranger(g);
        LocalDateTime today = g.getGameDate();
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(mine.getId());
        m.setMatchDateTime(today.plusDays(1));
        mine.getScheduledMatches().add(m);
        assertEquals("trialday_matchday", TrialDays.whyNot(g, mine, man, today.plusDays(1)));
        assertNull(TrialDays.hold(g, mine, man, today.plusDays(1), RandomSource.seeded(1L)));

        assertNotNull(TrialDays.hold(g, mine, man, today, RandomSource.seeded(1L)));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "R-06", LocalDateTime.of(2026, 12, 3, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        TrialDay back = loaded.getGame().getTrialDays().get(0);
        TrialDay was = g.getTrialDays().get(0);
        assertEquals(was.getSession(), back.getSession());
        assertEquals(was.getScenes(), back.getScenes());
        assertEquals(was.getReport(), back.getReport());
        assertEquals(was.getMinutes(), back.getMinutes());
    }

    @Test
    void anAiClubHoldsATrialDayForAManFromItsRegion() {
        SaveGame g = newGame(1891L);
        RandomSource root = RandomSource.seeded(3L);
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(g)) {
            if (Shortlists.isHuman(g, c) || StaffRoles.trainerOf(g, c) == null) {
                continue;
            }
            String region = CandidatePools.regionOf(c).dataId();
            for (Candidate cand : CandidatePools.inRegion(g, region)) {
                Player p = cand.getPlayer();
                if (p == null || p.getId() == null || Perception.isOwn(g, p)
                        || !region.equals(TrialDays.regionOf(g, p))) {
                    continue;
                }
                ClubJudges judges = ClubJudges.of(g, c, root);
                assertTrue(TrialDays.aiDay(g, c, p, g.getGameDate(), root, judges), c.getName());
                assertNotNull(TrialDays.latest(g, c.getId(), p.getId()));
                assertFalse(TrialDays.aiDay(g, c, p, g.getGameDate(), root, ClubJudges.of(g, c, root)),
                        "the trainer has seen him now");
                return;
            }
        }
        throw new AssertionError("no AI club with a trainer and a man of its region");
    }
}
