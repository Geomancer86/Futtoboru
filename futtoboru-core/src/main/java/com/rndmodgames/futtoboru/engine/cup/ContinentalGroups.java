package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;

/**
 * CONT-16a (CONTINENTAL_CUPS 2.2, CONT-16): a continental competition played in groups, the Copa Libertadores 1966:
 * first-round groups, semi-final groups with the holders joining, then a two-legged final decided on points with a
 * play-off. The format is data, the competition's {@code stages} blocks (the competitions.json {@code stage_block}
 * shape); stage {@code i} plays in the competition's calendar round {@code i + 1}.
 *
 * <ul>
 * <li><b>Groups</b>: drawn by country ({@link #regional}: compatriots stay together, the largest country first into
 * the smallest group, the unit order shuffled on the round's stream; placeholder, D30). Each group is a mini-league on
 * the {@link CupGroups} library ({@link CupGroups#matchdays}, {@link CupGroups#table}); its matches are continental cup
 * matches with the stage's round and bracket path {@code G<section>M<n>}, dated on the round's reserved weeks, played
 * by the instant result (a club of the world in it) or in the background ({@link ContinentalBackground}), and both
 * reach {@link ContinentalCups#afterMatch}, which hands them here ({@link #afterMatch}).</li>
 * <li><b>Level on points</b> at the qualifying place with {@code PLAYOFF_NEUTRAL} in the stage's {@code tie}: one
 * play-off ({@code G<section>PO}), then the words after it (extra time, the coin) through {@link TieResolver}.</li>
 * <li><b>The holders</b> skip the stages before the first one marked {@code holders} (kept in the edition's exempt
 * list until then).</li>
 * <li><b>The knockout</b> after the last groups stage is ContinentalCups' own draw and tie path; a knockout stage
 * ordered by {@code POINTS} counts each leg as a win or a draw, not the goals ({@link #pointsView}).</li>
 * </ul>
 * The player's club and AI clubs pass the same path (D31).
 */
public final class ContinentalGroups {

    private static final Pattern SECTION = Pattern.compile("G(\\d+)M\\d+");
    private static final Pattern PLAYOFF = Pattern.compile("G(\\d+)PO");

    private ContinentalGroups() {
    }

    /** One stage of the format: its calendar round (1-based), groups or knockout, and the table rules. */
    public record Stage(int round, String label, boolean groups, int count, int legs, int qualify, int[] points,
            List<TieBreaker> order, List<String> tie, String draw, boolean holders) {

        /** True when the stage ranks on points first (a groups table, or a final decided on points). */
        public boolean byPoints() {
            return !order.isEmpty() && order.get(0) == TieBreaker.POINTS;
        }

        /** The steps after a level play-off (the stage's tie words after {@code PLAYOFF_NEUTRAL}). */
        TieRules playoffRules() {
            int at = tie.indexOf("PLAYOFF_NEUTRAL");
            List<String> rest = at >= 0 ? tie.subList(at + 1, tie.size()) : List.of("EXTRA_TIME", "COIN_TOSS");
            return TieRules.of(1, Integer.MAX_VALUE, rest.toArray(new String[0]));
        }
    }

    // ------------------------------------------------------------------------------------------ the format

