package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-04 (D73, docs/design/TRANSFERS_ABROAD.md section 4): multi-season engagements. The longest term a club may
 * offer is the era parameter {@code league.contractMaxYears} (baseline 1: every engagement is for one season; era event
 * {@code contract-1946-multi-season}: three from 1946-47, a placeholder, D30, until research sources the figure
 * per country). A term of more than one season carries {@link PlayerContract#getLastSeason()}; at each rollover the
 * men whose engagement runs on keep it (no retain or release decision), the men whose last season ends are the
 * retained list's. Pre-1946 the rule gives 1, so no contract ever carries a last season and nothing changes.
 * <p>
 * The AI clubs choose a term by the same rule as the player's committee ({@link #aiYears}), without a draw.
 */
public final class ContractYears {

    public static final String PARAM = "league.contractMaxYears";
    /** the why line on an offer of more than a season ("longer terms hold him, but bind the wage") */
    public static final String WHY_KEY = "contract_years_why";
    /** a longer term makes a man likelier to accept, per extra year (placeholder, D30) */
    public static final double ACCEPT_PER_YEAR = 0.05;

    private static final Map<EraProfile, Map<Integer, Integer>> CACHE = new ConcurrentHashMap<>();

    private ContractYears() {
    }

    /** The longest term (in seasons) a club may offer for the season starting in {@code season}; at least 1. */
    public static int maxYears(int season) {
        EraProfile profile = EraRules.profile();
        return CACHE.computeIfAbsent(profile, p -> new ConcurrentHashMap<>()).computeIfAbsent(season, s -> {
            EraProfile.Resolved r = profile.at(LocalDate.of(s, 9, 1));
            return r.has(PARAM) ? Math.max(1, (int) Math.round(r.getDouble(PARAM))) : 1;
        });
    }

    /** {@code years} cut to 1..{@link #maxYears} of the season the term starts in. */
    public static int clamp(int years, int season) {
        return Math.max(1, Math.min(years, maxYears(season)));
    }

    /** The last season of a term of {@code years} starting in {@code season}, or null for one season. */
    public static Integer lastSeason(int season, int years) {
        int y = clamp(years, season);
        return y > 1 ? season + y - 1 : null;
    }

    /** Seasons still to run, the running one included ({@code 1} = it ends with this season). */
    public static int yearsLeft(PlayerContract c, int runningSeason) {
        return Math.max(1, c.expirySeason() - runningSeason + 1);
    }

    /**
     * The term an AI club (and the player's committee) gives a man, in seasons: three for a man of 27 or less, two up
     * to 31, one after; cut to the rule. No draw. Placeholder (D30).
     */
    public static int aiYears(Player p, LocalDate day, int season) {
        int max = maxYears(season);
        if (max <= 1) {
            return 1;
        }
        int age = ContractTerms.age(p, day);
        int years = age <= 27 ? 3 : age <= 31 ? 2 : 1;
        return Math.min(years, max);
    }

    /** "2 years left (to 1948-49)" for the lists. */
    public static String leftLine(PlayerContract c, int runningSeason, String seasonName) {
        int left = yearsLeft(c, runningSeason);
        return LanguageModLoader.format(left == 1 ? "contract_years_left_one" : "contract_years_left", left, seasonName);
    }

    /** "1 year" / "3 years" */
    public static String yearsWord(int years) {
        return LanguageModLoader.format(years == 1 ? "contract_years_one" : "contract_years_n", years);
    }
}
