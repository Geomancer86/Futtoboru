package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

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
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC-03 (Tactics Core, ECS mapping): each catalogue step's stated effect shows in the ECS engine's play, over paired
 * seeded matches (the home side plays the step, the away side the default; the control is the same seeds with both
 * on the default). Also: the default tactic is neutral (every order entry, no hash change), orders map onto the steps,
 * a non-default match is deterministic and allocation-free per tick, the toss setting, and the one-back shape.
 */
@Tag("slow")
class TacticEcsEffectTest {

    private static final int SEEDS = 4;
    private static final int HALF = 30;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    /** What one side did over the matches: counts and sums read after each tick. */
    static final class Tally {
        double passes, lofted, headers, crosses, clears, crossField;
        double keeperPunts, keeperThrows, keeperReach;
        double lineSum, lineN, markSum, markN, widthSum, widthN, chSum, chN, wingSum, wingN;
        double pressersOwn, pressOwnN, pressersHigh, pressHighN; // CAL-TAC66: by where the ball is
        double pressers, pressN, keeperCharges, rushTicks, fwdCharges, reserveEnd, matches;
        double restartsByBack, restarts;

        double line() {
            return lineSum / lineN;
        }

        double mark() {
            return markSum / markN;
        }

        double width() {
            return widthSum / widthN;
        }

        double centreHalf() {
            return chSum / chN;
        }

        double wingHalves() {
            return wingSum / wingN;
        }

        double press() {
            return pressers / pressN;
        }

        double pressOwnThird() {
            return pressersOwn / Math.max(1, pressOwnN);
        }

        double pressUpfield() {
            return pressersHigh / Math.max(1, pressHighN);
        }

        double puntShare() {
            return keeperPunts / Math.max(1, keeperPunts + keeperThrows);
        }

        double reach() {
            return keeperReach / Math.max(1, keeperPunts + keeperThrows);
        }

        double reserve() {
            return reserveEnd / matches;
        }

        double backTakers() {
            return restartsByBack / Math.max(1, restarts);
        }

        double loftShare() {
            return lofted / Math.max(1, passes + lofted);
        }
    }

    private static Tally control;
    private static Tally controlKicker;

    @BeforeAll
    static void playControl() {
        control = play(new Tactic(Tactic.DEFAULT_ID, null, TeamShape.TWO_THREE_FIVE, null), false);
        controlKicker = play(new Tactic(Tactic.DEFAULT_ID, null, TeamShape.TWO_THREE_FIVE, null), true);
    }

    private static Tactic tactic(String... steps) {
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        for (String s : steps) {
            int colon = s.indexOf(':');
            t.setStep(s.substring(0, colon), s.substring(colon + 1));
        }
        return t;
    }

    private static List<TacticKnobs> knobs(Tactic t) {
        TacticEffect e = TacticCompiler.compile(t, TacticContext.neutral(1888), CAT);
        return EcsMatchEngineAdapter.tacticsOf(t, e, CAT);
    }

    private static EcsMatchEngine engine() {
        return engine(java.util.Map.of());
    }

    /** The unwatched clock with an era's tuning laid over it (FIX-CAL88: era/scoring.json rows). */
    private static EcsMatchEngine engine(java.util.Map<String, Double> era) {
        TickProfiles data = TickProfiles.loadDefault();
        return new EcsMatchEngine(data.apply(new PhysicsParams(), data.unwatched(null)).withTuning(era));
    }

    /** A 2-3-5 of average men; with {@code kicker}, the right back takes corners and throws best of all. */
    private static TeamSheet sheet(Shape shape, boolean kicker) {
        TeamSheet stub = TeamSheet.stub(shape);
        if (!kicker) {
            return stub;
        }
        List<AthleteInputs> men = new ArrayList<>(stub.players());
        AthleteInputs a = men.get(1);
        double[] tr = a.traits().toArray();
        for (int k = 0; k < Traits.NAMES.length; k++) {
            if (Traits.NAMES[k].equals("cornerKicks") || Traits.NAMES[k].equals("throwIns")) {
                tr[k] = 22;
            }
        }
        men.set(1, new AthleteInputs(a.position(), a.speed(), a.acceleration(), a.dexterity(), a.stamina(),
                a.endurance(), a.strength(), a.age(), a.condition(), a.shinPads(), a.kicking(), a.technique(),
                a.heading(), a.handling(), a.dribbling(), a.tackling(), a.concentration(), Traits.of(tr)));
        return new TeamSheet(shape, men);
    }

