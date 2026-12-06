package com.rndmodgames.futtoboru.data.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * R-02: a wage of {@code recruitment/wages.json}: a sourced {@code example} (one man's terms) or a {@code band} (the
 * plausible weekly range for a club standing in a span of years; most bands are {@code estimate}). Pence a week.
 * Read-only data: the contracts lane (G-04) and signing (R-07) use it.
 * <p>
 * ECO-11 (D73): a record may belong to one {@code country} (none: England and every country without its own) and be
 * in its {@code currency} (none: pounds): a band in another money gives {@code minWeekly}/{@code maxWeekly} in it (an
 * Argentine band in pesos m$n); a {@code cap} is a country's own maximum wage ({@code maxMonthly}, the Bundesliga's).
 */
public final class WageRecord {

    private final String dataId;
    private final long runtimeId;
    private final boolean band;
    private final LocalDate from;
    private final LocalDate until;
    private final String standing;
    private final String clubDataId;
    private final String personDataId;
    private final Integer weeklyPence;
    private final Integer summerWeeklyPence;
    private final Integer minWeeklyPence;
    private final Integer maxWeeklyPence;
    private final String confidence;
    private final List<String> sources;
    private String type = "band";
    private String countryId;
    private String currency = "gbp";
    private BigDecimal minWeekly;
    private BigDecimal maxWeekly;
    private BigDecimal maxMonthly;

    public WageRecord(String dataId, long runtimeId, boolean band, LocalDate from, LocalDate until, String standing,
            String clubDataId, String personDataId, Integer weeklyPence, Integer summerWeeklyPence,
            Integer minWeeklyPence, Integer maxWeeklyPence, String confidence, List<String> sources) {
        this.dataId = dataId;
        this.runtimeId = runtimeId;
        this.band = band;
        this.from = from;
        this.until = until;
        this.standing = standing;
        this.clubDataId = clubDataId;
        this.personDataId = personDataId;
        this.weeklyPence = weeklyPence;
        this.summerWeeklyPence = summerWeeklyPence;
        this.minWeeklyPence = minWeeklyPence;
        this.maxWeeklyPence = maxWeeklyPence;
        this.confidence = confidence;
        this.sources = List.copyOf(sources);
    }

    /**
     * ECO-11: the record's country, money and amounts in that money (null fields leave the pence figures in charge).
     *
     * @return this record
     */
    public WageRecord withMoney(String type, String countryId, String currency, BigDecimal minWeekly,
            BigDecimal maxWeekly, BigDecimal maxMonthly) {
        this.type = type != null ? type : (band ? "band" : "example");
        this.countryId = countryId;
        this.currency = currency != null ? currency : "gbp";
        this.minWeekly = minWeekly;
        this.maxWeekly = maxWeekly;
        this.maxMonthly = maxMonthly;
        return this;
    }

    /** @return {@code example}, {@code band} or {@code cap} */
    public String getType() {
        return type;
    }

    /** @return true for a country's own maximum wage */
    public boolean isCap() {
        return "cap".equals(type);
    }

    /** @return the country the record belongs to, or null (England and every country without its own) */
    public String getCountryId() {
        return countryId;
    }

    /** @return the money of its amounts ({@code currencies.json} id; "gbp" by default) */
    public String getCurrency() {
        return currency;
    }

    /** @return the band's least weekly wage in its money: {@code minWeekly}, else the pence in pounds; or null */
    public BigDecimal weeklyMin() {
        return minWeekly != null ? minWeekly : pounds(minWeeklyPence);
    }

    /**
     * @return the band's or cap's top weekly wage in its money: {@code maxWeekly}, a cap's {@code maxMonthly} as a
     *         week (12 months over 52 weeks, to the minor unit), else the pence in pounds; or null
     */
    public BigDecimal weeklyMax() {
        if (maxWeekly != null) {
            return maxWeekly;
        }
        if (maxMonthly != null) {
            return maxMonthly.multiply(BigDecimal.valueOf(12)).divide(BigDecimal.valueOf(52), 2, RoundingMode.HALF_UP);
        }
        return pounds(maxWeeklyPence);
    }

    /** @return a cap's monthly maximum in its money, or null */
    public BigDecimal getMaxMonthly() {
        return maxMonthly;
    }

    private static BigDecimal pounds(Integer pence) {
        return pence == null ? null : BigDecimal.valueOf(pence).divide(BigDecimal.valueOf(240), 4, RoundingMode.HALF_UP);
    }

    /** @return true when the record covers that day ({@code until} exclusive) */
    public boolean covers(LocalDate day) {
        return !day.isBefore(from) && (until == null || day.isBefore(until));
    }

    public String getDataId() {
        return dataId;
    }

    public long getRuntimeId() {
        return runtimeId;
    }

    public boolean isBand() {
        return band;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getUntil() {
        return until;
    }

    /** @return {@code leading}, {@code middling}, {@code small} or {@code any} */
    public String getStanding() {
        return standing;
    }

    public String getClubDataId() {
        return clubDataId;
    }

    public String getPersonDataId() {
        return personDataId;
    }

    public Integer getWeeklyPence() {
        return weeklyPence;
    }

    public Integer getSummerWeeklyPence() {
        return summerWeeklyPence;
    }

    public Integer getMinWeeklyPence() {
        return minWeeklyPence;
    }

    public Integer getMaxWeeklyPence() {
        return maxWeeklyPence;
    }

    public String getConfidence() {
        return confidence;
    }

    public List<String> getSources() {
        return sources;
    }
}
