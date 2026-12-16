package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;

/** GRD-03c: the limited-company proposal is a motion on the annual meeting's agenda, voted with its other business. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CompanyMotionTests extends BaseTest {

    private static final LocalDateTime NOW = AnnualMeetingTests.NOW;

    /** the player's club (0) with members who would carry it (0.4*90 + 0.3*50 + 5 = 56) */
    private static EngineTestWorld world(int confidence) {
        EngineTestWorld world = AnnualMeetingTests.meetingWorld(0);
        for (int i = 0; i < 12; i++) {
            world.club(i).getCommittee().setConfidence(confidence);
            world.club(i).getCommittee().setStanding("middling");
        }
        return world;
    }

    private static CompetitionEdition season(EngineTestWorld world) {
        return world.league.getEditions().get(0);
    }

    @Test
    void theMotionStandsOnTheAgendaUntilTheMeetingAndNothingHappensBefore() {
        EngineTestWorld world = world(90);
        Club mine = world.club(0);
        assertEquals("company_nomeeting", LimitedCompanies.tableWhyNot(mine, NOW, null));
        assertTrue(LimitedCompanies.table(mine, NOW.minusDays(5), NOW));
        assertTrue(LimitedCompanies.standing(mine));
        assertEquals(NOW, LimitedCompanies.motionMeeting(mine));
        assertFalse(LimitedCompanies.isCompany(mine), "not a company until the meeting votes");
        assertEquals("company_standing", LimitedCompanies.tableWhyNot(mine, NOW, NOW));
        assertFalse(LimitedCompanies.table(mine, NOW, NOW), "one motion at a time");
    }

    @Test
    void theMeetingDateIsTheLeaguesPendingMeeting() {
        EngineTestWorld world = world(90);
        Club mine = world.club(0);
        assertNull(LimitedCompanies.meetingDate(world.game, mine), "the vote was held: no meeting waits");
        season(world).getReElection().setHeld(false);
        season(world).getReElection().setMeeting(NOW);
        assertEquals(NOW, LimitedCompanies.meetingDate(world.game, mine));
    }

    @Test
    void aMotionIsCarriedAtTheMeetingAndTheMinutesRecordIt() {
        EngineTestWorld world = world(90);
        Club mine = world.club(0);
        mine.setClubBalance(new BigDecimal("100"));
        BigDecimal before = mine.getClubBalance();
        assertTrue(LimitedCompanies.table(mine, NOW.minusDays(5), NOW));
        AnnualMeeting.hold(world.app, world.league, season(world), NOW);
        assertTrue(LimitedCompanies.isCompany(mine), "the shares are sold and the committee are directors");
        assertFalse(LimitedCompanies.standing(mine));
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, mine.getId(), 1888);
        assertEquals(AnnualMeetingRecord.MOTION_CARRIED, r.getCompanyMotion());
        assertEquals(56, r.getCompanySupport().intValue());
        assertTrue(mine.getClubBalance().compareTo(before) > 0, "the money went to the purse");
        assertTrue(AnnualMeetingPage.of(world.game, mine).companyLine().contains("56"));
    }

    @Test
    void aMotionLostBlocksANewOneUntilNextYearsMeeting() {
        EngineTestWorld world = world(10); // 4 + 15 + 5 = 24
        Club mine = world.club(0);
        assertTrue(LimitedCompanies.table(mine, NOW.minusDays(5), NOW));
        AnnualMeeting.hold(world.app, world.league, season(world), NOW);
        assertFalse(LimitedCompanies.isCompany(mine));
        assertFalse(LimitedCompanies.standing(mine), "the motion left the agenda");
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, mine.getId(), 1888);
        assertEquals(AnnualMeetingRecord.MOTION_LOST, r.getCompanyMotion());
        assertEquals("company_recent", LimitedCompanies.tableWhyNot(mine, NOW.plusDays(20), NOW.plusDays(300)));
        assertNull(LimitedCompanies.tableWhyNot(mine, NOW.plusDays(340), NOW.plusDays(365)), "open again for next year's meeting");
    }

    @Test
    void aWithdrawnMotionIsNotVotedAndCostsNothing() {
        EngineTestWorld world = world(10);
        Club mine = world.club(0);
        assertTrue(LimitedCompanies.table(mine, NOW.minusDays(5), NOW));
        assertTrue(LimitedCompanies.withdraw(mine));
        assertFalse(LimitedCompanies.withdraw(mine), "nothing left to withdraw");
        AnnualMeeting.hold(world.app, world.league, season(world), NOW);
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, mine.getId(), 1888);
        assertNotNull(r);
        assertNull(r.getCompanyMotion(), "no motion, no line in the minutes");
        assertNull(LimitedCompanies.tableWhyNot(mine, NOW.plusDays(1), NOW.plusDays(2)), "it may be put again at once");
    }

    @Test
    void anAiClubInNeedPutsTheMotionAtItsMeetingAndTheMembersVoteIt() {
        EngineTestWorld world = world(90);
        Club poor = world.club(5);
        Club rich = world.club(6);
        poor.setClubBalance(new BigDecimal("-900")); // in debt
        rich.setClubBalance(new BigDecimal("900"));
        AnnualMeeting.hold(world.app, world.league, season(world), NOW);
        assertTrue(LimitedCompanies.isCompany(poor), "the AI club in debt became a company");
        assertEquals(AnnualMeetingRecord.MOTION_CARRIED, AnnualMeeting.find(world.game, poor.getId(), 1888).getCompanyMotion());
        assertFalse(LimitedCompanies.isCompany(rich), "a club with money stays a members' club");
        assertNull(AnnualMeeting.find(world.game, rich.getId(), 1888).getCompanyMotion());
    }

    @Test
    void anAiClubWhoseMembersWouldNotCarryItLosesTheVoteAndIsBlocked() {
        EngineTestWorld world = world(10);
        Club poor = world.club(5);
        poor.setClubBalance(new BigDecimal("-900"));
        AnnualMeeting.hold(world.app, world.league, season(world), NOW);
        assertFalse(LimitedCompanies.isCompany(poor));
        assertEquals(AnnualMeetingRecord.MOTION_LOST, AnnualMeeting.find(world.game, poor.getId(), 1888).getCompanyMotion());
        assertEquals("company_recent", LimitedCompanies.tableWhyNot(poor, NOW.plusDays(10), NOW.plusDays(300)));
    }
}
