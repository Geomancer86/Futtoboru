package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.localization.BundleFragments;

/** REC-READ: the step and why rules of the recruitment flow, the band he expects and the committee vote risk. */
class RecReadRulesTest {

    private static RecruitmentSteps.Next next(boolean listed, boolean watching, boolean watched, boolean trialOpen,
            boolean trialled, String offer) {
        return RecruitmentSteps.next(new RecruitmentSteps.State(listed, watching, watched, trialOpen, trialled, offer));
    }

    @Test
    void theStepsFollowFindWatchTrialOffer() {
        assertEquals(new RecruitmentSteps.Next(1, "rec_read_next_add"), next(false, false, false, false, false, null));
        assertEquals(new RecruitmentSteps.Next(2, "rec_read_next_watch"), next(true, false, false, false, false, null));
        assertEquals(new RecruitmentSteps.Next(2, "rec_read_next_wait_watch"), next(true, true, false, false, false, null));
        assertEquals(new RecruitmentSteps.Next(3, "rec_read_next_trial"), next(true, false, true, false, false, null));
        assertEquals(new RecruitmentSteps.Next(3, "rec_read_next_wait_trial"), next(true, false, true, true, false, null));
        assertEquals(new RecruitmentSteps.Next(4, "rec_read_next_offer"), next(true, false, false, false, true, null));
    }

    @Test
    void anOfferSaysWhatComesAfterIt() {
        assertEquals("rec_read_next_wait_offer", next(true, false, true, false, true, Offer.SENT).key());
        assertEquals("rec_read_next_asked", next(true, false, false, false, false, Offer.ASKED).key());
        assertEquals("rec_read_next_voted_down", next(true, false, false, false, false, Offer.VOTED_DOWN).key());
        assertEquals("rec_read_next_refused", next(true, false, false, false, false, Offer.REFUSED).key());
        assertEquals("rec_read_next_signed", next(true, false, false, false, false, Offer.ACCEPTED).key());
        // a withdrawn offer is as if none was made
        assertEquals("rec_read_next_watch", next(true, false, false, false, false, Offer.WITHDRAWN).key());
        // an offer outranks the trial and the watch
        assertEquals(4, next(true, true, true, true, true, Offer.SENT).step());
    }

    @Test
    void whyHeIsListedFollowsHowHeCame() {
        assertEquals("rec_read_why_letter", RecruitmentSteps.whyListedKey(ShortlistEntry.LETTER));
        assertEquals("rec_read_why_advert", RecruitmentSteps.whyListedKey(ShortlistEntry.ADVERT));
        assertEquals("rec_read_why_tip", RecruitmentSteps.whyListedKey(ShortlistEntry.TIP));
        assertEquals("rec_read_why_agent", RecruitmentSteps.whyListedKey(ShortlistEntry.AGENT));
        assertEquals("rec_read_why_released", RecruitmentSteps.whyListedKey(ShortlistEntry.RELEASED));
        assertEquals("rec_read_why_local", RecruitmentSteps.whyListedKey(ShortlistEntry.LOCAL));
        assertEquals("rec_read_why_own", RecruitmentSteps.whyListedKey(ShortlistEntry.OWN));
        assertEquals("rec_read_why_own", RecruitmentSteps.whyListedKey(null));
        assertEquals("rec_read_why_recommended", RecruitmentSteps.whyCandidateKey(true, true, true));
        assertEquals("rec_read_why_favoured", RecruitmentSteps.whyCandidateKey(false, true, true));
        assertEquals("rec_read_why_tipped", RecruitmentSteps.whyCandidateKey(false, false, true));
        assertEquals("rec_read_why_pool", RecruitmentSteps.whyCandidateKey(false, false, false));
    }

    @Test
    void theBandHeExpectsSpansTheHiddenWants() {
        // a typical ask of 11s = 10s base: 9s to 13s
        assertEquals(new TermsReadout.Band(9, 13), TermsReadout.band(11));
        assertEquals(new TermsReadout.Band(0, 0), TermsReadout.band(0));
        for (int ask = 1; ask < 200; ask++) {
            TermsReadout.Band b = TermsReadout.band(ask);
            assertTrue(b.lo() >= 1 && b.lo() <= ask && b.hi() >= ask, "the typical ask sits inside the band: " + ask);
        }
    }

    private static Committee.WageDecision vote(boolean approved, boolean voted, int yes, int no, boolean money) {
        return new Committee.WageDecision(approved, voted, yes, no, BigDecimal.ONE, money);
    }

    @Test
    void theVoteRiskReadsTheMembersAsTheyStand() {
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_none", 10), TermsReadout.risk(vote(true, false, 0, 0, false)));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_none", 10), TermsReadout.risk(null));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_safe", 8), TermsReadout.risk(vote(true, true, 4, 0, false)));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_close_yes", 6), TermsReadout.risk(vote(true, true, 3, 2, false)));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_close_no", 4), TermsReadout.risk(vote(false, true, 2, 3, false)));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_lost", 2), TermsReadout.risk(vote(false, true, 0, 4, false)));
        assertEquals(new TermsReadout.VoteRisk("rec_read_vote_money", 2), TermsReadout.risk(vote(false, true, 3, 1, true)));
        // more members for it never lowers the stars
        int last = 0;
        for (int yes = 0; yes <= 5; yes++) {
            int halves = TermsReadout.risk(vote(yes >= 3, true, yes, 5 - yes, false)).halves();
            assertTrue(halves >= last);
            last = halves;
        }
    }

    @Test
    void everyRecReadKeyHasEnglishText() {
        Properties en = BundleFragments.builtIn("en_uk");
        String[] keys = { "rec_read_steps_order", "rec_read_step", "rec_read_expects", "rec_read_expects_tip",
                "rec_read_vote", "rec_read_vote_tip", "rec_read_why_no_watcher", "rec_read_help_kind",
                "rec_read_help_wage", "rec_read_help_summer", "rec_read_help_job", "rec_read_help_signing_on",
                "rec_read_help_expenses" };
        for (String k : keys) {
            assertTrue(en.containsKey(k), k);
        }
        for (boolean[] s : new boolean[][] { { false }, { true } }) {
            assertFalse(en.getProperty(RecruitmentSteps.next(new RecruitmentSteps.State(s[0], false, false, false,
                    false, null)).key(), "").isEmpty());
        }
        for (String source : new String[] { ShortlistEntry.LETTER, ShortlistEntry.ADVERT, ShortlistEntry.TIP,
                ShortlistEntry.AGENT, ShortlistEntry.RELEASED, ShortlistEntry.LOCAL, ShortlistEntry.OWN }) {
            assertTrue(en.containsKey(RecruitmentSteps.whyListedKey(source)), source);
        }
        for (String status : new String[] { Offer.SENT, Offer.ASKED, Offer.VOTED_DOWN, Offer.REFUSED, Offer.ACCEPTED }) {
            assertTrue(en.containsKey(next(true, false, false, false, false, status).key()), status);
        }
        for (String k : new String[] { "rec_read_vote_none", "rec_read_vote_safe", "rec_read_vote_close_yes",
                "rec_read_vote_close_no", "rec_read_vote_lost", "rec_read_vote_money" }) {
            assertTrue(en.containsKey(k), k);
        }
    }
}
