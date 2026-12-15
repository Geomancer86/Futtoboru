package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;

/**
 * FIN-WORDS (D46, ERA_ECONOMY_MONEY 3.5): a club's books judged in period words, a band of 1-5 (the stars) and a
 * one-line why: its financial health (Insolvent / Precarious / Getting by / Sound / Wealthy, from the weeks of running
 * costs in hand and whether the season's takings cover its spending) and its wage bill (Ruinous / Heavy / Fair / Light
 * / Trifling, the players' wages against the season's receipts; Bentley's 70% is "Heavy"). Pure: reads the club, no
 * draw, no change. Every club alike: the player's Finances screen and any screen showing another club's finances call
 * {@link #of(Club, LocalDateTime)}; how sure the reader is (the star spread) is the screen's business. All cuts are
 * placeholders (D30).
 */
public final class FinanceWords {

    /** weekly records the running costs are averaged over (at most) */
    static final int COST_WEEKS = 8;
    /** placeholder (D30): weeks of running costs in hand that lift health to Getting by, Sound and Wealthy */
    static final double WEEKS_GETTING_BY = 4;
    static final double WEEKS_SOUND = 12;
    static final double WEEKS_WEALTHY = 30;
    /** placeholder (D30): wages as a share of receipts at or above which the bill is Ruinous, Heavy, Fair, Light */
    static final double SHARE_RUINOUS = 0.9;
    static final double SHARE_HEAVY = 0.6;
    static final double SHARE_FAIR = 0.4;
    static final double SHARE_LIGHT = 0.2;

    /** Why the health reads as it does (the bundle key suffix of its line). */
    public enum HealthWhy {
        /** in debt and still losing */
        DEBT,
        /** in debt, but the takings now cover the spending */
        DEBT_MENDING,
        /** a reserve for a long while */
        RESERVE,
        /** the takings cover the spending */
        COVERS,
        /** the takings fall short and little is in hand */
        SHORT_LOSING,
        /** the takings fall short */
        LOSING,
        /** no takings yet: barely a month's costs in hand */
        WEEKS_LOW,
        /** no takings yet: money in hand for the weeks ahead */
        WEEKS_OK;

        /** {@code finances_health_why_debt}... */
        public String key() {
            return "finances_health_why_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * The health: {@code band} 1 (Insolvent) .. 5 (Wealthy), its why, the weeks of running costs in hand (infinite
     * with no costs; 0 in debt).
     */
    public record Health(int band, HealthWhy why, double weeksInHand) {
        /** {@code finances_health_1}.. {@code _5} */
        public String wordKey() {
            return "finances_health_" + band;
        }
    }

    /**
     * The wage bill: {@code band} 1 (Ruinous) .. 5 (Trifling), 0 when no receipts were taken yet (no opinion); the
     * wages' share of the receipts (NaN when unknown).
     */
    public record WageBill(int band, double share) {
        public boolean known() {
            return band > 0;
        }

        /** {@code finances_wagebill_1}.. {@code _5}, {@code finances_wagebill_unknown} */
        public String wordKey() {
            return known() ? "finances_wagebill_" + band : "finances_wagebill_unknown";
        }

        /** {@code finances_wagebill_why_1}.. {@code _5}, {@code finances_wagebill_why_unknown} */
        public String whyKey() {
            return known() ? "finances_wagebill_why_" + band : "finances_wagebill_why_unknown";
        }
    }

    /** Both judgements of one club. */
    public record Reading(Health health, WageBill wageBill) {
    }

    private FinanceWords() {
    }

    /**
     * FIX-REV3-MONEY (REV3-07): the day the running season's books open, the one window every screen judges the
     * season's wages in (Finances, Home): the game's start in its first season, else the start of the running season.
     *
     * @param running the season of the engagements running now ({@code ContractManager.runningSeason}); null: the
     *                game's own record of it, else the game's start
     */
    public static LocalDateTime seasonStart(com.rndmodgames.futtoboru.system.SaveGame save, Integer running) {
        if (save == null) {
            return null;
        }
        LocalDateTime gameStart = save.getGameStartDate();
        Integer season = running != null ? running : save.getContractsSeason();
        if (season != null && gameStart != null
                && season > com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(gameStart).getStartYear()) {
            return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.nextSeasonStart(season - 1);
        }
        return gameStart != null ? gameStart : save.getGameDate();
    }

