package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ERA-25: the three later-era tactic steps the engine now plays, each effect shown in ECS play over paired seeded
 * matches of 1926-27 (the home side plays the step, the away side the default; the control is the same seeds with both
 * on the default), as TAC-03 does for the 1888 steps: the third back (the centre-half in the back line, the full backs
 * wider), the W-M (third back plus the inside forwards dropped), the free-kick specialist (the best free kicker takes
 * the free kicks). Also the era gates: before their seasons each step plays the default, on both engines.
 */
@Tag("slow")
class Era25TacticEffectTest {

    private static final int SEEDS = 4;
    private static final int HALF = 30;
    private static final int SEASON = 1926;
    /** The sheet place of the free-kick man (the left back, far from most free kicks). */
    private static final int KICKER_SLOT = 2;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    /** What the home side did: positions sampled in play, free-kick takers. */
    static final class Tally {
        double chSum, chN, fbWideSum, fbWideN, insideSum, insideN;
        double freeKicks, freeKicksByKicker;

        double centreHalf() {
            return chSum / chN;
        }

        double backsWidth() {
            return fbWideSum / fbWideN;
        }

        double insides() {
            return insideSum / insideN;
        }

        double kickerShare() {
            return freeKicksByKicker / Math.max(1, freeKicks);
        }
    }

    private static Tally control;

    @BeforeAll
    static void playControl() {
        control = play(tactic());
    }

    private static Tactic tactic(String... steps) {
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        for (String s : steps) {
            int colon = s.indexOf(':');
            t.setStep(s.substring(0, colon), s.substring(colon + 1));
        }
        return t;
    }

    private static TacticEffect compile(Tactic t, int season) {
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1926, 10, 2)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    /** Average men; the man in {@link #KICKER_SLOT} the best free kicker by far. */
    private static TeamSheet sheet(Shape shape) {
        TeamSheet stub = TeamSheet.stub(shape);
        List<AthleteInputs> men = new ArrayList<>(stub.players());
        AthleteInputs a = men.get(KICKER_SLOT);
        double[] tr = a.traits().toArray();
        for (int k = 0; k < Traits.NAMES.length; k++) {
            if (Traits.NAMES[k].equals("freeKicks")) {
                tr[k] = 22;
            }
        }
        men.set(KICKER_SLOT, new AthleteInputs(a.position(), a.speed(), a.acceleration(), a.dexterity(), a.stamina(),
                a.endurance(), a.strength(), a.age(), a.condition(), a.shinPads(), a.kicking(), a.technique(),
                a.heading(), a.handling(), a.dribbling(), a.tackling(), a.concentration(), Traits.of(tr)));
        return new TeamSheet(shape, men);
    }

