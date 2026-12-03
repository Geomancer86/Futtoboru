package com.rndmodgames.futtoboru.match.watch;

import java.util.BitSet;
import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;

/**
 * MD-02d: which part of the match the pitch plays at each feed level (docs/design/MATCH_DAY.md 2.1). Full plays every
 * tick. Key and extended play clips: a lead-in of a few seconds up to each event of the level (taken from the poses
 * the viewer recorded while it ran the world ahead) and a few seconds live after it; between clips the world is run
 * ahead, not drawn, and the clock jumps on. The world is ticked the same either way, only what is drawn changes, so
 * the match is the same at every level.
 *
 * <p>Ticks are the world's tick count after a tick; an event counts at the tick count after the tick that made it. A clip around an event at tick
 * {@code t} shows ticks {@code t - lead + 1 .. t + after}. Pure state, no Gdx: the watch screen asks it per frame,
 * the tests drive it over a scripted event list.
 */
public final class ClipPlayback {

    /** Seconds of play shown before a key event (placeholder, D30). */
    static final double KEY_LEAD_SECONDS = 8.0;
    /** Seconds shown after a key event (placeholder, D30). */
    static final double KEY_AFTER_SECONDS = 4.0;
    /** Seconds before an extended event (placeholder, D30). */
    static final double EXTENDED_LEAD_SECONDS = 5.0;
    /** Seconds after an extended event (placeholder, D30). */
    static final double EXTENDED_AFTER_SECONDS = 3.0;

    /** What the pitch does now. */
    public enum Phase {
        /** the world plays and is drawn (full level, or inside a clip) */
        LIVE,
        /** the world is run ahead, not drawn, until the next event of the level */
        JUMP,
        /** the recorded lead-up to the event the jump stopped on is played */
        LEAD_IN
    }

    /** The match as the playback reads it. */
    public interface Feed {
        /** the world's tick count */
        long tick();

        boolean finished();

        /** events logged so far */
        int events();

        long eventTick(int i);

        MatchEventLevel eventLevel(int i);

        /** WATCH-QOL: whether event {@code i} is one the "next incident" jump stops on ({@link NextIncident}) */
        default boolean incident(int i) {
            return false;
        }
    }

    private final int tickHz;
    private MatchEventLevel level;
    private Phase phase = Phase.LIVE;
    private int scanned;
    /** last tick of the clip being shown live */
    private long liveUntil = Long.MIN_VALUE;
    /** last tick shown before the jump */
    private long jumpFrom;
    /** tick of the event the last jump stopped on */
    private long target;
    /** ticks of the lead-in clip (up to and including {@link #target}) */
    private int leadIn;
    /** WATCH-QOL: the running jump stops on the next incident, whatever the level */
    private boolean incidentJump;

    public ClipPlayback(MatchEventLevel level, int tickHz) {
        if (level == null || tickHz <= 0) {
            throw new IllegalArgumentException("level " + level + ", hz " + tickHz);
        }
        this.level = level;
        this.tickHz = tickHz;
    }

    /** Ticks of play shown before an event of the level (the lead-in). */
    static int leadTicks(MatchEventLevel level, int tickHz) {
        double s = level == MatchEventLevel.KEY ? KEY_LEAD_SECONDS : EXTENDED_LEAD_SECONDS;
        return (int) Math.round(s * tickHz);
    }

    /** Ticks shown after an event of the level. */
    static int afterTicks(MatchEventLevel level, int tickHz) {
        double s = level == MatchEventLevel.KEY ? KEY_AFTER_SECONDS : EXTENDED_AFTER_SECONDS;
        return (int) Math.round(s * tickHz);
    }

    public MatchEventLevel level() {
        return level;
    }

    /** A new level takes effect from the next event: a running clip ends as it was planned; Full ends a jump at once. */
    public void setLevel(MatchEventLevel level) {
        if (level != null) {
            this.level = level;
        }
    }

    public Phase phase() {
        return phase;
    }

    /** The tick of the event the last jump stopped on. */
    public long target() {
        return target;
    }

    /** Ticks the lead-in clip shows (up to the event's tick); 0 or 1 means none is played. */
    public int leadIn() {
        return leadIn;
    }

    /** True when the last jump left ticks unshown (the "minute N" card has something to say). */
    public boolean skippedTicks() {
        return target - leadIn > jumpFrom;
    }

    /**
     * Whether the "minute N" card has something to say: while jumping, once the world is more than a lead-in past
     * the last tick shown; while the lead-in waits, when the jump left ticks unshown.
     */
    public boolean cardDue(long worldTick) {
        if (phase == Phase.JUMP) {
            return worldTick - lead() > jumpFrom;
        }
        return phase == Phase.LEAD_IN && skippedTicks();
    }

    /** The first tick the next clip shows (the minute the card names). */
    public long resumeTick() {
        return target - leadIn + 1;
    }

    /** At kick-off (after the pre-match scene): reads the events so far and jumps unless one of them is shown. */
    public void start(Feed feed) {
        afterLive(feed);
    }

    /** After a live frame: reads the new events (each of the level stretches the clip) and jumps once it is over. */
    public void afterLive(Feed feed) {
        if (phase != Phase.LIVE) {
            return;
        }
        for (; scanned < feed.events(); scanned++) {
            if (level.shows(feed.eventLevel(scanned))) {
                liveUntil = Math.max(liveUntil, feed.eventTick(scanned) + after());
            }
        }
        if (level != MatchEventLevel.FULL && !feed.finished() && feed.tick() >= liveUntil) {
            phase = Phase.JUMP;
            jumpFrom = feed.tick();
            target = jumpFrom;
            leadIn = 0;
        }
    }

