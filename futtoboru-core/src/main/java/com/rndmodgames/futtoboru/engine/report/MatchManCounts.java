package com.rndmodgames.futtoboru.engine.report;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * ECS-SAVE: every man's counts of one ECS match, by event type: how many times he was the actor (the passer, the
 * charger, the shooter, the keeper who saved...) or the other man (the one passed to, charged, beaten) of each kind of
 * event, split by its {@link #bucketOf bucket} (a pass found or not, the charge's kind, a foul given or not...). The
 * per-man stats (STAT-01) read them with {@link #of(Match)}: from the match's whole event log while it has one, and
 * from {@link Match#getManCounts()} once the save has cut an old match's log down to what its report tells
 * ({@code SavePruning}). Men are the event log's refs ({@link MatchEvent#ref}: side and slot of the kick-off sheet).
 * Saved as {@code "M1:"} + URL-safe Base64 varints, a few hundred characters a match.
 */
public final class MatchManCounts {

    /** Prefix of the saved form. */
    static final String FORMAT = "M1:";

    /** key = ((ref * 64 + type code) * 2 + role) * 4096 + bucket, sorted; value = the count */
    private final TreeMap<Long, Integer> counts = new TreeMap<>();

    private MatchManCounts() {
    }

    /** The bucket an event is counted under: what its kind of event tells apart (0 for a kind with none). */
    public static int bucketOf(MatchEvent e) {
        switch (e.type()) {
            case PASS: // PASS-WHY: +2 for a long ball (an older count has buckets 0 and 1 only: ground and long together)
                return (e.passFound() ? 1 : 0) + (e.passLong() ? 2 : 0);
            case CHARGE:
                return e.chargeKind();
            case FOUL:
            case OFFSIDE_APPEAL:
                return e.foulKind() * 2 + (e.given() ? 1 : 0);
            case SHOT:
                return e.header() ? 1 : 0;
            case SAVE:
                return e.bigSave() ? 1 : 0;
            case GOAL:
                return e.ownGoal() ? 1 : 0;
            case INJURY:
                return e.severity();
            case PENALTY:
                return Math.max(0, e.penaltyResult());
            case NEAR_MISS:
                return e.missOver() ? 1 : 0;
            case WOODWORK:
                return e.data();
            default:
                return 0;
        }
    }

    /** The counts of every man in {@code log} (null: none). */
    public static MatchManCounts fromLog(MatchEventLog log) {
        if (log == null) {
            return null;
        }
        MatchManCounts c = new MatchManCounts();
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            if (e.type() == null) {
                continue;
            }
            int bucket = Math.max(0, Math.min(4095, bucketOf(e)));
            if (e.actor() >= 0) {
                c.counts.merge(key(e.actor(), e.type().code(), 0, bucket), 1, Integer::sum);
            }
            if (e.other() >= 0) {
                c.counts.merge(key(e.other(), e.type().code(), 1, bucket), 1, Integer::sum);
            }
        }
        return c;
    }

    /** The match's counts: the stored ones, else from its event log; null for a match the ECS engine did not play. */
    public static MatchManCounts of(Match match) {
        if (match == null) {
            return null;
        }
        MatchManCounts stored = decode(match.getManCounts());
        return stored != null ? stored : fromLog(MatchEvents.of(match));
    }

    private static long key(int ref, int code, int role, int bucket) {
        return (((long) ref * 64 + code) * 2 + role) * 4096 + bucket;
    }

    /** How many {@code type} events of bucket {@code bucket} the man {@code ref} was the actor (or the other man) of. */
    public int count(int ref, MatchEventType type, boolean asOther, int bucket) {
        return counts.getOrDefault(key(ref, type.code(), asOther ? 1 : 0, bucket), 0);
    }

    /** {@link #count(int, MatchEventType, boolean, int)} over every bucket. */
    public int count(int ref, MatchEventType type, boolean asOther) {
        long from = key(ref, type.code(), asOther ? 1 : 0, 0);
        int sum = 0;
        for (int v : counts.subMap(from, from + 4096).values()) {
            sum += v;
        }
        return sum;
    }

    /** True when some man has a count of a {@code type} event (as its actor or its other man). */
    public boolean has(MatchEventType type) {
        for (long k : counts.keySet()) {
            if ((k / 4096 / 2) % 64 == type.code()) {
                return true;
            }
        }
        return false;
    }

    /** True when no man has a count. */
    public boolean isEmpty() {
        return counts.isEmpty();
    }

    /** The saved form. */
    public String encode() {
        ByteArrayOutputStream out = new ByteArrayOutputStream(counts.size() * 4 + 4);
        varint(out, counts.size());
        long prev = 0;
        for (Map.Entry<Long, Integer> e : counts.entrySet()) {
            long delta = e.getKey() - prev;
            prev = e.getKey();
            varint(out, delta);
            varint(out, e.getValue());
        }
        return FORMAT + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Reads a saved form; null when {@code text} is null, of another format or damaged. */
    public static MatchManCounts decode(String text) {
        if (text == null || !text.startsWith(FORMAT)) {
            return null;
        }
        try {
            byte[] bytes = Base64.getUrlDecoder().decode(text.substring(FORMAT.length()));
            int[] at = { 0 };
            long n = readVarint(bytes, at);
            if (n < 0 || n > bytes.length) {
                return null;
            }
            MatchManCounts c = new MatchManCounts();
            long key = 0;
            for (long i = 0; i < n; i++) {
                key += readVarint(bytes, at);
                c.counts.put(key, (int) readVarint(bytes, at));
            }
            return at[0] == bytes.length ? c : null;
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            return null;
        }
    }

    private static void varint(ByteArrayOutputStream out, long v) {
        while ((v & ~0x7FL) != 0) {
            out.write((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        out.write((int) v);
    }

    private static long readVarint(byte[] bytes, int[] at) {
        long v = 0;
        int shift = 0;
        while (true) {
            byte b = bytes[at[0]++];
            v |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return v;
            }
            shift += 7;
            if (shift > 63) {
                throw new IllegalArgumentException("varint too long");
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MatchManCounts other && counts.equals(other.counts);
    }

    @Override
    public int hashCode() {
        return counts.hashCode();
    }

    @Override
    public String toString() {
        return counts.toString();
    }
}
