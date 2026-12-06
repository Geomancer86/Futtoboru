package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RULE-WAGE (D61): the Football League's maximum wage ({@code league.maxWagePerWeek}, era events: £4 from 1901-02,
 * £5 from 1910-11, £9 from 1920-21, £8 from 1922-23, the 1946-58 steps (placeholder) to £20; TRF-01: abolished in
 * January 1961, so no cap from 1961-62; 0 or less = no cap). Everything that sets a League club's wage reads it
 * here: the club's wage band is cut to it ({@link ContractManager#bandOf}, so asking wages, AI terms and new squads
 * obey), the retained-list terms and signing offers cannot pass it, and a renewal is cut to it at the rollover.
 * Only League clubs are bound (the Southern League and others paid what they liked). A season's cap is the one in
 * force on 1 September of its first year (the League's date for the rule).
 * <p>
 * Existing engagements above the cap when it starts: every engagement is for one season and ends on 1 May, before
 * the cap's 1 September start, so each man keeps his terms to expiry and his renewal is cut (D30 placeholder: ACT-01
 * sources no transitional rule).
 * <p>
 * TRF-02 (D73): the parameter and the competition it is read for come from England's market row
 * ({@code transfers/markets.json}, {@code wageCapParam}), the same era parameter as before, so the caps are unchanged.
 */
public final class WageCap {

    public static final String PARAM = "league.maxWagePerWeek";
    /** the why line naming the rule ({0}: the cap, e.g. "£4") */
    public static final String LINE_KEY = "wage_cap_line";

    private static final Map<EraProfile, Map<Integer, BigDecimal>> CACHE = new ConcurrentHashMap<>();
    private static final BigDecimal NONE = BigDecimal.valueOf(-1);

    private WageCap() {
    }

    /** The League's maximum weekly wage (pounds) for the season starting in {@code season}, or null for no cap. */
    public static BigDecimal forSeason(int season) {
        EraProfile profile = EraRules.profile();
        Map<Integer, BigDecimal> bySeason = CACHE.computeIfAbsent(profile, p -> new ConcurrentHashMap<>());
        BigDecimal cap = bySeason.computeIfAbsent(season, s -> resolve(profile, s));
        return cap == NONE ? null : cap;
    }

    private static BigDecimal resolve(EraProfile profile, int season) {
        LocalDate day = LocalDate.of(season, 9, 1);
        TransferMarkets.Market market = TransferMarkets.england(day);
        String param = market.wageCapParam();
        if (param == null) {
            return NONE;
        }
        EraProfile.Resolved r = profile.at(day, null, market.eraCompetition());
        if (!r.has(param)) {
            return NONE;
        }
        double pounds = r.getDouble(param);
        return pounds > 0 ? ContractBand.ofShillings((int) Math.round(pounds * 20)) : NONE;
    }

    /** The cap binding {@code club} in {@code season}: the League's cap for a League club, else null. */
    public static BigDecimal forClub(SaveGame g, Club club, int season) {
        BigDecimal cap = forSeason(season);
        // a League club once the game's League has its clubs; before that (a new game's close season) the data's
        return cap != null && g != null && club != null
                && ContractBand.LEAGUE.equals(ContractManager.leagueStanding(g, club, season, true)) ? cap : null;
    }

    /** The cap of a band of {@code standing} in {@code season} (League bands only), or null. */
    public static BigDecimal forStanding(String standing, int season) {
        return ContractBand.LEAGUE.equals(standing) ? forSeason(season) : null;
    }

    /** {@code wage} cut to {@code cap} (null cap or wage: unchanged). */
    public static BigDecimal clamp(BigDecimal wage, BigDecimal cap) {
        return cap == null || wage == null || wage.compareTo(cap) <= 0 ? wage : cap;
    }

    /** Whole shillings cut to {@code cap}. */
    public static int clampShillings(int shillings, BigDecimal cap) {
        return cap == null ? shillings : Math.min(shillings, ContractBand.shillings(cap));
    }

    /** Pence cut to {@code cap}. */
    public static int clampPence(int pence, BigDecimal cap) {
        return cap == null ? pence : Math.min(pence, ContractBand.shillings(cap) * 12);
    }

    /** True when {@code wage} is above {@code cap}. */
    public static boolean over(BigDecimal wage, BigDecimal cap) {
        return cap != null && wage != null && wage.compareTo(cap) > 0;
    }

    /**
     * The band cut to the cap: a copy whose season and summer wages stop at it, or the same band when the cap does
     * not bind it (no cap, or the band already pays less), so nothing moves before 1901.
     */
    public static ContractBand capped(ContractBand band, BigDecimal cap) {
        if (band == null || cap == null || band.getSeasonWageMax().compareTo(cap) <= 0
                && band.getSummerWageMax().compareTo(cap) <= 0) {
            return band;
        }
        return band.cappedAt(cap);
    }

    /** "The League's maximum wage is £4 a week." */
    public static String line(BigDecimal cap) {
        return LanguageModLoader.format(LINE_KEY, Money.format(cap));
    }
}
