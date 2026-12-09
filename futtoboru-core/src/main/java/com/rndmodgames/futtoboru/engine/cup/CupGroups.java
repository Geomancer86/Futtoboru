package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.cup.CupStructure.Stage;
import com.rndmodgames.futtoboru.engine.era.TableRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * C2-12 (COMPETITIONS_V2 2.3, D73): a cup's {@code groups} stage. The entrants are drawn into sections
 * ({@link #draw}), each section plays a mini-league ({@link #fixtures}, {@link #table} with the table rules of C2-06:
 * points and a {@link TieBreaker} order), the first {@code qualify} of each section go on ({@link #qualifiers}) into
 * the knockout named by {@code then}, played tie by tie through the one {@link TieResolver} ({@link #knockout}). When
 * the qualifiers overfill the {@code then} round a preliminary round plays it down (the Scottish League Cup's
 * supplementary round of 1965-66: nine section winners, eight quarter-finalists). AI clubs and the player's go through
 * the same calls: a match is a {@link Play} the caller supplies (the instant result in a career, data in a test).
 * Cups without a groups stage never reach this class.
 */
public final class CupGroups {

    /** The stream the draw of the sections and of the knockout takes from (forked by the caller). */
    public static final String DRAW_STREAM = "cup-groups-draw";

    /** Points and order when neither the stage nor the cup's {@code table} block gives them (placeholder, D30). */
    static final int[] DEFAULT_POINTS = { 2, 1, 0 };
    static final List<TieBreaker> DEFAULT_ORDER = List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE,
            TieBreaker.GOALS_SCORED, TieBreaker.ALPHABETICAL);

    private CupGroups() {
    }

    /** A played section match. */
    public record Result(long home, long away, int homeGoals, int awayGoals) {
    }

    /** One match: the goals of each side ({@code extraTime}: the goals of the extra half hour only). */
    @FunctionalInterface
    public interface Play {
        int[] play(long home, long away, String round, boolean neutral, boolean extraTime);
    }

    /** A decided knockout tie. */
    public record Tie(String round, long a, long b, long winner, String how, int matches) {
    }

    /** What the edition came to. */
    public record Outcome(List<CupSection> sections, List<Long> qualifiers, List<Tie> ties, Long champion,
            Long runnerUp) {
    }

    // ------------------------------------------------------------------------------------------------ sections

    /**
     * Draws the entrants into sections of the stage's size: {@code n / size} sections, the clubs over spread one each
     * to the last sections (37 clubs in fours: eight of four and one of five). {@code open}: shuffled;
     * {@link CupStructure#LEVEL}: by {@code strength} (smaller first; the drawn order on equal strength), so the top
     * level's clubs fill the first sections; {@code fixed}: as given.
     */
    public static List<CupSection> draw(Stage stage, List<Long> entrants, ToDoubleFunction<Long> strength,
            RandomSource rng) {
        List<Long> order = new ArrayList<>(entrants);
        String kind = stage.draw() != null ? stage.draw() : CupStructure.OPEN;
        if (!"fixed".equals(kind)) {
            Collections.sort(order);
            shuffle(order, rng);
            if (CupStructure.LEVEL.equals(kind) && strength != null) {
                Map<Long, Double> s = new HashMap<>();
                for (Long id : order) {
                    s.put(id, strength.applyAsDouble(id));
                }
                order.sort(Comparator.comparing(s::get));
            }
        }
        return sections(stage, order);
    }

    /** The sections of clubs already in draw order (consecutive runs, sized as {@link #draw} says). */
    public static List<CupSection> sections(Stage stage, List<Long> drawn) {
        int n = drawn.size();
        int size = Math.max(2, stage.groupSize());
        int count = Math.max(1, n / size);
        int base = n / count;
        int over = n % count;
        List<CupSection> out = new ArrayList<>();
        int at = 0;
        for (int i = 0; i < count; i++) {
            int len = base + (i >= count - over ? 1 : 0);
            List<Long> clubs = drawn.subList(at, Math.min(n, at + len));
            at += len;
            CupSection section = new CupSection(i + 1, clubs, legsOf(stage, clubs.size()), Math.max(1, stage.qualify()));
            section.setRows(table(section.getClubIds(), List.of(), DEFAULT_POINTS, List.of(TieBreaker.LOTS), null));
            out.add(section);
        }
        return out;
    }

    /** The legs a section of {@code clubs} plays: the stage's, one when two would pass {@code maxMatches} a club. */
    public static int legsOf(Stage stage, int clubs) {
        int legs = stage.legs() == 1 ? 1 : 2;
        if (legs == 2 && stage.maxMatches() > 0 && 2 * (clubs - 1) > stage.maxMatches()) {
            return 1;
        }
        return legs;
    }

    /**
     * A section's matches, home first, matchday by matchday (the circle method; the second leg the same days with
     * home and away swapped).
     */
    public static List<long[]> fixtures(CupSection section) {
        List<long[]> out = new ArrayList<>();
        for (List<long[]> day : matchdays(section)) {
            out.addAll(day);
        }
        return out;
    }

    /**
     * SLC-65: a section's matches grouped by matchday, in playing order (the first leg's days, then the second leg's
     * with home and away swapped); a club with a rest day is simply absent from that day.
     */
    public static List<List<long[]>> matchdays(CupSection section) {
        List<Long> clubs = new ArrayList<>(section.getClubIds());
        if (clubs.size() % 2 == 1) {
            clubs.add(null); // a rest day
        }
        int m = clubs.size();
        List<List<long[]>> first = new ArrayList<>();
        for (int day = 0; day < m - 1; day++) {
            List<long[]> today = new ArrayList<>();
            for (int i = 0; i < m / 2; i++) {
                Long x = clubs.get(i);
                Long y = clubs.get(m - 1 - i);
                if (x != null && y != null) {
                    today.add(day % 2 == 0 ? new long[] { x, y } : new long[] { y, x });
                }
            }
            first.add(today);
            clubs.add(1, clubs.remove(m - 1));
        }
        List<List<long[]>> out = new ArrayList<>(first);
        if (section.getLegs() == 2) {
            for (List<long[]> day : first) {
                List<long[]> back = new ArrayList<>();
                for (long[] f : day) {
                    back.add(new long[] { f[1], f[0] });
                }
                out.add(back);
            }
        }
        return out;
    }

    /**
     * A section's table from its results: points {@code points} (win, draw, loss), order by {@code order}
     * ({@link TieBreaker}s; head to head falls through, lots by club id, names last).
     */
    public static List<LeagueStandingRow> table(List<Long> clubs, List<Result> results, int[] points,
            List<TieBreaker> order, Function<Long, String> name) {
        Map<Long, int[]> f = new LinkedHashMap<>(); // played, won, drawn, lost, for, against
        for (Long c : clubs) {
            f.put(c, new int[6]);
        }
        for (Result r : results) {
            int[] h = f.get(r.home());
            int[] a = f.get(r.away());
            if (h == null || a == null) {
                continue;
            }
            h[0]++;
            a[0]++;
            h[4] += r.homeGoals();
            h[5] += r.awayGoals();
            a[4] += r.awayGoals();
            a[5] += r.homeGoals();
            if (r.homeGoals() > r.awayGoals()) {
                h[1]++;
                a[3]++;
            } else if (r.homeGoals() < r.awayGoals()) {
                a[1]++;
                h[3]++;
            } else {
                h[2]++;
                a[2]++;
            }
        }
        int[] pts = points != null && points.length == 3 ? points : DEFAULT_POINTS;
        Map<Long, Integer> p = new HashMap<>();
        for (Map.Entry<Long, int[]> e : f.entrySet()) {
            int[] x = e.getValue();
            p.put(e.getKey(), x[1] * pts[0] + x[2] * pts[1] + x[3] * pts[2]);
        }
        Comparator<Long> cmp = Comparator.comparing((Long c) -> -p.get(c));
        for (TieBreaker t : order != null ? order : DEFAULT_ORDER) {
            cmp = cmp.thenComparing(breaker(t, f, name));
        }
        cmp = cmp.thenComparing(Comparator.naturalOrder());
        List<Long> sorted = new ArrayList<>(clubs);
        sorted.sort(cmp);
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Long c = sorted.get(i);
            int[] x = f.get(c);
            rows.add(LeagueStandingRow.of(i + 1, c, x[0], x[1], x[2], x[3], x[4], x[5], p.get(c)));
        }
        return rows;
    }

    private static Comparator<Long> breaker(TieBreaker t, Map<Long, int[]> f, Function<Long, String> name) {
        switch (t) {
        case GOAL_DIFFERENCE:
            return Comparator.comparing((Long c) -> -(f.get(c)[4] - f.get(c)[5]));
        case GOAL_AVERAGE:
            return Comparator.comparing((Long c) -> -goalAverage(f.get(c)[4], f.get(c)[5]));
        case GOALS_SCORED:
            return Comparator.comparing((Long c) -> -f.get(c)[4]);
        case GOALS_CONCEDED:
            return Comparator.comparing((Long c) -> f.get(c)[5]);
        case WINS:
            return Comparator.comparing((Long c) -> -f.get(c)[1]);
        case ALPHABETICAL:
            return Comparator.comparing((Long c) -> name != null && name.apply(c) != null
                    ? name.apply(c).toLowerCase(Locale.ROOT) : "");
        case LOTS:
            return Comparator.naturalOrder();
        default: // POINTS (already first), HEAD_TO_HEAD*: fall through to the next word
            return (a, b) -> 0;
        }
    }

    /** Goals for over goals against; none conceded ranks above any average, by goals scored. */
    static double goalAverage(int gf, int ga) {
        return ga == 0 ? 1_000_000.0 + gf : (double) gf / ga;
    }

    /** The table rules of the stage: its own points and order, else the cup's {@code table} block, else 2-1-0, GA. */
    public static int[] pointsOf(Stage stage, TableRules cupTable) {
        if (stage.points() != null) {
            return stage.points();
        }
        return cupTable != null ? cupTable.points() : DEFAULT_POINTS;
    }

    public static List<TieBreaker> orderOf(Stage stage, TableRules cupTable) {
        if (stage.order() != null && !stage.order().isEmpty()) {
            List<TieBreaker> out = new ArrayList<>();
            for (String w : stage.order()) {
                try {
                    out.add(TieBreaker.valueOf(w.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    // an unknown word is skipped, as TableRules does
                }
            }
            if (!out.contains(TieBreaker.ALPHABETICAL)) {
                out.add(TieBreaker.ALPHABETICAL);
            }
            return out;
        }
        return cupTable != null ? cupTable.order() : DEFAULT_ORDER;
    }

    /** The section winners in section order, then the runners-up, ... down to {@code qualify} places. */
    public static List<Long> qualifiers(List<CupSection> sections, int qualify) {
        List<Long> out = new ArrayList<>();
        for (int place = 0; place < Math.max(1, qualify); place++) {
            for (CupSection s : sections) {
                if (place < s.getRows().size()) {
                    out.add(s.getRows().get(place).getClubId());
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ knockout

    /** The clubs the {@code then} round holds (QF 8, SF 4, F 2; a numbered round or none: 0, the bracket decides). */
    static int slots(String then) {
        if (then == null) {
            return 0;
        }
        switch (then.trim().toUpperCase(Locale.ROOT)) {
        case "QF":
            return 8;
        case "SF":
            return 4;
        case "F":
            return 2;
        default:
            return 0;
        }
    }

    /**
     * The knockout of {@code clubs} (in drawn order): a bracket of the largest power of two the {@code then} round and
     * the clubs allow; the clubs over it play a preliminary round first (the last drawn). Each tie is played under
     * {@code rulesFor(round token)} and decided by {@link TieResolver}.
     */
    public static List<Tie> knockout(List<Long> clubs, String then, Function<String, TieRules> rulesFor, Play play,
            int seasonYear, RandomSource rng) {
        List<Tie> ties = new ArrayList<>();
        if (clubs.size() < 2) {
            return ties;
        }
        int bracket = Integer.highestOneBit(clubs.size());
        int s = slots(then);
        if (s > 0 && s < bracket) {
            bracket = s;
        }
        int prelim = clubs.size() - bracket;
        while (prelim * 2 > clubs.size()) { // more over than a round can play down: a smaller bracket
            bracket /= 2;
            prelim = clubs.size() - bracket;
        }
        int rounds = Integer.numberOfTrailingZeros(bracket) + (prelim > 0 ? 1 : 0);
        long[] matchId = { 1 };
        List<Long> alive = new ArrayList<>(clubs);
        int round = 1;
        if (prelim > 0) {
            List<Long> through = new ArrayList<>(alive.subList(0, alive.size() - 2 * prelim));
            List<Long> playing = alive.subList(alive.size() - 2 * prelim, alive.size());
            String token = TieRules.roundToken(round, rounds);
            for (int i = 0; i < playing.size(); i += 2) {
                Tie t = tie(token, playing.get(i), playing.get(i + 1), rulesFor, play, seasonYear, rng, matchId);
                ties.add(t);
                through.add(t.winner());
            }
            alive = through;
            round++;
        }
        while (alive.size() > 1) {
            String token = TieRules.roundToken(round, rounds);
            List<Long> next = new ArrayList<>();
            for (int i = 0; i + 1 < alive.size(); i += 2) {
                Tie t = tie(token, alive.get(i), alive.get(i + 1), rulesFor, play, seasonYear, rng, matchId);
                ties.add(t);
                next.add(t.winner());
            }
            alive = next;
            round++;
        }
        return ties;
    }

    /** One tie, match by match, until the resolver decides it (a shared honour goes to side A: a cup needs one). */
    static Tie tie(String token, long a, long b, Function<String, TieRules> rulesFor, Play play, int seasonYear,
            RandomSource rng, long[] matchId) {
        TieRules rules = rulesFor != null ? rulesFor.apply(token) : null;
        if (rules == null) {
            rules = TieRules.of(1, Integer.MAX_VALUE, "EXTRA_TIME", "REPLAY:SWAP*");
        }
        List<TieResolver.Played> played = new ArrayList<>();
        boolean aHome = true;
        boolean neutral = false;
        while (true) {
            int[] g = aHome ? play.play(a, b, token, neutral, false) : play.play(b, a, token, neutral, false);
            int ga = aHome ? g[0] : g[1];
            int gb = aHome ? g[1] : g[0];
            played.add(new TieResolver.Played(matchId[0]++, aHome, ga, gb, false));
            TieResolver.Decision d = TieResolver.resolve(rules, played, null, seasonYear, rng);
            while (d.kind == TieResolver.Kind.EXTRA_TIME) {
                int[] e = aHome ? play.play(a, b, token, neutral, true) : play.play(b, a, token, neutral, true);
                TieResolver.Played last = played.remove(played.size() - 1);
                played.add(new TieResolver.Played(last.matchId, aHome, ga + (aHome ? e[0] : e[1]),
                        gb + (aHome ? e[1] : e[0]), true));
                d = TieResolver.resolve(rules, played, null, seasonYear, rng);
            }
            if (d.kind == TieResolver.Kind.SHOOTOUT) {
                // ER66-09: a background tie has no sheets: even sides at the spot, on the tie's own stream
                TieResolver.Played last = played.remove(played.size() - 1);
                PenaltyShootout.Result r = PenaltyShootout.play(PenaltyShootout.even(), PenaltyShootout.even(),
                        rng.fork(PenaltyShootout.STREAM + last.matchId));
                int sa = aHome ? r.home() : r.away();
                int sb = aHome ? r.away() : r.home();
                played.add(new TieResolver.Played(last.matchId, last.aHome, last.goalsA, last.goalsB, last.extraTime,
                        sa, sb));
                d = TieResolver.resolve(rules, played, null, seasonYear, rng);
            }
            switch (d.kind) {
            case DECIDED:
                return new Tie(token, a, b, d.aWins ? a : b, d.how, played.size());
            case SHARED:
                return new Tie(token, a, b, a, "SHARED", played.size());
            case NEXT_LEG:
                aHome = !aHome;
                break;
            case REPLAY:
                if (d.venue == TieRules.Venue.NEUTRAL) {
                    neutral = true;
                } else if (d.venue == TieRules.Venue.SWAP && !neutral) {
                    aHome = !aHome;
                }
                break;
            default:
                return new Tie(token, a, b, a, String.valueOf(d.kind), played.size());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ edition

    /**
     * Plays an edition with a groups stage to a winner: the sections (drawn now unless the edition already holds
     * them), every section match through {@code play}, the tables kept on the edition, the qualifiers drawn into the
     * knockout and played out; the champion and runner-up set on the edition.
     *
     * @param cupTable the cup's {@code table} block for the season (null: the stage's or the defaults)
     * @param rulesFor the tie rules of a knockout round token (null rules: a single match, extra time, replays)
     * @param name club names for the alphabetical last word
     * @param strength the level draw's order (null for an open draw)
     */
    public static Outcome playEdition(Stage stage, CompetitionEdition edition, TableRules cupTable,
            Function<String, TieRules> rulesFor, Play play, int seasonYear, Function<Long, String> name,
            ToDoubleFunction<Long> strength, RandomSource rng) {
        RandomSource draw = rng != null ? rng.fork(DRAW_STREAM) : null;
        List<CupSection> sections = edition.getSections();
        if (sections.isEmpty()) {
            sections = draw(stage, edition.getParticipantClubsIds(), strength, draw);
            edition.setSections(sections);
        }
        int[] points = pointsOf(stage, cupTable);
        List<TieBreaker> order = orderOf(stage, cupTable);
        for (CupSection s : sections) {
            List<Result> results = new ArrayList<>();
            for (long[] f : fixtures(s)) {
                int[] g = play.play(f[0], f[1], stage.rounds(), false, false);
                results.add(new Result(f[0], f[1], g[0], g[1]));
            }
            s.setRows(table(s.getClubIds(), results, points, order, name));
        }
        List<Long> qualifiers = qualifiers(sections, stage.qualify());
        List<Long> drawn = new ArrayList<>(qualifiers);
        shuffle(drawn, draw);
        List<Tie> ties = knockout(drawn, stage.then(), rulesFor, play, seasonYear, rng);
        Long champion = null;
        Long runnerUp = null;
        if (!ties.isEmpty()) {
            Tie fin = ties.get(ties.size() - 1);
            champion = fin.winner();
            runnerUp = fin.winner() == fin.a() ? fin.b() : fin.a();
        } else if (qualifiers.size() == 1) {
            champion = qualifiers.get(0);
        }
        edition.setChampionsId(champion);
        edition.setRunnersUpId(runnerUp);
        return new Outcome(sections, qualifiers, ties, champion, runnerUp);
    }

    private static void shuffle(List<Long> list, RandomSource rng) {
        if (rng == null) {
            return;
        }
        for (int i = list.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Long t = list.get(i);
            list.set(i, list.get(j));
            list.set(j, t);
        }
    }
}
