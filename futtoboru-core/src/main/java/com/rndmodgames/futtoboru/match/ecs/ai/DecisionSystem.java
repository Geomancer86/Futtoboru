package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.data.Position;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.RoleMachine;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Decisions (E-15, §4.1): each player, at the think rate (10 Hz, staggered by player like perception), turns his
 * beliefs ({@link PerceptionComponent}) into a {@link MoveCommand} and, near the ball, an {@link ActionCommand}.
 *
 * <p><b>Roles.</b> A-07 (ENG-MEN2): once per think round each side ranks its men by time to the ball from one shared
 * lagged snapshot, and each man compares his own time, as he misjudges it, against his mates' ({@link AiReading#shareRanking}).
 * Before, every player guessed every time from his own beliefs. The quickest of his side goes for it; when the other side has it
 * a second man presses in a dribbling side ({@link AiParams#chasersDribbling}); the rest hold their slot in the shape
 * or support. The keeper has his own logic.
 *
 * <p><b>Shape.</b> A slot's anchor is its kick-off spot ({@link Shape}) shifted along the pitch with the ball (more
 * when attacking), pulled across toward it, spread wide by a combination side when attacking; backs and halves blend
 * the anchor with a goal-side mark on the nearest opponent when defending. Players off the field leave the shape
 * ({@link TeamTacticsComponent#goneOff}); a passenger goes out to the wing and is never sent to chase.
 *
 * <p><b>Support (1888).</b> Dribbling sides back up the dribbler: the next {@link AiParams#backersUp} men run in a pack
 * just behind and to either side of him, for the loose ball when he is charged off it. Combination sides keep their
 * spread and the nearest man offers a short pass at an angle.
 *
 * <p><b>On the ball</b> (utility scores; the highest wins, plus a small whim drawn from the player's
 * {@code ai:decision:<index>} fork): shoot (distance, angle, kicking, pressure), pass to each team-mate along the
 * ground (progress, how open he is, a clear lane, length vs the style's short game) or lofted (no lane needed), cross
 * from wide in the last third, clear from the own third under pressure, or dribble (space ahead, the {@code dribbling}
 * skill, style). Club style weights dribbling and passing. Kicks are armed before the ball is in reach (they wait
 * {@link ActionParams#armTicks}) and kept once armed. A chaser near the man on the ball shoulder-charges him.
 *
 * <p><b>Keeper.</b> Stays on the line between ball and goal centre, a few metres out; moves across to a shot's line and
 * arms a catch (a punch when the ball is high and an opponent close); comes out for a loose ball near his goal when he
 * gets there first. Holding the ball he stands still and releases it ({@link AiParams#keeperHoldTicks}, or at once at
 * {@link AiParams#keeperReleaseSteps}) with a throw to a free back or half, else a punt, well inside the two steps.
 *
 * <p><b>Laws</b> (E-16 {@link PlayStateComponent}, read only). At a dead ball one taker of the restart side (kick-off:
 * the kicker slot; throw-in and free kick: the nearest outfielder; goal kick: the nearest back; corner: the nearest
 * forward) goes to the ball and plays it once the laws say the restart is ready (a throw-in with
 * {@code THROW_IN}); everybody else takes position (kick-off: own half, the other side ten yards off; corner: forwards
 * in the goalmouth) and plays nothing. In play, forwards hold just onside of the third-last opponent as they believe
 * him, passes to a man believed offside score low, and a man in the laws' offside snapshot judges himself once per
 * snapshot (true margin plus perception error and a forward's optimism, {@link AiParams#offsideJudgeSigmaM}): he leaves
 * the ball to others only if he believes he was offside (E-16b; before, the AI read the laws' truth and offsides were
 * never given). Ends follow the laws ({@link PlayStateComponent#attackSign}); at full time everybody stops.
 *
 * <p><b>Runs in behind (E-16b).</b> A forward whose side has the ball behind him may set off beyond the line he
 * believes in ({@link AiParams#runStartChance}); the man on the ball scores a through ball into his path. A run started
 * a moment early, or a line misread, is what the umpires are appealed to on.
 *
 * <p><b>The keeper</b> is whoever holds the keeper slot ({@link AthleteComponent#isKeeper()} follows it): an outfielder
 * who goes in goal for a keeper gone off handles where the season's law allows.
 *
 * <p>Pacing: chasing is a sprint (less when short-term stamina is low); everything else runs at most at a cruising
 * pace below the aerobic level, lower as the match reserve empties. Determinism: doubles, no trig, a fixed number of
 * draws per decision, no allocation per tick.
 *
 * <p><b>Layout (B-06).</b> This class is only the dispatcher: housekeeping once per tick, then per think it reads the
 * game ({@link AiReading}) and hands the player to one role: {@link OnBallRole} (on the ball, going for it,
 * pressing), {@link OffBallRole} (shape, support, runs, defending), {@link KeeperRole}, {@link SetPieceRole} (dead
 * balls). Shared state and helpers live in {@link AiContext}, pure geometry in {@link AiGeometry}. The split changed
 * no behaviour: the same random draws in the same order and the same floating-point operations.
 */
public final class DecisionSystem extends EntitySystem implements SimSystem {

    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<PossessionComponent> possMap = ComponentMapper.getFor(PossessionComponent.class);
    private final ComponentMapper<PlayStateComponent> playMap = ComponentMapper.getFor(PlayStateComponent.class);
    private final ComponentMapper<com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent> voiceMap =
            ComponentMapper.getFor(com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent.class);
    /** B-19 V9: the half whose break let shape and style orders through (1888: the interval only), per side. */
    private final int[] benchHalf = {0, 0};
    private final long[] benchTouches = {0, 0};

    private final AiContext c;
    private final AiReading reading;
    private final OnBallRole onBall;
    private final OffBallRole offBall;
    private final KeeperRole keeper;
    private final SetPieceRole setPiece;
    /** TAC66-27b: the defending side's corner set-up in the first seconds of play. */
    private final CornerSetUp setUp;
    /** B-08: the marking duties. */
    private final UnitDefence unit;
    /** B-09 / B-10: support spots, the goalmouth, carriers. */
    private final SupportSpots spots;
    private final int think;
    private final int thinks;

    /** A-09: the perceivers' shared roster slice (the same one Perception reads). */
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> teams;
    private ImmutableArray<Entity> balls;
    /** A-07: the engine, to find the perception system (its lagged snapshot) once both are added. */
    private Engine engine;
    private boolean perceptionLinked;

    public DecisionSystem(MatchWorld world, PitchGeometry pitch) {
        super(SystemPriority.DECISION);
        this.c = new AiContext(world, pitch);
        this.reading = new AiReading(c);
        c.plans = new PlanRole(c, reading); // B-06H stage 3
        this.onBall = new OnBallRole(c, reading);
        this.offBall = new OffBallRole(c);
        this.keeper = new KeeperRole(c, reading);
        this.setPiece = new SetPieceRole(c, reading, offBall, keeper);
        this.setUp = new CornerSetUp(c, onBall);
        this.unit = new UnitDefence(c);
        this.spots = new SupportSpots(c, reading);
        this.think = world.params().thinkEveryTicks;
        this.thinks = world.params().thinksPerCycle;
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = c.world.roster().slice(PerceptionSystem.family());
        teams = engine.getEntitiesFor(Families.all(TeamTacticsComponent.class));
        balls = engine.getEntitiesFor(Families.all(BallComponent.class, PlayStateComponent.class));
        this.engine = engine;
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (players.refresh() != c.cached || teams.size() != c.cachedTeams) {
            c.cache(players, teams);
        }
        TeamTacticsComponent[] tactics = c.tactics;
        if (c.cached == 0 || balls.size() == 0 || tactics[0] == null || tactics[1] == null) {
            return;
        }
        Entity be = balls.get(0);
        c.ball = ballMap.get(be);
        c.poss = possMap.get(be);
        c.play = playMap.get(be);
        c.voice = voiceMap.get(be);
        PlayStateComponent play = c.play;
        if (c.poss == null || !play.started || play.restartType() == null) {
            return; // the laws set up the kick-off at the end of the first tick
        }
        if (!perceptionLinked && engine != null) {
            reading.setPerception(engine.getSystem(PerceptionSystem.class), think); // A-07
            perceptionLinked = true;
        }
        long tick = c.world.tickCount();
        c.injuries();
        // ENG-SIGHT-c: each side reads the murk of the minute (fog, unlit patches, dusk) and adapts its game; no draw
        double minute = tick * c.world.tickSeconds() / 60.0;
        tactics[0].sightAt(minute);
        tactics[1].sightAt(minute);
        c.profiles(); // S1-07: brain profile by the slot line he plays now and the club style
        unit.duties(); // B-08: marking duties (rebuilt only when shapes or men change)
        for (int t = 0; t < 2; t++) {
            tactics[t].attackSign = play.attackSign(tactics[t].team);
            if (play.stopped() || c.voice != null && c.world.params().voice.benchOrders >= 2) {
                bench(t, play); // the manager's orders (F-01) take effect at a dead ball (B-19 V9: as the era allows)
            }
            if (play.stopped()) {
                Team other = tactics[t].team == Team.HOME ? Team.AWAY : Team.HOME;
                if (tick % think == 0) {
                    // B-17: the captain (the best leader on the field) shifts the side's stance at a dead ball, at
                    // the think rate (stateless and cheap: a stoppage lasts longer than one think)
                    c.phases[t].stance = Captain.stance(play.goals(tactics[t].team) - play.goals(other),
                            Captain.minute(tick, play.halfTicks), c.bestLeadership(t), c.p.levelAttackMinute);
                }
                if (play.half == 2) { // F-16: the half-time talk
                    TeamTalk.Effect talk = tactics[t].applyTalk(play.goals(tactics[t].team) - play.goals(other));
                    if (talk != null && talk.reserveDelta() != 0) {
                        // B-14: the talk goes through the best leader on the field
                        double lead = c.bestLeadership(t);
                        double delta = talk.reserveDelta() * (1 + c.p.leadershipTalkGain * (lead - 0.5));
                        for (int i = 0; i < c.cached; i++) {
                            if (c.side[i] == t) {
                                AthleteComponent a = c.athlete[i];
                                a.reserve = Math.max(0, Math.min(1, a.reserve + delta));
                            }
                        }
                    }
                }
            }
        }
        phases(tick);
        understanding(tick);
        spots.update(tick); // B-09 / B-10: each side's support spots, goalmouth runs, the man on the ball
        c.plans.housekeeping(!play.inPlay() || c.poss.held); // S3-03: a dead or held ball ends every plan
        if (play.fullTime()) {
            for (int i = 0; i < c.cached; i++) {
                c.move[i].stop();
                c.act[i].cancel();
            }
            return;
        }
        if (play.stopped()) {
            setPiece.pickTaker();
            setPiece.cancelNonTakers();
        }
        setPiece.keeperHolding(tick); // B-12: the keeper tree when loaded, else the built-in release
        c.gatherLying();
        // (tick + i) % think == 0 without a long modulo per player: both terms are below think, so the sum is 0 or think
        AiParams p = c.p;
        int phase = (int) (tick % think);
        int stagger = 0;
        boolean banded = p.banded();
        for (int i = 0; i < c.cached; i++) {
            int sum = phase + stagger;
            if (PhysicsParams.thinksAt(sum >= think ? sum - think : sum, think, thinks) && (!banded
                    || AiParams.bandThinks(tick, i, think, p.bandEvery(PerceptionSystem.d2(c.body[i], c.ball))))) {
                think(i, tick); // E-19e: a man far from the ball decides on fewer thinks (same rule as perception)
            }
            stagger = stagger + 1 == think ? 0 : stagger + 1;
        }
    }

    /**
     * TAC-08: at the start of each confusion window a side under the familiarity neutral point with the tactic in force
     * (an ordered one at its own, C8) may lose its places for a spell: one draw per side and window on the side's own
     * {@code ai:understanding} fork, the chance its deficit x the rate, the best leader on the field protecting. A side
     * without readings draws nothing. No allocation.
     */
    private void understanding(long tick) {
        if (tick % c.understandingWindowTicks != 0) {
            return;
        }
        for (int t = 0; t < 2; t++) {
            TeamTacticsComponent tc = c.tactics[t];
            TeamUnderstanding u = tc.understanding();
            if (u.neutral()) {
                continue;
            }
            double roll = c.understandingRng[t].nextDouble();
            double deficit = u.familiarityDeficit(tc.familiarityNow());
            if (deficit <= 0) {
                continue;
            }
            double chance = c.p.understandingSpellRate * deficit
                    * (1 - c.p.understandingLeadProtect * c.bestLeadership(t));
            if (roll < chance) {
                tc.confusedFrom = tick;
                tc.confusedUntil = tick + c.understandingSpellTicks;
                tc.spells++;
            }
        }
    }

    /**
     * B-19 V9 (MATCH_VOICES section 6): the manager's held orders by the era's bench rule. Without the voice layer, or
     * from {@code benchOrders} 1, all of them at any dead ball (2 and up: in play too, the touchline voice). At 0 (1888:
     * no touchline instructions) an instruction goes through the captain at a dead ball, while a new shape or style
     * waits for the interval (or the kick-off): what a half-time talk can change.
     */
    private void bench(int t, PlayStateComponent play) {
        TeamTacticsComponent tc = c.tactics[t];
        if (c.voice == null || c.world.params().voice.benchOrders >= 1) {
            tc.applyPending();
            return;
        }
        if (play.half != benchHalf[t]) {
            benchHalf[t] = play.half; // a new half: the break (or the wait for the kick-off) has begun
            benchTouches[t] = c.poss.touches;
        }
        tc.applyPending(c.poss.touches == benchTouches[t]); // shape and style until the half's first touch
    }

    /**
     * B-08 test hook: the original slot of the opponent that side {@code team}'s man of original slot {@code slot} has
     * as his marking duty, -1 none.
     */
    int dutySlot(int team, int slot) {
        int i = c.member[team][slot];
        int j = i < 0 || i >= c.duty.length ? -1 : c.duty[i];
        return j < 0 ? -1 : c.body[j].slot;
    }

    /** B-09 / B-10 test hook: the body (original slot, team, place) of AI player {@code i}. */
    BodyComponent bodyOf(int i) {
        return c.body[i];
    }

    /** B-06H S3-06: GOAP plans made by both sides so far this match (the bench reports it per match). */
    public long plansMade() {
        return c.plans.plans();
    }

    /**
     * B-06H S1-02: every tick, each side confirms possession and steps its phase machine (MATCH_AI_HYBRID 3.1), from
     * the laws' state and the true ball. No draws.
     */
    private void phases(long tick) {
        PlayStateComponent play = c.play;
        RestartType rt = play.restartType();
        boolean setPiece = rt == RestartType.CORNER_KICK || rt == RestartType.PENALTY_KICK
                || rt == RestartType.FREE_KICK && Math.abs(play.restartX) > c.hl - c.p.setPieceRangeM;
        boolean stopped = !play.inPlay();
        for (int t = 0; t < 2; t++) {
            TeamPhaseComponent ph = c.phases[t];
            TeamTacticsComponent tc = c.tactics[t];
            ph.confirm(c.poss, tick, c.confirmTicks);
            double fwd = tc.attackSign * c.ball.x;
            TacticKnobs tk = tc.knobs(); // TAC-03: closing down and hustling the backs press in their half
            boolean pressWanted = fwd > 0 && (tc.instruction == TeamInstruction.PRESS
                    || tc.talkEffect.extraChasers() > 0 || ph.stance == TeamPhaseComponent.STANCE_ATTACK
                    || !tk.neutral() && (tk.extraChasers() > 0 || tk.value(TacticKnobs.Knob.SCREEN_RUNS) > 0));
            TeamPhase before = ph.phase();
            TeamPhase now = ph.step(tick, stopped, setPiece, play.restartTeam == t, fwd, pressWanted, c.phaseLimits);
            // TAC66-05: a counter-attacking side notes the tick it won the ball in open play (its window starts)
            if (!tk.neutral() && tk.value(TacticKnobs.Knob.COUNTER_S) > 0 && before.defending()
                    && (now == TeamPhase.BUILD_UP || now == TeamPhase.FINAL_THIRD)) {
                ph.wonSince = tick;
            }
            if (tk.pressFromM() > 0) {
                c.trackPress(t, fwd, stopped, tick); // CAL-TAC66-B: a press played through
            }
        }
    }

    /** One player's think: read the game from his beliefs, then hand him to his role. */
    private void think(int i, long tick) {
        BodyComponent b = c.body[i];
        MoveCommand mv = c.move[i];
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int slot = tc.slotOf[b.slot];
        BrainComponent brain = c.brain[i];
        if (!c.onField(i) || slot == TeamTacticsComponent.NO_SLOT) {
            brain.clear();
            mv.stop();
            return;
        }
        if (!tc.keeperSlot(slot)) {
            slot = c.interchangeSlot(i, slot); // TAC66-26: the place he plays now (his own without interchange)
        }
        PerceptionComponent pc = c.perception[i];
        if (pc.seenTick < 0 || b.lungeTicks > 0) {
            return; // B-04: committed to a tackle's lunge
        }
        mv.charge = false;
        c.onside = reading.onsideLine(i);
        if (c.poss.held) {
            int holder = c.byIndex(c.poss.holderIndex);
            if (holder >= 0 && holder != i) {
                brain.clear();
                c.plans.drop(i);
                if (c.side[holder] != c.side[i] && offBall.rushKeeper(i, holder, tick)) {
                    return; // B-10: the forward sent to rush the keeper charges him as he holds it
                }
                offBall.anchor(i, slot, c.side[holder] == c.side[i], pc.ballX, pc.ballY);
                c.go(i, c.ax, c.ay, c.cruise(i));
            }
            return;
        }
        if (!c.play.inPlay()) {
            brain.clear(); // a dead ball is an interrupt: after the restart he picks freely
            c.plans.drop(i);
            setPiece.deadBall(i, slot, tick);
            return;
        }
        if (brain.btTree >= 0 || brain.btRestart >= 0) {
            brain.btEnd(); // B-06H stage 2: the ball is back in play, any restart tree is over
        }
        if (brain.btBounces != 0 && c.poss.lastTouchIndex != c.index[i]) {
            brain.btBounces = 0; // B-12: his spell with the ball is over
        }
        boolean ourBall = c.poss.lastTouchTeam == c.side[i];
        if (!ourBall) {
            c.runUntil[i] = 0; // the ball is lost: no more run in behind
        }
        reading.judgeOffside(i);
        reading.ranking(i, tc.keeperSlot(slot));
        c.sense(i); // B-06H IQ-07: his effective Football sense this think
        if (tc.keeperSlot(slot)) {
            RoleMachine.step(brain, Role.KEEPER.ordinal(), tick, c.tuning(i).holdTicks, true);
            keeper.keeper(i, ourBall); // the keeper, or the outfielder who took over in goal
            return;
        }
        boolean passenger = c.injury[i] != null && c.injury[i].state == InjuryComponent.PASSENGER;
        if (!passenger && setUp.think(i, tick, ourBall)) {
            return; // TAC66-27b: his zone or his man while the corner is in the air
        }
        int wanted = wantedRole(i, slot, tc, ourBall, passenger, tick);
        Role current = Role.of(brain.role);
        boolean interrupt = passenger || current != null && current.attacking() != ourBall
                || current == Role.ON_BALL && c.kicked(i);
        if (c.p.sense && !interrupt && current != null && current != Role.of(wanted) && duty(current)
                && duty(Role.of(wanted))) {
            // B-06H IQ-10 ball-watching: he changes duty only at his reviews (a low-sense man reviews late)
            if (tick < brain.nextReview) {
                wanted = current.ordinal();
            } else {
                brain.nextReview = tick + c.secondsToTicks(com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense
                        .reviewS(c.senseBand));
            }
        }
        Role role = Role.of(RoleMachine.step(brain, wanted, tick, c.tuning(i).holdTicks, interrupt));
        c.plans.think(i, tick, ourBall); // B-06H stage 3: validate, advance or make his plan
        switch (role) {
            case ON_BALL, FIRST_DEFENDER -> onBall.onBall(i, ourBall);
            case COVER -> onBall.press(i);
            case SUPPORT, RECEIVE -> offBall.support(i, slot, tc);
            case MARK -> {
                if (!onBall.contestMarked(i)) { // ENG-FIX1 (B-11): he jumps with his man for a high ball
                    offBall.defend(i, slot);
                }
            }
            default -> offBall.defend(i, slot); // SHAPE, RECOVER
        }
    }

    /** TAC66-11 (placeholder D30): the ball-winner closes down a carrier within this many metres per unit of chaser. */
    static final double CHASER_ZONE_M = 18;

    /**
     * TAC66-11: the ball-winner's role ({@code chaser} on his slot): he closes down the man on the ball when the ball is
     * in his zone ({@link #CHASER_ZONE_M} of him as he sees it), whatever his rank among the chasers. False for every
     * man without the role, so a sheet without roles plays as before.
     */
    private boolean ballWinner(int i, int slot, TeamTacticsComponent tc) {
        double chaser = tc.slotRole(TacticKnobs.Knob.CHASER, slot);
        if (chaser <= 0) {
            return false;
        }
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        return AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY) < CHASER_ZONE_M * chaser;
    }

    /** IQ-10: the defending duties a man reviews at his own pace (shape, marking, recovering). */
    private static boolean duty(Role r) {
        return r == Role.MARK || r == Role.SHAPE || r == Role.RECOVER;
    }

    /**
     * B-06H S1-04: the wanted role from the pre-B-06H cascade (rank 0 goes for the ball; the further chasers press
     * when the other side has it; the rest support or defend). With holds off the role machine plays it at once, so
     * the match is the pre-B-06H one.
     */
    private int wantedRole(int i, int slot, TeamTacticsComponent tc, boolean ourBall, boolean passenger, long tick) {
        int caller = c.voice == null ? -1 : c.voice.releasedTo(i, tick);
        boolean leaves = caller >= 0 && caller != i && c.onField(caller); // B-19: a mate called "mine!" / "keeper's!"
        if (c.rank == 0 && !passenger && !leaves) {
            return (ourBall ? Role.ON_BALL : Role.FIRST_DEFENDER).ordinal();
        }
        AiParams p = c.p;
        int chasers = (tc.style == TeamStyle.DRIBBLING ? p.chasersDribbling : p.chasersCombination)
                + tc.instruction.extraChasers() + tc.talkEffect.extraChasers()
                + c.chasersOf(i) // S1-03: the phase's chasers; B-19 V8: as the relay told him; TAC-03 the tactic's
                + c.pressZoneOf(i) // TAC66-06: the press zone (0 without one)
                - c.closingHeldBack(i) // CAL-TAC66: closing down holds back in the side's own third
                - (c.pressBroken(1 - c.side[i]) ? 1 : 0); // CAL-TAC66-B: a beaten press is a cover man short
        if (!ourBall && !passenger && c.pressBeaten(i)) {
            return Role.RECOVER.ordinal(); // CAL-TAC66-B: a presser the ball went past is out of the play for a while
        }
        // TAC66-24: a man-marker stays with his man: a second man to the ball only near him, no run back home
        boolean manMarker = !ourBall && !passenger && c.manMarking(i) > 0;
        if (!ourBall && !passenger && (manMarker ? c.manOnBall(i) || c.rank < chasers && c.manNearBall(i)
                : c.rank < chasers || ballWinner(i, slot, tc))) { // TAC66-24: he helps only near his man
            return Role.COVER.ordinal();
        }
        if (ourBall) {
            BrainComponent br = c.brain[i];
            boolean planRun = br.planId != 0 && tick < br.planRunUntil; // S3-04: the one-two giver's run
            return (tick < c.runUntil[i] || planRun || c.plans.partner(i, tick) ? Role.RECEIVE : Role.SUPPORT)
                    .ordinal();
        }
        if (p.roleHolds && !manMarker) {
            TeamPhaseComponent ph = c.phases[c.side[i]];
            int s = tc.attackSign;
            if (c.phaseOf(i) == TeamPhase.LOST_BALL.ordinal() && tick - ph.phaseSince < c.recoverTicks
                    && s * c.body[i].x > s * c.perception[i].ballX + p.recoverAheadM) {
                return Role.RECOVER.ordinal();
            }
        }
        if (!manMarker && c.voice != null && c.voice.calledBack(i, tick)
                && tc.attackSign * (c.body[i].x - c.perception[i].ballX) > p.recoverAheadM) {
            return Role.RECOVER.ordinal(); // B-19: a half-back called "back!" and he is ahead of the ball
        }
        Position.Line line = tc.slot(slot).position().getLine();
        return (line == Position.Line.BACK || line == Position.Line.HALF ? Role.MARK : Role.SHAPE).ordinal();
    }
}
