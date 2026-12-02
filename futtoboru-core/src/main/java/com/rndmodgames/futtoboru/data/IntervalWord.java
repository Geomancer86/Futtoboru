package com.rndmodgames.futtoboru.data;

import java.util.Locale;

/**
 * MATCH-02: the one word to the men at the change of ends, as the captain carries it onto the field for the second
 * half. Each moves the second half's goal expectations of the instant result a little: {@link #ownFactor} on the
 * side's own goals, {@link #againstFactor} on the goals it lets in. "Keep it tight" lowers both, "Go at them" raises
 * both (more goals, more risk), "Steady on" cuts the goals let in a touch, "Say nothing" changes nothing. The sizes
 * are <b>placeholders</b> (D30) until calibration says otherwise.
 */
public enum IntervalWord {

    TIGHT(0.85, 0.85),
    ATTACK(1.20, 1.15),
    STEADY(1.00, 0.95),
    SILENT(1.00, 1.00);

    /** Factor on the side's own second-half goal expectation (placeholder, D30). */
    public final double ownFactor;
    /** Factor on the opponent's second-half goal expectation (placeholder, D30). */
    public final double againstFactor;

    IntervalWord(double ownFactor, double againstFactor) {
        this.ownFactor = ownFactor;
        this.againstFactor = againstFactor;
    }

    /** @return the bundle key of the word's name ({@code interval_word_tight}) */
    public String labelKey() {
        return "interval_word_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the bundle key of the word's tooltip, what it does ({@code interval_tip_tight}) */
    public String tipKey() {
        return "interval_tip_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the word of a saved name, null when unknown or null */
    public static IntervalWord parse(String name) {
        if (name != null) {
            for (IntervalWord w : values()) {
                if (w.name().equals(name)) {
                    return w;
                }
            }
        }
        return null;
    }
}
