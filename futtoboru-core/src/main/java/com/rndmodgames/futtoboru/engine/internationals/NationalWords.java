package com.rndmodgames.futtoboru.engine.internationals;

import com.rndmodgames.localization.LanguageModLoader;

/** NAT66C-07: caps and goals in words with their singular ("1 goal in 1 cap"), for every table and profile line. */
public final class NationalWords {

    private NationalWords() {
    }

    public static String caps(int n) {
        return LanguageModLoader.format(n == 1 ? "nat66c_caps_one" : "nat66c_caps_n", n);
    }

    public static String goals(int n) {
        return LanguageModLoader.format(n == 1 ? "nat66c_goals_one" : "nat66c_goals_n", n);
    }

    /** "5 caps, 1 goal" */
    public static String capsAndGoals(int caps, int goals) {
        return LanguageModLoader.format("nat66c_caps_goals", caps(caps), goals(goals));
    }

    /** "1 goal in 1 cap" */
    public static String goalsInCaps(int goals, int caps) {
        return LanguageModLoader.format("nat66c_goals_in_caps", goals(goals), caps(caps));
    }
}
