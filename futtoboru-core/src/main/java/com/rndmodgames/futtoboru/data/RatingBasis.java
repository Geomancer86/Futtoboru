package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * RAT-E8 (D46/D62): where a man's rating came from, kept on the man for the detail page's "why" line: a hand tier from
 * the sources, an evidence score (R, confidence and the counted facts), or the c = 0 prior of a man with no record.
 * Optional on a {@link Player}: a man without one (a generated man, an old save) shows no line.
 */
public class RatingBasis implements Serializable {

    private static final long serialVersionUID = 4821190339002618571L;

    /** how the rating was made */
    public enum Kind {
        HAND, EVIDENCE, PRIOR, BAND
    }

    private Kind kind;
    /** R (0-1) behind an evidence or prior rating; null for a hand tier */
    private Double r;
    /** 0-1; null when nothing says how sure the source is; 0 for the prior */
    private Double confidence;
    /** the counted facts (null = not recorded; zero is omitted in the line) */
    private Integer leagueApps;
    private Integer leagueGoals;
    private Integer cupApps;
    private Integer caps;
    private boolean captain;

    /** the save codec (libGDX Json) builds it empty, then sets the fields */
    public RatingBasis() {
    }

    public RatingBasis(Kind kind, Double r, Double confidence, Integer leagueApps, Integer leagueGoals, Integer cupApps,
            Integer caps, boolean captain) {
        this.kind = kind;
        this.r = r;
        this.confidence = confidence;
        this.leagueApps = leagueApps;
        this.leagueGoals = leagueGoals;
        this.cupApps = cupApps;
        this.caps = caps;
        this.captain = captain;
    }

    public static RatingBasis hand() {
        return new RatingBasis(Kind.HAND, null, null, null, null, null, null, false);
    }

    /** SEEN-M1: a man whose R comes from his club's band, not from evidence (a generated man): an estimate */
    public static RatingBasis band(double r) {
        return new RatingBasis(Kind.BAND, r, 0.0, null, null, null, null, false);
    }

    /** SEEN-M1: @return true when the rating is an estimate (his club's band, or the c = 0 prior), not evidence */
    public boolean estimated() {
        return kind == Kind.BAND || kind == Kind.PRIOR;
    }

    public static RatingBasis prior(double r) {
        return new RatingBasis(Kind.PRIOR, r, 0.0, null, null, null, null, false);
    }

    public Kind kind() {
        return kind;
    }

    public Double r() {
        return r;
    }

    public Double confidence() {
        return confidence;
    }

    public int leagueApps() {
        return leagueApps == null ? 0 : leagueApps;
    }

    public int leagueGoals() {
        return leagueGoals == null ? 0 : leagueGoals;
    }

    public int cupApps() {
        return cupApps == null ? 0 : cupApps;
    }

    public int caps() {
        return caps == null ? 0 : caps;
    }

    public boolean captain() {
        return captain;
    }

    /** @return true when any counted fact is above zero (or he captained) */
    public boolean hasFacts() {
        return leagueApps() > 0 || leagueGoals() > 0 || cupApps() > 0 || caps() > 0 || captain;
    }
}
