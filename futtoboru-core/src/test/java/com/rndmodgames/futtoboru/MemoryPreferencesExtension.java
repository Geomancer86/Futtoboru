package com.rndmodgames.futtoboru;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.rndmodgames.PreferencesManager;

/**
 * FIX-PREFS: every test class keeps the game preferences in memory ({@link PreferencesManager#MEMORY_PROPERTY}), so
 * no test reads the machine's saved settings or writes to them. Surefire sets the property too; this extension
 * (META-INF/services, autodetection) covers a run from the IDE. It runs before the class's own {@code @BeforeAll}.
 */
public class MemoryPreferencesExtension implements BeforeAllCallback {

    @Override
    public void beforeAll(ExtensionContext context) {
        System.setProperty(PreferencesManager.MEMORY_PROPERTY, "true");
    }
}
