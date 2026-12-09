package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * DISMISS-CHECK: {@link PlayerBot} at Nottingham Forest, seed 1888, 1888 to mid-1891. The committees of the whole
 * game (AI clubs and the player) dismiss at most a handful of secretaries a season; a run-away committee effect
 * (a weight applied daily, a statement every Monday) shows here first. Prints the per-season counts.
 */
@Tag("slow")
class DismissalRateBotTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void secretariesAreDismissedAtTheOldRate() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        p.dismissalsPerSeason = 99;
        p.until = LocalDate.of(1891, 6, 5);
        GameplayRun run = GameplayRun.play(p);
        System.out.println("DISMISSALS-BY-SEASON " + run.dismissalsBySeason);
        for (int d : run.dismissalsBySeason) {
            assertTrue(d <= 5, "dismissals in a season " + run.dismissalsBySeason);
        }
    }
}
