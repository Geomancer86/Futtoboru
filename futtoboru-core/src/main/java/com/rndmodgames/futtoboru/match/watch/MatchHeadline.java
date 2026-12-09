package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-UX-7: the headline over the pitch, the last key event (goal, big chance, injury, sending-off) in large type for a
 * few seconds of match time, then faded. Pure model; the view dresses and places it.
 */
final class MatchHeadline {

    static final double HOLD_SECONDS = 4.0;
    static final double FADE_SECONDS = 1.0;

    private String text = "";
    private double startSeconds = Double.NEGATIVE_INFINITY;

    /** the words of an event, or null when it is no headline ({@code surname} is the actor's, null when unknown) */
    static String textOf(MatchEvent e, String surname) {
        String who = surname == null ? "" : surname;
        switch (e.type()) {
            case GOAL:
                return e.ownGoal() ? LanguageModLoader.format("match_headline_own_goal", e.minute())
                        : LanguageModLoader.format("match_headline_goal", who, e.minute());
            case SENDING_OFF:
                return LanguageModLoader.format("match_headline_sending_off", who, e.minute());
            case INJURY:
                return e.severity() >= MatchEvent.PASSENGER
                        ? LanguageModLoader.format("match_headline_injury", who, e.minute()) : null;
            case WOODWORK:
                return LanguageModLoader.format("match_headline_woodwork", e.minute());
            case SAVE:
                return e.bigSave() ? LanguageModLoader.format("match_headline_save", e.minute()) : null;
            default:
                return null;
        }
    }

    /** shows {@code words} from {@code nowSeconds} of match time on (null leaves the line as it is) */
    void show(String words, double nowSeconds) {
        if (words != null) {
            text = words;
            startSeconds = nowSeconds;
        }
    }

    /** 1 while held, falling to 0 over the fade, 0 before and after */
    float alpha(double nowSeconds) {
        double age = nowSeconds - startSeconds;
        if (age < 0 || age >= HOLD_SECONDS + FADE_SECONDS) {
            return 0f;
        }
        return age <= HOLD_SECONDS ? 1f : (float) (1.0 - (age - HOLD_SECONDS) / FADE_SECONDS);
    }

    String text() {
        return text;
    }
}
