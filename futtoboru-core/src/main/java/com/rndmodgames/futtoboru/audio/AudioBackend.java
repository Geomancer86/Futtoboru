package com.rndmodgames.futtoboru.audio;

/**
 * SND-02 (docs/design/MATCH_SOUND.md §3): the only door to the sound device. The {@link Mixer} talks to this and
 * nothing else, so it carries no Gdx types; {@link GdxAudioBackend} plays for real, {@link NullAudioBackend} is used
 * when there is no audio device (headless runs, tests), and tests use a recording fake.
 * <p>
 * Handles name a loaded sound (from {@link #load} or {@link #openStream}); voice ids name one playing instance.
 * A negative handle or voice id means "nothing": a missing file or a refused play.
 */
public interface AudioBackend {

    /** Loads a one-shot sample; a negative handle when the file is missing or cannot be read. */
    int load(String path);

    /** Opens a streamed loop (crowd beds, 20-40 s); a negative handle when missing. Played with {@link #loop}. */
    int openStream(String path);

    /** Plays a handle once; volume 0..1, pitch 1 = as recorded, pan -1 left .. 1 right. A negative id if refused. */
    long play(int handle, float volume, float pitch, float pan);

    /** Plays a handle looping until {@link #stop}; same arguments as {@link #play}. */
    long loop(int handle, float volume, float pitch, float pan);

    void setVolume(long voice, float volume);

    void setPan(long voice, float pan, float volume);

    void stop(long voice);

    void stopAll();

    /** Frees every loaded sound. */
    void dispose();
}
