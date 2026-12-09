package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Lineup;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ENG-NVN: the engine plays n a side. Small lineups are well formed; 3 v 3, 5 v 5 and 7 v 6 (one side without a
 * keeper) play ten minutes deterministically, with no exception, both sides playing the ball, every man on the pitch.
 */
@Tag("slow")
class SmallSidedMatchTest {

    static final UniformPitch DRY = new UniformPitch(Surface.DRY, PitchConditions.DRY);

    @Test
    void smallLineupsAreWellFormed() {
        assertSame(Lineup.of(Shape.TWO_THREE_FIVE), Lineup.small(11, true), "eleven with a keeper is the 2-3-5");
        for (int n = Lineup.MIN_SIZE; n <= Lineup.MAX_SIZE; n++) {
            for (boolean keeper : new boolean[] { true, false }) {
                Lineup l = Lineup.small(n, keeper);
                assertEquals(n, l.size());
                assertEquals(keeper, l.keeper());
                assertEquals(keeper, l.slot(0).position() == Position.GOALKEEPER);
                if (n > 1 || !keeper) {
                    assertEquals(Position.Line.FORWARD, l.slot(l.kickerSlot()).position().getLine(),
                            n + (keeper ? "+k" : "") + ": a forward kicks off");
                }
                for (int s = 0; s < n; s++) {
                    assertTrue(Math.abs(l.slot(s).lateral()) <= 1 && l.slot(s).depth() > 0 && l.slot(s).depth() <= 1);
                }
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Lineup.small(0, true));
        assertThrows(IllegalArgumentException.class, () -> Lineup.small(12, false));
    }

    @Test
    void threeAside() {
        playsTenMinutes(TeamSheet.stubSmall(3, true), TeamSheet.stubSmall(3, true), "nvn:3v3");
    }

    @Test
    void fiveAside() {
        playsTenMinutes(TeamSheet.stubSmall(5, true), TeamSheet.stubSmall(5, true), "nvn:5v5");
    }

    @Test
    void sevenVersusSixWithoutAKeeper() {
        playsTenMinutes(TeamSheet.stubSmall(7, true), TeamSheet.stubSmall(6, false), "nvn:7v6");
    }

    private static void playsTenMinutes(TeamSheet home, TeamSheet away, String key) {
        EcsMatchInput in = new EcsMatchInput(key, DRY, 0.0, 5, new EcsMatchInput.Side(home, TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(away, TeamStyle.COMBINATION));
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live live = engine.start(in, RandomSource.seeded(1889L));
        int bodies = 0;
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(BodyComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            TeamSheet sheet = b.team == Team.HOME ? home : away;
            assertEquals(sheet.lineup().keeper() && b.slot == 0, e.getComponent(AthleteComponent.class).isKeeper(),
                    key + ": only a keeper's slot keeps goal");
            bodies++;
        }
        assertEquals(home.size() + away.size(), bodies, key + ": one body per man");
        while (!live.finished()) {
            live.tick();
        }
        EcsMatchResult a = live.result();
        EcsMatchResult b = engine.play(in, RandomSource.seeded(1889L));
        assertEquals(a.finalStateHash(), b.finalStateHash(), key + ": deterministic");
        assertEquals(10 * 60 * 30, a.ticks(), key);
        assertTrue(a.ballActions() >= 40, key + ": the ball is played (" + a.ballActions() + " actions)");

        MatchEventLog log = a.events();
        boolean[] touched = new boolean[2];
        for (int i = 0; i < log.size(); i++) {
            MatchEvent ev = log.get(i);
            Team t = MatchEvent.refTeam(ev.actor());
            if (t != null) {
                touched[t.ordinal()] = true;
                int slot = MatchEvent.refSlot(ev.actor());
                assertTrue(slot < (t == Team.HOME ? home.size() : away.size()), key + ": actor slot " + slot);
            }
        }
        assertFalse(log.size() == 0, key + ": events");
        assertTrue(touched[0] && touched[1], key + ": both sides play the ball");

        double hl = 60, hw = 40;
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(BodyComponent.class))) {
            BodyComponent body = e.getComponent(BodyComponent.class);
            assertTrue(Double.isFinite(body.x) && Double.isFinite(body.y), key);
            assertTrue(Math.abs(body.x) < hl + 10 && Math.abs(body.y) < hw + 10,
                    key + ": on the ground " + body.x + "," + body.y);
        }
    }
}
