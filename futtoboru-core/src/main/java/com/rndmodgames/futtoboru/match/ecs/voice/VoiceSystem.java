package com.rndmodgames.futtoboru.match.ecs.voice;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.CrowdComponent;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.AiParams;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.Adjudicator;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;

/**
 * Voices on the pitch (FUT-03 B-19, docs/design/MATCH_VOICES.md), between perception (20) and decision (30); modelled
 * on DarkBlade's {@code Shout}, {@code Order}, {@code CommsSystem} and {@code SignalField}.
 *
 * <ul>
 * <li><b>Calls</b> (section 1): at his think tick (the perception stagger) a man whose own beliefs justify a call makes
 * it with {@link VoiceParams#emitChance} x (0.5 + teamwork), one draw from his {@code voice:emit:<i>} fork per think
 * whatever happens, one call per think, each kind at most once in {@link VoiceParams#cooldownTicks}.</li>
 * <li><b>Hearing</b> (section 2, {@link Hearing}): each possible hearer (the target, or every team-mate) takes one draw
 * from his {@code voice:hear:<i>} fork; understood, confused (late, a "man on!" may name the wrong man) or lost by
 * range, distance and the crowd's noise at the hearer ({@link NoiseField} on the crowd). The home side's calls carry a
 * little further on its own ground.</li>
 * <li><b>Beliefs</b> (section 3): a delivery writes the hearer's {@link VoiceComponent} holds; "man on!" and "here!"
 * fill a blind spot through {@code PerceptionComponent.heard} (B-15). Holds expire and end at a restart.</li>
 * <li><b>Captain relay</b> (section 4): when a side's phase changes in play the captain (best leadership on the field)
 * calls it; each team-mate switches when it reaches him (reaction, distance, noise), may miss it (low teamwork, one
 * draw from {@code voice:relay:<i>} per delivery), and a leader repeats it once. A dead ball everyone sees.</li>
 * <li><b>Appeals</b> (section 5, {@link Adjudicator.Voice}): an appeal decides only if an official heard it (one
 * louder repeat); the crowd's home pressure at the incident feeds the umpires' lean.</li>
 * </ul>
 * Hashed state only in {@link VoiceComponent} and the crowd's noise field; the view reads {@link MatchVoiceLog}.
 * No allocation per tick once the player set is fixed. A world without a {@link VoiceComponent} is untouched.
 */
public final class VoiceSystem extends EntitySystem implements SimSystem, Adjudicator.Voice {

    private final ComponentMapper<VoiceComponent> voiceMap = ComponentMapper.getFor(VoiceComponent.class);
    private final ComponentMapper<PlayStateComponent> playMap = ComponentMapper.getFor(PlayStateComponent.class);
    private final ComponentMapper<PossessionComponent> possMap = ComponentMapper.getFor(PossessionComponent.class);
    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<CrowdComponent> crowdMap = ComponentMapper.getFor(CrowdComponent.class);
    private final ComponentMapper<TeamTacticsComponent> tacticsMap =
            ComponentMapper.getFor(TeamTacticsComponent.class);
    private final ComponentMapper<TeamPhaseComponent> phaseMap = ComponentMapper.getFor(TeamPhaseComponent.class);

    private final MatchWorld world;
    private final VoiceParams p;
    private final AiParams ai;
    private final int think;
    private final int thinks;
    private final int reaction;
    private final int confusedDelay;
    private final int cooldown;
    private final int orderGap;
    private final int hold;
    private final MatchVoiceLog log;

    private MatchRoster.Slice players;
    private ImmutableArray<Entity> balls;
    private ImmutableArray<Entity> teams;
    private ImmutableArray<Entity> crowds;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private PerceptionComponent[] perception = new PerceptionComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private SkillComponent[] skill = new SkillComponent[0];
    private AthleteComponent[] athlete = new AthleteComponent[0];
    private BrainComponent[] brain = new BrainComponent[0];
    private int[] side = new int[0];
    private RandomSource[] emit = new RandomSource[0];
    private RandomSource[] hear = new RandomSource[0];
    private RandomSource[] relayRnd = new RandomSource[0];
    private final TeamTacticsComponent[] tactics = new TeamTacticsComponent[2];
    private final TeamPhaseComponent[] phases = new TeamPhaseComponent[2];
    private VoiceComponent voice;
    private CrowdComponent crowd;
    private boolean homeGround = true;
    private boolean wasStopped = true;
    private double halfLength = 50;

