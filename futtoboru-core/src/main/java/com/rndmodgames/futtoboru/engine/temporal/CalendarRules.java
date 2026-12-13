package com.rndmodgames.futtoboru.engine.temporal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.MonthDay;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonValue;

/**
 * P2-14 (D30 A9): the rules of a season's calendar as data, read from the optional {@code calendar} block of
 * {@code seasons/<season>/season.json} (format in docs/DATA_MODEL.md, checked by {@code tools/data/validate.py} and
 * {@code GameData}). {@link SeasonCalendar} turns them into dates for one season.
 *
 * <p>A season without a calendar keeps the rules of the latest earlier season that has one (the same rules one year
 * on); before any, the code defaults {@link #DEFAULTS}, which are the 1888-89 rules (P2-11). The real 1888-89
 * fixture dates are never read here (D17): these are rules, the schedule is generated from them.
 */
public final class CalendarRules {

    /** A date of a season: the first {@code weekday} on or after a month-day, or the last one on or before it. */
    public static final class DayRule {
        final MonthDay anchor;
        final boolean onOrAfter;
        final DayOfWeek weekday;
        /** ARG67R-03: a league's regular match day when it is not the opening's weekday (null: the same weekday) */
        final DayOfWeek matchWeekday;

        public DayRule(MonthDay anchor, boolean onOrAfter, DayOfWeek weekday) {
            this(anchor, onOrAfter, weekday, null);
        }

        DayRule(MonthDay anchor, boolean onOrAfter, DayOfWeek weekday, DayOfWeek matchWeekday) {
            this.anchor = anchor;
            this.onOrAfter = onOrAfter;
            this.weekday = weekday;
            this.matchWeekday = matchWeekday;
        }

        /** The date in the season starting in {@code startYear} (July to December that year, else the next). */
        public LocalDate in(int startYear) {
            return in(startYear, false);
        }

        /** MC-03: the date in the season of {@code startYear}; an inverted (calendar-year) season has every month in that year. */
        public LocalDate in(int startYear, boolean inverted) {
            LocalDate day = anchor.atYear(inverted ? startYear : yearOf(anchor.getMonth(), startYear));
            return day.with(onOrAfter ? TemporalAdjusters.nextOrSame(weekday) : TemporalAdjusters.previousOrSame(weekday));
        }

        @Override
        public String toString() {
            return weekday + (onOrAfter ? " on or after " : " on or before ") + anchor;
        }
    }

    /** The calendar of one cup competition. */
    public static final class Cup {
        final String competition;
        final DayRule opens;
        final DayRule firstDraw;
        final boolean openDraw;
        final int drawDaysAfterRound;
        final DayRule finalDay;
        final MonthDay properFrom;
        final int daysBetweenRounds;
        final DayOfWeek earlyRoundsOn;
        final int maxEarlyRounds;
        /** START65-10: the proper rounds' own days (month-days, earliest first); empty = fortnightly back from the final */
        final List<MonthDay> roundDays;
        /** START65-11: a groups stage's match days (the Scottish League Cup's sections), earliest first */
        final List<MonthDay> groupDays;
        /** START65-11: first leg, second leg, first leg, second leg...: the two-legged rounds' own second-leg days */
        final List<MonthDay> legPairs;
        /**
         * LC65-SF: first-leg days of a round's ties that differ from the round's own day. Each day that is not a round day
         * belongs to the latest round day before it; that round's ties take [round day, extra days...] in bracket order
         */
        final List<MonthDay> tieDays;
        /** LAWS-65: where the round days come from, and how sure (read after construction from the data) */
        String roundDaysSource;
        String roundDaysConfidence;

        Cup(String competition, DayRule opens, DayRule firstDraw, boolean openDraw, int drawDaysAfterRound,
                DayRule finalDay, MonthDay properFrom, int daysBetweenRounds, DayOfWeek earlyRoundsOn,
                int maxEarlyRounds) {
            this(competition, opens, firstDraw, openDraw, drawDaysAfterRound, finalDay, properFrom, daysBetweenRounds,
                    earlyRoundsOn, maxEarlyRounds, List.of());
        }

