package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.Locale;
import java.util.Objects;

/**
 * TAC-05 (Tactics Core §6): one line of the captain's book, a situation and what the captain does when it comes: "if
 * we are behind after the hour, go to the chasing plan". The secretary writes it before the match; the armband captain
 * carries it out at the next moment the era allows (1888: a new shape or passing game only at the break, an order at a
 * dead ball), sooner or later by his leadership, and a captain short of football sense may misread it
 * ({@code engine.tactics.CaptainsBooks}). Plain values only: saved with the team sheet.
 */
public class BookTrigger implements Serializable {

    private static final long serialVersionUID = 6203519977425133107L;

    /** The situation. Never reorder or rename: the names are in saves. */
    public enum When {
        /** Behind on the score from minute N. */
        BEHIND_AFTER(true),
        /** Two or more behind from minute N. */
        BEHIND_BY_TWO_AFTER(true),
        /** Ahead from minute N. */
        AHEAD_AFTER(true),
        /** Two or more ahead from minute N. */
        AHEAD_BY_TWO_AFTER(true),
        /** Level at the change of ends. */
        LEVEL_AT_HALF(false),
        /** Ahead at the change of ends. */
        AHEAD_AT_HALF(false),
        /** Behind at the change of ends. */
        BEHIND_AT_HALF(false),
        /** Playing the second half against the wind. */
        AGAINST_WIND(false),
        /** A heavy (muddy) ground. */
        HEAVY_GROUND(false),
        /** A frozen ground. */
        FROZEN_GROUND(false),
        /** A man hurt or gone off. */
        MAN_HURT(false),
        /** TAC-14: the other side's most dangerous man has scored or had two shots (a man to mark). */
        DANGER_MAN_UNMARKED(false);

        private final boolean minute;

        When(boolean minute) {
            this.minute = minute;
        }

        /** True when the situation has a minute ("after N'"). */
        public boolean hasMinute() {
            return minute;
        }

        /** True for a situation read at the change of ends (the score then, or the wind of the second half). */
        public boolean atHalf() {
            return this == LEVEL_AT_HALF || this == AHEAD_AT_HALF || this == BEHIND_AT_HALF || this == AGAINST_WIND;
        }

        /** {@code tac_book_when_behind_after} */
        public String labelKey() {
            return "tac_book_when_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** What the captain does. Never reorder or rename: the names are in saves. */
    public enum Then {
        /** Go over to the book's chasing plan (with no plan chosen: throw men forward). */
        CHASING,
        /** Go over to the book's holding plan (with no plan chosen: keep it tight). */
        HOLDING,
        /** Change one setting to one step ({@link #getSetting()} / {@link #getStep()}), an order of the day. */
        STEP,
        /** A man hurt: keep him on, send him to the wing, or play short ({@link #getHurtCall()}, MATCH-03). */
        HURT_CALL;

        /** {@code tac_book_then_chasing} */
        public String labelKey() {
            return "tac_book_then_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** The default minute of a situation "after N'". */
    public static final int DEFAULT_MINUTE = 60;

    private When when;
    /** For a situation with a minute: from this minute (on 90). */
    private int minute;
    private Then then;
    /** For {@link Then#STEP}: the catalogue setting and step. */
    private String setting;
    private String step;
    /** For {@link Then#HURT_CALL}: what is done with the hurt man. */
    private HurtCall hurtCall;

    public BookTrigger() {
    }

    public BookTrigger(When when, int minute, Then then) {
        this.when = when;
        this.minute = minute;
        this.then = then;
    }

    /** A trigger that switches to a plan. */
    public static BookTrigger plan(When when, int minute, Then then) {
        return new BookTrigger(when, minute, then);
    }

    /** A trigger that orders one step ({@code setting:step}). */
    public static BookTrigger step(When when, int minute, String setting, String step) {
        BookTrigger t = new BookTrigger(when, minute, Then.STEP);
        t.setting = setting;
        t.step = step;
        return t;
    }

    /** A trigger for a hurt man. */
    public static BookTrigger hurt(HurtCall call) {
        BookTrigger t = new BookTrigger(When.MAN_HURT, 0, Then.HURT_CALL);
        t.hurtCall = call;
        return t;
    }

    public BookTrigger copy() {
        BookTrigger c = new BookTrigger(when, minute, then);
        c.setting = setting;
        c.step = step;
        c.hurtCall = hurtCall;
        return c;
    }

    /** True when the trigger can be carried out: a situation, an action, and what the action needs. */
    public boolean isValid() {
        if (when == null || then == null) {
            return false;
        }
        return switch (then) {
            case STEP -> setting != null && step != null;
            case HURT_CALL -> hurtCall != null && when == When.MAN_HURT;
            default -> true;
        };
    }

    public When getWhen() {
        return when;
    }

    public int getMinute() {
        return when != null && when.hasMinute() ? Math.max(0, Math.min(90, minute)) : 0;
    }

    public Then getThen() {
        return then;
    }

    public String getSetting() {
        return setting;
    }

    public String getStep() {
        return step;
    }

    public HurtCall getHurtCall() {
        return hurtCall;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BookTrigger t)) {
            return false;
        }
        return when == t.when && getMinute() == t.getMinute() && then == t.then && Objects.equals(setting, t.setting)
                && Objects.equals(step, t.step) && hurtCall == t.hurtCall;
    }

    @Override
    public int hashCode() {
        return Objects.hash(when, getMinute(), then, setting, step, hurtCall);
    }

    @Override
    public String toString() {
        return when + (when != null && when.hasMinute() ? " " + getMinute() + "'" : "") + " -> " + then
                + (then == Then.STEP ? " " + setting + ":" + step : then == Then.HURT_CALL ? " " + hurtCall : "");
    }
}
