package com.rndmodgames.futtoboru.audio;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * SND-02 (docs/design/MATCH_SOUND.md §3): buses, gain curve, voices, ducking and mute over an {@link AudioBackend}.
 * Output only: nothing in the simulation or the engine reads it. It ticks on an injected clock (milliseconds) so
 * tests drive time by hand; no Gdx types in its API.
 * <ul>
 * <li><b>Gain</b> of a voice = its own volume x {@code (bus slider / 100)^2} x {@code (master / 100)^2} x the bus's
 * duck factor; zero while muted or (mute when unfocused) the window has no focus. Muting never changes a slider.</li>
 * <li><b>Voices:</b> at most {@link #DEFAULT_VOICE_BUDGET} at once. Over budget the lowest priority voice is stolen,
 * the oldest of those first; protected cues (whistle, goal roar) are never stolen, and a cue below every stealable
 * voice is dropped. A cue at its own {@code maxVoices} replaces its oldest instance.</li>
 * <li><b>Cooldown:</b> a cue that starts again within its {@code cooldownMs} is dropped.</li>
 * <li><b>Ducking:</b> a cue with a duck lowers the target bus by its dB for its time (the strongest duck wins);
 * the whistle bus is never ducked.</li>
 * </ul>
 */
public final class Mixer {

    /** OpenAL sources the desktop launcher asks for ({@link AudioSettings#SIMULTANEOUS_SOURCES}). */
    public static final int DEFAULT_VOICE_BUDGET = AudioSettings.SIMULTANEOUS_SOURCES;
    /** Voices whose volume changes less than this are not re-sent to the backend. */
    private static final float VOLUME_EPSILON = 1e-4f;

    private static final class Voice {
        final long id;
        final CueSpec cue;
        float volume;
        final long endMs;
        float sent;

        Voice(long id, CueSpec cue, float volume, long endMs, float sent) {
            this.id = id;
            this.cue = cue;
            this.volume = volume;
            this.endMs = endMs;
            this.sent = sent;
        }
    }

    private static final class Duck {
        final Bus bus;
        final float factor;
        final long untilMs;

        Duck(Bus bus, float factor, long untilMs) {
            this.bus = bus;
            this.factor = factor;
            this.untilMs = untilMs;
        }
    }

    private final AudioBackend backend;
    private final LongSupplier clock;
    private final BooleanSupplier focus;
    private final int voiceBudget;

    private final Map<Bus, Float> levels = new EnumMap<>(Bus.class);
    private float master = AudioSettings.DEFAULT_MASTER;
    private boolean muted = !AudioSettings.DEFAULT_SOUND_ON;
    private boolean muteWhenUnfocused = AudioSettings.DEFAULT_MUTE_UNFOCUSED;
    private boolean focused = true;

    /** Playing voices, oldest first. */
    private final List<Voice> voices = new ArrayList<>();
    private final List<Duck> ducks = new ArrayList<>();
    private final Map<String, Long> lastStart = new LinkedHashMap<>();
    /** SND-05: file path to its loaded handle (negative: missing). */
    private final Map<String, Integer> loaded = new LinkedHashMap<>();

    /** A mixer that is always focused. */
    public Mixer(AudioBackend backend, LongSupplier clock) {
        this(backend, clock, () -> true, DEFAULT_VOICE_BUDGET);
    }

    /** The game's mixer: {@code new Mixer(GdxAudioBackend.create(), TimeUtils::millis, WindowFocus::isFocused, 32)}. */
    public Mixer(AudioBackend backend, LongSupplier clock, BooleanSupplier focus, int voiceBudget) {
        if (backend == null || clock == null || focus == null || voiceBudget < 1) {
            throw new IllegalArgumentException("mixer needs a backend, a clock, a focus source and a voice budget");
        }
        this.backend = backend;
        this.clock = clock;
        this.focus = focus;
        this.voiceBudget = voiceBudget;
        for (Bus bus : Bus.values()) {
            levels.put(bus.sliderBus(), AudioSettings.defaultLevel(bus));
        }
        this.focused = focus.getAsBoolean();
    }

    // ---- levels and mute -------------------------------------------------------------------------------------

    /** The gain curve: a 0..100 slider to 0..1 gain, {@code (slider / 100)^2}. */
    public static float curve(float slider) {
        float x = clamp(slider, 0f, 100f) / 100f;
        return x * x;
    }

    /** dB to a linear factor ({@code -6 dB} is about 0.5). */
    public static float dbToGain(float db) {
        return (float) Math.pow(10.0, db / 20.0);
    }

    public void setMaster(float slider) {
        master = clamp(slider, 0f, 100f);
        refresh();
    }

    public float getMaster() {
        return master;
    }

    /** Sets a bus slider 0..100 (the whistle bus sets Effects). */
    public void setLevel(Bus bus, float slider) {
        levels.put(bus.sliderBus(), clamp(slider, 0f, 100f));
        refresh();
    }

    public float getLevel(Bus bus) {
        return levels.get(bus.sliderBus());
    }

    /** Mute keeps every slider as it is. */
    public void setMuted(boolean value) {
        muted = value;
        refresh();
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuteWhenUnfocused(boolean value) {
        muteWhenUnfocused = value;
        refresh();
    }

    public boolean isMuteWhenUnfocused() {
        return muteWhenUnfocused;
    }

    /** True when sound reaches the speakers: not muted, and focused or not muting when unfocused. */
    public boolean isAudible() {
        return !muted && (focused || !muteWhenUnfocused);
    }

    /** Bus gain before mute: slider curve x master curve x duck. */
    public float busGain(Bus bus) {
        return curve(getLevel(bus)) * curve(master) * duckFactor(bus);
    }

    /** The current duck factor of a bus (1 = not ducked; the whistle is never ducked). */
    public float duckFactor(Bus bus) {
        if (bus == Bus.WHISTLE) {
            return 1f;
        }
        long now = clock.getAsLong();
        float factor = 1f;
        for (Duck d : ducks) {
            if (d.bus == bus && now < d.untilMs) {
                factor = Math.min(factor, d.factor);
            }
        }
        return factor;
    }

    /** Ducks a bus by {@code db} (negative) for {@code ms} from now. */
    public void duck(Bus bus, float db, long ms) {
        if (bus == null || ms <= 0) {
            return;
        }
        ducks.add(new Duck(bus, Math.min(1f, dbToGain(db)), clock.getAsLong() + ms));
        refresh();
    }

    // ---- loading ---------------------------------------------------------------------------------------------

    /**
     * SND-05: loads a one-shot sample once per path (a later call, from the next match too, reuses the handle, so the
     * device never holds two copies); negative when the file is missing, and a missing file is asked for only once.
     */
    public int load(String path) {
        return loaded.computeIfAbsent(path, backend::load);
    }

    /** SND-07: opens a streamed loop (crowd beds) once per path, like {@link #load}; negative when missing. */
    public int openStream(String path) {
        return loaded.computeIfAbsent("stream:" + path, k -> backend.openStream(path));
    }

    // ---- voices ----------------------------------------------------------------------------------------------

    /**
     * Plays a loaded handle once as {@code cue}. {@code durationMs} is the sample's length: the voice counts against
     * the budget until then. Returns the voice id, or -1 when the cue was dropped (cooldown, over budget, missing).
     */
    public long play(CueSpec cue, int handle, float volume, float pitch, float pan, long durationMs) {
        return start(cue, handle, volume, pitch, pan, false, Math.max(0L, durationMs));
    }

    /** Starts a looping voice (crowd beds); it holds a voice until {@link #stop}. */
    public long loop(CueSpec cue, int handle, float volume, float pitch, float pan) {
        return start(cue, handle, volume, pitch, pan, true, 0L);
    }

    private long start(CueSpec cue, int handle, float volume, float pitch, float pan, boolean looping, long lengthMs) {
        long now = clock.getAsLong();
        expire(now);
        if (handle < 0) {
            return -1;
        }
        Long last = lastStart.get(cue.id());
        if (last != null && now - last < cue.cooldownMs()) {
            return -1;
        }
        Voice ownOldest = null;
        int own = 0;
        for (Voice v : voices) {
            if (v.cue.id().equals(cue.id())) {
                own++;
                if (ownOldest == null) {
                    ownOldest = v;
                }
            }
        }
        if (own >= cue.maxVoices()) {
            stopVoice(ownOldest);
        }
        if (voices.size() >= voiceBudget) {
            Voice victim = lowestPriority();
            if (victim == null || victim.cue.priority() > cue.priority()) {
                return -1;
            }
            stopVoice(victim);
        }
        if (cue.duckBus() != null && cue.duckMs() > 0) {
            ducks.add(new Duck(cue.duckBus(), Math.min(1f, dbToGain(cue.duckDb())), now + cue.duckMs()));
        }
        float base = clamp(volume, 0f, 1f);
        float out = output(cue.bus(), base);
        float p = clamp(pan, -1f, 1f);
        long id = looping ? backend.loop(handle, out, pitch, p) : backend.play(handle, out, pitch, p);
        if (id < 0) {
            return -1;
        }
        lastStart.put(cue.id(), now);
        voices.add(new Voice(id, cue, base, looping ? Long.MAX_VALUE : now + lengthMs, out));
        refresh();
        return id;
    }

    /** The stealable voice with the lowest priority, the oldest among equals; null when every voice is protected. */
    private Voice lowestPriority() {
        Voice best = null;
        for (Voice v : voices) {
            if (v.cue.protectedVoice()) {
                continue;
            }
            if (best == null || v.cue.priority() < best.cue.priority()) {
                best = v;
            }
        }
        return best;
    }

    /** SND-07: changes a playing voice's own volume (0..1; a crowd bed following its layer gain). */
    public void setVolume(long voiceId, float volume) {
        float v = clamp(volume, 0f, 1f);
        for (Voice voice : voices) {
            if (voice.id == voiceId) {
                voice.volume = v;
                float out = output(voice.cue.bus(), v);
                if (Math.abs(out - voice.sent) > VOLUME_EPSILON) {
                    voice.sent = out;
                    backend.setVolume(voice.id, out);
                }
                return;
            }
        }
    }

    public void stop(long voiceId) {
        for (Voice v : voices) {
            if (v.id == voiceId) {
                stopVoice(v);
                return;
            }
        }
    }

    private void stopVoice(Voice v) {
        if (v != null && voices.remove(v)) {
            backend.stop(v.id);
        }
    }

    /** Stops every voice and clears the ducks (leaving the screen). */
    public void stopAll() {
        voices.clear();
        ducks.clear();
        backend.stopAll();
    }

    /** Per frame: ends finished one-shots and ducks, reads the window focus and re-sends changed volumes. */
    public void tick() {
        long now = clock.getAsLong();
        expire(now);
        focused = focus.getAsBoolean();
        refresh();
    }

    public int activeVoices() {
        expire(clock.getAsLong());
        return voices.size();
    }

    public int activeVoices(String cueId) {
        expire(clock.getAsLong());
        int n = 0;
        for (Voice v : voices) {
            if (v.cue.id().equals(cueId)) {
                n++;
            }
        }
        return n;
    }

    public boolean isPlaying(long voiceId) {
        expire(clock.getAsLong());
        for (Voice v : voices) {
            if (v.id == voiceId) {
                return true;
            }
        }
        return false;
    }

    public int getVoiceBudget() {
        return voiceBudget;
    }

    // ---- internals -------------------------------------------------------------------------------------------

    private float output(Bus bus, float base) {
        return isAudible() ? clamp(base * busGain(bus), 0f, 1f) : 0f;
    }

    private void expire(long now) {
        Iterator<Voice> it = voices.iterator();
        while (it.hasNext()) {
            if (it.next().endMs <= now) {
                it.remove();
            }
        }
        ducks.removeIf(d -> d.untilMs <= now);
    }

    private void refresh() {
        for (Voice v : voices) {
            float out = output(v.cue.bus(), v.volume);
            if (Math.abs(out - v.sent) > VOLUME_EPSILON) {
                v.sent = out;
                backend.setVolume(v.id, out);
            }
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
