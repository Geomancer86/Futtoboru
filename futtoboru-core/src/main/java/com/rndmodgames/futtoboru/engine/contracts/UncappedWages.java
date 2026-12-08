package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;

/**
 * WAGE-NOCAP: a season's {@code contracts.json} may give a band no maximum wage at all ({@code "none"}: the Football
 * League after 18 January 1961, the Scottish League always; Chester Report 1968). The model has no unbounded value, so
 * the top of such a band is read from the club's own wage band instead: the {@code recruitment/wages.json} band of the
 * club's standing (leading, middling, small: ECO-11) on the day, so a rich club's offers and committee vote reach higher
 * than a poor club's. The legal cap ({@link WageCap}, none after 18 January 1961) is a separate rule and unchanged; a
 * capped band (every band before 1961) is returned as it is.
 */
public final class UncappedWages {

    private UncappedWages() {
    }

    /**
     * @param tier the club's standing: {@code leading}, {@code middling} or {@code small}
     * @return {@code band} with its uncapped maxima set to the top of the club's wage band on {@code day} (pounds a
     *         week); the same band when it is capped
     */
    public static ContractBand resolve(ContractBand band, String tier, LocalDate day, String countryId) {
        if (band == null || !band.isSeasonWageUncapped() && !band.isSummerWageUncapped()) {
            return band;
        }
        BigDecimal top = top(tier, day, countryId);
        if (top == null) {
            top = band.getSeasonWageMin(); // no wage band for the day: the floor, never an invented ceiling
        }
        return band.withUncappedTops(top, top);
    }

    /** the weekly top (engine pounds) of the wage band of {@code tier} on {@code day}, or null when there is none */
    static BigDecimal top(String tier, LocalDate day, String countryId) {
        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        if (data == null || day == null) {
            return null;
        }
        WageRecord rec = data.band(tier != null ? tier : "small", day, countryId);
        if (rec == null) {
            return null;
        }
        if ("gbp".equals(rec.getCurrency()) && rec.weeklyMax() != null) {
            return rec.weeklyMax().setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return rec.getMaxWeeklyPence() != null ? BigDecimal.valueOf(rec.getMaxWeeklyPence())
                .divide(BigDecimal.valueOf(240), 2, java.math.RoundingMode.HALF_UP) : null;
    }
}