        Cup(String competition, DayRule opens, DayRule firstDraw, boolean openDraw, int drawDaysAfterRound,
                DayRule finalDay, MonthDay properFrom, int daysBetweenRounds, DayOfWeek earlyRoundsOn,
                int maxEarlyRounds, List<MonthDay> roundDays) {
            this(competition, opens, firstDraw, openDraw, drawDaysAfterRound, finalDay, properFrom, daysBetweenRounds,
                    earlyRoundsOn, maxEarlyRounds, roundDays, List.of(), List.of());
        }

        Cup(String competition, DayRule opens, DayRule firstDraw, boolean openDraw, int drawDaysAfterRound,
                DayRule finalDay, MonthDay properFrom, int daysBetweenRounds, DayOfWeek earlyRoundsOn,
                int maxEarlyRounds, List<MonthDay> roundDays, List<MonthDay> groupDays, List<MonthDay> legPairs) {
            this(competition, opens, firstDraw, openDraw, drawDaysAfterRound, finalDay, properFrom, daysBetweenRounds,
                    earlyRoundsOn, maxEarlyRounds, roundDays, groupDays, legPairs, List.of());
        }

        Cup(String competition, DayRule opens, DayRule firstDraw, boolean openDraw, int drawDaysAfterRound,
                DayRule finalDay, MonthDay properFrom, int daysBetweenRounds, DayOfWeek earlyRoundsOn,
                int maxEarlyRounds, List<MonthDay> roundDays, List<MonthDay> groupDays, List<MonthDay> legPairs,
                List<MonthDay> tieDays) {
            this.tieDays = List.copyOf(tieDays);
            this.groupDays = List.copyOf(groupDays);
            this.legPairs = List.copyOf(legPairs);
            this.roundDays = List.copyOf(roundDays);
            this.competition = competition;
            this.opens = opens;
            this.firstDraw = firstDraw;
            this.openDraw = openDraw;
            this.drawDaysAfterRound = drawDaysAfterRound;
            this.finalDay = finalDay;
            this.properFrom = properFrom;
            this.daysBetweenRounds = daysBetweenRounds;
            this.earlyRoundsOn = earlyRoundsOn;
            this.maxEarlyRounds = maxEarlyRounds;
        }

        public String getCompetition() {
            return competition;
        }

        /** LAWS-65: the source (a URL or file) the data gives for the cup's round days; null when it names none */
        public String getRoundDaysSource() {
            return roundDaysSource;
        }

        /** LAWS-65: how sure the data is of the round days (verified, unverified, placeholder); null when unsaid */
        public String getRoundDaysConfidence() {
            return roundDaysConfidence;
        }

        /** LAWS-65: the first round's month-day when the season names its rounds' days, else null */
        public MonthDay firstRoundDay() {
            return roundDays.isEmpty() ? null : roundDays.get(0);
        }

        /** Each round drawn after the round before is decided (true), or paired by the first draw's bracket */
        public boolean isOpenDraw() {
            return openDraw;
        }

        public int getDrawDaysAfterRound() {
            return drawDaysAfterRound;
        }
    }

    /** A date from this month on belongs to the season that starts in its year */
    static final Month SEASON_TURNS = Month.APRIL;

    /**
     * A date rule's month-day from this month on falls in the season's first year, before it in the next: the
     * league opens in September 1888 and closes in April 1889, the cup opens in October 1888, is drawn in January
     * and ends in March 1889.
     */
    static final Month RULES_YEAR_TURNS = Month.JULY;

    /**
     * The 1888-89 rules (P2-11), for a game without data or a season before any calendar: league Saturdays from 8 Sep
     * to 20 Apr, Wednesdays when they run out, none on Christmas Day; the FA Cup opens with the qualifying rounds in
     * October, its proper rounds are drawn from January (placeholder), fortnightly Saturdays back from the last
     * Saturday of March from February on, extra rounds on Wednesdays (at most 8), each round drawn after the last.
     */
    public static final CalendarRules DEFAULTS;

