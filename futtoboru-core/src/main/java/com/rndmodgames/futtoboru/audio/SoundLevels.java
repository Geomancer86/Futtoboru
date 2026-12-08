package com.rndmodgames.futtoboru.audio;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * SND-10 (MATCH_SOUND §3): the saved sound settings, one path for all of them: mute, master, the three bus sliders
 * (0..100) and mute when unfocused. Read from and written to the preferences by key (the master key is the old
 * {@code settings.master_sound_level}, so a saved master carries over), and put on a {@link Mixer} at start and while
 * the Settings sliders are dragged. Pure Java: no Gdx types.
 */
public final class SoundLevels {

    /** The master slider (the pre-SND-10 key, kept so an older saved level is read). */
    public static final String MASTER_PREF = "settings.master_sound_level";
    public static final String CROWD_PREF = "settings.bus_sound_level.crowd";
    public static final String EFFECTS_PREF = "settings.bus_sound_level.effects";
    public static final String INTERFACE_PREF = "settings.bus_sound_level.ui";
    public static final String MUTE_PREF = "settings.sound_mute";
    /** Present once the one-time "sound off" migration (SND-OFF) has run; the player's choice is kept after that. */
    public static final String MIGRATED_PREF = "settings.sound_off_migrated";
    public static final String MUTE_UNFOCUSED_PREF = "settings.sound_mute_unfocused";

    private final int master;
    private final int crowd;
    private final int effects;
    private final int ui;
    private final boolean muted;
    private final boolean muteUnfocused;

    public SoundLevels(int master, int crowd, int effects, int ui, boolean muted, boolean muteUnfocused) {
        this.master = clamp(master);
        this.crowd = clamp(crowd);
        this.effects = clamp(effects);
        this.ui = clamp(ui);
        this.muted = muted;
        this.muteUnfocused = muteUnfocused;
    }

    /** First launch: sound on, master 70, the placeholder bus levels of {@link AudioSettings}. */
    public static SoundLevels defaults() {
        return new SoundLevels(Math.round(AudioSettings.DEFAULT_MASTER), Math.round(AudioSettings.DEFAULT_CROWD),
                Math.round(AudioSettings.DEFAULT_EFFECTS), Math.round(AudioSettings.DEFAULT_INTERFACE),
                !AudioSettings.DEFAULT_SOUND_ON, AudioSettings.DEFAULT_MUTE_UNFOCUSED);
    }

    /** The saved settings; a key that is missing or unreadable keeps its default. */
    public static SoundLevels read(Function<String, String> saved) {
        SoundLevels d = defaults();
        return new SoundLevels(level(saved.apply(MASTER_PREF), d.master), level(saved.apply(CROWD_PREF), d.crowd),
                level(saved.apply(EFFECTS_PREF), d.effects), level(saved.apply(INTERFACE_PREF), d.ui),
                flag(saved.apply(MUTE_PREF), d.muted), flag(saved.apply(MUTE_UNFOCUSED_PREF), d.muteUnfocused));
    }

    /** Writes every setting by key (levels as whole numbers, switches as true / false). */
    public void write(BiConsumer<String, String> put) {
        put.accept(MASTER_PREF, Integer.toString(master));
        put.accept(CROWD_PREF, Integer.toString(crowd));
        put.accept(EFFECTS_PREF, Integer.toString(effects));
        put.accept(INTERFACE_PREF, Integer.toString(ui));
        put.accept(MUTE_PREF, Boolean.toString(muted));
        put.accept(MUTE_UNFOCUSED_PREF, Boolean.toString(muteUnfocused));
        put.accept(MIGRATED_PREF, "true");
    }

    /** The same settings with sound muted or not. */
    public SoundLevels withMuted(boolean mute) {
        return new SoundLevels(master, crowd, effects, ui, mute, muteUnfocused);
    }

    /** Puts these settings on the mixer (sliders, mute, mute when unfocused). */
    public void applyTo(Mixer mixer) {
        if (mixer == null) {
            return;
        }
        mixer.setMaster(master);
        mixer.setLevel(Bus.CROWD, crowd);
        mixer.setLevel(Bus.EFFECTS, effects);
        mixer.setLevel(Bus.INTERFACE, ui);
        mixer.setMuted(muted);
        mixer.setMuteWhenUnfocused(muteUnfocused);
    }

    /** A slider value 0..100 from a saved string ("70", "70.0"); {@code fallback} when missing or unreadable. */
    public static int level(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            float f = Float.parseFloat(value.trim());
            return Float.isNaN(f) ? fallback : clamp(Math.round(f));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean flag(String value, boolean fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    public int master() {
        return master;
    }

    public int crowd() {
        return crowd;
    }

    public int effects() {
        return effects;
    }

    public int ui() {
        return ui;
    }

    public boolean muted() {
        return muted;
    }

    public boolean muteUnfocused() {
        return muteUnfocused;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof SoundLevels s)) {
            return false;
        }
        return master == s.master && crowd == s.crowd && effects == s.effects && ui == s.ui && muted == s.muted
                && muteUnfocused == s.muteUnfocused;
    }

    @Override
    public int hashCode() {
        return ((((master * 101 + crowd) * 101 + effects) * 101 + ui) * 2 + (muted ? 1 : 0)) * 2 + (muteUnfocused ? 1 : 0);
    }

    @Override
    public String toString() {
        return "SoundLevels[master=" + master + ", crowd=" + crowd + ", effects=" + effects + ", ui=" + ui + ", muted="
                + muted + ", muteUnfocused=" + muteUnfocused + "]";
    }
}