    public VoiceSystem(MatchWorld world) {
        super(SystemPriority.VOICE);
        this.world = world;
        PhysicsParams params = world.params();
        this.p = params.voice;
        this.ai = params.ai;
        this.think = params.thinkEveryTicks;
        this.thinks = params.thinksPerCycle;
        this.reaction = params.ticks(ai.reactionTicks);
        this.confusedDelay = params.ticks(p.confusedDelayTicks);
        this.cooldown = params.ticks(p.cooldownTicks);
        this.orderGap = params.ticks(p.orderGapTicks);
        this.hold = params.ticks(p.holdTicks);
        this.log = new MatchVoiceLog(p.maxLiveShouts);
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = world.roster().slice(PerceptionSystem.family());
        balls = engine.getEntitiesFor(Families.all(BallComponent.class, PlayStateComponent.class));
        teams = engine.getEntitiesFor(Families.all(TeamTacticsComponent.class, TeamPhaseComponent.class));
        crowds = engine.getEntitiesFor(Families.all(CrowdComponent.class));
    }

    /** The match is on the home side's ground (false: neutral, no home call bonus). */
    public void setHomeGround(boolean home) {
        this.homeGround = home;
    }

    /** What was said, for the view (read only). */
    public MatchVoiceLog log() {
        return log;
    }

    /** The voice state (null when the layer is off or the world has no AI). */
    public VoiceComponent voice() {
        return voice;
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (voice == null) {
            if (balls.size() == 0 || (voice = voiceMap.get(balls.get(0))) == null) {
                return;
            }
        }
        if (crowd == null && crowds.size() > 0) {
            crowd = crowdMap.get(crowds.get(0));
        }
        if (players.refresh() != cached) {
            cache();
        }
        if (cached == 0 || !teamsReady()) {
            return;
        }
        Entity be = balls.get(0);
        PlayStateComponent play = playMap.get(be);
        PossessionComponent poss = possMap.get(be);
        if (play == null || !play.started || poss == null) {
            return;
        }
        long tick = world.tickCount();
        boolean stopped = !play.inPlay();
        if (stopped && !wasStopped) {
            voice.clearCalls(); // a restart: every call's hold ends
        }
        wasStopped = stopped;
        deliver(tick);
        if (play.fullTime()) {
            return;
        }
        relayPhases(tick);
        if (stopped || poss.held) {
            return;
        }
        BallComponent ball = ballMap.get(be);
        int phase = (int) (tick % think);
        int stagger = 0;
        for (int i = 0; i < cached; i++) {
            int sum = phase + stagger;
            stagger = stagger + 1 == think ? 0 : stagger + 1;
            if (!PhysicsParams.thinksAt(sum >= think ? sum - think : sum, think, thinks) || !onField(i)
                    || perception[i].seenTick < 0) {
                continue;
            }
            double u = emit[i].nextDouble(); // one draw per think, whatever he says
            if (u >= p.emitChance * (0.5 + skill[i].teamwork)) {
                continue;
            }
            call(i, tick, ball);
        }
    }

    private boolean teamsReady() {
        if (tactics[0] != null && tactics[1] != null) {
            return true;
        }
        for (int k = 0; k < teams.size(); k++) {
            Entity e = teams.get(k);
            TeamTacticsComponent tc = tacticsMap.get(e);
            tactics[tc.team.ordinal()] = tc;
            phases[tc.team.ordinal()] = phaseMap.get(e);
        }
        return tactics[0] != null && tactics[1] != null;
    }

    // ---- calls (section 1) -------------------------------------------------------------------------------------------

