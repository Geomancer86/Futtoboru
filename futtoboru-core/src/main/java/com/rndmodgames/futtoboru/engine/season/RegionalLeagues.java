package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ClubNames;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.loaders.ScriptsLoader;

/**
 * ARG67-04 (ARGENTINA_1967 section 2.1 and 2.5, producer Q-ARG67-2 A, D80): the regional pyramids of the data, played
 * generically by the body's {@code kind: regional} (no country or league id in Java). A regional body
 * ({@code authorities.json}) runs one pyramid of its own ({@code pyramids.json}, separate from its country's national
 * pyramid); each of its divisions is, in a season:
 * <ul>
 * <li><b>full</b> where its club list is sourced (a season-pack edition) and every listed club is in the world (has its
 * squad): a league of the game with fixtures, squads and the instant result for its AI matches
 * ({@code LeagueDepth.QUICK} by default), built from the start season's editions like any other league, on the
 * regional body's own season calendar when the data gives it one ({@code countryCalendars} entry with {@code body});</li>
 * <li><b>names only</b> otherwise: no league, no squads, a seeded table of the edition's club names
 * ({@link #namesOnlyTable}), a pure function of the save's seed, the competition and the year.</li>
 * </ul>
 * A regional pyramid runs only where its country is held at full depth (the save has a national league of it). An
 * older save without them gains each full division on load ({@link #joinOnLoad}): its missing clubs arrive as a pack's
 * new clubs do ({@link ClubArrivals}) and a creation script makes the league with its fixtures for the regional season
 * that has not opened yet. With no regional pyramid in the data nothing here reads or draws anything.
 */
public final class RegionalLeagues {

    /** the {@code authorities.json} kind of a provincial league's body (a data enum word, not a country) */
    public static final String KIND = "regional";

    /** placeholder (D30): a names-only table's mean goals of the home side and of the away side */
    static final double HOME_GOALS = 1.6;
    static final double AWAY_GOALS = 1.1;

    /** One division of a regional pyramid in one level record (from/until start years, inclusive). */
    public record Division(String pyramid, String body, String country, int level, String competition, int from,
            int until) {

        public boolean holdsIn(int year) {
            return from <= year && year <= until;
        }
    }

    /** One row of a names-only table, best first: the club's data id and its name in the season. */
    public record Row(String club, String name, int played, int won, int drawn, int lost, int goalsFor,
            int goalsAgainst, int points) {
    }

    /** what the data holds, read once per {@link GameData} */
    private record Index(Set<String> bodies, List<Division> divisions) {
    }

    private static final Map<GameData, Index> CACHE = Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private RegionalLeagues() {
    }

    // ------------------------------------------------------------------------------------------------ the data

    private static Index index(GameData data) {
        if (data == null) {
            return new Index(Set.of(), List.of());
        }
        Index i = CACHE.get(data);
        if (i == null) {
            i = read(data);
            CACHE.put(data, i);
        }
        return i;
    }

    private static Index read(GameData data) {
        Set<String> bodies = new LinkedHashSet<>();
        for (DataRecord a : data.records("authority", null)) {
            if (KIND.equals(a.str("kind", null)) && a.str("id", null) != null) {
                bodies.add(a.str("id"));
            }
        }
        List<Division> out = new ArrayList<>();
        if (!bodies.isEmpty()) {
            for (DataRecord p : data.all(GameData.PYRAMID)) {
                String body = p.str("body", null);
                if (body == null || !bodies.contains(body)) {
                    continue;
                }
                JsonValue levels = p.raw("levels");
                for (JsonValue lv = levels != null ? levels.child : null; lv != null; lv = lv.next) {
                    int from = year(lv.getString("from", null), Integer.MIN_VALUE);
                    int until = year(lv.getString("until", null), Integer.MAX_VALUE);
                    JsonValue ds = lv.get("divisions");
                    for (JsonValue d = ds != null ? ds.child : null; d != null; d = d.next) {
                        if (d.isString()) {
                            out.add(new Division(p.id(), body, p.ref("country"), lv.getInt("level", 1), d.asString(),
                                    from, until));
                        }
                    }
                }
            }
        }
        return new Index(Collections.unmodifiableSet(bodies), Collections.unmodifiableList(out));
    }

    private static int year(String seasonKey, int none) {
        if (seasonKey == null || seasonKey.length() < 4) {
            return none;
        }
        try {
            return Integer.parseInt(seasonKey.substring(0, 4));
        } catch (NumberFormatException e) {
            return none;
        }
    }

    /** @return the ids of the data's regional bodies (empty when the data has none) */
    public static Set<String> bodies(GameData data) {
        return index(data).bodies();
    }

