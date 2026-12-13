package com.rndmodgames.futtoboru.tables.main;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * UXP-09: the one thing the secretary should do first today, chosen by priority. It is the top item of the desk
 * ({@link DeskData#of}: a team sheet that cannot be played, then what is due today or tomorrow, then the rest by day),
 * or, when nothing awaits an answer, "continue to the next day". Read only, no UI code, so it is tested headless.
 */
public final class HomePrimary {

    /** what the primary button does */
    public enum Action {
        /** answer a letter (Inbox, the letter selected) */
        LETTER,
        /** fix or fill the team sheet (Squad) */
        SQUAD,
        /** decide the retained list */
        RETAINED_LIST,
        /** an offer awaiting a man's answer (Shortlist) */
        SHORTLIST,
        /** nothing is pending: the next day */
        CONTINUE
    }

    /** @param item the desk item it is about (null for CONTINUE) */
    public record Primary(Action action, DeskData.Item item) {
        /** the screen the button lands on, or null for CONTINUE (it advances the day) */
        public GameScreenId screen() {
            switch (action) {
            case LETTER:
                return GameScreenId.INBOX;
            case SQUAD:
                return GameScreenId.MAIN_SQUAD;
            case RETAINED_LIST:
                return GameScreenId.RETAINED_LIST;
            case SHORTLIST:
                return GameScreenId.SHORTLIST;
            default:
                return null;
            }
        }
    }

    private HomePrimary() {
    }

    /** @param items the desk, most pressing first (as {@link DeskData#of} returns it) */
    public static Primary of(List<DeskData.Item> items) {
        if (items == null || items.isEmpty()) {
            return new Primary(Action.CONTINUE, null);
        }
        DeskData.Item top = items.get(0);
        switch (top.kind()) {
        case LETTER:
            return new Primary(Action.LETTER, top);
        case SHEET_UNAVAILABLE:
        case SHEET_EMPTY:
            return new Primary(Action.SQUAD, top);
        case RETAINED_LIST:
            return new Primary(Action.RETAINED_LIST, top);
        default:
            return new Primary(Action.SHORTLIST, top);
        }
    }

    /** the word for a place in a table of {@code clubs}: a bundle key of the "uxp09_place_*" family */
    public static String placeKey(int position, int clubs) {
        if (clubs <= 1 || position <= 0) {
            return "uxp09_place_unknown";
        }
        if (position == 1) {
            return "uxp09_place_top";
        }
        if (position == clubs) {
            return "uxp09_place_bottom";
        }
        double share = (position - 1) / (double) (clubs - 1);
        return share <= 0.34 ? "uxp09_place_upper" : share >= 0.66 ? "uxp09_place_lower" : "uxp09_place_middle";
    }

    /** the day after {@code today} */
    public static LocalDate nextDay(LocalDate today) {
        return today == null ? null : today.plusDays(1);
    }
}
