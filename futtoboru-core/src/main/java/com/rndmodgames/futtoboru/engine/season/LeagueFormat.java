package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeParseException;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-NAC67-H (D85, D80): a league's dated season format as its competition record's {@code stages} data: a
 * {@code groups} block of the season ({@code groups} zones, {@code legs} 1 or 2, sourced {@code opens}/{@code closes}
 * as MM-DD) says how many zones the division plays, once or home and away, and the days its rounds fall in. Nothing
 * here names a country, a league or a year (the data does); a league whose competition has no such block plays as
 * before (one double round robin over the calendar's season).
 */
public final class LeagueFormat {

    /** the format of one season: zones (1: one table), legs, and the sourced days (null where the data has none) */
    public record Stage(int groups, int legs, LocalDate opens, LocalDate closes) {
        /** the format of a league with no block: one table, home and away, the calendar's days */
        public static final Stage NONE = new Stage(1, 2, null, null);

        public boolean zones() {
            return groups >= 2;
        }
    }

    private LeagueFormat() {
    }

    /** the stage of {@code competition} for the season starting in {@code year} (the game's data) */
    public static Stage of(String competition, int year) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return of(db != null ? db.getGameData() : null, competition, year);
    }

    /** the year's LAST {@code groups} block of the competition's {@code stages}, else {@link Stage#NONE} */
    public static Stage of(GameData data, String competition, int year) {
        DataRecord c = data != null && competition != null ? data.get(GameData.COMPETITION, competition) : null;
        JsonValue blocks = c != null ? c.raw("stages") : null;
        Stage out = Stage.NONE;
        for (JsonValue b = blocks != null ? blocks.child : null; b != null; b = b.next) {
            if (!"groups".equals(b.getString("kind", null)) || year < seasonYear(b.getString("from", null), Integer.MIN_VALUE)
                    || year > seasonYear(b.getString("until", null), Integer.MAX_VALUE)) {
                continue;
            }
            out = new Stage(Math.max(1, b.getInt("groups", 1)), b.getInt("legs", 2) == 1 ? 1 : 2,
                    day(b.getString("opens", null), year), day(b.getString("closes", null), year));
        }
        return out;
    }

    /**
     * PACK-ARG67Z: the last day of a season whose dated format prints one ({@code closes}, e.g. Primera B 1968 ended
     * 14 July), else {@code calendarEnd} (the country calendar's league end); a season is never closed before it opens.
     */
    public static java.time.LocalDateTime endOf(String competition, int year, java.time.LocalDateTime start,
            java.time.LocalDateTime calendarEnd) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return endOf(db != null ? db.getGameData() : null, competition, year, start, calendarEnd);
    }

    /** as {@link #endOf(String, int, java.time.LocalDateTime, java.time.LocalDateTime)}, on the given game data */
    public static java.time.LocalDateTime endOf(GameData data, String competition, int year,
            java.time.LocalDateTime start, java.time.LocalDateTime calendarEnd) {
        Stage stage = of(data, competition, year);
        if (stage.closes() == null || start != null && !stage.closes().isAfter(start.toLocalDate())) {
            return calendarEnd;
        }
        return stage.closes().atTime(23, 0);
    }

    private static LocalDate day(String monthDay, int year) {
        try {
            return monthDay == null ? null : MonthDay.parse("--" + monthDay).atYear(year);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static int seasonYear(String key, int none) {
        try {
            return key != null && key.length() >= 4 ? Integer.parseInt(key.substring(0, 4)) : none;
        } catch (NumberFormatException e) {
            return none;
        }
    }
}