    /**
     * DC-06w2 (D80): the code's day rules under the core calendar, for a part a calendar block leaves out; its cup has
     * no competition (the cup's id comes from the data). {@link #DEFAULTS} is this with the core calendar read over it.
     */
    static final CalendarRules BASE = new CalendarRules(
            new DayRule(MonthDay.of(Month.SEPTEMBER, 8), true, DayOfWeek.SATURDAY),
            new DayRule(MonthDay.of(Month.APRIL, 20), false, DayOfWeek.SATURDAY),
            DayOfWeek.WEDNESDAY, List.of(MonthDay.of(Month.DECEMBER, 25)),
            List.of(new Cup(null, new DayRule(MonthDay.of(Month.OCTOBER, 1), true, DayOfWeek.SATURDAY),
                    new DayRule(MonthDay.of(Month.JANUARY, 1), true, DayOfWeek.MONDAY), true, 2,
                    new DayRule(MonthDay.of(Month.MARCH, 31), false, DayOfWeek.SATURDAY),
                    MonthDay.of(Month.FEBRUARY, 1), 14, DayOfWeek.WEDNESDAY, 8)));

    /** DC-06w2: the core pack's first season, whose {@code calendar} block is the no-data default ({@link #DEFAULTS}) */
    static final String CORE_CALENDAR = "/gamedata/core/seasons/1888-89/season.json";

    static {
        DEFAULTS = coreDefaults();
    }

    /**
     * DC-06w2 (D80): the classpath core season's calendar read over {@link #BASE} (its cups' ids as the data writes
     * them); {@link #BASE} itself when the file cannot be read. Pure: never builds the database.
     */
    static CalendarRules coreDefaults() {
        try (java.io.InputStream in = CalendarRules.class.getResourceAsStream(CORE_CALENDAR)) {
            JsonValue season = in != null ? new com.badlogic.gdx.utils.JsonReader().parse(in) : null;
            JsonValue calendar = season != null ? season.get("calendar") : null;
            if (calendar == null) {
                return BASE;
            }
            JsonValue cups = calendar.get("cups");
            return read(calendar, i -> cups != null && cups.get(i) != null ? cups.get(i).getString("competition", null)
                    : null, BASE);
        } catch (java.io.IOException | RuntimeException e) {
            return BASE;
        }
    }

    final DayRule leagueOpens;
    final DayRule leagueCloses;
    final DayOfWeek midweek;
    final List<MonthDay> noLeagueOn;
    /** START65-10: days a league must play on whatever the weekly rhythm (holiday and Easter fixtures, a Wednesday opening) */
    final List<MonthDay> leagueExtraDays;
    /** ARG65-06: a winter break, the league plays on no day from {@code breakFrom} to {@code breakTo} inclusive (both null = none) */
    final MonthDay breakFrom;
    final MonthDay breakTo;
    /** MC-03: a calendar-year season (southern hemisphere: Argentina 1891 = Mar to Nov 1891), labelled "1891" */
    final boolean inverted;
    /** MC-03: the month a date starts the next season (April in England; January for an inverted season) */
    final Month seasonTurns;
    /** MC-03: the day the world rolls the season over (1 May in England); in the next calendar year when inverted */
    final MonthDay rollover;
    /** MC-03: the day the country's league is founded on, when its authority does not give it (17 April in 1888) */
    final MonthDay founding;
    /** Competition data id -> its cup calendar, in data order */
    final Map<String, Cup> cups;

    CalendarRules(DayRule leagueOpens, DayRule leagueCloses, DayOfWeek midweek, List<MonthDay> noLeagueOn,
            List<Cup> cupList) {
        this(leagueOpens, leagueCloses, midweek, noLeagueOn, cupList, false, SEASON_TURNS, MonthDay.of(Month.MAY, 1),
                MonthDay.of(Month.APRIL, 17));
    }

    CalendarRules(DayRule leagueOpens, DayRule leagueCloses, DayOfWeek midweek, List<MonthDay> noLeagueOn,
            List<Cup> cupList, boolean inverted, Month seasonTurns, MonthDay rollover, MonthDay founding) {
        this(leagueOpens, leagueCloses, midweek, noLeagueOn, cupList, inverted, seasonTurns, rollover, founding,
                List.of());
    }

    CalendarRules(DayRule leagueOpens, DayRule leagueCloses, DayOfWeek midweek, List<MonthDay> noLeagueOn,
            List<Cup> cupList, boolean inverted, Month seasonTurns, MonthDay rollover, MonthDay founding,
            List<MonthDay> leagueExtraDays) {
        this(leagueOpens, leagueCloses, midweek, noLeagueOn, cupList, inverted, seasonTurns, rollover, founding,
                leagueExtraDays, null, null);
    }

