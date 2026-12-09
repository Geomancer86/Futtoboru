package com.rndmodgames.futtoboru.engine.temporal;

import java.util.Map;

/** C2-15: lets tests outside this package save and restore the installed calendars (package-private there). */
public final class CalendarRulesTestAccess {

    private CalendarRulesTestAccess() {
    }

    public static Map<Integer, CalendarRules> installed() {
        return CalendarRules.installed();
    }

    public static Map<String, Map<Integer, CalendarRules>> installedCountries() {
        return CalendarRules.installedCountries();
    }
}
