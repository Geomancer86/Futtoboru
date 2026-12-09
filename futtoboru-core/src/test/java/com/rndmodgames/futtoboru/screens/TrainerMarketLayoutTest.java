package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRN-02 (D46 headless): the Training page on the autumn save at 1280x720 and 2560x1440 lists the trainers out of
 * work with the club that let them go and why, and an applicant who is another club's trainer says so.
 */
@Tag("slow")
class TrainerMarketLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private void passDays(int n) {
        LocalDateTime day = game.getGameDate();
        for (int i = 0; i < n; i++) {
            day = day.plusDays(1);
            game.setGameDate(day);
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
    }

    private Club rival() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && StaffRoles.trainerOf(game, c) != null
                    && TrainerHiring.searchOf(game, c) == null) {
                return c;
            }
        }
        throw new AssertionError("no rival with a trainer");
    }

    @Test
    void theMarketListsTheDismissedMenWithTheReasonAndFits() {
        openScreen(BOTH[0][0], BOTH[0][1]);
        open(GameScreenId.TRAINING);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.getValue("training_trainer_market")), "the market's heading");

        Club rival = rival();
        Person old = StaffRoles.trainerOf(game, rival);
        TrainerHiring.dismiss(game, rival, game.getGameDate(), TrainerSearch.REASON_POOR_SEASON);
        passDays(TrainerHiring.NOTICE_DAYS + 1);
        List<TrainerHiring.MarketMan> market = TrainerHiring.market(game, TrainerHiring.MARKET_LINES);
        assertFalse(market.isEmpty());
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            shown = text(stage().getRoot());
            assertTrue(shown.contains(old.getLastname()), "the man on the market at " + size[0]);
            assertTrue(shown.contains(LanguageModLoader.getValue("trainer_reason_poor_season")), "and why");
            assertTrue(shown.contains(rival.getName()), "and who let him go");
            assertSound("the market at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void anApplicantFromAnotherClubSaysWhereHeIsAndFits() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        Club rival = rival();
        Person theirs = StaffRoles.trainerOf(game, rival);
        TrainerHiring.dismiss(game, mine, game.getGameDate());
        TrainerHiring.advertise(game, mine, game.getGameDate());
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        passDays((int) java.time.temporal.ChronoUnit.DAYS.between(game.getGameDate(), s.getApplicantsDue()));
        assertTrue(s.isApplicantsIn());
        s.getApplicants().add(theirs.getId());
        s.getAsks().add(300);
        s.setPoached(theirs.getId(), rival.getId());
        String note = TrainerHiring.poachNote(game, s, theirs.getId());
        assertNotNull(note);
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            assertTrue(shown.contains(note), "the drawn man's line says where he is at " + size[0]);
            assertSound("the drawn applicant at " + size[0] + "x" + size[1]);
        }
    }
}
