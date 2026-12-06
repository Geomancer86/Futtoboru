package com.rndmodgames.futtoboru.history;

import java.util.List;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ELECT-92 (producer, 5 Dec 2026): in a Historical world the League's annual meeting that forms the Second Division
 * elects the clubs history elected. This reads who sat in each division the season after (the season pack's First and
 * Second Division editions, e.g. {@code football-league-1892-93} and {@code football-league-second-1892-93}): the only
 * reader of those reference lists for play, kept in {@code history/} (D17, LOAD-02: Living History and Sandbox never
 * call it; the save's own vote decides there).
 */
public final class HistoricalElections {

    /** The data ids of the clubs in each division in the season starting in a year (empty lists when not in the data). */
    public record Divisions(List<String> first, List<String> second) {
        public boolean isEmpty() {
            return first.isEmpty() && second.isEmpty();
        }
    }

    private HistoricalElections() {
    }

    /** The edition id of a competition's season starting in {@code year} ("football-league-1892-93"). */
    static String editionId(String competition, int year) {
        return competition + "-" + year + "-" + String.format("%02d", (year + 1) % 100);
    }

    /** @return the clubs history put in the First and Second Divisions for the season starting in {@code year} */
    public static Divisions of(GameData data, int year) {
        return new Divisions(members(data, editionId("football-league", year)),
                members(data, editionId("football-league-second", year)));
    }

    private static List<String> members(GameData data, String editionId) {
        DataRecord e = data == null ? null : data.get(GameData.EDITION, editionId);
        return e == null ? List.of() : List.copyOf(e.refs("participants"));
    }
}
