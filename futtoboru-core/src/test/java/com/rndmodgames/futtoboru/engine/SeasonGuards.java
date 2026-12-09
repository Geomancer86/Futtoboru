package com.rndmodgames.futtoboru.engine;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.cup.CharityCups;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SOAK-GUARDS: the season invariants the overnight soak caught broken on 4-5 Dec 2026 (Windows Soak #109/#134/#136,
 * DEV #460), one place for the bounds and the counting, shared by {@link SoakTests}, {@code GameplayRun} and
 * {@link SeasonGuardsSeasonTests}:
 * <ul>
 * <li>at most {@link #MAX_INSOLVENT_SHARE} of the clubs in debt on the season's money day (GATE-01, FIX-SOAK3/4);</li>
 * <li>secretary dismissals in a season within {@link #dismissalBound} (DISMISS-CHECK, DISMISS-1891);</li>
 * <li>every cup edition the season started finished with a winner and a runner-up (FIX-SOAK3);</li>
 * <li>every club starts the game within its means ({@code StartingTerms.refitToMeans}, FIX-RED460).</li>
 * </ul>
 * The bounds are the soak's own (placeholder, D30); the checks return what broke so a pure test can read them.
 */
public final class SeasonGuards {

    /** GATE-01 placeholder (D30): the share of clubs that may end a season in debt. */
    public static final double MAX_INSOLVENT_SHARE = 0.5;
    /** DISMISS-CHECK: dismissals of all clubs in a season, the floor of {@link #dismissalBound}. */
    public static final int DISMISSALS_PER_SEASON = 5;
    /** a start wage cut rounds each professional to whole shillings: this much over the means is rounding, not debt */
    public static final int ROUNDING_SHILLINGS_PER_MAN = 1;

    private SeasonGuards() {
    }

    // ------------------------------------------------------------------------------------------------ debt

    /** @return how many clubs may be in debt out of {@code clubs} at {@code share} */
    public static int debtBound(int clubs, double share) {
        return (int) Math.floor(clubs * share + 1e-9);
    }

    /** @return {clubs with a balance, of them in debt} */
    public static int[] debt(Collection<Club> clubs) {
        int counted = 0;
        int inDebt = 0;
        for (Club c : clubs) {
            BigDecimal b = c == null ? null : c.getClubBalance();
            if (b == null) {
                continue;
            }
            counted++;
            if (b.signum() < 0) {
                inDebt++;
            }
        }
        return new int[] { counted, inDebt };
    }

    /** @return null when within {@link #MAX_INSOLVENT_SHARE}, else what broke */
    public static String debtBroken(Collection<Club> clubs, double share) {
        int[] d = debt(clubs);
        int bound = debtBound(d[0], share);
        return d[1] <= bound ? null : d[1] + " of " + d[0] + " clubs in debt (at most " + bound + ", share " + share + ")";
    }

    // ------------------------------------------------------------------------------------------------ dismissals

    /** DISMISS-1891: a fifth of the clubs with a committee, never under {@code floor} (the world grew after 1889). */
    public static int dismissalBound(int committeeClubs, int floor) {
        return Math.max(floor, (committeeClubs + 4) / 5);
    }

    public static int committeeClubs(Collection<Club> clubs) {
        int n = 0;
        for (Club c : clubs) {
            if (c != null && c.getCommittee() != null) {
                n++;
            }
        }
        return n;
    }

    /** every secretary any committee has dismissed so far */
    public static int dismissals(Collection<Club> clubs) {
        int n = 0;
        for (Club c : clubs) {
            if (c != null && c.getCommittee() != null) {
                n += c.getCommittee().getDismissedIds().size();
            }
        }
        return n;
    }

    /** @return null when {@code dismissed} in a season is within the bound for these clubs, else what broke */
    public static String dismissalsBroken(Collection<Club> clubs, int dismissed, int floor) {
        int bound = dismissalBound(committeeClubs(clubs), floor);
        return dismissed <= bound ? null : dismissed + " secretaries dismissed in the season (bound " + bound + ")";
    }

    // ------------------------------------------------------------------------------------------------ cups

    /**
     * CHARITY-01: a charity cup opens in April and runs on past the season's end, so it is held to a winner only
     * once its own last day has passed.
     */
    public static boolean stillRunningCharity(Competition cup, CompetitionEdition edition, LocalDateTime today) {
        return edition.getChampionsId() == null && CharityCups.isCharity(cup) && edition.getEndDate() != null
                && today != null && edition.getEndDate().isAfter(today);
    }

    /**
     * @return the cup editions that started in {@code [from, today]} and have no winner or runner-up (a charity cup
     *         still within its edition excused); empty when all finished
     */
    public static List<String> cupsWithoutWinner(Collection<Competition> cups, LocalDateTime from,
            LocalDateTime today) {
        List<String> broken = new ArrayList<>();
        for (Competition cup : cups) {
            if (cup == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                LocalDateTime start = e.getStartDate();
                if (start == null || start.isBefore(from) || start.isAfter(today)
                        || stillRunningCharity(cup, e, today)) {
                    continue;
                }
                if (e.getChampionsId() == null || e.getRunnersUpId() == null) {
                    broken.add(cup.getName() + " " + start.toLocalDate() + ": "
                            + (e.getChampionsId() == null ? "no winner" : "no runner-up"));
                }
            }
        }
        return broken;
    }

    /** @return the cup editions that started in {@code [from, today]} (the season had at least one) */
    public static int cupsStarted(Collection<Competition> cups, LocalDateTime from, LocalDateTime today) {
        int n = 0;
        for (Competition cup : cups) {
            if (cup == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                LocalDateTime start = e.getStartDate();
                if (start != null && !start.isBefore(from) && !start.isAfter(today)) {
                    n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ means

    /**
     * The start rule ({@code StartingTerms.cutToMeans}): a weekly bill within the means, or over them only by the
     * shilling rounding of each professional's cut, or with every professional already at the lowest wage a cut
     * leaves ({@code StartingTerms.MIN_WAGE_SHILLINGS}).
     */
    public static boolean withinMeans(BigDecimal bill, BigDecimal means, int professionals, int abovePayFloor) {
        if (means == null || bill == null || abovePayFloor == 0) {
            return true;
        }
        BigDecimal slack = ContractBand.ofShillings(ROUNDING_SHILLINGS_PER_MAN * professionals);
        return bill.compareTo(means.add(slack)) <= 0;
    }

    /** @return null when the club's playing-season bill is within {@code means}, else what broke */
    public static String overMeans(Club club, BigDecimal means) {
        if (club == null || means == null) {
            return null;
        }
        int pros = 0;
        int above = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || c.isAmateur() || !Boolean.TRUE.equals(c.getIsActive()) || c.getWeeklyWage() == null
                    || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            pros++;
            if (ContractBand.shillings(c.getWeeklyWage()) > StartingTerms.MIN_WAGE_SHILLINGS) {
                above++;
            }
        }
        BigDecimal bill = ContractTerms.wageBill(club, false);
        return withinMeans(bill, means, pros, above) ? null
                : club.getName() + ": a bill of " + bill + " a week on means of " + means + " (" + pros
                        + " professionals)";
    }

    /** FIX-RED460: every club of a new game within the means of today's season ({@code StartingTerms.meansOf}). */
    public static List<String> clubsOverMeans(SaveGame g) {
        List<String> broken = new ArrayList<>();
        int season = ContractCalendar.seasonOf(g.getGameDate().toLocalDate());
        for (Club club : g.getAllClubs()) {
            if (club == null || club.getPlayerContracts() == null) {
                continue;
            }
            String why = overMeans(club, StartingTerms.meansOf(g, club, season));
            if (why != null) {
                broken.add(why);
            }
        }
        return broken;
    }
}
