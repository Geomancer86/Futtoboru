package com.rndmodgames.futtoboru.menu.topmenu;

import com.rndmodgames.futtoboru.engine.ContinueProgress.Snapshot;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CT-01: the busy bar's line for what a Continue is doing now, from the progress sink's snapshot: the day's matches
 * ("Simulating 11 First Division matches (4/11)"), else the day being played; the estimate (when the target is known)
 * follows as a percentage. Empty before the first post (the caller then shows "Working...").
 */
final class ContinueLine {

    private ContinueLine() {
    }

    static String of(Snapshot s) {
        String line;
        if (s.planned() > 0) {
            line = s.competition() == null || s.competition().isEmpty()
                    ? LanguageModLoader.format("continue_sim_all", s.planned(), s.done())
                    : LanguageModLoader.format("continue_sim", s.competitionPlanned(), s.competition(),
                            s.competitionDone());
        } else if (s.day() != null) {
            line = LanguageModLoader.format("continue_day", s.day());
        } else {
            return "";
        }
        double estimate = s.estimate();
        return estimate < 0 ? line : LanguageModLoader.format("continue_pct", line, Math.round(estimate * 100));
    }
}
