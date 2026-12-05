package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * R-07f: what the Signing form foresees before the terms go: the committee's band and whether the wage needs its vote
 * (and how the vote would go today: {@link Committee#approveWage} has no dice), what the man asks about, and his
 * likely answer in words.
 *
 * <p>His ask is the public part of it: his {@link ContractTerms#askingWage} for this club's band, times what the
 * club's standing adds and a typical man's greed. His own wants (greed, a move, a job) stay hidden, so the answer is
 * "likely", never certain. Word bands and the typical greed are placeholders (D30).
 */
public final class SigningForecast {

    /** a typical man's greed on his asking wage (the seeded wants run 0.9 to 1.3) */
    static final double TYPICAL_GREED = 1.1;
    /** what the club's standing adds to what he asks (as {@code Signings}): another club, an amateur club */
    static final double STANDING_OTHER = 1.1;
    static final double STANDING_AMATEUR = 1.25;
    /** an offer at least this share of his ask is likely taken; at least {@link #ASKS_MORE} he asks for more */
    static final double ACCEPTS = 1.0;
    static final double ASKS_MORE = 0.8;
    /** the least a professional asks a week in shillings (as {@code Signings.MIN_ASK_SHILLINGS}) */
    static final int MIN_ASK_SHILLINGS = 10;
    /** "about": his ask to the nearest this many shillings */
    static final int ABOUT_STEP = 5;

    /** What the form says: the vote ({@code signing_band_*} key and the counts) and his likely answer. */
    public record Forecast(String voteKey, int yes, int no, int aboutShillings, String likelyKey, String shortOfMenLine) {
    }

    private SigningForecast() {
    }

    /** @return the forecast for a professional wage of {@code weeklyPence} offered to the man */
    public static Forecast of(SaveGame game, Club club, Player man, int weeklyPence, LocalDate day) {
        return of(game, club, man, weeklyPence, day, false);
    }

    /** AMATEUR-PRO: as above; a semi-professional asks {@code TurnProfessional.SEMI_SHARE} of a professional's wage */
    public static Forecast of(SaveGame game, Club club, Player man, int weeklyPence, LocalDate day, boolean semi) {
        // FIX-RED6: a preview of the vote Signings.send holds (the means and money in hand count too): nothing made or stored
        Committee.WageDecision vote = Committee.previewSigning(game, club, Shortlists.pounds(weeklyPence)); // FIX-DISMISS
        int ask = estimatedAsk(game, club, man, day);
        int about = about(semi ? (int) Math.ceil(ask * com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.SEMI_SHARE)
                : ask);
        // MEANS-01: a club short of men may sign up to its band's minimum whatever its means: the form says so
        String shortLine = vote.letShort()
                ? ContractManager.shortOfMenLine(game, club, CandidatePools.poolSeason(game, day)) : null;
        return new Forecast(voteKey(vote), vote.yes(), vote.no(), about, likelyKey(weeklyPence, about), shortLine);
    }

    /** @return the bundle key of the vote: none inside the band, else carried or refused as the members stand today */
    public static String voteKey(Committee.WageDecision vote) {
        return !vote.voted() ? "signing_band_no_vote" : vote.approved() ? "signing_band_vote_carried"
                : "signing_band_vote_refused";
    }

    /** @return his likely answer to a weekly wage against what he asks about ({@code signing_likely_*}) */
    public static String likelyKey(int weeklyPence, int askShillings) {
        if (askShillings <= 0) {
            return "signing_likely_accept";
        }
        double r = weeklyPence / 12.0 / askShillings;
        return r >= ACCEPTS ? "signing_likely_accept" : r >= ASKS_MORE ? "signing_likely_more"
                : "signing_likely_refuse";
    }

    /** @return his ask to the nearest {@link #ABOUT_STEP} shillings (at least one step; 0 stays 0) */
    public static int about(int shillings) {
        if (shillings <= 0) {
            return 0;
        }
        return Math.max(ABOUT_STEP, (int) Math.round(shillings / (double) ABOUT_STEP) * ABOUT_STEP);
    }

    /** @return the weekly wage (shillings) a typical man of his worth asks of this club */
    static int estimatedAsk(SaveGame game, Club club, Player man, LocalDate day) {
        int season = CandidatePools.poolSeason(game, day);
        ContractBand band = ContractManager.bandOf(game, club, season);
        int asking = Math.max(MIN_ASK_SHILLINGS, ContractBand.shillings(ContractTerms.askingWage(man, band, day)));
        String standing = ContractManager.standingOf(game, club, season);
        double stand = ContractBand.AMATEUR.equals(standing) ? STANDING_AMATEUR
                : ContractBand.OTHER.equals(standing) ? STANDING_OTHER : 1.0;
        return (int) Math.round(asking * stand * TYPICAL_GREED);
    }
}
