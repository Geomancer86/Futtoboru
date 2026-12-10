package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** RES-04c: the wage a candidate asks is stored in his row when the list is built (the one AI clubs read), seeded */
@Tag("slow")
class CandidateAskedWageTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
    }

    @Test
    void askedWageIsStoredInTheRowAndMatchesTheEngine() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        List<CandidatesScreenTable.Row> rows = CandidatesScreenTable.verdicts(application, mine, save, men, today);
        for (CandidatesScreenTable.Row r : rows) {
            assertTrue(r.asked() > 0, "he asks something");
            assertEquals(Signings.wantedShillings(save, mine, r.c().getPlayer(), today.toLocalDate(),
                    application.random()), r.asked(), "the stored wage is the engine's (what an AI club reads)");
            assertFalse(CandidatesScreenTable.standsOut(r).startsWith("perceive_"), "no raw key");
        }
    }
}
