package com.rndmodgames.futtoboru.engine;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CT-01: what a Continue is doing, posted by the day loop and read by the render thread (the busy bar now, the
 * Continue ticker panel in CT-02). Thread-safe: the posts come from the render thread and from the match pool's
 * workers (ECS fixtures finish there); {@link #snapshot()} copies the state under the lock, so the render thread
 * never waits long and never sees half a post. A pure observer: it holds no game object, draws no random number and
 * changes no order, so a Continue plays the same days with a sink attached as without ({@link #NONE} ignores posts).
 * Texts are data (competition and club names); the words around them are the reader's (language keys).
 */
public final class ContinueProgress {

    /** A sink that ignores every post: the engine's default (tests, tools, a Continue nobody watches). */
    public static final ContinueProgress NONE = new ContinueProgress(false);

    /** Entries kept for the feed; older ones fall off (the counters are never lost). */
    static final int FEED_CAP = 400;

    /** What a feed entry says. */
    public enum Kind { DAY, PLANNED, RESULT, TRANSFER, INJURY, MESSAGES }

    /**
     * One line of the feed. {@code seq} grows by one per post (CT-02 drains "after seq"). RESULT: competition, home,
     * away, goals; PLANNED: competition and {@code count}; INJURY/MESSAGES/TRANSFER: {@code count} and {@code text}
     * (a name or a headline, may be empty); DAY: {@code day}.
     */
    public record Entry(long seq, Kind kind, LocalDate day, String competition, String home, String away,
            int homeGoals, int awayGoals, int count, String text) {
    }

    /** Planned and done fixtures of one competition today. */
    public record Tally(String competition, int planned, int done) {
    }

    /**
     * The state at one instant (immutable). {@code feed} is the newest {@link #FEED_CAP} entries, oldest first.
     * {@code competition} is the competition of the latest fixture finished (else the first planned one).
     */
    public record Snapshot(boolean running, int daysDone, int daysTarget, LocalDate day, int planned, int done,
            String competition, int competitionPlanned, int competitionDone, List<Tally> tallies, long seq,
            List<Entry> feed) {

        /** Days done over days to the target, 0..1; -1 when the target is not known (a run to the next event). */
        public double daysFraction() {
            return daysTarget > 0 ? Math.min(1.0, daysDone / (double) daysTarget) : -1;
        }

        /** Fixtures done over fixtures planned within the day in progress, 0..1; 0 on a day with no match. */
        public double fixturesFraction() {
            return planned > 0 ? Math.min(1.0, done / (double) planned) : 0;
        }

        /**
         * The estimate for the bar, 0..1: the days done plus the share of the day in progress, over the days to the
         * target; -1 when the target is not known.
         */
        public double estimate() {
            if (daysTarget <= 0) {
                return -1;
            }
            double today = daysDone + (day != null ? fixturesFraction() : 0);
            return Math.min(1.0, today / daysTarget);
        }

        /** The entries posted after {@code afterSeq}, oldest first. */
        public List<Entry> since(long afterSeq) {
            List<Entry> out = new ArrayList<>();
            for (Entry e : feed) {
                if (e.seq() > afterSeq) {
                    out.add(e);
                }
            }
            return out;
        }
    }

    private final boolean enabled;
    private final Object lock = new Object();
    private boolean running;
    private int daysDone;
    private int daysTarget;
    private LocalDate day;
    private final Map<String, int[]> tallies = new LinkedHashMap<>(); // competition -> {planned, done}
    private String latest;
    private long seq;
    private final Deque<Entry> feed = new ArrayDeque<>();

    public ContinueProgress() {
        this(true);
    }

    private ContinueProgress(boolean enabled) {
        this.enabled = enabled;
    }

    /** A Continue starts: {@code daysToTarget} days to play, 0 when not known (a run to the next event). */
    public void beginRun(int daysToTarget) {
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            running = true;
            daysDone = 0;
            daysTarget = Math.max(0, daysToTarget);
            day = null;
            tallies.clear();
            latest = null;
            feed.clear();
        }
    }

    /** True between {@link #beginRun} and {@link #endRun}. */
    public boolean running() {
        synchronized (lock) {
            return running;
        }
    }

    /** A day of the run starts (the date it plays). */
    public void dayStarted(LocalDate date) {
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            day = date;
            tallies.clear();
            latest = null;
            add(Kind.DAY, date, "", "", "", 0, 0, 0, "");
        }
    }

    /** {@code count} fixtures of {@code competition} are to be played today (posted once per competition). */
    public void fixturesPlanned(String competition, int count) {
        if (!enabled || count <= 0) {
            return;
        }
        synchronized (lock) {
            tallies.computeIfAbsent(competition, k -> new int[2])[0] += count;
            add(Kind.PLANNED, day, competition, "", "", 0, 0, count, "");
        }
    }

    /** A fixture finished (any thread: the ECS pool's workers post too). */
    public void fixtureDone(String competition, String home, String away, int homeGoals, int awayGoals) {
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            tallies.computeIfAbsent(competition, k -> new int[2])[1]++;
            latest = competition;
            add(Kind.RESULT, day, competition, home, away, homeGoals, awayGoals, 1, "");
        }
    }

    /** A notable event of the day: a transfer, an injury, letters waiting ({@code count} of them; {@code text} a name). */
    public void event(Kind kind, int count, String text) {
        if (!enabled || count <= 0) {
            return;
        }
        synchronized (lock) {
            add(kind, day, "", "", "", 0, 0, count, text == null ? "" : text);
        }
    }

    /** The day is over: one more day done. */
    public void dayEnded() {
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            daysDone++;
        }
    }

    /** The Continue is over. */
    public void endRun() {
        if (!enabled) {
            return;
        }
        synchronized (lock) {
            running = false;
        }
    }

    /** The state now (any thread). */
    public Snapshot snapshot() {
        synchronized (lock) {
            int planned = 0;
            int done = 0;
            List<Tally> list = new ArrayList<>(tallies.size());
            for (Map.Entry<String, int[]> e : tallies.entrySet()) {
                planned += e.getValue()[0];
                done += e.getValue()[1];
                list.add(new Tally(e.getKey(), e.getValue()[0], e.getValue()[1]));
            }
            String comp = latest != null ? latest : (list.isEmpty() ? "" : list.get(0).competition());
            int[] t = tallies.get(comp);
            return new Snapshot(running, daysDone, daysTarget, day, planned, done, comp, t == null ? 0 : t[0],
                    t == null ? 0 : t[1], List.copyOf(list), seq, List.copyOf(feed));
        }
    }

    private void add(Kind kind, LocalDate date, String competition, String home, String away, int hg, int ag,
            int count, String text) {
        feed.addLast(new Entry(++seq, kind, date, competition, home, away, hg, ag, count, text));
        while (feed.size() > FEED_CAP) {
            feed.removeFirst();
        }
    }
}
