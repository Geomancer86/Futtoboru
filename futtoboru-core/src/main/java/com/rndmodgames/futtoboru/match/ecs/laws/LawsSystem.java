package com.rndmodgames.futtoboru.match.ecs.laws;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.LeadPlay;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.LocomotionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.Flank;
import com.rndmodgames.futtoboru.match.ecs.pitch.LawDecision;
import com.rndmodgames.futtoboru.match.ecs.pitch.LineCrossing;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartDecider;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.SweepResult;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;
import com.rndmodgames.futtoboru.match.ecs.pitch.BallSegment;

/**
 * The Laws of the season on the pitch (E-16, priority LAWS: after actions, ball and contacts; ECS §4.2, V2 §1).
 * Active only when the ball carries a {@link PlayStateComponent} ({@link PlayStateComponent#attach}).
 *
 * <ul>
 * <li><b>Dead ball:</b> the ball is kept on the restart spot until a player of the restart side plays it after
 * {@link LawsParams#restartDelaySeconds} (a throw-in only with a two-handed throw); then it is in play.</li>
 * <li><b>Out of play:</b> the ball wholly over a line ({@link PitchGeometry#sweep} of the ball centre from last tick's,
 * or from where it last bounced off a post or the bar this tick, {@link BallSystem#frameContactThisTick()}) goes to the
 * {@link RestartDecider}: throw-in, goal kick, corner, goal (kick-off). A close call with no nets is a disputed goal:
 * the side the line decision goes against appeals.</li>
 * <li><b>Offside:</b> every time the ball is played ({@code ActionRecord}) the margins of the player's team-mates are
 * snapshotted with the {@link OffsideRule} of the season (none from a goal kick or corner). When one of them then
 * plays the ball himself, the defenders may appeal (a near miss too, less often).</li>
 * <li><b>Fouls:</b> from this tick's {@code ContactRecord}s: a charge from behind, a charge on a protected keeper who
 * is not holding the ball (from 1892), or a fair charge that floored a man (claimed, mostly refused). Handball: a
 * player who reached for the ball with his hands where the law forbids it ({@code RESULT_ILLEGAL_HANDLING} with the
 * ball in hand reach). Carrying: a keeper forced to drop the ball at the step limit. B-16 (ENG-MEN1): a trip (a
 * tackle's lunge that met the man, {@code ContactRecord#aTripped}), a push (a man upset from behind without a charge
 * near the ball) and an outfielder's instinctive handball ({@code ActionRecord#HANDLED}); all fouls under the 1888
 * laws, each a free kick on appeal.</li>
 * <li><b>Appeals</b> are decided by the {@link Adjudicator} (club umpires, referee settles; from 1891 the referee
 * rules, a linesman's flag weighed by his view: ENG-LINESMEN). Upheld: indirect free kick
 * where it happened (direct from 1903; a penalty from 1891 in the penalty zone), very rarely a sending-off after a
 * violent foul. Refused: play goes on. RULE-EFF1: the referee also takes up a dangerous foul nobody appealed (1889),
 * any foul or handball (1891, on the field) and everything (1895, full control), each on the appeal draw itself; a
 * dangerous fair charge is a foul from 1892 (a free kick), a push in the zone a penalty offence from 1893, and the
 * penalty taker's second touch an indirect free kick from 1892.</li>
 * <li><b>Clock:</b> half-time at the end of the tick that reaches {@link PlayStateComponent#halfTicks}: ends change,
 * players and officials change ends (mirrored through the centre), {@link AthleteComponent#halfTime}, kick-off by the
 * other side. Full time after two halves: the ball stays dead.</li>
 * </ul>
 * Each decision is written to a reused {@link LawRecord} for event detection (E-17). Random draws come from the
 * {@code laws:appeal}, {@code officials:noise} and {@code laws:discipline} forks. No allocation per tick except when
 * the ball goes out of play (the swept test builds its records then).
 */
public final class LawsSystem extends EntitySystem implements SimSystem {

    private static final Team[] TEAMS = Team.values();
    private static final RestartType[] RESTARTS = RestartType.values();

    public static final int MAX_RECORDS_PER_TICK = 16;

    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<PossessionComponent> possessionMap = ComponentMapper.getFor(PossessionComponent.class);
    private final ComponentMapper<PlayStateComponent> stateMap = ComponentMapper.getFor(PlayStateComponent.class);
    private final ComponentMapper<OfficialComponent> officialMap = ComponentMapper.getFor(OfficialComponent.class);

    private final MatchWorld world;
    private final PhysicsParams pp;
    private final LawsParams lp;
    private final RulesProfile rules;
    private final RandomSource appealRandom;
    private final RandomSource discipline;
    /** CAL-E: whether a zone foul is punished with a penalty kick ({@link LawsParams#penaltyAwardShare}). */
    private final RandomSource penaltyAward;
    /** RULE-EFF2: whether the referee plays the advantage (1903+); null before, so no fork is made or read. */
    private final RandomSource advantageRandom;
    private long advantagesPlayed;
    private final Adjudicator adjudicator;
    private final Adjudicator.Noise offsideNoise;
    private final Adjudicator.Noise foulNoise;
    private final Adjudicator.Noise goalNoise;
    private final Adjudicator.Noise carryNoise;
    private final OffsideRule.NthSmallest nth;
    private PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
    private RestartDecider decider;

    private Engine engine;
    private ActionSystem actions;
    private ContactSystem contacts;
    private BallSystem ballSystem;
    /** A-09: the movers' shared roster slice (Locomotion and Contact read the same one). */
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> balls;
    private ImmutableArray<Entity> officialEntities;
    /** TAC66-08: the sides' tactics (the leading side's slower dead balls); empty in drills without teams. */
    private ImmutableArray<Entity> teamEntities;
    /** TAC66-08: whether the referee cautions a time-waster; forked on the first slowed dead ball only. */
    private RandomSource wasteRandom;
    private int cached = -1;
    private int cachedOfficials = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private AthleteComponent[] athlete = new AthleteComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private MoveCommand[] move = new MoveCommand[0];
    private ActionCommand[] command = new ActionCommand[0];
    private int[] index = new int[0];
    private OfficialComponent[] officials = new OfficialComponent[0];

    private final LawRecord[] records = new LawRecord[MAX_RECORDS_PER_TICK];
    private int recordCount;
    private long dropped;