    /** @return true when the authority id is a body of {@code kind: regional} */
    public static boolean isRegionalBody(GameData data, String bodyId) {
        return bodyId != null && index(data).bodies().contains(bodyId);
    }

    /** @return every division of every regional pyramid, in data order (empty when the data has none) */
    public static List<Division> divisions(GameData data) {
        return index(data).divisions();
    }

    /** @return the regional divisions in force in the season starting in {@code year} */
    public static List<Division> divisions(GameData data, int year) {
        List<Division> out = new ArrayList<>();
        for (Division d : divisions(data)) {
            if (d.holdsIn(year)) {
                out.add(d);
            }
        }
        return out;
    }

    /** @return the first regional division record of this competition data id, or null outside every regional pyramid */
    public static Division divisionOf(GameData data, String competition) {
        if (competition == null) {
            return null;
        }
        for (Division d : divisions(data)) {
            if (competition.equals(d.competition())) {
                return d;
            }
        }
        return null;
    }

    /** @return true when the competition is a division of a regional pyramid */
    public static boolean isRegionalDivision(GameData data, String competition) {
        return divisionOf(data, competition) != null;
    }

    /** @return the loaded data, or null (never builds the database) */
    private static GameData loaded() {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        return db != null ? db.getGameData() : null;
    }

    /** @return true when the competition is a regional division of the loaded data (false with none loaded) */
    public static boolean isRegionalDivision(String competition) {
        return isRegionalDivision(loaded(), competition);
    }

    /**
     * @return the regional body whose own season calendar the division plays on (the data gives the body a
     *         {@code countryCalendars} entry), or null: the division then follows its country's calendar
     */
    public static String calendarBody(GameData data, String competition) {
        Division d = divisionOf(data, competition);
        return d != null && CalendarRules.hasOwn(d.body()) ? d.body() : null;
    }

    /** @return the calendar key of a regional division: its body's own calendar, else its country's */
    static String calendarKey(GameData data, Division d) {
        return CalendarRules.hasOwn(d.body()) ? d.body() : d.country();
    }

    // ------------------------------------------------------------------------------------------------ editions

    /**
     * @return the division's sourced club list for the season starting in {@code year}: the season-pack edition of
     *         that season, else the latest earlier one; null when the data lists none
     */
    public static DataRecord editionFor(GameData data, String competition, int year) {
        Division d = divisionOf(data, competition);
        if (d == null) {
            return null;
        }
        DataRecord best = null;
        int bestYear = Integer.MIN_VALUE;
        for (DataRecord s : data.all(GameData.SEASON)) {
            int y = year(s.id(), Integer.MIN_VALUE); // the season key's start year ("1965", "1965-66")
            if (y == Integer.MIN_VALUE || y > year || y < bestYear) {
                continue;
            }
            for (DataRecord e : s.children()) {
                if (competition.equals(e.ref("competition")) && (best == null || y > bestYear)) {
                    best = e;
                    bestYear = y;
                }
            }
        }
        return best;
    }

