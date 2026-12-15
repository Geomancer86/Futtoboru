package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * WK-04: the board's verdict on a season, kept on the club's {@link ClubCommittee} when its review runs (every club,
 * the man's and the AI's alike, D31): the aims against the outcome, the money of the year, three men of the year
 * and the board's word on the man in the post. Plain data: bundle keys and their arguments, no widgets; the words
 * are made when it is shown ({@code engine.season.SeasonVerdicts}). Optional in saves.
 */
public class SeasonVerdict implements Serializable {

    private static final long serialVersionUID = 1L;

    private int seasonYear;
    private List<Aim> aims = new ArrayList<>();
    private BigDecimal balanceStart;
    private BigDecimal balanceEnd;
    private BigDecimal gates;
    private BigDecimal wages;
    private BigDecimal transfersNet;
    private List<Man> men = new ArrayList<>();
    private int confidenceBefore;
    private int confidenceAfter;
    /** the bundle key of the board's verdict and why, with the aim label it names (or null) */
    private String whyKey;
    private String whyAim;
    private boolean termsLikely;
    private boolean notJudged;

    public SeasonVerdict() {
    }

    /** One aim the board set, against what happened: its kind, 1-5 stars and the move it made in the confidence. */
    public static class Aim implements Serializable {
        private static final long serialVersionUID = 1L;
        private String kind;
        private int stars;
        private int delta;
        /** the existing review line of this aim (met or missed, in the game language when it was made) */
        private String line;

        public Aim() {
        }

        public Aim(String kind, int stars, int delta, String line) {
            this.kind = kind;
            this.stars = stars;
            this.delta = delta;
            this.line = line;
        }

        public String getKind() {
            return kind;
        }

        public int getStars() {
            return stars;
        }

        public int getDelta() {
            return delta;
        }

        public String getLine() {
            return line;
        }
    }

    /** A man of the year: the award, his name and the bundle key of his why with its arguments. */
    public static class Man implements Serializable {
        private static final long serialVersionUID = 1L;
        private String award;
        private String name;
        private String whyKey;
        private List<String> args = new ArrayList<>();

        public Man() {
        }

        public Man(String award, String name, String whyKey, List<String> args) {
            this.award = award;
            this.name = name;
            this.whyKey = whyKey;
            this.args = new ArrayList<>(args);
        }

        public String getAward() {
            return award;
        }

        public String getName() {
            return name;
        }

        public String getWhyKey() {
            return whyKey;
        }

        public List<String> getArgs() {
            return args;
        }
    }

    public int getSeasonYear() {
        return seasonYear;
    }

    public void setSeasonYear(int seasonYear) {
        this.seasonYear = seasonYear;
    }

    public List<Aim> getAims() {
        return aims;
    }

    public BigDecimal getBalanceStart() {
        return balanceStart;
    }

    public BigDecimal getBalanceEnd() {
        return balanceEnd;
    }

    public BigDecimal getGates() {
        return gates;
    }

    public BigDecimal getWages() {
        return wages;
    }

    public BigDecimal getTransfersNet() {
        return transfersNet;
    }

    public void setMoney(BigDecimal start, BigDecimal end, BigDecimal gates, BigDecimal wages, BigDecimal transfersNet) {
        this.balanceStart = start;
        this.balanceEnd = end;
        this.gates = gates;
        this.wages = wages;
        this.transfersNet = transfersNet;
    }

    public List<Man> getMen() {
        return men;
    }

    public int getConfidenceBefore() {
        return confidenceBefore;
    }

    public int getConfidenceAfter() {
        return confidenceAfter;
    }

    public void setConfidence(int before, int after) {
        this.confidenceBefore = before;
        this.confidenceAfter = after;
    }

    public String getWhyKey() {
        return whyKey;
    }

    public String getWhyAim() {
        return whyAim;
    }

    public void setWhy(String whyKey, String whyAim) {
        this.whyKey = whyKey;
        this.whyAim = whyAim;
    }

    public boolean isTermsLikely() {
        return termsLikely;
    }

    public void setTermsLikely(boolean termsLikely) {
        this.termsLikely = termsLikely;
    }

    public boolean isNotJudged() {
        return notJudged;
    }

    public void setNotJudged(boolean notJudged) {
        this.notJudged = notJudged;
    }
}
