package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * START65-13: "the laws of the season", one line per rule, built from what {@link EraRules} returns for the start date
 * (never hard-coded text). It speaks only for an era with substitutes (1958 on); in 1888 the list is empty, so the New
 * Game card shows no line and no letter is sent.
 */
public final class SeasonLaws {

    public static final String MESSAGE_TYPE = "SEASON_LAWS";

    private SeasonLaws() {
    }

    /** The rule lines for England's League, the default reading for a card. */
    public static List<String> lines(LocalDate date) {
        return lines(date, "england");
    }

    /** The rule lines in force on {@code date} for the country's League; empty when the era has no substitutes. */
    public static List<String> lines(LocalDate date, String country) {
        List<String> out = new ArrayList<>();
        if (date == null) {
            return out;
        }
        date = lawsDay(date, country);
        String league = "england".equals(country) ? "football-league" : null;
        EraProfile.Resolved era = EraRules.at(date, country, league);
        String reason = era.has("rules.substituteReason") ? era.getString("rules.substituteReason") : "NONE";
        if ("NONE".equals(reason)) {
            return out;
        }
        int subs = era.getInt("rules.maxSubstitutes");
        out.add(subs <= 0 ? LanguageModLoader.getValue("laws_subs_none")
                : LanguageModLoader.format(substituteKey(reason), Integer.toString(subs)));
        out.add(LanguageModLoader.format("laws_points", Integer.toString(era.getInt("league.pointsWin")),
                Integer.toString(era.getInt("league.pointsDraw")),
                LanguageModLoader.getValue(era.getString("league.tieBreak").endsWith("DIFFERENCE")
                        ? "laws_tiebreak_goal_difference" : "laws_tiebreak_goal_average")));
        out.add(LanguageModLoader.format("laws_offside", Integer.toString(era.getInt("rules.offsideOpponents"))));
        int wage = era.getInt("league.maxWagePerWeek");
        out.add(wage > 0 ? LanguageModLoader.format("laws_wage_cap", Integer.toString(wage))
                : LanguageModLoader.getValue("laws_wage_none"));
        String deadline = era.has("league.transferDeadline") ? era.getString("league.transferDeadline") : "";
        if (!deadline.isEmpty()) {
            out.add(LanguageModLoader.format("laws_deadline", deadlineText(deadline)));
        }
        TieRules cupFinal = "england".equals(country) ? TieRules.at(date, "football-league-cup", "F") : null;
        if (cupFinal != null && cupFinal.legs() == 2) {
            out.add(LanguageModLoader.getValue("laws_cup_final_two_legs"));
        }
        return out;
    }

    /**
     * START65-14: the day the season's laws are read on: its League opening day when {@code date} falls before it. A
     * career starts on 1 April (the season being prepared), but a rule of the season takes effect on its first match
     * day (the 1965 substitute on 21 August), so the start's card and letter list what the season will be played under.
     */
    static LocalDate lawsDay(LocalDate date, String country) {
        LocalDate opening = null;
        try {
            // ARG65-09: the country's own season (Argentina's 1965 is the calendar year, opening 18 April)
            int year = country != null ? SeasonCalendar.startYearOf(date, country)
                    : SeasonCalendar.defaultStartYearOf(date);
            SeasonCalendar calendar = country != null ? SeasonCalendar.forSeason(year, country)
                    : SeasonCalendar.forSeason(year);
            opening = calendar != null ? calendar.leagueOpening() : null;
        } catch (RuntimeException e) {
            opening = null; // no calendar for the country: the start day itself
        }
        return opening != null && date.isBefore(opening) ? opening : date;
    }

    private static String substituteKey(String reason) {
        switch (reason) {
        case "GOALKEEPER_INJURY":
            return "laws_subs_goalkeeper_injury";
        case "ANY":
            return "laws_subs_any";
        default:
            return "laws_subs_injury";
        }
    }

    /** "1965-66" for the season a date opens. */
    public static String seasonLabel(LocalDate date) {
        return Season.label(SeasonCalendar.defaultStartYearOf(date));
    }

    /** ARG65-09: the season label in the country's own calendar ("1965" for Argentina's calendar-year season). */
    public static String seasonLabel(LocalDate date, String country) {
        if (country == null) {
            return seasonLabel(date);
        }
        try {
            return SeasonCalendar.forDate(date, country).label();
        } catch (RuntimeException e) {
            return seasonLabel(date); // no calendar for the country: England's reading
        }
    }

    /** The day-1 letter, or null when the era has no laws to list (1888). */
    public static Message letter(LocalDateTime start, String country) {
        if (start == null) {
            return null;
        }
        List<String> lines = lines(start.toLocalDate(), country);
        if (lines.isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder(LanguageModLoader.getValue("msg_laws_intro"));
        for (String line : lines) {
            text.append("\n- ").append(line);
        }
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MESSAGE_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("msg_laws_title", seasonLabel(start.toLocalDate(), country)));
        m.setPlainTextMessage(text.toString());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** ENGREV-03: "03-17" read as "17 March" (the era's own month-day string, never shown raw) */
    public static String deadlineText(String monthDay) {
        try {
            return com.rndmodgames.localization.GameFormat.formatter("date_monthday_pattern", "d MMMM")
                    .format(java.time.MonthDay.parse("--" + monthDay));
        } catch (java.time.format.DateTimeParseException e) {
            return monthDay;
        }
    }
}
