package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;

/**
 * BUG-07a: a screen only reads. The posts, pools and R-04 counts exist when the career is built; the reads the
 * Candidates and Club info screens make leave the save's fingerprint as it was.
 */
@Tag("slow")
class ScreensReadOnlyTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void candidatesAndClubInfo() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        assertNotNull(game.getCandidatePoolSeason(), "the pools are set up with the career");
        assertNotNull(StaffRoles.trainerOf(game, game.getCurrentClub()), "the trainer too");
        assertEquals(true, game.isKnowledgeCounted(), "R-04 counted once, at set-up");
        String before = GameFingerprint.of(game).toString();
        LocalDate day = game.getGameDate().toLocalDate();

        // what Club info reads
        StaffRoles.trainerOf(game, game.getCurrentClub());
        StaffRoles.secretaryOf(game, game.getCurrentClub());
        // what Candidates reads
        var men = CandidatePools.inRegion(game, CandidatePools.regionOf(game.getCurrentClub()).dataId());
        assertFalse(men.isEmpty());
        for (Candidate c : men) {
            Perception.report(game, c.getPlayer(), c, application.random());
            Signings.wantedShillings(game, game.getCurrentClub(), c.getPlayer(), day, application.random());
        }
        assertEquals(before, GameFingerprint.of(game).toString());
    }
}
