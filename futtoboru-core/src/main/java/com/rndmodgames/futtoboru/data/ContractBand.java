package com.rndmodgames.futtoboru.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * G-04: the terms a club's men are engaged on for one season, by the club's standing (a Football League club, any
 * other club, a club of amateurs only), from {@code seasons/<id>/contracts.json}. Money is read in shillings a week
 * (as the sources give it) and kept here in pounds, the game's money unit (20s = £1).
 *
 * Static data, never saved: a game reads the bands of the latest data season starting on or before the season it
 * plays ({@code DatabaseLoader.getContractBands}).
 */
public class ContractBand {

    public static final String LEAGUE = "league";
    public static final String OTHER = "other";
    public static final String AMATEUR = "amateur";
    /** ALL-01e: a club of the league below the Football League (the Football Alliance, from 1889) */
    public static final String ALLIANCE = "alliance";

    private static final BigDecimal SHILLINGS_PER_POUND = BigDecimal.valueOf(20);

    private String standing;
    /** WAGE-NOCAP-SCO: set on a band that only the clubs of that country's league read ("scotland"); null = every club */
    private String country;
    private List<String> clubs = new ArrayList<>();
    private double professionalShare;
    private BigDecimal seasonWageMin = BigDecimal.ZERO;
    private BigDecimal seasonWageMax = BigDecimal.ZERO;
    private BigDecimal summerWageMin = BigDecimal.ZERO;
    private BigDecimal summerWageMax = BigDecimal.ZERO;
    /** WAGE-NOCAP: the data says "none" (no maximum at all): the max is the club's own band, not a number of the data */
    private boolean seasonWageUncapped;
    private boolean summerWageUncapped;
    private double summerPayShare;
    private BigDecimal amateurExpenses = BigDecimal.ZERO;
    private int minimumSquad = 11;
    private int squadSize = 16;
    private String confidence;
    private List<String> sources = List.of();

    /** Shillings to pounds (2 decimals: whole shillings are exact) */
    public static BigDecimal pounds(BigDecimal shillings) {
        return shillings == null ? BigDecimal.ZERO : shillings.divide(SHILLINGS_PER_POUND, 2, RoundingMode.HALF_UP);
    }