    private MatchEnds ends = new MatchEnds(Team.HOME);
    private Restart current;
    private PlayStateComponent state;
    private BallComponent ball;
    private PossessionComponent poss;

    public LawsSystem(MatchWorld world) {
        super(SystemPriority.LAWS);
        this.world = world;
        this.pp = world.params();
        this.lp = pp.laws;
        this.rules = pp.rules;
        this.appealRandom = world.random().fork("laws:appeal");
        this.discipline = world.random().fork("laws:discipline");
        this.penaltyAward = world.random().fork("laws:penalty-award");
        this.advantageRandom = rules.advantage() ? world.random().fork("laws:advantage") : null;
        this.adjudicator = new Adjudicator(world.random().fork("officials:noise"));
        adjudicator.setLinesmen(lp.linesmanLeanFactor, lp.flagTrust); // ENG-LINESMEN: 1891+ flags
        adjudicator.setFullControl(rules.refereeFullControl()); // ERA-94: 1895+ no appeal need be heard
        this.offsideNoise = new Adjudicator.Noise(lp.offsideSigmaBaseM, lp.offsideSigmaPerM, lp.offsideSigmaPerLineM,
                lp.offsideLeanM);
        this.foulNoise = new Adjudicator.Noise(lp.foulSigmaBase, lp.foulSigmaPerM, 0, lp.foulLean);
        this.goalNoise = new Adjudicator.Noise(lp.goalSigmaBaseM, lp.goalSigmaPerM, 0, lp.goalLeanM);
        this.carryNoise = new Adjudicator.Noise(lp.carrySigmaSteps, 0, 0, lp.carryLeanSteps);
        this.nth = new OffsideRule.NthSmallest(rules.offsideOpponents());
        this.decider = new RestartDecider(pitch, rules.restartLaws());
        for (int i = 0; i < records.length; i++) {
            records[i] = new LawRecord();
        }
    }

    @Override
    public void addedToEngine(Engine engine) {
        this.engine = engine;
        players = world.roster().slice(LocomotionSystem.family());
        balls = engine.getEntitiesFor(Families.all(BallComponent.class));
        officialEntities = engine.getEntitiesFor(Families.all(OfficialComponent.class));
        teamEntities = engine.getEntitiesFor(Families.all(TeamTacticsComponent.class));
    }

    /** The ground (lines, goal frames, penalty markings). Default: 110 x 70 yd, 1888-89. */
    public void setPitch(PitchGeometry pitch) {
        if (pitch == null) {
            throw new IllegalArgumentException("pitch");
        }
        this.pitch = pitch;
        this.decider = new RestartDecider(pitch, rules.restartLaws());
    }

    /**
     * B-19 (MATCH_VOICES section 5): appeals go through the voices: decided only if an official heard them, the home
     * crowd's pressure in the leans ({@link Adjudicator#setVoice}).
     */
    public void setVoice(Adjudicator.Voice voice, double pressureGain, double refereePressureGain,
            double maxLeanFactor) {
        adjudicator.setVoice(voice, pressureGain, refereePressureGain, maxLeanFactor);
    }

    // ---- tick -------------------------------------------------------------------------------------------------------

    @Override
    public void update(float ignoredFrameDelta) {
        recordCount = 0;
        if (balls.size() == 0) {
            return;
        }
        Entity ballEntity = balls.get(0);
        state = stateMap.get(ballEntity);
        if (state == null) {
            return;
        }
        ball = ballMap.get(ballEntity);
        poss = possessionMap.get(ballEntity);
        if (actions == null) {
            actions = engine.getSystem(ActionSystem.class);
        }
        if (contacts == null) {
            contacts = engine.getSystem(ContactSystem.class);
        }
        if (ballSystem == null) {
            ballSystem = engine.getSystem(BallSystem.class);
        }
        if (players.refresh() != cached) {
            cache();
        }
        if (officialEntities.size() != cachedOfficials) {
            cacheOfficials();
        }
        long now = world.tickCount();
        if (!state.started) {
            start();
        }
        if (state.phase == PlayStateComponent.FULL_TIME) {
            pinBall(ball.x, ball.y);
            rememberBall();
            return;
        }
        int firstRecord = 0;
        if (state.phase == PlayStateComponent.STOPPED) {
            firstRecord = takeRestart(now);
            if (firstRecord < 0) {
                pinBall(state.restartX, state.restartY);
            }
        }
        if (state.phase == PlayStateComponent.IN_PLAY) {
            inPlay(now, firstRecord);
        }
        clock(now);
        rememberBall();
    }

    private void inPlay(long now, int firstRecord) {
        int n = actions == null ? 0 : actions.recordCount();
        for (int k = firstRecord; k < n && state.inPlay(); k++) {
            ActionRecord r = actions.record(k);
            if (r.outcome == ActionRecord.RELEASED_CARRY_LIMIT) {
                carrying(r, now);
            } else if (r.outcome == ActionRecord.HANDLED) {
                if (!outfieldHandball(r, now)) {
                    played(r, now);
                }
            } else if (r.outcome != ActionRecord.DROPPED_KNOCKED_DOWN) {
                played(r, now);
            }
        }
        if (state.inPlay()) {
            handball(now);
        }
        if (state.inPlay() && contacts != null) {
            for (int k = 0; k < contacts.contactCount() && state.inPlay(); k++) {
                contact(contacts.contact(k), now);
            }
        }
        if (state.inPlay()) {
            outOfPlay(now);
        }
    }

    // ---- start, restarts --------------------------------------------------------------------------------------------

    private void start() {
        state.started = true;
        ends = new MatchEnds(TEAMS[state.westDefender]);
        if (actions != null) {
            actions.setEnds(ends);
        }
        stop(decider.kickOff(TEAMS[state.kickedOffFirst]), world.tickCount());
        state.prevBallX = ball.x;
        state.prevBallY = ball.y;
        state.prevBallZ = ball.z;
    }

    /** Puts the ball dead for {@code restart}, takeable from {@code readyTick}. */
    private void stop(Restart restart, long readyTick) {
        current = restart;
        state.phase = PlayStateComponent.STOPPED;
        state.restartType = restart.type().ordinal();
        state.restartTeam = restart.team().ordinal();
        state.restartX = restart.spot().x();
        state.restartY = restart.spot().y();
        state.restartOffside = restart.offsideApplies();
        state.restartGoalDirect = restart.goalDirectAllowed();
        state.readyTick = restart.type() == RestartType.KICK_OFF ? readyTick : readyTick + leadDelay(restart.team());
        state.directFrom = -1;
        state.directTaker = -1;
        clearSnapshot();
        if (poss != null && poss.held) {
            poss.release();
        }
        pinBall(state.restartX, state.restartY);
    }

