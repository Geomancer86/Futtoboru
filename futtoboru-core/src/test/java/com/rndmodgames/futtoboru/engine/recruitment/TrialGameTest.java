package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Knowledge;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TS-01: a trial day is drills or a practice game; each shows its own attributes, the report and the letter say which
 * day it was, the AI picks by position, and the same seed gives the same report.
 */
@Tag("slow")
class TrialGameTest extends BaseTest {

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
    void eachChoiceRevealsItsOwnAttributes() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        Player man = stranger(g);
        man.setPosition(Position.CENTRE_FORWARD);
        LocalDateTime today = g.getGameDate();

        TrialDays.Session s = TrialDays.hold(g, mine, man, today, RandomSource.seeded(3L), TrialDays.Kind.GAME);

        assertNotNull(s);
        TrialDay day = s.day();
        assertTrue(day.isGame());
        assertTrue(day.getScenes().isEmpty(), "a game has no drill scenes");
        assertFalse(TrialDays.canWatch(day, today));
        assertTrue(day.getReport().size() >= 3);
        String last = g.getAllMessages().get(g.getAllMessages().size() - 1).getPlainTextMessage();
        assertTrue(last.contains("practice game"), "the letter says which kind of day it was");
        String key = day.getObservers().get(0);
        Knowledge k = g.knowledgeOf(key, man.getId(), false);
        assertTrue(k.focusMinutes("perception") > 0, "the game shows how he reads play");
        assertEquals(0f, k.focusMinutes("speed"), "pace is for the drills");

        SaveGame d = newGame(1888L);
        Player man2 = stranger(d);
        man2.setPosition(Position.CENTRE_FORWARD);
        TrialDays.Session drills = TrialDays.hold(d, d.getCurrentClub(), man2, d.getGameDate(), RandomSource.seeded(3L),
                TrialDays.Kind.DRILLS);
        Knowledge kd = d.knowledgeOf(drills.day().getObservers().get(0), man2.getId(), false);
        assertTrue(kd.focusMinutes("speed") > 0, "the drills show his pace");
        assertEquals(0f, kd.focusMinutes("perception"), "reading play is for the game");
        assertFalse(drills.day().isGame());
    }

    @Test
    void theSameSeedGivesTheSameReport() {
        SaveGame a = newGame(1889L);
        SaveGame b = newGame(1889L);
        Player ma = stranger(a);
        Player mb = stranger(b);
        TrialDay da = TrialDays.hold(a, a.getCurrentClub(), ma, a.getGameDate(), RandomSource.seeded(11L),
                TrialDays.Kind.GAME).day();
        TrialDay db = TrialDays.hold(b, b.getCurrentClub(), mb, b.getGameDate(), RandomSource.seeded(11L),
                TrialDays.Kind.GAME).day();
        assertEquals(da.getReport(), db.getReport());
    }

    @Test
    void theAiPicksByPosition() {
        Player man = new Player();
        man.setPosition(Position.GOALKEEPER);
        assertEquals(TrialDays.Kind.DRILLS, TrialDays.preferred(man));
        man.setPosition(Position.FULL_BACK);
        assertEquals(TrialDays.Kind.DRILLS, TrialDays.preferred(man));
        man.setPosition(Position.HALF_BACK);
        assertEquals(TrialDays.Kind.GAME, TrialDays.preferred(man));
        man.setPosition(Position.CENTRE_FORWARD);
        assertEquals(TrialDays.Kind.GAME, TrialDays.preferred(man));

        // and the AI club's day follows it, with the same perception gain
        SaveGame g = newGame(1890L);
        Club ai = null;
        Player cand = null;
        for (Club c : g.getAllClubs()) {
            if (c == g.getCurrentClub() || CandidatePools.regionOf(c) == null) {
                continue;
            }
            for (Candidate cd : CandidatePools.inRegion(g, CandidatePools.regionOf(c).dataId())) {
                if (cd.getPlayer() != null && cd.getPlayer().getId() != null && cd.getPlayer().getPerson() != null) {
                    ai = c;
                    cand = cd.getPlayer();
                    break;
                }
            }
            if (cand != null) {
                break;
            }
        }
        assertNotNull(cand, "a candidate near an AI club");
        RandomSource root = RandomSource.seeded(5L);
        cand.setPosition(Position.CENTRE_FORWARD);
        LocalDateTime now = g.getGameDate();
        assertTrue(TrialDays.aiDay(g, ai, cand, now, root, ClubJudges.of(g, ai, root)));
        assertTrue(TrialDays.latest(g, ai.getId(), cand.getId()).isGame(), "a forward gets a game");
        cand.setPosition(Position.FULL_BACK);
        now = now.plusDays(TrialDays.GAP_DAYS + 1);
        assertTrue(TrialDays.aiDay(g, ai, cand, now, root, ClubJudges.of(g, ai, root)));
        assertFalse(TrialDays.latest(g, ai.getId(), cand.getId()).isGame(), "a back gets drills");
    }
}
