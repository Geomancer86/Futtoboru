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
 * <p>
 * W65-09 (D73): an entry may carry {@code relegation: {mode: swap, count, pool}} ({@link Relegation}): at the end of
 * each season that leads into a generated one, its bottom {@code count} leave and as many seeded picks from the named
 * pool come in. Absent (or {@code closed}) = closed membership, the rule before W65-09.
 * <p>
 * C2-16 (D73): an entry may carry dated {@code depth} blocks ({@link LeagueDepth}); absent = a digest every season.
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
     * @param relegation W65-09: who leaves and who comes in between generated seasons (closed when absent)
     * @param depth     C2-16: the dated depth blocks (empty = a digest every season)
     * @param pyramid   C2-18d: the pyramid level this league is (null = none; its seasons are its own)
     * @param split     ARG67-01: the dated split of its year into two competitions (null = one tournament a year)
     */
    public record Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
            String textKey, Rules rules, Relegation relegation, List<LeagueDepth.Block> depth, Pyramid pyramid,
            ForeignLeagues.Split split) {

        /** an entry in no pyramid */
        public Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
                String textKey, Rules rules, Relegation relegation, List<LeagueDepth.Block> depth) {
            this(id, country, resource, calendar, firstYear, detail, textKey, rules, relegation, depth, null, null);
        }

        /** an entry with no depth blocks (a digest every season) */
        public Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
                String textKey, Rules rules, Relegation relegation) {
            this(id, country, resource, calendar, firstYear, detail, textKey, rules, relegation, List.of());
        }

        /** an entry with closed membership */
        public Entry(String id, String country, String resource, String calendar, int firstYear, Detail detail,
                String textKey, Rules rules) {
            this(id, country, resource, calendar, firstYear, detail, textKey, rules, Relegation.CLOSED_MEMBERSHIP);
        }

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

    /**
     * W65-09: a league's relegation between generated seasons (WORLD_1965 5.1, 5.3; Q9).
     *
     * @param mode  {@link #CLOSED} (the same members every season) or {@link #SWAP}
     * @param count how many leave at the bottom (and come in from the pool) each season; {@code placeholder} (D30),
     *              1 when the manifest names none
     * @param pool  the named second-tier clubs that can come in, in manifest order
     */
    public record Relegation(String mode, int count, List<PoolClub> pool) {

        public static final String CLOSED = "closed";
        public static final String SWAP = "swap";
        /** closed membership: the default */
        public static final Relegation CLOSED_MEMBERSHIP = new Relegation(CLOSED, 0, List.of());

        /** @return true when the bottom clubs swap with the pool (mode swap, a count and a pool) */
        public boolean swaps() {
            return SWAP.equals(mode) && count > 0 && !pool.isEmpty();
        }
    }

    /**
     * W65-09: one club of a relegation pool.
     *
     * @param id   its data id
     * @param name its display name, or null (then the league resource's name, else the id)
     */
    public record PoolClub(String id, String name) {
    }

    /**
     * C2-18d: a league as one level of a pyramid ({@code pyramids.json}); its generated seasons take their members
     * from {@link com.rndmodgames.futtoboru.engine.season.PyramidRollover} over all the levels' tables.
     *
     * @param id     the pyramid's data id
     * @param level  the level (1 = top)
     * @param titles start year to the club that won the title when the printed table's first row did not (a title
     *               decided by a play-off after a final-stage table); empty = the table's first row
     */
    public record Pyramid(String id, int level, Map<Integer, String> titles) {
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
                        detail, r.getString("textKey", "foreign_" + country + "_name"), rules(r, calendar, resource),
                        relegation(r, resource), LeagueDepth.blocks(r.get("depth"), resource), pyramid(r), split(r)));
            }
        } catch (IOException | RuntimeException e) {
            Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "cannot read " + resource + ": " + e);
            return List.of();
        }
        return Collections.unmodifiableList(out);
    }

    /** ARG67-01: @return the {@code split} block of an entry (ER66-06: two competitions a year from a year), or null */
    static ForeignLeagues.Split split(JsonValue r) {
        JsonValue b = r.get("split");
        if (b == null || !b.isObject()) {
            return null;
        }
        JsonValue f = b.get("first");
        JsonValue s = b.get("second");
        return new ForeignLeagues.Split(b.getInt("from"), f.getString("id"), s.getString("id"),
                b.getInt("secondClubs", 0), opening(f), opening(s), f.getString("finalGroundClub", null),
                stages(f, f.getInt("zones", 1)), stages(s, 0));
    }

    /**
     * ARG67-13: a tournament's dated {@code stages} blocks ({@code from}/{@code until} years, a list of stages); with
     * {@code legacyZones} above 1 and no block, the zones of the first tournament's older {@code zones} field.
     */
    private static List<ForeignLeagues.Split.StageBlock> stages(JsonValue t, int legacyZones) {
        List<ForeignLeagues.Split.StageBlock> out = new ArrayList<>();
        JsonValue list = t.get("stages");
        for (JsonValue c = list == null ? null : list.child; c != null; c = c.next) {
            int from = Integer.parseInt(c.getString("from"));
            List<ForeignLeagues.Split.Stage> stages = new ArrayList<>();
            for (JsonValue st = c.get("stages") == null ? null : c.get("stages").child; st != null; st = st.next) {
                stages.add(new ForeignLeagues.Split.Stage(st.getString("kind"), st.getInt("zones", 0),
                        st.getInt("qualify", 0), st.getInt("clubs", 0), st.getInt("position", 0), st.getInt("legs", 1), members(st.get("members")), strings(st.get("pairs")),
                        st.getString("tie", null), st.getString("venue", null), strings(st.get("days")),
                        strings(st.get("grounds"))));
            }
            out.add(new ForeignLeagues.Split.StageBlock(from, Integer.parseInt(c.getString("until", c.getString("from"))),
                    Collections.unmodifiableList(stages)));
        }
        if (out.isEmpty() && legacyZones >= 1) { // a manifest with only `zones` (no stage list): zones, semis, final
            out.add(new ForeignLeagues.Split.StageBlock(0, 9999, List.of(
                    new ForeignLeagues.Split.Stage(ForeignLeagues.Split.ZONES, legacyZones, 2, 0, 0, 0),
                    new ForeignLeagues.Split.Stage(ForeignLeagues.Split.SEMI_FINALS, 0, 0, 0, 0, 0),
                    new ForeignLeagues.Split.Stage(ForeignLeagues.Split.FINAL, 0, 0, 0, 0, 0))));
        }
        return Collections.unmodifiableList(out);
    }

    /** ARG67-16: a knock-out stage's printed {@code pairs} (empty: none given) */
    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue c = list == null ? null : list.child; c != null; c = c.next) {
            out.add(c.asString());
        }
        return Collections.unmodifiableList(out);
    }

    /** ARG67-15: a zones stage's {@code members}: one list of club data ids per zone (empty: none given) */
    private static List<List<String>> members(JsonValue list) {
        List<List<String>> out = new ArrayList<>();
        for (JsonValue z = list == null ? null : list.child; z != null; z = z.next) {
            List<String> ids = new ArrayList<>();
            for (JsonValue c = z.child; c != null; c = c.next) {
                ids.add(c.asString());
            }
            out.add(Collections.unmodifiableList(ids));
        }
        return Collections.unmodifiableList(out);
    }

    private static ForeignLeagues.Split.Opening opening(JsonValue t) {
        int[] d = monthDay(t.getString("opening"));
        Map<Integer, int[]> printed = new HashMap<>();
        JsonValue list = t.get("openings");
        for (JsonValue c = list == null ? null : list.child; c != null; c = c.next) {
            int from = Integer.parseInt(c.getString("from"));
            int until = Integer.parseInt(c.getString("until", c.getString("from")));
            for (int y = from; y <= until; y++) {
                printed.put(y, monthDay(c.getString("opening")));
            }
        }
        return new ForeignLeagues.Split.Opening(d[0], d[1], Collections.unmodifiableMap(printed));
    }

    private static int[] monthDay(String md) {
        return new int[] { Integer.parseInt(md.substring(0, 2)), Integer.parseInt(md.substring(3, 5)) };
    }

    /** C2-18d: @return the pyramid level of an entry, or null */
    static Pyramid pyramid(JsonValue r) {
        JsonValue p = r.get("pyramid");
        if (p == null || !p.isObject() || p.getString("id", null) == null) {
            return null;
        }
        Map<Integer, String> titles = new HashMap<>();
        JsonValue t = p.get("titles");
        for (JsonValue c = t == null ? null : t.child; c != null; c = c.next) {
            titles.put(Integer.parseInt(c.name), c.asString());
        }
        return new Pyramid(p.getString("id"), p.getInt("level", 1), Collections.unmodifiableMap(titles));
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

    /** W65-09: @return the relegation of an entry; absent, closed or unknown = closed membership */
    static Relegation relegation(JsonValue r, String resource) {
        JsonValue rel = r.get("relegation");
        if (rel == null || !rel.isObject()) {
            return Relegation.CLOSED_MEMBERSHIP;
        }
        String mode = rel.getString("mode", Relegation.CLOSED);
        if (Relegation.CLOSED.equals(mode)) {
            return Relegation.CLOSED_MEMBERSHIP;
        }
        if (!Relegation.SWAP.equals(mode)) {
            Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "unknown relegation mode '" + mode + "' in " + resource);
            return Relegation.CLOSED_MEMBERSHIP;
        }
        List<PoolClub> pool = new ArrayList<>();
        JsonValue p = rel.get("pool");
        for (JsonValue c = p == null ? null : p.child; c != null; c = c.next) {
            PoolClub club = c.isString() ? new PoolClub(c.asString(), null)
                    : new PoolClub(c.getString("id", null), c.getString("name", null));
            if (club.id() == null || club.id().isBlank()) {
                Log.error(Log.DATA_LOADING, "ForeignLeagueManifest", "a relegation pool club with no id in " + resource);
                continue;
            }
            pool.add(club);
        }
        int count = Math.max(0, rel.getInt("count", 1));
        return new Relegation(Relegation.SWAP, count, Collections.unmodifiableList(pool));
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
