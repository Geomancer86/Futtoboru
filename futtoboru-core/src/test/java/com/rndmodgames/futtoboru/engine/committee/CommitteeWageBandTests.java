package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;

/**
 * FIX-07: a League club in the bottom third ("small") got the non-League R-02 band (25s), below the middle of the
 * League contract band (35s) the SigningForm starts at, so its committee voted down every ordinary signing.
 */
class CommitteeWageBandTests {

    private static WageRecord r02(String standing, int min, int max) {
        return new WageRecord("band-" + standing, 1L, true, LocalDate.of(1885, 1, 1), LocalDate.of(1893, 1, 1), standing,
                null, null, null, null, min, max, "estimate", List.of());
    }

    private static ContractBand band(String standing) {
        return ContractBand.forClub(ContractBand.defaults(), null, ContractBand.LEAGUE.equals(standing));
    }

    @Test
    void aSmallLeagueClubMayAgreeTheMiddleOfTheLeagueBand() {
        assertEquals(35 * 12, CommitteeManager.wageBandPence(r02("small", 60, 300), band(ContractBand.LEAGUE)));
        // the higher R-02 bands stay as they are
        assertEquals(480, CommitteeManager.wageBandPence(r02("middling", 240, 480), band(ContractBand.LEAGUE)));
        assertEquals(600, CommitteeManager.wageBandPence(r02("leading", 360, 600), band(ContractBand.LEAGUE)));
        // a club outside the League: its contract middle (15s) is below band-small, which stays
        assertEquals(300, CommitteeManager.wageBandPence(r02("small", 60, 300), band(ContractBand.OTHER)));
        // no data: the default band; an amateur club pays no wage, no floor
        assertEquals(Committee.DEFAULT_BAND_PENCE, CommitteeManager.wageBandPence(null, null));
        assertEquals(300, CommitteeManager.wageBandPence(r02("small", 60, 300),
                ContractBand.defaults().get(2)));
    }

    @Test
    void theSigningFormsDefaultWageNeedsNoVote() {
        Club club = new Club();
        ClubCommittee c = new ClubCommittee();
        c.setWageBandPence(CommitteeManager.wageBandPence(r02("small", 60, 300), band(ContractBand.LEAGUE)));
        club.setCommittee(c);
        club.setClubBalance(BigDecimal.valueOf(-25));
        Committee.WageDecision draft = Committee.approveWage(club, new BigDecimal("1.75")); // 35s, Signings.draft
        assertTrue(draft.approved(), "the form's default wage");
        assertFalse(draft.voted(), "within the band: the secretary agrees alone");
    }
}
