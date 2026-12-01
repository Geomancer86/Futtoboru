package com.rndmodgames.futtoboru.engine.report;

import com.rndmodgames.futtoboru.match.ecs.Families;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * F-12: the team stats of one match, headless. Read from the stored event log ({@link MatchEvents#of}), or live from the
 * running world (a {@link Tally} adds what the log does not keep: ball-control time and corners); an instant match has
 * its goals only. A value the source cannot tell is {@link #UNKNOWN} (shown as a dash).
 */
public final class MatchStats {

    public static final int UNKNOWN = -1;

    /** One line of the stats; {@code fromYear} is the first season it exists in (corners 1872). */
    public enum Row {
        POSSESSION("stats_possession", 0), GOALS("stats_goals", 0), SHOTS("stats_shots", 0),
        ON_TARGET("stats_on_target", 0), CORNERS("stats_corners", 1872), FREE_KICKS("stats_free_kicks", 0),
        FOULS("stats_fouls", 0), CHARGES("stats_charges", 0), OFFSIDES("stats_offsides", 0), SAVES("stats_saves", 0),
        INJURIES("stats_injuries", 0);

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

    private static final String FORMAT = "T1:";

    /** The saved form: {@code "T1:"} and the home then away values of every row, comma separated. */
    public String encode() {
        StringBuilder sb = new StringBuilder(FORMAT);
        for (int side = 0; side < 2; side++) {
            for (int v : values[side]) {
                sb.append(sb.length() > FORMAT.length() ? "," : "").append(v);
            }
        }
        return sb.toString();
    }

    /** @return the stats of a saved form, null when it is not one this version reads */
    public static MatchStats decode(String saved) {
        if (saved == null || !saved.startsWith(FORMAT)) {
            return null;
        }
        String[] parts = saved.substring(FORMAT.length()).split(",");
        if (parts.length != 2 * Row.values().length) {
            return null;
        }
        MatchStats s = new MatchStats();
        try {
            for (int i = 0; i < parts.length; i++) {
                s.values[i / Row.values().length][i % Row.values().length] = Integer.parseInt(parts[i].trim());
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
            return stored;
        }
        MatchEventLog log = MatchEvents.of(match);
        if (log != null && log.size() > 0) {
            return fromEvents(log, null);
        }
        return instant(match == null || match.getHomeGoals() == null ? 0 : match.getHomeGoals(),
                match == null || match.getAwayGoals() == null ? 0 : match.getAwayGoals());
    }

    /** An instant match: the goals, nothing else. */
    public static MatchStats instant(int homeGoals, int awayGoals) {
        MatchStats s = new MatchStats();
        s.set(Row.GOALS, homeGoals, awayGoals);
        return s;
    }

    /**
     * From the events so far. {@code tally} (live) gives true ball-control time and corners; without it possession is
     * estimated from the log (time goes to the side of the latest event that shows who had the ball) and corners are
     * unknown.
     */
    public static MatchStats fromEvents(MatchEventLog log, Tally tally) {
        int[] goals = new int[2], shots = new int[2], saves = new int[2], fouls = new int[2], charges = new int[2],
                offsides = new int[2], injuries = new int[2], free = new int[2];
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
                    if (side >= 0) {
                        injuries[side]++;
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
        if (tally != null) {
            s.set(Row.FREE_KICKS, tally.freeKicks[0], tally.freeKicks[1]);
            s.set(Row.CORNERS, tally.corners[0], tally.corners[1]);
            held = tally.possessionTicks;
        } else {
            s.set(Row.FREE_KICKS, free[0], free[1]);
        }
        int home = share(held[0], held[1]);
        s.set(Row.POSSESSION, home, 100 - home);
        return s;
    }

    /** Home's percent of the ball-control time, 50 when none yet; the away share is 100 minus it. */
    static int share(long home, long away) {
        long total = home + away;
        return total <= 0 ? 50 : (int) Math.round(100.0 * home / total);
    }

    /**
     * What a running match adds to its event log: ticks the ball was last played by each side (ball-control time),
     * corners and free kicks won. Call {@link #afterTick} after every tick played.
     */
    public static final class Tally {
        final long[] possessionTicks = new long[2];
        final int[] corners = new int[2];
        final int[] freeKicks = new int[2];
        private final PossessionComponent possession;
        private final LawsSystem laws;

        public Tally(MatchWorld world) {
            Entity ball = null;
            for (Entity e : world.engine().getEntitiesFor(Families.all(BallComponent.class))) {
                ball = e;
            }
            possession = ball == null ? null : ball.getComponent(PossessionComponent.class);
            laws = world.engine().getSystem(LawsSystem.class);
        }

        public void afterTick() {
            if (possession != null && possession.lastTouchTeam >= 0 && possession.lastTouchTeam < 2) {
                possessionTicks[possession.lastTouchTeam]++;
            }
            if (laws == null) {
                return;
            }
            for (int k = 0, n = laws.recordCount(); k < n; k++) {
                LawRecord r = laws.record(k);
                if (r.restartTeam < 0 || r.restartTeam > 1) {
                    continue;
                }
                if (r.type == LawRecord.OUT_OF_PLAY && r.restartType == RestartType.CORNER_KICK.ordinal()) {
                    corners[r.restartTeam]++;
                } else if (r.restartType == RestartType.FREE_KICK.ordinal() && r.given
                        && (r.type == LawRecord.FOUL || r.type == LawRecord.HANDBALL
                                || r.type == LawRecord.CARRYING || r.type == LawRecord.OFFSIDE)) {
                    freeKicks[r.restartTeam]++;
                }
            }
        }
    }
}
