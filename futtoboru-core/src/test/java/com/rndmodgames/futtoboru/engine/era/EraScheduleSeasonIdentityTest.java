package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;

/**
 * W-03, the season-level Historical identity guard W-02 left open (WORLD_SETTINGS section 3): a seeded Historical
 * 1888-89 game played into the first League days gives the same results and finances whether the era rules read the
 * shipped profile directly or {@code withSchedule} of an empty schedule.
 */
@Tag("slow")
class EraScheduleSeasonIdentityTest extends BaseTest {

    /** 1 Apr + 200 days: mid-October 1888, five League match days played */
    private static final int DAYS = 200;

    @AfterEach
    void restore() {
        EraRules.alwaysScheduled = false;
    }

    private static GameFingerprint play(boolean scheduled) {
        EraRules.alwaysScheduled = scheduled;
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        if (scheduled) {
            assertNotSame(EraRules.loadedProfile(), EraRules.profile(), "the scheduled path is taken");
        }
        NewGameFixture.play(application, game, DAYS, true);
        return GameFingerprint.of(game);
    }

    @Test
    void anEmptyScheduleChangesNothingInASeededSeason() {
        GameFingerprint shipped = play(false);
        GameFingerprint scheduled = play(true);
        assertTrue(shipped.values().get("matches.played").length() > 20, "League matches were played");
        assertEquals(shipped.toString(), scheduled.toString());
    }
}
