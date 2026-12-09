package com.rndmodgames.futtoboru.audio;

/**
 * SND-02: the silent backend, used whenever there is no audio device (headless runs, tests, a machine without
 * OpenAL). It hands out real handles and voice ids so the {@link Mixer} runs exactly the same logic, and plays nothing.
 */
public final class NullAudioBackend implements AudioBackend {

    private int nextHandle;
    private long nextVoice;

    @Override
    public int load(String path) {
        return path == null ? -1 : nextHandle++;
    }

    @Override
    public int openStream(String path) {
        return load(path);
    }

    @Override
    public long play(int handle, float volume, float pitch, float pan) {
        return handle < 0 ? -1 : nextVoice++;
    }

    @Override
    public long loop(int handle, float volume, float pitch, float pan) {
        return play(handle, volume, pitch, pan);
    }

    @Override
    public void setVolume(long voice, float volume) {
        // silent
    }

    @Override
    public void setPan(long voice, float pan, float volume) {
        // silent
    }

    @Override
    public void stop(long voice) {
        // silent
    }

    @Override
    public void stopAll() {
        // silent
    }

    @Override
    public void dispose() {
        // nothing loaded
    }
}
