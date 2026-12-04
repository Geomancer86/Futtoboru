package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.AiSetup;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTalk;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.KitParams;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventDetector;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.Officials;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Entry point of the ECS match engine, shaped like V2's {@code MatchEngine.play(input, rng)} (§5.2). The game reaches
 * it through {@code engine.simulation.EcsMatchEngineAdapter} behind {@code -Dfuttoboru.match.engine=ecs} (E-17a).
 *
 * Plays a whole match headless: builds the world, lines up both sides at their kick-off spots (E-13 bodies, 1888-89
 * kit, default 110 x 70 yd ground), places the ball on the centre spot, spawns the referee and the two club umpires,
 * puts the 1888-89 Laws on the match (E-16: kick-off, goals, restarts, offside, fouls, half-time with change of ends,
 * full time) and wires the player AI (E-15, {@link AiSetup}); home defends the west goal and kicks off. The result
 * carries the score, who scored each goal and every event ({@link MatchEventDetector}, E-17), read from the
 * state after each tick so the events never change a simulated bit.
 */
public final class EcsMatchEngine {

    /** Saved with every match (§5.3); bump when a change alters any simulated bit. */
    public static final String ENGINE_VERSION = "ecs-0.41"; // PITCH-01b: each ground's size, slope and season wear

    private final PhysicsParams params;
    private final PitchParams pitchParams;
    private final KitParams kit;

    public EcsMatchEngine() {
        this(new PhysicsParams());
    }

    public EcsMatchEngine(PhysicsParams params) {
        this(params, PitchParams.defaults1888(), KitParams.season1888());
    }

    /** An engine for one era: its Laws and ball in {@code params}, its ground and kit (F-05). */
    public EcsMatchEngine(PhysicsParams params, PitchParams pitchParams, KitParams kit) {
        this.params = params.validate();
        this.pitchParams = pitchParams;
        this.kit = kit.validate();
    }

    public PhysicsParams params() {
        return params;
    }

    public PitchParams pitchParams() {
        return pitchParams;
    }

    public KitParams kit() {
        return kit;
    }

    /** The clock this engine plays at (E-19d). */
    public TickProfile tickProfile() {
        return TickProfile.of(params);
    }

    /**
     * @param rng the match fork, {@code game.random().fork("match:" + input.matchKey())}
     */
    public EcsMatchResult play(EcsMatchInput input, RandomSource rng) {
        return play(input, rng, null);
    }

    /**
     * Same as {@link #play(EcsMatchInput, RandomSource)}; {@code atFullTime} (may be null) then reads the world, e.g.
     * the calibration harness counting injuries (E-20). It runs after the last tick, so it never changes a result.
     */
    public EcsMatchResult play(EcsMatchInput input, RandomSource rng,
            java.util.function.Consumer<MatchWorld> atFullTime) {
        return play(input, rng, atFullTime, List.of());
    }

    /** Replays a watched match from its seed and its recorded orders (F-01): the same result as the watched one. */
    public EcsMatchResult replay(EcsMatchInput input, RandomSource rng, List<MatchCommand> commands) {
        return play(input, rng, null, commands);
    }

    private EcsMatchResult play(EcsMatchInput input, RandomSource rng,
            java.util.function.Consumer<MatchWorld> atFullTime, List<MatchCommand> commands) {
        Live live = start(input, rng);
        for (MatchCommand c : commands) {
            live.command(c);
        }
        while (!live.finished()) {
            live.tick();
        }
        if (atFullTime != null) {
            synchronized (Families.LOCK) {
                atFullTime.accept(live.world());
            }
        }
        return live.result();
    }

    /**
     * A match readied to be played tick by tick (E-21f: the match screen watches it in the viewer). Playing it to the
     * end gives exactly the result of {@link #play(EcsMatchInput, RandomSource)} for the same input and stream: the
     * viewer's draw passes never change a simulated bit.
     */
    public Live start(EcsMatchInput input, RandomSource rng) {
        Setup s;
        synchronized (Families.LOCK) {
            s = setUp(input, rng);
        }
        return new Live(s, input, rng);
    }

