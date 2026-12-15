package com.rndmodgames.futtoboru;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * T-06: no test class leaves the database bound to its game for the next one. Loading a save
 * ({@code SaveCodec.decode} -> {@code SaveLinks} -> {@link DatabaseLoader#bindGame}) puts the game's clubs, people and
 * competitions into the shared lookups, which is right in the game but, after a hand-built test game, leaves later
 * classes with clubs that have no players or country. Registered for every test class through
 * {@code META-INF/services} and {@code junit-platform.properties} (autodetection): before and after each class, a
 * database that is bound to a game is rebuilt from its data (fresh, unbound). An unbound one is left alone, so the
 * check costs nothing for classes that never load a save.
 */
public class FreshDatabaseExtension implements BeforeAllCallback, AfterAllCallback {

    @Override
    public void beforeAll(ExtensionContext context) {
        unbind();
    }

    @Override
    public void afterAll(ExtensionContext context) {
        unbind();
    }

    static void unbind() {
        // FIX-ECORATE: no class reads the pound rate on the day a class before it left
        com.rndmodgames.futtoboru.engine.finances.BookMoney.useDay(null);
        DatabaseLoader.resetStartSeasonChoice(); // TEST-LEAK-SEASON: a class's chooseStartSeason ends with the class
        if (DatabaseLoader.isBoundToGame()) {
            DatabaseLoader.rebuild();
        }
    }
}
