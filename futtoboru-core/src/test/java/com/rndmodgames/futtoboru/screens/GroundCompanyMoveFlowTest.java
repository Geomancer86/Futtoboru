package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.data.GroundMove;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.grounds.GroundLeases;
import com.rndmodgames.futtoboru.engine.grounds.GroundMoves;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-03b (D46): the committee screen's limited-company card and the move choices on the lease card, headless at
 * 1280x720: what the members think in words and stars, the proposal and its result, the move's two paths with a why
 * on each when off, the works line and the crowd line after the move.
 */
@Tag("slow")
class GroundCompanyMoveFlowTest extends SaveScreenHarness {

    private static final LocalDateTime JUNE = LocalDateTime.of(1889, 6, 10, 4, 0);

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private GroundLease prepare(int confidence, int mood, boolean found) {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        mine.getStadium().setOwned(false);
        mine.getStadium().setAnnualRent(new BigDecimal("100"));
        mine.getStadium().setCapacity(5000);
        mine.setClubBalance(new BigDecimal("5000"));
        c.setConfidence(confidence);
        c.setStanding("middling");
        Supporters.of(mine).setMood(mood);
        game.setGameDate(JUNE);
        c.setGroundLease(null);
        c.setCompany(null);
        GroundLease lease = GroundLeases.ensure(mine, JUNE);
        lease.setLandlordKind(GroundLease.BREWER);
        lease.setLandlordName("Ashworth");
        if (found) {
            lease.endSearch(JUNE.minusDays(5), true);
        }
        return lease;
    }

    /** the League's season is over: its annual meeting is called for a fortnight on */
    private LocalDateTime callMeeting() {
        LocalDateTime meeting = JUNE.plusDays(14);
        League league = Leagues.of(game, game.getCurrentClub());
        assertNotNull(league, "the player's league");
        CompetitionEdition e = new CompetitionEdition();
        ReElection vote = new ReElection();
        vote.setMeeting(meeting);
        e.setReElection(vote);
        league.getEditions().add(e);
        return meeting;
    }

    @Test
    void theCardShowsWhatTheMembersThinkPutsTheMotionOnTheAgendaAndTheMeetingMakesTheClubACompany() {
        prepare(70, 60, false);
        LocalDateTime meeting = callMeeting();
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("company_heading")));
        assertTrue(shown.contains(t("company_members_club")));
        assertTrue(shown.contains(t("company_support_label")));
        double support = LimitedCompanies.support(game.getCurrentClub(), game.getGameDate());
        assertTrue(shown.contains(t(LimitedCompanies.supportKey(support))), "the members' word");
        var propose = buttons(t("company_propose")).get(0);
        assertFalse(propose.isDisabled());
        pressAndFrame(propose);
        assertFalse(LimitedCompanies.isCompany(game.getCurrentClub()), "only on the agenda until the meeting");
        assertTrue(LimitedCompanies.standing(game.getCurrentClub()));
        shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.format("company_standing_line", GameFormat.mediumDate(meeting.toLocalDate()))),
                "the card says it stands for the meeting, with its date");
        assertTrue(buttons(t("company_propose")).isEmpty());

        pressAndFrame(buttons(t("company_withdraw")).get(0)); // withdrawn before the meeting
        assertFalse(LimitedCompanies.standing(game.getCurrentClub()));
        assertFalse(buttons(t("company_propose")).get(0).isDisabled(), "it may be put again");
        pressAndFrame(buttons(t("company_propose")).get(0));

        assertEquals(AnnualMeetingRecord.MOTION_CARRIED, LimitedCompanies.atMeeting(game.getCurrentClub(), meeting, null));
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        shown = text(stage().getRoot());
        assertTrue(shown.contains(t("company_liability")), "limited liability is explained");
        assertTrue(shown.contains("Ashworth"), "the big shareholder is named");
        assertTrue(buttons(t("company_propose")).isEmpty(), "nothing more to propose");
    }

    @Test
    void aLostVoteAtTheMeetingIsShownWithItsDateAndTheButtonSaysWhy() {
        prepare(10, 10, false);
        LocalDateTime meeting = callMeeting();
        double support = LimitedCompanies.support(game.getCurrentClub(), game.getGameDate());
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        pressAndFrame(buttons(t("company_propose")).get(0));
        assertEquals(AnnualMeetingRecord.MOTION_LOST, LimitedCompanies.atMeeting(game.getCurrentClub(), meeting, null));
        game.setGameDate(meeting);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        assertFalse(LimitedCompanies.isCompany(game.getCurrentClub()));
        assertTrue(buttons(t("company_propose")).get(0).isDisabled());
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("company_recent")) || shown.contains(t("company_nomeeting")), "why it is off");
        assertTrue(shown.contains(t(LimitedCompanies.supportKey(support))));
        assertTrue(shown.contains(t("company_refused").substring(0, 12)), "the refusal is on the card");
    }

    @Test
    void withoutAMeetingCalledTheMotionIsOffWithItsReason() {
        prepare(70, 60, false);
        game.setGameDate(LocalDateTime.of(1888, 11, 10, 4, 0));
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        assertTrue(buttons(t("company_propose")).get(0).isDisabled());
        assertTrue(text(stage().getRoot()).contains(t("company_nomeeting")));
    }

    @Test
    void withoutAGroundFoundTheMoveIsOffAndWithOneTheLeaseStartsTheWorksAndThenTheCrowdLineShows() {
        GroundLease lease = prepare(70, 60, false);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        assertTrue(buttons(t("ground_move_lease")).get(0).isDisabled());
        assertTrue(buttons(t("ground_move_build")).get(0).isDisabled());
        assertTrue(text(stage().getRoot()).contains(t("ground_move_nofound")), "why they are off");

        lease.endSearch(JUNE.minusDays(5), true);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        assertTrue(text(stage().getRoot()).contains(t("ground_move_found")));
        var lend = buttons(t("ground_move_lease")).get(0);
        assertFalse(lend.isDisabled());
        pressAndFrame(lend);
        if (dialogOpen()) {
            answerYes("confirm_spend_yes");
        }
        assertNotNull(lease.getMove());
        assertTrue(GroundMoves.underWay(game.getCurrentClub()));
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_move_path_lease")), "the works line names the path");
        assertTrue(buttons(t("ground_move_build")).get(0).isDisabled());
        assertTrue(shown.contains(t("ground_move_busy")));

        // the move is made: the crowd line and its stars show
        GroundMoves.daily(game, JUNE.plusWeeks(4), null);
        assertEquals(GroundMove.LEASE, lease.getMove().getPath());
        game.setGameDate(JUNE.plusWeeks(4));
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.COMMITTEE);
        shown = text(stage().getRoot());
        assertTrue(shown.contains(t("ground_move_welcome")), "how the crowd takes it, in words and stars");
        assertTrue(shown.contains(GroundMoves.crowdLine(game.getCurrentClub(), game.getGameDate())));
    }
}