    /** One match in progress: {@link #tick()} until {@link #finished()}, then {@link #result()}. */
    /** Ordinals of a side's shape, style and instruction in force, and those waiting for a dead ball (-1 none). */
    public record OrderState(int shape, int style, int instruction, int pendingShape, int pendingStyle,
            int pendingInstruction) {
    }

    public final class Live {
        private final Setup s;
        private final EcsMatchInput input;
        private final RandomSource rng;
        private final long halfTicks;
        private final List<EcsMatchResult.Goal> goals = new ArrayList<>();
        private long done;
        private double halfTimeMass;
        private final List<MatchCommand> commands = new ArrayList<>();
        private final List<MatchCommand> queued = new ArrayList<>();
        /** F-16: these sides' AI talks are given by the engine itself at the break (headless AI matches). */
        private final java.util.Set<Team> autoTalks = java.util.EnumSet.noneOf(Team.class);
        /** B-17: these sides' captains give the period orders at dead balls (logged), until their manager orders. */
        private final java.util.Set<Team> autoCaptains = java.util.EnumSet.noneOf(Team.class);
        /** B-17: sides whose manager has given an instruction: their captain leaves the orders to him. */
        private final java.util.Set<Team> managed = java.util.EnumSet.noneOf(Team.class);
        /** B-17: the captains' leadership (the best on each sheet at kick-off), by team ordinal. */
        private final double[] captainLead = new double[2];
        private boolean captainOrdering;
        private boolean talked;
        /** A-14A: ticks with the ball dead (restart pending) and throw-ins awarded; read after each tick, never hashed. */
        private long deadBallTicks;
        private int throwIns;
        private boolean wasDead;
        /** F-12b: the live count behind the watched stats panel (the result's stats come from the log, MD-02h). */
        private final com.rndmodgames.futtoboru.engine.report.MatchStats.Tally tally;
        /** A-02: the state hash at kick-off and after every minute (reads only, so no simulated bit moves). */
        private final StateTrail trail;
        private final long ticksPerMinute;

        private Live(Setup s, EcsMatchInput input, RandomSource rng) {
            this.s = s;
            this.input = input;
            this.rng = rng;
            this.halfTicks = (long) input.halfMinutes() * 60L * params.tickHz;
            this.tally = new com.rndmodgames.futtoboru.engine.report.MatchStats.Tally(s.world());
            this.ticksPerMinute = 60L * params.tickHz;
            this.trail = new StateTrail(params.tickHz);
            trail.add(s.world().stateHash());
            for (Entity e : s.world().engine().getEntitiesFor(
                    Families.all(BodyComponent.class, com.rndmodgames.futtoboru.match.ecs.action.SkillComponent.class))) {
                int t = e.getComponent(BodyComponent.class).team.ordinal();
                double lead = e.getComponent(com.rndmodgames.futtoboru.match.ecs.action.SkillComponent.class).leadership;
                captainLead[t] = Math.max(captainLead[t], lead);
            }
        }

        /** A-02: the state hash at kick-off and after each minute played so far (see {@link StateTrail}). */
        public StateTrail trail() {
            return trail;
        }

        public MatchWorld world() {
            return s.world();
        }

        /** The input this match was started with (the pre-match scene reads attendance and ground from it). */
        public EcsMatchInput input() {
            return input;
        }

        /** The side that kicked off the first half (the engine's decision; the pre-match toss is phrased from it). */
        public Team kickingOff() {
            return Team.values()[s.play().kickedOffFirst];
        }

        /** E-23: the side that won the toss (the other kicks off, unless he took the kick-off: TAC-03). */
        public Team tossWinner() {
            return s.tossWinner();
        }

        /** E-23: the end the toss winner chose to defend. */
        public PitchEnd tossWinnerDefends() {
            return firstHalfEnds().endDefendedBy(tossWinner());
        }

        /** ECS-WIND: the air the ball flies through, m/s along x (toward EAST); 0 on a still day. */
        public double windX() {
            return s.world().engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).physics()
                    .windX();
        }

