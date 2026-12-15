package com.rndmodgames.futtoboru.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * G-12a: how a club of a standing (a Football League club, any other club, a club of amateurs only, the same
 * standings as {@link ContractBand}) earns and spends outside its players' wages, from
 * {@code seasons/<id>/economy.json}: its balance at a new game, the admission it charges, how many come to its
 * friendlies, its members' subscriptions, the share of the base overheads it pays and how often it arranges a
 * friendly on a free Saturday.
 *
 * Static data, never saved: a game reads the economy of the latest data season starting on or before the season it
 * plays ({@code DatabaseLoader.getEconomies}).
 */
public class ClubEconomy {

    private static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    private String standing;
    /** ECO-SCO65: the country (data id) whose clubs alone read this row, null = every club of the standing */
    private String country;
    private BigDecimal startingBalance = BigDecimal.ZERO;
    private double leagueAdmissionPence;
    private double cupAdmissionPence;
    private double friendlyAdmissionPence;
    private double friendlyCrowd;
    private int friendlyCrowdMax;
    private BigDecimal subscriptions = BigDecimal.ZERO;
    private double overheads = 1.0;
    private double friendlyChance;
    /** ARG67R-01: the seeking chance of a club with no match within a week of the day (0 = none; interior leagues, placeholder D30) */
    private double idleFriendlyChance;
    private double friendlyGuarantee;
    /** ECO65-PH3 (placeholder, D30): a domestic visitor's guarantee as a share of what the home club pays a foreign one */
    private double domesticGuaranteeShare = 0.1;
    private double friendlyGateShare;
    private String confidence;
    private List<String> sources = List.of();
    private double[] admissionSteps = { 2, 3, 4, 6 };
    /**
     * CAL-GATE65b (placeholder, D30): the League crowd curve on a club's own members' money: a club with {@code m}
     * pounds a year draws {@code leagueCrowdScale * m ^ leagueCrowdPull} at a League match, times its division's
     * {@code leagueCrowdLevels} factor (level 1 first; 1 past the list). 0 = no curve: the ground's share stands.
     */
    private double leagueCrowdScale;
    private double leagueCrowdPull;
    private double[] leagueCrowdLevels = {};
    /**
     * CAL-GATE88-B: a season without its own crowd curve whose row carries the clubs' own crowds on ({@code economy.json}
     * {@code leagueCrowdCarry}): a club's own League crowd ({@link Club#getLeagueCrowdAverage()}, moved by every season
     * rollover) stands, as under a curve, so the gates do not fall back to the ground's share at a season's turn.
     */
    private boolean leagueCrowdCarry;
    /**
     * ENG65M-03 (placeholder, D30): the share of a season's receipts a committee spends on its professionals' wages
     * ({@code economy.json} {@code wageShare}); 0 = the game's default ({@code StartingTerms.WAGE_SHARE}).
     */
    private double wageShare;

    /**
     * The built-in economy of a game without game data (unit tests that build their own clubs): the figures the game
     * used before G-12a (1d friendlies, 2d League, 2.5d Cup, friendlies 15% of a League sale and no cap, the full overheads, no
     * subscriptions and no friendlies between AI clubs).
     */
    public static ClubEconomy defaults(String standing) {
        ClubEconomy e = new ClubEconomy();
        e.standing = standing;
        e.leagueAdmissionPence = 2;
        e.cupAdmissionPence = 2.5;
        e.friendlyAdmissionPence = 1;
        e.friendlyCrowd = 0.15;
        e.confidence = "placeholder";
        return e;
    }

    /**
     * ECO65-PH2: this economy as {@code club} runs on it: the club's own members' money a year
     * ({@link Club#getSubscriptions()}, a squad's {@code subscriptions} in the start pack) in place of the standing's
     * one figure; this row itself when the club has none. A copy, so the shared row is never changed.
     */
    public ClubEconomy forClub(Club club) {
        if (club == null || club.getSubscriptions() == null) {
            return this;
        }
        ClubEconomy e = new ClubEconomy();
        e.standing = standing;
        e.country = country;
        e.startingBalance = startingBalance;
        e.leagueAdmissionPence = leagueAdmissionPence;
        e.cupAdmissionPence = cupAdmissionPence;
        e.friendlyAdmissionPence = friendlyAdmissionPence;
        e.friendlyCrowd = friendlyCrowd;
        e.friendlyCrowdMax = friendlyCrowdMax;
        e.subscriptions = club.getSubscriptions();
        e.overheads = overheads;
        e.friendlyChance = friendlyChance;
        e.idleFriendlyChance = idleFriendlyChance;
        e.friendlyGuarantee = friendlyGuarantee;
        e.domesticGuaranteeShare = domesticGuaranteeShare;
        e.friendlyGateShare = friendlyGateShare;
        e.confidence = confidence;
        e.sources = sources;
        e.admissionSteps = admissionSteps.clone();
        e.leagueCrowdScale = leagueCrowdScale;
        e.leagueCrowdPull = leagueCrowdPull;
        e.leagueCrowdLevels = leagueCrowdLevels.clone();
        e.leagueCrowdCarry = leagueCrowdCarry;
        e.wageShare = wageShare;
        return e;
    }

