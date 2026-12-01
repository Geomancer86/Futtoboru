package com.rndmodgames.futtoboru.engine;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BUG-01: why "Continue to next event" stopped. {@code letter} is the letter that stopped it (a reply wanted or an
 * important item), else null.
 */
public record AutoAdvanceStop(Kind kind, Message letter) {

    public enum Kind {
        /** a mandatory draw is waiting */
        DRAW,
        /** the player's club plays today */
        MATCH_DAY,
        /** a new letter needs an answer */
        REPLY_NEEDED,
        /** a new urgent or mandatory letter, a job offer or an answered application */
        IMPORTANT,
        /** the player pressed Stop */
        PLAYER,
        /** the run reached its day cap */
        DAY_CAP
    }

    public static AutoAdvanceStop of(Kind kind) {
        return new AutoAdvanceStop(kind, null);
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
        case MATCH_DAY:
            return "continue_stop_match_day";
        case REPLY_NEEDED:
            return replyBy() != null ? "continue_stop_reply_by" : "continue_stop_reply";
        case IMPORTANT:
            return "continue_stop_important";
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
        return LanguageModLoader.format(key(), date, title);
    }
}