    CalendarRules(DayRule leagueOpens, DayRule leagueCloses, DayOfWeek midweek, List<MonthDay> noLeagueOn,
            List<Cup> cupList, boolean inverted, Month seasonTurns, MonthDay rollover, MonthDay founding,
            List<MonthDay> leagueExtraDays, MonthDay breakFrom, MonthDay breakTo) {
        this.breakFrom = breakFrom;
        this.breakTo = breakTo;
        this.leagueExtraDays = List.copyOf(leagueExtraDays);
        this.inverted = inverted;
        this.seasonTurns = seasonTurns;
        this.rollover = rollover;
        this.founding = founding;
        this.leagueOpens = leagueOpens;
        this.leagueCloses = leagueCloses;
        this.midweek = midweek;
        this.noLeagueOn = Collections.unmodifiableList(new ArrayList<>(noLeagueOn));
        Map<String, Cup> m = new LinkedHashMap<>();
        for (Cup c : cupList) {
            m.put(c.competition, c);
        }
        this.cups = Collections.unmodifiableMap(m);
    }

    /** The cup of a competition (data id), else the season's first cup, else the default FA Cup calendar */
    public Cup cup(String competitionDataId) {
        if (competitionDataId != null && cups.containsKey(competitionDataId)) {
            return cups.get(competitionDataId);
        }
        if (!cups.isEmpty()) {
            return cups.values().iterator().next();
        }
        return DEFAULTS.cups.values().iterator().next();
    }

    /** MC-03: true for a calendar-year season (Argentina 1893), every month in its start year */
    public boolean isInverted() {
        return inverted;
    }

    /** MC-03: the season (start year) a date belongs to under these rules */
    public int seasonOf(LocalDate date) {
        if (inverted) {
            return date.getYear();
        }
        return date.getMonthValue() >= seasonTurns.getValue() ? date.getYear() : date.getYear() - 1;
    }

    /** MC-03: the year a month-day of the season starting in {@code startYear} falls in under these rules */
    int yearIn(Month month, int startYear) {
        return inverted ? startYear : yearOf(month, startYear);
    }

    /** MC-03: the season's label: "1891-92", or "1891" for a calendar-year season */
    public String label(int startYear) {
        return inverted ? String.valueOf(startYear) : com.rndmodgames.futtoboru.data.Season.label(startYear);
    }

    /** MC-03: the day the world rolls the season starting in {@code startYear} over (1 May 1889 for 1888-89) */
    public LocalDate rolloverDay(int startYear) {
        return rollover.atYear(inverted ? startYear + 1 : yearOf(rollover.getMonth(), startYear));
    }

    /** @return the year a date rule's month falls in for the season starting in {@code startYear} (July-June) */
    static int yearOf(Month month, int startYear) {
        return month.getValue() >= RULES_YEAR_TURNS.getValue() ? startYear : startYear + 1;
    }

    // ------------------------------------------------------------------------------------------- registry

    /** Season start year -> its rules, from the game data (DatabaseLoader installs them at load) */
    private static volatile NavigableMap<Integer, CalendarRules> bySeason = new TreeMap<>();

    /** MC-03: country data id -> season start year -> that country's rules (a country without any keeps bySeason) */
    private static volatile Map<String, NavigableMap<Integer, CalendarRules>> byCountry = new LinkedHashMap<>();

    /** Replaces the rules read from the game data (season start year -> rules); an empty map = code defaults. */
    public static void install(Map<Integer, CalendarRules> rules) {
        install(rules, Map.of());
    }

    /** MC-03: the same with the calendars of other countries (country data id -> season start year -> rules). */
    public static void install(Map<Integer, CalendarRules> rules, Map<String, Map<Integer, CalendarRules>> countries) {
        bySeason = new TreeMap<>(rules);
        Map<String, NavigableMap<Integer, CalendarRules>> m = new LinkedHashMap<>();
        for (Map.Entry<String, Map<Integer, CalendarRules>> e : countries.entrySet()) {
            m.put(e.getKey(), new TreeMap<>(e.getValue()));
        }
        byCountry = m;
    }

    /** D80 DC-03a2: the countries whose calendar is the seasons' own {@code calendar} block (England: a shell entry in data) */
    private static volatile java.util.Set<String> baseCountries = java.util.Set.of();

    /** DatabaseLoader: the countries a season record's shell {@code countryCalendars} entry names as the base calendar's */
    public static void installBase(java.util.Set<String> countries) {
        baseCountries = countries == null ? java.util.Set.of() : java.util.Set.copyOf(countries);
    }

