package com.rndmodgames.futtoboru.engine.report;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * STAT-01 (MATCH-06 consumer side): each man's count of one match, read from its stored event log (E-17, MD-02h),
 * or, once the save cut an old match's log down, from the per-man counts stored on it (ECS-SAVE,
 * {@link MatchManCounts}). A match the instant result played has no log: {@link #of} gives null and the screens keep
 * their goals and ratings only. Counts follow {@link MatchStats#fromEvents} rule for rule, so a side's men add up to the side's row
 * whenever every event names its man.
 *
 * <p>Index {@code i} is home slot {@code i} for 0..10 and away slot {@code i - 11} for 11..21, as in
 * {@link MatchRatings}.
 */
public final class PlayerMatchStats {

    /** One count kept per man. Passes, charges and balls won exist only in a log written since MD-02h. */
    public enum Count {
        /** kicks or headers at the goal mouth (SHOT) */
        SHOTS("stats_shots"),
        /** his shots the keeper saved, plus his goals */
        ON_TARGET("stats_on_target"),
        /** goals scored (own goals not counted) */
        GOALS("stats_goals"),
        /** shots he stopped in goal (SAVE) */
        SAVES("stats_saves"),
        /** fouls given against him */
        FOULS("stats_fouls"),
        /** offsides given against him */
        OFFSIDES("stats_offsides"),
        /** fair charges he made (CHARGE, fair) */
        FAIR_CHARGES("stats_fair_charges"),
        /** the ball taken off a dribbler (CHARGE, ball won) */
        TACKLES("stats_tackles"),
        /** passes kicked (PASS); PASS-WHY: along the ground only, in a log that marks its long balls */
        PASSES("stats_passes"),
        /** of those, the ones that found a team-mate */
        PASSES_FOUND("stats_passes_found"),
        /** PASS-WHY: long balls kicked: lofted passes and crosses (a log since the split; before, inside PASSES) */
        LONG_BALLS("stats_long_balls"),
        /** of those, the ones that found a team-mate */
        LONG_FOUND("stats_long_found");

        private final String labelKey;

        Count(String labelKey) {
            this.labelKey = labelKey;
        }

        public String labelKey() {
            return labelKey;
        }
    }

    static final int N = TeamShape.SLOTS * 2;

    private final int[][] counts = new int[N][Count.values().length];
    /** true when the log keeps passes and charges (MD-02h) */
    private boolean passesKept;
    /** PASS-WHY: true when the log counts long balls apart from the passes */
    private boolean longKept;

    private PlayerMatchStats() {
    }

    /** @return the count of home ({@code home}) or away slot {@code slot} */
    public int count(boolean home, int slot, Count c) {
        return slot < 0 || slot >= TeamShape.SLOTS ? 0 : counts[(home ? 0 : TeamShape.SLOTS) + slot][c.ordinal()];
    }

    /** @return the count of index {@code i} (see the class comment) */
    public int count(int i, Count c) {
        return counts[i][c.ordinal()];
    }

    /** @return the side's men added up */
    public int total(boolean home, Count c) {
        int sum = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            sum += count(home, s, c);
        }
        return sum;
    }

    /** @return true when the log keeps passes, charges and balls won (a log written since MD-02h) */
    public boolean passesKept() {
        return passesKept;
    }

    /** @return the counts a screen shows: passes and charges only when the log keeps them */
    public java.util.List<Count> shown() {
        java.util.List<Count> out = new java.util.ArrayList<>();
        for (Count c : Count.values()) {
            if (c == Count.LONG_BALLS || c == Count.LONG_FOUND) {
                if (longKept) {
                    out.add(c);
                }
            } else if (passesKept || (c != Count.PASSES && c != Count.PASSES_FOUND && c != Count.FAIR_CHARGES
                    && c != Count.TACKLES)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * @return the men's counts of a played match, null when it has no stored events (instant result, older save).
     *         ECS-SAVE: an old match whose log the save cut down reads the counts stored on it
     *         ({@link MatchManCounts#of}), so it shows the same numbers as when it was played.
     */
    public static PlayerMatchStats of(Match match) {
        MatchManCounts stored = match == null ? null : MatchManCounts.decode(match.getManCounts());
        if (stored != null) {
            return fromCounts(stored);
        }
        MatchEventLog log = MatchEvents.of(match);
        return log == null || log.size() == 0 ? null : fromEvents(log);
    }

    /** ECS-SAVE: the same counts as {@link #fromEvents}, from every man's stored event counts. */
    public static PlayerMatchStats fromCounts(MatchManCounts c) {
        PlayerMatchStats s = new PlayerMatchStats();
        s.passesKept = c.has(MatchEventType.PASS) || c.has(MatchEventType.CHARGE);
        for (int i = 0; i < N; i++) {
            int ref = MatchEvent.ref(i / TeamShape.SLOTS, i % TeamShape.SLOTS);
            int[] row = s.counts[i];
            int goals = c.count(ref, MatchEventType.GOAL, false, 0); // own goals are bucket 1
            row[Count.SHOTS.ordinal()] = c.count(ref, MatchEventType.SHOT, false);
            row[Count.SAVES.ordinal()] = c.count(ref, MatchEventType.SAVE, false);
            row[Count.ON_TARGET.ordinal()] = c.count(ref, MatchEventType.SAVE, true) + goals;
            row[Count.GOALS.ordinal()] = goals;
            row[Count.FOULS.ordinal()] = given(c, ref, MatchEventType.FOUL);
            row[Count.OFFSIDES.ordinal()] = given(c, ref, MatchEventType.OFFSIDE_APPEAL);
            // PASS-WHY: buckets 0/1 ground (an older count: all), 2/3 long balls; the odd ones found a man
            row[Count.PASSES.ordinal()] = c.count(ref, MatchEventType.PASS, false, 0)
                    + c.count(ref, MatchEventType.PASS, false, 1);
            row[Count.PASSES_FOUND.ordinal()] = c.count(ref, MatchEventType.PASS, false, 1);
            row[Count.LONG_BALLS.ordinal()] = c.count(ref, MatchEventType.PASS, false, 2)
                    + c.count(ref, MatchEventType.PASS, false, 3);
            row[Count.LONG_FOUND.ordinal()] = c.count(ref, MatchEventType.PASS, false, 3);
            s.longKept |= row[Count.LONG_BALLS.ordinal()] > 0;
            row[Count.FAIR_CHARGES.ordinal()] = c.count(ref, MatchEventType.CHARGE, false, MatchEvent.CHARGE_FAIR);
            row[Count.TACKLES.ordinal()] = c.count(ref, MatchEventType.CHARGE, false, MatchEvent.BALL_WON);
        }
        return s;
    }

    /** The appeals of {@code type} given against the man: the odd buckets ({@link MatchManCounts#bucketOf}). */
    private static int given(MatchManCounts c, int ref, MatchEventType type) {
        int sum = 0;
        for (int kind = 0; kind < 16; kind++) {
            sum += c.count(ref, type, false, kind * 2 + 1);
        }
        return sum;
    }

    /** Counts every man named in the log. */
    public static PlayerMatchStats fromEvents(MatchEventLog log) {
        PlayerMatchStats s = new PlayerMatchStats();
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            if (e.type() == null) {
                continue;
            }
            int a = idx(e.actor());
            int o = idx(e.other());
            switch (e.type()) {
                case SHOT:
                    s.add(a, Count.SHOTS);
                    break;
                case SAVE:
                    s.add(a, Count.SAVES);
                    s.add(o, Count.ON_TARGET);
                    break;
                case GOAL:
                    if (!e.ownGoal()) {
                        s.add(a, Count.GOALS);
                        s.add(a, Count.ON_TARGET);
                    }
                    break;
                case FOUL:
                    if (e.given()) {
                        s.add(a, Count.FOULS);
                    }
                    break;
                case OFFSIDE_APPEAL:
                    if (e.given()) {
                        s.add(a, Count.OFFSIDES);
                    }
                    break;
                case PASS:
                    s.passesKept = true;
                    s.longKept |= e.passLong();
                    s.add(a, e.passLong() ? Count.LONG_BALLS : Count.PASSES);
                    if (e.passFound()) {
                        s.add(a, e.passLong() ? Count.LONG_FOUND : Count.PASSES_FOUND);
                    }
                    break;
                case CHARGE:
                    s.passesKept = true;
                    if (e.chargeKind() == MatchEvent.CHARGE_FAIR) {
                        s.add(a, Count.FAIR_CHARGES);
                    } else if (e.chargeKind() == MatchEvent.BALL_WON) {
                        s.add(a, Count.TACKLES);
                    }
                    break;
                default:
                    break;
            }
        }
        return s;
    }

    /** PASS-WHY: the "found" count shown with {@code c} as "found/kicked" (passes, long balls), null for the others */
    public static Count foundOf(Count c) {
        return c == Count.PASSES ? Count.PASSES_FOUND : c == Count.LONG_BALLS ? Count.LONG_FOUND : null;
    }

    private void add(int i, Count c) {
        if (i >= 0) {
            counts[i][c.ordinal()]++;
        }
    }

    private static int idx(int ref) {
        int slot = MatchEvent.refSlot(ref);
        if (slot < 0 || slot >= TeamShape.SLOTS) {
            return -1;
        }
        return MatchEvent.refTeam(ref).ordinal() * TeamShape.SLOTS + slot;
    }

    /**
     * The index (see the class comment) of the man with the most of {@code c}, -1 when nobody has any. A tie goes to
     * the lower index.
     */
    public int leader(Count c) {
        int best = -1;
        for (int i = 0; i < N; i++) {
            if (counts[i][c.ordinal()] > 0 && (best < 0 || counts[i][c.ordinal()] > counts[best][c.ordinal()])) {
                best = i;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------- a man's season

    /** One man's counts added up over the matches of a season that kept a log. */
    public static final class Season {
        /** matches with a stored log he played in */
        public final int matches;
        private final int[] counts;
        private final boolean passesKept;

        Season(int matches, int[] counts, boolean passesKept) {
            this.matches = matches;
            this.counts = counts;
            this.passesKept = passesKept;
        }

        public int count(Count c) {
            return counts[c.ordinal()];
        }

        /** @return true when at least one of his counted matches kept passes and charges */
        public boolean passesKept() {
            return passesKept;
        }
    }

    /**
     * @return his counts over the club's played matches of the football season of {@code today} (from 1 August) that
     *         stored their events; {@code matches} 0 when none did (an instant-result season)
     */
    public static Season season(Club club, Long playerId, LocalDate today) {
        int[] sum = new int[Count.values().length];
        int matches = 0;
        boolean kept = false;
        if (club == null || playerId == null || today == null || club.getPlayedMatches() == null) {
            return new Season(0, sum, false);
        }
        LocalDate from = SeasonWindow.startOf(today, java.time.Month.AUGUST); // ARG-PLAY-2
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().toLocalDate().isBefore(from)) {
                continue;
            }
            boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
            TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
            int slot = sheet == null ? -1 : sheet.slotOf(playerId);
            if (slot < 0) {
                continue;
            }
            PlayerMatchStats s = of(m);
            if (s == null) {
                continue;
            }
            matches++;
            kept |= s.passesKept;
            for (Count c : Count.values()) {
                sum[c.ordinal()] += s.count(home, slot, c);
            }
        }
        return new Season(matches, sum, kept);
    }
}
