package com.rndmodgames.futtoboru.engine.team;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReserveFixtureResult;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * RES-03b: the reserve competitions of a season (Lancashire Combination, The Combination, North-east Lancashire League...).
 * The editions are an optional game-data file on the classpath ({@code reserves/editions.json}, built by
 * {@code tools/data/build_reserve_editions.py} from the staged RES-03a file; outside {@code gamedata/core} until the
 * 16 Dec push, D42), keyed by season. A participant {@code <club-id>:reserves} is that club's second eleven (its second
 * sheet, {@link SecondEleven}); a plain id is an independent side, played as a local side (RES-01b). Every club in an
 * edition plays it, the AI clubs' second elevens as the player's (D31).
 * <p>
 * Fixtures are a double round robin (circle method), one round a Saturday from the first Saturday on or after 5 September
 * (a club already busy that Saturday in another edition waits a week). They are a pure function of season, editions and
 * clubs, so nothing is saved but the results ({@link SaveGame#getReserveFixtures()}). A second eleven that cannot field
 * {@link SecondEleven#MIN_MEN} men scratches its match (nothing is booked). The results are the game's own: the real
 * champions in the staged file are reference only (D17).
 */
public final class ReserveCompetitions {

    static final String PATH = "reserves/editions.json";
    /** the suffix of a participant that is a club's second eleven */
    public static final String RESERVES = ":reserves";
    /** placeholder (D30): points for a win (a draw is one) */
    public static final int WIN_POINTS = 2;
    /** the first Saturday on or after this day of September opens the season */
    static final int FIRST_DAY = 5;
    /** placeholder (D30): how far an independent side's ability strays from par, up or down (0..1) */
    static final double SPREAD = 0.1;

    /** an edition of a reserve competition in one season */
    public record Edition(String id, String season, String competition, String name, List<String> participants) {
    }

    /** one side of an edition: its participant key, display name and club (null: an independent or absent club) */
    public record Side(String key, String name, Club club, double par) {
    }

    /** a scheduled match: edition, round (1-based), Saturday, participant keys */
    public record Fixture(String editionId, int round, LocalDate day, String home, String away) {
    }

    /** a line of an edition's table */
    public record Row(Side side, int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst,
            int points) {
    }

    /** where a club's second eleven stands in its edition */
    public record Standing(Edition edition, int position, int of, int played, int points) {
    }

    private static volatile Map<String, List<Edition>> cache;
    private static volatile Map<String, String> competitionNames;

    private ReserveCompetitions() {
    }

    // ----------------------------------------------------------------------------------------------------- data

    private static synchronized void load() {
        if (cache != null) {
            return;
        }
        Map<String, List<Edition>> seasons = new LinkedHashMap<>();
        Map<String, String> names = new HashMap<>();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        ClassLoader loader = cl != null ? cl : ReserveCompetitions.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(PATH)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                for (JsonValue c = root.get("competitions") != null ? root.get("competitions").child : null;
                        c != null; c = c.next) {
                    names.put(c.name, c.asString());
                }
                for (JsonValue s = root.get("seasons").child; s != null; s = s.next) {
                    List<Edition> list = new ArrayList<>();
                    for (JsonValue e = s.child; e != null; e = e.next) {
                        List<String> who = new ArrayList<>();
                        for (JsonValue p = e.get("participants").child; p != null; p = p.next) {
                            who.add(p.asString());
                        }
                        list.add(new Edition(e.getString("id"), s.name, e.getString("competition"),
                                e.getString("name"), List.copyOf(who)));
                    }
                    seasons.put(s.name, list);
                }
            }
        } catch (IOException | SerializationException | NullPointerException ex) {
            Log.warn(Log.DATA_LOADING, "ReserveCompetitions", "Bad " + PATH + " (" + ex + "), no reserve competitions");
            seasons.clear();
        }
        competitionNames = names;
        cache = seasons;
    }

    /** @return the editions of a season ("1891-92") in the data file (empty when none) */
    public static List<Edition> editionsOf(String season) {
        load();
        return cache.getOrDefault(season, List.of());
    }

    /** @return the season name ("1891-92") a day belongs to */
    public static String seasonOf(LocalDate day) {
        return ContractCalendar.seasonName(ContractCalendar.seasonOf(day));
    }

    /** @return the editions running on {@code day} that have at least one club's second eleven in this game */
    public static List<Edition> activeOn(SaveGame game, LocalDate day) {
        List<Edition> out = new ArrayList<>();
        if (game == null || day == null) {
            return out;
        }
        for (Edition e : editionsOf(seasonOf(day))) {
            for (Side s : sides(game, e)) {
                if (s.club() != null) {
                    out.add(e);
                    break;
                }
            }
        }
        return out;
    }

    // ----------------------------------------------------------------------------------------------------- sides

    /** "peel-bank-rovers" is "Peel Bank Rovers" */
    static String titleOf(String id) {
        StringBuilder b = new StringBuilder();
        for (String w : id.split("-")) {
            if (w.isEmpty()) {
                continue;
            }
            if (b.length() > 0) {
                b.append(' ');
            }
            if (w.equals("and")) {
                b.append(w);
            } else if (w.length() <= 3 && w.equals("aaa")) {
                b.append(w.toUpperCase(Locale.ROOT));
            } else {
                b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return b.toString();
    }

    /** the sides of an edition, in the file's order; a {@code :reserves} club that is not in this game is a plain side */
    public static List<Side> sides(SaveGame game, Edition edition) {
        Map<String, Club> byData = new HashMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getDataId() != null) {
                byData.put(c.getDataId(), c);
            }
        }
        List<Side> out = new ArrayList<>();
        for (String key : edition.participants()) {
            boolean reserves = key.endsWith(RESERVES);
            String id = reserves ? key.substring(0, key.length() - RESERVES.length()) : key;
            Club club = reserves ? byData.get(id) : null;
            double par = SecondEleven.LOCAL_PAR + ((Math.floorMod(key.hashCode(), 256) / 255.0) - 0.5) * 2 * SPREAD;
            String name = club != null ? LanguageModLoader.format("reserve_side_name", club.getName())
                    : reserves ? LanguageModLoader.format("reserve_side_name", titleOf(id)) : titleOf(id);
            out.add(new Side(key, name, club, par));
        }
        return out;
    }

    // -------------------------------------------------------------------------------------------------- fixtures

    /** @return the first Saturday of the season starting in year {@code startYear} */
    static LocalDate firstSaturday(int startYear) {
        return SeasonWindow.leagueMonthsStart(startYear).withDayOfMonth(FIRST_DAY).with( // ARG-PLAY-2
                TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
    }

    /**
     * The edition's fixtures: a double round robin, one round a Saturday from {@code first}, the second half with the
     * grounds reversed.
     */
    public static List<Fixture> roundRobin(Edition edition, LocalDate first) {
        List<String> teams = new ArrayList<>(edition.participants());
        if (teams.size() % 2 == 1) {
            teams.add(null); // a bye
        }
        int n = teams.size();
        List<Fixture> out = new ArrayList<>();
        for (int leg = 0; leg < 2; leg++) {
            for (int r = 0; r < n - 1; r++) {
                int round = leg * (n - 1) + r;
                LocalDate day = first.plusWeeks(round);
                int m = n - 1;
                for (int i = 0; i < n / 2; i++) {
                    String a = i == 0 ? teams.get(0) : teams.get(1 + (r + i) % m);
                    String b = i == 0 ? teams.get(1 + r % m) : teams.get(1 + Math.floorMod(r - i, m));
                    if (a == null || b == null) {
                        continue;
                    }
                    boolean flip = (i == 0 ? r % 2 == 1 : i % 2 == 1) ^ (leg == 1);
                    out.add(flip ? new Fixture(edition.id(), round + 1, day, b, a)
                            : new Fixture(edition.id(), round + 1, day, a, b));
                }
            }
        }
        return out;
    }

    /**
     * Every fixture of the season's active editions, placed on Saturdays so that no side plays twice on a day: a
     * side already busy that Saturday (in another edition) moves its match to the next free one.
     */
    public static List<Fixture> schedule(SaveGame game, String season, List<Edition> editions) {
        int startYear = Integer.parseInt(season.substring(0, 4));
        LocalDate first = firstSaturday(startYear);
        Map<LocalDate, Set<String>> busy = new HashMap<>();
        List<Fixture> out = new ArrayList<>();
        for (Edition e : editions) {
            for (Fixture f : roundRobin(e, first)) {
                LocalDate day = f.day();
                while (busy.computeIfAbsent(day, d -> new HashSet<>()).contains(clubKey(e, f.home()))
                        || busy.get(day).contains(clubKey(e, f.away()))) {
                    day = day.plusWeeks(1);
                }
                Set<String> set = busy.computeIfAbsent(day, d -> new HashSet<>());
                set.add(clubKey(e, f.home()));
                set.add(clubKey(e, f.away()));
                out.add(new Fixture(f.editionId(), f.round(), day, f.home(), f.away()));
            }
        }
        out.sort(Comparator.comparing(Fixture::day).thenComparing(Fixture::editionId).thenComparing(Fixture::home));
        return out;
    }

    /** a side is busy as a club, in whatever edition: {@code :reserves} sides by key, independents per edition */
    private static String clubKey(Edition e, String key) {
        return key.endsWith(RESERVES) ? key : e.id() + "/" + key;
    }

    /** @return the fixtures of the player-visible season on {@code day} */
    public static List<Fixture> fixturesOn(SaveGame game, LocalDate day) {
        List<Fixture> out = new ArrayList<>();
        if (day == null || day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            return out;
        }
        List<Edition> active = activeOn(game, day);
        if (active.isEmpty()) {
            return out;
        }
        for (Fixture f : schedule(game, seasonOf(day), active)) {
            if (f.day().equals(day)) {
                out.add(f);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------- playing

    /**
     * Plays the day's competition fixtures (Saturdays) on the instant result and books them: a second eleven against
     * another's the way {@link SecondEleven} plays them, against an independent side as against a local side, two
     * independent sides settled for the table only.
     *
     * @param firstSheets today's first-eleven sheet by club id (the second eleven never takes those men)
     * @return the matches a club's second eleven played
     */
    public static List<SecondEleven.Played> playDay(SaveGame game, LocalDate day, RandomSource root,
            TrainingRules rules, Map<Long, TeamSheet> firstSheets) {
        List<SecondEleven.Played> out = new ArrayList<>();
        List<Fixture> today = fixturesOn(game, day);
        if (today.isEmpty() || root == null) {
            return out;
        }
        Map<String, Edition> editions = new HashMap<>();
        Map<String, Map<String, Side>> sidesOf = new HashMap<>();
        for (Edition e : activeOn(game, day)) {
            editions.put(e.id(), e);
            Map<String, Side> m = new HashMap<>();
            for (Side s : sides(game, e)) {
                m.put(s.key(), s);
            }
            sidesOf.put(e.id(), m);
        }
        for (Fixture f : today) {
            Map<String, Side> sides = sidesOf.get(f.editionId());
            Side home = sides.get(f.home());
            Side away = sides.get(f.away());
            String key = "reserve:comp:" + day + ":" + f.editionId() + ":" + f.home() + "-" + f.away();
            int homeGoals;
            int awayGoals;
            if (home.club() != null && away.club() != null) {
                TeamSheet hs = sheet(game, home.club(), firstSheets, day);
                TeamSheet as = sheet(game, away.club(), firstSheets, day);
                if (SecondEleven.men(game, home.club(), hs, day) < SecondEleven.MIN_MEN
                        || SecondEleven.men(game, away.club(), as, day) < SecondEleven.MIN_MEN) {
                    continue; // scratched
                }
                SecondEleven.Played p = SecondEleven.play(game, home.club(), hs, away.club(), as, day, root, rules);
                out.add(p);
                homeGoals = p.homeGoals();
                awayGoals = p.awayGoals();
            } else if (home.club() != null || away.club() != null) {
                boolean clubHome = home.club() != null;
                Side mine = clubHome ? home : away;
                Side other = clubHome ? away : home;
                TeamSheet sheet = sheet(game, mine.club(), firstSheets, day);
                if (SecondEleven.men(game, mine.club(), sheet, day) < SecondEleven.MIN_MEN) {
                    continue;
                }
                SecondEleven.Played p = SecondEleven.playAgainst(game, mine.club(), sheet, other.name(), clubHome,
                        other.par(), day, root, rules);
                out.add(p);
                homeGoals = clubHome ? p.homeGoals() : p.awayGoals();
                awayGoals = clubHome ? p.awayGoals() : p.homeGoals();
            } else {
                int[] g = SecondEleven.sideGoals(root.fork(key), home.par(), away.par());
                homeGoals = g[0];
                awayGoals = g[1];
            }
            game.getReserveFixtures().add(new ReserveFixtureResult(f.editionId(), day.toString(), f.home(), f.away(),
                    homeGoals, awayGoals));
        }
        return out;
    }

    private static TeamSheet sheet(SaveGame game, Club club, Map<Long, TeamSheet> firstSheets, LocalDate day) {
        TeamSheet first = firstSheets != null ? firstSheets.get(club.getId()) : null;
        return SecondEleven.pick(game, club, first != null ? first : TeamSheets.peek(club), day);
    }

    // ----------------------------------------------------------------------------------------------------- tables

    /** @return the edition's table: points (a win {@value #WIN_POINTS}, a draw 1), then goal average, then name */
    public static List<Row> table(SaveGame game, Edition edition) {
        Map<String, int[]> acc = new LinkedHashMap<>();
        List<Side> sides = sides(game, edition);
        for (Side s : sides) {
            acc.put(s.key(), new int[7]); // p w d l gf ga pts
        }
        for (ReserveFixtureResult r : game.getReserveFixtures()) {
            if (!edition.id().equals(r.getEditionId()) || !acc.containsKey(r.getHome())
                    || !acc.containsKey(r.getAway())) {
                continue;
            }
            book(acc.get(r.getHome()), r.getHomeGoals(), r.getAwayGoals());
            book(acc.get(r.getAway()), r.getAwayGoals(), r.getHomeGoals());
        }
        List<Row> rows = new ArrayList<>();
        for (Side s : sides) {
            int[] a = acc.get(s.key());
            rows.add(new Row(s, a[0], a[1], a[2], a[3], a[4], a[5], a[6]));
        }
        rows.sort(Comparator.comparingInt(Row::points).reversed()
                .thenComparing(Comparator.comparingDouble((Row r) -> average(r)).reversed())
                .thenComparing(r -> r.side().name()));
        return rows;
    }

    private static double average(Row r) {
        return r.goalsAgainst() == 0 ? r.goalsFor() * 1000.0 : (double) r.goalsFor() / r.goalsAgainst();
    }

    private static void book(int[] a, int gf, int ga) {
        a[0]++;
        a[4] += gf;
        a[5] += ga;
        if (gf > ga) {
            a[1]++;
            a[6] += WIN_POINTS;
        } else if (gf == ga) {
            a[2]++;
            a[6]++;
        } else {
            a[3]++;
        }
    }

    /** @return where the club's second eleven stands in its edition on {@code day}, or null when it plays none */
    public static Standing standing(SaveGame game, Club club, LocalDate day) {
        if (game == null || club == null || day == null) {
            return null;
        }
        for (Edition e : activeOn(game, day)) {
            List<Row> table = table(game, e);
            for (int i = 0; i < table.size(); i++) {
                if (table.get(i).side().club() == club) {
                    return new Standing(e, i + 1, table.size(), table.get(i).played(), table.get(i).points());
                }
            }
        }
        return null;
    }

    /** @return the competition's display name ("Lancashire Combination") for an edition */
    public static String competitionName(Edition edition) {
        load();
        return competitionNames.getOrDefault(edition.competition(), edition.name());
    }
}