    /** D80 DC-03a2: true when the data names this country's calendar as the seasons' base {@code calendar} (England) */
    public static boolean isBase(String countryDataId) {
        return countryDataId != null && baseCountries.contains(countryDataId);
    }

    /** LOAD-02: true when the game data gives the season starting in {@code startYear} a calendar of its own */
    public static boolean declares(int startYear) {
        return bySeason.containsKey(startYear);
    }

    /** The rules installed now (tests restore them after installing their own) */
    static Map<Integer, CalendarRules> installed() {
        return new TreeMap<>(bySeason);
    }

    /** MC-03: the country calendars installed now (tests restore them) */
    static Map<String, Map<Integer, CalendarRules>> installedCountries() {
        Map<String, Map<Integer, CalendarRules>> m = new LinkedHashMap<>();
        byCountry.forEach((k, v) -> m.put(k, new TreeMap<>(v)));
        return m;
    }

    /**
     * MC-03: the rules of a country's season starting in {@code startYear}: the country's own latest calendar from
     * then back; a country with none (or null, England) follows {@link #forSeason(int)}.
     */
    public static CalendarRules forSeason(int startYear, String countryDataId) {
        NavigableMap<Integer, CalendarRules> own = countryDataId == null ? null : byCountry.get(countryDataId);
        Map.Entry<Integer, CalendarRules> e = own == null ? null : own.floorEntry(startYear);
        return e != null ? e.getValue() : forSeason(startYear);
    }

    /**
     * ARG-PLAY-2b: the same, but a season before the country's first calendar takes that first calendar (the season
     * before Argentina's 1893 rolls over on 1 January 1893 too), never England's; a country with none = England's.
     */
    public static CalendarRules forSeasonOrFirst(int startYear, String countryDataId) {
        NavigableMap<Integer, CalendarRules> own = countryDataId == null ? null : byCountry.get(countryDataId);
        if (own == null || own.isEmpty()) {
            return forSeason(startYear);
        }
        Map.Entry<Integer, CalendarRules> e = own.floorEntry(startYear);
        return e != null ? e.getValue() : own.firstEntry().getValue();
    }

    /** MC-03: true when the game data gives this country a calendar of its own */
    public static boolean hasOwn(String countryDataId) {
        return countryDataId != null && byCountry.containsKey(countryDataId);
    }

    /**
     * SCO-CUP: true when one of the country's own calendars lists the cup (Scotland's lists the Scottish Cup; Ireland's
     * lists the FA Cup only to keep its days clear, which is not the FA Cup's country)
     */
    public static boolean countryListsCup(String countryDataId, String competitionDataId) {
        NavigableMap<Integer, CalendarRules> own = countryDataId == null ? null : byCountry.get(countryDataId);
        if (own == null || competitionDataId == null) {
            return false;
        }
        for (CalendarRules r : own.values()) {
            if (r.cups.containsKey(competitionDataId)) {
                return true;
            }
        }
        return false;
    }

    /** The rules of the season starting in {@code startYear}: its own, else the latest earlier season's, else defaults */
    public static CalendarRules forSeason(int startYear) {
        Map.Entry<Integer, CalendarRules> e = bySeason.floorEntry(startYear);
        return e != null ? e.getValue() : DEFAULTS;
    }

    // ------------------------------------------------------------------------------------------- reading

    /**
     * Reads a {@code calendar} block (already checked by GameData). A part the block leaves out keeps the default.
     *
     * @param competitionRef the canonical competition id of {@code cups[i]} (references resolve through aliases)
     */
    public static CalendarRules read(JsonValue calendar, Function<Integer, String> competitionRef) {
        if (calendar == null) {
            return DEFAULTS;
        }
        return read(calendar, competitionRef, DEFAULTS);
    }

