package com.rndmodgames.futtoboru.audio;

/**
 * SND-02: how the mixer treats one cue (later read from {@code audio/sounds.json}, SND-03). Priority: higher wins a
 * voice. {@code protectedVoice} cues (whistle, goal roar) are never stolen. {@code maxVoices} caps the cue's own
 * instances (the oldest is replaced); {@code cooldownMs} drops a repeat that comes too soon. A cue may duck another
 * bus while it starts ({@code duckBus}, {@code duckDb} negative, {@code duckMs}).
 */
public record CueSpec(String id, Bus bus, int priority, int maxVoices, long cooldownMs, boolean protectedVoice,
        Bus duckBus, float duckDb, long duckMs) {

    public CueSpec {
        if (id == null || bus == null) {
            throw new IllegalArgumentException("cue needs an id and a bus");
        }
        if (maxVoices < 1) {
            throw new IllegalArgumentException("maxVoices must be at least 1: " + id);
        }
    }

    /** A cue that ducks nothing. */
    public static CueSpec of(String id, Bus bus, int priority, int maxVoices, long cooldownMs, boolean protectedVoice) {
        return new CueSpec(id, bus, priority, maxVoices, cooldownMs, protectedVoice, null, 0f, 0L);
    }

    /** The same cue, ducking {@code target} by {@code db} (negative) for {@code ms} each time it starts. */
    public CueSpec ducking(Bus target, float db, long ms) {
        return new CueSpec(id, bus, priority, maxVoices, cooldownMs, protectedVoice, target, db, ms);
    }
}
