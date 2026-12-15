package com.rndmodgames.futtoboru.engine.report;

import com.rndmodgames.futtoboru.match.ecs.Families;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.StatsDetector;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * F-12: the team stats of one match, headless. Read from the stored event log ({@link MatchEvents#of}), or live from the
 * running world (a {@link Tally}); an instant match has its goals only. A value the source cannot tell is
 * {@link #UNKNOWN} (shown as a dash). MD-02h: a log written since then keeps passes, charges, corners, free kicks and
 * ball-control time itself, so the stats of a match nobody watched equal the live tally's; an older log gives
 * estimated possession and leaves those rows unknown.
 */
public final class MatchStats {

    public static final int UNKNOWN = -1;

    /** One line of the stats; {@code fromYear} is the first season it exists in (corners 1872). */
    public enum Row {
        POSSESSION("stats_possession", 0), GOALS("stats_goals", 0), SHOTS("stats_shots", 0),
        ON_TARGET("stats_on_target", 0), PASSES("stats_passes", 0), PASSES_FOUND("stats_passes_found", 0),
        PASS_PERCENT("stats_pass_percent", 0), LONG_BALLS("stats_long_balls", 0), LONG_FOUND("stats_long_found", 0),
        CORNERS("stats_corners", 1872), FREE_KICKS("stats_free_kicks", 0),
        FOULS("stats_fouls", 0), FAIR_CHARGES("stats_fair_charges", 0), CHARGES("stats_charges", 0),
        TACKLES("stats_tackles", 0), OFFSIDES("stats_offsides", 0), SAVES("stats_saves", 0),
        INJURIES("stats_injuries", 0),
        /** INST-PAR: the substitutes who came on (from the match's own record, whichever engine played it). */
        SUBS("stats_subs", 0);

        /** @return true when the value is a percent */
        public boolean percent() {
            return this == POSSESSION || this == PASS_PERCENT;
        }

        private final String labelKey;
        private final int fromYear;

        Row(String labelKey, int fromYear) {
            this.labelKey = labelKey;
            this.fromYear = fromYear;
        }

        public String labelKey() {
            return labelKey;
        }
    }

    private final int[][] values = new int[2][Row.values().length];

    private MatchStats() {
        Arrays.fill(values[0], UNKNOWN);
        Arrays.fill(values[1], UNKNOWN);
    }

    /** @return the rows that exist in the season of {@code year} (0 = unknown: all) */
    public static List<Row> rows(int year) {
        List<Row> out = new ArrayList<>();
        for (Row r : Row.values()) {
            if (year <= 0 || year >= r.fromYear) {
                out.add(r);
            }
        }
        return out;
    }

    /** @return the value of a side, {@link #UNKNOWN} when not known */
    public int value(Row row, boolean home) {
        return values[home ? 0 : 1][row.ordinal()];
    }

    private void set(Row row, int home, int away) {
        values[0][row.ordinal()] = home;
        values[1][row.ordinal()] = away;
    }

    /** @return true when only the goals are known (an instant match) */
    public boolean goalsOnly() {
        return value(Row.SHOTS, true) == UNKNOWN;
    }

    /** The rows of the first saved form, in its order (F-12). */
    private static final Row[] T1_ROWS = { Row.POSSESSION, Row.GOALS, Row.SHOTS, Row.ON_TARGET, Row.CORNERS,
            Row.FREE_KICKS, Row.FOULS, Row.CHARGES, Row.OFFSIDES, Row.SAVES, Row.INJURIES };
    /** MD-02f: the rows of {@code T2:}, in its order: those of {@code T1:} then passes and charges. Never reorder. */
    private static final Row[] T2_ROWS = { Row.POSSESSION, Row.GOALS, Row.SHOTS, Row.ON_TARGET, Row.CORNERS,
            Row.FREE_KICKS, Row.FOULS, Row.CHARGES, Row.OFFSIDES, Row.SAVES, Row.INJURIES, Row.PASSES,
            Row.PASSES_FOUND, Row.PASS_PERCENT, Row.FAIR_CHARGES, Row.TACKLES };
    /**
     * PASS-WHY: the rows of {@code T3:}: those of {@code T2:} then the long balls. In {@code T3:} the passes are those
     * along the ground only; in {@code T2:} they held the long balls too (no long-ball rows). Never reorder.
     */
    private static final Row[] T3_ROWS = { Row.POSSESSION, Row.GOALS, Row.SHOTS, Row.ON_TARGET, Row.CORNERS,
            Row.FREE_KICKS, Row.FOULS, Row.CHARGES, Row.OFFSIDES, Row.SAVES, Row.INJURIES, Row.PASSES,
            Row.PASSES_FOUND, Row.PASS_PERCENT, Row.FAIR_CHARGES, Row.TACKLES, Row.LONG_BALLS, Row.LONG_FOUND };
    /**
     * INST-PAR: the rows of {@code T4:}: those of {@code T3:} then the substitutes used. Both engines save this form
     * (the instant result its own estimate of shots, corners and possession), so no screen reads which engine played.
     * Never reorder.
     */
    private static final Row[] T4_ROWS = { Row.POSSESSION, Row.GOALS, Row.SHOTS, Row.ON_TARGET, Row.CORNERS,
            Row.FREE_KICKS, Row.FOULS, Row.CHARGES, Row.OFFSIDES, Row.SAVES, Row.INJURIES, Row.PASSES,
            Row.PASSES_FOUND, Row.PASS_PERCENT, Row.FAIR_CHARGES, Row.TACKLES, Row.LONG_BALLS, Row.LONG_FOUND,
            Row.SUBS };
    private static final String T1 = "T1:";
    private static final String T2 = "T2:";
    private static final String T3 = "T3:";
    private static final String T4 = "T4:";

    /** The saved form: {@code "T4:"} and the home then away values of every row of {@code T4:}, comma separated. */
    public String encode() {
        StringBuilder sb = new StringBuilder(T4);
        for (int side = 0; side < 2; side++) {
            for (Row r : T4_ROWS) {
                sb.append(sb.length() > T4.length() ? "," : "").append(values[side][r.ordinal()]);
            }
        }
        return sb.toString();
    }

    /**
     * @return the stats of a saved form ({@code T3:}, or the older {@code T2:}/{@code T1:} whose missing rows stay
     *         unknown), null when it is not one this version reads
     */
    public static MatchStats decode(String saved) {
        if (saved == null) {
            return null;
        }
        Row[] order = saved.startsWith(T4) ? T4_ROWS : saved.startsWith(T3) ? T3_ROWS
                : saved.startsWith(T2) ? T2_ROWS : saved.startsWith(T1) ? T1_ROWS : null;
        if (order == null) {
            return null;
        }
        String[] parts = saved.substring(T2.length()).split(",");
        if (parts.length != 2 * order.length) {
            return null;
        }
        MatchStats s = new MatchStats();
        try {
            for (int i = 0; i < parts.length; i++) {
                s.values[i / order.length][order[i % order.length].ordinal()] = Integer.parseInt(parts[i].trim());
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return s;
    }

    /** @return the stats of a played match: the stored ones, else from its events, else its goals alone */
    public static MatchStats of(Match match) {
        MatchStats stored = match == null ? null : decode(match.getStats());
        if (stored != null) {
            return withSubs(stored, match);
        }
        MatchEventLog log = MatchEvents.of(match);
        if (log != null && log.size() > 0) {
            return withSubs(fromEvents(log, null), match);
        }
        MatchStats s = instant(match == null || match.getHomeGoals() == null ? 0 : match.getHomeGoals(),
                match == null || match.getAwayGoals() == null ? 0 : match.getAwayGoals());
        if (match != null) { // MD-01i: the instant result records its men hurt too
            s.set(Row.INJURIES, sizeOf(match.getHomeInjuries()), sizeOf(match.getAwayInjuries()));
        }
        return withSubs(s, match);
    }

    /**
     * INST-PAR: {@code s} with the substitutes used read from the match's own record (the substitutions both engines
     * write), so the row never depends on the engine or on how old the saved form is. A match with none keeps the
     * stored count (0 from either engine, unknown in an older form).
     */
    static MatchStats withSubs(MatchStats s, Match match) {
        if (s == null || match == null || match.getSubstitutions() == null || match.getSubstitutions().isEmpty()) {
            return s;
        }
        int home = 0;
        int away = 0;
        for (com.rndmodgames.futtoboru.data.Substitution sub : match.getSubstitutions()) {
            if (sub.getClubId() != null && sub.getClubId().equals(match.getHomeClubId())) {
                home++;
            } else if (sub.getClubId() != null && sub.getClubId().equals(match.getAwayClubId())) {
                away++;
            }
        }
        s.set(Row.SUBS, home, away);
        return s;
    }

    /**
     * INST-PAR: the instant result's stats line, the same {@code T4:} fields the ECS engine saves: goals, shots, on
     * target, corners, possession (home percent), men hurt and substitutes used, each {home, away}; the rows the
     * instant result cannot tell (passes, fouls, ...) stay unknown.
     */
    public static MatchStats summary(int[] goals, int[] shots, int[] onTarget, int[] corners, int homePossession,
            int[] injuries, int[] subs) {
        MatchStats s = instant(goals[0], goals[1]);
        s.set(Row.SHOTS, shots[0], shots[1]);
        s.set(Row.ON_TARGET, onTarget[0], onTarget[1]);
        s.set(Row.CORNERS, corners[0], corners[1]);
        s.set(Row.POSSESSION, homePossession, 100 - homePossession);
        s.set(Row.INJURIES, injuries[0], injuries[1]);
        s.set(Row.SUBS, subs[0], subs[1]);
        return s;
    }

    private static int sizeOf(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /**
     * MD-01i: the rows of {@code year} this match has no count of (shown with "the reporter kept no count"). PASS-WHY:
     * a match saved before the split ({@code T2:}) counted its long balls among the passes; its long-ball rows are
     * left out, not listed as uncounted.
     */
    public List<Row> unknownRows(int year) {
        List<Row> out = new ArrayList<>();
        for (Row r : rows(year)) {
            if (foldedIntoPasses(r) || r == Row.SUBS) {
                continue; // INST-PAR: no substitute is no missing count
            }
            if (value(r, true) == UNKNOWN || value(r, false) == UNKNOWN) {
                out.add(r);
            }
        }
        return out;
    }

    /** PASS-WHY: true for a long-ball row of a match whose passes still hold its long balls (saved before the split). */
    private boolean foldedIntoPasses(Row r) {
        return (r == Row.LONG_BALLS || r == Row.LONG_FOUND) && value(r, true) == UNKNOWN
                && value(Row.PASSES, true) != UNKNOWN;
    }

    /** @return true when the row has a count of both sides to show */
    public boolean shown(Row r) {
        if (r == Row.SUBS) { // INST-PAR: shown once a substitute came on (never a 0-0 line in 1888)
            return value(r, true) >= 0 && value(r, false) >= 0 && value(r, true) + value(r, false) > 0;
        }
        return !foldedIntoPasses(r) && value(r, true) != UNKNOWN && value(r, false) != UNKNOWN;
    }

    /** An instant match: the goals, nothing else. */
    public static MatchStats instant(int homeGoals, int awayGoals) {
        MatchStats s = new MatchStats();
        s.set(Row.GOALS, homeGoals, awayGoals);
        return s;
    }

    /**
     * From the events so far. {@code tally} (live) gives true ball-control time, corners, free kicks, passes and
     * charges. Without it they come from the log's own stat events (MD-02h); a log older than those has possession
     * estimated (time goes to the side of the latest event that shows who had the ball), free kicks from the appeals
     * upheld, and the other rows unknown.
     */
    public static MatchStats fromEvents(MatchEventLog log, Tally tally) {
        int[] goals = new int[2], shots = new int[2], saves = new int[2], fouls = new int[2], charges = new int[2],
                offsides = new int[2], injuries = new int[2], free = new int[2];
        int[] subs = new int[2];
        int[] corners = new int[2], freeKicks = new int[2], passes = new int[2], found = new int[2],
                fair = new int[2], tackles = new int[2], longBalls = new int[2], longFound = new int[2];
        boolean longKept = false; // PASS-WHY: a log written since the split marks its long balls
        long[] ballControl = null;
        java.util.Set<Integer> hurtRefs = new java.util.HashSet<>();
        boolean counted = false;
        long[] held = new long[2];
        long lastTick = 0;
        int holder = -1;
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            if (e.type() == null) {
                continue;
            }
            int side = e.side() == null ? -1 : e.side().ordinal();
            int next = holder;
            switch (e.type()) {
                case KICK_OFF:
                    next = side;
                    break;
                case SHOT:
                    if (side >= 0) {
                        shots[side]++;
                    }
                    next = side;
                    break;
                case SAVE:
                    if (side >= 0) {
                        saves[side]++;
                    }
                    next = side;
                    break;
                case GOAL:
                    if (side >= 0) {
                        goals[side]++;
                    }
                    break;
                case OFFSIDE_APPEAL:
                    if (e.given() && side >= 0) {
                        offsides[1 - side]++;
                        free[side]++;
                        next = side;
                    }
                    break;
                case FOUL:
                    if (e.given() && side >= 0) {
                        fouls[side]++;
                        free[1 - side]++;
                        if (e.foulKind() == 2 || e.foulKind() == 3) {
                            charges[side]++;
                        }
                        next = 1 - side;
                    }
                    break;
                case INJURY:
                    // ECS-INJ: men hurt, each once (a knock then carried off is one man), as the match's list has them
                    if (side >= 0 && (e.actor() < 0 || hurtRefs.add(e.actor()))) {
                        injuries[side]++;
                    }
                    break;
                case PASS:
                    counted = true;
                    if (side >= 0 && e.passLong()) {
                        longKept = true;
                        longBalls[side]++;
                        longFound[side] += e.passFound() ? 1 : 0;
                    } else if (side >= 0) {
                        passes[side]++;
                        found[side] += e.passFound() ? 1 : 0;
                    }
                    break;
                case CHARGE:
                    counted = true;
                    if (side >= 0) {
                        fair[side] += e.chargeKind() == MatchEvent.CHARGE_FAIR ? 1 : 0;
                        tackles[side] += e.chargeKind() == MatchEvent.BALL_WON ? 1 : 0;
                    }
                    break;
                case CORNER:
                    counted = true;
                    if (side >= 0) {
                        corners[side]++;
                    }
                    break;
                case FREE_KICK:
                    counted = true;
                    if (side >= 0) {
                        freeKicks[side]++;
                    }
                    break;
                case SUBSTITUTION: // INST-PAR: the substitutes used
                    if (side >= 0) {
                        subs[side]++;
                    }
                    break;
                case BALL_CONTROL:
                    counted = true;
                    if (side >= 0) {
                        ballControl = ballControl == null ? new long[2] : ballControl;
                        ballControl[side] = e.data();
                    }
                    break;
                default:
                    break;
            }
            if (holder >= 0) {
                held[holder] += e.tick() - lastTick;
            }
            lastTick = e.tick();
            holder = next;
        }
        MatchStats s = new MatchStats();
        s.set(Row.GOALS, goals[0], goals[1]);
        s.set(Row.SHOTS, shots[0], shots[1]);
        s.set(Row.ON_TARGET, saves[1] + goals[0], saves[0] + goals[1]); // saved by the other keeper, or scored
        s.set(Row.SAVES, saves[0], saves[1]);
        s.set(Row.FOULS, fouls[0], fouls[1]);
        s.set(Row.CHARGES, charges[0], charges[1]);
        s.set(Row.OFFSIDES, offsides[0], offsides[1]);
        s.set(Row.INJURIES, injuries[0], injuries[1]);
        s.set(Row.SUBS, subs[0], subs[1]);
        if (tally != null) {
            s.set(Row.FREE_KICKS, tally.freeKicks[0], tally.freeKicks[1]);
            s.set(Row.CORNERS, tally.corners[0], tally.corners[1]);
            s.set(Row.PASSES, tally.passes[0], tally.passes[1]);
            s.set(Row.PASSES_FOUND, tally.passesFound[0], tally.passesFound[1]);
            s.set(Row.PASS_PERCENT, percent(tally.passesFound[0], tally.passes[0]),
                    percent(tally.passesFound[1], tally.passes[1]));
            s.set(Row.LONG_BALLS, tally.longBalls[0], tally.longBalls[1]);
            s.set(Row.LONG_FOUND, tally.longFound[0], tally.longFound[1]);
            s.set(Row.FAIR_CHARGES, tally.fairCharges[0], tally.fairCharges[1]);
            s.set(Row.TACKLES, tally.tackles[0], tally.tackles[1]);
            held = tally.possessionTicks;
        } else if (counted) {
            s.set(Row.FREE_KICKS, freeKicks[0], freeKicks[1]);
            s.set(Row.CORNERS, corners[0], corners[1]);
            s.set(Row.PASSES, passes[0], passes[1]);
            s.set(Row.PASSES_FOUND, found[0], found[1]);
            s.set(Row.PASS_PERCENT, percent(found[0], passes[0]), percent(found[1], passes[1]));
            if (longKept) {
                s.set(Row.LONG_BALLS, longBalls[0], longBalls[1]);
                s.set(Row.LONG_FOUND, longFound[0], longFound[1]);
            }
            s.set(Row.FAIR_CHARGES, fair[0], fair[1]);
            s.set(Row.TACKLES, tackles[0], tackles[1]);
            if (ballControl != null) {
                held = ballControl; // exact up to the last break or full time
            }
        } else {
            s.set(Row.FREE_KICKS, free[0], free[1]);
        }
        int home = share(held[0], held[1]);
        s.set(Row.POSSESSION, home, 100 - home);
        return s;
    }

    /** {@code part} as a percent of {@code whole}, {@link #UNKNOWN} when there is no whole. */
    static int percent(int part, int whole) {
        return whole <= 0 ? UNKNOWN : (int) Math.round(100.0 * part / whole);
    }

    /** Home's percent of the ball-control time, 50 when none yet; the away share is 100 minus it. */
    static int share(long home, long away) {
        long total = home + away;
        return total <= 0 ? 50 : (int) Math.round(100.0 * home / total);
    }

    /**
     * What a running match adds to its event log: ticks the ball was last played by each side (ball-control time),
     * corners and free kicks won, and (MD-02f) from the action and contact records: passes and the passes that found
     * a man of the same side (PASS-WHY: along the ground; long balls, lofted kicks and crosses, apart), fair charges
     * and balls won off a dribbler. Call {@link #afterTick} after every tick
     * played. It only reads the world; it never changes a simulated bit. Since MD-02h the stored log counts the same
     * by the same rules ({@code StatsDetector}); the tally stays as the live count of a watched match and its check.
     */
    public static final class Tally {
        /** The same windows as the stored log's (MD-02h). */
        static final long TACKLE_WINDOW_TICKS = StatsDetector.TACKLE_WINDOW_TICKS;
        static final long REKICK_TICKS = StatsDetector.REKICK_TICKS;

        final long[] possessionTicks = new long[2];
        final int[] corners = new int[2];
        final int[] freeKicks = new int[2];
        final int[] passes = new int[2];
        final int[] passesFound = new int[2];
        final int[] longBalls = new int[2];
        final int[] longFound = new int[2];
        final int[] fairCharges = new int[2];
        final int[] tackles = new int[2];
        /** FIX-MATCHREV: the ball's possession component is added by the action system at its first tick, so it is found lazily */
        private final Entity ball;
        private PossessionComponent possession;
        private final LawsSystem laws;
        private final ActionSystem actions;
        private final ContactSystem contacts;
        /** {@code Team.ordinal()} by creation index, -1 = not a player. */
        private final int[] teamOf;
        /** The pass in flight: its side and passer, -1 = none. */
        private int passTeam = -1;
        private int passer = -1;
        private long passTick;
        private boolean passLong;
        /** The last dribbling touch: its side and tick, -1 = none. */
        private int dribbleTeam = -1;
        private long dribbleTick;

        public Tally(MatchWorld world) {
            Entity ball = null;
            for (Entity e : world.engine().getEntitiesFor(Families.all(BallComponent.class))) {
                ball = e;
            }
            this.ball = ball;
            possession = ball == null ? null : ball.getComponent(PossessionComponent.class);
            laws = world.engine().getSystem(LawsSystem.class);
            actions = world.engine().getSystem(ActionSystem.class);
            contacts = world.engine().getSystem(ContactSystem.class);
            int n = 0;
            for (Entity e : world.engine().getEntitiesFor(Families.all(IdentityComponent.class))) {
                n = Math.max(n, e.getComponent(IdentityComponent.class).index + 1);
            }
            teamOf = new int[n];
            Arrays.fill(teamOf, -1);
            for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, IdentityComponent.class))) {
                teamOf[e.getComponent(IdentityComponent.class).index] = e.getComponent(BodyComponent.class).team
                        .ordinal();
            }
        }

        /** A tally fed by hand (tests): {@code teamOf} maps creation indices to sides. */
        Tally(int[] teamOf) {
            ball = null;
            possession = null;
            laws = null;
            actions = null;
            contacts = null;
            this.teamOf = teamOf.clone();
        }

        public void afterTick() {
            if (possession == null && ball != null) {
                possession = ball.getComponent(PossessionComponent.class);
            }
            if (possession != null && possession.lastTouchTeam >= 0 && possession.lastTouchTeam < 2) {
                possessionTicks[possession.lastTouchTeam]++;
            }
            if (actions != null) {
                for (int k = 0, n = actions.recordCount(); k < n; k++) {
                    action(actions.record(k));
                }
            }
            if (contacts != null) {
                for (int k = 0, n = contacts.contactCount(); k < n; k++) {
                    contact(contacts.contact(k));
                }
            }
            if (laws != null) {
                for (int k = 0, n = laws.recordCount(); k < n; k++) {
                    law(laws.record(k));
                }
            }
        }

        /** One ball action: settles the pass in flight, starts a new one, counts a ball won off a dribbler. */
        void action(ActionRecord r) {
            if (r.outcome == ActionRecord.RELEASED_CARRY_LIMIT || r.outcome == ActionRecord.DROPPED_KNOCKED_DOWN
                    || r.team < 0 || r.team > 1) {
                return;
            }
            if (passTeam >= 0 && r.actor == passer && r.tick - passTick <= REKICK_TICKS) {
                (passLong ? longBalls : passes)[passTeam]--; // the ball never left his feet: his next action is what he did with it
                passTeam = -1;
            }
            if (passTeam >= 0) {
                if (r.actor != passer && r.team == passTeam) {
                    (passLong ? longFound : passesFound)[passTeam]++;
                }
                passTeam = -1; // found a man, cut out by the other side, or played again by the passer himself
            }
            if (dribbleTeam >= 0 && r.team != dribbleTeam && !r.handled
                    && r.tick - dribbleTick <= TACKLE_WINDOW_TICKS) {
                tackles[r.team]++;
            }
            if (r.outcome == ActionRecord.KICKED && (r.intent == ActionIntent.PASS || r.intent == ActionIntent.CROSS)) {
                passLong = StatsDetector.isLongBall(r);
                (passLong ? longBalls : passes)[r.team]++;
                passTeam = r.team;
                passer = r.actor;
                passTick = r.tick;
            }
            if (r.intent == ActionIntent.DRIBBLE_TOUCH && !r.handled) {
                dribbleTeam = r.team;
                dribbleTick = r.tick;
            } else {
                dribbleTeam = -1;
            }
        }

        /** One body impact: a shoulder put in that the laws of the day allow is a fair charge. */
        void contact(ContactRecord c) {
            int ta = team(c.a);
            int tb = team(c.b);
            if (ta < 0 || tb < 0 || ta == tb) {
                return;
            }
            if (c.aCharged && !(c.bHitFromBehind || (c.bKeeper && c.keeperProtected))) {
                fairCharges[ta]++;
            }
            if (c.bCharged && !(c.aHitFromBehind || (c.aKeeper && c.keeperProtected))) {
                fairCharges[tb]++;
            }
        }

        /** One decision of the laws: corners and free kicks won; a stoppage ends the pass in flight unfound. */
        void law(LawRecord r) {
            if (r.type != LawRecord.RESTART_TAKEN && (r.restartType >= 0 || r.type == LawRecord.HALF_TIME
                    || r.type == LawRecord.FULL_TIME)) {
                passTeam = -1;
                dribbleTeam = -1;
            }
            if (r.restartTeam < 0 || r.restartTeam > 1) {
                return;
            }
            if (r.type == LawRecord.OUT_OF_PLAY && r.restartType == RestartType.CORNER_KICK.ordinal()) {
                corners[r.restartTeam]++;
            } else if (r.restartType == RestartType.FREE_KICK.ordinal() && r.given
                    && (r.type == LawRecord.FOUL || r.type == LawRecord.HANDBALL
                            || r.type == LawRecord.CARRYING || r.type == LawRecord.OFFSIDE)) {
                freeKicks[r.restartTeam]++;
            }
        }

        private int team(int index) {
            return index >= 0 && index < teamOf.length ? teamOf[index] : -1;
        }
    }
}
