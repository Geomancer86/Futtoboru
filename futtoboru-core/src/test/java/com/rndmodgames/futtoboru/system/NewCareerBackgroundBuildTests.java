package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * LOAD-H3: New Career (and a season card's rebuild) builds the new world with the database steps off the render
 * thread, as the splash does since LOAD-H1. The seeded world is the same: the same people, clubs, men and drawn values
 * as the build at once and as the old render-thread steps, with the same world seed (the same {@code random.fork}
 * order); and no frame waits on a build step.
 */
@Tag("slow")
class NewCareerBackgroundBuildTests {

    private static final long WORLD_SEED = 4242L;

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theNewCareerBuildOffTheRenderThreadIsTheSeededBuild() throws Exception {
        for (String season : new String[] { "1888-89", "1965-66" }) {
            build(season);
        }
    }

    private static void build(String season) throws Exception {
        Futtoboru app = new Futtoboru(1888L);
        String render = Thread.currentThread().getName();

        app.newGameSteps(WORLD_SEED, true, season).runAll(); // prepareNewGame: everything at once
        String atOnce = BackgroundBuildTests.fingerprint();

        // before LOAD-H3: every step on the render thread, a frame budget between them
        long renderLongest = BackgroundBuildTests.longestFrame(app.newGameSteps(WORLD_SEED, true, season, false));
        assertEquals(render, DatabaseLoader.builtOnThread());
        assertEquals(atOnce, BackgroundBuildTests.fingerprint(), "the render-thread steps build the seeded world");

        // LOAD-H3: the database steps off the render thread
        long backgroundLongest = BackgroundBuildTests.longestFrame(app.newGameSteps(WORLD_SEED, true, season, true));
        assertNotEquals(render, DatabaseLoader.builtOnThread(), "the build ran off the render thread");
        assertFalse(DatabaseLoader.isRebuilding());
        assertEquals(season, DatabaseLoader.getInstance().getStartSeason());
        assertEquals(atOnce, BackgroundBuildTests.fingerprint(), "the background build is the seeded build");
        Log.info(Log.DATA_LOADING, "NewCareerBackgroundBuildTests", season + " longest frame: render-thread steps "
                + renderLongest + " ms, background steps " + backgroundLongest + " ms");
        assertTrue(backgroundLongest < 250, season + ": a frame waited " + backgroundLongest + " ms on a build step");
    }
}
