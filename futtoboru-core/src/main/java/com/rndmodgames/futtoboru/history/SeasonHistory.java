package com.rndmodgames.futtoboru.history;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * GD-PACK (VAL-03): a season's real outcomes from {@code seasons/<id>/history.json} (record kind {@code season_history}):
 * final tables, champions, the cup final, AGM votes, points {@code adjustment}s, test matches.
 *
 * <p><b>Reference data only (decision D17).</b> For the history screens and calibration tests; never to schedule,
 * script or decide a match the player plays. {@code ReferenceDataGuardTest} fails when code outside the
 * {@code history} package reads {@code season_history} or this class.
 *
 * @param id the record id, e.g. {@code history-league-table-1892-93-first}
 * @param kind agm, election, re-election, vote, adjustment or other
 * @param date {@code YYYY[-MM[-DD]]} or null
 * @param clubs canonical club ids it names (an adjustment: exactly one)
 * @param summary the text
 * @param confidence the grade
 * @param edition an adjustment's edition data id, else null
 * @param points an adjustment's signed points, else 0
 */
public record SeasonHistory(String id, String kind, String date, List<String> clubs, String summary,
        String confidence, String edition, int points) {

    /** @return the season's history records in file order (empty when the season has no {@code history.json}) */
    public static List<SeasonHistory> of(GameData data, String season) {
        List<SeasonHistory> out = new ArrayList<>();
        for (DataRecord r : data.records("season_history", season)) {
            Integer pts = r.integer("points");
            out.add(new SeasonHistory(r.str("id"), r.str("kind"), r.str("date"), r.refs("clubs"), r.str("summary"),
                    r.str("confidence"), r.str("edition"), pts == null ? 0 : pts));
        }
        return out;
    }

    /** @return the points adjustments of a season for one edition, signed (e.g. Sunderland -2 in 1890-91) */
    public static List<SeasonHistory> adjustments(GameData data, String season, String edition) {
        List<SeasonHistory> out = new ArrayList<>();
        for (SeasonHistory h : of(data, season)) {
            if ("adjustment".equals(h.kind()) && edition.equalsIgnoreCase(h.edition())) {
                out.add(h);
            }
        }
        return out;
    }

    /** @return the test matches between the divisions (record ids {@code history-test-match-*}) */
    public static List<SeasonHistory> testMatches(GameData data, String season) {
        List<SeasonHistory> out = new ArrayList<>();
        for (SeasonHistory h : of(data, season)) {
            if (h.id() != null && h.id().startsWith("history-test-match-")) {
                out.add(h);
            }
        }
        return out;
    }
}
