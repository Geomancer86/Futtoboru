package com.rndmodgames.futtoboru.match.ecs.events;

import com.rndmodgames.futtoboru.match.ecs.Families;

import java.util.Arrays;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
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
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * Event detection (E-17, docs/design/MATCH_ENGINE_ECS.md §5.1): after each tick, reads that tick's
 * {@link ActionRecord}s, {@link ContactRecord}s and {@link LawRecord}s plus the ball, and appends what happened to a
 * {@link MatchEventLog}. It only reads simulation state and draws no random numbers, so it never changes a simulated
 * bit (the state hash and the goldens are the same with or without it). Per tick it allocates nothing.
 *
 * What it notes (level in brackets, D19-9):
 * <ul>
 * <li>KICK_OFF from the restart taken at the centre [key when it opens a half, else full];</li>
 * <li>SHOT: a kick with the SHOT intent, or a header aimed at the goal mouth [extended]; SAVE: the defending keeper
 *     the next man to play a shot, within {@link #SAVE_WINDOW_SECONDS} [extended];</li>
 * <li>GOAL with the last man to play the ball (own goal when he is of the other side) and DISPUTED_GOAL with both
 *     umpires' votes and the referee's [key];</li>
 * <li>OFFSIDE_APPEAL and FOUL (charges, handball, carrying) with the votes [extended when given, full when refused];
 *     SENDING_OFF [key];</li>
 * <li>INJURY from a contact: knock [extended], passenger or carried off [key]; LACE_CUT [key];</li>
 * <li>HEAVY_BALL once the wet leather has gained {@link #HEAVY_BALL_GAIN} of its dry mass [extended];</li>
 * <li>HALF_TIME and FULL_TIME with the score [key];</li>
 * <li>EV-POST ({@link ChanceDetector}): WOODWORK when the ball strikes a post or the bar in play [key], NEAR_MISS
 *     when an untouched shot goes out close to the frame [extended], and the big-save mark of a SAVE;</li>
 * <li>MD-02h, for the team stats of a match nobody watched ({@link StatsDetector}) [full, no reporter's line]: PASS,
 *     CHARGE (fair, forbidden, ball won), CORNER, FREE_KICK and BALL_CONTROL;</li>
 * <li>ECS-PEN-TAKER: PENALTY once a penalty kick (from 1891) is settled: scored, saved by the keeper, or missed (out,
 *     the woodwork and back, any other touch first) [key]; PEN-WHISTLE: PENALTY_AWARDED on the tick the penalty is
 *     given, appealed or the referee's own call [full].</li>
 * </ul>
 */
public final class MatchEventDetector {

    /** A keeper's touch this long after a shot (and nobody else's in between) is a save. */
    public static final double SAVE_WINDOW_SECONDS = 4.0;
    /** Share of the dry mass the ball must gain from water to be called heavy (BKP §1.3: up to 0.31). */
    public static final double HEAVY_BALL_GAIN = 0.15;
    /** A header aimed this close to the goal line, within the posts plus this margin, is a shot (m). */
    static final double HEADER_GOAL_MARGIN_M = 1.5;

    private final MatchWorld world;
    private final PitchGeometry pitch;
    private final BallComponent ball;
    private final Entity ballEntity;
    private final PlayStateComponent play;
    private final ActionSystem actions;
    private final ContactSystem contacts;
    private final LawsSystem laws;
    private final BallSystem ballSystem;
    private final MatchEventLog log;
    private final double heavyMassKg;
    private final long saveWindowTicks;

    /** By creation index: team ordinal (-1 not a player), slot, athlete. */
    private final int[] teamOf;
    private final int[] slotOf;
    private final AthleteComponent[] athleteOf;
    /** MD-02h: the stat events. */
    private final StatsDetector stats;
    /** EV-POST: woodwork, near misses, big saves. */
    private final ChanceDetector chances;
    /** The ball was in play at the end of the last tick (the start of this one). */
    private boolean wasInPlay;
    /** The ball's possession once it exists ({@link #possession()}). */
    private PossessionComponent possession;

    /** E-23: notes the toss at tick 0 (call once, before the first tick). */
    public void logToss(com.rndmodgames.futtoboru.match.ecs.pitch.Team winner,
            com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd defends) {
        log.add(0, MatchEventType.TOSS, winner.ordinal(), -1, -1, 0, 0, defends.ordinal());
    }

    private boolean nextKickOffOpens = true;
    private boolean heavyLogged;
    private int shotTeam = -1;
    private int shotRef = -1;
    private long shotTick;
    /** ECS-PEN-TAKER: a penalty kick taken and not settled yet: its side (-1 none), taker ref, tick, spot. */
    private int penTeam = -1;
    private int penRef = -1;
    private long penTick;
    private double penX, penY;

    /**
     * Call once the world is fully set up (players, ball, officials, play state, AI) and before the first tick.
     *
     * @param conditions the ground and weather (kept in the log for the report)
     * @param dryMassKg  the ball's dry mass
     */
    public MatchEventDetector(MatchWorld world, PitchGeometry pitch, Entity ballEntity, PlayStateComponent play,
            PitchConditions conditions, int halfMinutes, double dryMassKg) {
        this.world = world;
        this.pitch = pitch;
        this.ballEntity = ballEntity;
        this.ball = ballEntity.getComponent(BallComponent.class);
        this.play = play;
        this.actions = world.engine().getSystem(ActionSystem.class);
        this.contacts = world.engine().getSystem(ContactSystem.class);
        this.laws = world.engine().getSystem(LawsSystem.class);
        this.ballSystem = world.engine().getSystem(BallSystem.class);
        int tickHz = (int) Math.round(1.0 / world.tickSeconds());
        Surface surface = conditions != null ? conditions.surfaceAt(0, 0) : null;
        int wet = conditions != null ? (int) Math.round(conditions.wetness() * 1000) : 0;
        this.log = new MatchEventLog(tickHz, halfMinutes, surface != null ? surface.ordinal() : -1, wet);
        this.heavyMassKg = dryMassKg * (1 + HEAVY_BALL_GAIN);
        this.heavyLogged = ball != null && ball.massKg >= heavyMassKg;
        this.saveWindowTicks = Math.round(SAVE_WINDOW_SECONDS * tickHz);

        int n = 0;
        ImmutableArray<Entity> all = world.engine().getEntitiesFor(Families.all(IdentityComponent.class));
        for (Entity e : all) {
            n = Math.max(n, e.getComponent(IdentityComponent.class).index + 1);
        }
        teamOf = new int[n];
        slotOf = new int[n];
        athleteOf = new AthleteComponent[n];
        Arrays.fill(teamOf, -1);
        Arrays.fill(slotOf, -1);
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, IdentityComponent.class))) {
            int index = e.getComponent(IdentityComponent.class).index;
            BodyComponent body = e.getComponent(BodyComponent.class);
            teamOf[index] = body.team.ordinal();
            slotOf[index] = body.slot;
            athleteOf[index] = e.getComponent(AthleteComponent.class);
        }
        this.stats = new StatsDetector(teamOf, slotOf, log);
        this.chances = new ChanceDetector(log, pitch.halfLength(), pitch.goalMouthHalfWidth(),
                pitch.crossbarUndersideZ(), world.params().ballRadiusM,
                team -> play.attackSign(com.rndmodgames.futtoboru.match.ecs.pitch.Team.values()[team]));
        this.wasInPlay = play.inPlay();
    }

    /** The events so far. */
    public MatchEventLog log() {
        return log;
    }

    /** Reads the tick just run ({@code world.tickCount() - 1}). */
    public void afterTick() {
        long now = world.tickCount() - 1;
        PossessionComponent poss = possession();
        stats.ballControl(poss != null ? poss.lastTouchTeam : -1);
        if (actions != null) {
            for (int k = 0, n = actions.recordCount(); k < n; k++) {
                ActionRecord r = actions.record(k);
                if (r.tick == now) {
                    action(r, now);
                }
            }
        }
        if (contacts != null) {
            for (int k = 0, n = contacts.contactCount(); k < n; k++) {
                ContactRecord c = contacts.contact(k);
                if (c.tick == now) {
                    contact(c, now);
                }
            }
        }
        if (ballSystem != null && ballSystem.frameContactThisTick() && ballSystem.contactMember() != null) {
            chances.woodwork(now, ballSystem.contactX(), ballSystem.contactY(), ballSystem.contactMember().ordinal(),
                    poss != null ? poss.lastTouchTeam : -1, poss != null ? ref(poss.lastTouchIndex) : -1, shotTeam,
                    shotRef, wasInPlay);
        }
        if (laws != null) {
            for (int k = 0, n = laws.recordCount(); k < n; k++) {
                LawRecord r = laws.record(k);
                if (r.tick == now) {
                    law(r, now);
                }
            }
        }
        if (!heavyLogged && ball != null && ball.massKg >= heavyMassKg) {
            heavyLogged = true;
            log.add(now, MatchEventType.HEAVY_BALL, -1, -1, -1, ball.x, ball.y, (int) Math.round(ball.massKg * 1000));
        }
        wasInPlay = play.inPlay();
    }

    /** The ball's possession, looked up once it exists (E-19c: no class-keyed lookup per tick). */
    private PossessionComponent possession() {
        if (possession == null) {
            possession = ballEntity.getComponent(PossessionComponent.class);
        }
        return possession;
    }

    // ---- ball actions -----------------------------------------------------------------------------------------------

    private void action(ActionRecord r, long now) {
        if (r.outcome == ActionRecord.RELEASED_CARRY_LIMIT || r.outcome == ActionRecord.DROPPED_KNOCKED_DOWN) {
            return;
        }
        stats.action(r, now);
        chances.touched();
        int ref = ref(r.actor);
        if (penTeam >= 0 && now > penTick) {
            AthleteComponent k = r.actor >= 0 && r.actor < athleteOf.length ? athleteOf[r.actor] : null;
            boolean saved = r.team != penTeam && k != null && k.isKeeper();            settlePenalty(now, saved ? MatchEvent.PENALTY_SAVED : MatchEvent.PENALTY_MISSED, saved ? ref : -1);
        }
        if (shotTeam >= 0) {
            AthleteComponent a = r.actor >= 0 && r.actor < athleteOf.length ? athleteOf[r.actor] : null;
            if (r.team != shotTeam && a != null && a.isKeeper() && now - shotTick <= saveWindowTicks) {
                log.add(now, MatchEventType.SAVE, r.team, ref, shotRef, r.beforeX, r.beforeY,
                        r.outcome | (chances.bigSave(r) ? MatchEvent.BIG_SAVE : 0));
            }
            shotTeam = -1;
        }
        if (r.laceCut) {
            log.add(now, MatchEventType.LACE_CUT, r.team, ref, -1, r.beforeX, r.beforeY, 0);
        }
        boolean shot = (r.outcome == ActionRecord.KICKED && r.intent == ActionIntent.SHOT)
                || (r.outcome == ActionRecord.HEADED && headerAtGoal(r));
        if (shot) {
            double speed = Math.sqrt(r.afterVx * r.afterVx + r.afterVy * r.afterVy + r.afterVz * r.afterVz);
            int data = (r.outcome == ActionRecord.HEADED ? 1 : 0) | ((int) Math.min(4000, Math.round(speed * 10)) << 1);
            log.add(now, MatchEventType.SHOT, r.team, ref, -1, r.beforeX, r.beforeY, data);
            shotTeam = r.team;
            shotRef = ref;
            shotTick = now;
            chances.shot();
        }
    }

    private boolean headerAtGoal(ActionRecord r) {
        if (r.team < 0 || r.team > 1) {
            return false;
        }
        int sign = play.attackSign(com.rndmodgames.futtoboru.match.ecs.pitch.Team.values()[r.team]);
        return r.targetX * sign >= pitch.halfLength() - HEADER_GOAL_MARGIN_M
                && Math.abs(r.targetY) <= pitch.goalMouthHalfWidth() + HEADER_GOAL_MARGIN_M;
    }

    // ---- contacts ---------------------------------------------------------------------------------------------------

    private void contact(ContactRecord c, long now) {
        stats.contact(c, now);
        if (c.aInjury > 0) {
            injury(c.a, c.b, c.aInjury, c, now);
        }
        if (c.bInjury > 0) {
            injury(c.b, c.a, c.bInjury, c, now);
        }
    }

    private void injury(int hurt, int other, int severity, ContactRecord c, long now) {
        int team = team(hurt);
        if (team < 0) {
            return;
        }
        log.add(now, MatchEventType.INJURY, team, ref(hurt), ref(other), c.x, c.y,
                Math.max(MatchEvent.KNOCK, Math.min(MatchEvent.CARRIED_OFF, severity)));
    }

    // ---- laws -------------------------------------------------------------------------------------------------------

    private void law(LawRecord r, long now) {
        stats.law(r, now);
        switch (r.type) {
            case LawRecord.RESTART_TAKEN:
                if (r.restartType == RestartType.KICK_OFF.ordinal()) {
                    log.add(now, MatchEventType.KICK_OFF, r.restartTeam, ref(r.offender), -1, r.x, r.y,
                            nextKickOffOpens ? 1 : 0);
                    nextKickOffOpens = false;
                } else if (r.restartType == RestartType.PENALTY_KICK.ordinal()) {
                    penTeam = r.restartTeam;
                    penRef = ref(r.offender);
                    penTick = now;
                    penX = r.x;
                    penY = r.y;
                }
                break;
            case LawRecord.GOAL:
                shotTeam = -1;
                settlePenaltyAtGoal(r, now);
                goal(r, now, false);
                break;
            case LawRecord.DISPUTED_GOAL: {
                shotTeam = -1;
                settlePenaltyAtGoal(r, now);
                int data = votes(r, 0) | (r.scoringTeam >= 0 ? MatchEvent.GOAL_STOOD : 0);
                log.add(now, MatchEventType.DISPUTED_GOAL, r.appealingTeam, -1, -1, r.x, r.y, data);
                if (r.scoringTeam >= 0) {
                    goal(r, now, true);
                }
                break;
            }
            case LawRecord.OUT_OF_PLAY:
                settlePenalty(now, MatchEvent.PENALTY_MISSED, -1);
                if (shotTeam >= 0) {
                    chances.outOfPlay(now, r.x, r.y, r.z, shotTeam, shotRef);
                }
                shotTeam = -1;
                break;
            case LawRecord.OFFSIDE:
                if (r.appealed) {
                    log.add(now, MatchEventType.OFFSIDE_APPEAL, r.appealingTeam, ref(r.offender), -1, r.x, r.y,
                            votes(r, 0));
                }
                break;
            case LawRecord.FOUL:
            case LawRecord.HANDBALL:
            case LawRecord.CARRYING:
                if (r.appealed) {
                    int kind = r.type == LawRecord.HANDBALL ? MatchEvent.FOUL_HANDBALL
                            : r.type == LawRecord.CARRYING ? MatchEvent.FOUL_CARRYING : r.foulKind;
                    log.add(now, MatchEventType.FOUL, team(r.offender), ref(r.offender), ref(r.victim), r.x, r.y,
                            votes(r, kind));
                }
                // PEN-WHISTLE: the award itself, appealed or the referee's own call, on the tick it is given
                if (r.given && r.restartType == RestartType.PENALTY_KICK.ordinal()) {
                    log.add(now, MatchEventType.PENALTY_AWARDED, r.restartTeam, ref(r.offender), ref(r.victim), r.x,
                            r.y, r.type);
                }
                break;
            case LawRecord.SENDING_OFF:
                log.add(now, MatchEventType.SENDING_OFF, team(r.offender), ref(r.offender), -1, r.x, r.y, 0);
                break;
            case LawRecord.HALF_TIME:
                shotTeam = -1;
                settlePenalty(now, MatchEvent.PENALTY_MISSED, -1);
                nextKickOffOpens = true;
                log.add(now, MatchEventType.HALF_TIME, -1, -1, -1, 0, 0, score());
                break;
            case LawRecord.FULL_TIME:
                shotTeam = -1;
                settlePenalty(now, MatchEvent.PENALTY_MISSED, -1);
                log.add(now, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, score() | wasteBits());
                break;
            default:
                break;
        }
    }

    /** ECS-PEN-TAKER: a goal (or a disputed one) settles a pending kick: scored when it counts for the kicking side. */
    private void settlePenaltyAtGoal(LawRecord r, long now) {
        settlePenalty(now, r.scoringTeam >= 0 && r.scoringTeam == penTeam ? MatchEvent.PENALTY_SCORED
                : MatchEvent.PENALTY_MISSED, -1);
    }

    /** ECS-PEN-TAKER: logs the pending penalty kick (if any) with its result and clears it. */
    private void settlePenalty(long now, int result, int keeperRef) {
        if (penTeam < 0) {
            return;
        }
        log.add(now, MatchEventType.PENALTY, penTeam, penRef, keeperRef, penX, penY, result);
        penTeam = -1;
    }

    private void goal(LawRecord r, long now, boolean disputed) {
        PossessionComponent poss = possession();
        int index = com.rndmodgames.futtoboru.match.ecs.action.GoalCredit.creditedIndex(poss, r.scoringTeam, now,
                world.tickSeconds()); // FIX-REV88-D: a keeper's touch or a deflection on a shot is the shooter's
        int team = team(index);
        boolean own = team >= 0 && team != r.scoringTeam;
        log.add(now, MatchEventType.GOAL, r.scoringTeam, ref(index), -1, r.x, r.y,
                (own ? 1 : 0) | (disputed ? 2 : 0));
        nextKickOffOpens = false;
    }

    private static int votes(LawRecord r, int kind) {
        return MatchEvent.appeal(r.homeUmpireVote, r.awayUmpireVote, r.refereeCalled, r.refereeVote, r.given, kind)
                | (r.leanDecided ? MatchEvent.LEAN_DECIDED : 0) | (r.crowdSwayed ? MatchEvent.CROWD_SWAYED : 0)
                | (r.flagLeanDecided ? MatchEvent.FLAG_LEAN : 0);
    }

    private int score() {
        return Math.min(255, play.homeGoals) | (Math.min(255, play.awayGoals) << 8);
    }

    /** TAC66-28 (placeholder D30): the seconds of slowed dead balls a side must pile up for the report to say so. */
    static final int WASTE_NOTED_SECONDS = 40;

    /** TAC66-28: the time-wasting the referee met, in the FULL_TIME data's upper bits ({@link MatchEvent#WASTE_SHIFT}). */
    private int wasteBits() {
        int bits = 0;
        for (int t = 0; t < 2; t++) {
            bits |= Math.min(3, play.wasteCautions[t]) << (2 * t);
            if (play.wastedTicks[t] >= (long) WASTE_NOTED_SECONDS * log.tickHz()) {
                bits |= 1 << (4 + t);
            }
        }
        return bits << MatchEvent.WASTE_SHIFT;
    }

    private int team(int index) {
        return index >= 0 && index < teamOf.length ? teamOf[index] : -1;
    }

    private int ref(int index) {
        int team = team(index);
        return team < 0 ? -1 : MatchEvent.ref(team, slotOf[index]);
    }
}