    /** Player i may make one call his beliefs justify (the first that applies, in catalogue order of urgency). */
    private void call(int i, long tick, BallComponent ball) {
        int t = side[i];
        PerceptionComponent pc = perception[i];
        BodyComponent me = body[i];
        TeamPhaseComponent ph = phases[t];
        int s = tactics[t].attackSign;
        if (athlete[i].isKeeper()) {
            // "Keeper's!": a loose ball near him in his own half
            if (loose(t, pc) && dist(me.x, me.y, pc.ballX, pc.ballY) < p.keeperCallM && s * pc.ballX < 0) {
                shout(Shout.KEEPERS_BALL, i, -1, i, 0, 0, tick);
            }
            return;
        }
        Position.Line line = line(i);
        int k = atFeet(pc, ph.carrier) ? ph.carrier : -1;
        if (k >= 0 && k != i && side[k] == t) {
            double kx = pc.x(k);
            double ky = pc.y(k);
            double dk = dist(me.x, me.y, kx, ky);
            if (dk > p.callerMaxM) {
                return;
            }
            int j = nearestOpponent(pc, t, kx, ky);
            double dj = j < 0 ? Double.MAX_VALUE : dist(kx, ky, pc.x(j), pc.y(j));
            if (j >= 0 && dj < p.manOnM && closing(pc, j, kx, ky) && unseenBy(k, kx, ky, pc.x(j), pc.y(j))) {
                shout(Shout.MAN_ON, i, k, j, 0, 0, tick);
            } else if (line == Position.Line.BACK && s * kx < -halfLength / 3 && dj < 1.5 * p.manOnM) {
                shout(Shout.AWAY, i, k, -1, 0, 0, tick);
            } else if (line == Position.Line.FORWARD && dist(kx, ky, s * halfLength, 0) < p.shootM) {
                shout(Shout.SHOOT, i, k, -1, 0, 0, tick);
            } else if (dj > p.timeM) {
                shout(Shout.TIME, i, k, -1, 0, 0, tick);
            } else if (dk > p.hereMinM && dk < p.hereMaxM && s * (me.x - kx) > -5) {
                int o = nearestOpponent(pc, t, me.x, me.y);
                if (o < 0 || dist(me.x, me.y, pc.x(o), pc.y(o)) > p.hereFreeM) {
                    shout(Shout.HERE, i, k, i, 0, 0, tick);
                }
            }
            return;
        }
        if (k < 0 && loose(t, pc)) {
            // "Mine!": he is going for the loose ball and it is near
            BrainComponent br = brain[i];
            Role role = br == null ? null : Role.of(br.role);
            if ((role == Role.ON_BALL || role == Role.FIRST_DEFENDER)
                    && dist(me.x, me.y, pc.ballX, pc.ballY) < p.mineM) {
                shout(Shout.MINE, i, -1, i, 0, 0, tick);
            }
            return;
        }
        if (line == Position.Line.HALF && ph.phase() == TeamPhase.LOST_BALL) {
            shout(Shout.BACK, i, -1, -1, 0, 0, tick); // the other side has it: the forwards back
        }
    }

    /** As the caller believes, nobody of either side has the ball at his feet. */
    private boolean loose(int t, PerceptionComponent pc) {
        return !atFeet(pc, phases[t].carrier) && !atFeet(pc, phases[1 - t].carrier);
    }

    /** As the caller believes, player k (a side's last toucher, -1 none) has the ball at his feet. */
    private boolean atFeet(PerceptionComponent pc, int k) {
        return k >= 0 && k < cached && onField(k) && dist(pc.x(k), pc.y(k), pc.ballX, pc.ballY) < p.carrierM;
    }

    /** True when (jx, jy) is outside carrier k's view cone, as the caller sees the carrier's body. */
    private boolean unseenBy(int k, double kx, double ky, double jx, double jy) {
        BodyComponent b = body[k];
        double dx = jx - kx;
        double dy = jy - ky;
        double d = Math.sqrt(dx * dx + dy * dy);
        return d > 1e-6 && (dx * b.fx + dy * b.fy) / d < ai.viewCosLimit;
    }

    /** As the caller believes, player j runs at (kx, ky) at least {@link VoiceParams#closingMps}. */
    private boolean closing(PerceptionComponent pc, int j, double kx, double ky) {
        double dx = kx - pc.x(j);
        double dy = ky - pc.y(j);
        double d = Math.sqrt(dx * dx + dy * dy);
        return d > 1e-6 && (pc.vx(j) * dx + pc.vy(j) * dy) / d >= p.closingMps;
    }