    private long delayTicks(double seconds) {
        return Math.round(seconds * pp.tickHz);
    }

    /**
     * TAC66-08: the ticks a side ahead adds to its own dead ball ({@link LeadPlay}): {@code keepBall} x
     * {@link LawsParams#keepBallDelaySeconds} plus {@code restartDelayS}, the time-wasting part cut by each caution.
     * Where the era takes names ({@link LawsParams#timeWastingCaution}) a slowed dead ball may draw a caution first. The
     * ticks count toward the half's wasted time (from 1898, {@link #addTime}). 0, with no draw, for every side that is
     * not ahead or plays the default tactic.
     */
    private long leadDelay(Team team) {
        if (teamEntities == null || teamEntities.size() == 0) {
            return 0;
        }
        TeamTacticsComponent tc = null;
        for (int k = 0; k < teamEntities.size(); k++) {
            TeamTacticsComponent t = teamEntities.get(k).getComponent(TeamTacticsComponent.class);
            if (t.team == team) {
                tc = t;
            }
        }
        if (tc == null) {
            return 0;
        }
        TacticKnobs tk = tc.knobs();
        double keep = LeadPlay.keepBall(tk, state, team);
        double waste = LeadPlay.restartDelayS(tk, state, team);
        if (keep <= 0 && waste <= 0) {
            return 0;
        }
        int t = team.ordinal();
        if (waste > 0 && lp.timeWastingCaution && state.wasteCautions[t] < lp.maxWasteCautions) {
            if (wasteRandom == null) {
                wasteRandom = world.random().fork("laws:time-wasting");
            }
            double chance = lp.wasteCautionRefSeconds > 0
                    ? Math.min(1.0, lp.wasteCautionChance * waste / lp.wasteCautionRefSeconds) : lp.wasteCautionChance;
            if (wasteRandom.nextDouble() < chance) {
                state.wasteCautions[t]++;
            }
        }
        for (int c = 0; c < state.wasteCautions[t]; c++) {
            waste *= lp.cautionedDelayShare;
        }
        long ticks = delayTicks(keep * lp.keepBallDelaySeconds + waste);
        state.wastedTicks[t] += ticks;
        if (rules.addedTime()) {
            state.wastedTicksThisHalf += ticks;
        }
        return ticks;
    }

    /** At a dead ball: the index of the first action record after a valid take (play is on), or -1. */
    private int takeRestart(long now) {
        if (now < state.readyTick || actions == null) {
            return -1;
        }
        RestartType type = state.restartType();
        for (int k = 0; k < actions.recordCount(); k++) {
            ActionRecord r = actions.record(k);
            if (r.team != state.restartTeam || r.outcome == ActionRecord.RELEASED_CARRY_LIMIT
                    || r.outcome == ActionRecord.DROPPED_KNOCKED_DOWN) {
                continue;
            }
            boolean ok = type == RestartType.THROW_IN ? r.intent == ActionIntent.THROW_IN
                    : r.intent != ActionIntent.THROW_IN && !r.handled;
            if (!ok) {
                continue;
            }
            state.phase = PlayStateComponent.IN_PLAY;
            state.directFrom = state.restartType;
            state.directTaker = r.actor;
            LawRecord rec = record(LawRecord.RESTART_TAKEN, now);
            if (rec != null) {
                rec.offender = r.actor;
                rec.x = state.restartX;
                rec.y = state.restartY;
                rec.restartType = state.restartType;
                rec.restartTeam = state.restartTeam;
                rec.restartX = state.restartX;
                rec.restartY = state.restartY;
            }
            if (state.restartOffside) {
                snapshot(r.team, r.actor, r.beforeX, now);
            } else {
                clearSnapshot();
            }
            return k + 1;
        }
        return -1;
    }

    private void pinBall(double x, double y) {
        ball.x = x;
        ball.y = y;
        ball.z = 0;
        ball.vx = 0;
        ball.vy = 0;
        ball.vz = 0;
        ball.spin = 0;
        ball.state = BallComponent.REST;
    }

    private void rememberBall() {
        state.prevBallX = ball.x;
        state.prevBallY = ball.y;
        state.prevBallZ = ball.z;
    }

    // ---- the ball played: offside -----------------------------------------------------------------------------------

    private void played(ActionRecord r, long now) {
        if (secondTouch(r, now)) {
            return;
        }
        if (state.directTaker != r.actor) {
            state.directFrom = -1;
            state.directTaker = -1;
        }
        int q = r.actor;
        if (state.snapshotTeam == r.team && q >= 0 && q < PlayStateComponent.MAX_TRACKED
                && (state.snapshotMask & (1L << q)) != 0) {
            if (offsideInvolvement(r, q, now)) {
                return;
            }
        }
        snapshot(r.team, r.actor, r.beforeX, now);
    }

    /**
     * RULE-EFF1 (IFAB 1892, Law 14): the penalty taker plays the ball again before any other player has (off the post,
     * the bar or the keeper's body without a play of his): an indirect free kick to the defenders where he played it.
     * Plain to every official at the spot, so no appeal and no draw. Before 1892 he may follow up. True if play stopped.
     */
    private boolean secondTouch(ActionRecord r, long now) {
        if (rules.penaltyKickerSecondTouch() || state.directFrom != RestartType.PENALTY_KICK.ordinal()
                || state.directTaker != r.actor) {
            return false;
        }
        Team defenders = TEAMS[r.team].other();
        LawRecord rec = recordOrSpare(LawRecord.SECOND_TOUCH, now);
        rec.offender = r.actor;
        rec.x = r.beforeX;
        rec.y = r.beforeY;
        rec.given = true;
        secondTouches++;
        award(rec, freeKick(defenders, r.beforeX, r.beforeY, false), now);
        return true;
    }