    /** {@link #read(JsonValue, Function)} over these defaults (DC-06w2: {@link #BASE} while reading the core calendar) */
    private static CalendarRules read(JsonValue calendar, Function<Integer, String> competitionRef,
            CalendarRules base) {
        DayRule opens = base.leagueOpens;
        DayRule closes = base.leagueCloses;
        DayOfWeek midweek = base.midweek;
        List<MonthDay> noMatch = base.noLeagueOn;
        MonthDay founding = null; // D80 DC-03a2: the league block says it (`founding`); no code date for a data game
        List<MonthDay> extra = new ArrayList<>();
        MonthDay breakFrom = null;
        MonthDay breakTo = null;
        JsonValue league = calendar.get("league");
        if (league != null) {
            if (league.has("founding")) {
                founding = monthDay(league.getString("founding"));
            }
            opens = dayRule(league.get("opens"), opens);
            if (league.has("matchDay")) { // ARG67R-03: the league's regular match day, the opening day kept as sourced
                opens = new DayRule(opens.anchor, opens.onOrAfter, opens.weekday, weekday(league.getString("matchDay"), null));
            }
            closes = dayRule(league.get("closes"), closes);
            midweek = weekday(league.getString("midweek", null), midweek);
            if (league.has("breakFrom") && league.has("breakTo")) {
                breakFrom = monthDay(league.getString("breakFrom"));
                breakTo = monthDay(league.getString("breakTo"));
            }
            for (JsonValue d = league.has("extraDays") ? league.get("extraDays").child : null; d != null; d = d.next) {
                extra.add(monthDay(d.asString()));
            }
            JsonValue days = league.get("noMatchOn");
            if (days != null) {
                noMatch = new ArrayList<>();
                for (JsonValue d = days.child; d != null; d = d.next) {
                    noMatch.add(monthDay(d.asString()));
                }
            }
        }
        List<Cup> cups = new ArrayList<>();
        JsonValue list = calendar.get("cups");
        int i = 0;
        for (JsonValue c = list == null ? null : list.child; c != null; c = c.next, i++) {
            String competition = competitionRef.apply(i);
            if (competition == null) {
                continue; // an unknown competition (reported by GameData)
            }
            Cup d = base.cup(null);
            String early = c.getString("earlyRoundsOn", null);
            Cup made = new Cup(competition, dayRule(c.get("opens"), d.opens), dayRule(c.get("firstDraw"), d.firstDraw),
                    "open-draw".equals(c.getString("laterDraws", "open-draw")),
                    c.getInt("drawDaysAfterRound", d.drawDaysAfterRound), dayRule(c.get("final"), d.finalDay),
                    c.has("properFrom") ? monthDay(c.getString("properFrom")) : d.properFrom,
                    c.getInt("daysBetweenRounds", d.daysBetweenRounds), weekday(early, d.earlyRoundsOn),
                    c.getInt("maxEarlyRounds", d.maxEarlyRounds), monthDays(c.get("roundDays")),
                    monthDays(c.get("groupDays")), monthDays(c.get("legPairs")), monthDays(c.get("tieDays")));
            made.roundDaysSource = c.getString("roundDaysSource", null);
            made.roundDaysConfidence = c.getString("roundDaysConfidence", null);
            cups.add(made);
        }
        if (list == null) {
            cups.addAll(base.cups.values());
        }
        boolean inverted = calendar.getBoolean("inverted", false);
        Month turns = calendar.has("seasonTurns") ? Month.of(monthDay(calendar.getString("seasonTurns")).getMonthValue())
                : inverted ? Month.JANUARY : base.seasonTurns;
        MonthDay rollover = calendar.has("rollover") ? monthDay(calendar.getString("rollover")) : base.rollover;
        return new CalendarRules(opens, closes, midweek, noMatch, cups, inverted, turns, rollover, founding, extra, breakFrom,
                breakTo);
    }

    private static List<MonthDay> monthDays(JsonValue list) {
        List<MonthDay> out = new ArrayList<>();
        for (JsonValue d = list == null ? null : list.child; d != null; d = d.next) {
            out.add(monthDay(d.asString()));
        }
        return out;
    }

    private static DayRule dayRule(JsonValue v, DayRule def) {
        if (v == null) {
            return def;
        }
        boolean after = v.has("onOrAfter");
        return new DayRule(monthDay(v.getString(after ? "onOrAfter" : "onOrBefore")), after,
                weekday(v.getString("weekday", null), def.weekday));
    }

    private static DayOfWeek weekday(String name, DayOfWeek def) {
        return name == null ? def : DayOfWeek.valueOf(name.toUpperCase(Locale.ROOT));
    }

    private static MonthDay monthDay(String mmdd) {
        return MonthDay.of(Integer.parseInt(mmdd.substring(0, 2)), Integer.parseInt(mmdd.substring(3)));
    }
}
