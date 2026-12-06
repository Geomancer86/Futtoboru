package com.rndmodgames.futtoboru.engine.foreign;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/**
 * W65-05 (D73): the manifest of AI background leagues, {@code foreign/leagues.json} (WORLD_1965 §5.3). One entry per
 * league: its id, country, CSV resource, calendar, first year and detail level (a LEAGUE_DETAIL word; today every
 * entry runs at Scores).
 * <p>
 * W65-08 (D73): an entry also carries the rules of its generated seasons ({@link Rules}): opening day and round day,
 * points for a win and a draw, and the tie-break below points. Each key is optional; an absent one takes the
 * calendar's default, and an absent calendar takes the country's ({@code countries.json} {@code calendar}, else CY).
 * Seasons are keyed by their start year: an AM/SJ season "1965" is 1965-66, a CY season "1966" is 1966, so a 1965
 * world runs England 1965-66 and Argentina 1966 side by side.
 */
public final class ForeignLeagueManifest {

    /** The manifest the game reads. */
    public static final String RESOURCE = "foreign/leagues.json";

    /** The calendar-year code (spring to autumn north, Mar/Apr-Dec south). */
    public static final String CY = "CY";
    /** Aug-May, keyed by the start year. */
    public static final String AM = "AM";
    /** Sep-Jun, keyed by the start year. */
    public static final String SJ = "SJ";

    private static List<Entry> main;
    /** countries.json calendars by country id, read on first need */
    private static Map<String, String> countryCalendars;

    private ForeignLeagueManifest() {
    }

