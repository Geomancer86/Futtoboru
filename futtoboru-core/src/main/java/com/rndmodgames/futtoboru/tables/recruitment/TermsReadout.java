package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.engine.committee.Committee;

/**
 * REC-READ / TERMS-UI (D57 Q-G5): the read-outs of the terms form. The wage band a man expects (a range in shillings
 * a week: his public ask with the spread of a man's hidden wants), and the committee vote risk of the offer in words
 * and 1-5 stars (D46: the stars are the chance the wage goes through as the members stand today). Reads only: no
 * draw, nothing stored. The bands are placeholders (D30).
 */
public final class TermsReadout {

    /** the seeded wants run from LOW_GREED to HIGH_GREED of his asking wage; the typical man sits at SigningForecast.TYPICAL_GREED */
    static final double LOW_GREED = 0.9;
    static final double HIGH_GREED = 1.3;
    /** a carried vote with at least this share of the members for it is "safe"; under it "close" */
    static final double SAFE_SHARE = 0.75;
    /** a refused vote with at least this share for it is "close"; under it "lost" */
    static final double CLOSE_SHARE = 0.4;

    /** keeps whole shillings whole through the division by the typical greed */
    private static final double ROUNDING = 1e-9;

    private TermsReadout() {
    }

    /** The wage band he expects, in whole shillings a week (lo &lt;= hi; both 0 when nothing is known). */
    public record Band(int lo, int hi) {
    }

    /** The vote risk: a {@code rec_read_vote_*} key and its half stars (2..10, more = likelier to go through). */
    public record VoteRisk(String key, int halves) {
        public PerceptionStars.Rating rating() {
            return new PerceptionStars.Rating(true, halves, halves);
        }
    }

    /**
     * @param typicalAsk what a typical man of his worth asks a week (shillings), as {@link SigningForecast} estimates
     * @return the band: the typical ask scaled to the lowest and highest wants a man may hide
     */
    public static Band band(int typicalAsk) {
        if (typicalAsk <= 0) {
            return new Band(0, 0);
        }
        double base = typicalAsk / SigningForecast.TYPICAL_GREED;
        int lo = Math.max(1, (int) Math.floor(base * LOW_GREED + ROUNDING));
        int hi = Math.max(lo, (int) Math.ceil(base * HIGH_GREED - ROUNDING));
        return new Band(lo, hi);
    }

    /** @return the risk of the committee's vote on a wage, from its preview (no dice) */
    public static VoteRisk risk(Committee.WageDecision vote) {
        if (vote == null || !vote.voted()) {
            return new VoteRisk("rec_read_vote_none", 10);
        }
        int all = vote.yes() + vote.no();
        double share = all > 0 ? vote.yes() / (double) all : vote.approved() ? 1.0 : 0.0;
        if (vote.approved()) {
            return share >= SAFE_SHARE ? new VoteRisk("rec_read_vote_safe", 8)
                    : new VoteRisk("rec_read_vote_close_yes", 6);
        }
        if (vote.shortOfMoney()) {
            return new VoteRisk("rec_read_vote_money", 2);
        }
        return share >= CLOSE_SHARE ? new VoteRisk("rec_read_vote_close_no", 4) : new VoteRisk("rec_read_vote_lost", 2);
    }
}