    /**
     * Any club's read-out (the player's or an AI club's): its balance, running costs (the average of its last weekly
     * books, or its weekly wage bill before the first week), and the season's takings, spending and players' wages
     * since {@code seasonStart}.
     */
    public static Reading of(Club club, LocalDateTime seasonStart) {
        if (club == null) {
            return new Reading(health(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                    wageBill(BigDecimal.ZERO, BigDecimal.ZERO));
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        BigDecimal weeklyCosts = weeklyCosts(club);
        BigDecimal seasonWages = BigDecimal.ZERO;
        List<ClubExpenses> history = club.getExpensesHistory();
        if (history != null) {
            for (ClubExpenses e : history) {
                if (e != null && e.getPeriodStart() != null
                        && (seasonStart == null || !e.getPeriodStart().isBefore(seasonStart))) {
                    seasonWages = seasonWages.add(e.getPlayerWages());
                }
            }
        }
        return agree(health(balance, weeklyCosts, club.getSeasonIncome(), club.getSeasonExpenditure()),
                wageBill(seasonWages, club.getSeasonIncome()));
    }

    /**
     * ENGREV-17: the two words must not contradict each other. A club judged Sound or Wealthy (a reserve in hand and
     * the takings covering the spending) is never read as "Ruinous" in its wage bill: at worst it is Heavy.
     */
    public static Reading agree(Health health, WageBill wageBill) {
        if (health.band() >= 4 && wageBill.band() == 1) {
            return new Reading(health, new WageBill(2, wageBill.share()));
        }
        return new Reading(health, wageBill);
    }

    /** the average of the last weekly books' totals; the weekly wage bill when there are none yet */
    static BigDecimal weeklyCosts(Club club) {
        BigDecimal sum = BigDecimal.ZERO;
        int n = 0;
        List<ClubExpenses> history = club.getExpensesHistory();
        if (history != null) {
            for (int i = history.size() - 1; i >= 0 && n < COST_WEEKS; i--) {
                ClubExpenses e = history.get(i);
                if (e != null && "WEEKLY".equals(e.getPeriodType())) {
                    sum = sum.add(e.calculateTotal());
                    n++;
                }
            }
        }
        if (n == 0) {
            return ContractTerms.wageBill(club, false); // ECO-06: as the books are
        }
        return sum.divide(BigDecimal.valueOf(n), 4, java.math.RoundingMode.HALF_UP);
    }

    /**
     * The health from the books (pure).
     *
     * @param balance the money in hand (negative: owed)
     * @param weeklyCosts the running costs of a week
     * @param seasonIncome the season's takings so far
     * @param seasonExpenditure the season's spending so far
     */
    public static Health health(BigDecimal balance, BigDecimal weeklyCosts, BigDecimal seasonIncome,
            BigDecimal seasonExpenditure) {
        BigDecimal cash = balance != null ? balance : BigDecimal.ZERO;
        BigDecimal costs = weeklyCosts != null ? weeklyCosts : BigDecimal.ZERO;
        BigDecimal in = seasonIncome != null ? seasonIncome : BigDecimal.ZERO;
        BigDecimal out = seasonExpenditure != null ? seasonExpenditure : BigDecimal.ZERO;
        boolean takings = in.signum() > 0;
        boolean covers = takings && in.compareTo(out) >= 0;

        if (cash.signum() < 0) {
            return covers ? new Health(2, HealthWhy.DEBT_MENDING, 0) : new Health(1, HealthWhy.DEBT, 0);
        }
        double weeks = costs.signum() <= 0 ? Double.POSITIVE_INFINITY : cash.doubleValue() / costs.doubleValue();
        int band = weeks >= WEEKS_WEALTHY ? 5 : weeks >= WEEKS_SOUND ? 4 : weeks >= WEEKS_GETTING_BY ? 3 : 2;
        if (!takings) {
            return new Health(band, band <= 2 ? HealthWhy.WEEKS_LOW : HealthWhy.WEEKS_OK, weeks);
        }
        if (covers) {
            band = Math.min(5, band + (band <= 3 ? 1 : 0));
            return new Health(band, band == 5 ? HealthWhy.RESERVE : HealthWhy.COVERS, weeks);
        }
        band = Math.max(2, band - 1);
        return new Health(band, band <= 2 ? HealthWhy.SHORT_LOSING : HealthWhy.LOSING, weeks);
    }

    /**
     * The wage bill from the books (pure): the season's players' wages against its receipts.
     *
     * @return band 0 (no opinion) when nothing has been taken yet
     */
    public static WageBill wageBill(BigDecimal seasonWages, BigDecimal seasonReceipts) {
        BigDecimal wages = seasonWages != null ? seasonWages : BigDecimal.ZERO;
        BigDecimal receipts = seasonReceipts != null ? seasonReceipts : BigDecimal.ZERO;
        if (receipts.signum() <= 0) {
            return new WageBill(0, Double.NaN);
        }
        double share = wages.doubleValue() / receipts.doubleValue();
        int band = share >= SHARE_RUINOUS ? 1 : share >= SHARE_HEAVY ? 2 : share >= SHARE_FAIR ? 3
                : share >= SHARE_LIGHT ? 4 : 5;
        return new WageBill(band, share);
    }
}