    /**
     * WATCH-QOL: from live play, runs ahead to the next incident (goal, disputed goal, injury, sending-off, penalty)
     * at any level, then shows it as a key clip; the level's own clips go on after it. The world is ticked as it
     * always is, so the match is the same.
     *
     * @return true when the jump started (live play or a jump between clips, match not over)
     */
    public boolean jumpToIncident(Feed feed) {
        if (feed.finished() || phase == Phase.LEAD_IN) {
            return false;
        }
        if (phase == Phase.JUMP) { // between two clips: the running jump goes on to the next incident instead
            incidentJump = true;
            return true;
        }
        scanned = feed.events(); // what is logged is already past
        incidentJump = true;
        phase = Phase.JUMP;
        jumpFrom = feed.tick();
        target = jumpFrom;
        leadIn = 0;
        liveUntil = Long.MIN_VALUE;
        return true;
    }

    /** WATCH-QOL: true while a jump to the next incident runs */
    public boolean incidentJump() {
        return incidentJump;
    }

    /**
     * During a jump, after each tick run ahead: true when the jump ends, on the first event of the level (the clip
     * starts: {@link Phase#LEAD_IN}, or {@link Phase#LIVE} when there is no lead-up to show), at the end of the match,
     * or when Full was chosen.
     */
    public boolean afterJumpTick(Feed feed) {
        if (phase != Phase.JUMP) {
            return true;
        }
        if (incidentJump) {
            return afterIncidentTick(feed);
        }
        boolean hit = false;
        for (; scanned < feed.events(); scanned++) {
            if (level.shows(feed.eventLevel(scanned))) {
                if (!hit) {
                    hit = true;
                    target = feed.eventTick(scanned);
                }
                liveUntil = Math.max(liveUntil, feed.eventTick(scanned) + after());
            }
        }
        if (hit) {
            leadIn = (int) Math.max(0, Math.min(lead(), target - jumpFrom));
            phase = leadIn > 1 ? Phase.LEAD_IN : Phase.LIVE;
            return true;
        }
        if (level == MatchEventLevel.FULL || feed.finished()) {
            target = feed.tick();
            leadIn = 0;
            phase = Phase.LIVE;
            return true;
        }
        return false;
    }

    /** WATCH-QOL: one tick of a jump to the next incident; the clip around it is timed as a key event's. */
    private boolean afterIncidentTick(Feed feed) {
        for (; scanned < feed.events(); scanned++) {
            if (feed.incident(scanned)) {
                target = feed.eventTick(scanned);
                scanned++;
                incidentJump = false;
                liveUntil = target + afterTicks(MatchEventLevel.KEY, tickHz);
                leadIn = (int) Math.max(0, Math.min(leadTicks(MatchEventLevel.KEY, tickHz), target - jumpFrom));
                phase = leadIn > 1 ? Phase.LEAD_IN : Phase.LIVE;
                return true;
            }
        }
        if (feed.finished()) {
            incidentJump = false;
            target = feed.tick();
            leadIn = 0;
            phase = Phase.LIVE;
            return true;
        }
        return false;
    }

    /** The lead-in clip has been played (or cut short): the clip goes on live. */
    public void leadInDone() {
        if (phase == Phase.LEAD_IN) {
            phase = Phase.LIVE;
        }
    }

    private int lead() {
        return leadTicks(incidentJump ? MatchEventLevel.KEY : level, tickHz);
    }

    private int after() {
        return afterTicks(level, tickHz);
    }

    /** One event of a scripted list. */
    record Scripted(long tick, MatchEventLevel level) {
    }

    /**
     * The plan the playback follows, as a set: the ticks {@code 1..end} shown at {@code level} for {@code events}
     * (every tick at Full; else the union of each shown event's clip).
     */
    static BitSet plannedTicks(List<Scripted> events, MatchEventLevel level, int tickHz, long end) {
        BitSet shown = new BitSet();
        if (level == MatchEventLevel.FULL) {
            shown.set(1, (int) end + 1);
            return shown;
        }
        int lead = leadTicks(level, tickHz);
        int after = afterTicks(level, tickHz);
        for (Scripted e : events) {
            if (level.shows(e.level())) {
                long from = Math.max(1, e.tick() - lead + 1);
                long to = Math.min(end, e.tick() + after);
                if (from <= to) {
                    shown.set((int) from, (int) to + 1);
                }
            }
        }
        return shown;
    }

    /**
     * The watched match as a feed: the world's tick count, and its event log with each event at the tick count after
     * the tick that made it (the log stores that tick's index, {@code tickCount() - 1}).
     */
    static Feed of(EcsMatchEngine.Live live) {
        return new Feed() {
            @Override
            public long tick() {
                return live.world().tickCount();
            }

            @Override
            public boolean finished() {
                return live.finished();
            }

            @Override
            public int events() {
                return live.events().size();
            }

            @Override
            public long eventTick(int i) {
                return live.events().tick(i) + 1; // the log keeps the index of the tick run, one less
            }

            @Override
            public MatchEventLevel eventLevel(int i) {
                MatchEventLog log = live.events();
                return log.get(i).level();
            }

            @Override
            public boolean incident(int i) {
                return NextIncident.isIncident(live.events().type(i));
            }
        };
    }
}
