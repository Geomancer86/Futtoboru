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

    /**
     * ENG65M-01/02 (D31): an uncapped band as a man of a club whose squad is paid on its real wage bill
     * ({@link StartingTerms#goingWage}: the 1965-66 pack, its wages scaled to the club's bill) reads it, in the club's
     * money. The top never sits below the club's best-paid man (the committee's alone-limit never does either,
     * {@code CommitteeManager.wageBandPence}): Liverpool paid four men 160 to 166 a week while every ask stopped at the
     * leading band's 100. The floor is lifted by the club's pay scale, the share its professionals' wages stand above
     * what the band alone would ask of them ({@link ContractTerms#askingWage}), when above one: a Fourth Division squad
     * of men below the band's ability floor asked the band's 5 a week against the 20 to 40 the pack pays them (Lincoln,
     * a median ask of 0.20 of the wage). Draw-free; a club the pack does not pay, or a capped band, is unchanged. The
     * player's club and the AI's alike.
     *
     * @param day the day the asks are reckoned on (ages)
     */
    public static ContractBand atClubScale(ContractBand band, com.rndmodgames.futtoboru.data.Club club, LocalDate day) {
        if (band == null || club == null || !band.isSeasonWageUncapped() || band.getSeasonWageMax().signum() <= 0) {
            return band;
        }
        BigDecimal going = StartingTerms.goingWage(club);
        if (going == null || going.signum() <= 0 || club.getPlayers() == null) {
            return band;
        }
        ContractBand b = band.withUncappedTops(band.getSeasonWageMax().max(going),
                band.getSummerWageMax().max(going));
        double paid = 0;
        double asked = 0;
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            com.rndmodgames.futtoboru.data.PlayerContract c = p != null ? club.getContractForPlayer(p.getId()) : null;
            if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            paid += c.getWeeklyWage().doubleValue();
            asked += ContractTerms.askingWage(p, b, day).doubleValue();
        }
        double scale = asked > 0 ? paid / asked : 1.0;
        if (scale <= 1.0) {
            return b;
        }
        int floor = Math.min(ContractBand.shillings(b.getSeasonWageMax()),
                (int) Math.round(ContractBand.shillings(b.getSeasonWageMin()) * scale));
        ContractBand lifted = b.cappedAt(b.getSeasonWageMax().max(b.getSummerWageMax())); // a copy
        lifted.setSeasonWageMin(ContractBand.ofShillings(Math.max(floor, ContractBand.shillings(b.getSeasonWageMin()))));
        return lifted;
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
