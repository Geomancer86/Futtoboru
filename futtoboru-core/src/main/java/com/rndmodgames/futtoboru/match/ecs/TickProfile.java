package com.rndmodgames.futtoboru.match.ecs;

/**
 * The clock of one match (E-19d, D14): simulation ticks per second, ball substeps per tick and how often each player
 * thinks ({@code thinksPerCycle} times every {@code thinkEveryTicks} ticks, spread evenly and staggered by player).
 * {@link #FULL} is the engine's reference (30 Hz, the ball at 60 Hz, AI at 10 Hz: once every 3 ticks); a watched match
 * runs the data's {@code watched} profile (CAL-WATCHED: 30 Hz and the 60 Hz ball, AI at 7.5 Hz); a match nobody
 * watches may run a coarser one chosen by data per competition ({@code gamedata/core/engine/ticks.json}), e.g. 15 Hz
 * with the ball still at 60 Hz and the AI still at 10 Hz (twice every 3 ticks). The same match at the same profile
 * gives the same result; the profile is saved with the match (next to the engine version) so "watch again" rebuilds
 * it at the rate it was played.
 */
public record TickProfile(int tickHz, int ballSubsteps, int thinkEveryTicks, int thinksPerCycle) {

    /** The reference clock every tick count in the parameters is tuned at (D22): 30 Hz, ball 60 Hz, AI 10 Hz. */
    public static final TickProfile FULL = new TickProfile(PhysicsParams.REFERENCE_HZ, 2, 3);

    public TickProfile {
        if (tickHz <= 0 || tickHz > 240 || ballSubsteps <= 0 || ballSubsteps > 16 || thinkEveryTicks <= 0
                || thinkEveryTicks > 30 || thinksPerCycle <= 0 || thinksPerCycle > thinkEveryTicks) {
            throw new IllegalArgumentException("tick profile " + tickHz + "/" + ballSubsteps + "/" + thinkEveryTicks
                    + "/" + thinksPerCycle);
        }
    }

    /** Each player thinks once every {@code thinkEveryTicks} ticks. */
    public TickProfile(int tickHz, int ballSubsteps, int thinkEveryTicks) {
        this(tickHz, ballSubsteps, thinkEveryTicks, 1);
    }

    /** The profile of a parameter set. */
    public static TickProfile of(PhysicsParams p) {
        return new TickProfile(p.tickHz, p.ballSubsteps, p.thinkEveryTicks, p.thinksPerCycle);
    }

    /** Saved form {@code "hz:substeps:every"} or {@code "hz:substeps:every:thinks"}, e.g. {@code "15:4:3:2"}. */
    public String encode() {
        String s = tickHz + ":" + ballSubsteps + ":" + thinkEveryTicks;
        return thinksPerCycle == 1 ? s : s + ":" + thinksPerCycle;
    }

    /** The profile saved by {@link #encode()}; {@link #FULL} for null (a match saved before E-19d played at 30 Hz). */
    public static TickProfile decode(String s) {
        if (s == null || s.isBlank()) {
            return FULL;
        }
        String[] p = s.trim().split(":");
        if (p.length != 3 && p.length != 4) {
            throw new IllegalArgumentException("tick profile " + s);
        }
        return new TickProfile(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                p.length == 4 ? Integer.parseInt(p[3]) : 1);
    }

    /** Ball integration rate, Hz. */
    public int ballHz() {
        return tickHz * ballSubsteps;
    }

    /** Thinking rate of each player, Hz. */
    public double thinkHz() {
        return tickHz * thinksPerCycle / (double) thinkEveryTicks;
    }

    @Override
    public String toString() {
        return tickHz + " Hz (ball " + ballHz() + " Hz, AI " + thinkHz() + " Hz)";
    }
}
