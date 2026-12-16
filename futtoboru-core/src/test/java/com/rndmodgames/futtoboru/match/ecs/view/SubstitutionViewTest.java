package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-SUBS, headless: no bench before the era allows substitutes; a bench in 1965 with the named men on it; a
 * substitution the engine records is walked off and on at the tick it is logged, with its caption; afterwards the
 * replaced man is on the bench and off the pitch; and the sim is untouched.
 */
@Tag("slow") // D111: 2.8 s, over the 2 s of a per-merge test
class SubstitutionViewTest {

    private static final int HURT_SLOT = 4;
    private static final Map<String, String> WORDS = Map.of(SubstitutionLife.KEY_NAMED,
            "Substitution: {0} on for {1}", SubstitutionLife.KEY_ON_UNNAMED, "Substitution: a substitute on for {0}",
            SubstitutionLife.KEY_BARE, "Substitution");

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    private static String words(String key) {
        return WORDS.getOrDefault(key, key);
    }

    private static RulesProfile rules1965() {
        LocalDate day = LocalDate.of(1965, 9, 4);
        return RulesProfile.fromEra(EraProfile.loadDefault().scoped(day, "england", "football-league", null), 1965);
    }

    private static final class Fixture {
        final EcsMatchEngine.Live live;
        final MatchWorld world;
        final MatchViewer viewer;
        final PlayStateComponent play;
        boolean hurt;

