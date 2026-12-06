package com.rndmodgames.futtoboru.engine.grounds;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.Climate;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.Log;

/**
 * ECO-14 (D73, docs/design/ECONOMY_1965.md section 4 "Floodlit income"): floodlights as a ground work
 * ({@link GroundWorks#FLOODLIGHTS}). The work is offered only once the club's country allows matches under lights (era
 * parameter {@code league.floodlitMatches}: the FA's cup ties from Sep 1955, the League from Feb 1956); before it the
 * proposal says why. A lit ground may hold weekday evening friendlies (kick-off {@link #EVENING_HOUR}:30), and each
 * floodlit night at home brings the club a share of the gate on top ({@link #NIGHT_SHARE}, a one-off income tagged
 * {@link #TAG}). The rule is the same for every club (D31): AI clubs put the work by {@link GroundWorks#aiMonthly} and
 * their weekday friendlies are lit by {@link #kickOff}. Cost and share are placeholders (D30).
 */
public final class Floodlights {

    /** the evening kick-off hour of a floodlit match (19:30) */
    public static final int EVENING_HOUR = 19;
    public static final int EVENING_MINUTE = 30;
    /** a floodlit night at home brings this share of the gate on top (placeholder, D30: the midweek gate under lights) */
    public static final double NIGHT_SHARE = 0.3;
    /** the expense-history tag of a floodlit night's income */
    public static final String TAG = "FLOODLIT";
    /** what the lights are worth to a ground of this many people: the four cuts of the five words (placeholder) */
    public static final double[] VALUE_CUTS = { 8000, 15000, 25000, 35000 };

    private Floodlights() {
    }

    /** True when the club's country allows competitive matches under lights on {@code day} (any of its competitions). */
    public static boolean allowed(Club club, LocalDate day) {
        if (day == null) {
            return false;
        }
        String country = Climate.countryOf(club);
        return PostwarRules.floodlitMatches(EraRules.at(day, country != null ? country : "england", null));
    }

    /** True when the club's ground has its floodlights up. */
    public static boolean lit(Club club) {
        return GroundWorks.built(club, GroundWorks.FLOODLIGHTS);
    }

    /** True for Monday to Friday: the days a match would be played in the evening. */
    static boolean weekday(LocalDate day) {
        return day != null && day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    /** True when {@code home} may hold a midweek evening match on {@code day}: a weekday, lights up and allowed. */
    public static boolean midweekEvening(Club home, LocalDate day) {
        return weekday(day) && lit(home) && allowed(home, day);
    }

    /** The kick-off of a friendly at {@code home} on {@code day}: 19:30 under lights midweek, else the afternoon. */
    public static LocalDateTime kickOff(Club home, LocalDate day) {
        return midweekEvening(home, day) ? day.atTime(EVENING_HOUR, EVENING_MINUTE)
                : day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0);
    }

    /** True when {@code match} is a friendly played at night at {@code home}'s lit ground. */
    public static boolean floodlitFriendly(Match match, Club home) {
        if (match == null || match.getMatchDateTime() == null || !FriendlyArranger.isFriendly(match)) {
            return false;
        }
        LocalDateTime when = match.getMatchDateTime();
        return when.getHour() >= EVENING_HOUR - 1 && lit(home) && allowed(home, when.toLocalDate());
    }

    /** The engine pounds a floodlit night brings on top of a gate of {@code revenue} (0 for none). */
    public static BigDecimal nightIncome(BigDecimal revenue) {
        if (revenue == null || revenue.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return revenue.multiply(BigDecimal.valueOf(NIGHT_SHARE)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Books a floodlit friendly's night income for the home club, once (the caller books each friendly once:
     * {@code FriendlyGuarantee.book}).
     *
     * @return the engine pounds booked, zero when the match was no floodlit night
     */
    public static BigDecimal bookNight(Match match, Club home) {
        if (!floodlitFriendly(match, home)) {
            return BigDecimal.ZERO;
        }
        BigDecimal income = nightIncome(match.getMatchRevenue());
        if (income.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        Shortlists.receive(home, income, match.getMatchDateTime(), TAG);
        Log.info(Log.ENGINE_SCHEDULING, "Floodlights", home.getName() + " take " + income
                + " more for the floodlit friendly " + match.getId());
        return income;
    }

    /** What the club's floodlit nights brought in its own money since {@code from}. */
    public static BigDecimal nightsSince(Club club, LocalDateTime from) {
        BigDecimal sum = BigDecimal.ZERO;
        if (club == null || club.getExpensesHistory() == null) {
            return sum;
        }
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && TAG.equals(e.getTag()) && e.getPeriodStart() != null
                    && (from == null || !e.getPeriodStart().isBefore(from)) && e.getOtherIncome() != null) {
                sum = sum.add(e.getOtherIncome());
            }
        }
        return sum;
    }

    /** The band (1..5) of what lights are worth to the club's ground (its capacity): the word and stars of the proposal. */
    public static int valueBand(Club club) {
        Integer cap = club != null && club.getStadium() != null ? club.getStadium().getCapacity() : null;
        return cap == null ? 0 : com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(cap, VALUE_CUTS);
    }

    /** The bundle key of the lights' worth word, or the "not known" word. */
    public static String valueKey(Club club) {
        int band = valueBand(club);
        return band == 0 ? "ground_not_known" : "floodlit_value_" + band;
    }
}