    /** Pounds to whole shillings (the step wages are offered in) */
    public static int shillings(BigDecimal pounds) {
        return pounds == null ? 0 : pounds.multiply(SHILLINGS_PER_POUND).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /** Whole shillings as pounds */
    public static BigDecimal ofShillings(int shillings) {
        return BigDecimal.valueOf(shillings).divide(SHILLINGS_PER_POUND, 2, RoundingMode.HALF_UP);
    }

    /**
     * The built-in bands, the same figures as the 1888-89 data, for a game without game data (unit tests that build
     * their own clubs).
     */
    public static List<ContractBand> defaults() {
        List<ContractBand> out = new ArrayList<>();
        out.add(band(LEAGUE, 0.85, 20, 50, 10, 20, 0.5, 2, 16, 20));
        out.add(band(OTHER, 0.5, 5, 25, 2, 10, 0.25, 2, 12, 16));
        out.add(band(AMATEUR, 0, 0, 0, 0, 0, 0, 2, 12, 16));
        out.add(allianceBand()); // ALL-01e, last: the first three keep their places
        return Collections.unmodifiableList(out);
    }

    private static ContractBand band(String standing, double pro, int wMin, int wMax, int sMin, int sMax, double summer,
            int expenses, int minimum, int size) {
        ContractBand b = new ContractBand();
        b.standing = standing;
        b.professionalShare = pro;
        b.seasonWageMin = ofShillings(wMin);
        b.seasonWageMax = ofShillings(wMax);
        b.summerWageMin = ofShillings(sMin);
        b.summerWageMax = ofShillings(sMax);
        b.summerPayShare = summer;
        b.amateurExpenses = ofShillings(expenses);
        b.minimumSquad = minimum;
        b.squadSize = size;
        b.confidence = "placeholder";
        return b;
    }

    /**
     * ALL-01e: the Alliance band, between {@code other} and {@code league}: Alliance clubs paid professionals (Stoke,
     * Forest, Wednesday) but drew smaller gates than the League (docs/design/ALLIANCE.md §1). Every figure is a
     * placeholder (D30) until RS-89 sources it; a data season with an {@code alliance} band wins (ALL-01g).
     */
    static ContractBand allianceBand() {
        return band(ALLIANCE, 0.7, 10, 35, 5, 15, 0.35, 2, 14, 18); // placeholder (D30)
    }

    /**
     * The band of a club: the {@code amateur} band when it lists the club, else {@code league} for a club of a league
     * this season, else {@code other}. Falls back to the built-in bands when {@code bands} lacks one.
     */
    public static ContractBand forClub(List<ContractBand> bands, String clubDataId, boolean leagueClub) {
        return forStanding(bands, clubDataId, leagueClub ? LEAGUE : OTHER);
    }

    /**
     * ALL-01e: the band of a club of {@code standing} ({@link #LEAGUE}, {@link #ALLIANCE}, {@link #OTHER}): the
     * {@code amateur} band when it lists the club, else the band of that standing, from {@code bands} or built in.
     */
    public static ContractBand forStanding(List<ContractBand> bands, String clubDataId, String standing) {
        return forStanding(bands, clubDataId, standing, null);
    }

    /**
     * WAGE-NOCAP-SCO: like {@link #forStanding(List, String, String)}, but a club of {@code country} (a Scottish League
     * club: "scotland") first reads the band of its standing that carries that {@code country}, when the season gives
     * one (the Scottish League never had a maximum wage); else the band every club of the standing reads. A band
     * carrying a country is never read by a club of another country.
     */
    public static ContractBand forStanding(List<ContractBand> bands, String clubDataId, String standing, String country) {
        if (country != null && bands != null && clubDataId != null) {
            boolean amateurListed = false;
            for (ContractBand b : bands) {
                amateurListed |= AMATEUR.equals(b.standing) && b.clubs.contains(clubDataId);
            }
            String own = standing != null ? standing : OTHER;
            for (ContractBand b : bands) {
                if (!amateurListed && country.equals(b.country) && (own.equals(b.standing)
                        || OTHER.equals(b.standing) && !AMATEUR.equals(own))) {
                    return b;
                }
            }
        }
        List<ContractBand> all = bands == null || bands.isEmpty() ? defaults() : countryFree(bands);
        if (clubDataId != null) {
            for (ContractBand b : all) {
                if (AMATEUR.equals(b.standing) && b.clubs.contains(clubDataId)) {
                    return b;
                }
            }
        }
        String wanted = standing != null ? standing : OTHER;
        for (ContractBand b : all) {
            if (wanted.equals(b.standing)) {
                return b;
            }
        }
        for (ContractBand b : defaults()) {
            if (wanted.equals(b.standing)) {
                return b;
            }
        }
        return defaults().get(0);
    }

    /** DC-05 (D80): true when one of {@code bands} carries {@code country} (that country's own band rows) */
    public static boolean carries(List<ContractBand> bands, String country) {
        if (bands == null || country == null) {
            return false;
        }
        for (ContractBand b : bands) {
            if (country.equals(b.country)) {
                return true;
            }
        }
        return false;
    }

    private static List<ContractBand> countryFree(List<ContractBand> bands) {
        List<ContractBand> out = new ArrayList<>();
        for (ContractBand b : bands) {
            if (b.country == null) {
                out.add(b);
            }
        }
        return out.isEmpty() ? defaults() : out;
    }

    /** The share of the season wage a man with summer pay gets in the close season (mid band / mid band). */
    public double summerRatio() {
        BigDecimal season = seasonWageMin.add(seasonWageMax);
        if (season.signum() <= 0) {
            return 0;
        }
        return summerWageMin.add(summerWageMax).doubleValue() / season.doubleValue();
    }

    /**
     * RULE-WAGE: a copy of this band whose season and summer wages stop at {@code cap} (pounds a week; the League's
     * maximum wage). The band itself is static data and is never changed.
     */
    public ContractBand cappedAt(BigDecimal cap) {
        ContractBand b = new ContractBand();
        b.standing = standing;
        b.clubs = clubs;
        b.professionalShare = professionalShare;
        b.seasonWageMin = seasonWageMin.min(cap);
        b.seasonWageMax = seasonWageMax.min(cap);
        b.summerWageMin = summerWageMin.min(cap);
        b.summerWageMax = summerWageMax.min(cap);
        b.seasonWageUncapped = seasonWageUncapped;
        b.summerWageUncapped = summerWageUncapped;
        b.summerPayShare = summerPayShare;
        b.amateurExpenses = amateurExpenses;
        b.minimumSquad = minimumSquad;
        b.squadSize = squadSize;
        b.confidence = confidence;
        b.sources = sources;
        return b;
    }

    /**
     * BIG67-03: a copy whose season and summer tops stop at {@code cap} but whose spread stays: when the cap falls below
     * the band's own minimum, {@link #cappedAt} makes minimum and maximum one number and every man asks the same; here
     * the whole band shrinks by cap / top, so a star still asks more than a reserve (never below {@code floor}, and never
     * above the cap). The same band when the cap is not below its top.
     */
    public ContractBand scaledTo(BigDecimal cap, BigDecimal floor) {
        if (cap == null || seasonWageMax == null || seasonWageMax.signum() <= 0 || cap.compareTo(seasonWageMax) >= 0) {
            return this;
        }
        double k = cap.doubleValue() / seasonWageMax.doubleValue();
        ContractBand b = cappedAt(cap);
        b.seasonWageMin = scaleFloor(seasonWageMin, k, floor, cap);
        b.seasonWageMax = cap;
        b.summerWageMax = summerWageMax.min(cap);
        b.summerWageMin = scaleFloor(summerWageMin, k, floor, b.summerWageMax);
        return b;
    }

    private static BigDecimal scaleFloor(BigDecimal v, double k, BigDecimal floor, BigDecimal top) {
        BigDecimal scaled = ofShillings((int) Math.round(shillings(v) * k));
        if (floor != null && scaled.compareTo(floor) < 0) {
            scaled = floor;
        }
        return scaled.min(top);
    }

    /**
     * WAGE-NOCAP: a band whose data gives no maximum ("none") has no number to read as its top: this is a copy whose
     * uncapped maxima are the given tops (pounds a week; the club's own wage band, {@code UncappedWages}), the flags
     * kept. The same band when neither maximum is uncapped.
     */
    public ContractBand withUncappedTops(BigDecimal seasonTop, BigDecimal summerTop) {
        if (!seasonWageUncapped && !summerWageUncapped) {
            return this;
        }
        ContractBand b = cappedAt(seasonWageMax.max(summerWageMax).max(seasonTop).max(summerTop));
        if (seasonWageUncapped) {
            b.seasonWageMax = seasonTop.max(seasonWageMin);
        }
        if (summerWageUncapped) {
            b.summerWageMax = summerTop.max(summerWageMin);
        }
        return b;
    }

    /**
     * ECO-11 (D73): a copy of this band in a club's own money: every wage and the amateur expenses times {@code rate}
     * (its money per engine pound), to the centavo; the same band for no rate. The band itself is never changed.
     */
    public ContractBand inMoney(BigDecimal rate) {
        if (rate == null || rate.signum() <= 0 || rate.compareTo(BigDecimal.ONE) == 0) {
            return this;
        }
        ContractBand b = cappedAt(seasonWageMax.max(summerWageMax));
        b.seasonWageMin = times(seasonWageMin, rate);
        b.seasonWageMax = times(seasonWageMax, rate);
        b.summerWageMin = times(summerWageMin, rate);
        b.summerWageMax = times(summerWageMax, rate);
        b.amateurExpenses = times(amateurExpenses, rate);
        return b;
    }

    private static BigDecimal times(BigDecimal v, BigDecimal rate) {
        return v == null ? null : v.multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * ARG-PLAY-3 (D71 Q4): a copy of this band under a strictly amateur body: no professionals, no wage, no summer
     * pay; the expenses and squad sizes stay. The band itself is static data and is never changed.
     */
    public ContractBand amateurOnly() {
        if (professionalShare == 0 && seasonWageMax.signum() == 0 && summerWageMax.signum() == 0) {
            return this;
        }
        ContractBand b = cappedAt(BigDecimal.ZERO);
        b.seasonWageUncapped = false;
        b.summerWageUncapped = false;
        b.professionalShare = 0;
        b.summerPayShare = 0;
        return b;
    }

    public String getStanding() {
        return standing;
    }

    /** @return the country whose league clubs alone read this band, or null for a band every club of the standing reads */
    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public void setStanding(String standing) {
        this.standing = standing;
    }

    public List<String> getClubs() {
        return clubs;
    }

    public void setClubs(List<String> clubs) {
        this.clubs = clubs != null ? clubs : new ArrayList<>();
    }

    public double getProfessionalShare() {
        return professionalShare;
    }

    public void setProfessionalShare(double professionalShare) {
        this.professionalShare = professionalShare;
    }

    /** @return the lowest season wage a week, in pounds */
    public BigDecimal getSeasonWageMin() {
        return seasonWageMin;
    }

    public void setSeasonWageMin(BigDecimal seasonWageMin) {
        this.seasonWageMin = seasonWageMin;
    }

    public BigDecimal getSeasonWageMax() {
        return seasonWageMax;
    }

    public void setSeasonWageMax(BigDecimal seasonWageMax) {
        this.seasonWageMax = seasonWageMax;
    }

    /** WAGE-NOCAP: true when the data gives the season wage no maximum ("none"); the max is then the club's band */
    public boolean isSeasonWageUncapped() {
        return seasonWageUncapped;
    }

    public void setSeasonWageUncapped(boolean seasonWageUncapped) {
        this.seasonWageUncapped = seasonWageUncapped;
    }

    public boolean isSummerWageUncapped() {
        return summerWageUncapped;
    }

    public void setSummerWageUncapped(boolean summerWageUncapped) {
        this.summerWageUncapped = summerWageUncapped;
    }

    public BigDecimal getSummerWageMin() {
        return summerWageMin;
    }

    public void setSummerWageMin(BigDecimal summerWageMin) {
        this.summerWageMin = summerWageMin;
    }

    public BigDecimal getSummerWageMax() {
        return summerWageMax;
    }

    public void setSummerWageMax(BigDecimal summerWageMax) {
        this.summerWageMax = summerWageMax;
    }

    public double getSummerPayShare() {
        return summerPayShare;
    }

    public void setSummerPayShare(double summerPayShare) {
        this.summerPayShare = summerPayShare;
    }

    /** @return an amateur's weekly expenses in the season (fares, loss of time), in pounds */
    public BigDecimal getAmateurExpenses() {
        return amateurExpenses;
    }

    public void setAmateurExpenses(BigDecimal amateurExpenses) {
        this.amateurExpenses = amateurExpenses;
    }

    /** @return the fewest men a club of this standing starts a season with (it signs free agents below it) */
    public int getMinimumSquad() {
        return minimumSquad;
    }

    public void setMinimumSquad(int minimumSquad) {
        this.minimumSquad = minimumSquad;
    }

    /** @return the most men a committee of this standing retains */
    public int getSquadSize() {
        return squadSize;
    }

    public void setSquadSize(int squadSize) {
        this.squadSize = squadSize;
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