    /** The economy of {@code standing} in {@code economies}, else the built-in one */
    public static ClubEconomy forStanding(List<ClubEconomy> economies, String standing) {
        return forStanding(economies, standing, null);
    }

    /**
     * ECO-SCO65: like {@link #forStanding(List, String)}, but a club of {@code country} first reads the row of its
     * standing that carries that country, when the season's data gives one; a row carrying a country is never read by a
     * club of another country (D80: which countries have their own economy is data).
     */
    public static ClubEconomy forStanding(List<ClubEconomy> economies, String standing, String country) {
        if (economies != null) {
            if (country != null) {
                for (ClubEconomy e : economies) {
                    if (e != null && country.equals(e.country) && e.standing != null && e.standing.equals(standing)) {
                        return e;
                    }
                }
            }
            for (ClubEconomy e : economies) {
                if (e != null && e.country == null && e.standing != null && e.standing.equals(standing)) {
                    return e;
                }
            }
        }
        if (ContractBand.ALLIANCE.equals(standing)) {
            // ALL-01e: an Alliance club keeps the economy of a club outside the League (subscriptions, overheads,
            // friendlies) until a data season gives the Alliance its own; its league gate is LeagueGate's share
            return forStanding(economies, ContractBand.OTHER, country);
        }
        return defaults(standing);
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    /** The admission for a match of {@code matchType} ({@link Match#LEAGUE_MATCH}, ...), in pounds */
    public BigDecimal admission(Integer matchType) {
        double pence = friendlyAdmissionPence;
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            pence = leagueAdmissionPence;
        } else if (matchType != null && matchType == Match.CUP_MATCH) {
            pence = cupAdmissionPence;
        }
        return BigDecimal.valueOf(pence).divide(PENCE_PER_POUND, 11, RoundingMode.HALF_UP);
    }

    /** GATE-01: the admissions, in pence, a club may choose (sourced: 2d once fenced, Bolton 3d and 6d, Burnley 4d), ascending */
    public double[] getAdmissionSteps() {
        return admissionSteps.clone();
    }

    public void setAdmissionSteps(double[] steps) {
        if (steps != null && steps.length > 0) {
            double[] sorted = steps.clone();
            java.util.Arrays.sort(sorted);
            this.admissionSteps = sorted;
        }
    }

    /**
     * CAL-GATE65b: the crowd a League match of a club with {@code members} pounds a year of members' money draws in a
     * division of {@code level} (1 = top); 0 when this row has no crowd curve or the club no members' money.
     */
    public double leagueCrowd(BigDecimal members, int level) {
        if (leagueCrowdScale <= 0 || members == null || members.signum() <= 0) {
            return 0;
        }
        double factor = level >= 1 && level <= leagueCrowdLevels.length ? leagueCrowdLevels[level - 1] : 1.0;
        return leagueCrowdScale * Math.pow(members.doubleValue(), leagueCrowdPull) * factor;
    }

    /**
     * ENG65C-04: the League crowd of {@code club}: its own sourced home average when its squad gives one (and the row has a
     * curve at all), else the curve on its members' money.
     */
    public double leagueCrowdOf(Club club, int level) {
        if (carriesCrowd() && club != null && club.getLeagueCrowdAverage() != null && club.getLeagueCrowdAverage() > 0) {
            return carriedAt(club, level);
        }
        return leagueCrowd(club != null ? club.getSubscriptions() : null, level);
    }

    /**
     * CAL-GATE88-B (placeholder, D30): a carried crowd keeps this share for each division a club stands below the one it
     * was carried at (a relegated club's crowd falls by it; a promoted one's rises by its inverse).
     */
    public static final double CARRIED_LEVEL_STEP = 0.75;

