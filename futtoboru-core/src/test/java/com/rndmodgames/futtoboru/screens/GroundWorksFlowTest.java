package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-01a (D46): the committee screen's ground works, headless at 1280x720: in season they wait and say why, in the
 * close season a proposal is voted, paid and shown under way.
 */
@Tag("slow")
class GroundWorksFlowTest extends SaveScreenHarness {

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    @Test
    void inSeasonTheWorksAreOffAndSayWhy() {
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_works_heading")), "the ground works section");
        assertTrue(shown.contains(t("motion_kind_ground_stand")), "a work by name");
        assertEquals(GroundWorks.KINDS.size(), buttons(t("ground_work_put")).size(),
                "one proposal button for each work");
        for (var b : buttons(t("ground_work_put"))) {
            assertTrue(b.isDisabled(), "October: off");
        }
        assertTrue(shown.contains(t("motion_ground_season")), "and the reason is given");
    }

    @Test
    void inTheCloseSeasonAProposalIsVotedPaidAndShownUnderWay() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        c.getMotions().clear();
        c.getGroundWorks().clear();
        c.setConfidence(90);
        for (CommitteeMember m : c.getMembers()) {
            m.setGenerosity(1.0);
        }
        mine.setClubBalance(new BigDecimal("5000"));
        game.setGameDate(LocalDateTime.of(1889, 5, 20, 4, 0));
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        var puts = buttons(t("ground_work_put"));
        assertFalse(puts.get(0).isDisabled(), "May: the stand may be proposed");
        pressAndFrame(puts.get(0));
        assertTrue(dialogOpen(), "the committee is asked first");
        answerYes("motion_yes");
        assertNotNull(GroundWorks.underWay(mine), "carried: under way");
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("ground_work_under_way", t("motion_kind_ground_stand"),
                GameFormat.mediumDate(GroundWorks.underWay(mine).getReadyOn().toLocalDate()))),
                "the work and its date");
        for (var b : buttons(t("ground_work_put"))) {
            assertTrue(b.isDisabled(), "one work at a time");
        }
    }

    @Test
    void aShortPurseIsOfferedALoanThatShowsInTheCommitteeAndTheBooks() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        c.getMotions().clear();
        c.getGroundWorks().clear();
        c.getGroundBuilt().clear();
        c.setGroundLoan(null);
        c.setConfidence(90);
        for (CommitteeMember m : c.getMembers()) {
            m.setGenerosity(1.0);
        }
        mine.setClubBalance(new BigDecimal("100"));
        game.setGameDate(LocalDateTime.of(1889, 5, 20, 4, 0));
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String offered = text(stage().getRoot());
        assertTrue(offered.contains("The purse falls short") || offered.contains("La caja se queda corta"),
                "the proposal says the committee would lend");
        var puts = buttons(t("ground_work_put"));
        assertFalse(puts.get(3).isDisabled(), "press seats (80) are within the cap with the loan or without");
        pressAndFrame(puts.get(1)); // banking, 400: short of 100
        assertTrue(dialogOpen());
        answerYes("motion_yes");
        assertNotNull(GroundWorks.loanOf(mine), "the loan is made");
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("ground_loan_owed",
                com.rndmodgames.futtoboru.engine.finances.Money.format(GroundWorks.loanOf(mine).getOwed()),
                t("motion_kind_ground_banking"), "25")), "the committee screen names the debt");
        open(GameScreenId.FINANCES);
        assertTrue(text(stage().getRoot()).contains(t("finances_debt_ground_loan")), "and the books show it");
    }

    @Test
    void theGroundScreenNamesWhatWasBuilt() {
        Club mine = game.getCurrentClub();
        mine.getCommittee().getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(GroundWorks.STAND,
                LocalDateTime.of(1889, 5, 20, 4, 0), LocalDateTime.of(1889, 7, 29, 4, 0), 1, 1500));
        openScreen(SIZES[0][0], SIZES[0][1]);
        screen.menuManager.setSelectedClubForDetail(mine);
        open(GameScreenId.CLUB_DETAIL);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_works_label")), "a ground works line");
        assertTrue(shown.contains(t("motion_kind_ground_stand")), "naming the stand");
    }
}
