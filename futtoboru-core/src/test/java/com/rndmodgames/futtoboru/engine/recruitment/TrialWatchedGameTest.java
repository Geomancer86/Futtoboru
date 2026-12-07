package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Knowledge;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;
import com.rndmodgames.futtoboru.match.watch.ScenePlaylist;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FU-PRACTICEWATCH: a practice game held to be watched is the PRACTICE_GAME scene (3 v 3 on the club's men and the
 * trialist), its report and the observers' focus come from the scene; the same seed gives the same game and the replay is
 * that game; the unwatched game stays the cheap resolver.
 */
@Tag("slow")
class TrialWatchedGameTest extends BaseTest {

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
                p.setPosition(Position.CENTRE_FORWARD);
                return p;
            }
        }
        throw new AssertionError("no candidate");
    }

    private static TrialDays.Session watched(long seed, long stream) {
        SaveGame g = newGame(seed);
        return TrialDays.hold(g, g.getCurrentClub(), stranger(g), g.getGameDate(), RandomSource.seeded(stream),
                TrialDays.Kind.GAME, true);
    }

    @Test
    void aWatchedGameGivesAReportAndTheGameFocus() {
        SaveGame g = newGame(1888L);
        Player man = stranger(g);
        LocalDateTime today = g.getGameDate();
        TrialDays.Session s = TrialDays.hold(g, g.getCurrentClub(), man, today, RandomSource.seeded(3L),
                TrialDays.Kind.GAME, true);

        assertNotNull(s);
        assertTrue(s.day().isGame());
        assertEquals(List.of("PRACTICE_GAME"), s.day().getScenes());
        assertEquals(1, s.scenes().size());
        assertEquals(SceneType.PRACTICE_GAME, s.scenes().get(0).type());
        assertEquals(6, s.scenes().get(0).participants().size(), "three a side: the trialist and five of ours");
        assertTrue(TrialDays.canWatch(s.day(), today), "the same day it can be watched, and again");
        assertTrue(s.day().getReport().size() >= 3, s.day().getReport().toString());
        assertEquals(PracticeGame.MINUTES, s.day().getMinutes());
        Knowledge k = g.knowledgeOf(s.day().getObservers().get(0), man.getId(), false);
        assertTrue(k.focusMinutes("perception") > 0, "the game shows how he reads play");
        assertEquals(0f, k.focusMinutes("speed"), "pace is for the drills");
        assertTrue(g.getAllMessages().get(g.getAllMessages().size() - 1).getPlainTextMessage()
                .contains("practice game"), "the letter says which kind of day it was");
    }

    @Test
    void theSameSeedGivesTheSameSceneAndReport() {
        TrialDays.Session a = watched(1889L, 11L);
        TrialDays.Session b = watched(1889L, 11L);
        assertEquals(a.results().get(0).finalStateHash(), b.results().get(0).finalStateHash());
        assertEquals(a.day().getReport(), b.day().getReport());
        assertEquals(30 * 60 * 30, a.results().get(0).ticks(), "two halves of fifteen minutes, as the cheap game's 30");
    }

    @Test
    void watchingIsTheGameThatWasJudged() {
        SaveGame g = newGame(1890L);
        Player man = stranger(g);
        LocalDateTime today = g.getGameDate();
        RandomSource root = RandomSource.seeded(5L);
        TrialDays.Session held = TrialDays.hold(g, g.getCurrentClub(), man, today, root, TrialDays.Kind.GAME, true);
        TrialDays.Session again = TrialDays.replay(g, held.day(), today);
        assertNotNull(again);
        SceneInput in = again.scenes().get(0);
        assertEquals(held.scenes().get(0).forkName(), in.forkName());
        ScenePlaylist list = new ScenePlaylist(again, RandomSource.seeded(5L));
        assertEquals(man.getPerson().getLastname(), list.surname(1, 0), "the trialist stands first on his side");
        list.skipAll();
        assertTrue(list.finished());
        assertEquals(held.results().get(0).finalStateHash(), list.live().result().finalStateHash());
        assertEquals(held.day().getReport(), list.lines(), "the whole report once the game is over");
        assertEquals(held.day().getReport(),
                TrialDays.gameReport(man, PracticeGame.read(list.live().result())), "the report is the scene's reading");
    }

    @Test
    void theUnwatchedGameIsTheCheapResolverUnchanged() {
        SaveGame a = newGame(1891L);
        SaveGame b = newGame(1891L);
        TrialDays.Session plain = TrialDays.hold(a, a.getCurrentClub(), stranger(a), a.getGameDate(),
                RandomSource.seeded(7L), TrialDays.Kind.GAME);
        TrialDays.Session flagged = TrialDays.hold(b, b.getCurrentClub(), stranger(b), b.getGameDate(),
                RandomSource.seeded(7L), TrialDays.Kind.GAME, false);
        assertTrue(plain.day().getScenes().isEmpty());
        assertTrue(plain.scenes().isEmpty());
        assertFalse(TrialDays.canWatch(plain.day(), a.getGameDate()));
        assertEquals(plain.day().getReport(), flagged.day().getReport());
    }

    @Test
    void readingTheSceneKeepsItsCountsConsistent() {
        TrialDays.Session s = watched(1892L, 13L);
        PracticeGame.Result r = PracticeGame.read(s.results().get(0));
        assertTrue(r.passesOk() <= r.passes(), r.toString());
        assertTrue(r.duelsWon() <= r.duels() && r.reads() <= r.involved(), r.toString());
        assertTrue(r.ourGoals() >= r.goals(), r.toString());
        assertTrue(r.involved() >= r.passes() + r.shots(), r.toString());
    }
}
