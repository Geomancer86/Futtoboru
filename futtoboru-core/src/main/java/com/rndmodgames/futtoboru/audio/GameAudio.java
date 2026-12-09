package com.rndmodgames.futtoboru.audio;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * SND-10: the game's one {@link Mixer}. {@code Futtoboru.create()} starts it with the saved {@link SoundLevels}, the
 * Settings sliders preview on it while dragged, and the match screens play through it. Before {@link #start} (tests,
 * tools) it is a silent mixer at the defaults, so callers never see null.
 */
public final class GameAudio {

    private static Mixer mixer;

    private GameAudio() {
    }

    /** The game's mixer: the libGDX device (or silence when there is none), the wall clock and the window focus. */
    public static synchronized Mixer start(SoundLevels saved) {
        return start(GdxAudioBackend.create(), System::currentTimeMillis, WindowFocus::isFocused, saved);
    }

    /** A mixer over the given backend, clock and focus, with {@code saved} put on it (tests use a fake backend). */
    public static synchronized Mixer start(AudioBackend backend, LongSupplier clock, BooleanSupplier focus,
            SoundLevels saved) {
        if (mixer != null) {
            mixer.stopAll();
        }
        mixer = new Mixer(backend, clock, focus, Mixer.DEFAULT_VOICE_BUDGET);
        (saved != null ? saved : SoundLevels.defaults()).applyTo(mixer);
        return mixer;
    }

    /** The mixer in use; a silent one at the defaults when the game has not started one. */
    public static synchronized Mixer mixer() {
        if (mixer == null) {
            mixer = new Mixer(new NullAudioBackend(), System::currentTimeMillis);
            SoundLevels.defaults().applyTo(mixer);
        }
        return mixer;
    }

    /** Stops every voice and forgets the mixer (the game is closing). */
    public static synchronized void stop() {
        if (mixer != null) {
            mixer.stopAll();
            mixer = null;
        }
    }
}