    /**
     * The stages of the edition starting {@code startYear}: the blocks of the latest {@code from} on or before it, in
     * file order (empty: a knockout competition).
     */
    public static List<Stage> stages(ContinentalCompetitions.Competition c, int startYear) {
        List<Stage> out = new ArrayList<>();
        JsonValue blocks = c != null ? c.stages() : null;
        int best = Integer.MIN_VALUE;
        for (JsonValue b = blocks == null ? null : blocks.child; b != null; b = b.next) {
            int from = ContinentalSeasonKeys.startYear(b.getString("from"));
            if (from <= startYear && from > best) {
                best = from;
            }
        }
        for (JsonValue b = blocks == null ? null : blocks.child; b != null; b = b.next) {
            if (ContinentalSeasonKeys.startYear(b.getString("from")) != best) {
                continue;
            }
            List<TieBreaker> order = new ArrayList<>();
            for (String w : strings(b.get("order"))) {
                try {
                    order.add(TieBreaker.valueOf(w.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    // an unknown word is skipped, as TableRules does
                }
            }
            JsonValue pts = b.get("points");
            int[] points = pts != null && pts.size == 3 ? pts.asIntArray() : CupGroups.DEFAULT_POINTS;
            out.add(new Stage(out.size() + 1, b.getString("rounds", null), "groups".equals(b.getString("kind", "")),
                    b.getInt("groups", 1), b.getInt("legs", 2), b.getInt("qualify", 1), points,
                    Collections.unmodifiableList(order), strings(b.get("tie")), b.getString("draw", "regional"),
                    b.getBoolean("holders", false)));
        }
        return out;
    }

    /** True when the edition starting {@code startYear} opens with a groups stage. */
    public static boolean opensWithGroups(ContinentalCompetitions.Competition c, int startYear) {
        List<Stage> s = stages(c, startYear);
        return !s.isEmpty() && s.get(0).groups();
    }

    /** The stage of calendar round {@code round}, or null. */
    static Stage stage(ContinentalCompetitions.Competition c, int startYear, int round) {
        List<Stage> s = stages(c, startYear);
        return round >= 1 && round <= s.size() ? s.get(round - 1) : null;
    }

    /** True for a groups match of a continental edition (a section match or a section's play-off). */
    public static boolean isGroupMatch(Match m) {
        String p = m != null ? m.getBracketPath() : null;
        return p != null && m.getRound() != null && (SECTION.matcher(p).matches() || PLAYOFF.matcher(p).matches());
    }

    /** A two-legged tie decided on points: each leg a win (1-0) or a draw (0-0) for side A; a play-off keeps its goals. */
    static List<TieResolver.Played> pointsView(List<TieResolver.Played> played) {
        List<TieResolver.Played> out = new ArrayList<>();
        for (int i = 0; i < played.size(); i++) {
            TieResolver.Played p = played.get(i);
            if (i < 2) {
                int a = Integer.compare(p.goalsA, p.goalsB);
                out.add(new TieResolver.Played(p.matchId, p.aHome, Math.max(a, 0), Math.max(-a, 0), false));
            } else {
                out.add(p);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------ the edition

    /**
     * The edition's first stage: the holders ({@code holders}) wait for the stage marked {@code holders} when there is
     * one; the rest are drawn into the first stage's groups.
     */
    static void start(SaveGame game, Competition comp, CompetitionEdition e, ContinentalCompetitions.Competition c,
            List<Long> clubs, Set<Long> holders, LocalDate today, RandomSource random, ContinentalCompetitions data) {
        int start = ContinentalCups.startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        List<Stage> stages = stages(c, start);
        boolean later = stages.stream().skip(1).anyMatch(Stage::holders);
        List<Long> pool = new ArrayList<>();
        for (Long id : clubs) {
            if (later && holders.contains(id)) {
                e.getExemptClubsIds().add(id);
            } else {
                pool.add(id);
            }
        }
        drawStage(game, comp, e, c, stages.get(0), pool, today, random, data);
    }

    /** Draws a groups stage over {@code pool} and makes its matches, dated on the round's weeks. */
    static List<Match> drawStage(SaveGame game, Competition comp, CompetitionEdition e,
            ContinentalCompetitions.Competition c, Stage stage, List<Long> pool, LocalDate today, RandomSource random,
            ContinentalCompetitions data) {
        int start = ContinentalCups.startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        String key = e.getDataId().substring(c.id().length() + 1);
        RandomSource r = random.fork(ContinentalCups.STREAM + c.id() + ":" + key + ":draw:" + stage.round());
        List<List<Long>> groups = regional(pool, stage.count(), id -> {
            Club club = game.getClubById(id);
            return club != null ? ContinentalPress.countryId(c, key, club) : null;
        }, r);
        e.setDrawnRounds(stage.round());
        List<LocalDate> days = stageDays(c, start, stage.round(), today);
        ContinentalCalendar.Reservations reserved = ContinentalCalendar.reservations(game, data);
        List<Match> made = new ArrayList<>();
        int number = e.getSections().size();
        for (List<Long> clubs : groups) {
            number++;
            CupSection section = new CupSection(number, clubs, stage.legs() == 1 ? 1 : 2, stage.qualify());
            section.setRows(CupGroups.table(clubs, List.of(), stage.points(), stage.order(), nameOf(game)));
            e.getSections().add(section);
            boolean held = false;
            for (Long id : clubs) {
                held |= ContinentalBackground.held(game, game.getClubById(id));
            }
            if (held) { // a club of the world in the group: the instant result plays its matches, foreign sides need men
                for (Long id : clubs) {
                    ContinentalCups.ensureSquad(game, game.getClubById(id), e.getStartDate().toLocalDate(), random);
                }
            }
            List<List<long[]>> matchdays = CupGroups.matchdays(section);
            int n = 1;
            for (int d = 0; d < matchdays.size(); d++) {
                LocalDate day = d < days.size() ? days.get(d) : days.get(days.size() - 1).plusWeeks(d - days.size() + 1L);
                for (long[] f : matchdays.get(d)) {
                    Match m = ContinentalCups.match(game, comp, e, stage.round(), n, f[0], f[1], day,
                            "G" + number + "M" + n);
                    n++;
                    ContinentalCups.schedule(game, m);
                    ContinentalCalendar.refixClashes(game, m, reserved);
                    made.add(m);
                }
            }
            ContinentalPress.groupDrawn(game, c, e, stage.round(), section, made, today);
        }
        Log.info(Log.ENGINE_CUP, "ContinentalGroups", e.getName() + ": " + ContinentalCups.roundName(c, stage.round())
                + " drawn, " + groups.size() + " groups, " + made.size() + " matches");
        return made;
    }

    /** The round's weeks, moved on whole weeks while the first is not after {@code today} (a late play-off). */
    static List<LocalDate> stageDays(ContinentalCompetitions.Competition c, int start, int round, LocalDate today) {
        return ContinentalCups.legDays(c, start, round, today);
    }

    /**
     * CONT-16a (placeholder, D30): the clubs into {@code count} groups by country. Clubs of one country form a unit
     * (entry order), the units are shuffled on {@code rng}, then taken largest first; a unit goes whole into the
     * smallest group (the lowest-numbered of equals) when that keeps it within the even size, else club by club into
     * the smallest group. The Libertadores 1966 kept compatriots in one group (CONTINENTAL_CUPS 2.2).
     */
    public static List<List<Long>> regional(List<Long> clubs, int count, Function<Long, String> country,
            RandomSource rng) {
        int groups = Math.max(1, Math.min(count, Math.max(1, clubs.size() / 2)));
        Map<String, List<Long>> units = new LinkedHashMap<>();
        for (Long id : clubs) {
            String k = country.apply(id);
            units.computeIfAbsent(k != null ? k : "#" + id, x -> new ArrayList<>()).add(id);
        }
        List<List<Long>> order = new ArrayList<>(units.values());
        if (rng != null) {
            for (int i = order.size() - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                List<Long> t = order.get(i);
                order.set(i, order.get(j));
                order.set(j, t);
            }
        }
        order.sort((a, b) -> b.size() - a.size()); // stable: equal sizes keep the shuffled order
        int cap = (clubs.size() + groups - 1) / groups;
        List<List<Long>> out = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            out.add(new ArrayList<>());
        }
        for (List<Long> unit : order) {
            List<Long> smallest = smallest(out);
            if (smallest.size() + unit.size() <= cap) {
                smallest.addAll(unit);
            } else {
                for (Long id : unit) {
                    smallest(out).add(id);
                }
            }
        }
        out.removeIf(List::isEmpty);
        return out;
    }

    private static List<Long> smallest(List<List<Long>> groups) {
        List<Long> best = groups.get(0);
        for (List<Long> g : groups) {
            if (g.size() < best.size()) {
                best = g;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------ results

    /**
     * A groups match was played: its section's table again (or the play-off's winner placed above the loser); a
     * stage whose matches and play-offs are all played sends its qualifiers on (the next groups stage, with the
     * holders when it is marked so, or the knockout).
     *
     * @return the play-off's winner once decided, else null
     */
    static Long afterMatch(SaveGame game, Competition comp, CompetitionEdition e, ContinentalCompetitions.Competition c,
            Match match, RandomSource random, ContinentalCompetitions data) {
        int start = ContinentalCups.startYearOf(e.getStartDate().toLocalDate(), c.seasonKey());
        Stage stage = stage(c, start, match.getRound());
        CupSection section = section(e, match.getBracketPath());
        if (stage == null || section == null) {
            Log.warn(Log.ENGINE_CUP, "ContinentalGroups", "No stage or section for " + match.getBracketPath());
            return null;
        }
        Long winner = null;
        if (PLAYOFF.matcher(match.getBracketPath()).matches()) {
            winner = playoff(game, match, stage, start, random);
            Long loser = winner.equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
            section.setRows(placeAbove(section.getRows(), winner, loser));
        } else {
            retable(game, e, section, stage);
        }
        proceed(game, comp, e, c, stage, start, match.getMatchDateTime() != null
                ? match.getMatchDateTime().toLocalDate() : game.getGameDate().toLocalDate(), random, data);
        return winner;
    }

    /** The play-off's winner: the score, else the steps after the play-off (extra time added here, then the coin). */
    private static Long playoff(SaveGame game, Match m, Stage stage, int start, RandomSource random) {
        TieRules rules = stage.playoffRules();
        while (true) {
            List<TieResolver.Played> played = ContinentalCups.played(List.of(m));
            TieResolver.Decision d = TieResolver.resolve(rules, played, null, start, random);
            if (d.kind == TieResolver.Kind.EXTRA_TIME) {
                ContinentalCups.extraTime(game, m, random);
                continue;
            }
            if (d.kind == TieResolver.Kind.SHOOTOUT) { // ER66-09
                PenaltyShootout.record(m, PenaltyShootout.playAfter(null, m, random));
                continue;
            }
            boolean aWins = d.kind == TieResolver.Kind.SHARED || d.kind == TieResolver.Kind.REPLAY || d.aWins;
            return aWins ? m.getHomeClubId() : m.getAwayClubId();
        }
    }

    /** The section's table from its played matches (the stage's points and order). */
    static void retable(SaveGame game, CompetitionEdition e, CupSection section, Stage stage) {
        List<CupGroups.Result> results = new ArrayList<>();
        for (Match m : sectionMatches(game, e, section.getNumber())) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                results.add(new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(),
                        m.getAwayGoals()));
            }
        }
        section.setRows(CupGroups.table(section.getClubIds(), results, stage.points(), stage.order(), nameOf(game)));
    }

    /** The rows with {@code winner} directly above {@code loser} when it stood below (positions renumbered). */
    static List<LeagueStandingRow> placeAbove(List<LeagueStandingRow> rows, Long winner, Long loser) {
        int w = -1;
        int l = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (winner.equals(rows.get(i).getClubId())) {
                w = i;
            } else if (loser.equals(rows.get(i).getClubId())) {
                l = i;
            }
        }
        if (w < 0 || l < 0 || w < l) {
            return rows;
        }
        List<LeagueStandingRow> order = new ArrayList<>(rows);
        LeagueStandingRow moved = order.remove(w);
        order.add(l, moved);
        List<LeagueStandingRow> out = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            LeagueStandingRow x = order.get(i);
            out.add(LeagueStandingRow.of(i + 1, x.getClubId(), val(x.getPlayed()), val(x.getWon()), val(x.getDrawn()),
                    val(x.getLost()), val(x.getGoalsFor()), val(x.getGoalsAgainst()), val(x.getPoints())));
        }
        return out;
    }

    private static int val(Integer v) {
        return v != null ? v : 0;
    }

    /** The stage's next step once every match of its sections is played: play-offs, then the next stage. */
    private static void proceed(SaveGame game, Competition comp, CompetitionEdition e,
            ContinentalCompetitions.Competition c, Stage stage, int start, LocalDate today, RandomSource random,
            ContinentalCompetitions data) {
        if (e.getDrawnRounds() == null || e.getDrawnRounds() != stage.round()) {
            return; // an older stage's match, or the next stage already drawn
        }
        List<CupSection> sections = sectionsOf(game, e, stage.round());
        boolean waiting = false;
        for (CupSection s : sections) {
            for (Match m : sectionMatches(game, e, s.getNumber())) {
                waiting |= !Boolean.TRUE.equals(m.getIsPlayed());
            }
        }
        if (waiting) {
            return;
        }
        for (CupSection s : sections) {
            Match po = playoffOf(game, e, s.getNumber());
            if (po == null && needsPlayoff(s, stage)) {
                po = makePlayoff(game, comp, e, c, s, stage, today, data);
            }
            waiting |= po != null && !Boolean.TRUE.equals(po.getIsPlayed());
        }
        if (waiting) {
            return;
        }
        List<Long> qualifiers = CupGroups.qualifiers(sections, stage.qualify());
        Stage next = stage(c, start, stage.round() + 1);
        if (next == null) {
            if (!qualifiers.isEmpty()) {
                e.setChampionsId(qualifiers.get(0));
                e.setRunnersUpId(qualifiers.size() > 1 ? qualifiers.get(1) : null);
            }
            return;
        }
        List<Long> pool = new ArrayList<>(qualifiers);
        if (next.holders()) {
            for (Long h : e.getExemptClubsIds()) {
                if (!pool.contains(h)) {
                    pool.add(h);
                }
            }
            e.getExemptClubsIds().clear();
        }
        Log.info(Log.ENGINE_CUP, "ContinentalGroups", e.getName() + ": " + ContinentalCups.roundName(c, stage.round())
                + " over, " + pool.size() + " clubs into the " + ContinentalCups.roundName(c, next.round()));
        if (next.groups()) {
            drawStage(game, comp, e, c, next, pool, today, random, data);
        } else {
            e.getExemptClubsIds().clear();
            ContinentalCups.draw(game, comp, e, c, next.round(), pool, today, random, data);
        }
    }

    /** True when the clubs at the qualifying place and the one below are level on points and the stage plays it off. */
    static boolean needsPlayoff(CupSection s, Stage stage) {
        int q = stage.qualify();
        List<LeagueStandingRow> rows = s.getRows();
        return stage.tie().contains("PLAYOFF_NEUTRAL") && q >= 1 && rows.size() > q
                && val(rows.get(q - 1).getPoints()) == val(rows.get(q).getPoints());
    }

    private static Match makePlayoff(SaveGame game, Competition comp, CompetitionEdition e,
            ContinentalCompetitions.Competition c, CupSection s, Stage stage, LocalDate today,
            ContinentalCompetitions data) {
        int q = stage.qualify();
        Long a = s.getRows().get(q - 1).getClubId();
        Long b = s.getRows().get(q).getClubId();
        LocalDate day = today.plusDays(7).with(java.time.temporal.TemporalAdjusters.nextOrSame(c.calendar().weekday()));
        while (!com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.isFree(game, a, day)
                || !com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.isFree(game, b, day)) {
            day = day.plusWeeks(1);
        }
        Match m = ContinentalCups.match(game, comp, e, stage.round(), 1, a, b, day, "G" + s.getNumber() + "PO");
        ContinentalCups.schedule(game, m);
        ContinentalCalendar.refixClashes(game, m, ContinentalCalendar.reservations(game, data));
        Log.info(Log.ENGINE_CUP, "ContinentalGroups", e.getName() + ": group " + s.getNumber()
                + " level on points at the qualifying place, play-off on " + day);
        return m;
    }

    // ------------------------------------------------------------------------------------------ lookups

    private static CupSection section(CompetitionEdition e, String path) {
        java.util.regex.Matcher m = SECTION.matcher(path);
        if (!m.matches()) {
            m = PLAYOFF.matcher(path);
            if (!m.matches()) {
                return null;
            }
        }
        int number = Integer.parseInt(m.group(1));
        for (CupSection s : e.getSections()) {
            if (s.getNumber() == number) {
                return s;
            }
        }
        return null;
    }

    /** The sections whose matches are of round {@code round}, in number order. */
    static List<CupSection> sectionsOf(SaveGame game, CompetitionEdition e, int round) {
        List<CupSection> out = new ArrayList<>();
        for (CupSection s : e.getSections()) {
            List<Match> ms = sectionMatches(game, e, s.getNumber());
            if (!ms.isEmpty() && ms.get(0).getRound() != null && ms.get(0).getRound() == round) {
                out.add(s);
            }
        }
        return out;
    }

    /** The section's league matches (not its play-off), by id. */
    static List<Match> sectionMatches(SaveGame game, CompetitionEdition e, int number) {
        List<Match> out = new ArrayList<>();
        String prefix = "G" + number + "M";
        for (Match m : ContinentalCups.matches(game, e)) {
            String p = m.getBracketPath();
            if (p != null && p.startsWith(prefix) && SECTION.matcher(p).matches()) {
                out.add(m);
            }
        }
        return out;
    }

    private static Match playoffOf(SaveGame game, CompetitionEdition e, int number) {
        for (Match m : ContinentalCups.matches(game, e)) {
            if (("G" + number + "PO").equals(m.getBracketPath())) {
                return m;
            }
        }
        return null;
    }

    private static Function<Long, String> nameOf(SaveGame game) {
        return id -> {
            Club c = game.getClubById(id);
            return c != null ? c.getName() : null;
        };
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            out.add(x.asString());
        }
        return Collections.unmodifiableList(out);
    }
}
