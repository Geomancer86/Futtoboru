package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.grounds.GroundLeases;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-03a (D46): the committee screen's "who owns the ground" card, headless at 1280x720: the landlord and rent are
 * named, a notice shows what is asked, why and how the landlord leans, the choices answer it, and every disabled choice
 * says why.
 */
@Tag("slow")
class GroundLeaseFlowTest extends SaveScreenHarness {

    private static final LocalDateTime JUNE = LocalDateTime.of(1889, 6, 10, 4, 0);

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private GroundLease prepare(String rent, String balance, boolean notice) {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        mine.getStadium().setOwned(false);
        mine.getStadium().setAnnualRent(new BigDecimal(rent));
        mine.setClubBalance(new BigDecimal(balance));
        game.setGameDate(JUNE);
        c.setGroundLease(null);
        GroundLease lease = GroundLeases.ensure(mine, JUNE);
        lease.setLandlordKind(GroundLease.BREWER);
        lease.setLandlordName("Ashworth");
        if (notice) {
            lease.setPendingRent(new BigDecimal(rent).add(BigDecimal.TEN));
            lease.setPendingWhy("ground_rent_why_gates");
            lease.setAnswerBy(JUNE.plusDays(28));
        }
        return lease;
    }

    @Test
    void theCardNamesTheLandlordTheRentAndWhyNothingCanBeAnsweredWithoutANotice() {
        prepare("100", "5000", false);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_lease_heading")));
        assertTrue(shown.contains("Ashworth"), "the landlord by name");
        assertTrue(shown.contains(Money.format(new BigDecimal("100"))), "the rent");
        assertTrue(buttons(t("ground_rent_pay")).get(0).isDisabled());
        assertTrue(buttons(t("ground_rent_negotiate")).get(0).isDisabled());
        assertTrue(shown.contains(t("ground_rent_no_notice")), "and the reason is given");
        assertFalse(buttons(t("ground_buy")).get(0).isDisabled(), "the freehold may be bought from the purse");
        assertFalse(buttons(t("ground_seek")).get(0).isDisabled());
        assertTrue(shown.contains(t("ground_seek_line").substring(0, 8)), "the search's cost and chance are shown");
    }

    @Test
    void aNoticeShowsWhatIsAskedWhyAndHowTheLandlordLeansThenPayingSettlesIt() {
        GroundLease lease = prepare("100", "5000", true);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_rent_why_gates")), "the landlord's reason");
        assertTrue(shown.contains(t("ground_rent_lean_label")), "how he leans");
        assertTrue(shown.contains(Money.format(new BigDecimal("110"))), "what he asks");
        var pay = buttons(t("ground_rent_pay")).get(0);
        assertFalse(pay.isDisabled());
        pressAndFrame(pay);
        assertNull(lease.getPendingRent());
        assertEquals(0, game.getCurrentClub().getStadium().getAnnualRent().compareTo(new BigDecimal("110")));
        shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_rent_out_paid")), "what became of it, in words");
        assertTrue(buttons(t("ground_rent_pay")).get(0).isDisabled(), "nothing more to answer");
    }

    @Test
    void negotiatingAnswersTheNoticeByTheCommitteesStanding() {
        GroundLease lease = prepare("100", "5000", true);
        ClubCommittee c = game.getCurrentClub().getCommittee();
        c.setConfidence(95);
        c.setStanding("leading");
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        pressAndFrame(buttons(t("ground_rent_negotiate")).get(0));
        assertNull(lease.getPendingRent());
        assertEquals(0, game.getCurrentClub().getStadium().getAnnualRent().compareTo(new BigDecimal("100")));
        assertTrue(text(stage().getRoot()).contains(t("ground_rent_out_waived")));
    }

    @Test
    void buyingTheFreeholdAsksFirstThenTheCardSaysTheClubOwnsIt() {
        prepare("100", "5000", true);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        pressAndFrame(buttons(t("ground_buy")).get(0));
        assertTrue(dialogOpen(), "so much money is confirmed first");
        answerYes("confirm_spend_yes");
        assertTrue(game.getCurrentClub().getStadium().isOwned());
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_lease_owned")));
        assertTrue(buttons(t("ground_rent_pay")).isEmpty(), "no landlord, no choices");
    }

    @Test
    void aShortPurseIsOfferedAPatronWithHisStringsAndTheDebtIsShown() {
        prepare("100", "1500", false);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        assertTrue(buttons(t("ground_buy")).get(0).isDisabled());
        assertTrue(text(stage().getRoot()).contains(t("ground_buy_money")), "why the purse button is off");
        var seat = buttons(t("ground_buy_patron_seat")).get(0);
        assertFalse(seat.isDisabled());
        pressAndFrame(seat);
        GroundLease lease = game.getCurrentClub().getCommittee().getGroundLease();
        assertTrue(lease.patronOwing());
        assertTrue(game.getCurrentClub().getStadium().isOwned());
        assertNotNull(lease.getPatronName());
        assertTrue(text(stage().getRoot()).contains(lease.getPatronName()), "the patron is named with his debt");
    }

    @Test
    void aSearchIsOpenedFromTheCardAndShownUntilItsDay() {
        GroundLease lease = prepare("100", "5000", false);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        pressAndFrame(buttons(t("ground_seek")).get(0));
        assertNotNull(lease.getSearchOn());
        assertTrue(buttons(t("ground_seek")).get(0).isDisabled());
        assertTrue(text(stage().getRoot()).contains(t("ground_seek_open")));
    }
}