    /** {@code q} plays the ball after a team-mate: appeal if he was (nearly) offside. True if play stopped. */
    private boolean offsideInvolvement(ActionRecord r, int q, long now) {
        double m = state.margin[q];
        double near = lp.offsideNearMarginM;
        if (m <= -near) {
            return false;
        }
        double chance = m > 0 ? lp.appealOffside : lp.appealNearOffside * (1 + m / near);
        boolean appeal = takenUp(chance, m);
        if (!appeal && !(m > 0)) {
            return false;
        }
        Team attackers = TEAMS[r.team];
        Team defenders = attackers.other();
        int slot = slotOf(q);
        double x = slot >= 0 ? body[slot].x : r.beforeX;
        double y = slot >= 0 ? body[slot].y : r.beforeY;
        LawRecord rec = record(LawRecord.OFFSIDE, now);
        LawRecord scratch = rec != null ? rec : spare;
        scratch.offender = q;
        scratch.x = x;
        scratch.y = y;
        if (!appeal) {
            scratch.evidence = m;
            scratch.appealingTeam = -1;
            return false;
        }
        state.appeals++;
        int sign = state.attackSign(attackers);
        double lineX = x + sign * m; // the line he was beyond
        boolean given = adjudicator.judge(officials, cachedOfficials, rules.refereeOnField(), scratch,
                defenders.ordinal(), m, offsideNoise, x, y, lineX);
        if (!given) {
            return false;
        }
        state.appealsGiven++;
        state.offsidesGiven++;
        award(scratch, freeKick(defenders, x, y, false), now);
        return true;
    }

    /** New snapshot: the ball played by {@code passer} of {@code team} at {@code ballX}. */
    private void snapshot(int team, int passer, double ballX, long now) {
        Team attackers = TEAMS[team];
        int sign = state.attackSign(attackers);
        double hl = pitch.halfLength();
        nth.reset();
        for (int i = 0; i < cached; i++) {
            if (body[i].team != attackers && onField(i)) {
                nth.add(OffsideRule.depth(body[i].x, sign, hl));
            }
        }
        double nthDepth = nth.value();
        double ballDepth = OffsideRule.depth(ballX, sign, hl);
        long mask = 0;
        for (int i = 0; i < cached; i++) {
            int q = index[i];
            if (body[i].team != attackers || q == passer || q < 0 || q >= PlayStateComponent.MAX_TRACKED
                    || !onField(i)) {
                continue;
            }
            state.margin[q] = OffsideRule.margin(OffsideRule.depth(body[i].x, sign, hl), ballDepth, nthDepth,
                    rules.offsideOwnHalfExempt(), hl);
            mask |= 1L << q;
        }
        state.snapshotTeam = team;
        state.snapshotPasser = passer;
        state.snapshotTick = now;
        state.snapshotMask = mask;
    }

    private void clearSnapshot() {
        state.snapshotTeam = -1;
        state.snapshotPasser = -1;
        state.snapshotTick = -1;
        state.snapshotMask = 0;
    }

    private boolean onField(int slot) {
        return !injury[slot].isOff();
    }

    // ---- handball, carrying, fouls ---------------------------------------------------------------------------------

    private void handball(long now) {
        double reach = pp.action.handReachM;
        for (int i = 0; i < cached && state.inPlay(); i++) {
            ActionCommand c = command[i];
            if (c == null || c.result != ActionCommand.RESULT_ILLEGAL_HANDLING || c.resultTick != now
                    || !onField(i)) {
                continue;
            }
            BodyComponent b = body[i];
            double dx = ball.x - b.x;
            double dy = ball.y - b.y;
            if (dx * dx + dy * dy > (b.radius + reach) * (b.radius + reach) || ball.z > pp.action.handMaxZ) {
                continue;
            }
            if (!takenUpFoul(lp.appealHandball, 1, false)) {
                continue;
            }
            Team wronged = b.team.other();
            LawRecord rec = recordOrSpare(LawRecord.HANDBALL, now);
            rec.offender = index[i];
            rec.x = ball.x;
            rec.y = ball.y;
            state.appeals++;
            if (judgeTaken(rec, wronged.ordinal(), 1, foulNoise, ball.x, ball.y)) {
                state.appealsGiven++;
                award(rec, freeKick(wronged, ball.x, ball.y, true), now);
            }
        }
    }

    /**
     * B-16: an outfielder handled the ball by instinct (ActionSystem): the wronged side appeals (clear evidence), the
     * umpires decide; upheld, a free kick where he handled it (a penalty from 1891 in the zone). True if play stopped.
     */
    private boolean outfieldHandball(ActionRecord r, long now) {
        // PACK-98: from IFAB 1898 only intentional handling is an offence: the reflex is weaker evidence
        double evidence = rules.handballIntentOnly() ? lp.instinctiveHandballEvidence : 1;
        if (!takenUpFoul(lp.appealHandball, evidence, false)) {
            return false;
        }
        Team wronged = TEAMS[r.team].other();
        LawRecord rec = recordOrSpare(LawRecord.HANDBALL, now);
        rec.offender = r.actor;
        rec.x = r.beforeX;
        rec.y = r.beforeY;
        state.appeals++;
        if (!judgeTaken(rec, wronged.ordinal(), evidence, foulNoise, r.beforeX, r.beforeY)) {
            return false;
        }
        state.appealsGiven++;
        handballsGiven++;
        award(rec, freeKick(wronged, r.beforeX, r.beforeY, true), now);
        return true;
    }

    private void carrying(ActionRecord r, long now) {
        double evidence = r.carrySteps - pp.action.maxCarrySteps - lp.carryToleranceSteps;
        if (!takenUp(lp.appealCarry, evidence)) {
            return;
        }
        Team wronged = TEAMS[r.team].other();
        LawRecord rec = recordOrSpare(LawRecord.CARRYING, now);
        rec.offender = r.actor;
        rec.x = r.beforeX;
        rec.y = r.beforeY;
        state.appeals++;
        if (adjudicator.judge(officials, cachedOfficials, rules.refereeOnField(), rec, wronged.ordinal(), evidence,
                carryNoise, r.beforeX, r.beforeY, Double.NaN)) {
            state.appealsGiven++;
            award(rec, freeKick(wronged, r.beforeX, r.beforeY, true), now);
        }
    }