    private int nearestOpponent(PerceptionComponent pc, int t, double x, double y) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int j = 0; j < cached; j++) {
            if (side[j] == t || !onField(j)) {
                continue;
            }
            double dx = pc.x(j) - x;
            double dy = pc.y(j) - y;
            double d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = j;
            }
        }
        return best;
    }

    /**
     * A shout by {@code speaker} (AI order): logged, and each possible hearer of his side (only {@code target} when
     * given) takes one draw and gets a delivery unless he lost it.
     */
    private void shout(int kind, int speaker, int target, int payload, int hops, int flags, long tick) {
        int at = side[speaker] * Shout.KINDS + kind;
        if (kind != Shout.CAPTAIN_ORDER
                && (tick - voice.lastCall[at] < cooldown || tick - voice.lastSpoke[speaker] < cooldown)) {
            return; // a side says one thing once in a while, and a man does not chatter
        }
        voice.lastCall[at] = tick;
        voice.lastSpoke[speaker] = tick;
        voice.shouts++;
        voice.shoutsByKind[kind]++;
        BodyComponent b = body[speaker];
        int t = side[speaker];
        int entry = log.add(tick, kind, t, b.slot, b.x, b.y, payload);
        double range = kind == Shout.KEEPERS_BALL ? p.keeperRangeM
                : kind == Shout.CAPTAIN_ORDER ? p.captainRangeM : p.callRangeM;
        double bonus = homeGround && t == 0 ? 1 + p.homeCallGain * p.familiarity : 1;
        boolean dead = (flags & VoiceComponent.DEAD_BALL) != 0;
        int best = Hearing.LOST;
        for (int h = 0; h < cached; h++) {
            if (h == speaker || side[h] != t || !onField(h) || target >= 0 && h != target) {
                continue;
            }
            BodyComponent hb = body[h];
            double d = dist(b.x, b.y, hb.x, hb.y);
            int band = Hearing.band(Hearing.ratio(range, bonus, noiseAt(hb.x, hb.y), p.noiseFactor, d),
                    p.confusedFloor);
            double u = hear[h].nextDouble(); // one draw per possible hearer, whatever he hears
            best = Math.max(best, band);
            if (band == Hearing.LOST) {
                voice.heardLost++;
                continue;
            }
            int pay = payload;
            int fl = flags;
            long delay = reaction;
            if (band == Hearing.CONFUSED) {
                voice.heardConfused++;
                fl |= VoiceComponent.CONFUSED;
                delay += confusedDelay;
                if (kind == Shout.MAN_ON && u < p.misreadChance) {
                    pay = nearestMateOf(payload); // he heard a name, not the right one
                }
            } else {
                voice.heardUnderstood++;
            }
            if (kind == Shout.CAPTAIN_ORDER) {
                double relay = world.params().ticks(p.relayBaseTicks + p.relayPerMTicks * d);
                delay += Math.round(relay * (dead ? p.deadBallRelayFactor : 1));
            }
            voice.schedule(tick + delay, h, kind, speaker, pay, hops, fl);
        }
        log.setBand(entry, best);
    }

    /** The team-mate of player j nearest to him (j himself when he has none). */
    private int nearestMateOf(int j) {
        if (j < 0) {
            return j;
        }
        int best = j;
        double bd = Double.MAX_VALUE;
        for (int m = 0; m < cached; m++) {
            if (m == j || side[m] != side[j] || !onField(m)) {
                continue;
            }
            double d = dist(body[m].x, body[m].y, body[j].x, body[j].y);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    // ---- deliveries (section 3) and the captain's relay (section 4) ---------------------------------------------------

    private void deliver(long tick) {
        int done = 0;
        int due = voice.pending;
        while (done < due && voice.dTick[done] <= tick) {
            apply(done, tick);
            done++;
        }
        voice.dropFront(done);
    }

    private void apply(int r, long tick) {
        VoiceComponent v = voice;
        int h = v.dHearer[r];
        int kind = v.dKind[r];
        int pay = v.dPayload[r];
        long until = tick + hold;
        switch (kind) {
            case Shout.MAN_ON:
                if (pay >= 0 && pay < cached) {
                    perception[h].heard(pay, until, p.heardFactor);
                }
                break;
            case Shout.HERE:
                if (pay >= 0 && pay < cached) {
                    perception[h].heard(pay, until, p.heardFactor);
                    v.optionUntil[h] = until;
                    v.optionMan[h] = pay;
                }
                break;
            case Shout.TIME:
                v.easeUntil[h] = until;
                break;
            case Shout.SHOOT:
                v.shootUntil[h] = until;
                break;
            case Shout.AWAY:
                v.awayUntil[h] = until;
                break;
            case Shout.MINE:
            case Shout.KEEPERS_BALL:
                v.releaseUntil[h] = until;
                v.releaseBy[h] = v.dSpeaker[r];
                break;
            case Shout.BACK:
                if (line(h) == Position.Line.FORWARD) {
                    v.backUntil[h] = until;
                }
                break;
            case Shout.CAPTAIN_ORDER:
                order(r, h, pay, tick);
                break;
            default:
                break;
        }
    }

    /** An order reaches h: one draw, then he takes it (unless he misses it or a newer order came), and may repeat it. */
    private void order(int r, int h, int phase, long tick) {
        VoiceComponent v = voice;
        int flags = v.dFlags[r];
        double u = relayRnd[h].nextDouble(); // one draw per delivered order, whatever happens
        if (phase != v.orderedPhase[side[h]] || v.knownPhase[h] == phase) {
            return; // superseded, or he already has it from another voice
        }
        double miss = p.missBase * (1 - skill[h].teamwork)
                + ((flags & VoiceComponent.CONFUSED) != 0 ? p.confusedMiss : 0);
        if ((flags & VoiceComponent.DEAD_BALL) != 0) {
            miss *= p.deadBallRelayFactor;
        }
        if (u < miss) {
            v.ordersMissed++;
            return;
        }
        v.ordersHeard++;
        v.knownPhase[h] = phase;
        int hops = v.dHops[r] + 1;
        if (hops < p.relayMaxHops && skill[h].leadership > p.relayLeaderMin) {
            shout(Shout.CAPTAIN_ORDER, h, -1, phase, hops, flags & VoiceComponent.DEAD_BALL, tick);
        }
    }

    /**
     * Section 4: a side's new phase in play is called by its captain; a dead ball (or a side with no captain on the
     * field) everyone sees at once. The first phase after a dead ball was called at the stoppage (the safe moment).
     */
    private void relayPhases(long tick) {
        if (!p.relay) {
            return;
        }
        for (int t = 0; t < 2; t++) {
            TeamPhaseComponent ph = phases[t];
            int cur = ph.phase;
            int before = voice.orderedPhase[t];
            if (before == cur) {
                continue;
            }
            voice.orderedPhase[t] = cur;
            int captain = TeamPhase.of(cur).deadBall() ? -1 : captain(t);
            if (captain >= 0 && tick - voice.lastCall[t * Shout.KINDS + Shout.CAPTAIN_ORDER] < orderGap) {
                captain = -1; // CAL-C: he called a moment ago; the men read this change for themselves
            }
            if (captain < 0) {
                for (int i = 0; i < cached; i++) {
                    if (side[i] == t) {
                        voice.knownPhase[i] = cur;
                    }
                }
                continue;
            }
            voice.knownPhase[captain] = cur;
            boolean afterDead = before < 0 || TeamPhase.of(before).deadBall();
            shout(Shout.CAPTAIN_ORDER, captain, -1, cur, 0, afterDead ? VoiceComponent.DEAD_BALL : 0, tick);
        }
    }

    /** The captain: side t's man on the field with the best leadership (the first in player order on a tie). */
    private int captain(int t) {
        int best = -1;
        double lead = -1;
        for (int i = 0; i < cached; i++) {
            if (side[i] == t && onField(i) && skill[i].leadership > lead) {
                lead = skill[i].leadership;
                best = i;
            }
        }
        return best;
    }

    // ---- appeals (section 5) -----------------------------------------------------------------------------------------

    @Override
    public boolean heard(OfficialComponent[] officials, int count, double x, double y, int appealingTeam) {
        if (voice == null) {
            return true;
        }
        long tick = world.tickCount();
        int speaker = nearestOf(appealingTeam, x, y);
        int entry = speaker >= 0 ? log.add(tick, Shout.HOWS_THAT, appealingTeam, body[speaker].slot, x, y, -1)
                : log.add(tick, Shout.HOWS_THAT, appealingTeam, -1, x, y, -1);
        voice.shouts++;
        voice.shoutsByKind[Shout.HOWS_THAT]++;
        for (int round = 0; round < 2; round++) {
            double range = p.appealRangeM * (round == 0 ? 1 : p.appealRepeatGain);
            for (int k = 0; k < count; k++) {
                OfficialComponent o = officials[k];
                double r = Hearing.ratio(range, 1, noiseAt(o.x, o.y), p.noiseFactor, dist(o.x, o.y, x, y));
                if (Hearing.band(r, p.confusedFloor) != Hearing.LOST) {
                    log.setBand(entry, round == 0 ? Hearing.UNDERSTOOD : Hearing.CONFUSED);
                    voice.appealsHeard++;
                    if (round == 1) {
                        voice.appealsRepeated++;
                    }
                    return true;
                }
            }
        }
        voice.appealsUnheard++;
        return false;
    }

    /**
     * The home crowd's pressure at a ground point, 0..1: within {@link CrowdSystem#REACH_M}, each section by nearness,
     * density, how worked up it is (either way) and how much it is the home side's.
     */
    @Override
    public double homePressure(double x, double y) {
        CrowdComponent c = crowd;
        if (voice == null || c == null) {
            return 0;
        }
        double sum = 0;
        double norm = 0;
        for (int i = 0; i < c.count; i++) {
            double d = dist(c.x[i], c.y[i], x, y);
            if (d >= CrowdSystem.REACH_M) {
                continue;
            }
            double w = 1 - d / CrowdSystem.REACH_M;
            sum += w * c.density[i] * Math.abs(c.mood[i]) * (2 * c.homeShare[i] - 1);
            norm += w;
        }
        double v = norm > 0 ? sum / norm : 0;
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    @Override
    public void decided(boolean leanDecided, boolean crowdSwayed) {
        if (voice != null) {
            voice.leanDecided += leanDecided ? 1 : 0;
            voice.crowdSwayed += crowdSwayed ? 1 : 0;
        }
    }

    // ---- helpers -------------------------------------------------------------------------------------------------------

    /** The crowd's noise at a ground point (0 with no crowd or no field). */
    public double noiseAt(double x, double y) {
        CrowdComponent c = crowd;
        return c == null || c.noise == null ? 0 : c.noise.at(x, y);
    }

    private int nearestOf(int t, double x, double y) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < cached; i++) {
            if (side[i] != t || !onField(i)) {
                continue;
            }
            double d = dist(body[i].x, body[i].y, x, y);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    private Position.Line line(int i) {
        TeamTacticsComponent tc = tactics[side[i]];
        int slot = tc.slotOf[body[i].slot];
        return slot == TeamTacticsComponent.NO_SLOT ? null : tc.shape.slot(slot).position().getLine();
    }

    /** The pitch's half length, m (the shot distance is measured to the goal centre). */
    public void setPitch(com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry pitch) {
        this.halfLength = pitch.halfLength();
    }

    private boolean onField(int i) {
        return injury[i] == null || !injury[i].isOff();
    }

    private static double dist(double ax, double ay, double bx, double by) {
        double dx = ax - bx;
        double dy = ay - by;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private void cache() {
        int n = players.refresh();
        body = players.body;
        perception = players.perception;
        injury = players.injury;
        skill = players.skill;
        athlete = players.athlete;
        brain = players.brain;
        side = new int[n];
        emit = new RandomSource[n];
        hear = new RandomSource[n];
        relayRnd = new RandomSource[n];
        for (int i = 0; i < n; i++) {
            side[i] = body[i].team.ordinal();
            int idx = players.index[i];
            emit[i] = world.random().fork("voice:emit:" + idx);
            hear[i] = world.random().fork("voice:hear:" + idx);
            relayRnd[i] = world.random().fork("voice:relay:" + idx);
        }
        if (voice != null && voice.n != n) {
            throw new IllegalStateException("voice sized for " + voice.n + " players, " + n + " on the roster");
        }
        cached = n;
    }
}
