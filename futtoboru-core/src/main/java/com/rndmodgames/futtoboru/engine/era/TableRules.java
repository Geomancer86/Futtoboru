package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-06 (COMPETITIONS_V2 2.2): a league table's rules on a date, from the dated {@code table} block of its competition
 * record ({@code competitions.json}), read through the scoped era ({@link EraRules#at(LocalDate, String, String)}).
 * A block with an {@code eraKey} is era-led: points for a win and a draw come from {@code league.pointsWin} /
 * {@code league.pointsDraw} and its goal average or goal difference slot from {@code league.tieBreak}, so the
 * Football League reads what {@link CompetitionRules#fromEra} gave it; a block without one keeps its own points and
 * order. Name order stays the last word ({@code ALPHABETICAL}). The {@code tableTie} per zone (title, promotion,
 * relegation) says whether clubs level on points at that line play a decider; with no block word, an era
 * {@code league.titleTie} of {@code PLAYOFF} asks a neutral decider for the title and relegation lines.
 */
public final class TableRules {

    /** The points for a win from which a league takes the modern defaults (3-1-0, goal difference). */
    private static final int MODERN_WIN = 3;

    /**
     * FIX-ARG-BODIES-PTS (D80): true when the competition's country gives three points for a win on {@code date}:
     * the dated, per-country {@code league.pointsWin} rows of core/era/events.json (England 1981-82, Scotland
     * 1994-95, ...) switch the modern defaults (3-1-0, goal difference) on from their day.
     */
    public static boolean modern(LocalDate date, String competition) {
        return date != null && competition != null
                && PostwarRules.pointsWin(EraRules.at(date, null, competition)) >= MODERN_WIN;
    }

    /** The line of a table a tie can sit on. */
    public enum Zone {
        TITLE, PROMOTION, RELEGATION
    }

    /** How clubs level on points at a line are parted ({@code table_tie} in the data). */
    public enum TableTie {
        /** The table's order decides (goal average, goals scored, ...). */
        ORDER,
        /** One deciding match on a neutral ground. */
        PLAYOFF_NEUTRAL,
        /** A deciding tie over two legs. */
        PLAYOFF_TWO_LEGS
    }

    private final String competition;
    private final String from;
    private final int[] points;
    private final List<TieBreaker> order;
    private final Map<Zone, TableTie> ties;
    private final boolean deductions;

    private TableRules(String competition, String from, int[] points, List<TieBreaker> order,
            Map<Zone, TableTie> ties, boolean deductions) {
        this.competition = competition;
        this.from = from;
        this.points = points;
        this.order = Collections.unmodifiableList(order);
        this.ties = ties;
        this.deductions = deductions;
    }

    /** The competition's table rules on {@code date} (its own country), or null when no block covers the date. */
    public static TableRules at(LocalDate date, String competition) {
        return at(date, null, competition);
    }

    /**
     * The competition's table rules on {@code date}, or null when the competition has no {@code table} block for the
     * season of {@code date} (a null date is the competition's first block). {@code country} null: the record's own.
     */
    public static TableRules at(LocalDate date, String country, String competition) {
        if (competition == null) {
            return null;
        }
        JsonValue blocks = tableBlocks(competition);
        if (blocks == null || !blocks.isArray()) {
            return null;
        }
        String ownCountry = country != null ? country : EraRules.competitionScope(competition)[0];
        JsonValue block = blockFor(blocks, date, ownCountry);
        if (block == null) {
            return null;
        }
        EraProfile.Resolved era = EraRules.at(date, ownCountry, competition);
        boolean eraLed = block.getString("eraKey", null) != null;

        int[] pts = new int[] { 2, 1, 0 };
        JsonValue p = block.get("points");
        if (p != null && p.isArray() && p.size == 3) {
            pts = new int[] { p.getInt(0), p.getInt(1), p.getInt(2) };
        }
        if (eraLed) {
            pts[0] = PostwarRules.pointsWin(era);
            if (era.has("league.pointsDraw")) {
                pts[1] = era.getInt("league.pointsDraw");
            }
        }

        List<TieBreaker> order = new ArrayList<>();
        JsonValue o = block.get("order");
        for (JsonValue x = o != null ? o.child : null; x != null; x = x.next) {
            TieBreaker t = breaker(x.asString());
            if (t == null) {
                continue;
            }
            if (eraLed && (t == TieBreaker.GOAL_AVERAGE || t == TieBreaker.GOAL_DIFFERENCE)) {
                t = PostwarRules.tieBreak(era) == PostwarRules.TieBreak.GOAL_AVERAGE ? TieBreaker.GOAL_AVERAGE
                        : TieBreaker.GOAL_DIFFERENCE;
            }
            if (!order.contains(t)) {
                order.add(t);
            }
        }
        if (order.isEmpty() || order.get(0) != TieBreaker.POINTS) {
            order.remove(TieBreaker.POINTS);
            order.add(0, TieBreaker.POINTS);
        }
        if (!order.contains(TieBreaker.ALPHABETICAL)) {
            order.add(TieBreaker.ALPHABETICAL);
        }

        Map<Zone, TableTie> ties = new EnumMap<>(Zone.class);
        boolean eraPlayoff = PostwarRules.titleTie(era) == PostwarRules.TitleTie.PLAYOFF;
        JsonValue tt = block.get("tableTie");
        for (Zone z : Zone.values()) {
            TableTie t = null;
            String word = tt != null && tt.isObject() ? tt.getString(z.name().toLowerCase(Locale.ROOT), null) : null;
            if (word != null) {
                t = tie(word);
            }
            if (t == null) {
                t = eraPlayoff && z != Zone.PROMOTION ? TableTie.PLAYOFF_NEUTRAL : TableTie.ORDER;
            }
            ties.put(z, t);
        }
        return new TableRules(competition, block.getString("from", null), pts, order, ties,
                block.getBoolean("deductions", false));
    }

    /**
     * A league's rules on {@code date}: the table block's for a historical date, the modern defaults from
     * {@link #modern}; {@code fallback} when the competition has no block for the date.
     */
    public static CompetitionRules leagueRules(LocalDate date, String competition, CompetitionRules fallback) {
        if (modern(date, competition)) {
            return CompetitionRules.createDefaultRules();
        }
        TableRules t = at(date, competition);
        return t != null ? t.toCompetitionRules() : fallback;
    }

    /**
     * The season rollover: {@code league} takes its block's rules for the season of {@code date} when it has one and
     * the date is historical; otherwise its rules stay as they are (a modern start, a league without a block).
     */
    public static void refresh(League league, LocalDate date) {
        if (league == null || league.getDataId() == null || date == null
                || modern(date, league.getDataId())) {
            return;
        }
        TableRules t = at(date, league.getDataId());
        if (t != null) {
            league.setRules(t.toCompetitionRules());
        }
    }

    /** These rules as the league's {@link CompetitionRules} (points, order; double round robin). */
    public CompetitionRules toCompetitionRules() {
        CompetitionRules rules = new CompetitionRules();
        rules.setPointsForWin(points[0]);
        rules.setPointsForDraw(points[1]);
        rules.setPointsForLoss(points[2]);
        rules.getTieBreakingOrder().clear();
        rules.getTieBreakingOrder().addAll(order);
        return rules;
    }

    /** The {@code tableTie} hook: how clubs level on points at {@code zone}'s line are parted. */
    public TableTie tableTie(Zone zone) {
        return ties.getOrDefault(zone, TableTie.ORDER);
    }

    /** True when clubs level on points at {@code zone}'s line play a decider instead of reading the order. */
    public boolean decider(Zone zone) {
        return tableTie(zone) != TableTie.ORDER;
    }

    public String competition() {
        return competition;
    }

    /** The season key the block applies from ("1888-89"). */
    public String from() {
        return from;
    }

    /** Win, draw, loss. */
    public int[] points() {
        return points.clone();
    }

    /** The full order, POINTS first and ALPHABETICAL last. */
    public List<TieBreaker> order() {
        return order;
    }

    /** True when the competition may take points off a club. */
    public boolean deductions() {
        return deductions;
    }

    /** The block covering the season of {@code date}; the first block for a null date. */
    private static JsonValue blockFor(JsonValue blocks, LocalDate date, String country) {
        if (date == null) {
            return blocks.child;
        }
        int season = SeasonCalendar.startYearOf(date, country);
        JsonValue found = null;
        for (JsonValue b = blocks.child; b != null; b = b.next) {
            int start = seasonYear(b.getString("from", null));
            String untilKey = b.getString("until", null);
            int until = untilKey != null ? seasonYear(untilKey) : Integer.MAX_VALUE;
            if (start <= season && season <= until && (found == null || start >= seasonYear(found.getString("from",
                    null)))) {
                found = b;
            }
        }
        return found;
    }

    /** The start year of a season key ("1888-89" or "1891"); MAX_VALUE when unreadable (the block never applies). */
    static int seasonYear(String key) {
        if (key == null || key.length() < 4) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(key.substring(0, 4));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    private static TieBreaker breaker(String word) {
        try {
            return TieBreaker.valueOf(word.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private static TableTie tie(String word) {
        try {
            return TableTie.valueOf(word.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Test hook: a competition's {@code table} blocks as JSON text, over the data (null: none). */
    static volatile Map<String, JsonValue> testBlocks;

    /** The competition's {@code table} list from the loaded data, else the shipped packs. */
    private static JsonValue tableBlocks(String competition) {
        Map<String, JsonValue> forTest = testBlocks;
        if (forTest != null && forTest.containsKey(competition)) {
            return forTest.get(competition);
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null) {
            DataRecord c = data.get(GameData.COMPETITION, competition);
            if (c != null) {
                return c.raw("table");
            }
        }
        return shippedTables().get(competition);
    }

    /** Test hook: sets the blocks of one competition from JSON text (a list of table blocks). */
    static void testBlocks(String competition, String json) {
        Map<String, JsonValue> m = testBlocks != null ? new HashMap<>(testBlocks) : new HashMap<>();
        m.put(competition, new JsonReader().parse(json));
        testBlocks = m;
    }

    private static volatile Map<String, JsonValue> shippedTables;

    /** id to {@code table} list of every shipped pack's {@code competitions.json} (core first). */
    private static Map<String, JsonValue> shippedTables() {
        Map<String, JsonValue> m = shippedTables;
        if (m != null) {
            return m;
        }
        m = new HashMap<>();
        List<String> packs = new ArrayList<>();
        packs.add("core");
        String index = resource("gamedata/index.txt");
        if (index != null) {
            for (String line : index.split("\\R")) {
                String pack = line.trim();
                if (!pack.isEmpty() && !pack.startsWith("#") && !packs.contains(pack)) {
                    packs.add(pack);
                }
            }
        }
        for (String pack : packs) {
            String json = resource("gamedata/" + pack + "/competitions.json");
            if (json == null) {
                continue;
            }
            JsonValue root = new JsonReader().parse(json);
            for (JsonValue c = root.child; c != null; c = c.next) {
                JsonValue table = c.get("table");
                if (table != null && !table.isNull()) {
                    m.putIfAbsent(c.getString("id"), table);
                }
            }
        }
        shippedTables = m;
        return m;
    }

    private static String resource(String path) {
        try (java.io.InputStream in = TableRules.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