        /** ECS-WIND: the air the ball flies through, m/s along y; 0 on a still day or down the ground. */
        public double windY() {
            return s.world().engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).physics()
                    .windY();
        }

        /**
         * PITCH-01b: the side attacking down the slope now (the ends change at half time), null on a level ground.
         */
        public Team downhillAttacker() {
            double grade = input.slopeGrade();
            return grade == 0 ? null : s.play().ends().attackerOf(grade > 0 ? PitchEnd.EAST : PitchEnd.WEST);
        }

        /** The ends of the first half as the engine set them (valid before the first tick). */
        public MatchEnds firstHalfEnds() {
            return s.play().ends();
        }

        /**
         * The manager's order (F-01), logged and applied at the start of tick {@code c.tick()} (not before the next
         * tick to play); it takes effect at the next dead ball. Same seed + same commands = same match.
         */
        public void command(MatchCommand c) {
            if (c.tick() < done) {
                throw new IllegalArgumentException("tick " + c.tick() + " is already played (" + done + ")");
            }
            int at = queued.size();
            while (at > 0 && queued.get(at - 1).tick() > c.tick()) {
                at--;
            }
            queued.add(at, c);
            commands.add(c);
            if (c.kind() == MatchCommand.Kind.INSTRUCTION && !captainOrdering) {
                managed.add(c.side()); // B-17: the manager has taken the orders over from his captain
            }
        }

        /** An order given now, at the next tick to play. */
        public MatchCommand order(Team side, MatchCommand.Kind kind, int arg) {
            MatchCommand c = new MatchCommand(done, side, kind, arg);
            command(c);
            return c;
        }

        /** F-16: the engine gives these sides' half-time talks by {@link TeamTalk#aiChoice} (headless matches). */
        public void autoTalks(Team... sides) {
            autoTalks.addAll(java.util.Arrays.asList(sides));
        }

        /**
         * B-17: these sides' captains pick the period orders at each dead ball by the score and the minute
         * ({@link com.rndmodgames.futtoboru.match.ecs.ai.Captain#order}); each change is ordered now, so it is logged and
         * replays. A side whose manager gives an instruction keeps his orders from then on.
         */
        public void autoCaptains(Team... sides) {
            autoCaptains.addAll(java.util.Arrays.asList(sides));
        }

        /** B-17: the captains' calls at the start of a dead ball (reads the state, orders through the log). */
        private void captainsCall() {
            double minute = com.rndmodgames.futtoboru.match.ecs.ai.Captain.minute(done, halfTicks);
            for (Team side : autoCaptains) {
                if (managed.contains(side)) {
                    continue;
                }
                int diff = side == Team.HOME ? homeGoals() - awayGoals() : awayGoals() - homeGoals();
                com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction call =
                        com.rndmodgames.futtoboru.match.ecs.ai.Captain.order(diff, minute, captainLead[side.ordinal()]);
                OrderState st = orderState(side);
                int effective = st.pendingInstruction() >= 0 ? st.pendingInstruction() : st.instruction();
                if (call.ordinal() != effective) {
                    captainOrdering = true;
                    try {
                        order(side, MatchCommand.Kind.INSTRUCTION, call.ordinal());
                    } finally {
                        captainOrdering = false;
                    }
                }
            }
        }

        /** True once the break has come (second half). */
        public boolean inSecondHalf() {
            return s.play().half == 2;
        }

        /**
         * F-16 (D31): the talk an AI side gives at the break, chosen from the score and the two sheets' strength and
         * ordered now, so it is logged and replays. Nothing for NONE.
         */
        public void aiTalk(Team side) {
            int diff = side == Team.HOME ? homeGoals() - awayGoals() : awayGoals() - homeGoals();
            double mine = TeamTalk.strength((side == Team.HOME ? input.home() : input.away()).sheet());
            double theirs = TeamTalk.strength((side == Team.HOME ? input.away() : input.home()).sheet());
            TeamTalk talk = TeamTalk.aiChoice(diff, mine - theirs);
            if (talk != TeamTalk.NONE) {
                order(side, MatchCommand.Kind.TALK, talk.ordinal());
            }
        }

        /** Every order given so far, in the order given: what the recorded result keeps. */
        public List<MatchCommand> commands() {
            return java.util.Collections.unmodifiableList(commands);
        }

        /**
         * Read only (no sim change): what a side's orders stand at: in force now, and still waiting for a dead ball
         * (held by the side's tactics, or logged for the next tick and not yet given). A pending entry is -1 when none.
         */
        public OrderState orderState(Team side) {
            for (Entity e : s.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
                if (tc.team != side) {
                    continue;
                }
                int ps = tc.pendingShape() == null ? -1 : tc.pendingShape().ordinal();
                int py = tc.pendingStyle() == null ? -1 : tc.pendingStyle().ordinal();
                int pi = tc.pendingInstruction() == null ? -1 : tc.pendingInstruction().ordinal();
                for (MatchCommand c : queued) {
                    if (c.side() == side) {
                        switch (c.kind()) {
                            case SHAPE -> ps = c.arg();
                            case STYLE -> py = c.arg();
                            case INSTRUCTION -> pi = c.arg();
                            default -> { }
                        }
                    }
                }
                return new OrderState(tc.shape.ordinal(), tc.style.ordinal(), tc.instruction.ordinal(), ps, py, pi);
            }
            return new OrderState(-1, -1, -1, -1, -1, -1);
        }

        private void give(MatchCommand c) {
            for (Entity e : s.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
                if (tc.team == c.side()) {
                    tc.order(c);
                }
            }
        }

        /** Ticks played so far. */
        public long ticksDone() {
            return done;
        }

        /** Ticks of the whole match (two halves), or up to the minute the referee abandons it (E-05, S10). */
        public long totalTicks() {
            long full = halfTicks * 2;
            return input.abandonAtMinute() > 0 ? Math.min(full, input.abandonAtMinute() * ticksPerMinute) : full;
        }

        public boolean finished() {
            return done >= totalTicks();
        }

        public int homeGoals() {
            return s.play().homeGoals;
        }

        public int awayGoals() {
            return s.play().awayGoals;
        }

        /** F-12b: the live tally behind the team stats. */
        public com.rndmodgames.futtoboru.engine.report.MatchStats.Tally tally() {
            return tally;
        }

        /** A-14A: ticks so far with the ball out of play or a restart pending (kick-offs and goal pauses included). */
        public long deadBallTicks() {
            return deadBallTicks;
        }

        /** A-14A: throw-ins awarded so far. */
        public int throwIns() {
            return throwIns;
        }

        /** A-14A: the tick profile's clock and how much of it the ball was dead, one line for logs and reports. */
        public String tickStats() {
            long t = s.world().tickCount();
            return String.format(java.util.Locale.ROOT, "%s: %d ticks, %d dead-ball (%.1f %%)",
                    TickProfile.of(s.world().params()), t, deadBallTicks, t == 0 ? 0.0 : 100.0 * deadBallTicks / t);
        }

        /** The events so far (grows while the match is played). */
        public MatchEventLog events() {
            return s.events().log();
        }

        /**
         * Plays one tick and notes a goal if one was given (E-17a): the side it counts for and the last player to play
         * the ball, and lets the event detector read the tick (E-17). Reads the state only after the tick, so it never
         * changes a simulated bit.
         */
        public void tick() {
            if (finished()) {
                throw new IllegalStateException("the match is over");
            }
            while (!queued.isEmpty() && queued.get(0).tick() <= done) {
                give(queued.remove(0));
            }
            PlayStateComponent play = s.play();
            int home = play.homeGoals;
            int away = play.awayGoals;
            s.world().tick();
            s.events().afterTick();
            tally.afterTick();
            done++;
            boolean dead = play.phase == PlayStateComponent.STOPPED;
            if (dead && !wasDead && !autoCaptains.isEmpty()) {
                captainsCall();
            }
            if (dead) {
                deadBallTicks++;
                if (!wasDead && play.restartType() == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.THROW_IN) {
                    throwIns++;
                }
            }
            wasDead = dead;
            if (done % ticksPerMinute == 0) {
                trail.add(s.world().stateHash());
            }
            if (!autoTalks.isEmpty() && !talked && s.play().half == 2) {
                talked = true;
                for (Team t : autoTalks) {
                    aiTalk(t);
                }
            }
            if (done == halfTicks) {
                halfTimeMass = s.ball().massKg;
            }
            if (play.homeGoals == home && play.awayGoals == away) {
                return;
            }
            Team scoring = play.homeGoals != home ? Team.HOME : Team.AWAY;
            PossessionComponent poss = s.ballEntity().getComponent(PossessionComponent.class);
            int index = poss != null ? poss.lastTouchIndex : -1;
            int team = index >= 0 && index < s.teamOf().length ? s.teamOf()[index] : -1;
            int slot = team >= 0 ? s.slotOf()[index] : -1;
            goals.add(new EcsMatchResult.Goal(scoring, team < 0 ? null : Team.values()[team], slot,
                    s.world().tickCount()));
        }

        /** The result of the finished match. */
        public EcsMatchResult result() {
            if (!finished()) {
                throw new IllegalStateException("the match is not over");
            }
            PlayStateComponent play = s.play();
            long actions = s.world().engine().getSystem(ActionSystem.class).totalActions();
            return new EcsMatchResult(input.matchKey(), ENGINE_VERSION, rng.getSeed(), s.world().tickCount(),
                    s.world().stateHash(), halfTimeMass == 0 ? s.ball().massKg : halfTimeMass, s.ball().massKg, play.homeGoals, play.awayGoals, actions,
                    play.offsidesGiven, play.foulsGiven, goals, s.events().log(),
                    // MD-02h: from the stored log alone, so a match nobody watched has the same stats as a watched one
                    com.rndmodgames.futtoboru.engine.report.MatchStats.fromEvents(s.events().log(), null).encode());
        }
    }

    /** The world at kick-off and what {@link #runHalf} needs. */
    private record Setup(MatchWorld world, Entity ballEntity, BallComponent ball, PlayStateComponent play,
            int[] teamOf, int[] slotOf, MatchEventDetector events, Team tossWinner) {
    }

    private Setup setUp(EcsMatchInput input, RandomSource rng) {
        PitchGeometry pitch = new PitchGeometry(pitchParams);
        MatchWorld world = new MatchWorld(params, input.pitch(), rng);
        MatchSystems.installSimulation(world, pitch);
        // E-23: the captains toss, from its own sub-stream so no other draw moves. The winner chooses ends, the loser
        // kicks off (1888 laws). ECS-WIND: the toss the game drew (MATCH-04) names the winner and his choice; the end
        // is then drawn on "toss:ends", and the wind blows toward the end he attacks first (WIND_FIRST) or his own
        // (WIND_LATER). Without a drawn toss the engine's own coin decides as before.
        RandomSource tossRng = rng.fork("toss");
        boolean coinWinner = tossRng.nextBoolean();
        boolean coinEnd = tossRng.nextBoolean();
        EcsMatchInput.Toss call = input.toss();
        Team tossWinner = call != null ? call.winner() : coinWinner ? Team.HOME : Team.AWAY;
        PitchEnd winnerDefends = (call != null ? rng.fork("toss:ends").nextBoolean() : coinEnd) ? PitchEnd.WEST
                : PitchEnd.EAST;
        windOver(world, input, call, winnerDefends, rng);
        if (input.slopeGrade() != 0) {
            // PITCH-01b: the ground's fall is fixed to the ground; the side going downhill changes with the ends
            world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.body.LocomotionSystem.class)
                    .setSlope(input.slopeGrade());
            world.engine().getSystem(ActionSystem.class).setSlope(input.slopeGrade());
        }
        // TAC-03: a winner who took the kick-off kicks off; the loser chose the ends
        Team kickingOff = call != null && call.choice() == EcsMatchInput.Toss.Choice.KICK_OFF ? tossWinner
                : tossWinner.other();
        MatchEnds ends = new MatchEnds(winnerDefends == PitchEnd.WEST ? tossWinner : kickingOff);
        BodySpawner.spawnTeams(world, pitch, input.home().sheet(), input.away().sheet(), kit, ends,
                kickingOff);
        Entity ballEntity = world.spawn(SpawnRole.BALL);
        BallComponent ball = BallComponent.atRest(0, 0, params.ballDryMassKg * (1.0 + input.ballCarryShare()));
        ballEntity.add(ball);
        Officials.spawn(world, pitch, ends);
        CrowdSystem.spawn(world, pitch, input.attendance(), input.neutral());
        PlayStateComponent play = PlayStateComponent.attach(ballEntity, ends, kickingOff, input.halfMinutes(),
                params.tickHz);
        AiSetup.install(world, side(input.home()), side(input.away()), ends);
        world.engine().getSystem(ActionSystem.class).setHomeGround(!input.neutral());
        world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem.class)
                .setHomeGround(!input.neutral()); // B-19: the home side's calls carry in its own ground's din

        int[] teamOf = new int[world.engine().getEntities().size()];
        int[] slotOf = new int[teamOf.length];
        java.util.Arrays.fill(teamOf, -1);
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, IdentityComponent.class))) {
            int index = e.getComponent(IdentityComponent.class).index;
            BodyComponent body = e.getComponent(BodyComponent.class);
            teamOf[index] = body.team.ordinal();
            slotOf[index] = body.slot;
        }

        PitchConditions day = input.pitch() instanceof PatchPitch patched ? patched.day() : input.pitch(); // A-10
        MatchEventDetector events = new MatchEventDetector(world, pitch, ballEntity, play, day,
                input.halfMinutes(), params.ballDryMassKg);
        events.logToss(tossWinner, winnerDefends);
        return new Setup(world, ballEntity, ball, play, teamOf, slotOf, events, tossWinner);
    }

    /**
     * ECS-WIND: sets the air the ball flies through. Down the ground the toss gives its direction: toward the end the
     * winner attacks in the first half when he took the wind first, toward his own end when he faced it first; with
     * no such choice (a stub input) and across the ground the direction is drawn on {@code "wind"}. The speed is the
     * input's times {@link PhysicsParams#windDriftShare}. A still day sets nothing.
     */
    private void windOver(MatchWorld world, EcsMatchInput input, EcsMatchInput.Toss call, PitchEnd winnerDefends,
            RandomSource rng) {
        EcsMatchInput.Wind wind = input.wind();
        if (wind.calm() || params.windDriftShare <= 0) {
            return;
        }
        double speed = wind.speedMs() * params.windDriftShare;
        double sign;
        if (!wind.across() && call != null && call.choice() == EcsMatchInput.Toss.Choice.WIND_FIRST) {
            sign = winnerDefends.opposite().sign();
        } else if (!wind.across() && call != null && (call.choice() == EcsMatchInput.Toss.Choice.WIND_LATER
                || call.choice() == EcsMatchInput.Toss.Choice.KICK_OFF)) { // TAC-03: the loser took the wind first
            sign = winnerDefends.sign();
        } else {
            sign = rng.fork("wind").nextBoolean() ? 1 : -1;
        }
        double ax = wind.across() ? 0.0 : sign * speed;
        double ay = wind.across() ? sign * speed : 0.0;
        // A-10: the gusts' phases from their own fork, so no other draw moves
        RandomSource weather = rng.fork("weather");
        double phaseA = 2 * Math.PI * weather.nextDouble();
        double phaseB = 2 * Math.PI * weather.nextDouble();
        world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class).setWind(ax, ay, phaseA,
                phaseB);
        world.engine().getSystem(ActionSystem.class).setWind(ax, ay); // A-10: kicks aim through the day's wind
    }

    private static AiSetup.Side side(EcsMatchInput.Side s) {
        int[] order = new int[s.penaltyOrder().size()];
        for (int k = 0; k < order.length; k++) {
            order[k] = s.penaltyOrder().get(k);
        }
        return new AiSetup.Side(s.sheet().shape(), s.style(), order, s.sheet().lineup(), s.tactics());
    }
}