    /**
     * CAL-GATE88-B: {@code club}'s own crowd at a division of {@code level}: its carried crowd, moved by {@link
     * #CARRIED_LEVEL_STEP} for each level between the one it was carried at and {@code level}; 0 without one.
     */
    public static double carriedAt(Club club, int level) {
        if (club == null || club.getLeagueCrowdAverage() == null || club.getLeagueCrowdAverage() <= 0) {
            return 0;
        }
        Integer at = club.getLeagueCrowdLevel();
        int below = at == null || level < 1 ? 0 : level - at;
        return club.getLeagueCrowdAverage() * Math.pow(CARRIED_LEVEL_STEP, below);
    }

    /** CAL-GATE88-B: true when a club's own crowd stands in this row (a crowd curve, or {@code leagueCrowdCarry}) */
    public boolean carriesCrowd() {
        return leagueCrowdScale > 0 || leagueCrowdCarry;
    }

    public void setLeagueCrowdCarry(boolean carry) {
        this.leagueCrowdCarry = carry;
    }

    /** ENG65M-03: the row's wage share of receipts, or {@code fallback} when the row gives none */
    public double wageShareOr(double fallback) {
        return wageShare > 0 ? wageShare : fallback;
    }

    public void setWageShare(double wageShare) {
        this.wageShare = wageShare;
    }

    public void setLeagueCrowd(double scale, double pull, double[] levels) {
        this.leagueCrowdScale = scale;
        this.leagueCrowdPull = pull;
        this.leagueCrowdLevels = levels != null ? levels.clone() : new double[0];
    }

