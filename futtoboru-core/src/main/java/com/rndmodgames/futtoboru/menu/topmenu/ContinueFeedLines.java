package com.rndmodgames.futtoboru.menu.topmenu;

import com.rndmodgames.futtoboru.engine.ContinueProgress.Entry;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** CT-02: the words of the Continue ticker: the target line and one line per feed entry (language keys, data as given). */
final class ContinueFeedLines {

    private ContinueFeedLines() {
    }

    /** "To Sat 20 Mar: First Division, Everton (H)", or "To the next event" when no fixture is known. */
    static String target(HomeDashboard.Fixture next) {
        if (next == null) {
            return LanguageModLoader.getValue("continue_target_none");
        }
        String opponent = next.opponent() != null ? next.opponent() : LanguageModLoader.getValue("dashboard_opponent_tbd");
        String home = LanguageModLoader.getValue(next.home() ? "topbar_home" : "topbar_away");
        String competition = next.competition() == null || next.competition().isEmpty()
                ? LanguageModLoader.getValue("continue_target_friendly") : next.competition();
        return LanguageModLoader.format("continue_target",
                GameFormat.date(next.date(), "topbar_date_pattern"), competition, opponent, home);
    }

    /** One feed line. */
    static String of(Entry e) {
        switch (e.kind()) {
        case DAY:
            return e.day() == null ? "" : GameFormat.date(e.day(), "topbar_date_pattern");
        case PLANNED:
            return e.competition() == null || e.competition().isEmpty()
                    ? LanguageModLoader.format("continue_feed_planned_all", e.count())
                    : LanguageModLoader.format("continue_feed_planned", e.count(), e.competition());
        case RESULT:
            String line = LanguageModLoader.format("continue_feed_result", e.home(), e.homeGoals(), e.awayGoals(),
                    e.away());
            return e.competition() == null || e.competition().isEmpty() ? line
                    : LanguageModLoader.format("continue_feed_result_in", line, e.competition());
        case INJURY:
            return LanguageModLoader.format("continue_feed_injury", e.count());
        case MESSAGES:
            return LanguageModLoader.format("continue_feed_messages", e.count());
        case TRANSFER:
            return e.text() == null || e.text().isEmpty()
                    ? LanguageModLoader.format("continue_feed_transfers", e.count())
                    : LanguageModLoader.format("continue_feed_transfer", e.text());
        default:
            return "";
        }
    }
}
