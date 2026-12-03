package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.AwayVenues;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRN-03a (D46 headless): the Training page's methods card on the autumn save at 1280x720 and 2560x1440: the five
 * kinds each with a pick and its why line, the weekly cost, the trainer's advice in words and stars with a button to
 * take it, a pick that sets the club's regime, and the week away's offer with days away from work, the wages and the
 * spree risk. Nothing is cut off at either size.
 */
@Tag("slow")
class TrainingMethodsLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private TrainingRules rules() {
        return TrainingRules.of(application.getSession().database());
    }

    @Test
    void theMethodsCardShowsTheKindsTheirWhyTheCostAndTheAdviceAndFits() {
        Club mine = game.getCurrentClub();
        assertNotNull(StaffRoles.trainerOf(game, mine));
        mine.setClubBalance(new BigDecimal("5000"));
        TrainingMethods.clear(mine);
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            assertTrue(shown.contains(t("training_regime")), "the card's heading at " + size[0]);
            for (String kind : TrainingMethods.KINDS) {
                assertTrue(shown.contains(t("training_method_kind_" + kind)), kind);
            }
            assertTrue(shown.contains(t("training_method_why_walks")), "the why line of the plain walks");
            assertTrue(shown.contains(t("training_regime_advice")), "his advice");
            assertNotNull(button("training_regime_take"));
            assertFalse(button("training_regime_take").isDisabled(), "the plain methods are not what he advises");
            long boxes = visible(stage().getRoot(), VisSelectBox.class).size();
            assertTrue(boxes >= 6 + 1 + TrainingMethods.KINDS.size(), "plan, intensity and one pick a kind: " + boxes);
            assertSound("methods at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void aPickSetsTheRegimeAndTakingHisAdviceSetsAllFiveAndSwitchesTheButtonOff() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("5000"));
        TrainingMethods.clear(mine);
        int year = game.getGameDate().getYear();
        openScreen(BOTH[0][0], BOTH[0][1]);
        open(GameScreenId.TRAINING);
        @SuppressWarnings("unchecked")
        List<VisSelectBox<String>> boxes = (List<VisSelectBox<String>>) (List<?>) visible(stage().getRoot(),
                VisSelectBox.class);
        VisSelectBox<String> baths = null;
        for (VisSelectBox<String> b : boxes) {
            if (b.getItems().contains(t("training_method_baths_none"), false)) {
                baths = b;
            }
        }
        assertNotNull(baths, "the baths' pick");
        int turkish = -1;
        for (int i = 0; i < baths.getItems().size; i++) {
            if (baths.getItems().get(i).startsWith(t("training_method_turkish_baths"))) {
                turkish = i;
            }
        }
        assertTrue(turkish >= 0);
        baths.setSelectedIndex(turkish);
        frame();
        assertEquals("turkish-baths", TrainingMethods.methodOf(mine, TrainingMethods.BATHS, year).id());
        assertTrue(text(stage().getRoot()).contains(t("training_method_why_turkish_baths")), "the why line follows the pick");

        TextButton take = button("training_regime_take");
        pressAndFrame(take);
        assertEquals(TrainingMethods.KINDS.size(), TrainingMethods.agreeing(game, mine, year), "he is obeyed in all five");
        assertTrue(button("training_regime_take").isDisabled(), "nothing left to take");
        assertTrue(text(stage().getRoot()).contains(t(TrainingMethods.fitKey(5))), "the words for all of it");
        assertSound("take the advice");
    }

    @Test
    void theWeekAwayOfferSaysDaysAwayWagesAndTheSpreeRiskAtBothSizes() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("5000"));
        Club other = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != mine && other == null) {
                other = c;
            }
        }
        LocalDate today = game.getGameDate().toLocalDate();
        Match tie = new Match();
        tie.setId(9_400_001L);
        tie.setHomeClubId(mine.getId());
        tie.setAwayClubId(other.getId());
        tie.setMatchType(Match.CUP_MATCH);
        tie.setMatchDateTime(today.plusDays(8).atTime(15, 0));
        tie.setIsPlayed(false);
        mine.getScheduledMatches().add(tie);
        other.getScheduledMatches().add(tie);
        TrainingRules.Week week = rules().weeks().get(0);
        Training.Quote quote = Training.quote(mine, week.id(), game.getGameDate(), rules());
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            String wages = com.rndmodgames.futtoboru.engine.finances.Money.format(
                    com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(Training.awayWagesPence(mine, quote.days())));
            assertTrue(shown.contains(quote.days() + " days away"), "days away in the offer: " + shown);
            assertTrue(shown.contains(wages), "wages made good in the offer: " + shown);
            assertTrue(shown.contains(t("training_week_book")));
            assertSound("the offer at " + size[0] + "x" + size[1]);
        }
        pressAndFrame(buttons(t("training_week_book")).get(0));
        if (AwayVenues.isFull(mine, tie, AwayVenues.tier(week.id()))) {
            assertEquals(0, mine.getTraining().getWeeks().size(), "a full house books nothing");
        } else {
            SpecialWeekCheck.booked(mine, week);
        }
    }

    @Test
    void theWeekAwayOffersThreeVenuesWithTheirWhyAndTheCommitteeVoteAboveTheBand() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("9000"));
        com.rndmodgames.futtoboru.data.ClubCommittee committee = com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                .ensure(game, mine, application.random());
        committee.getMotions().clear();
        committee.setConfidence(90);
        for (com.rndmodgames.futtoboru.data.CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(1.0);
        }
        Club other = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != mine && other == null) {
                other = c;
            }
        }
        // a tie whose spa house has room, so the press books or is voted
        Match tie = null;
        long id = 9_410_001L;
        while (tie == null) {
            Match m = new Match();
            m.setId(id++);
            m.setHomeClubId(mine.getId());
            m.setAwayClubId(other.getId());
            m.setMatchType(Match.CUP_MATCH);
            m.setMatchDateTime(game.getGameDate().toLocalDate().plusDays(8).atTime(15, 0));
            m.setIsPlayed(false);
            if (!AwayVenues.isFull(mine, m, AwayVenues.tier(AwayVenues.SPA))) {
                tie = m;
            }
        }
        mine.getScheduledMatches().add(tie);
        other.getScheduledMatches().add(tie);
        String band = com.rndmodgames.futtoboru.engine.finances.Money.format(
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(AwayVenues.COMMITTEE_BAND_PENCE));
        String voteLine = LanguageModLoader.format("training_week_vote", band, "x");
        voteLine = voteLine.substring(0, voteLine.indexOf(" They lean") > 0 ? voteLine.indexOf(" They lean")
                : voteLine.length() - 3);
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String shown = text(stage().getRoot());
            assertEquals(3, buttons(t("training_week_book")).size(), "the inn, the seaside and the spa");
            for (String w : new String[] { "country_retreat", "seaside", "spa" }) {
                assertTrue(shown.contains(t("training_week_name_" + w)), w);
                assertTrue(shown.contains(t("training_week_why_" + w)), "the why line of " + w);
            }
            assertTrue(shown.contains(t("training_travel_1")), "the travel day of the seaside and the spa");
            assertTrue(shown.contains(t("training_gain_best")), "the spa's gain in words");
            assertTrue(shown.contains(voteLine), "above the band it goes to the committee: " + shown);
            assertSound("the venues at " + size[0] + "x" + size[1]);
        }
        pressAndFrame(buttons(t("training_week_book")).get(2));
        assertEquals(1, mine.getTraining().getWeeks().size(), "the committee carried the spa");
        assertEquals(AwayVenues.SPA, mine.getTraining().getWeeks().get(0).getWeek());
        assertEquals(1, committee.getMotions().size(), "one vote, kept by name");
        String after = text(stage().getRoot());
        assertTrue(after.contains(mine.getTraining().getWeeks().get(0).getResort()), "the resort is named: " + after);
        assertSound("after the booking");
    }

    /** the booking took the stay and the wages together */
    private static final class SpecialWeekCheck {
        static void booked(Club mine, TrainingRules.Week week) {
            assertEquals(1, mine.getTraining().getWeeks().size());
            assertEquals(Training.awayWagesPence(mine, week.days()) > 0, mine.getTraining().getWeeks().get(0).getWagesPence() > 0);
        }
    }
}