    /**
     * @return true when a regional division is names only in a world whose clubs {@code inWorld} tells: no sourced
     *         club list, or a listed club the world does not hold (no squad)
     */
    public static boolean namesOnly(GameData data, String competition, int year, Predicate<String> inWorld) {
        DataRecord e = editionFor(data, competition, year);
        if (e == null || e.bool("namesOnly", false)) {
            return true; // FIX-TUC65: the data says the listed clubs are a sample, never the league's full list
        }
        for (String club : e.refs("participants")) {
            if (inWorld == null || !inWorld.test(club)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ names only

    /**
     * A names-only division's season: the edition's clubs ({@link #editionFor}) in a seeded double round robin, on
     * fork {@code regional:<competition>:<year>} of {@code seed}, then {@code match:<home>:<away>} per match (each
     * result is independent of the others' order). Goals are Poisson around {@link #HOME_GOALS}/{@link #AWAY_GOALS}
     * (placeholder, D30); the table is points, goal difference, goals for, then name.
     *
     * @param win the points for a win, {@code draw} for a draw (the league's rules)
     * @return the final table, best first; empty when the data lists no club
     */
    public static List<Row> namesOnlyTable(GameData data, long seed, String competition, int year, int win,
            int draw) {
        DataRecord e = editionFor(data, competition, year);
        if (e == null) {
            return List.of();
        }
        List<String> clubs = new ArrayList<>(new LinkedHashSet<>(e.refs("participants")));
        int n = clubs.size();
        int[][] stats = new int[n][6]; // played, won, drawn, lost, for, against
        RandomSource fork = RandomSource.seeded(seed).fork("regional:" + competition + ":" + year);
        for (int h = 0; h < n; h++) {
            for (int a = 0; a < n; a++) {
                if (h == a) {
                    continue;
                }
                RandomSource rng = fork.fork("match:" + clubs.get(h) + ":" + clubs.get(a));
                int hg = poisson(rng, HOME_GOALS);
                int ag = poisson(rng, AWAY_GOALS);
                record(stats[h], hg, ag);
                record(stats[a], ag, hg);
            }
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int[] s = stats[i];
            DataRecord club = data.get(GameData.CLUB, clubs.get(i));
            String name = club != null ? ClubNames.nameIn(data, club, year) : clubs.get(i);
            rows.add(new Row(clubs.get(i), name, s[0], s[1], s[2], s[3], s[4], s[5], s[1] * win + s[2] * draw));
        }
        rows.sort(Comparator.comparingInt(Row::points).reversed()
                .thenComparing(Comparator.comparingInt((Row r) -> r.goalsFor() - r.goalsAgainst()).reversed())
                .thenComparing(Comparator.comparingInt(Row::goalsFor).reversed())
                .thenComparing(Row::name, Comparator.nullsLast(Comparator.naturalOrder())));
        return Collections.unmodifiableList(rows);
    }

    /**
     * The names-only table of a division in this game: the save's seed, the loaded data and the division's points
     * for its season (the league rules of its opening day); empty when the save holds the division as a league (its
     * own table is the real one) or the data lists no club.
     */
    public static List<Row> namesOnlyTable(SaveGame game, String competition, int year) {
        GameData data = loaded();
        if (game == null || game.getSeed() == null || data == null || Leagues.byDataId(game, competition) != null) {
            return List.of();
        }
        Division d = divisionOf(data, competition);
        if (d == null) {
            return List.of();
        }
        LocalDate opening = SeasonCalendar.forSeason(year, calendarKey(data, d)).leagueOpening();
        CompetitionRules rules = com.rndmodgames.futtoboru.engine.ScriptsManager.rulesFor(opening.atStartOfDay(),
                competition);
        return namesOnlyTable(data, game.getSeed(), competition, year, rules.getPointsForWin(),
                rules.getPointsForDraw());
    }

    private static void record(int[] s, int scored, int conceded) {
        s[0]++;
        s[scored > conceded ? 1 : scored == conceded ? 2 : 3]++;
        s[4] += scored;
        s[5] += conceded;
    }

    /** Knuth's Poisson draw (few goals: a short loop) */
    private static int poisson(RandomSource rng, double mean) {
        double limit = Math.exp(-mean);
        double p = 1.0;
        int k = 0;
        do {
            k++;
            p *= rng.nextDouble();
        } while (p > limit && k < 20);
        return k - 1;
    }

    // ------------------------------------------------------------------------------------------------ an older save

    /** @return the countries the save holds at full depth: those of its leagues outside every regional pyramid */
    static Set<String> heldCountries(SaveGame game, GameData data) {
        Set<String> out = new HashSet<>();
        for (League l : Leagues.all(game)) {
            if (l == null || l.isLapsed() || isRegionalDivision(data, Leagues.dataIdOf(game, l))) {
                continue;
            }
            String c = CountryContext.of(l);
            if (c != null) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * At load: a save made before its data had regional pyramids gains every full division of a country it holds
     * that it lacks (no league, no creation script waiting): the edition's clubs it does not hold arrive as a pack's
     * new clubs do (their pack men, the squad topped up), and a league creation script, due today, makes the league
     * with its fixtures for the regional season that has not opened yet (this year's when its opening is ahead, else
     * next year's). A division whose clubs the data cannot all give squads stays names only. A save that has them, and
     * any save when the data has no regional pyramid, is left as it was (the load stays idempotent).
     *
     * @return the leagues scheduled
     */
    public static int joinOnLoad(SaveGame game, DatabaseLoader db, RandomSource random) {
        GameData data = db != null ? db.getGameData() : null;
        if (game == null || data == null || game.getGameDate() == null || divisions(data).isEmpty()) {
            return 0;
        }
        Set<String> held = heldCountries(game, data);
        LocalDate today = game.getGameDate().toLocalDate();
        int added = 0;
        Set<String> seen = new HashSet<>();
        for (Division d : divisions(data)) {
            if (!seen.add(d.competition()) || !held.contains(d.country())
                    || Leagues.byDataId(game, d.competition()) != null || scriptWaits(game, data, d.competition())) {
                continue;
            }
            String key = calendarKey(data, d);
            int year = SeasonCalendar.startYearOf(today, key);
            LocalDate opening = SeasonCalendar.forSeason(year, key).leagueOpening();
            if (today.isAfter(opening)) {
                year++;
                opening = SeasonCalendar.forSeason(year, key).leagueOpening();
            }
            Division running = null;
            for (Division x : divisions(data)) {
                if (x.competition().equals(d.competition()) && x.holdsIn(year)) {
                    running = x;
                }
            }
            DataRecord edition = running == null ? null : editionFor(data, d.competition(), year);
            if (edition == null || edition.bool("namesOnly", false)) {
                continue; // names only (or not running that season)
            }
            List<String> missing = new ArrayList<>();
            List<String> squads = new ArrayList<>();
            boolean full = true;
            for (String club : edition.refs("participants")) {
                if (ClubArrivals.inGame(game, club) != null) {
                    continue;
                }
                String season = squadSeason(data, club, edition.season());
                if (season == null) {
                    full = false;
                    break;
                }
                missing.add(club);
                squads.add(season);
            }
            if (!full) {
                continue;
            }
            ClubArrivals.Context ctx = new ClubArrivals.Context(game, db, random, null);
            for (int i = 0; i < missing.size(); i++) {
                DataRecord rec = data.get(GameData.CLUB, missing.get(i));
                ClubArrivals.arrive(ctx, new ClubArrivals.Arrival(missing.get(i), squads.get(i), year, today,
                        rec != null ? rec.integer("founded") : null, d.country()), game.getGameDate());
            }
            Array<Long> ids = new Array<>();
            for (String club : edition.refs("participants")) {
                Club c = ClubArrivals.inGame(game, club);
                if (c != null) {
                    ids.add(c.getId());
                }
            }
            DataRecord competition = data.get(GameData.COMPETITION, d.competition());
            Country country = db.getCountryByDataId(d.country());
            if (competition == null || country == null || ids.size == 0) {
                continue;
            }
            game.getGameScripts().add(creationScript(competition, country, ids, game.getGameDate(),
                    opening.atStartOfDay()));
            added++;
            Log.info(Log.ENGINE_AUTHORITY, "RegionalLeagues", "an older save gains " + competition.str("name")
                    + " (" + ids.size + " clubs, " + missing.size() + " arrive) for its " + year + " season, opening "
                    + opening);
        }
        return added;
    }

    /** @return the data season whose squad brings the club: the edition's season, else any season listing it; null for none */
    private static String squadSeason(GameData data, String club, String preferred) {
        String any = null;
        for (DataRecord sq : data.records("squad", null)) {
            if (club.equals(sq.ref("club"))) {
                if (sq.season() != null && sq.season().equals(preferred)) {
                    return preferred;
                }
                if (any == null) {
                    any = sq.season();
                }
            }
        }
        return any;
    }

    /** @return true when the save holds a league creation script for the competition that has not run */
    private static boolean scriptWaits(SaveGame game, GameData data, String competition) {
        DataRecord c = data.get(GameData.COMPETITION, competition);
        if (c == null || game.getGameScripts() == null) {
            return false;
        }
        for (BasicScript s : game.getGameScripts()) {
            if (s != null && s.getScriptType() != null && s.getScriptType() == BasicScript.LEAGUE_CREATION_SCRIPT
                    && !Boolean.TRUE.equals(s.getIsExecuted())
                    && Long.valueOf(c.runtimeId()).equals(s.getScriptValues().get(ScriptsLoader.LEAGUE_COMPETITION))) {
                return true;
            }
        }
        return false;
    }

    /** The creation script of a division's league (as {@link ScriptsLoader} writes one), due on {@code at}. */
    static BasicScript creationScript(DataRecord competition, Country country, Array<Long> clubs, LocalDateTime at,
            LocalDateTime seasonStart) {
        BasicScript s = new BasicScript();
        s.setName("The " + competition.str("name") + " Creation");
        s.setDescription("ARG67-04: the regional league " + competition.str("name") + " with its " + clubs.size
                + " clubs");
        s.setScriptType(BasicScript.LEAGUE_CREATION_SCRIPT);
        s.setExecutionTime(at);
        s.getScriptValues().put(ScriptsLoader.LEAGUE_NAME, competition.str("name"));
        s.getScriptValues().put(ScriptsLoader.LEAGUE_CREATION_DATE, at);
        s.getScriptValues().put(ScriptsLoader.LEAGUE_COUNTRY, country.getId());
        s.getScriptValues().put(ScriptsLoader.LEAGUE_COMPETITION, competition.runtimeId());
        s.getScriptValues().put(ScriptsLoader.LEAGUE_EDITION, null);
        s.getScriptValues().put(ScriptsLoader.LEAGUE_FOUNDING_TEAMS, clubs);
        s.getScriptValues().put(ScriptsLoader.LEAGUE_RULES, null);
        s.getScriptValues().put(ScriptsLoader.SEASON_START, seasonStart);
        return s;
    }
}
