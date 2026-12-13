package com.rndmodgames.futtoboru.history;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * Everything the history screens show (U-07), newest season first:
 * <ul>
 * <li>seasons <b>before</b> the game's start season, from the real results (E-00b, reference data, D17);</li>
 * <li>every season played in this game: the league's final table ({@link CompetitionEdition#getFinalStandings()})
 * and the cup's winner and runner-up.</li>
 * </ul>
 * The season the game starts in is never shown from the real results: it is being simulated.
 * Headless: needs no libGDX application.
 */
public final class HistoryProvider {

    private static final Pattern SEASON = Pattern.compile("(\\d{4})-(\\d{2})");
    /** PACK-AR93: a calendar-year season's edition name carries its year alone ("1893 Argentine ... League") */
    private static final Pattern YEAR = Pattern.compile("\\b(\\d{4})\\b(?!-)");

    private HistoryProvider() {
    }

    /** @return the history of a game (null-safe: an empty list when there is no game or data) */
    public static List<HistoryEntry> forGame(SaveGame game, GameData data) {
        if (game == null) {
            return Collections.emptyList();
        }
        List<League> leagues = game.getMainAuthority() != null ? game.getMainAuthority().getLeagues() : null;
        List<Club> clubs = game.getAllClubs();
        Function<Long, String> clubName = id -> {
            if (id == null || clubs == null) {
                return null;
            }
            for (Club c : clubs) {
                if (id.equals(c.getId())) {
                    return c.getName();
                }
            }
            return null;
        };
        List<HistoryEntry> out = build(data, game.getGameStartDate(), game.getGameDate(), leagues, game.getAllCups(),
                clubName);
        // CARRY-89b: a season carried from a save sits in the league competition (the new season's League is founded
        // later or holds only its own edition): its final table is history too, once
        java.util.Set<Object> shown = new java.util.HashSet<>();
        for (League league : safe(leagues)) {
            for (CompetitionEdition ed : safe(league.getEditions())) {
                if (ed != null) {
                    shown.add(editionKey(ed));
                }
            }
        }
        for (Competition competition : safe(game.getAllLeagues())) {
            for (CompetitionEdition ed : safe(competition.getEditions())) {
                if (ed != null && !ed.getFinalStandings().isEmpty() && shown.add(editionKey(ed))) {
                    out.add(playedLeague(competition.getName(), ed, clubName)
                            .located(countryId(competition.getCountryId()), countryNameOf(competition.getCountryId()),
                                    levelOf(competition.getLevel())));
                }
            }
        }
        out = withoutReplayed(out);
        out.sort(Comparator.<HistoryEntry>comparingInt(e -> -e.startYear).thenComparing(e -> e.cup));
        return out;
    }

    /** an edition's id (the same after a save and load), else the object itself */
    private static Object editionKey(CompetitionEdition ed) {
        return ed.getId() != null ? (Object) ed.getId() : ed;
    }

    /**
     * CARRY-89b: a season this career played before its world's start (carried on from a save) is shown as played,
     * not from the real results: a reference entry with a played one of the same season, kind and name goes.
     */
    public static List<HistoryEntry> withoutReplayed(List<HistoryEntry> all) {
        List<HistoryEntry> out = new ArrayList<>();
        for (HistoryEntry e : all) {
            boolean replayed = false;
            if (e.source == HistoryEntry.Source.REFERENCE) {
                for (HistoryEntry p : all) {
                    if (p.source == HistoryEntry.Source.PLAYED && p.cup == e.cup && p.season.equals(e.season)
                            && p.competition != null && p.competition.equalsIgnoreCase(e.competition)) {
                        replayed = true;
                        break;
                    }
                }
            }
            if (!replayed) {
                out.add(e);
            }
        }
        return out;
    }

    /**
     * @param data      the game data (reference results), or null for none
     * @param gameStart the date the game started; reference seasons that start before it are history
     * @param leagues   the game's leagues (their editions' final tables), or null
     * @param cups      the game's cups (their editions' winners), or null
     * @param clubName  club runtime id -> name
     */
    public static List<HistoryEntry> build(GameData data, LocalDateTime gameStart, List<League> leagues,
            List<Competition> cups, Function<Long, String> clubName) {
        return build(data, gameStart, gameStart, leagues, cups, clubName);
    }