    private void contact(ContactRecord c, long now) {
        if (c.tick != now) {
            return;
        }
        if (c.aTripped) {
            foul(c, c.a, c.b, LawRecord.FOUL_TRIP, c.aFall == ContactRecord.DOWN ? 1 : 0.3, lp.appealTrip, now);
        }
        if (c.bTripped && state.inPlay()) {
            foul(c, c.b, c.a, LawRecord.FOUL_TRIP, c.bFall == ContactRecord.DOWN ? 1 : 0.3, lp.appealTrip, now);
        }
        if (c.bCharged && state.inPlay()) {
            charge(c, c.a, c.b, c.aHitFromBehind, c.aKeeper, c.aFall, now);
        }
        if (c.aCharged && state.inPlay()) {
            charge(c, c.b, c.a, c.bHitFromBehind, c.bKeeper, c.bFall, now);
        }
        if (!c.aCharged && !c.bCharged && !c.aTripped && !c.bTripped && state.inPlay()) {
            if (c.aHitFromBehind && c.aFall != ContactRecord.NONE) {
                push(c, c.a, c.b, c.aFall, now);
            }
            if (c.bHitFromBehind && c.bFall != ContactRecord.NONE && state.inPlay()) {
                push(c, c.b, c.a, c.bFall, now);
            }
        }
    }

    /**
     * B-16: {@code victim} was upset from behind by {@code offender} of the other side without a charge, in the play
     * for the ball (within {@link LawsParams#pushBallRangeM}): a push. Evidence strong when he went down, weak when he
     * only stumbled.
     */
    private void push(ContactRecord c, int victim, int offender, int fall, long now) {
        int vs = slotOf(victim);
        int os = slotOf(offender);
        if (vs < 0 || os < 0 || body[vs].team == body[os].team) {
            return;
        }
        double dx = ball.x - c.x;
        double dy = ball.y - c.y;
        if (dx * dx + dy * dy > lp.pushBallRangeM * lp.pushBallRangeM) {
            return;
        }
        foul(c, victim, offender, LawRecord.FOUL_PUSH, fall == ContactRecord.DOWN ? 0.6 : 0.1, lp.appealPush, now);
    }

    /**
     * B-16: the wronged side appeals a trip or push with chance {@code chance}; the officials judge {@code evidence};
     * upheld, a free kick where it happened (a penalty from 1891 in the zone), very rarely a sending-off.
     */
    private void foul(ContactRecord c, int victim, int offender, int kind, double evidence, double chance, long now) {
        // FIX-FOULS65: a trip or push is taken up at its own claim rate even under full control (see takenUpFoul)
        if (!takenUpFoul(chance, evidence, c.impulseNs >= lp.dangerousImpulseNs, chance)) {
            return;
        }
        int vs = slotOf(victim);
        if (vs < 0) {
            return;
        }
        Team wronged = body[vs].team;
        LawRecord rec = recordOrSpare(LawRecord.FOUL, now);
        rec.foulKind = kind;
        rec.offender = offender;
        rec.victim = victim;
        rec.x = c.x;
        rec.y = c.y;
        state.appeals++;
        if (!judgeTaken(rec, wronged.ordinal(), evidence, foulNoise, c.x, c.y)) {
            return;
        }
        state.appealsGiven++;
        state.foulsGiven++;
        if (kind == LawRecord.FOUL_TRIP) {
            tripsGiven++;
        } else {
            pushesGiven++;
        }
        // RULE-EFF1: a push is a penalty offence only from IFAB 1893 (the 1891 law: tripping, holding, handling)
        awardOrAdvantage(rec, wronged,
                freeKick(wronged, c.x, c.y, true, kind != LawRecord.FOUL_PUSH || rules.penaltyForPushing()), now);
        if (c.impulseNs >= lp.violentImpulseNs && discipline.nextDouble() < lp.sendOffChance) {
            sendOff(offender, c.x, c.y, now);
        }
    }

    /** {@code offender} charged {@code victim}: appeal if the law of the day (or the victim's side) calls it a foul. */
    private void charge(ContactRecord c, int victim, int offender, boolean fromBehind, boolean keeper, int fall,
            long now) {
        int kind;
        double evidence;
        if (fromBehind) {
            kind = LawRecord.FOUL_FROM_BEHIND;
            evidence = 1;
        } else if (keeper && rules.keeperChargeProtected() && !(poss != null && poss.held && poss.holderIndex == victim)) {
            kind = LawRecord.FOUL_KEEPER_CHARGE;
            evidence = 1;
        } else if (fall == ContactRecord.DOWN) {
            kind = LawRecord.FOUL_ROUGH;
            // RULE-EFF1: from IFAB 1892 play likely to cause injury is a foul: a fair charge this hard is punished
            evidence = rules.dangerousPlay() && c.impulseNs >= lp.dangerousImpulseNs ? 1 : -1;
        } else {
            return;
        }
        boolean dangerousRough = kind == LawRecord.FOUL_ROUGH && evidence > 0;
        double chance = evidence > 0 ? lp.appealFoul : lp.appealFairChargeDown;
        if (!takenUpFoul(chance, evidence, c.impulseNs >= lp.dangerousImpulseNs)) {
            return;
        }
        int vs = slotOf(victim);
        if (vs < 0) {
            return;
        }
        Team wronged = body[vs].team;
        LawRecord rec = recordOrSpare(LawRecord.FOUL, now);
        rec.foulKind = kind;
        rec.offender = offender;
        rec.victim = victim;
        rec.x = c.x;
        rec.y = c.y;
        state.appeals++;
        if (!judgeTaken(rec, wronged.ordinal(), evidence, foulNoise, c.x, c.y)) {
            return;
        }
        state.appealsGiven++;
        state.foulsGiven++;
        if (dangerousRough) {
            dangerousGiven++;
        }
        // RULE-EFF1: dangerous play (1892) is a free kick, never a penalty offence
        awardOrAdvantage(rec, wronged, freeKick(wronged, c.x, c.y, true, !dangerousRough), now);
        if (c.impulseNs >= lp.violentImpulseNs && discipline.nextDouble() < lp.sendOffChance) {
            sendOff(offender, c.x, c.y, now);
        }
    }

    private void sendOff(int offender, double x, double y, long now) {
        int s = slotOf(offender);
        if (s < 0 || offender >= 64) {
            return;
        }
        state.sentOffMask |= 1L << offender;
        state.sendingsOff++;
        injury[s].state = InjuryComponent.OFF; // leaves the field like a man carried off; not replaced (D7)
        injury[s].knockTicksLeft = 0;
        body[s].vx = 0;
        body[s].vy = 0;
        LawRecord rec = record(LawRecord.SENDING_OFF, now);
        if (rec != null) {
            rec.offender = offender;
            rec.x = x;
            rec.y = y;
            rec.given = true;
        }
    }

