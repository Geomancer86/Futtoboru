package com.rndmodgames.futtoboru.tables.recruitment;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NEG-UX: what the secretary reads on the terms form besides the buttons: his offer against what the man asks (a word
 * and 1-5 stars, D46), the club's means against the wage bill with this wage, a suggested wage (his ask held to the
 * committee's band) and the reason a wage goes (or went) to a vote. Reads only: no draw, nothing stored. The share
 * bands are placeholders (D30).
 */
public final class NegotiationView {

    /** offer as a share of his ask: under FAR "far short" (1 star), SHORT "short" (2), CLOSE "close" (3), FAIR "fair"
     * (4), else "generous" (5) */
    static final double FAR = 0.7;
    static final double SHORT = 0.9;
    static final double CLOSE = 1.0;
    static final double FAIR = 1.15;
    /** the means are "tight" with less than this share of them left */
    static final double TIGHT_SHARE = 0.1;

    private static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    private NegotiationView() {
    }

    /** The offer against his ask: a {@code negotiation_word_*} key and its half stars (2, 4, 6, 8, 10). */
    public record Standing(String wordKey, int halves) {
        public PerceptionStars.Rating rating() {
            return new PerceptionStars.Rating(true, halves, halves);
        }
    }

    /** @return how a weekly wage (pence) stands against his ask (shillings); null when no ask is known */
    public static Standing standing(int weeklyPence, int askShillings) {
        if (askShillings <= 0) {
            return null;
        }
        double r = weeklyPence / 12.0 / askShillings;
        if (r < FAR) {
            return new Standing("negotiation_word_far", 2);
        }
        if (r < SHORT) {
            return new Standing("negotiation_word_short", 4);
        }
        if (r < CLOSE) {
            return new Standing("negotiation_word_close", 6);
        }
        return r < FAIR ? new Standing("negotiation_word_fair", 8) : new Standing("negotiation_word_generous", 10);
    }

    /** @return his ask (shillings, about) held to the committee's band, in pence a week, never under a shilling */
    public static int suggestedPence(int askShillings, Club club) {
        int band = Committee.bandWeekly(club).multiply(PENCE_PER_POUND).intValue();
        int ask = Math.max(1, askShillings) * 12;
        return Math.max(12, band > 0 ? Math.min(ask, band) : ask);
    }

    /** @return the suggested wage for this man: his estimated ask held to the band (pence a week) */
    public static int suggestedFor(SaveGame game, Club club, Player man, LocalDate day) {
        return suggestedPence(SigningForecast.about(SigningForecast.estimatedAsk(game, club, man, day)), club);
    }

    /**
     * The form opens at his ask held to the band (a professional offer, when he has not just asked for a figure of
     * his own: that one stands). The summer pay follows the wage if it was on.
     */
    public static void applyDefault(SaveGame game, Club club, Player man, Offer draft,
            Offer last, java.time.LocalDateTime now) {
        if (draft == null || !draft.isProfessional()
                || (last != null && Offer.ASKED.equals(last.getStatus()) && last.getAskedPence() != null)) {
            return;
        }
        int target = suggestedFor(game, club, man, now.toLocalDate());
        Signings.stepWage(draft, target / 12 - draft.getWeeklyPence() / 12);
    }

    /** How the club's means stand with a wage: key, the means and the weekly room left (negative = beyond). */
    public record Means(String key, BigDecimal means, BigDecimal room) {
    }

    /** @return the club's means against its professional wage bill plus this wage; null for a club without means */
    public static Means means(SaveGame game, Club club, int weeklyPence) {
        if (game == null || game.getGameDate() == null || club == null) {
            return null;
        }
        // FIX-AIMONEY: the means the committee's vote reads, the ground's and last year's books
        java.time.LocalDate day = game.getGameDate().toLocalDate();
        BigDecimal means = StartingTerms.engagingMeans(game, club, ContractCalendar.seasonOf(day), day);
        if (means == null || means.signum() < 0) {
            return null;
        }
        BigDecimal room = means.subtract(ContractTerms.wageBill(club, false)).subtract(Shortlists.pounds(weeklyPence));
        String key = room.signum() < 0 ? "negotiation_means_beyond"
                : room.compareTo(means.multiply(BigDecimal.valueOf(TIGHT_SHARE))) < 0 ? "negotiation_means_tight"
                        : "negotiation_means_ample";
        return new Means(key, means, room);
    }

    /** @return why this wage goes to a vote: a {@code negotiation_why_*} key; null when it needs none */
    public static String voteReasonKey(SaveGame game, Club club, int weeklyPence) {
        boolean overBand = Shortlists.pounds(weeklyPence).compareTo(Committee.bandWeekly(club)) > 0;
        Means m = means(game, club, weeklyPence);
        boolean overMeans = m != null && m.room().signum() < 0;
        return overBand && overMeans ? "negotiation_why_both" : overBand ? "negotiation_why_band"
                : overMeans ? "negotiation_why_means" : null;
    }

    /** @return the "why" key of a send result: the vote's reason when it was voted down; null otherwise */
    public static String resultWhyKey(String result, SaveGame game, Club club, int weeklyPence) {
        return Signings.VOTED_DOWN.equals(result) ? voteReasonKey(game, club, weeklyPence) : null;
    }
}
