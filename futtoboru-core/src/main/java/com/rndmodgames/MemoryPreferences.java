package com.rndmodgames;

import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.Preferences;

/**
 * FIX-PREFS: preferences kept in memory only, never written to disk. Tests use them (see
 * {@link PreferencesManager#MEMORY_PROPERTY}) so a test run neither reads the machine's saved settings nor writes to
 * them. Values are kept as strings, like the libGDX file preferences, so a missing key reads the same ("" / default).
 */
public class MemoryPreferences implements Preferences {

    private final Map<String, String> values = new HashMap<>();

    @Override
    public Preferences putBoolean(String key, boolean val) {
        values.put(key, Boolean.toString(val));
        return this;
    }

    @Override
    public Preferences putInteger(String key, int val) {
        values.put(key, Integer.toString(val));
        return this;
    }

    @Override
    public Preferences putLong(String key, long val) {
        values.put(key, Long.toString(val));
        return this;
    }

    @Override
    public Preferences putFloat(String key, float val) {
        values.put(key, Float.toString(val));
        return this;
    }

    @Override
    public Preferences putString(String key, String val) {
        values.put(key, val);
        return this;
    }

    @Override
    public Preferences put(Map<String, ?> vals) {
        for (Map.Entry<String, ?> entry : vals.entrySet()) {
            values.put(entry.getKey(), String.valueOf(entry.getValue()));
        }
        return this;
    }

    @Override
    public boolean getBoolean(String key) {
        return getBoolean(key, false);
    }

    @Override
    public int getInteger(String key) {
        return getInteger(key, 0);
    }

    @Override
    public long getLong(String key) {
        return getLong(key, 0);
    }

    @Override
    public float getFloat(String key) {
        return getFloat(key, 0);
    }

    @Override
    public String getString(String key) {
        return getString(key, "");
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        String value = values.get(key);
        return value == null ? defValue : Boolean.parseBoolean(value);
    }

    @Override
    public int getInteger(String key, int defValue) {
        try {
            String value = values.get(key);
            return value == null ? defValue : Integer.parseInt(value);
        } catch (NumberFormatException malformed) {
            return defValue;
        }
    }

    @Override
    public long getLong(String key, long defValue) {
        try {
            String value = values.get(key);
            return value == null ? defValue : Long.parseLong(value);
        } catch (NumberFormatException malformed) {
            return defValue;
        }
    }

    @Override
    public float getFloat(String key, float defValue) {
        try {
            String value = values.get(key);
            return value == null ? defValue : Float.parseFloat(value);
        } catch (NumberFormatException malformed) {
            return defValue;
        }
    }

    @Override
    public String getString(String key, String defValue) {
        String value = values.get(key);
        return value == null ? defValue : value;
    }

    @Override
    public Map<String, ?> get() {
        return new HashMap<>(values);
    }

    @Override
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    @Override
    public void clear() {
        values.clear();
    }

    @Override
    public void remove(String key) {
        values.remove(key);
    }

    /** nothing to write: memory only */
    @Override
    public void flush() {
        // in memory by design
    }
}
