package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Group;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC65-11: the tactics book in the words of its era. From the modern sheet on ({@link TacticEra#modernSheet}: the
 * 1958-70 shapes offered, England 1958-59 placeholder until RP-40) every text key of the book (group, setting, step
 * label, what it does, its counter) reads its {@code _modern} variant when the language has one ("Midfield" for the
 * wing halves, "Long ball" for long passing and rushes); before that the 1888 words, unchanged.
 *
 * <p>Which settings and steps the sheet shows: a setting with a {@code fromSeason} only from that season (the
 * full-backs' Stay / Overlap from 1958); a step whose gate belongs to the other book is hidden (no greyed "Catenaccio"
 * in 1888, no greyed "Rush the keeper: always" in 1965), unless it is the one the tactic holds or the anachronism world
 * option is on. Steps gated inside the book stay shown and greyed with their reason, as before. Pure but for the
 * language lookup.
 */
public final class TacticWords {

    /** The suffix of a key's modern-book variant. */
    public static final String MODERN = "_modern";

    /** placeholder (D30, until RP-40): a gate on or after this season start belongs to the modern book. */
    public static int modernFrom() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.on(null, null).getInt("league.modernBookFromSeason");
    }

    private TacticWords() {
    }

    /** True when the sheet of {@code season} in {@code country} (null: unknown) is the modern book. */
    public static boolean modern(int season, String country) {
        return TacticEra.modernSheet(season, country);
    }

    /** The key to read for {@code key}: its modern variant when {@code modern} and the language has it. */
    public static String key(String key, boolean modern) {
        return key(key, modern, LanguageModLoader::hasValue);
    }

    /** {@link #key(String, boolean)} against {@code has} (tests: a bundle file). */
    public static String key(String key, boolean modern, Predicate<String> has) {
        if (modern && key != null && has.test(key + MODERN)) {
            return key + MODERN;
        }
        return key;
    }

    /** The text of {@code key} in the book's words. */
    public static String text(String key, boolean modern) {
        return LanguageModLoader.getValue(key(key, modern));
    }

    /**
     * True when the sheet of {@code season} shows {@code setting}: no {@code fromSeason}, or on or after it, or the
     * anachronism option, or the tactic holds a non-default step there ({@code held}).
     */
    public static boolean shown(Setting setting, int season, boolean anachronism, boolean held) {
        return setting.fromSeason() == null || season >= setting.fromSeason() || anachronism || held;
    }

    /**
     * True when the sheet shows {@code step}: it is the step the tactic holds, the anachronism option is on, or its gate
     * belongs to this book (a modern-only step, first season {@link #modernFrom} or later, in the modern book; an
     * old-only step, last season before it, in the old one; an ungated step in both).
     */
    public static boolean shown(Step step, boolean modern, String country, boolean anachronism, boolean held) {
        if (held || anachronism) {
            return true;
        }
        Integer from = step.fromSeason(country);
        boolean modernOnly = from != null && from >= modernFrom();
        boolean oldOnly = step.untilSeason() != null && step.untilSeason() < modernFrom();
        return modern ? !oldOnly : !modernOnly;
    }

    /**
     * Every text key the plain sheet of {@code season} in {@code country} can show (no anachronism option, a tactic of
     * defaults): group labels, then per shown setting its label and per shown step its label, what it does and its
     * counter, then every place note's label and what it does, each resolved by
     * {@link #key(String, boolean, Predicate)}. The guard reads them ({@code
     * PeriodWordsGuardTest}).
     */
    public static List<String> shownKeys(TacticCatalogue catalogue, int season, String country,
            Predicate<String> has) {
        boolean modern = modern(season, country);
        Set<String> out = new LinkedHashSet<>();
        for (Group g : catalogue.groups()) {
            out.add(key(g.labelKey(), modern, has));
        }
        for (Setting s : catalogue.settings()) {
            if (!shown(s, season, false, false)) {
                continue;
            }
            out.add(key(s.labelKey(), modern, has));
            for (Step st : s.steps()) {
                if (!shown(st, modern, country, false, st.id().equals(s.defaultId()))) {
                    continue;
                }
                out.add(key(st.labelKey(), modern, has));
                out.add(key(st.doesKey(), modern, has));
                out.add(key(st.counterKey(), modern, has));
            }
        }
        for (TacticCatalogue.PlaceNote n : catalogue.placeNotes()) {
            out.add(key(n.labelKey(), modern, has));
            out.add(key(n.doesKey(), modern, has));
        }
        return new ArrayList<>(out);
    }
}