    static EcsMatchInput input(String key, Tactic home, boolean kicker) {
        Shape shape = EcsMatchEngineAdapter.shapeOf(home.getShape());
        EcsMatchInput.Side h = new EcsMatchInput.Side(sheet(shape, kicker),
                EcsMatchEngineAdapter.styleOf(home.legacyStyle()), List.of(), knobs(home));
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    static Tally play(Tactic home, boolean kicker) {
        return play(home, kicker, engine());
    }

    static Tally play(Tactic home, boolean kicker, EcsMatchEngine engine) {
        Tally t = new Tally();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac03-" + s;
            EcsMatchEngine.Live live = engine.start(input(key, home, kicker),
                    RandomSource.seeded(1888L + s).fork("match:" + key));
            observe(live, t);
        }
        return t;
    }

    /** Plays the match to the end, reading the home side's play after each tick (reads only). */
    static void observe(EcsMatchEngine.Live live, Tally t) {
        var world = live.world();
        ActionSystem actions = world.engine().getSystem(ActionSystem.class);
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        TeamTacticsComponent home = null;
        TeamTacticsComponent away = null;
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent homePhase = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
                homePhase = e.getComponent(com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.class);
            } else {
                away = tc;
            }
        }
        List<Entity> bodies = new ArrayList<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            bodies.add(e);
        }
        Map<Integer, Integer> slotOfIndex = new LinkedHashMap<>();
        double hw = 35;
        long lastRestart = Long.MIN_VALUE;
        while (!live.finished()) {
            live.tick();
            for (int k = 0, n = actions.recordCount(); k < n; k++) {
                ActionRecord r = actions.record(k);
                if (r.team != 0 || r.outcome == ActionRecord.RELEASED_CARRY_LIMIT) {
                    continue;
                }
                if (r.outcome == ActionRecord.HEADED) {
                    t.headers++;
                }
                if (r.outcome != ActionRecord.KICKED && r.outcome != ActionRecord.THROWN) {
                    continue;
                }
                boolean keeper = r.handled;
                if (keeper && r.intent == ActionIntent.CLEAR) {
                    t.keeperPunts++;
                    t.keeperReach += Math.abs(r.targetX - r.beforeX);
                } else if (keeper && r.intent == ActionIntent.THROW_IN) {
                    t.keeperThrows++;
                    t.keeperReach += Math.abs(r.targetX - r.beforeX);
                } else if (r.intent == ActionIntent.PASS) {
                    if (r.targetZ >= 0.9) {
                        t.lofted++;
                    } else {
                        t.passes++;
                    }
                    if (r.beforeY * r.targetY < 0 && Math.abs(r.targetY - r.beforeY) > hw) {
                        t.crossField++;
                    }
                } else if (r.intent == ActionIntent.CROSS) {
                    t.crosses++;
                } else if (r.intent == ActionIntent.CLEAR) {
                    t.clears++;
                }
            }
            if (play.stopped() && play.restartTeam() == Team.HOME && play.readyTick != lastRestart
                    && home.takerForRestart == play.readyTick && home.restartTaker >= 0
                    && (play.restartType() == RestartType.CORNER_KICK || play.restartType() == RestartType.THROW_IN)) {
                lastRestart = play.readyTick;
                t.restarts++;
                if (home.restartTaker == 1) {
                    t.restartsByBack++;
                }
            }
            if (live.ticksDone() % 15 != 0 || !play.inPlay()) {
                continue;
            }
            if (homePhase.rusher >= 0 && live.ticksDone() < homePhase.rushUntil) {
                t.rushTicks++;
            }
            PossessionComponent poss = ballE.getComponent(PossessionComponent.class);
            BallComponent ball = ballE.getComponent(BallComponent.class);
            boolean defending = poss.lastTouchTeam == 1;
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
                Position.Line line = home.slot(slot).position().getLine();
                double fwdX = s * b.x;
                if (line == Position.Line.BACK && defending) {
                    t.lineSum += fwdX;
                    t.lineN++;
                }
                if (home.slot(slot).position() == Position.HALF_BACK) {
                    if (Math.abs(home.slot(slot).lateral()) < 0.15) {
                        t.chSum += fwdX;
                        t.chN++;
                    } else if (!defending) {
                        t.wingSum += fwdX;
                        t.wingN++;
                    }
                }
                if (line == Position.Line.FORWARD && !defending) {
                    t.widthSum += Math.abs(b.y);
                    t.widthN++;
                }
                if ((line == Position.Line.BACK || line == Position.Line.HALF) && defending) {
                    double near = Double.MAX_VALUE;
                    for (Entity o : bodies) {
                        BodyComponent ob = o.getComponent(BodyComponent.class);
                        if (ob.team == Team.AWAY) {
                            near = Math.min(near, Math.hypot(ob.x - b.x, ob.y - b.y));
                        }
                    }
                    t.markSum += near;
                    t.markN++;
                }
                if (defending && Math.hypot(ball.x - b.x, ball.y - b.y) < 10) {
                    t.pressers++;
                    if (s * ball.x < -OWN_THIRD_M) {
                        t.pressersOwn++;
                    } else {
                        t.pressersHigh++;
                    }
                }
                MoveCommand mv = e.getComponent(MoveCommand.class);
                if (mv != null && mv.charge) {
                    if (line == Position.Line.FORWARD) {
                        t.fwdCharges++;
                    }
                    int kp = away.keeperPlayer();
                    for (Entity o : bodies) {
                        BodyComponent ob = o.getComponent(BodyComponent.class);
                        if (ob.team == Team.AWAY && ob.slot == kp && Math.hypot(ob.x - b.x, ob.y - b.y) < 6) {
                            t.keeperCharges++;
                        }
                    }
                }
            }
            if (defending) {
                t.pressN++;
                if (s * ball.x < -OWN_THIRD_M) {
                    t.pressOwnN++;
                } else {
                    t.pressHighN++;
                }
            }
        }
        double reserve = 0;
        int n = 0;
        for (Entity e : bodies) {
            if (e.getComponent(BodyComponent.class).team == Team.HOME) {
                reserve += e.getComponent(AthleteComponent.class).reserve;
                n++;
            }
        }
        t.reserveEnd += reserve / n;
        t.matches++;
    }

    private static void more(String what, double tactic, double ctl) {
        System.out.println(String.format(Locale.ROOT, "TAC-03 effect %-38s %10.3f vs default %10.3f", what, tactic, ctl));
        assertTrue(tactic > ctl, what + ": " + tactic + " vs default " + ctl);
    }

    private static void less(String what, double tactic, double ctl) {
        System.out.println(String.format(Locale.ROOT, "TAC-03 effect %-38s %10.3f vs default %10.3f", what, tactic, ctl));
        assertTrue(tactic < ctl, what + ": " + tactic + " vs default " + ctl);
    }

    // ---- a test per step ------------------------------------------------------------------------------------------

    @Test
    void loftedRaisesLoftedPassesAndHeaders() {
        Tally t = play(tactic("height:lofted"), false);
        more("height:lofted lofted passes", t.lofted, control.lofted);
        more("height:lofted headers", t.headers, control.headers);
    }

    @Test
    void alongTheGroundLowersLoftedPasses() {
        less("height:ground lofted passes", play(tactic("height:ground"), false).lofted, control.lofted);
    }

    @Test
    void stayHomeLowersTheLine() {
        less("backs:stayHome back line (m upfield)", play(tactic("backs:stayHome"), false).line(), control.line());
    }

    @Test
    void playUpRaisesTheLine() {
        more("backs:playUp back line (m upfield)", play(tactic("backs:playUp"), false).line(), control.line());
    }

    @Test
    void combinedMarksTighter() {
        less("defence:combined marker gap (m)", play(tactic("defence:combined"), false).mark(), control.mark());
    }

    /** CAL-TAC66: the ball this far into a side's own half counts as in its own third (about a third of the pitch). */
    private static final double OWN_THIRD_M = 17;

    /**
     * CAL-TAC66: closing down goes to the man up the pitch; in the side's own third its extra man holds his place (he
     * used to stand as a free second cover man there, a gain without a cost). FIX-CAL88: the post-war rule only
     * (era/scoring.json sets ai.closingHoldsBack from 1946); before it, as in 1888, he goes in in his own third too.
     */
    @Test
    void goToManClosesDownUpfieldNotInItsOwnThird() {
        Tally t = play(tactic("closing:goToMan"), false, engine(java.util.Map.of("ai.closingHoldsBack", 1.0)));
        double upfield = t.pressUpfield() - control.pressUpfield();
        double own = t.pressOwnThird() - control.pressOwnThird();
        System.out.println(String.format(Locale.ROOT, "CAL-TAC66 goToMan extra men near the ball: upfield %+.3f, own third %+.3f",
                upfield, own));
        assertTrue(upfield > own, "goToMan's extra man near the ball: upfield " + upfield + ", own third " + own);
        Tally early = play(tactic("closing:goToMan"), false);
        double ownEarly = early.pressOwnThird() - control.pressOwnThird();
        System.out.println(String.format(Locale.ROOT, "FIX-CAL88 goToMan before 1946, own third %+.3f", ownEarly));
        assertTrue(ownEarly > own, "before 1946 goToMan's extra man goes in in his own third: " + ownEarly + " v " + own);
    }

    @Test
    void goToManPutsMoreMenOnTheBall() {
        Tally t = play(tactic("closing:goToMan"), false);
        more("closing:goToMan men near the ball", t.press(), control.press());
    }

    @Test
    void toWingsPlaysWider() {
        Tally t = play(tactic("wings:toWings"), false);
        more("wings:toWings forwards' width (m)", t.width(), control.width());
    }

    @Test
    void throughTheCentrePlaysNarrower() {
        less("wings:centre forwards' width (m)", play(tactic("wings:centre"), false).width(), control.width());
    }

    @Test
    void switchPlayRaisesCrossFieldBalls() {
        more("wings:switchPlay cross-field passes", play(tactic("wings:switchPlay"), false).crossField,
                control.crossField);
    }

    @Test
    void kickLongMakesLongerKeeperDistributions() {
        Tally t = play(tactic("keeperBall:kickLong"), false);
        more("keeperBall:kickLong punt share", t.puntShare(), control.puntShare());
        more("keeperBall:kickLong distribution (m)", t.reach(), control.reach());
    }

    @Test
    void longRushesPassesLessAndKicksLonger() {
        Tally t = play(tactic("passing:longRushes"), false);
        less("passing:longRushes ground passes", t.passes, control.passes);
        more("passing:longRushes long balls (lofted+clears)", t.lofted + t.clears, control.lofted + control.clears);
    }

    @Test
    void longAndShortMixesInLongBalls() {
        more("passing:longShort lofted share", play(tactic("passing:longShort"), false).loftShare(),
                control.loftShare());
    }

    @Test
    void hustleMakesForwardsCharge() {
        more("forwards:hustle forwards' charges", play(tactic("forwards:hustle"), false).fwdCharges,
                control.fwdCharges);
    }

    @Test
    void rushingTheKeeperAlwaysChargesHimMore() {
        Tally always = play(tactic("rushKeeper:always"), false);
        Tally no = play(tactic("rushKeeper:no"), false);
        more("rushKeeper:always time a man rushes him", always.rushTicks, control.rushTicks);
        less("rushKeeper:no time a man rushes him", no.rushTicks, control.rushTicks);
        System.out.println("TAC-03 effect rushKeeper charges near the keeper: always " + always.keeperCharges
                + ", default " + control.keeperCharges + ", no " + no.keeperCharges);
    }

    @Test
    void bestKickerTakesCornersAndThrowsFromAnyLine() {
        more("setPieces:bestKicker restarts by the back", play(tactic("setPieces:bestKicker"), true).backTakers(),
                controlKicker.backTakers());
    }

    @Test
    void allOutTiresTheMenAndEasySavesThem() {
        less("effort:allOut reserve at the end", play(tactic("effort:allOut"), false).reserve(), control.reserve());
        more("effort:easy reserve at the end", play(tactic("effort:easy"), false).reserve(), control.reserve());
    }

    @Test
    void watchTheCentreForwardKeepsTheCentreHalfDeeper() {
        less("centreHalf:watchCentre centre half (m upfield)", play(tactic("centreHalf:watchCentre"), false)
                .centreHalf(), control.centreHalf());
    }

    @Test
    void pushUpTakesTheWingHalvesUpfield() {
        more("wingHalves:pushUp wing halves (m upfield)", play(tactic("wingHalves:pushUp"), false).wingHalves(),
                control.wingHalves());
    }

    @Test
    void middleEarlyNoteCrossesMore() {
        Tactic t = tactic();
        t.setNote(Position.RIGHT_WING, "middleEarly");
        more("note middleEarly (wings) crosses", play(t, false).crosses, control.crosses);
    }

    @Test
    void oneBackShapePlaysSixForwards() {
        Tactic t = tactic();
        t.setShape(TeamShape.ONE_THREE_SIX);
        assertEquals(Shape.ONE_THREE_SIX, EcsMatchEngineAdapter.shapeOf(TeamShape.ONE_THREE_SIX));
        assertEquals("oneThreeSix", TacticCompiler.compile(t, TacticContext.neutral(1888), CAT).step("shape"));
        Tally one = play(t, false);
        more("shape:oneThreeSix back line (m upfield)", one.line(), control.line());
    }

    // ---- neutrality, orders, determinism, allocation, toss ---------------------------------------------------------

    @Test
    void theDefaultTacticIsNeutralForEveryOrder() {
        for (Tactic t : new Tactic[] {new Tactic(Tactic.DEFAULT_ID, null, TeamShape.TWO_THREE_FIVE, null),
                Tactic.fromLegacy("x", TeamShape.TWO_TWO_SIX, ClubStyle.DRIBBLING, null)}) {
            for (TacticKnobs k : knobs(t)) {
                assertSame(TacticKnobs.NEUTRAL, k, t.toString());
            }
        }
    }

    @Test
    void anOrderHandsItsSettingToTheOrder() {
        List<TacticKnobs> k = knobs(tactic("backs:playUp", "height:lofted"));
        assertEquals(8.0, k.get(0).value(TacticKnobs.Knob.LINE_BIAS_M));
        // STAY_HOME takes the backs setting: the tactic's own playUp no longer plays, the order's B-17 numbers do
        TacticKnobs stayHome = k.get(TeamInstruction.STAY_HOME.ordinal());
        assertEquals(0.0, stayHome.value(TacticKnobs.Knob.LINE_BIAS_M));
        assertEquals(0.6, stayHome.value(TacticKnobs.Knob.LOFT_UTILITY), 1e-12);
        // an order on another setting keeps the backs step
        assertEquals(8.0, k.get(TeamInstruction.PRESS.ordinal()).value(TacticKnobs.Knob.LINE_BIAS_M));
        // in the engine the order's tactic comes into force with the order
        EcsMatchEngine.Live live = engine().start(input("orders", tactic("backs:playUp"), false),
                RandomSource.seeded(7L).fork("match:orders"));
        TeamTacticsComponent home = homeOf(live);
        assertEquals(8.0, home.knobs().value(TacticKnobs.Knob.LINE_BIAS_M));
        live.command(new MatchCommand(0, Team.HOME, MatchCommand.Kind.INSTRUCTION,
                TeamInstruction.STAY_HOME.ordinal()));
        for (int i = 0; i < 30 * 20 && home.instruction != TeamInstruction.STAY_HOME; i++) {
            live.tick();
        }
        assertEquals(TeamInstruction.STAY_HOME, home.instruction);
        assertEquals(0.0, home.knobs().value(TacticKnobs.Knob.LINE_BIAS_M));
    }

    private static TeamTacticsComponent homeOf(EcsMatchEngine.Live live) {
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                return tc;
            }
        }
        throw new AssertionError("no home side");
    }

    @Test
    void aNonDefaultTacticIsDeterministicAndHashed() {
        Tactic busy = busy();
        EcsMatchEngine e = engine();
        long a = e.play(input("det", busy, false), RandomSource.seeded(3L).fork("match:det")).finalStateHash();
        long b = e.play(input("det", busy, false), RandomSource.seeded(3L).fork("match:det")).finalStateHash();
        long d = e.play(input("det", tactic(), false), RandomSource.seeded(3L).fork("match:det")).finalStateHash();
        assertEquals(a, b);
        assertNotEquals(a, d);
    }

    /** Every setting off its default (the era allows each in 1888). */
    private static Tactic busy() {
        Tactic t = tactic("centreHalf:watchCentre", "wingHalves:pushUp", "passing:longShort", "wings:switchPlay",
                "height:lofted", "forwards:hustle", "defence:combined", "backs:playUp", "closing:goToMan",
                "rushKeeper:always", "keeperBall:kickLong", "setPieces:bestKicker", "effort:allOut");
        t.setNote(Position.LEFT_WING, "middleEarly");
        t.setNote(Position.INSIDE_LEFT, "shadowCentreHalf");
        return t;
    }

    @Test
    void aNonDefaultTacticAllocatesAlmostNothingPerTickAndIsTimed() {
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        EcsMatchEngine.Live live = engine().start(input("alloc", busy(), false),
                RandomSource.seeded(1888L).fork("match:alloc"));
        long warm = live.totalTicks() / 10;
        for (long i = 0; i < warm; i++) {
            live.tick();
        }
        for (int i = 0; i < 100; i++) {
            mx.getThreadAllocatedBytes(tid);
        }
        long min = Long.MAX_VALUE;
        long per = 1500;
        for (int r = 0; r < 6; r++) {
            long before = mx.getThreadAllocatedBytes(tid);
            for (long i = 0; i < per; i++) {
                live.tick();
            }
            min = Math.min(min, mx.getThreadAllocatedBytes(tid) - before);
        }
        double perTick = min / (double) per;
        System.out.println(String.format(Locale.ROOT, "TAC-03 hot path, busy tactic: %.2f bytes/tick", perTick));
        assertTrue(perTick <= 16, perTick + " bytes per tick");
        // advisory timing: CPU per match, the default tactic against the busy one (same seeds)
        double def = cpuPerMatch(tactic());
        double bus = cpuPerMatch(busy());
        System.out.println(String.format(Locale.ROOT,
                "TAC-03 perf: %.3f s CPU per %d-minute match default, %.3f s busy tactic (%+.1f%%)", def, 2 * HALF,
                bus, 100 * (bus / def - 1)));
    }

    private static double cpuPerMatch(Tactic t) {
        java.lang.management.ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        EcsMatchEngine e = engine();
        e.play(input("warm", t, false), RandomSource.seeded(9L).fork("match:warm"));
        long before = mx.getCurrentThreadCpuTime();
        int n = 3;
        for (int s = 0; s < n; s++) {
            e.play(input("cpu" + s, t, false), RandomSource.seeded(100L + s).fork("match:cpu" + s));
        }
        return (mx.getCurrentThreadCpuTime() - before) / 1e9 / n;
    }

    @Test
    void theTossSettingDecidesTheCaptainsCall() {
        MatchWeather windy = new MatchWeather(Surface.DRY, 0.0, MatchWeather.Wind.STRONG, false);
        for (long seed = 0; seed < 20; seed++) {
            MatchToss plain = MatchToss.draw(windy, RandomSource.seeded(seed).fork("toss"));
            // captain decides: bit for bit the old draw
            assertEquals(plain, MatchToss.draw(windy, RandomSource.seeded(seed).fork("toss"),
                    MatchToss.CAPTAIN_DECIDES, null));
            String step = MatchToss.WIND_LATER_STEP;
            MatchToss ordered = MatchToss.draw(windy, RandomSource.seeded(seed).fork("toss"), step, step);
            assertEquals(plain.homeWon(), ordered.homeWon());
            assertEquals(MatchToss.Choice.WIND_LATER, ordered.choice());
            MatchToss ko = MatchToss.draw(windy, RandomSource.seeded(seed).fork("toss"), MatchToss.KICK_OFF_STEP,
                    MatchToss.KICK_OFF_STEP);
            assertEquals(MatchToss.Choice.KICK_OFF, ko.choice());
            // the loser took the wind first
            assertEquals(ko.homeWon() ? -1 : 1, ko.windWith(1));
            assertEquals(ko, MatchToss.decode(ko.encode()));
        }
        // still day: a wind order leaves the sun or slope as drawn
        MatchWeather still = new MatchWeather(Surface.DRY, 0.0, MatchWeather.Wind.CALM, false);
        MatchToss calm = MatchToss.draw(still, RandomSource.seeded(1).fork("toss"), MatchToss.WIND_FIRST_STEP,
                MatchToss.WIND_FIRST_STEP);
        assertTrue(calm.choice() == MatchToss.Choice.SUN || calm.choice() == MatchToss.Choice.SLOPE);
        // ECS: the winner who took the kick-off kicks off
        EcsMatchInput in = input("ko", tactic(), false).withWind(EcsMatchInput.Wind.CALM,
                new EcsMatchInput.Toss(Team.AWAY, EcsMatchInput.Toss.Choice.KICK_OFF));
        EcsMatchEngine.Live live = engine().start(in, RandomSource.seeded(5L).fork("match:ko"));
        assertEquals(Team.AWAY, live.kickingOff());
        assertEquals(Team.AWAY, live.tossWinner());
    }

    @SuppressWarnings("unused")
    private static void unused(Consumer<Object> c) {
    }
}