    /**
     * Free kick to {@code team} at (x, y), a penalty instead from 1891 for a foul in the defenders' penalty zone that
     * the referee judges intentional (CAL-E: {@link LawsParams#penaltyAwardShare} of them).
     */
    private Restart freeKick(Team team, double x, double y, boolean penaltyPossible) {
        return freeKick(team, x, y, penaltyPossible, true);
    }

    /**
     * As {@link #freeKick(Team, double, double, boolean)}; RULE-EFF1: {@code penaltyOffence} false for a foul the laws
     * of the day do not punish with a penalty (a push before 1893, dangerous play). The award draw is made all the same,
     * so the penalty fork reads the same numbers whatever the offence.
     */
    private Restart freeKick(Team team, double x, double y, boolean penaltyPossible, boolean penaltyOffence) {
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        x = Math.max(-hl, Math.min(hl, x));
        y = Math.max(-hw, Math.min(hw, y));
        if (penaltyPossible && rules.penalties()) {
            PitchEnd end = ends.endDefendedBy(team.other());
            if (pitch.inPenaltyZone(end, x, y) && penaltyAward.nextDouble() < lp.penaltyAwardShare && penaltyOffence) {
                double px = end.sign() * (hl - 12 * PitchParams.YARD);
                return new Restart(RestartType.PENALTY_KICK, team, new Vec3(px, 0, 0),
                        rules.offsideFrom(RestartType.PENALTY_KICK), true, false);
            }
        }
        return new Restart(RestartType.FREE_KICK, team, new Vec3(x, y, 0), rules.offsideFrom(RestartType.FREE_KICK),
                rules.restartLaws().goalDirectFrom(RestartType.FREE_KICK), false);
    }

    /**
     * Whether an infringement is taken up: the wronged side appeals with chance {@code chance} (one draw on the appeal
     * fork, as always); ERA-94: from the referee's full control (1895) he also stops play himself for a real one
     * ({@code evidence > 0}) with chance {@link LawsParams#refereeOwnCallShare}, on the same draw.
     */
    private boolean takenUp(double chance, double evidence) {
        double u = appealRandom.nextDouble();
        return u < chance || rules.refereeFullControl() && evidence > 0 && u < lp.refereeOwnCallShare;
    }

    /**
     * RULE-EFF1: as {@link #takenUp} for a foul or handball, on the same single draw: below the appeal chance the
     * wronged side appealed; else, for a real one, the referee takes it up himself with the largest share the laws of the
     * day give him: {@link LawsParams#refereeOwnCallShare} under full control (1895),
     * {@link LawsParams#refereeDiscretionShare} acting without appeal (1891), {@link LawsParams#refereeDangerShare} for
     * a dangerous foul (1889). Sets {@link #ownCall} when nobody appealed. Before 1889-90 it is {@link #takenUp}.
     */
    private boolean takenUpFoul(double chance, double evidence, boolean dangerous) {
        return takenUpFoul(chance, evidence, dangerous, 1);
    }

    /**
     * As {@link #takenUpFoul(double, double, boolean)}, the full-control share held to {@code fullControlCap}.
     * FIX-FOULS65 (MATCHREV-02): a trip or a push (B-16) is a lunge or a shove in the play for the ball, and most of
     * them are fair challenges in the eyes of the day: their claim chances ({@link LawsParams#appealTrip},
     * {@link LawsParams#appealPush}, CAL-MEN1) are the share of such contacts held to be fouls. A referee in full control
     * (1895) whistles the same share himself, not {@link LawsParams#refereeOwnCallShare} of every lunge that meets a
     * man: at 0.9 the fouls given went from ~15 a match (1894-95) to ~60 (1895-96) and ~110 in 1965 (the post-war cover
     * man meets more men). Clear offences (a charge from behind, on the keeper, handball) keep the full share. The
     * 1889 danger share and the 1891 discretion share are untouched, so 1888-1894 play draw for draw the same.
     */
    private boolean takenUpFoul(double chance, double evidence, boolean dangerous, double fullControlCap) {
        double u = appealRandom.nextDouble();
        ownCall = false;
        if (u < chance) {
            return true;
        }
        if (!(evidence > 0)) {
            return false;
        }
        double share = rules.refereeFullControl() ? Math.min(lp.refereeOwnCallShare, fullControlCap) : 0;
        if (rules.refereeActsWithoutAppeal()) {
            share = Math.max(share, lp.refereeDiscretionShare);
        }
        if (dangerous && rules.refereeFreeKickWithoutAppeal()) {
            share = Math.max(share, lp.refereeDangerShare);
        }
        ownCall = u < share;
        return ownCall;
    }

    /**
     * The officials decide a foul or handball just taken up: an appeal must be heard (unless under full control); one
     * the referee took up himself ({@link #ownCall}, RULE-EFF1) need not be. The same draws either way.
     */
    private boolean judgeTaken(LawRecord rec, int wronged, double evidence, Adjudicator.Noise noise, double x,
            double y) {
        if (ownCall) {
            ownCalls++;
            return adjudicator.judgeOwnCall(officials, cachedOfficials, rules.refereeOnField(), rec, wronged, evidence,
                    noise, x, y, Double.NaN);
        }
        return adjudicator.judge(officials, cachedOfficials, rules.refereeOnField(), rec, wronged, evidence, noise, x, y,
                Double.NaN);
    }

    /** An upheld appeal: the ball is dead for {@code restart}. */
    private void award(LawRecord rec, Restart restart, long now) {
        stop(restart, now + delayTicks(lp.restartDelaySeconds));
        rec.restartType = restart.type().ordinal();
        rec.restartTeam = restart.team().ordinal();
        rec.restartX = restart.spot().x();
        rec.restartY = restart.spot().y();
    }

    // ---- out of play, goals -----------------------------------------------------------------------------------------

