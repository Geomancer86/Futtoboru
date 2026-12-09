package com.rndmodgames.futtoboru.audio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * SND-02 test backend: plays nothing, records every call with the clock time, and keeps each live voice's last volume.
 */
public final class FakeAudioBackend implements AudioBackend {

    /** One recorded call. */
    public record Call(long timeMs, String op, int handle, long voice, float volume) {
    }

    private final LongSupplier clock;
    private final List<Call> calls = new ArrayList<>();
    private final Map<Long, Float> live = new LinkedHashMap<>();
    private int nextHandle;
    private long nextVoice;

    public FakeAudioBackend(LongSupplier clock) {
        this.clock = clock;
    }

    public List<Call> calls() {
        return calls;
    }

    public List<Call> calls(String op) {
        List<Call> out = new ArrayList<>();
        for (Call c : calls) {
            if (c.op().equals(op)) {
                out.add(c);
            }
        }
        return out;
    }

    /** The last volume sent to a voice that has not been stopped, or null. */
    public Float volumeOf(long voice) {
        return live.get(voice);
    }

    private void record(String op, int handle, long voice, float volume) {
        calls.add(new Call(clock.getAsLong(), op, handle, voice, volume));
    }

    @Override
    public int load(String path) {
        int h = nextHandle++;
        record("load", h, -1, 0f);
        return h;
    }

    @Override
    public int openStream(String path) {
        int h = nextHandle++;
        record("openStream", h, -1, 0f);
        return h;
    }

    @Override
    public long play(int handle, float volume, float pitch, float pan) {
        long v = nextVoice++;
        live.put(v, volume);
        record("play", handle, v, volume);
        return v;
    }

    @Override
    public long loop(int handle, float volume, float pitch, float pan) {
        long v = nextVoice++;
        live.put(v, volume);
        record("loop", handle, v, volume);
        return v;
    }

    @Override
    public void setVolume(long voice, float volume) {
        if (live.containsKey(voice)) {
            live.put(voice, volume);
        }
        record("setVolume", -1, voice, volume);
    }

    @Override
    public void setPan(long voice, float pan, float volume) {
        record("setPan", -1, voice, volume);
    }

    @Override
    public void stop(long voice) {
        live.remove(voice);
        record("stop", -1, voice, 0f);
    }

    @Override
    public void stopAll() {
        live.clear();
        record("stopAll", -1, -1, 0f);
    }

    @Override
    public void dispose() {
        record("dispose", -1, -1, 0f);
    }
}
