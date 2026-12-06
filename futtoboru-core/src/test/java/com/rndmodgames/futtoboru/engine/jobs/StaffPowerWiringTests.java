package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * MGR-05: the {@code staff} power wired into {@link TrainerHiring#engage}: a top post who holds it engages the man
 * alone (no vote, even above the band); a club whose committee holds it votes as before.
 */
@Tag("slow")
class StaffPowerWiringTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime day;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        mine.setClubBalance(new BigDecimal("500"));
    }

    /** a search with applicants in, the first one asking far above the committee's band */
    private Long applicantAboveTheBand() {
        TrainerHiring.dismiss(game, mine, day);
        TrainerHiring.advertise(game, mine, day);
        for (int i = 0; i < TrainerHiring.APPLICANTS_AFTER_DAYS; i++) {
            day = day.plusDays(1);
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        assertNotNull(s);
        assertTrue(s.isApplicantsIn());
        s.getAsks().set(0, 240 * 1000); // a thousand pounds a week: no committee passes it
        return s.getApplicants().get(0);
    }

    @Test
    void theCommitteeHoldsStaffIn1888AndVotesTheWage() {
        assertFalse(ClubPowers.topPostDecides(game, mine, ClubPowers.STAFF));
        TrainerHiring.Outcome o = TrainerHiring.engage(game, mine, applicantAboveTheBand(), day);
        assertNotNull(o.vote());
        assertTrue(o.vote().voted(), "above the band the committee votes, as before");
        assertEquals(TrainerHiring.Result.VOTED_DOWN, o.result());
    }

    @Test
    void aTopPostWhoHoldsStaffEngagesAloneWithNoVote() {
        game.getWorld().put(WorldOptions.WORLD_MODE, WorldMode.SANDBOX.id());
        game.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + mine.getDataId(), "manager");
        assertTrue(ClubPowers.topPostDecides(game, mine, ClubPowers.STAFF));
        TrainerHiring.Outcome o = TrainerHiring.engage(game, mine, applicantAboveTheBand(), day);
        assertEquals(TrainerHiring.Result.ENGAGED, o.result());
        assertFalse(o.vote().voted(), "no vote is taken");
    }
}