    /**
     * PACK-AR93: the same on the career's current date {@code today}: a reference season is history only once it has
     * ended on that date ({@link #seasonOver}), so another country's season still running beside the career (Argentina
     * 1893 in an English 1893-94 career started on 1 April 1893) is not shown as finished.
     */
    public static List<HistoryEntry> build(GameData data, LocalDateTime gameStart, LocalDateTime today,
            List<League> leagues, List<Competition> cups, Function<Long, String> clubName) {
        List<HistoryEntry> out = new ArrayList<>();
        if (data != null) {
            for (String season : ReferenceResults.seasonsWithResults(data)) {
                if (isBeforeStart(ReferenceResults.startDate(data, season), gameStart)
                        && seasonOver(season, today != null ? today : gameStart)) {
                    out.addAll(ReferenceResults.entries(data, season));
                }
            }
            // REV3-11: sourced honours before the start (winner only), where no season of real results covers them
            if (gameStart != null) {
                for (HistoryEntry h : SeasonHonours.entries(data, SeasonCalendar.defaultStartYearOf(gameStart.toLocalDate()))) {
                    boolean covered = false;
                    for (HistoryEntry e : out) {
                        covered |= e.season.equals(h.season) && e.cup == h.cup && e.competition.equalsIgnoreCase(h.competition);
                    }
                    if (!covered) {
                        out.add(h);
                    }
                }
            }
        }
        if (leagues != null) {
            for (League league : leagues) {
                for (CompetitionEdition ed : safe(league.getEditions())) {
                    if (ed != null && !ed.getFinalStandings().isEmpty()) {
                        out.add(playedLeague(league.getName(), ed, clubName).located(leagueCountry(league),
                                leagueCountryName(league), levelOf(league.getLevel())));
                    }
                }
            }
        }
        if (cups != null) {
            for (Competition cup : cups) {
                for (CompetitionEdition ed : safe(cup.getEditions())) {
                    if (ed != null && ed.getChampionsId() != null) {
                        out.add(new HistoryEntry(season(ed), startYear(ed), cup.getName(), true,
                                HistoryEntry.Source.PLAYED, name(clubName, ed.getChampionsId()),
                                name(clubName, ed.getRunnersUpId()), new ArrayList<>(), new ArrayList<>(),
                                countryId(cup.getCountryId()), countryNameOf(cup.getCountryId()), 0));
                    }
                }
            }
        }
        // newest first; in a season the league before the cup; stable for equal keys
        out.sort(Comparator.<HistoryEntry>comparingInt(e -> -e.startYear).thenComparing(e -> e.cup));
        return out;
    }

    private static int levelOf(Integer level) {
        return level == null ? 1 : level;
    }

    private static com.rndmodgames.futtoboru.data.Country countryById(Long id) {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        return id == null || db == null ? null : db.getCountryById(id);
    }

    private static String countryId(Long id) {
        com.rndmodgames.futtoboru.data.Country c = countryById(id);
        return c == null ? null : c.getDataId();
    }

    private static String countryNameOf(Long id) {
        com.rndmodgames.futtoboru.data.Country c = countryById(id);
        return c == null ? null : c.getCommonName();
    }

    private static String leagueCountry(League league) {
        return com.rndmodgames.futtoboru.engine.country.CountryContext.of(league); // DC-02
    }

    private static String leagueCountryName(League league) {
        return league.getCountry() != null ? league.getCountry().getCommonName() : null;
    }

    /** FIX-HISTORY: what the history screen filters on: a country (data id, null = all), a kind and a level */
    public enum Kind {
        ALL, LEAGUE, CUP
    }

    /** @return the entries of the country ({@code country} null = every one), the kind and the league level (0 = any) */
    public static List<HistoryEntry> filter(List<HistoryEntry> all, String country, Kind kind, int tier) {
        List<HistoryEntry> out = new ArrayList<>();
        for (HistoryEntry e : all) {
            if ((country == null || country.equals(e.country)) && (kind == null || kind == Kind.ALL
                    || (kind == Kind.CUP) == e.cup) && (tier <= 0 || (!e.cup && e.tier == tier))) {
                out.add(e);
            }
        }
        return out;
    }

    /** @return the country data ids of the entries, {@code home} first, then by name; entries without one are left out */
    public static List<String> countries(List<HistoryEntry> all, String home) {
        java.util.Map<String, String> names = new java.util.TreeMap<>();
        for (HistoryEntry e : all) {
            if (e.country != null) {
                names.putIfAbsent(e.country, e.countryName != null ? e.countryName : e.country);
            }
        }
        List<String> ids = new ArrayList<>(names.keySet());
        ids.sort(Comparator.<String>comparingInt(id -> id.equals(home) ? 0 : 1)
                .thenComparing(id -> names.get(id).toLowerCase(java.util.Locale.ROOT)));
        return ids;
    }

    /** @return the league levels that occur, ascending */
    public static List<Integer> tiers(List<HistoryEntry> all) {
        java.util.TreeSet<Integer> out = new java.util.TreeSet<>();
        for (HistoryEntry e : all) {
            if (!e.cup && e.tier > 0) {
                out.add(e.tier);
            }
        }
        return new ArrayList<>(out);
    }

