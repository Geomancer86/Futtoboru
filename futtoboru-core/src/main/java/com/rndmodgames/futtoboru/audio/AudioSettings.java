package com.rndmodgames.futtoboru.audio;

/**
 * SND-02 defaults and the desktop launcher's OpenAL setup (MATCH_SOUND §3). Sound is on at first launch with master
 * 70 (producer); the bus levels are {@code placeholder} (D30) until SND-10's volume rows and a listen pass.
 */
public final class AudioSettings {

    /** Sound off at first launch (producer playtest 8 Dec: "sound is very bad, disable it"); Settings keeps the switch. */
    public static final boolean DEFAULT_SOUND_ON = false;
    /** Mute when the window loses focus, on by default. */
    public static final boolean DEFAULT_MUTE_UNFOCUSED = true;

    /** Slider levels 0..100. Master 70 is the producer's; the rest are placeholder (D30). */
    public static final float DEFAULT_MASTER = 70f;
    public static final float DEFAULT_CROWD = 80f;
    public static final float DEFAULT_EFFECTS = 100f;
    public static final float DEFAULT_INTERFACE = 60f;

    /** LWJGL3 {@code setAudioConfig}: OpenAL sources (the mixer's voice budget), buffer size, buffer count. */
    public static final int SIMULTANEOUS_SOURCES = 32;
    public static final int BUFFER_SIZE = 512;
    public static final int BUFFER_COUNT = 9;

    private AudioSettings() {
    }

    /** The default slider of a bus (the whistle rides Effects). */
    public static float defaultLevel(Bus bus) {
        switch (bus.sliderBus()) {
            case CROWD:
                return DEFAULT_CROWD;
            case INTERFACE:
                return DEFAULT_INTERFACE;
            default:
                return DEFAULT_EFFECTS;
        }
    }
}
