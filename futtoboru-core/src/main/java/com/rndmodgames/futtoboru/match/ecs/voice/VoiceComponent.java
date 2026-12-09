package com.rndmodgames.futtoboru.match.ecs.voice;

import java.util.Arrays;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * The voice state of a match (B-19, MATCH_VOICES sections 3, 4, 8): on the ball entity, written only by
 * {@link VoiceSystem}, read by the decisions. Per player (AI player order): what heard calls hold in his mind and until
 * when (the {@code VoiceBelief} block of the design; "man on!" and "here!" also go into his {@code PerceptionComponent}
 * through the B-15 hook), the side's phase as he last heard it from the captain, and when he last made each call;
 * per side the phase the captain last ordered; and the pending deliveries, sorted by (tick, hearer, insertion) like
 * DarkBlade's {@code CommsSystem.pending}. Everything that changes play is hashed; the counters are not (CAL only).
 * Preallocated; nothing is allocated after construction.
 */
public final class VoiceComponent implements Component, HashedComponent {

    /** Delivery flags. */
    static final int CONFUSED = 1, DEAD_BALL = 2;

    public final int n;
    final long[] easeUntil, shootUntil, awayUntil, releaseUntil, backUntil, optionUntil;
    final int[] releaseBy, optionMan;
    /** The side's phase (TeamPhase ordinal) each man last heard; -1 none yet (he reads the side's own). */
    final int[] knownPhase;
    /** Tick of each side's last call of each kind ({@code side * Shout.KINDS + kind}): one voice says it, not ten. */
    final long[] lastCall = new long[2 * Shout.KINDS];
    /** Tick of each man's last call of any kind. */
    final long[] lastSpoke;
    /** The phase each side's captain last ordered (TeamPhase ordinal), -1 none. */
    final int[] orderedPhase = {-1, -1};

    // pending deliveries
    final int capacity;
    final long[] dTick;
    final int[] dHearer, dKind, dSpeaker, dPayload, dHops, dFlags;
    int pending;
    long deliverySeq;

    // CAL counters (not hashed)
    public long shouts, heardUnderstood, heardConfused, heardLost, ordersHeard, ordersMissed, dropped;
    public long appealsHeard, appealsRepeated, appealsUnheard, leanDecided, crowdSwayed;
    public final long[] shoutsByKind = new long[Shout.KINDS];

    public VoiceComponent(int players, int capacity) {
        if (players < 1 || capacity < 1) {
            throw new IllegalArgumentException("voice " + players + " " + capacity);
        }
        n = players;
        easeUntil = new long[players];
        shootUntil = new long[players];
        awayUntil = new long[players];
        releaseUntil = new long[players];
        backUntil = new long[players];
        optionUntil = new long[players];
        releaseBy = new int[players];
        optionMan = new int[players];
        knownPhase = new int[players];
        lastSpoke = new long[players];
        Arrays.fill(releaseBy, -1);
        Arrays.fill(optionMan, -1);
        Arrays.fill(knownPhase, -1);
        Arrays.fill(lastCall, Long.MIN_VALUE / 2);
        Arrays.fill(lastSpoke, Long.MIN_VALUE / 2);
        this.capacity = capacity;
        dTick = new long[capacity];
        dHearer = new int[capacity];
        dKind = new int[capacity];
        dSpeaker = new int[capacity];
        dPayload = new int[capacity];
        dHops = new int[capacity];
        dFlags = new int[capacity];
    }

    // ---- read by the decisions -----------------------------------------------------------------------------------------

    /** "Time!" holds for player i: his pressure belief is eased. */
    public boolean eased(int i, long tick) {
        return tick < easeUntil[i];
    }

    /** "Shoot!" holds for player i. */
    public boolean urgedToShoot(int i, long tick) {
        return tick < shootUntil[i];
    }

    /** "Away!" holds for player i. */
    public boolean toldToClear(int i, long tick) {
        return tick < awayUntil[i];
    }

    /** "Back!" holds for player i. */
    public boolean calledBack(int i, long tick) {
        return tick < backUntil[i];
    }

    /** The team-mate whose "mine!" or "keeper's!" holds for player i (he leaves the ball), -1 none. */
    public int releasedTo(int i, long tick) {
        return tick < releaseUntil[i] ? releaseBy[i] : -1;
    }

    /** The team-mate whose "here!" holds for player i, -1 none. */
    public int calledFor(int i, long tick) {
        return tick < optionUntil[i] ? optionMan[i] : -1;
    }

    /** The phase player i acts on: the one he last heard, or {@code sidePhase} when he heard none. */
    public int phaseOf(int i, int sidePhase) {
        int k = knownPhase[i];
        return k < 0 ? sidePhase : k;
    }