        Fixture(RulesProfile rules, boolean bench) {
            PhysicsParams p = new PhysicsParams();
            p.rules = rules;
            List<AthleteInputs> men = bench ? List.of(AthleteInputs.stub(Position.HALF_BACK)) : List.of();
            live = new EcsMatchEngine(p).start(new EcsMatchInput("view-subs",
                    new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1,
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(men), TeamStyle.DRIBBLING),
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING)),
                    RandomSource.seeded(1965L).fork("match:sub05b"));
            world = live.world();
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            viewer = new MatchViewer(world, frame, new ViewerClock(world.tickSeconds(), 16, 60, 1.0, () -> 0L),
                    live::tick);
            viewer.view().viewCamera().resize(1280, 720);
            viewer.setEventLog(live.events());
            viewer.view().setVoiceWords(SubstitutionViewTest::words);
            viewer.view().setNames(new ActorLabels.Names() {
                public String surname(int team, int slot) {
                    return "Jones" + slot;
                }

                public String position(int team, int slot) {
                    return null;
                }

                @Override
                public String benchSurname(int team, int place) {
                    return "Smith" + place;
                }
            });
            PlayStateComponent found = null;
            for (Entity e : world.engine().getEntities()) {
                if (e.getComponent(PlayStateComponent.class) != null) {
                    found = e.getComponent(PlayStateComponent.class);
                }
            }
            play = found;
        }

        /** One frame; carries home's half-back off the field once the ball is in play (so a substitute comes on). */
        void frame(boolean injure) {
            if (injure && !hurt && live.ticksDone() >= 100 && play.inPlay()) {
                for (Entity e : world.engine().getEntities()) {
                    BodyComponent b = e.getComponent(BodyComponent.class);
                    if (b != null && b.team == Team.HOME && b.slot == HURT_SLOT) {
                        e.getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                    }
                }
                hurt = true;
            }
            viewer.frame(1.0 / 60);
        }

        int count(int kind) {
            ActorPass actors = world.engine().getSystem(ActorPass.class);
            int n = 0;
            for (int i = 0; i < actors.size(); i++) {
                n += actors.kindAt(i) == kind ? 1 : 0;
            }
            return n;
        }
    }

    @Test
    void thereIsNoBenchBeforeSubstitutesAreAllowed() {
        Fixture f = new Fixture(RulesProfile.season1888(), true); // even a sheet that names a man: the era says no
        ArtGuard.forbid(true);
        for (int i = 0; i < 60; i++) {
            f.frame(false);
        }
        assertFalse(f.viewer.view().subs().hasBench());
        assertEquals(0, f.count(ActorPass.BENCH));
        assertEquals(0, f.count(ActorPass.SUB));
        Fixture none = new Fixture(RulesProfile.season1888(), false);
        none.frame(false);
        assertEquals(0, none.count(ActorPass.BENCH));
    }

    @Test
    void thereIsABenchIn1965WithTheNamedMenOnIt() {
        Fixture f = new Fixture(rules1965(), true);
        ArtGuard.forbid(true);
        f.frame(false);
        SubstitutionLife subs = f.viewer.view().subs();
        assertTrue(subs.hasBench());
        assertEquals(1, subs.places(0));
        assertEquals(0, subs.places(1), "the away side named nobody: no bench for it");
        assertEquals(2, f.count(ActorPass.BENCH), "the board and the front of the home bench");
        assertEquals(1, f.count(ActorPass.SUB), "the one named man sitting on it");
        List<SubstitutionLife.Figure> men = subs.figures(f.viewer.view().viewSeconds());
        assertEquals(1, men.size());
        assertTrue(men.get(0).seated && men.get(0).sitter);
        double hw = f.viewer.view().pitch().halfWidth();
        assertTrue(men.get(0).y < -hw, "on the near touchline, off the pitch");
        assertTrue(men.get(0).x < 0, "the home bench west of the halfway line");
    }

    @Test
    void aRecordedSubstitutionIsWalkedOffAndOnAtItsTickWithItsCaption() {
        Fixture f = new Fixture(rules1965(), true);
        ArtGuard.forbid(true);
        SubstitutionLife subs = f.viewer.view().subs();
        LabelPass labels = f.world.engine().getSystem(LabelPass.class);
        long before = -1;
        int guard = 0;
        while (subs.changes() == 0 && guard++ < 20_000) {
            before = f.viewer.view().tick();
            f.frame(true);
        }
        assertEquals(1, subs.changes(), "the substitution was shown");
        MatchEventLog log = f.live.events();
        long logged = -1;
        for (int i = 0; i < log.size(); i++) {
            if (log.type(i) == MatchEventType.SUBSTITUTION) {
                logged = log.tick(i);
            }
        }
        assertTrue(logged > before && logged <= f.viewer.view().tick(),
                "shown on the frame that ran the logged tick " + logged + ": frame ticks " + before + ".."
                        + f.viewer.view().tick());
        assertEquals("Substitution: Smith0 on for Jones" + HURT_SLOT, labels.substitutionCaption());
        double start = f.viewer.view().viewSeconds();
        double hw = f.viewer.view().pitch().halfWidth();
        // at the start: the replaced man walks off from where he stood, the substitute walks on from the bench
        SubstitutionLife.Figure off = null;
        SubstitutionLife.Figure on = null;
        for (SubstitutionLife.Figure x : subs.figures(start)) {
            off = !x.seated && !x.comingOn ? x : off;
            on = x.comingOn ? x : on;
        }
        assertNotNull(off, "the replaced man walks off");
        assertNotNull(on, "the substitute walks on");
        assertTrue(Math.hypot(off.x, Math.abs(off.y) - hw) > 0.5,
                "off from where he stood, not from the halfway touchline the engine put the body on: " + off.x + "," + off.y);
        assertTrue(on.y < -hw, "on from the bench");
        assertTrue(subs.hides(0, HURT_SLOT, start + 0.1), "the body the engine moved is not drawn meanwhile");
        // a second on, the men are between the bench and the field
        for (SubstitutionLife.Figure x : subs.figures(start + 1.0)) {
            if (!x.seated) {
                assertTrue(x.vx != 0 || x.vy != 0, "walking");
            }
        }
        // afterwards: the replaced man sits on the bench, off the pitch; the body is drawn again; the caption is gone
        double later = start + SubstitutionLife.CAPTION_S + 1;
        for (SubstitutionLife.Figure x : subs.figures(later)) {
            assertTrue(x.seated, "everybody beside the pitch sits");
            assertTrue(x.y < -hw, "off the pitch: " + x.y);
        }
        assertFalse(subs.hides(0, HURT_SLOT, later));
        assertNull(subs.caption(later, SubstitutionViewTest::words));
        assertEquals(1, subs.figures(later).size(), "the replaced man took the seat the substitute left");
    }

    @Test
    void theViewNeverTouchesTheSimulation() {
        Fixture viewed = new Fixture(rules1965(), true);
        ArtGuard.forbid(true);
        while (viewed.live.ticksDone() < 400) {
            viewed.frame(false);
        }
        Fixture headless = new Fixture(rules1965(), true);
        while (headless.live.ticksDone() < viewed.live.ticksDone()) {
            headless.live.tick();
        }
        assertEquals(headless.world.stateHash(), viewed.world.stateHash());
    }

    @Test
    void captionFallsBackWhenTheBenchNamesAreUnknown() {
        SubstitutionLife life = new SubstitutionLife();
        MatchEventLog log = new MatchEventLog(30, 45, 0, 0);
        log.add(10, MatchEventType.SUBSTITUTION, 0, MatchEvent.ref(0, 3), -1, 0, 34, 0);
        life.setEventLog(log);
        life.addBench(0, 0, 40, false);
        life.read(9, 0, null);
        assertEquals(0, life.changes(), "not before its tick");
        life.read(10, 2.0, new ActorLabels.Names() {
            public String surname(int team, int slot) {
                return "Jones";
            }

            public String position(int team, int slot) {
                return null;
            }
        });
        assertEquals(1, life.changes());
        assertEquals("Substitution: a substitute on for Jones", life.caption(2.5, SubstitutionViewTest::words));
        assertNull(life.caption(2.0 + SubstitutionLife.CAPTION_S, SubstitutionViewTest::words));
        assertEquals(1f, life.captionAlpha(2.5), 1e-6);
        assertEquals(0f, life.captionAlpha(2.0 + SubstitutionLife.CAPTION_S), 1e-6);
        assertEquals(2, life.figures(30).size());
    }

    @Test
    void theSameLogWalksTheSameWay() {
        double[] a = walkAt(1.2);
        double[] b = walkAt(1.2);
        assertEquals(a[0], b[0], 0);
        assertEquals(a[1], b[1], 0);
    }

    private static double[] walkAt(double seconds) {
        SubstitutionLife life = new SubstitutionLife();
        life.setPitch(52.5, 34);
        MatchEventLog log = new MatchEventLog(30, 45, 0, 0);
        log.add(5, MatchEventType.SUBSTITUTION, 1, MatchEvent.ref(1, 6), -1, 0, 34, 0);
        life.setEventLog(log);
        life.addBench(1, 0, 50, false);
        life.note(1, 6, 10, 5);
        life.read(5, 1.0, null);
        List<SubstitutionLife.Figure> walkers = life.figures(1.0 + seconds);
        SubstitutionLife.Figure w = walkers.stream().filter(x -> !x.seated).findFirst().orElseThrow();
        return new double[] { w.x, w.y };
    }
}
