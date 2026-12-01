package com.rndmodgames.futtoboru.ui.shell;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * U-20d: the settings window's values apart from the widgets. Each setting has a tab, a default, the value in use
 * (saved) and the value shown (pending). The controls change the pending value only; Apply takes the pending ones
 * ({@link #pendingKeys()}) and {@link #commit}s each; Back without Apply {@link #discard}s them. The dot of a row
 * shows a value other than the default ({@link #isChanged}).
 */
public final class PendingSettings {

    private static final class Setting {
        final String tab;
        final String fallback;
        String saved;
        String pending;

        Setting(String tab, String fallback, String saved) {
            this.tab = tab;
            this.fallback = fallback;
            this.saved = saved;
            this.pending = saved;
        }
    }

    private final Map<String, Setting> settings = new LinkedHashMap<>();

    /** adds a setting (in the order Apply takes them); a null value in use counts as the default */
    public PendingSettings add(String tab, String key, String fallback, String saved) {
        settings.put(key, new Setting(tab, fallback, saved != null ? saved : fallback));
        return this;
    }

    public boolean has(String key) {
        return settings.containsKey(key);
    }

    /** @return the value shown (pending) */
    public String get(String key) {
        return setting(key).pending;
    }

    /** @return the value in use */
    public String saved(String key) {
        return setting(key).saved;
    }

    public String fallback(String key) {
        return setting(key).fallback;
    }

    /** a control changed: the value is pending until Apply */
    public void set(String key, String value) {
        setting(key).pending = value;
    }

    /** @return true when the shown value is not the default (the dot of the row) */
    public boolean isChanged(String key) {
        Setting s = setting(key);
        return !Objects.equals(s.pending, s.fallback);
    }

    /** @return true when the shown value is not the one in use (waits for Apply) */
    public boolean isPending(String key) {
        Setting s = setting(key);
        return !Objects.equals(s.pending, s.saved);
    }

    /** @return how many settings wait for Apply ("N unsaved changes") */
    public int pendingCount() {
        int n = 0;
        for (String key : settings.keySet()) {
            if (isPending(key)) {
                n++;
            }
        }
        return n;
    }

    /** @return the settings waiting for Apply, in the order they were added */
    public List<String> pendingKeys() {
        List<String> keys = new ArrayList<>();
        for (String key : settings.keySet()) {
            if (isPending(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    /** @return the settings of a tab, in order */
    public List<String> keysOf(String tab) {
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, Setting> e : settings.entrySet()) {
            if (e.getValue().tab.equals(tab)) {
                keys.add(e.getKey());
            }
        }
        return keys;
    }

    /** @return true when a setting of the tab shows a value other than its default (Restore this tab has work) */
    public boolean tabChanged(String tab) {
        for (String key : keysOf(tab)) {
            if (isChanged(key)) {
                return true;
            }
        }
        return false;
    }

    /** Restore this tab: every setting of the tab shows its default (pending, applied with Apply) */
    public void restoreTab(String tab) {
        for (String key : keysOf(tab)) {
            set(key, fallback(key));
        }
    }

    /** Back without Apply: every setting shows the value in use again */
    public void discard() {
        for (Setting s : settings.values()) {
            s.pending = s.saved;
        }
    }

    /** the pending value was applied: it is the value in use now */
    public void commit(String key) {
        Setting s = setting(key);
        s.saved = s.pending;
    }

    /** a change was undone (a display mode not kept): the value is in use and shown again */
    public void revert(String key, String value) {
        Setting s = setting(key);
        s.saved = value;
        s.pending = value;
    }

    private Setting setting(String key) {
        Setting s = settings.get(key);
        if (s == null) {
            throw new IllegalArgumentException("no setting " + key);
        }
        return s;
    }

    /** @return the tab {@code step} away from {@code index}, round the ends (Q / E, Ctrl+Tab) */
    public static int nextTab(int index, int step, int count) {
        return count <= 0 ? 0 : Math.floorMod(index + step, count);
    }

    /**
     * The "Keep this display mode?" countdown: the previous mode comes back when it runs out unless the player keeps
     * the new one.
     */
    public static final class Countdown {

        private float left;

        public Countdown(float seconds) {
            this.left = seconds;
        }

        /** @return true once the time ran out */
        public boolean advance(float delta) {
            left -= Math.max(0f, delta);
            return left <= 0f;
        }

        /** @return the whole seconds left, as shown (15 ... 1, 0 at the end) */
        public int secondsLeft() {
            return Math.max(0, (int) Math.ceil(left));
        }
    }
}