    // ---- deliveries ------------------------------------------------------------------------------------------------------

    /** Inserts a delivery in (tick, hearer, insertion) order; false (dropped, counted) when full. */
    boolean schedule(long tick, int hearer, int kind, int speaker, int payload, int hops, int flags) {
        if (pending == capacity) {
            dropped++;
            return false;
        }
        int at = pending;
        while (at > 0 && (dTick[at - 1] > tick || dTick[at - 1] == tick && dHearer[at - 1] > hearer)) {
            at--;
        }
        int move = pending - at;
        if (move > 0) {
            System.arraycopy(dTick, at, dTick, at + 1, move);
            System.arraycopy(dHearer, at, dHearer, at + 1, move);
            System.arraycopy(dKind, at, dKind, at + 1, move);
            System.arraycopy(dSpeaker, at, dSpeaker, at + 1, move);
            System.arraycopy(dPayload, at, dPayload, at + 1, move);
            System.arraycopy(dHops, at, dHops, at + 1, move);
            System.arraycopy(dFlags, at, dFlags, at + 1, move);
        }
        dTick[at] = tick;
        dHearer[at] = hearer;
        dKind[at] = kind;
        dSpeaker[at] = speaker;
        dPayload[at] = payload;
        dHops[at] = hops;
        dFlags[at] = flags;
        pending++;
        deliverySeq++;
        return true;
    }

    /** Removes the first {@code k} deliveries. */
    void dropFront(int k) {
        if (k <= 0) {
            return;
        }
        int rest = pending - k;
        System.arraycopy(dTick, k, dTick, 0, rest);
        System.arraycopy(dHearer, k, dHearer, 0, rest);
        System.arraycopy(dKind, k, dKind, 0, rest);
        System.arraycopy(dSpeaker, k, dSpeaker, 0, rest);
        System.arraycopy(dPayload, k, dPayload, 0, rest);
        System.arraycopy(dHops, k, dHops, 0, rest);
        System.arraycopy(dFlags, k, dFlags, 0, rest);
        pending = rest;
    }

    /** At a restart: every call's hold ends and pending calls (not orders) are forgotten. */
    void clearCalls() {
        Arrays.fill(easeUntil, 0);
        Arrays.fill(shootUntil, 0);
        Arrays.fill(awayUntil, 0);
        Arrays.fill(releaseUntil, 0);
        Arrays.fill(backUntil, 0);
        Arrays.fill(optionUntil, 0);
        Arrays.fill(releaseBy, -1);
        Arrays.fill(optionMan, -1);
        int w = 0;
        for (int r = 0; r < pending; r++) {
            if (dKind[r] != Shout.CAPTAIN_ORDER) {
                continue;
            }
            if (w != r) {
                dTick[w] = dTick[r];
                dHearer[w] = dHearer[r];
                dKind[w] = dKind[r];
                dSpeaker[w] = dSpeaker[r];
                dPayload[w] = dPayload[r];
                dHops[w] = dHops[r];
                dFlags[w] = dFlags[r];
            }
            w++;
        }
        pending = w;
    }

    /** Deliveries waiting (tests). */
    public int pending() {
        return pending;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("voice.n", n);
        for (int i = 0; i < n; i++) {
            h.mix("voice.ease", easeUntil[i]);
            h.mix("voice.shoot", shootUntil[i]);
            h.mix("voice.away", awayUntil[i]);
            h.mix("voice.release", releaseUntil[i]);
            h.mix("voice.releaseBy", releaseBy[i]);
            h.mix("voice.back", backUntil[i]);
            h.mix("voice.option", optionUntil[i]);
            h.mix("voice.optionMan", optionMan[i]);
            h.mix("voice.phase", knownPhase[i]);
            h.mix("voice.spoke", lastSpoke[i]);
        }
        for (int k = 0; k < lastCall.length; k++) {
            h.mix("voice.last", lastCall[k]);
        }
        h.mix("voice.ordered0", orderedPhase[0]);
        h.mix("voice.ordered1", orderedPhase[1]);
        h.mix("voice.pending", pending);
        for (int r = 0; r < pending; r++) {
            h.mix("voice.dTick", dTick[r]);
            h.mix("voice.dHearer", dHearer[r]);
            h.mix("voice.dKind", dKind[r]);
            h.mix("voice.dSpeaker", dSpeaker[r]);
            h.mix("voice.dPayload", dPayload[r]);
            h.mix("voice.dHops", dHops[r]);
            h.mix("voice.dFlags", dFlags[r]);
        }
    }
}
