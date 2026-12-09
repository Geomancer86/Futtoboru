package com.rndmodgames.futtoboru.engine;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BUG-01: why "Continue to next event" stopped. {@code letter} is the letter that stopped it (a reply wanted or an
 * important item), else null.
 */
public record AutoAdvanceStop(Kind kind, Message letter, LocalDate day) {

    public enum Kind {
        /** a mandatory draw is waiting */
        DRAW,
        /** FIX-SUCCESSION-CHOICE: the player's man is going; the choice of his successor waits */
        SUCCESSION,
        /** the player's club plays today */
        MATCH_DAY,
        /** POL-26b: the day before the player's match, his team sheet for it is not picked or confirmed */
        SHEET_UNPICKED,
        /** NAT-19: the player's international is today */
        NATIONAL_MATCH,
        /** NAT-19: the day before the player's international, his XI is not named */
        NATIONAL_SHEET,
        /** a new letter needs an answer */
        REPLY_NEEDED,
        /** a new urgent or mandatory letter, a job offer or an answered application */
        IMPORTANT,
        /** the player pressed Stop */
        PLAYER,
        /** the run reached its day cap */
        DAY_CAP
    }

    public AutoAdvanceStop(Kind kind, Message letter) {
        this(kind, letter, null);
    }

    public static AutoAdvanceStop of(Kind kind) {
        return new AutoAdvanceStop(kind, null, null);
    }

    /** POL-26: the player's match day {@code day}: "Stopped: Saturday's match, your side plays today". */
    public static AutoAdvanceStop matchDay(LocalDate day) {
        return new AutoAdvanceStop(Kind.MATCH_DAY, null, day);
    }

    /** POL-26b: the team sheet of the match on {@code day} is not picked: "Stopped: Saturday's team sheet is not picked". */
    public static AutoAdvanceStop sheetUnpicked(LocalDate day) {
        return new AutoAdvanceStop(Kind.SHEET_UNPICKED, null, day);
    }

    /** NAT-19: the player's international on {@code day}. */
    public static AutoAdvanceStop nationalMatch(LocalDate day) {
        return new AutoAdvanceStop(Kind.NATIONAL_MATCH, null, day);
    }

    /** NAT-19: the XI of the international on {@code day} is not named. */
    public static AutoAdvanceStop nationalSheet(LocalDate day) {
        return new AutoAdvanceStop(Kind.NATIONAL_SHEET, null, day);
    }

    /** POL-26: who wrote the letter (the person's name), or null. */
    public String from() {
        return letter != null && letter.getRemitent() != null && letter.getRemitent().getName() != null
                && !letter.getRemitent().getName().isBlank() ? letter.getRemitent().getName() : null;
    }

    /** The reply-by day of the letter, or null. */
    public LocalDate replyBy() {
        return letter != null && letter.getReplyBy() != null ? letter.getReplyBy().toLocalDate() : null;
    }

    /** The bundle key of the toast ({@code continue_stop_*}). */
    public String key() {
        switch (kind) {
        case DRAW:
            return "continue_stop_draw";
        case SUCCESSION:
            return "continue_stop_succession";
        case MATCH_DAY:
            return day != null ? "continue_stop_match_day_on" : "continue_stop_match_day";
        case SHEET_UNPICKED:
            return day != null ? "continue_stop_sheet_on" : "continue_stop_sheet";
        case NATIONAL_MATCH:
            return day != null ? "continue_stop_nat_match_on" : "continue_stop_nat_match";
        case NATIONAL_SHEET:
            return day != null ? "continue_stop_nat_sheet_on" : "continue_stop_nat_sheet";
        case REPLY_NEEDED:
            if (from() != null) {
                return replyBy() != null ? "continue_stop_reply_from_by" : "continue_stop_reply_from";
            }
            return replyBy() != null ? "continue_stop_reply_by" : "continue_stop_reply";
        case IMPORTANT:
            if (letter != null && "JOB_OFFER".equals(letter.getMessageType())) {
                return "continue_stop_job_offer";
            }
            return from() != null ? "continue_stop_important_from" : "continue_stop_important";
        case PLAYER:
            return "continue_stop_player";
        default:
            return "continue_stop_day_cap";
        }
    }

    /** The toast's words: "Stopped: a letter needs your answer by 14 May" ({0} the date, {1} the letter's title). */
    public String text() {
        String date = replyBy() != null ? GameFormat.mediumDate(replyBy()) : "";
        String title = letter != null && letter.getTitle() != null ? letter.getTitle() : "";
        String from = from() != null ? from() : "";
        String weekday = day != null
                ? day.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, GameFormat.locale()) : "";
        return LanguageModLoader.format(key(), date, title, from, weekday);
    }

    /** POL-26: true when the stop line has an item to open: the letter, or the match day or draw screen. */
    public boolean opensSomething() {
        return letter != null || kind == Kind.MATCH_DAY || kind == Kind.SHEET_UNPICKED || kind == Kind.NATIONAL_MATCH
                || kind == Kind.NATIONAL_SHEET || kind == Kind.DRAW || kind == Kind.SUCCESSION;
    }
}
