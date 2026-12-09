package com.rndmodgames.futtoboru.match.ecs.voice;

/**
 * What was said on the pitch, for the view (B-19, MATCH_VOICES section 8 rule 6): a ring of the last shouts, written
 * by {@link VoiceSystem}, read by the viewer's speech lines and the debug sheet, never by the simulation. Preallocated
 * arrays, the oldest overwritten; not hashed (it changes nothing that follows).
 */
public final class MatchVoiceLog {

    private final long[] tick;
    private final int[] kind;
    private final int[] team;
    /** The speaker's original slot on his side (team-sheet order). */
    private final int[] slot;
    private final double[] x;
    private final double[] y;
    /** How it was heard by its target (or best among the hearers): {@link Hearing} band. */
    private final int[] band;
    private final int[] payload;
    private long total;

    public MatchVoiceLog(int capacity) {
        tick = new long[capacity];
        kind = new int[capacity];
        team = new int[capacity];
        slot = new int[capacity];
        x = new double[capacity];
        y = new double[capacity];
        band = new int[capacity];
        payload = new int[capacity];
    }

    /** Appends a shout; returns its ring position (for {@link #setBand}). */
    public int add(long t, int k, int side, int speakerSlot, double sx, double sy, int pay) {
        int at = (int) (total % tick.length);
        tick[at] = t;
        kind[at] = k;
        team[at] = side;
        slot[at] = speakerSlot;
        x[at] = sx;
        y[at] = sy;
        band[at] = Hearing.LOST;
        payload[at] = pay;
        total++;
        return at;
    }

    public void setBand(int at, int b) {
        band[at] = b;
    }

    /** Shouts ever logged. */
    public long total() {
        return total;
    }

    /** Shouts held now (at most the capacity). */
    public int size() {
        return (int) Math.min(total, tick.length);
    }

    /** Ring position of the {@code age}-th newest shout (0 = the newest). */
    private int at(int age) {
        return (int) ((total - 1 - age) % tick.length);
    }

    public long tick(int age) {
        return tick[at(age)];
    }

    public int kind(int age) {
        return kind[at(age)];
    }

    public int team(int age) {
        return team[at(age)];
    }

    public int slot(int age) {
        return slot[at(age)];
    }

    public double x(int age) {
        return x[at(age)];
    }

    public double y(int age) {
        return y[at(age)];
    }

    public int band(int age) {
        return band[at(age)];
    }

    public int payload(int age) {
        return payload[at(age)];
    }
}