    private void outOfPlay(long now) {
        double r = pp.ballRadiusM;
        if (Math.abs(ball.x) <= pitch.halfLength() + r && Math.abs(ball.y) <= pitch.halfWidth() + r) {
            return;
        }
        LineCrossing crossing = crossing(r);
        Team lastTouch = poss != null && poss.lastTouchTeam >= 0 ? TEAMS[poss.lastTouchTeam]
                : (crossing.line() == LineCrossing.Line.GOAL_LINE ? ends.attackerOf(crossing.end()) : Team.HOME);
        RestartType directFrom = state.directFrom >= 0 ? RESTARTS[state.directFrom] : null;
        LawDecision d = decider.decide(crossing, lastTouch, directFrom, ends);
        LawDecision fin = d;
        LawRecord rec;
        if (d.disputed()) {
            Team attackers = ends.attackerOf(crossing.end());
            Team claimant = d.goal() ? attackers.other() : attackers;
            double inside = crossing.betweenPosts() ? crossing.frameGap() : -crossing.frameGap();
            double evidence = claimant == attackers ? inside : -inside;
            rec = recordOrSpare(LawRecord.DISPUTED_GOAL, now);
            rec.x = crossing.ballCentre().x();
            rec.y = crossing.planeY();
            state.appeals++;
            state.disputedGoals++;
            Vec3 c = crossing.ballCentre();
            if (adjudicator.judgeAtGoal(officials, cachedOfficials, rules.refereeOnField(), rec, claimant.ordinal(),
                    evidence, goalNoise, c.x(), c.y(), Double.NaN)) {
                state.appealsGiven++;
                fin = d.ifReversed();
            }
        } else {
            rec = recordOrSpare(fin.goal() ? LawRecord.GOAL : LawRecord.OUT_OF_PLAY, now);
            rec.x = crossing.ballCentre().x();
            rec.y = crossing.ballCentre().y();
            rec.z = crossing.ballCentre().z();
        }
        if (fin.goal()) {
            if (fin.scoringTeam() == Team.HOME) {
                state.homeGoals++;
            } else {
                state.awayGoals++;
            }
            rec.scoringTeam = fin.scoringTeam().ordinal();
        }
        Restart restart = fin.restart();
        double delay = restart.type() == RestartType.KICK_OFF ? lp.kickOffDelaySeconds : lp.restartDelaySeconds;
        stop(restart, now + delayTicks(delay));
        rec.restartType = restart.type().ordinal();
        rec.restartTeam = restart.team().ordinal();
        rec.restartX = restart.spot().x();
        rec.restartY = restart.spot().y();
    }

    /**
     * The line crossing of this tick's ball path (ball centres); synthesized if the swept test cannot give one. The
     * path starts at last tick's ball, or where the ball last bounced off the frame this tick if that was in play.
     */
    private LineCrossing crossing(double r) {
        double x0 = state.prevBallX;
        double y0 = state.prevBallY;
        double z0 = state.prevBallZ;
        if (ballSystem != null && ballSystem.frameContactThisTick()
                && Math.abs(ballSystem.contactX()) <= pitch.halfLength() + r
                && Math.abs(ballSystem.contactY()) <= pitch.halfWidth() + r) {
            x0 = ballSystem.contactX();
            y0 = ballSystem.contactY();
            z0 = ballSystem.contactZ();
        }
        SweepResult s = pitch.sweep(BallSegment.of(x0, y0, z0 + r, ball.x, ball.y, ball.z + r, r));
        if (s.hasCrossing()) {
            return s.crossing();
        }
        // The path started out of play (over the line, then back off the frame): judge from the positions.
        double hl = pitch.halfLength();
        Vec3 at = new Vec3(ball.x, ball.y, ball.z + r);
        if (Math.abs(ball.x) > hl + r) {
            PitchEnd end = PitchEnd.ofX(ball.x);
            double gx = pitch.goalLineX(end);
            double dx = ball.x - x0;
            double f = Math.abs(dx) < 1e-12 ? 1 : Math.max(0, Math.min(1, (gx - x0) / dx));
            double py = y0 + (ball.y - y0) * f;
            double pz = z0 + r + (ball.z - z0) * f;
            boolean between = Math.abs(py) <= pitch.goalMouthHalfWidth() - r && pz <= pitch.crossbarUndersideZ() - r;
            return new LineCrossing(LineCrossing.Line.GOAL_LINE, end, Flank.ofY(py), 1, at, py, pz, between,
                    between ? 0 : r, false);
        }
        return new LineCrossing(LineCrossing.Line.TOUCHLINE, PitchEnd.ofX(ball.x), Flank.ofY(ball.y), 1, at, 0, 0,
                false, 0, false);
    }

    // ---- clock -----------------------------------------------------------------------------------------------------

    private void clock(long now) {
        long half = state.halfTicks;
        if (half <= 0) {
            return;
        }
        if (rules.addedTime() && state.phase != PlayStateComponent.IN_PLAY) {
            state.deadTicksThisHalf++; // RULE-EFF2: time lost, counted only from 1898
        }
        if (state.half == 1 && now + 1 >= state.secondHalfFrom()) {
            if (addTime(now, true)) {
                return;
            }
            state.addedDecided = false;
            state.deadTicksThisHalf = 0;
            state.wastedTicksThisHalf = 0;
            halfTime(now);
        } else if (state.half == 2 && now + 1 >= state.fullTimeAt()) {
            if (addTime(now, false)) {
                return;
            }
            state.phase = PlayStateComponent.FULL_TIME;
            clearSnapshot();
            if (poss != null && poss.held) {
                poss.release();
            }
            pinBall(ball.x, ball.y);
            LawRecord rec = record(LawRecord.FULL_TIME, now);
            if (rec != null) {
                rec.x = ball.x;
                rec.y = ball.y;
            }
        }
    }

    /**
     * RULE-EFF2: at the end of a half's 45 minutes, from IFAB 1898, the referee adds the time lost once: a share of the
     * half's dead-ball time ({@link LawsParams#addedTimeShare}, at most {@link LawsParams#addedTimeMaxSeconds}). True
     * while the half runs on. Before 1898 it adds nothing and the half ends on the minute, as ever.
     */
    private boolean addTime(long now, boolean first) {
        if (!rules.addedTime() || state.addedDecided) {
            return false;
        }
        state.addedDecided = true;
        long cap = Math.round(lp.addedTimeMaxSeconds * pp.tickHz);
        long wasted = Math.min(state.wastedTicksThisHalf, state.deadTicksThisHalf);
        // TAC66-08: of the time a leading side wasted the referee adds back the larger share (none wasted: as before)
        long added = Math.min(cap, wasted == 0 ? Math.round(state.deadTicksThisHalf * lp.addedTimeShare)
                : Math.round((state.deadTicksThisHalf - wasted) * lp.addedTimeShare + wasted * lp.wastedTimeShare));
        if (first) {
            state.addedFirst = added;
        } else {
            state.addedSecond = added;
        }
        return now + 1 < (first ? state.secondHalfFrom() : state.fullTimeAt());
    }

