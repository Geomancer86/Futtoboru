package com.rndmodgames.futtoboru.audio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.rndmodgames.futtoboru.system.Log;

/**
 * SND-02: the real backend. One-shots are {@code Gdx.audio.newSound}; streams (crowd beds) are {@code newMusic},
 * one instance per handle. A file that is missing or fails to decode makes its handle negative and logs once, so the
 * cue it belongs to stays silent (MATCH_SOUND §3 "Loading").
 * <p>
 * Use {@link #create()}: it falls back to {@link NullAudioBackend} when there is no audio device.
 */
public final class GdxAudioBackend implements AudioBackend {

    private static final String TAG = "GdxAudioBackend";

    /** One loaded thing: a sample or a stream. */
    private static final class Loaded {
        final Sound sound;
        final Music music;

        Loaded(Sound sound, Music music) {
            this.sound = sound;
            this.music = music;
        }
    }

    /** One playing instance: the Gdx sound plus the id it gave, or a music stream. */
    private static final class Playing {
        final Loaded loaded;
        final long gdxId;

        Playing(Loaded loaded, long gdxId) {
            this.loaded = loaded;
            this.gdxId = gdxId;
        }
    }

    private final List<Loaded> loaded = new ArrayList<>();
    private final Map<Long, Playing> voices = new LinkedHashMap<>();
    private long nextVoice;

    private GdxAudioBackend() {
    }

    /** The Gdx backend when an audio device is up, otherwise the silent {@link NullAudioBackend}. */
    public static AudioBackend create() {
        return hasDevice(Gdx.audio) ? new GdxAudioBackend() : new NullAudioBackend();
    }

    /** False for no audio at all and for libGDX's mock audio (headless backend, or OpenAL failed to start). */
    static boolean hasDevice(Audio audio) {
        return audio != null && Gdx.files != null && !audio.getClass().getSimpleName().contains("Mock");
    }

    @Override
    public int load(String path) {
        try {
            loaded.add(new Loaded(Gdx.audio.newSound(Gdx.files.internal(path)), null));
            return loaded.size() - 1;
        } catch (RuntimeException e) {
            Log.warn(Log.SYSTEM_INIT, TAG, "sound not loaded, cue stays silent: " + path + " (" + e.getMessage() + ")");
            return -1;
        }
    }

    @Override
    public int openStream(String path) {
        try {
            loaded.add(new Loaded(null, Gdx.audio.newMusic(Gdx.files.internal(path))));
            return loaded.size() - 1;
        } catch (RuntimeException e) {
            Log.warn(Log.SYSTEM_INIT, TAG, "stream not opened, bed stays silent: " + path + " (" + e.getMessage() + ")");
            return -1;
        }
    }

    @Override
    public long play(int handle, float volume, float pitch, float pan) {
        return start(handle, volume, pitch, pan, false);
    }

    @Override
    public long loop(int handle, float volume, float pitch, float pan) {
        return start(handle, volume, pitch, pan, true);
    }

    private long start(int handle, float volume, float pitch, float pan, boolean looping) {
        if (handle < 0 || handle >= loaded.size()) {
            return -1;
        }
        Loaded l = loaded.get(handle);
        long gdxId;
        if (l.sound != null) {
            gdxId = looping ? l.sound.loop(volume, pitch, pan) : l.sound.play(volume, pitch, pan);
            if (gdxId < 0) {
                return -1;
            }
        } else {
            l.music.setLooping(looping);
            l.music.setPan(pan, volume);
            l.music.play();
            gdxId = 0;
        }
        long voice = nextVoice++;
        voices.put(voice, new Playing(l, gdxId));
        return voice;
    }

    @Override
    public void setVolume(long voice, float volume) {
        Playing p = voices.get(voice);
        if (p == null) {
            return;
        }
        if (p.loaded.sound != null) {
            p.loaded.sound.setVolume(p.gdxId, volume);
        } else {
            p.loaded.music.setVolume(volume);
        }
    }

    @Override
    public void setPan(long voice, float pan, float volume) {
        Playing p = voices.get(voice);
        if (p == null) {
            return;
        }
        if (p.loaded.sound != null) {
            p.loaded.sound.setPan(p.gdxId, pan, volume);
        } else {
            p.loaded.music.setPan(pan, volume);
        }
    }

    @Override
    public void stop(long voice) {
        Playing p = voices.remove(voice);
        if (p == null) {
            return;
        }
        if (p.loaded.sound != null) {
            p.loaded.sound.stop(p.gdxId);
        } else {
            p.loaded.music.stop();
        }
    }

    @Override
    public void stopAll() {
        for (Loaded l : loaded) {
            if (l.sound != null) {
                l.sound.stop();
            } else {
                l.music.stop();
            }
        }
        voices.clear();
    }

    @Override
    public void dispose() {
        stopAll();
        for (Loaded l : loaded) {
            if (l.sound != null) {
                l.sound.dispose();
            } else {
                l.music.dispose();
            }
        }
        loaded.clear();
    }
}
