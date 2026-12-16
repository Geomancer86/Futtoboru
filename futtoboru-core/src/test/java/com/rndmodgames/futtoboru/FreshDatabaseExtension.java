package com.rndmodgames.futtoboru;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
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
        if (context.getTestClass().map(FreshDatabaseExtension::isOuter).orElse(true)) {
            stopHeadlessGames();
        }
        context.getTestClass().ifPresent(FreshDatabaseExtension::dropWorlds);
        unbind();
    }

    /** A {@code @Nested} class still runs inside its outer class's game. */
    private static boolean isOuter(Class<?> testClass) {
        return !testClass.isMemberClass();
    }

    /**
     * TEST-LEAK-HEAP: ends the main loop of every headless game a finished class started. Nobody stopped them: each of
     * the 866 classes on {@link BaseTest} left a thread updating its game 30 times a second, and its whole saved game
     * with it, until the test JVM ended.
     */
    static void stopHeadlessGames() {
        List<Thread> stopping = new ArrayList<>();
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            HeadlessApplication app = appOf(t);
            if (app != null) {
                set(app, "running", false);
                stopping.add(t);
            }
        }
        for (Thread t : stopping) {
            try {
                t.join(5_000); // a loop turn is 33 ms; a game still loading is left to finish by itself
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** The headless game whose main loop {@code t} runs, or null (its thread is an inner class of the application). */
    private static HeadlessApplication appOf(Thread t) {
        if (!t.getClass().getName().startsWith(HeadlessApplication.class.getName() + "$")) {
            return null;
        }
        for (Field f : t.getClass().getDeclaredFields()) {
            if (HeadlessApplication.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                try {
                    return (HeadlessApplication) f.get(t);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return null;
    }

    private static void set(HeadlessApplication app, String name, boolean value) {
        try {
            Field f = HeadlessApplication.class.getDeclaredField(name);
            f.setAccessible(true);
            f.setBoolean(app, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * TEST-LEAK-HEAP: a finished class lets go of the game worlds in its static fields. One loaded world is about 500 MB,
     * one test JVM runs hundreds of classes, and a static field keeps its world until the JVM ends: five or six of them
     * filled the heap. Only non-final fields holding a world are cleared, so never declare one {@code static final}.
     */
    static void dropWorlds(Class<?> testClass) {
        for (Field field : testClass.getDeclaredFields()) {
            int mods = field.getModifiers();
            if (!Modifier.isStatic(mods) || Modifier.isFinal(mods) || field.getType().isPrimitive()
                    || !field.getType().getName().startsWith("com.rndmodgames.futtoboru.")) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(null, null);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("could not clear " + field, e);
            }
        }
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