    private void halfTime(long now) {
        state.half = 2;
        RestartDecider.HalfTime ht = decider.halfTime(ends, TEAMS[state.kickedOffFirst]);
        ends = ht.ends();
        state.westDefender = ends.westDefender().ordinal();
        if (actions != null) {
            actions.setEnds(ends);
        }
        for (int i = 0; i < cached; i++) {
            BodyComponent b = body[i];
            b.x = -b.x;
            b.y = -b.y;
            b.prevX = -b.prevX;
            b.prevY = -b.prevY;
            b.vx = 0;
            b.vy = 0;
            b.turnAbout();
            athlete[i].halfTime(pp.body);
            move[i].stop();
            if (command[i] != null) {
                command[i].cancel();
            }
        }
        for (int i = 0; i < cachedOfficials; i++) {
            officials[i].x = -officials[i].x;
            officials[i].vx = 0;
            officials[i].vy = 0;
        }
        stop(ht.kickOff(), now + 1 + delayTicks(lp.kickOffDelaySeconds));
        LawRecord rec = record(LawRecord.HALF_TIME, now);
        if (rec != null) {
            rec.restartType = state.restartType;
            rec.restartTeam = state.restartTeam;
        }
    }

    // ---- caches, records --------------------------------------------------------------------------------------------

    private void cache() {
        int n = players.refresh();
        body = players.body;
        athlete = players.athlete;
        injury = players.injury;
        move = players.move;
        command = players.action;
        index = players.index;
        cached = n;
    }

    private void cacheOfficials() {
        int n = officialEntities.size();
        officials = new OfficialComponent[n];
        for (int i = 0; i < n; i++) {
            officials[i] = officialMap.get(officialEntities.get(i));
        }
        cachedOfficials = n;
    }

    private int slotOf(int creationIndex) {
        for (int i = 0; i < cached; i++) {
            if (index[i] == creationIndex) {
                return i;
            }
        }
        return -1;
    }

    /** Scratch record when the tick's records are full (decisions still apply, the record is lost). */
    private final LawRecord spare = new LawRecord();

    private LawRecord record(int type, long now) {
        if (recordCount == records.length) {
            dropped++;
            return null;
        }
        LawRecord r = records[recordCount++];
        r.clear();
        r.type = type;
        r.tick = now;
        return r;
    }

    private LawRecord recordOrSpare(int type, long now) {
        LawRecord r = record(type, now);
        if (r == null) {
            spare.clear();
            spare.type = type;
            spare.tick = now;
            return spare;
        }
        return r;
    }

    // ---- API ----------------------------------------------------------------------------------------------------------

    /** Decisions of the current tick (reused next tick). */
    public int recordCount() {
        return recordCount;
    }

    public LawRecord record(int k) {
        if (k < 0 || k >= recordCount) {
            throw new IndexOutOfBoundsException(k);
        }
        return records[k];
    }

    private long tripsGiven;
    private long pushesGiven;
    private long handballsGiven;
    /** RULE-EFF1: the infringement being judged was taken up by the referee himself (no appeal). */
    private boolean ownCall;
    private long ownCalls;
    private long dangerousGiven;
    private long secondTouches;

    /** RULE-EFF1: fouls and handballs the referee took up himself, unappealed (1889 dangerous play, 1891+). */
    public long ownCalls() {
        return ownCalls;
    }

    /**
     * RULE-EFF2: from IFAB 1903 ({@link RulesProfile#advantage}) the referee lets play go on after an upheld foul when
     * the wronged side last played the ball and it is in the offenders' half ({@link LawsParams#advantageShare}); never
     * instead of a penalty kick. Before 1903 nothing is drawn.
     */
    private void awardOrAdvantage(LawRecord rec, Team wronged, Restart kick, long now) {
        if (playsAdvantage(wronged, kick)) {
            advantagesPlayed++; // RULE-EFF2: the foul stands in the record, with no restart (restartType -1)
        } else {
            award(rec, kick, now);
        }
    }

    private boolean playsAdvantage(Team wronged, Restart kick) {
        if (advantageRandom == null || kick.type() == RestartType.PENALTY_KICK || poss == null
                || poss.lastTouchTeam != wronged.ordinal()) {
            return false;
        }
        boolean attacking = ball.x * ends.endDefendedBy(wronged.other()).sign() > 0;
        return attacking && advantageRandom.nextDouble() < lp.advantageShare;
    }

    /** RULE-EFF2: upheld fouls the referee let go for the advantage (1903+). */
    public long advantagesPlayed() {
        return advantagesPlayed;
    }

    /** RULE-EFF1: dangerous fair charges given as fouls (1892+). */
    public long dangerousGiven() {
        return dangerousGiven;
    }

    /** RULE-EFF1: penalty takers who played the ball a second time before anyone else (1892+). */
    public long secondTouches() {
        return secondTouches;
    }

    /** B-16: trips, pushes and outfield handballs given so far this match (statistics, not state). */
    public long tripsGiven() {
        return tripsGiven;
    }

    public long pushesGiven() {
        return pushesGiven;
    }

    public long handballsGiven() {
        return handballsGiven;
    }

    /** Records beyond {@link #MAX_RECORDS_PER_TICK} so far (not kept). */
    public long droppedRecords() {
        return dropped;
    }

    /** The restart awaited at a dead ball (or the last one), null before the first tick under the laws. */
    public Restart currentRestart() {
        return current;
    }

    /** The ends of the current half. */
    public MatchEnds ends() {
        return ends;
    }

    public RulesProfile rules() {
        return rules;
    }

    /**
     * Makes the ball dead for {@code restart} now (tests, tools, and later scripted incidents); takeable after the
     * usual delay. Only while the laws are active.
     */
    public void award(Restart restart) {
        if (state == null) {
            throw new IllegalStateException("no PlayStateComponent on the ball yet (tick once after attaching)");
        }
        stop(restart, world.tickCount() + delayTicks(lp.restartDelaySeconds));
    }
}
