package com.rndmodgames.futtoboru;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.ScriptsManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

public class BaseTest {

    //
    protected static Futtoboru application;

    //
    protected static FuttoboruGameEngine gameEngine;
    protected static ScriptsManager scriptsManager;
    protected static AuthorityManager authorityManager;

    @BeforeAll
    static void preload() {

        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;

        //
        // POST-01: a forced seed, so a frozen or waterlogged ground never postpones a match at random (tests that sweep seeds call setSeed)
        application = new Futtoboru(1888L);

        // FIX-ARGM-08: the contract calendar is a static; a class that started a 1967 career left it on the calendar year
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useEngland();

        // Initialize the Saved Game
        application.setCurrentGame(new SaveGame());

        // Initialize Script Manager
        scriptsManager = new ScriptsManager(application);

        // Initialize the Authority Manager
        authorityManager = new AuthorityManager(application);

        // Initialize Game Engine
        gameEngine = new FuttoboruGameEngine(application, scriptsManager, authorityManager);

        // Set the Script Manager
        application.setScriptsManager(scriptsManager);

        // Set the Game Engine
        application.setGameEngine(gameEngine);

        // FIX-HEADLESS: a mock GL left behind by an earlier test class (Gdx.gl is static) made create() build the
        // splash screen, whose SpriteBatch cannot compile a shader on a mock: create() threw on the app thread and
        // the next class timed out. A headless create() runs without GL, as in a fresh JVM.
        clearLeftoverGl();

        new Headless(application, config);

        // Wait until create() (which loads the database) has finished on the app thread
        awaitHeadlessCreate();
    }

    /** Drops any GL a previous test left in the static {@link Gdx} fields; a headless app has none. */
    public static void clearLeftoverGl() {
        Gdx.gl = null;
        Gdx.gl20 = null;
        Gdx.gl30 = null;
    }

    /**
     * A {@link HeadlessApplication} that remembers what create() (or the loop) threw on its thread, so
     * {@link #awaitHeadlessCreate()} reports that exception at once instead of timing out.
     */
    public static class Headless extends HeadlessApplication {

        private volatile Throwable failure;

        public Headless(ApplicationListener listener, HeadlessApplicationConfiguration config) {
            super(listener, config);
        }

        @Override
        protected void mainLoop() {
            try {
                super.mainLoop();
            } catch (RuntimeException | Error e) {
                failure = e;
                throw e;
            }
        }

        public Throwable failure() {
            return failure;
        }
    }

    /**
     * HeadlessApplication runs create() on its own thread, and DatabaseLoader.getInstance() publishes
     * the instance before it finishes loading, so a test reading the database right away could see
     * empty seasons (failed on Linux CI, 2026-11-27, where test classes run in another order).
     * A posted runnable only runs after create() completes, so waiting for it is enough.
     * If the app thread dies first (create() threw), this fails at once with that exception as the cause.
     */
    public static void awaitHeadlessCreate() {
        CountDownLatch created = new CountDownLatch(1);
        Gdx.app.postRunnable(created::countDown);
        Thread appThread = appThread();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
        try {
            while (!created.await(50, TimeUnit.MILLISECONDS)) {
                Throwable failure = Gdx.app instanceof Headless ? ((Headless) Gdx.app).failure() : null;
                if (failure != null) {
                    throw new IllegalStateException("Headless application create() failed: " + failure, failure);
                }
                if (appThread != null && !appThread.isAlive()) {
                    throw new IllegalStateException("Headless application thread died before create() finished"
                            + " (its exception is on stderr)");
                }
                if (System.nanoTime() > deadline) {
                    throw new IllegalStateException("Headless application did not finish create() in 60 s");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** The app's main loop thread (a protected field of HeadlessApplication), or null if it cannot be read. */
    private static Thread appThread() {
        if (!(Gdx.app instanceof HeadlessApplication)) {
            return null;
        }
        try {
            Field f = HeadlessApplication.class.getDeclaredField("mainLoopThread");
            f.setAccessible(true);
            return (Thread) f.get(Gdx.app);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
