package com.rndmodgames.futtoboru.engine.foreign;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FinancialSnapshots;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LD-08 (D73, LEAGUE_DETAIL section 3.4): the rounds of an AI-only league raised to Full by
 * {@link DetailMaterialiser#raiseToFull}, played on their own until the league is on the career's fixture list: one
 * round a week (the circle method, home and away turned each round), each result drawn from the two squads'
 * strength on fork {@code detail:<league>:<season>:rounds} then {@code round:<n>}, the home gate booked to the home
 * club (a gate entry, balance, period income) and every club's week booked (its men's engagements and its staff's
 * wages: an expenses record, balance, period expenditure, the weekly snapshot). So a raised club's books move only by
 * what is booked: its balance is its opening balance plus its gates less its weeks. AI only.
 *
 * <p>The result and gate model are {@code placeholder} (D30): goals Poisson around {@link #GOALS} moved by the strength
 * gap and {@link #HOME_EDGE}; a gate is the band's crowd share of the ground, {@link #GATE_SPREAD} either way.
 */
public final class FullRounds {

    /** placeholder (D30): the mean goals of a side, how much a strength gap of 1 moves it, the home side's edge */
    public static final double GOALS = 1.3;
    public static final double GAP_GOALS = 3.0;
    public static final double HOME_EDGE = 0.25;
    /** placeholder (D30): a gate is the band's crowd share times 1 +- this */
    public static final double GATE_SPREAD = 0.2;

    /** One played match: the clubs by data id, the score and the home gate (book money of the home club). */
    public record Result(int round, String home, String away, int homeGoals, int awayGoals, int attendance,
            BigDecimal gate) {
    }

    private FullRounds() {
    }

    /** @return the named seeded fork of a raised league's rounds in a season */
    public static String forkName(String league, String season) {
        return "detail:" + league + ":" + season + ":rounds";
    }

    /**
     * Plays rounds {@code first} .. {@code first + count - 1} (0-based) of the league's double round robin, round
     * {@code n} on {@code firstDay} plus {@code n} weeks.
     *
     * @param clubs the league's raised clubs, in league order (each with its {@link DetailUpgrade})
     * @return the results, round by round
     */
    public static List<Result> play(SaveGame game, RandomSource root, String league, String season, List<Club> clubs,
            LocalDate firstDay, int first, int count) {
        List<Result> out = new ArrayList<>();
        RandomSource fork = root.fork(forkName(league, season));
        for (int n = first; n < first + count; n++) {
            LocalDate day = firstDay.plusWeeks(n - first);
            RandomSource rng = fork.fork("round:" + n);
            for (int[] pair : pairs(clubs.size(), n)) {
                out.add(match(game, rng, n, clubs.get(pair[0]), clubs.get(pair[1]), day));
            }
            for (Club club : clubs) {
                bookWeek(game, club, day);
            }
        }
        return out;
    }

    /**
     * The pairs (home, away, as indexes) of round {@code n} of a double round robin of {@code size} clubs by the circle
     * method; with an odd count one club rests each round. The second half repeats the first with grounds swapped.
     */
    static List<int[]> pairs(int size, int n) {
        int teams = size % 2 == 0 ? size : size + 1;
        int rounds = teams - 1;
        int r = n % rounds;
        boolean second = (n / rounds) % 2 == 1;
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < teams / 2; i++) {
            int a = i == 0 ? 0 : 1 + (i - 1 + r) % rounds;
            int b = 1 + (teams - 2 - i + r) % rounds;
            if (a >= size || b >= size) {
                continue; // the resting club
            }
            boolean swap = (i == 0 ? r % 2 == 1 : i % 2 == 1) != second;
            out.add(swap ? new int[] { b, a } : new int[] { a, b });
        }
        return out;
    }

    private static Result match(SaveGame game, RandomSource rng, int round, Club home, Club away, LocalDate day) {
        double sh = strength(game, home);
        double sa = strength(game, away);
        int hg = poisson(rng, Math.max(0.2, GOALS + GAP_GOALS * (sh - sa) / 2 + HOME_EDGE));
        int ag = poisson(rng, Math.max(0.2, GOALS + GAP_GOALS * (sa - sh) / 2));
        WealthBand band = bandOf(game, home);
        int capacity = home.getStadium() != null && home.getStadium().getCapacity() != null
                ? home.getStadium().getCapacity() : band.capacity();
        double share = band.crowd() * (1 + GATE_SPREAD * (2 * rng.nextDouble() - 1));
        int attendance = (int) Math.min(capacity, Math.round(capacity * share));
        BigDecimal pounds = band.price().multiply(BigDecimal.valueOf(attendance)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gate = BookMoney.toBooks(home, pounds, day);

        MatchIncome income = new MatchIncome();
        income.setMatchId(game.getIdAllocator().nextId());
        income.setClubId(home.getId());
        income.setTicketRevenue(gate);
        income.setAttendance(attendance);
        income.setMatchDate(day.atTime(15, 0));
        income.setMatchType(Match.LEAGUE_MATCH);
        home.addMatchIncome(income);
        home.setClubBalance(balanceOf(home).add(gate));
        home.setSeasonIncome(home.getSeasonIncome().add(gate));
        home.setMonthIncome(home.getMonthIncome().add(gate));
        return new Result(round, home.getDataId(), away.getDataId(), hg, ag, attendance, gate);
    }

    /** the week's books: the men's engagements and the staff's wages */
    private static void bookWeek(SaveGame game, Club club, LocalDate day) {
        LocalDateTime at = day.atStartOfDay();
        BigDecimal wages = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (Boolean.TRUE.equals(c.getIsActive()) && c.getWeeklyWage() != null) {
                wages = wages.add(c.getWeeklyWage());
            }
        }
        int staffPence = 0;
        for (String post : StaffPosts.POSTS) {
            Integer pence = game.getTrainerWages().get(TrainerHiring.wageKey(club, post));
            staffPence += pence != null ? pence : 0;
        }
        BigDecimal staff = BigDecimal.valueOf(staffPence).divide(BigDecimal.valueOf(240), 4, RoundingMode.HALF_UP);
        ClubExpenses week = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
        week.setPlayerWages(BookMoney.toBooks(club, wages.setScale(2, RoundingMode.HALF_UP), day));
        week.setStaffWages(BookMoney.toBooks(club, staff.setScale(2, RoundingMode.HALF_UP), day));
        BigDecimal total = week.getPlayerWages().add(week.getStaffWages());
        week.setTotalExpenses(total);
        club.addExpense(week);
        club.setClubBalance(balanceOf(club).subtract(total));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(total));
        club.setMonthExpenditure(club.getMonthExpenditure().add(total));
        FinancialSnapshots.weekly(club, week, at);
    }

    private static BigDecimal balanceOf(Club club) {
        return club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
    }

    private static double strength(SaveGame game, Club club) {
        AiSquad squad = AiSquads.find(game, club.getDataId());
        return squad != null ? AiSquads.strength(squad) : AiSquads.LEVEL;
    }

    private static WealthBand bandOf(SaveGame game, Club club) {
        DetailUpgrade row = DetailMaterialiser.upgradeOf(game, club.getDataId());
        WealthBand band = row != null ? WealthBand.of(row.getWealthBand()) : null;
        return band != null ? band : WealthBand.COMFORTABLE;
    }

    /** Knuth's draw, enough for a handful of goals */
    private static int poisson(RandomSource rng, double mean) {
        double limit = Math.exp(-mean);
        double p = 1;
        int k = 0;
        do {
            k++;
            p *= rng.nextDouble();
        } while (p > limit && k < 20);
        return k - 1;
    }
}
