package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;

/** R-07f: the Signing form's vote risk and his likely answer. */
class SigningForecastTests {

    private static Club club(double generosity, int bandPence) {
        Club club = new Club();
        club.setClubBalance(BigDecimal.valueOf(10));
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(50);
        c.setWageBandPence(bandPence);
        for (int i = 0; i < 4; i++) {
            CommitteeMember m = new CommitteeMember();
            m.setGenerosity(generosity);
            m.setPatience(0.5);
            c.getMembers().add(m);
        }
        club.setCommittee(c);
        return club;
    }

    private static String vote(Club club, int weeklyPence) {
        return SigningForecast.voteKey(Committee.approveWage(club, Shortlists.pounds(weeklyPence)));
    }

    @Test
    void insideTheBandNoVoteAboveItTheCommitteeMustVote() {
        Club mean = club(0.1, 30 * 12);
        assertEquals("signing_band_no_vote", vote(mean, 30 * 12));
        assertEquals("signing_band_no_vote", vote(mean, 25 * 12));
        assertEquals("signing_band_vote_refused", vote(mean, 35 * 12));
        Club generous = club(0.95, 30 * 12);
        assertEquals("signing_band_vote_carried", vote(generous, 32 * 12));
    }

    @Test
    void hisLikelyAnswerAgainstWhatHeAsks() {
        assertEquals("signing_likely_accept", SigningForecast.likelyKey(35 * 12, 35));
        assertEquals("signing_likely_more", SigningForecast.likelyKey(30 * 12, 35));
        assertEquals("signing_likely_refuse", SigningForecast.likelyKey(20 * 12, 35));
    }

    @Test
    void aboutRoundsToFiveShillings() {
        assertEquals(35, SigningForecast.about(34));
        assertEquals(30, SigningForecast.about(32));
        assertEquals(5, SigningForecast.about(2));
        assertEquals(0, SigningForecast.about(0));
    }
}
