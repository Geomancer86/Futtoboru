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
 * <p>
 * ECO-11 (D73, ERA_RULES_1946_1966 {@code league-1961-maximum-wage-abolished}): the abolition binds from its own day,
 * 18 January 1961, not only from the next season: {@link #onDay} reads the cap in force on a day, and the cap of the
 * running season ({@link #forSeason(int, LocalDate)}, {@link #forClub}) is gone once the day has none. A country's own
 * cap (the Bundesliga's from 1963, a {@code cap} record of {@code recruitment/wages.json}, placeholder figures) binds
 * the clubs of that country in their money ({@link #forCountryClub}).
 */
public final class WageCap {

    public static final String PARAM = "league.maxWagePerWeek";
    /** the why line naming the rule ({0}: the cap, e.g. "£4") */
    public static final String LINE_KEY = "wage_cap_line";

    private static final Map<EraProfile, Map<Integer, BigDecimal>> CACHE = new ConcurrentHashMap<>();
    private static final Map<EraProfile, Map<LocalDate, BigDecimal>> DAY_CACHE = new ConcurrentHashMap<>();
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

    /** ECO-11: the League's maximum weekly wage (pounds) in force on {@code day}, or null for no cap. */
    public static BigDecimal onDay(LocalDate day) {
        if (day == null) {
            return null;
        }
        EraProfile profile = EraRules.profile();
        Map<LocalDate, BigDecimal> byDay = DAY_CACHE.computeIfAbsent(profile, p -> new ConcurrentHashMap<>());
        BigDecimal cap = byDay.computeIfAbsent(day, d -> resolve(profile, d));
        return cap == NONE ? null : cap;
    }

    /**
     * ECO-11: the cap of the season starting in {@code season} as it stands on {@code today}: {@link #forSeason(int)},
     * or null once {@code today}, inside that season, has no cap (the abolition of 18 January 1961 frees the rest of
     * 1960-61). A null {@code today} or a day outside the season reads the season's cap.
     */
    public static BigDecimal forSeason(int season, LocalDate today) {
        BigDecimal cap = forSeason(season);
        if (cap == null || today == null || today.isBefore(LocalDate.of(season, 9, 1))
                || !today.isBefore(LocalDate.of(season + 1, 9, 1))) {
            return cap;
        }
        return onDay(today) == null ? null : cap;
    }

    private static BigDecimal resolve(EraProfile profile, int season) {
        return resolve(profile, LocalDate.of(season, 9, 1));
    }

    private static BigDecimal resolve(EraProfile profile, LocalDate day) {
        TransferMarkets.Market market = TransferMarkets.defaultMarket(day);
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
        BigDecimal cap = forSeason(season, g != null && g.getGameDate() != null ? g.getGameDate().toLocalDate() : null);
        // a League club once the game's League has its clubs; before that (a new game's close season) the data's
        return cap != null && g != null && club != null
                && ContractBand.LEAGUE.equals(ContractManager.leagueStanding(g, club, season, true)) ? cap : null;
    }

    /** The cap of a band of {@code standing} in {@code season} (League bands only), or null. */
    public static BigDecimal forStanding(String standing, int season) {
        return ContractBand.LEAGUE.equals(standing) ? forSeason(season) : null;
    }

    /** ECO-11: {@link #forStanding(String, int)} as it stands on {@code today} ({@link #forSeason(int, LocalDate)}). */
    public static BigDecimal forStanding(String standing, int season, LocalDate today) {
        return ContractBand.LEAGUE.equals(standing) ? forSeason(season, today) : null;
    }

    /**
     * ECO-11: a country's own wage cap on {@code day} (a {@code cap} record of {@code recruitment/wages.json}, e.g. the
     * Bundesliga's), or null when the country has none.
     */
    public static com.rndmodgames.futtoboru.data.recruitment.WageRecord countryCap(String countryId, LocalDate day) {
        com.rndmodgames.futtoboru.system.data.RecruitmentData data = recruitment();
        return data == null ? null : data.cap(countryId, day);
    }

    /**
     * ECO-11: the weekly cap binding {@code club} by its country's own rule on {@code day}, in the club's book money;
     * null when its country has no cap then, or when the cap's money is not the club's (no rate to turn it).
     */
    public static BigDecimal forCountryClub(Club club, LocalDate day) {
        if (club == null || club.getCountry() == null || day == null) {
            return null;
        }
        com.rndmodgames.futtoboru.data.recruitment.WageRecord cap = countryCap(club.getCountry().getDataId(), day);
        if (cap == null || cap.weeklyMax() == null
                || !cap.getCurrency().equals(com.rndmodgames.futtoboru.engine.finances.BookMoney.ledgerMoney(club))) {
            return null;
        }
        return cap.weeklyMax();
    }

    private static com.rndmodgames.futtoboru.system.data.RecruitmentData recruitment() {
        try {
            return com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getRecruitmentData();
        } catch (RuntimeException e) {
            return null;
        }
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
