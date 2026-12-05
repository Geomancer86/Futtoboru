package com.rndmodgames.futtoboru.match.ecs.events;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * MD-02h (STAT-01): the stat events of the stored log, so a match nobody watched carries the same team stats as a
 * watched one (docs/design/MATCH_DAY.md §2.3). Fed by {@link MatchEventDetector} with each tick's records, in the order
 * actions, contacts, laws; the rules are those of the live tally ({@code MatchStats.Tally}, MD-02f):
 * <ul>
 * <li>PASS: a kick with the PASS or CROSS intent, settled by the next ball action (found when that man is a team-mate,
 *     not the passer) or by a stoppage (not found); the passer meeting it again within {@link #REKICK_TICKS} means it
 *     never left him: no pass. PASS-WHY: a cross or a lofted pass carries {@link MatchEvent#PASS_LONG} (a long ball,
 *     see {@link #isLongBall}); a clearance is no pass at all;</li>
 * <li>CHARGE: a shoulder put in at a man of the other side, fair or one the laws forbid (from behind, at a protected
 *     keeper); and a ball won: an opponent's touch within {@link #TACKLE_WINDOW_TICKS} of a dribbling touch;</li>
 * <li>CORNER and FREE_KICK as the laws award them; BALL_CONTROL: the ticks each side was last on the ball, at the
 *     break and at full time.</li>
 * </ul>
 * It reads records only, draws nothing and allocates nothing per tick.
 */
public final class StatsDetector {

    /** A ball taken off a man within this many ticks of his dribbling touch is a tackle won (placeholder, D30). */
    public static final long TACKLE_WINDOW_TICKS = 30;
    /**
     * The passer meeting the ball again within this many ticks means it never left his reach (a seeded match shows
     * the AI kicking again 1 to 3 ticks after a pass): the earlier kick is not a pass on its own.
     */
    public static final long REKICK_TICKS = 5;

    private final int[] teamOf;
    private final int[] slotOf;
    private final MatchEventLog log;
    private final long[] ballTicks = new long[2];
    private final long rekickTicks;
    private final long tackleWindowTicks;

    /** The pass in flight: its side, passer and spot, -1 = none. */
    private int passTeam = -1;
    private int passer = -1;
    private long passTick;
    private boolean passLong;
    private double passX, passY;
    /** The last dribbling touch: its side, man and tick, -1 = none. */
    private int dribbleTeam = -1;
    private int dribbler = -1;
    private long dribbleTick;

    /**
     * @param teamOf {@code Team.ordinal()} by creation index, -1 not a player
     * @param slotOf sheet slot by creation index
     */
    StatsDetector(int[] teamOf, int[] slotOf, MatchEventLog log) {
        this.teamOf = teamOf;
        this.slotOf = slotOf;
        this.log = log;
        // E-19d: the windows keep their time at the log's tick rate (tuned at 30 Hz)
        int hz = log.tickHz();
        this.rekickTicks = hz == 30 ? REKICK_TICKS : Math.max(1, Math.round(REKICK_TICKS * hz / 30.0));
        this.tackleWindowTicks = hz == 30 ? TACKLE_WINDOW_TICKS : Math.max(1, Math.round(TACKLE_WINDOW_TICKS * hz / 30.0));
    }

    /** One tick played with the ball last touched by {@code team} (-1 nobody yet). */
    void ballControl(int team) {
        if (team >= 0 && team < 2) {
            ballTicks[team]++;
        }
    }

    /** One ball action: settles the pass in flight, notes a ball won off a dribbler, starts a new pass. */
    void action(ActionRecord r, long now) {
        if (r.outcome == ActionRecord.RELEASED_CARRY_LIMIT || r.outcome == ActionRecord.DROPPED_KNOCKED_DOWN
                || r.team < 0 || r.team > 1) {
            return;
        }
        if (passTeam >= 0 && r.actor == passer && r.tick - passTick <= rekickTicks) {
            passTeam = -1; // the ball never left his feet: his next action is what he did with it
        }
        if (passTeam >= 0) {
            boolean found = r.actor != passer && r.team == passTeam;
            settlePass(now, found, ref(r.actor));
        }
        if (dribbleTeam >= 0 && r.team != dribbleTeam && !r.handled && r.tick - dribbleTick <= tackleWindowTicks) {
            log.add(now, MatchEventType.CHARGE, r.team, ref(r.actor), ref(dribbler), r.beforeX, r.beforeY,
                    MatchEvent.BALL_WON);
        }
        if (r.outcome == ActionRecord.KICKED && (r.intent == ActionIntent.PASS || r.intent == ActionIntent.CROSS)) {
            passTeam = r.team;
            passer = r.actor;
            passTick = r.tick;
            passLong = isLongBall(r);
            passX = r.beforeX;
            passY = r.beforeY;
        }
        if (r.intent == ActionIntent.DRIBBLE_TOUCH && !r.handled) {
            dribbleTeam = r.team;
            dribbler = r.actor;
            dribbleTick = r.tick;
        } else {
            dribbleTeam = -1;
        }
    }

    /** One body impact between the two sides: each shoulder put in is a charge, fair or not. */
    void contact(ContactRecord c, long now) {
        int ta = team(c.a);
        int tb = team(c.b);
        if (ta < 0 || tb < 0 || ta == tb) {
            return;
        }
        if (c.aCharged) {
            boolean foul = c.bHitFromBehind || (c.bKeeper && c.keeperProtected);
            log.add(now, MatchEventType.CHARGE, ta, ref(c.a), ref(c.b), c.x, c.y,
                    foul ? MatchEvent.CHARGE_FORBIDDEN : MatchEvent.CHARGE_FAIR);
        }
        if (c.bCharged) {
            boolean foul = c.aHitFromBehind || (c.aKeeper && c.keeperProtected);
            log.add(now, MatchEventType.CHARGE, tb, ref(c.b), ref(c.a), c.x, c.y,
                    foul ? MatchEvent.CHARGE_FORBIDDEN : MatchEvent.CHARGE_FAIR);
        }
    }

    /**
     * One decision of the laws: a stoppage ends the pass in flight unfound; corners and free kicks; the ball-control
     * time at the break and at full time (before the whistle's own event).
     */
    void law(LawRecord r, long now) {
        if (r.type != LawRecord.RESTART_TAKEN && (r.restartType >= 0 || r.type == LawRecord.HALF_TIME
                || r.type == LawRecord.FULL_TIME)) {
            if (passTeam >= 0) {
                settlePass(now, false, -1);
            }
            dribbleTeam = -1;
        }
        if (r.type == LawRecord.HALF_TIME || r.type == LawRecord.FULL_TIME) {
            for (int side = 0; side < 2; side++) {
                log.add(now, MatchEventType.BALL_CONTROL, side, -1, -1, 0, 0, (int) Math.min(Integer.MAX_VALUE,
                        ballTicks[side]));
            }
        }
        if (r.restartTeam < 0 || r.restartTeam > 1) {
            return;
        }
        if (r.type == LawRecord.OUT_OF_PLAY && r.restartType == RestartType.CORNER_KICK.ordinal()) {
            log.add(now, MatchEventType.CORNER, r.restartTeam, -1, -1, r.restartX, r.restartY, 0);
        } else if (r.restartType == RestartType.FREE_KICK.ordinal() && r.given && (r.type == LawRecord.FOUL
                || r.type == LawRecord.HANDBALL || r.type == LawRecord.CARRYING || r.type == LawRecord.OFFSIDE)) {
            log.add(now, MatchEventType.FREE_KICK, r.restartTeam, -1, -1, r.restartX, r.restartY, r.type);
        }
    }

    private void settlePass(long now, boolean found, int next) {
        log.add(now, MatchEventType.PASS, passTeam, ref(passer), next, passX, passY,
                (found ? MatchEvent.PASS_FOUND : 0) | (passLong ? MatchEvent.PASS_LONG : 0));
        passTeam = -1;
    }

    /**
     * PASS-WHY: a counted kick is a long ball, not a pass along the ground, when it is a cross or a lofted pass (aimed
     * to arrive above the ground). The live tally ({@code MatchStats.Tally}) splits by the same rule.
     */
    public static boolean isLongBall(ActionRecord r) {
        return r.intent == ActionIntent.CROSS || r.intent == ActionIntent.PASS && r.targetZ > 0;
    }

    private int team(int index) {
        return index >= 0 && index < teamOf.length ? teamOf[index] : -1;
    }

    private int ref(int index) {
        int team = team(index);
        return team < 0 ? -1 : MatchEvent.ref(team, slotOf[index]);
    }
}