    /**
     * One league of the manifest.
     *
     * @param id        the competition's data id
     * @param country   the country's data id
     * @param resource  the classpath resource of its seasons (no leading slash)
     * @param calendar  AM (autumn-spring), SJ or CY (calendar year)
     * @param firstYear the first season it runs in the background
     * @param detail    the LEAGUE_DETAIL level, read by {@link Detail#parse} (Scores when absent or unknown)
     * @param textKey   the language key of its name
     * @param rules     W65-08: the rules of its generated seasons
     */
    public record Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
            String textKey, Rules rules) {

        /** an entry on its calendar's default rules */
        public Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
                String textKey) {
            this(id, country, resource, calendar, firstYear, detail, textKey, Rules.defaults(calendar));
        }

        /** @return true when a season runs across the new year (AM, SJ); it is keyed by the year it starts */
        public boolean spansYears() {
            return !CY.equals(calendar);
        }

        /** @return the season's label: {@code 1965-66} for an AM/SJ season starting in 1965, {@code 1966} for CY */
        public String seasonLabel(int year) {
            return spansYears() ? year + "-" + String.format("%02d", (year + 1) % 100) : String.valueOf(year);
        }
    }

    /**
     * W65-08: the rules of a league's generated seasons (WORLD_1965 5.3).
     *
     * @param openMonth  the month of the opening rule
     * @param openDay    its day; the season opens on the first {@code roundDay} on or after it
     * @param roundDay   the weekday of every round
     * @param pointsWin  points for a win
     * @param pointsDraw points for a draw
     * @param tieBreak   below points: {@link #GOAL_AVERAGE} or {@link #GOAL_DIFFERENCE}
     */
    public record Rules(int openMonth, int openDay, DayOfWeek roundDay, int pointsWin, int pointsDraw, String tieBreak) {

        public static final String GOAL_AVERAGE = "goal-average";
        public static final String GOAL_DIFFERENCE = "goal-difference";

        /**
         * The calendar's default (dates {@code placeholder}, D30): CY opens on the Sunday on or after 23 April (ARG-AI's
         * rule, so Argentina's seasons do not move), AM on the Sunday on or after 20 August, SJ on or after
         * 1 September; 2 points a win, 1 a draw, goal average.
         */
        public static Rules defaults(String calendar) {
            if (AM.equals(calendar)) {
                return new Rules(8, 20, DayOfWeek.SUNDAY, 2, 1, GOAL_AVERAGE);
            }
            if (SJ.equals(calendar)) {
                return new Rules(9, 1, DayOfWeek.SUNDAY, 2, 1, GOAL_AVERAGE);
            }
            return new Rules(4, 23, DayOfWeek.SUNDAY, 2, 1, GOAL_AVERAGE);
        }

        /** @return the first round day of the season starting in {@code year} */
        public LocalDate opening(int year) {
            return LocalDate.of(year, openMonth, openDay).with(TemporalAdjusters.nextOrSame(roundDay));
        }

        /** @return the points of a record of wins and draws */
        public int points(int won, int drawn) {
            return pointsWin * won + pointsDraw * drawn;
        }

        /** @return true when goal difference, not goal average, splits clubs level on points */
        public boolean goalDifference() {
            return GOAL_DIFFERENCE.equals(tieBreak);
        }
    }

    /** @return the game's manifest, read once */
    public static synchronized List<Entry> entries() {
        if (main == null) {
            main = load(RESOURCE);
        }
        return main;
    }

    /** @return the entry of a league id in the game's manifest, or null */
    public static Entry entry(String id) {
        return find(entries(), id);
    }

    /** @return the entry of {@code id} in {@code list}, or null */
    public static Entry find(List<Entry> list, String id) {
        for (Entry e : list) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }

    /** @return the entries of a manifest resource (empty, logged, when it is missing or unreadable) */
    public static List<Entry> load(String resource) {
        List<Entry> out = new ArrayList<>();
        try (InputStream in = ForeignLeagueManifest.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "no " + resource);
                return List.of();
            }
            JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (JsonValue r = root.child; r != null; r = r.next) {
                String country = r.getString("country");
                String word = r.getString("detail", null);
                Detail detail = word == null ? Detail.SCORES : Detail.parse(word);
                if (detail == null) {
                    Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "unknown detail '" + word + "' in " + resource);
                    detail = Detail.SCORES;
                }
                String calendar = r.getString("calendar", null);
                if (calendar == null) {
                    calendar = countryCalendar(country);
                }
                out.add(new Entry(r.getString("id"), country, r.getString("resource"), calendar, r.getInt("firstYear"),
                        detail, r.getString("textKey", "foreign_" + country + "_name"), rules(r, calendar, resource)));
            }
        } catch (IOException | RuntimeException e) {
            Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "cannot read " + resource + ": " + e);
            return List.of();
        }
        return Collections.unmodifiableList(out);
    }

    /** @return the rules of an entry: its own keys over its calendar's default */
    static Rules rules(JsonValue r, String calendar, String resource) {
        Rules d = Rules.defaults(calendar);
        int month = d.openMonth();
        int day = d.openDay();
        DayOfWeek weekday = d.roundDay();
        JsonValue opening = r.get("opening");
        if (opening != null) {
            month = opening.getInt("month", month);
            day = opening.getInt("day", day);
            String w = opening.getString("weekday", null);
            if (w != null) {
                weekday = DayOfWeek.valueOf(w);
            }
        }
        int win = d.pointsWin();
        int draw = d.pointsDraw();
        JsonValue points = r.get("points");
        if (points != null) {
            win = points.getInt("win", win);
            draw = points.getInt("draw", draw);
        }
        String tieBreak = r.getString("tieBreak", d.tieBreak());
        if (!Rules.GOAL_AVERAGE.equals(tieBreak) && !Rules.GOAL_DIFFERENCE.equals(tieBreak)) {
            Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "unknown tieBreak '" + tieBreak + "' in " + resource);
            tieBreak = d.tieBreak();
        }
        return new Rules(month, day, weekday, win, draw, tieBreak);
    }

    /** @return the {@code calendar} of a country in {@code gamedata/core/countries.json}, else CY */
    static synchronized String countryCalendar(String country) {
        if (countryCalendars == null) {
            countryCalendars = new HashMap<>();
            try (InputStream in = ForeignLeagueManifest.class.getClassLoader()
                    .getResourceAsStream("gamedata/core/countries.json")) {
                if (in != null) {
                    JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (JsonValue c = root.child; c != null; c = c.next) {
                        String cal = c.getString("calendar", null);
                        if (cal != null) {
                            countryCalendars.put(c.getString("id", ""), cal);
                        }
                    }
                }
            } catch (IOException | RuntimeException e) {
                Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "cannot read countries.json: " + e);
            }
        }
        return countryCalendars.getOrDefault(country, CY);
    }
}