    /** The data price for {@code matchType}, in pence */
    public double admissionPence(Integer matchType) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            return leagueAdmissionPence;
        }
        if (matchType != null && matchType == Match.CUP_MATCH) {
            return cupAdmissionPence;
        }
        return friendlyAdmissionPence;
    }

    /** pence as pounds (240 pence to the pound) */
    public static BigDecimal pounds(double pence) {
        return BigDecimal.valueOf(pence).divide(PENCE_PER_POUND, 11, RoundingMode.HALF_UP);
    }

    /** A week's share of the year's subscriptions, in pounds */
    public BigDecimal weeklySubscriptions() {
        return subscriptions.divide(BigDecimal.valueOf(52), 2, RoundingMode.HALF_UP);
    }

    public String getStanding() {
        return standing;
    }

    public void setStanding(String standing) {
        this.standing = standing;
    }

    public BigDecimal getStartingBalance() {
        return startingBalance;
    }

    public void setStartingBalance(BigDecimal startingBalance) {
        this.startingBalance = startingBalance != null ? startingBalance : BigDecimal.ZERO;
    }

    public double getLeagueAdmissionPence() {
        return leagueAdmissionPence;
    }

    public void setLeagueAdmissionPence(double leagueAdmissionPence) {
        this.leagueAdmissionPence = leagueAdmissionPence;
    }

    public double getCupAdmissionPence() {
        return cupAdmissionPence;
    }

    public void setCupAdmissionPence(double cupAdmissionPence) {
        this.cupAdmissionPence = cupAdmissionPence;
    }

    public double getFriendlyAdmissionPence() {
        return friendlyAdmissionPence;
    }

    public void setFriendlyAdmissionPence(double friendlyAdmissionPence) {
        this.friendlyAdmissionPence = friendlyAdmissionPence;
    }

    /** A friendly's daily ticket sale as a share of a League or Cup match's */
    public double getFriendlyCrowd() {
        return friendlyCrowd;
    }

    public void setFriendlyCrowd(double friendlyCrowd) {
        this.friendlyCrowd = friendlyCrowd;
    }

    /** The most a friendly at the club's ground draws (0: only the ground's capacity) */
    public int getFriendlyCrowdMax() {
        return friendlyCrowdMax;
    }

    public void setFriendlyCrowdMax(int friendlyCrowdMax) {
        this.friendlyCrowdMax = friendlyCrowdMax;
    }

    /** Members' subscriptions and donations, pounds a year */
    public BigDecimal getSubscriptions() {
        return subscriptions;
    }

    public void setSubscriptions(BigDecimal subscriptions) {
        this.subscriptions = subscriptions != null ? subscriptions : BigDecimal.ZERO;
    }

    /** The share of the base overheads (staff, ground upkeep, kit, office, sundries) the club pays */
    public double getOverheads() {
        return overheads;
    }

    public void setOverheads(double overheads) {
        this.overheads = overheads;
    }

    /** The chance an AI club with a free Saturday in the playing season seeks a friendly for it */
    public double getIdleFriendlyChance() {
        return idleFriendlyChance;
    }

    public void setIdleFriendlyChance(double idleFriendlyChance) {
        this.idleFriendlyChance = idleFriendlyChance;
    }

    public double getFriendlyChance() {
        return friendlyChance;
    }

    public void setFriendlyChance(double friendlyChance) {
        this.friendlyChance = friendlyChance;
    }

    /** G-13: the guarantee in shillings this club takes when it visits for a friendly (0: none) */
    public double getFriendlyGuarantee() {
        return friendlyGuarantee;
    }

    public void setFriendlyGuarantee(double friendlyGuarantee) {
        this.friendlyGuarantee = friendlyGuarantee;
    }

    /** G-13: the share (0-1) of the gate this club takes as visitors when that is more than its guarantee */
    public double getFriendlyGateShare() {
        return friendlyGateShare;
    }

    public void setFriendlyGateShare(double friendlyGateShare) {
        this.friendlyGateShare = friendlyGateShare;
    }

    public double getDomesticGuaranteeShare() {
        return domesticGuaranteeShare;
    }

    public void setDomesticGuaranteeShare(double domesticGuaranteeShare) {
        this.domesticGuaranteeShare = domesticGuaranteeShare;
    }

    /**
     * A side from a country of the home club's own {@code friendlyReach} group (countries.json: "british-isles" for the
     * home nations) is not a foreign visitor (D80: the group is data; placeholder, D30).
     */
    private static boolean foreign(Club home, Club visitor) {
        String h = home.getCountry() != null ? home.getCountry().getDataId() : null;
        String v = visitor != null && visitor.getCountry() != null ? visitor.getCountry().getDataId() : null;
        return h != null && v != null
                && !com.rndmodgames.futtoboru.engine.temporal.FriendlyReach.countriesWithinReach(h, v);
    }

    /**
     * ECO65-PH3 (D31, the same for AI clubs): the guarantee, in shillings, {@code visitor} takes for a friendly at
     * {@code home}. A home club with its own figure ({@link Club#getForeignGuarantee()}, scaled by its division) pays
     * that to a foreign side and {@code domesticGuaranteeShare} of it to a home-nations side; any other pairing keeps
     * this row's {@code friendlyGuarantee}.
     */
    public double guaranteeAt(Club home, Club visitor) {
        if (home == null || home.getForeignGuarantee() == null) {
            return friendlyGuarantee;
        }
        double foreignShillings = home.getForeignGuarantee().doubleValue();
        return foreign(home, visitor) ? foreignShillings : foreignShillings * domesticGuaranteeShare;
    }

    /** {@link #visitorsTake(BigDecimal)} with the guarantee of this pairing ({@link #guaranteeAt}) */
    public BigDecimal visitorsTake(BigDecimal gate, Club home, Club visitor) {
        BigDecimal guarantee = BigDecimal.valueOf(guaranteeAt(home, visitor)).divide(BigDecimal.valueOf(20), 2,
                RoundingMode.HALF_UP);
        BigDecimal share = (gate != null ? gate : BigDecimal.ZERO).multiply(BigDecimal.valueOf(friendlyGateShare))
                .setScale(2, RoundingMode.HALF_UP);
        return guarantee.max(share);
    }

    /** G-13: what the visitors take from a gate of {@code gate} pounds: the larger of guarantee and share, in pounds */
    public BigDecimal visitorsTake(BigDecimal gate) {
        BigDecimal guarantee = BigDecimal.valueOf(friendlyGuarantee).divide(BigDecimal.valueOf(20), 2,
                RoundingMode.HALF_UP);
        BigDecimal share = (gate != null ? gate : BigDecimal.ZERO).multiply(BigDecimal.valueOf(friendlyGateShare))
                .setScale(2, RoundingMode.HALF_UP);
        return guarantee.max(share);
    }

    /** FILLER-MARK: the record's sources (empty for none) */
    public List<String> getSources() {
        return sources;
    }

    public void setSources(List<String> sources) {
        this.sources = sources == null ? List.of() : List.copyOf(sources);
    }

    public String getConfidence() {
        return confidence;
    }

    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }
}
