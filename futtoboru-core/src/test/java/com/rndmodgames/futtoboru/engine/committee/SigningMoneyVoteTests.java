package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;

/**
 * FIX-DISMISS: the ALL-01b bot at Nottingham Forest (outside the League, a 25s band) engaged a professional a month
 * within the band, never voted on: 11 men to 22, a £13 a week bill (its neighbours £5), £95 in credit to £309 in debt,
 * and the committee did not re-engage its secretary in April. AI clubs keep the S-02 rule (a new man's season's wage
 * in hand, {@link Signings#affords}); the player's committee now keeps it too, by its vote.
 */
class SigningMoneyVoteTests {

    private static final BigDecimal FIFTEEN_SHILLINGS = new BigDecimal("0.75");

    /** A club outside the League: a 25s band, four members, twelve men at 15s (a £9 bill). */
    private static Club club(BigDecimal balance, double... generosity) {
        Club club = new Club();
        ClubCommittee c = new ClubCommittee();
        c.setWageBandPence(300);
        c.setConfidence(50);
        for (double g : generosity) {
            CommitteeMember m = new CommitteeMember();
            m.setGenerosity(g);
            c.getMembers().add(m);
        }
        club.setCommittee(c);
        for (long i = 0; i < 12; i++) {
            PlayerContract pc = new PlayerContract(i, 1L, 2);
            pc.setWeeklyWage(FIFTEEN_SHILLINGS);
            pc.setWeeklyExpenses(BigDecimal.ZERO);
            pc.setIsActive(true);
            club.addPlayerContract(pc);
        }
        club.setClubBalance(balance);
        return club;
    }

    @Test
    void aClubWithTheMoneyInHandEngagesWithinTheBandAlone() {
        Club club = club(new BigDecimal("100"), 0.3, 0.5, 0.6, 0.8);
        // his season (35 weeks at 15s, £26 5s) and a month of the bill (£36): £62 5s, all in hand
        assertEquals(0.0, Signings.shortfall(club, FIFTEEN_SHILLINGS));
        Committee.WageDecision d = Committee.approveSigning(null, club, FIFTEEN_SHILLINGS);
        assertTrue(d.approved());
        assertFalse(d.voted(), "within the band and in hand: the secretary agrees alone");
        assertFalse(d.shortOfMoney());
    }

    @Test
    void aClubInDebtVotesDownANewManWithinTheBand() {
        Club club = club(new BigDecimal("-100"), 0.3, 0.5, 0.6, 0.8);
        assertTrue(Signings.shortfall(club, FIFTEEN_SHILLINGS) > 1, "in debt: more than all of it short");
        Committee.WageDecision d = Committee.approveSigning(null, club, FIFTEEN_SHILLINGS);
        assertTrue(d.voted(), "short of money: the committee votes even within the band");
        assertTrue(d.shortOfMoney());
        assertFalse(d.approved(), "no new man on a club £100 in debt");
        assertEquals(0, d.yes());
        // a raise or a counter-offer (approveWage) is not a new man: within the band it needs no vote, as before
        assertFalse(Committee.approveWage(null, club, FIFTEEN_SHILLINGS).voted());
    }

    @Test
    void aSmallShortfallIsWeighedNotFatal() {
        Club club = club(new BigDecimal("55"), 0.3, 0.55, 0.6, 0.8);
        double share = Signings.shortfall(club, FIFTEEN_SHILLINGS);
        assertTrue(share > 0.1 && share < 0.13, "£55 of £62 5s: " + share);
        Committee.WageDecision d = Committee.approveSigning(null, club, FIFTEEN_SHILLINGS);
        assertTrue(d.voted());
        assertTrue(d.approved(), "the generous members carry it: " + d);
    }

    @Test
    void theAiRuleAndTheCommitteesAreTheSame() {
        for (String balance : new String[] { "-100", "0", "55", "62.24", "62.25", "100" }) {
            Club club = club(new BigDecimal(balance), 0.5);
            assertEquals(Signings.affords(club, 15 * 12), Signings.shortfall(club, FIFTEEN_SHILLINGS) == 0, balance);
            assertEquals(Signings.affords(club, 15 * 12), !Committee.approveSigning(null, club, FIFTEEN_SHILLINGS).voted(),
                    balance);
        }
    }
}