    /**
     * @return the entries grouped by country (a LinkedHashMap keyed by data id; "" for no country, last): {@code home}
     *         first, then by name; inside a country the order of {@code all} (newest season first) is kept
     */
    public static java.util.Map<String, List<HistoryEntry>> grouped(List<HistoryEntry> all, String home) {
        java.util.Map<String, List<HistoryEntry>> out = new java.util.LinkedHashMap<>();
        for (String id : countries(all, home)) {
            out.put(id, new ArrayList<>());
        }
        for (HistoryEntry e : all) {
            out.computeIfAbsent(e.country == null ? "" : e.country, k -> new ArrayList<>()).add(e);
        }
        out.values().removeIf(List::isEmpty);
        return out;
    }

    /** @return the entries that have a winner, newest first (the champions and cup winners list) */
    public static List<HistoryEntry> winners(List<HistoryEntry> all) {
        List<HistoryEntry> out = new ArrayList<>();
        for (HistoryEntry e : all) {
            if (e.winner != null) {
                out.add(e);
            }
        }
        return out;
    }

    /**
     * PACK-AR93: true when the reference season {@code season} has ended on {@code today}: a calendar-year season
     * ("1893") at the end of its year (1 January 1894), a split season ("1892-93") at the game's season turn of its
     * second year (1 April 1893, the day an English start season begins). Null today = over (no date to judge by).
     */
    static boolean seasonOver(String season, LocalDateTime today) {
        if (season == null || today == null) {
            return true;
        }
        Matcher split = SEASON.matcher(season);
        java.time.LocalDate end;
        if (split.lookingAt()) {
            end = java.time.LocalDate.of(Integer.parseInt(split.group(1)) + 1, java.time.Month.APRIL, 1);
        } else if (season.matches("\\d{4}")) {
            end = java.time.LocalDate.of(Integer.parseInt(season) + 1, java.time.Month.JANUARY, 1);
        } else {
            return true;
        }
        return !today.toLocalDate().isBefore(end);
    }

    static boolean isBeforeStart(String seasonStart, LocalDateTime gameStart) {
        if (seasonStart == null || gameStart == null) {
            return false;
        }
        try {
            return LocalDateTime.parse(seasonStart).isBefore(gameStart);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static HistoryEntry playedLeague(String leagueName, CompetitionEdition ed, Function<Long, String> clubName) {
        List<HistoryEntry.TableRow> table = new ArrayList<>();
        for (LeagueStandingRow r : ed.getFinalStandings()) {
            table.add(new HistoryEntry.TableRow(n(r.getPosition()), name(clubName, r.getClubId()), n(r.getPlayed()),
                    n(r.getWon()), n(r.getDrawn()), n(r.getLost()), n(r.getGoalsFor()), n(r.getGoalsAgainst()),
                    n(r.getPoints())));
        }
        String winner = ed.getChampionsId() != null ? name(clubName, ed.getChampionsId())
                : table.isEmpty() ? null : table.get(0).club;
        String runnerUp = ed.getRunnersUpId() != null ? name(clubName, ed.getRunnersUpId())
                : table.size() < 2 ? null : table.get(1).club;
        return new HistoryEntry(season(ed), startYear(ed), leagueName, false, HistoryEntry.Source.PLAYED, winner,
                runnerUp, table, new ArrayList<>());
    }

    /** "1888-89" from the edition's name ("Football League 1889-90"), else from its start year (Authorities, U-12) */
    public static String season(CompetitionEdition ed) {
        Matcher m = ed.getName() != null ? SEASON.matcher(ed.getName()) : null;
        if (m != null && m.find()) {
            return m.group();
        }
        Matcher year = ed.getName() != null ? YEAR.matcher(ed.getName()) : null;
        if (year != null && year.find()) {
            return year.group(1); // PACK-AR93: a calendar-year season ("1893")
        }
        int y = startYear(ed);
        return com.rndmodgames.futtoboru.data.Season.shown(y);
    }

    static int startYear(CompetitionEdition ed) {
        Matcher m = ed.getName() != null ? SEASON.matcher(ed.getName()) : null;
        if (m != null && m.find()) {
            return Integer.parseInt(m.group(1));
        }
        Matcher year = ed.getName() != null ? YEAR.matcher(ed.getName()) : null;
        if (year != null && year.find()) {
            return Integer.parseInt(year.group(1));
        }
        return ed.getStartDate() != null ? ed.getStartDate().getYear() : 0;
    }

    private static String name(Function<Long, String> clubName, Long id) {
        if (id == null) {
            return null;
        }
        String n = clubName.apply(id);
        return n != null ? n : "#" + id;
    }

    private static int n(Integer v) {
        return v == null ? 0 : v;
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