    private static Tally play(Tactic home) {
        TacticEffect effect = compile(home, SEASON);
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home, effect, CAT);
        Shape shape = EcsMatchEngineAdapter.shapeOf(EcsMatchEngineAdapter.playedShape(home.getShape(), effect));
        Tally t = new Tally();
        for (int s = 0; s < SEEDS; s++) {
            String key = "era25-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(sheet(shape),
                    EcsMatchEngineAdapter.styleOf(home.legacyStyle()), List.of(), knobs);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            observe(engine().start(in, RandomSource.seeded(1926L + s).fork("match:" + key)), t);
        }
        return t;
    }

    private static void observe(EcsMatchEngine.Live live, Tally t) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        List<Entity> bodies = new ArrayList<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            bodies.add(e);
        }
        long lastRestart = Long.MIN_VALUE;
        while (!live.finished()) {
            live.tick();
            if (play.stopped() && play.restartTeam() == Team.HOME && play.restartType() == RestartType.FREE_KICK
                    && play.readyTick != lastRestart && home.takerForRestart == play.readyTick
                    && home.restartTaker >= 0) {
                lastRestart = play.readyTick;
                t.freeKicks++;
                if (home.restartTaker == KICKER_SLOT) {
                    t.freeKicksByKicker++;
                }
            }
            if (live.ticksDone() % 15 != 0 || !play.inPlay()) {
                continue;
            }
            boolean defending = ballE.getComponent(PossessionComponent.class).lastTouchTeam == 1;
            int s = home.attackSign;
            for (Entity e : bodies) {
                BodyComponent b = e.getComponent(BodyComponent.class);
                if (b.team != Team.HOME) {
                    continue;
                }
                int slot = home.slotOf[b.slot];
                if (slot < 0) {
                    continue;
                }
                Shape.Slot sl = home.slot(slot);
                double fwdX = s * b.x;
                if (sl.position() == Position.HALF_BACK && Math.abs(sl.lateral()) < 0.15) {
                    t.chSum += fwdX;
                    t.chN++;
                }
                if (sl.position() == Position.FULL_BACK && defending) {
                    t.fbWideSum += Math.abs(b.y);
                    t.fbWideN++;
                }
                if ((sl.position() == Position.INSIDE_RIGHT || sl.position() == Position.INSIDE_LEFT) && !defending) {
                    t.insideSum += fwdX;
                    t.insideN++;
                }
            }
        }
    }

    private static void more(String what, double tactic, double ctl) {
        System.out.println(String.format(Locale.ROOT, "ERA-25 effect %-40s %10.3f vs default %10.3f", what, tactic, ctl));
        assertTrue(tactic > ctl, what + ": " + tactic + " vs default " + ctl);
    }

    private static void less(String what, double tactic, double ctl) {
        System.out.println(String.format(Locale.ROOT, "ERA-25 effect %-40s %10.3f vs default %10.3f", what, tactic, ctl));
        assertTrue(tactic < ctl, what + ": " + tactic + " vs default " + ctl);
    }

    @Test
    void thirdBackDropsTheCentreHalfIntoTheBackLine() {
        Tally t = play(tactic("centreHalf:thirdBack"));
        less("centreHalf:thirdBack centre half (m upfield)", t.centreHalf(), control.centreHalf() - 5);
        more("centreHalf:thirdBack full backs' width (m)", t.backsWidth(), control.backsWidth());
    }

    @Test
    void wmPlaysAThirdBackAndDropsTheInsideForwards() {
        Tactic wm = tactic();
        wm.setShape(TeamShape.W_M);
        assertEquals("wm", compile(wm, SEASON).step("shape"));
        assertEquals(Shape.W_M, EcsMatchEngineAdapter.shapeOf(TeamShape.W_M));
        Tally t = play(wm);
        less("shape:wm centre half (m upfield)", t.centreHalf(), control.centreHalf() - 5);
        less("shape:wm inside forwards (m upfield)", t.insides(), control.insides());
        more("shape:wm full backs' width (m)", t.backsWidth(), control.backsWidth());
    }

    @Test
    void freeKickSpecialistTakesTheFreeKicks() {
        Tally t = play(tactic("setPieces:freeKickSpecialist"));
        System.out.println("ERA-25 free kicks: specialist " + t.freeKicksByKicker + "/" + t.freeKicks + ", default "
                + control.freeKicksByKicker + "/" + control.freeKicks);
        more("setPieces:freeKickSpecialist kicker's share", t.kickerShare(), control.kickerShare());
        assertTrue(t.kickerShare() > 0.9, "he takes (nearly) all: " + t.kickerShare());
    }

    // ---- era gates and the instant mapping (fast checks, here beside the effects they gate) ----------------------

    @Test
    void beforeTheirSeasonsTheStepsPlayTheDefault() {
        Tactic wm = tactic("centreHalf:thirdBack", "setPieces:freeKickSpecialist");
        wm.setShape(TeamShape.W_M);
        TacticEffect early = compile(wm, 1902);
        assertEquals("twoThreeFive", early.step("shape"));
        assertEquals("feeder", early.step("centreHalf"));
        assertEquals("halfBacks", early.step("setPieces"));
        assertEquals(TeamShape.TWO_THREE_FIVE, EcsMatchEngineAdapter.playedShape(TeamShape.W_M, early));
        for (TacticKnobs k : EcsMatchEngineAdapter.tacticsOf(wm, early, CAT)) {
            assertTrue(!k.thirdBack() && !k.freeKickSpecialist(), k.toString());
        }
        // each from its own season: free kicks 1903-04, third back 1925-26, W-M 1926-27
        assertEquals("freeKickSpecialist", compile(wm, 1903).step("setPieces"));
        assertEquals("feeder", compile(wm, 1924).step("centreHalf"));
        assertEquals("thirdBack", compile(wm, 1925).step("centreHalf"));
        assertEquals("twoThreeFive", compile(wm, 1925).step("shape"));
        assertEquals("wm", compile(wm, 1926).step("shape"));
        assertEquals(TeamShape.W_M, EcsMatchEngineAdapter.playedShape(TeamShape.W_M, compile(wm, 1926)));
        // the anachronism option lifts the gates
        assertEquals("wm", TacticCompiler.compile(wm, TacticContext.neutral(1888).withAnachronism(true), CAT)
                .step("shape"));
        // the sheet offers the W-M only from its season (and always the sheet's own shape)
        assertTrue(!List.of(TacticEra.shapesOffered(1888, false, TeamShape.TWO_THREE_FIVE)).contains(TeamShape.W_M));
        assertTrue(List.of(TacticEra.shapesOffered(1926, false, TeamShape.TWO_THREE_FIVE)).contains(TeamShape.W_M));
        assertTrue(List.of(TacticEra.shapesOffered(1888, false, TeamShape.W_M)).contains(TeamShape.W_M));
    }

    @Test
    void theInstantEngineReadsEachStepsMultipliers() {
        TacticEffect base = compile(tactic(), SEASON);
        TacticEffect third = compile(tactic("centreHalf:thirdBack"), SEASON);
        Tactic wmT = tactic();
        wmT.setShape(TeamShape.W_M);
        TacticEffect wm = compile(wmT, SEASON);
        TacticEffect fk = compile(tactic("setPieces:freeKickSpecialist"), SEASON);
        assertTrue(third.defence() > base.defence() && third.attack() < base.attack(), "third back: safer, blunter");
        assertTrue(wm.defence() > base.defence() && wm.attack() < base.attack(), "W-M: safer, blunter");
        assertTrue(fk.attack() > base.attack() && fk.variance() > base.variance(), "specialist: a little more attack");
    }
}
