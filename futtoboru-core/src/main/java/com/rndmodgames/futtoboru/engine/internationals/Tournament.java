package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * H-14a (D82 Q-10), generalised by H-14d (D80): an international tournament (the 1966 World Cup, any other by data)
 * played in the background of a career. The fixtures (the sides, the groups as drawn, venues and days) are data
 * ({@code internationals/tournament_*.json}, one competition id on each fixture); the competition record
 * ({@code internationals/competitions.json}) holds its period name, call-up rules and final replay; the results are a
 * seeded model from the sides' strengths (placeholder, D30), a pure function of the career seed, so it needs no saved
 * state and the same career always gets the same winner. Real results are never read (D17). No squads yet: H-14b
 * (call-ups from the player's clubs, fame on return) reads {@link Result#finalist} / {@link Result#sides} and
 * {@link Result#opens()} to know the day the men leave. NAT-08: a career plays each edition from its fixtures as a
 * saved {@link TournamentState} ({@link TournamentPlay}, {@link #all(SaveGame)}); the seeded model stays for editions
 * over before the career began and for one an older save had under way.
 */
public final class Tournament {

    private static Object cachedData; // GameData.keyOf: never the data itself
    private static long cachedSeed;
    private static List<Result> cached;

    /** Placeholder (D30): mean goals of a match, both sides together. */
    static final double MEAN_GOALS = 2.6;
    /** Placeholder (D30): Elo-style spread of the sides' strengths (0..1) in the goal split. */
    static final double STRENGTH_SPREAD = 4.0;
    /** Placeholder (D30): England played at home (the host's edge, as strength). */
    static final double HOST_EDGE = 0.06;

    /**
     * NAT-FMT-COPA: one leg of a two-leg tie: the tie's key (the second leg's), 1 or 2, and how a tie level after both
     * legs is decided, in order ({@code points}, {@code goal-difference}, {@code playoff}, {@code lots}; lots always
     * close it).
     */
    public record Leg(String tie, int n, List<String> decide) {
    }

    /**
     * A fixture of the data. {@code home}/{@code away} are countries (group) or null with slots (knockout);
     * {@code leg} is null for a single match.
     */
    public record Fixture(String id, String competition, String stage, String group, LocalDate date, String home,
            String away, String homeSlot, String awaySlot, String venue, Leg leg) {

        public Fixture(String id, String competition, String stage, String group, LocalDate date, String home,
                String away, String homeSlot, String awaySlot, String venue) {
            this(id, competition, stage, group, date, home, away, homeSlot, awaySlot, venue, null);
        }

        /** True for the first leg of a two-leg tie: a draw stands, the tie is decided in the second leg. */
        public boolean firstLeg() {
            return leg != null && leg.n() == 1;
        }

        /** True when the match must have a winner: a knock-out match or the second leg of a tie. */
        public boolean decides() {
            return !groupLike(stage) && !firstLeg();
        }

        /** NAT-FMT-COPA: true for the play-off of a two-leg tie (played only when the legs leave the tie level). */
        public boolean playoff() {
            return leg != null && leg.n() == PLAYOFF_LEG;
        }

        /** True for a match played on neither side's ground whatever the edition: a tie's or a group's play-off. */
        public boolean neutral() {
            return playoff() || GROUP_PLAY_OFF.equals(stage);
        }
    }

    /** NAT66C-01b: the stage of the deciding match of a group whose leaders end level on points. */
    static final String GROUP_PLAY_OFF = "play-off";

    /** NAT-FMT-COPA: the {@link Leg#n()} of a two-leg tie's play-off fixture. */
    public static final int PLAYOFF_LEG = 3;

    /**
     * NAT-FMT-COPA: how a two-leg tie ended: the winner (null while a play-off is still to be played), and whether a
     * play-off or lots decided it.
     */
    record TieOutcome(String winner, boolean playoff, boolean lots) {
        boolean pending() {
            return winner == null;
        }
    }

    /**
     * NAT-FMT-COPA: decides a two-leg tie. {@code a} is the first leg's home side, {@code b} the second leg's;
     * {@code first} is the first leg's score (a, b), {@code second} the second leg's (b, a). The steps of
     * {@code decide} run in order: {@code points} (two for a win), {@code goal-difference} (aggregate),
     * {@code playoff} (the play-off's winner, null when level; a null {@code playoff} supplier means the play-off is
     * still to be played: the outcome is pending); lots close it. No step given: the aggregate, then lots.
     */
    static TieOutcome decideTie(List<String> decide, String a, String b, int[] first, int[] second,
            java.util.function.Supplier<String> playoff, java.util.function.BooleanSupplier lot) {
        int pa = points(first[0], first[1]) + points(second[1], second[0]);
        int pb = points(first[1], first[0]) + points(second[0], second[1]);
        int gd = first[0] + second[1] - first[1] - second[0];
        List<String> steps = decide == null || decide.isEmpty() ? List.of("goal-difference") : decide;
        for (String step : steps) {
            if ("points".equals(step) && pa != pb) {
                return new TieOutcome(pa > pb ? a : b, false, false);
            }
            if (("goal-difference".equals(step) || "aggregate".equals(step)) && gd != 0) {
                return new TieOutcome(gd > 0 ? a : b, false, false);
            }
            if ("playoff".equals(step)) {
                if (playoff == null) {
                    return new TieOutcome(null, false, false); // level: the play-off, on its own day, decides
                }
                String w = playoff.get();
                if (w != null) {
                    return new TieOutcome(w, true, false);
                }
            }
        }
        return new TieOutcome(lot.getAsBoolean() ? a : b, false, true);
    }

    /** NAT-FMT-COPA: the fixture id of a tie's second leg (the tie's key). */
    static String tieId(Fixture f) {
        return f.competition() + "-" + f.leg().tie();
    }

    /** NAT-FMT-COPA: the fixture id of a tie's play-off. */
    static String playoffId(Fixture f) {
        return tieId(f) + "p";
    }

    /**
     * NAT-FMT-COPA: the schedule as a result shows it: a tie's play-off is dropped once the second leg settled the
     * tie, and a fixture with no venue (a no-host edition's knock-out) gets its home side's ground once that is known.
     */
    private static List<Fixture> shown(GameData data, Result r) {
        List<Fixture> out = new ArrayList<>();
        NationalData national = data == null ? null : NationalData.of(data);
        for (Fixture f : r.schedule()) {
            if (f.playoff()) {
                Played second = r.played(tieId(f));
                if (second != null && second.winner() != null) {
                    continue;
                }
            }
            String home = r.host() == null && (f.venue() == null || f.venue().isEmpty()) ? r.side(f, true) : null;
            if (home != null && national != null) {
                out.add(new Fixture(f.id(), f.competition(), f.stage(), f.group(), f.date(), f.home(), f.away(),
                        f.homeSlot(), f.awaySlot(), TournamentGen.ground(national.sides(), home), f.leg()));
            } else {
                out.add(f);
            }
        }
        return out;
    }

    /** The result with its schedule as shown ({@link #shown}). */
    private static Result withShown(GameData data, Result r) {
        return new Result(r.tables(), r.matches(), r.winner(), r.runnerUp(), r.host(), r.competition(), r.meta(),
                List.copyOf(shown(data, r)));
    }

    private static int points(int f, int a) {
        return f > a ? 2 : f == a ? 1 : 0;
    }

    /**
     * A played match: country ids, goals after 90 minutes and after extra time (equal to the first when none was
     * played), the winner (by lots when {@code lots}) and the 1966 tie-break path taken.
     */
    public record Played(Fixture fixture, String home, String away, int homeGoals, int awayGoals, int homeEt, int awayEt,
            boolean extraTime, boolean replay, boolean lots, String winner) {
    }

    /** One line of a group table. */
    public record Row(String country, int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst,
            int points) {
        public double goalAverage() {
            return goalsAgainst == 0 ? (goalsFor == 0 ? 0 : 1000.0 + goalsFor) : (double) goalsFor / goalsAgainst;
        }
    }

    /**
     * Everything the tournament decided so far: the group tables, the matches played (all of them on the seeded
     * model; those played up to today on a saved edition, NAT-08), the champions (null until the final is played),
     * and the whole fixture list of the data ({@code schedule}).
     */
    public record Result(Map<String, List<Row>> tables, List<Played> matches, String winner, String runnerUp,
            String host, String competition, NationalData.Competition meta, List<Fixture> schedule) {
        /** The competition's call-up and format rules (the placeholder defaults when its record is missing). */
        public NationalData.Rules rules() {
            return meta == null ? NationalData.Rules.DEFAULT : meta.rules();
        }

        /** The name the tournament bore on {@code day}: the period name (nameHistory), else its record's name. */
        public String name(LocalDate day) {
            return meta == null ? competition : meta.nameOn(day);
        }

        /** NAT-10: a round-robin of the data (the Home Championship): a table and a title, no World Cup rounds or call-ups. */
        public boolean roundRobin() {
            return meta != null && ("round-robin".equals(meta.kind()) || qualifying());
        }

        /** NAT-11: the qualifying of an edition (generated): played and kept, no finals squad, no screen of its own yet. */
        public boolean qualifying() {
            return meta != null && "qualifying".equals(meta.kind());
        }

        /** H-14b hook: the first day of the tournament. */
        public LocalDate opens() {
            return schedule.get(0).date();
        }

        /** The day of the last fixture (the final). */
        public LocalDate closes() {
            return schedule.get(schedule.size() - 1).date();
        }

        /** True once every fixture is played. */
        public boolean complete() {
            return matches.size() >= schedule.size();
        }

        /** The played match of a fixture, null while it is not played. */
        public Played played(String fixtureId) {
            for (Played p : matches) {
                if (p.fixture().id().equals(fixtureId)) {
                    return p;
                }
            }
            return null;
        }

        /** True when every fixture of {@code stage} (and of {@code group} when not null) is played. */
        public boolean stageDone(String stage, String group) {
            for (Fixture f : schedule) {
                if (f.stage().equals(stage) && (group == null || group.equals(f.group())) && played(f.id()) == null) {
                    return false;
                }
            }
            return true;
        }

        /** True when the group has fixtures and every one of them is played (any group stage). */
        public boolean groupDone(String group) {
            boolean any = false;
            for (Fixture f : schedule) {
                if (groupLike(f.stage()) && group.equals(f.group())) {
                    any = true;
                    if (played(f.id()) == null) {
                        return false;
                    }
                }
            }
            return any;
        }

        /** The names of the first group stage's groups, in the data's order. */
        List<String> firstGroups() {
            List<String> out = new ArrayList<>();
            for (Fixture f : schedule) {
                if ("group".equals(f.stage()) && !out.contains(f.group())) {
                    out.add(f.group());
                }
            }
            return out;
        }

        /** The nth (1-based) best third-placed side of the first group stage once it is over, else null. */
        String bestThird(int n) {
            List<Row> thirds = new ArrayList<>();
            for (String g : firstGroups()) {
                List<Row> t = tables.get(g);
                if (t == null || !groupDone(g)) {
                    return null;
                }
                if (t.size() > 2) {
                    thirds.add(t.get(2));
                }
            }
            thirds.sort(thirds(goalRule(meta)));
            return n >= 1 && n <= thirds.size() ? thirds.get(n - 1).country() : null;
        }

        /**
         * The country a slot names once it is known: "1:A" winner and "2:B" runner-up of a group (either stage),
         * "T:n" the nth best third-placed side, "W:qf1" and "L:sf1" the winner and loser of a match; else null.
         */
        public String resolve(String slot) {
            if (slot == null) {
                return null;
            }
            String[] p = slot.split(":");
            if ("B".equals(p[0])) {
                return p[1]; // NAT-FMT-COPA: a side that byes into a later stage (the holder)
            }
            if ("T".equals(p[0])) {
                return bestThird(Integer.parseInt(p[1]));
            }
            if ("1".equals(p[0]) || "2".equals(p[0])) {
                List<Row> t = tables.get(p[1]);
                return t == null || !groupDone(p[1]) ? null : t.get("1".equals(p[0]) ? 0 : 1).country();
            }
            Played m = byKey(p[1]);
            if (m != null && m.winner() == null && m.fixture().leg() != null) {
                m = byKey(p[1] + "p"); // NAT-FMT-COPA: a level tie is decided by its play-off
            }
            if (m == null || m.winner() == null) {
                return null;
            }
            return "W".equals(p[0]) ? m.winner() : m.winner().equals(m.home()) ? m.away() : m.home();
        }

        /** The country side of a fixture: its named country (group), else its slot's once known. */
        public String side(Fixture f, boolean home) {
            String named = home ? f.home() : f.away();
            return named != null ? named : resolve(home ? f.homeSlot() : f.awaySlot());
        }

        /**
         * H-14b: the day {@code country}'s side goes out: its last match once no fixture still to play can be its
         * (the final for the finalists); while it is still in, the tournament's last day.
         */
        public LocalDate exit(String country) {
            for (Fixture f : schedule) {
                if (played(f.id()) == null && (canBe(f, true, country) || canBe(f, false, country))) {
                    return closes();
                }
            }
            LocalDate last = null;
            for (Played m : matches) {
                if (country.equals(m.home()) || country.equals(m.away())) {
                    LocalDate d = m.fixture().date();
                    if (last == null || d.isAfter(last)) {
                        last = d;
                    }
                }
            }
            return last;
        }

        private boolean canBe(Fixture f, boolean home, String country) {
            String named = home ? f.home() : f.away();
            if (named != null) {
                return named.equals(country);
            }
            String slot = home ? f.homeSlot() : f.awaySlot();
            String known = resolve(slot);
            if (known != null) {
                return known.equals(country);
            }
            String[] p = slot.split(":");
            if ("T".equals(p[0])) {
                return firstGroups().stream().anyMatch(g -> tables.get(g) != null
                        && tables.get(g).stream().anyMatch(r -> r.country().equals(country)));
            }
            if ("1".equals(p[0]) || "2".equals(p[0])) {
                List<Row> t = tables.get(p[1]);
                if (t != null && t.stream().anyMatch(r -> r.country().equals(country))) {
                    return true;
                }
                for (Fixture g : schedule) { // a second-stage group: whoever can still play in it
                    if (groupLike(g.stage()) && p[1].equals(g.group()) && g.home() == null
                            && (canBe(g, true, country) || canBe(g, false, country))) {
                        return true;
                    }
                }
                return false;
            }
            Fixture before = fixtureByKey(p[1]);
            if (before == null) {
                return false;
            }
            Played done = played(before.id());
            if (done != null && done.winner() == null && before.leg() != null) {
                Fixture po = fixtureByKey(p[1] + "p"); // NAT-FMT-COPA: the tie goes to its play-off
                return po != null && played(po.id()) == null && (canBe(po, true, country) || canBe(po, false, country));
            }
            if (done != null) {
                return false; // resolved above when played
            }
            return canBe(before, true, country) || canBe(before, false, country);
        }

        private Played byKey(String key) {
            for (Played m : matches) {
                if (key(m.fixture()).equals(key)) {
                    return m;
                }
            }
            return null;
        }

        private Fixture fixtureByKey(String key) {
            for (Fixture f : schedule) {
                if (key(f).equals(key)) {
                    return f;
                }
            }
            return null;
        }

        /** The finalists: the first group stage's sides, groups in order, then the sides that bye to a later stage. */
        public List<String> sides() {
            List<String> out = new ArrayList<>();
            for (String g : firstGroups()) {
                List<Row> t = tables.get(g);
                if (t != null) {
                    t.forEach(r -> out.add(r.country()));
                }
            }
            for (Fixture f : schedule) {
                for (String slot : new String[] { f.homeSlot(), f.awaySlot() }) {
                    if (slot != null && slot.startsWith("B:") && !out.contains(slot.substring(2))) {
                        out.add(slot.substring(2));
                    }
                }
            }
            return out;
        }

        /**
         * NAT-FMT-COPA: the day of {@code country}'s next match still to be played on or after {@code day} (a fixture
         * that can still be its), else null.
         */
        public LocalDate nextMatch(String country, LocalDate day) {
            for (Fixture f : schedule) {
                if (!f.date().isBefore(day) && played(f.id()) == null
                        && (canBe(f, true, country) || canBe(f, false, country))) {
                    return f.date();
                }
            }
            return null;
        }

        /** The matches of one stage in play order. */
        public List<Played> stage(String stage) {
            List<Played> out = new ArrayList<>();
            for (Played p : matches) {
                if (p.fixture().stage().equals(stage)) {
                    out.add(p);
                }
            }
            return out;
        }

        /** H-14b hook: did this country play in the finals. */
        public boolean finalist(String country) {
            return sides().contains(country);
        }
    }

    private Tournament() {
    }

    /** Best third-placed sides: points, goal average (or difference), goals for, then the country id (a pure order). */
    private static Comparator<Row> thirds(GoalRule rule) {
        return Comparator.comparingInt(Row::points).reversed().thenComparing(goals(rule))
                .thenComparing(Comparator.comparingInt(Row::goalsFor).reversed()).thenComparing(Row::country);
    }

    /** The goal tie-break a competition's {@code tieBreaks} name; what is still level after it goes to lots. */
    enum GoalRule {
        AVERAGE, DIFFERENCE, DIFFERENCE_THEN_SCORED
    }

    private static Comparator<Row> goals(GoalRule rule) {
        Comparator<Row> difference = Comparator.comparingInt((Row r) -> r.goalsFor() - r.goalsAgainst()).reversed();
        return switch (rule) {
        case AVERAGE -> Comparator.comparingDouble(Row::goalAverage).reversed();
        case DIFFERENCE -> difference;
        case DIFFERENCE_THEN_SCORED -> difference.thenComparing(Comparator.comparingInt(Row::goalsFor).reversed());
        };
    }

    /** The rule of the competition's tie-breaks (goal average when they name no goal difference). */
    static GoalRule goalRule(NationalData.Competition meta) {
        List<String> breaks = meta == null ? null : meta.tieBreaks();
        if (breaks == null || !breaks.contains("goal-difference")) {
            return GoalRule.AVERAGE;
        }
        return breaks.contains("goals-scored") ? GoalRule.DIFFERENCE_THEN_SCORED : GoalRule.DIFFERENCE;
    }

    /** NAT-FMT: true for a group stage ("group", "group2"): every side meets every other once, a draw is a draw. */
    static boolean groupLike(String stage) {
        return stage != null && stage.startsWith("group");
    }

    /** The fixtures of one competition of the loaded data (null: all), by day then id (none when no data). */
    public static List<Fixture> fixtures(GameData data, String competition) {
        List<Fixture> out = new ArrayList<>(sourced(data, competition));
        if (data == null || (competition != null && !out.isEmpty())) {
            return out; // NAT-11: a sourced file always wins over a generated edition
        }
        out.addAll(TournamentGen.fixtures(data, competition));
        out.sort(Comparator.comparing(Fixture::date).thenComparing(Fixture::id));
        return out;
    }

    /**
     * NAT-11b: the fixtures of an edition as the career has it: a generated finals whose field was drawn from the
     * qualifying ({@link TournamentState#getField()}) is built from that field and the career's seed; every other
     * edition is the data's.
     */
    public static List<Fixture> fixtures(GameData data, String competition, TournamentState state, long seed) {
        if (state != null && state.getField() != null && competition != null && sourced(data, competition).isEmpty()) {
            List<Fixture> drawn = TournamentGen.fixtures(data, competition, state.getField(), seed);
            if (!drawn.isEmpty()) {
                return drawn;
            }
        }
        return QualifyingGroups.withPlayOff(data, competition,
                QualifyingGroups.placed(fixtures(data, competition), state), state); // NAT66C-01
    }

    /** NAT-11: the competition record of an id: the data's, else a generated edition's (null when neither). */
    static NationalData.Competition meta(GameData data, String competition) {
        NationalData.Competition c = NationalData.of(data).competition(competition);
        return c != null ? c : TournamentGen.meta(data, competition);
    }

    /** The fixtures the data holds as files (the sourced editions), by day then id. */
    static List<Fixture> sourced(GameData data, String competition) {
        List<Fixture> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records("tournament_fixture", null)) {
            if (competition == null || competition.equals(r.str("competition"))) {
                out.add(new Fixture(r.str("id"), r.str("competition"), r.str("stage"), r.str("group"),
                        LocalDate.parse(r.str("date")), r.str("home"), r.str("away"), r.str("homeSlot"),
                        r.str("awaySlot"), r.str("venue", "")));
            }
        }
        out.sort(Comparator.comparing(Fixture::date).thenComparing(Fixture::id));
        return out;
    }

    /** Every tournament of the loaded game, in the order the data lists them (empty when none). */
    public static synchronized List<Result> all(long seed) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null) {
            return new ArrayList<>();
        }
        if (cached == null || GameData.keyOf(data) != cachedData || seed != cachedSeed) {
            cached = playAll(data, seed);
            cachedData = GameData.keyOf(data);
            cachedSeed = seed;
        }
        return cached;
    }

    /** The first tournament of the loaded game (null when none). */
    public static Result of(long seed) {
        return firstTournament(all(seed));
    }

    /** The tournament the career is near on {@code today} (its screen is offered), else the first; null when none. */
    public static Result featured(long seed, LocalDate today) {
        List<Result> all = all(seed);
        for (Result r : all) {
            if (!r.roundRobin() && WorldCupView.offered(r, today)) {
                return r;
            }
        }
        return firstTournament(all);
    }

    /** NAT-10: the first tournament that is not a round-robin (its table has its own card), else the first. */
    static Result firstTournament(List<Result> all) {
        for (Result r : all) {
            if (!r.roundRobin()) {
                return r;
            }
        }
        return all.isEmpty() ? null : all.get(0);
    }

    /** Plays every tournament the data holds fixtures for. */
    public static List<Result> playAll(GameData data, long seed) {
        List<Result> out = new ArrayList<>();
        for (String id : competitions(data)) {
            Result r = play(data, id, seed);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    /** Plays the first tournament of the data; null when it holds none. */
    public static Result play(GameData data, long seed) {
        for (String id : competitions(data)) {
            NationalData.Competition meta = meta(data, id);
            if (meta == null || !("round-robin".equals(meta.kind()) || "qualifying".equals(meta.kind()))) {
                return play(data, id, seed); // NAT-10: a round-robin is not "the" tournament
            }
        }
        List<Fixture> all = fixtures(data, null);
        return all.isEmpty() ? null : play(data, all.get(0).competition(), seed);
    }

    /** Plays the whole tournament of one competition; null when the data holds no fixture of it. */
    public static Result play(GameData data, String competition, long seed) {
        List<Fixture> fixtures = fixtures(data, competition);
        NationalData national = NationalData.of(data);
        if (fixtures.isEmpty()) {
            return null;
        }
        NationalData.Competition meta = meta(data, competition);
        NationalData.Rules finalReplay = meta == null ? NationalData.Rules.DEFAULT : meta.rules();
        Map<String, Double> strength = new LinkedHashMap<>();
        for (NationalData.Side s : national.sides()) {
            strength.put(s.country(), s.strength());
        }
        String host = hostOf(data, competition, fixtures);
        List<Played> played = new ArrayList<>();
        Map<String, List<Row>> tables = new LinkedHashMap<>();
        Map<String, String> winners = new LinkedHashMap<>();
        Map<String, String> losers = new LinkedHashMap<>();
        // NAT-FMT: the first group stage, then every later group stage (its sides named by slots) and the knock-outs
        // in the data's order of days; a group's table is made once its last match is played
        GoalRule rule = goalRule(meta);
        Map<String, Map<String, int[]>> acc = new LinkedHashMap<>();
        Map<String, Integer> left = new LinkedHashMap<>();
        for (Fixture f : fixtures) {
            if (groupLike(f.stage())) {
                left.merge(f.group(), 1, Integer::sum);
            }
        }
        for (Fixture f : fixtures) {
            if (groupLike(f.stage())) {
                String home = f.home() != null ? f.home() : slot(f.homeSlot(), tables, winners, losers, fixtures, rule);
                String away = f.away() != null ? f.away() : slot(f.awaySlot(), tables, winners, losers, fixtures, rule);
                int[] score = goals(host == null ? home : host, strength, home, away, MEAN_GOALS, seed, f.id());
                played.add(new Played(f, home, away, score[0], score[1], score[0], score[1], false, false, false,
                        score[0] > score[1] ? home : score[1] > score[0] ? away : null));
                Map<String, int[]> a = acc.computeIfAbsent(f.group(), k -> new LinkedHashMap<>());
                tally(a, home, score[0], score[1]);
                tally(a, away, score[1], score[0]);
                if (left.merge(f.group(), -1, Integer::sum) == 0) {
                    tables.put(f.group(), table(a, f.group(), seed, rule));
                }
                continue;
            }
            String home = slot(f.homeSlot(), tables, winners, losers, fixtures, rule);
            String away = slot(f.awaySlot(), tables, winners, losers, fixtures, rule);
            Played p;
            if (f.firstLeg()) {
                int[] score = goals(host == null ? home : host, strength, home, away, MEAN_GOALS, seed, f.id());
                played.add(new Played(f, home, away, score[0], score[1], score[0], score[1], false, false, false,
                        score[0] > score[1] ? home : score[1] > score[0] ? away : null));
                continue;
            }
            if (f.playoff()) { // NAT-FMT-COPA: played only when the legs left the tie level, on its own day
                Played second = played.stream().filter(x -> x.fixture().id().equals(tieId(f))).findFirst()
                        .orElse(null);
                if (second == null || second.winner() != null) {
                    continue;
                }
                Played first = firstLegOf(played, f);
                int[] score = goals(null, strength, home, away, MEAN_GOALS, seed, f.id());
                int hEt = score[0];
                int aEt = score[1];
                if (hEt == aEt) {
                    int[] x = goals(null, strength, home, away, MEAN_GOALS / 3, seed, f.id() + ":et");
                    hEt += x[0];
                    aEt += x[1];
                }
                String w = hEt > aEt ? home : aEt > hEt ? away : null;
                int[] one = first == null ? new int[] { 0, 0 } : new int[] { first.homeGoals(), first.awayGoals() };
                TieOutcome t = decideTie(f.leg().decide(), home, away, one,
                        new int[] { second.homeGoals(), second.awayGoals() }, () -> w,
                        () -> mix(seed, "lots:" + f.id()) % 2 == 0);
                p = new Played(f, home, away, score[0], score[1], hEt, aEt, score[0] == score[1], false, t.lots(),
                        t.winner());
                played.add(p);
                winners.put(f.leg().tie(), p.winner());
                losers.put(f.leg().tie(), p.winner().equals(home) ? away : home);
                continue;
            }
            if (f.leg() != null) { // NAT-FMT-COPA: the second leg decides the tie, or sends it to its play-off
                Played first = firstLegOf(played, f);
                int[] score = goals(host == null ? home : host, strength, home, away, MEAN_GOALS, seed, f.id());
                int[] one = first == null ? new int[] { 0, 0 } : new int[] { first.homeGoals(), first.awayGoals() };
                TieOutcome t = decideTie(f.leg().decide(), away, home, one, score, null,
                        () -> mix(seed, "lots:" + f.id()) % 2 == 0);
                p = new Played(f, home, away, score[0], score[1], score[0], score[1], false, false, t.lots(),
                        t.winner());
                played.add(p);
                if (!t.pending()) {
                    winners.put(key(f), p.winner());
                    losers.put(key(f), p.winner().equals(home) ? away : home);
                }
                continue;
            } else {
                p = knockout(host == null ? home : host, f, home, away, strength, seed, finalReplay);
            }
            played.add(p);
            winners.put(key(f), p.winner());
            losers.put(key(f), p.winner().equals(home) ? away : home);
        }
        String[] champions = winners.containsKey("final") ? new String[] { winners.get("final"), losers.get("final") }
                : groupChampions(fixtures, tables);
        Result seeded = new Result(tables, played, champions[0], champions[1], host, competition, meta,
                List.copyOf(fixtures));
        if (champions[0] == null) {
            champions = roundRobinChampions(seeded); // NAT66B-04
            seeded = new Result(tables, played, champions[0], champions[1], host, competition, meta,
                    List.copyOf(fixtures));
        }
        // the host is the side of the opening match's first named country (the data's first fixture)
        return withShown(data, seeded);
    }

    /**
     * The edition's host: the opening match's first named country (the data's first fixture); NAT-FMT-COPA: none
     * when the edition record names no host (home and away: each side is at home on its own ground).
     */
    static String hostOf(GameData data, String competition, List<Fixture> fixtures) {
        NationalData.Edition e = data == null ? null : NationalData.of(data).edition(competition);
        NationalData.Competition m = data == null ? null : meta(data, competition);
        // NAT66B-02: a round-robin or qualifying group is home and away (the Home Championship: England v Ireland at Wembley is no neutral match)
        if (m != null && ("round-robin".equals(m.kind()) || "qualifying".equals(m.kind()))) {
            return null;
        }
        return e != null && e.hosts() != null && e.hosts().isEmpty() ? null : fixtures.get(0).home();
    }

    /** NAT-FMT-COPA: the fixture id of the first leg of the tie whose second leg is {@code second}. */
    static String firstLegId(Fixture second) {
        return tieId(second) + "l1";
    }

    /** NAT-FMT-COPA: the played first leg of the tie {@code second} closes, null when it is not played. */
    static Played firstLegOf(List<Played> played, Fixture second) {
        for (Played x : played) {
            if (x.fixture().firstLeg() && second.leg().tie().equals(x.fixture().leg().tie())) {
                return x;
            }
        }
        return null;
    }

    /**
     * NAT-FMT-COPA: an edition whose last stage is a single group after a first stage (a final round robin): that
     * group's top two are the champions and the runners-up once its table is made; else {null, null}.
     */
    static String[] groupChampions(List<Fixture> fixtures, Map<String, List<Row>> tables) {
        Fixture last = fixtures.isEmpty() ? null : fixtures.get(fixtures.size() - 1);
        if (last == null || !groupLike(last.stage()) || "group".equals(last.stage())) {
            return new String[] { null, null };
        }
        List<Row> t = tables.get(last.group());
        if (t == null || t.size() < 2) {
            return new String[] { null, null };
        }
        return new String[] { t.get(0).country(), t.get(1).country() };
    }

    /** A knock-out fixture's key in the slots ("qf1", "sf2", "final"): its id after the last dash. */
    static String key(Fixture f) {
        return f.id().substring(f.id().lastIndexOf('-') + 1);
    }

    /**
     * NAT-08: the tournament as a saved edition holds it: the matches {@code state} played (none when null), the
     * group tables of those matches (points, goal average, then a seeded draw of lots, as the seeded model ranks them)
     * and the champions once the final is played. Null when the data holds no fixture of {@code competition}.
     */
    public static Result fromState(GameData data, String competition, TournamentState state, long seed) {
        List<Fixture> fixtures = fixtures(data, competition, state, seed);
        if (fixtures.isEmpty()) {
            return null;
        }
        NationalData.Competition meta = meta(data, competition);
        List<Played> played = new ArrayList<>();
        Map<String, Map<String, int[]>> acc = new LinkedHashMap<>();
        for (Fixture f : fixtures) {
            if ("group".equals(f.stage())) {
                Map<String, int[]> g = acc.computeIfAbsent(f.group(), k -> new LinkedHashMap<>());
                g.computeIfAbsent(f.home(), k -> new int[6]);
                g.computeIfAbsent(f.away(), k -> new int[6]);
            }
        }
        String winner = null;
        String runnerUp = null;
        for (Fixture f : fixtures) {
            TournamentState.Match m = state == null ? null : state.match(f.id());
            if (m == null) {
                continue;
            }
            Played p = m.toPlayed(f);
            played.add(p);
            if (groupLike(f.stage())) {
                Map<String, int[]> g = acc.computeIfAbsent(f.group(), k -> new LinkedHashMap<>());
                tally(g, p.home(), p.homeGoals(), p.awayGoals());
                tally(g, p.away(), p.awayGoals(), p.homeGoals());
            } else if ("final".equals(f.stage()) && f.decides() && p.winner() != null) {
                winner = p.winner();
                runnerUp = p.winner().equals(p.home()) ? p.away() : p.home();
            }
        }
        Map<String, List<Row>> tables = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, int[]>> g : acc.entrySet()) {
            tables.put(g.getKey(), table(g.getValue(), g.getKey(), seed, goalRule(meta)));
        }
        Fixture last = fixtures.get(fixtures.size() - 1);
        if (winner == null && state != null && groupLike(last.stage()) && !"group".equals(last.stage())) {
            boolean done = true; // NAT-FMT-COPA: a final round robin is won on its table once all of it is played
            for (Fixture f : fixtures) {
                done &= !last.stage().equals(f.stage()) || state.match(f.id()) != null;
            }
            if (done) {
                String[] c = groupChampions(fixtures, tables);
                winner = c[0];
                runnerUp = c[1];
            }
        }
        Result out = new Result(tables, played, winner, runnerUp, hostOf(data, competition, fixtures), competition, meta,
                List.copyOf(fixtures));
        if (winner == null && state != null) {
            String[] c = roundRobinChampions(out); // NAT66B-04: a finished round-robin is won on its table
            if (c[0] != null) {
                out = new Result(tables, played, c[0], c[1], out.host(), competition, meta, List.copyOf(fixtures));
            }
        }
        return withShown(data, out);
    }

    /**
     * NAT66B-04: the champions and runners-up of a finished round-robin (the data's {@code kind}, e.g. the Home
     * Championship) by its dated rules ({@link RoundRobinTable}): a title the rules share has no single winner
     * ({null, null}; {@link RoundRobinTable#champions()} names the holders); {null, null} until every match is played.
     */
    static String[] roundRobinChampions(Result r) {
        if (r.meta() == null || !"round-robin".equals(r.meta().kind()) || r.schedule().isEmpty()
                || r.matches().size() < r.schedule().size()) {
            return new String[] { null, null };
        }
        RoundRobinTable t = RoundRobinTable.of(r, r.closes().plusDays(1));
        if (t.champions().size() != 1 || t.lines().size() < 2) {
            return new String[] { null, null };
        }
        return new String[] { t.champions().get(0), t.lines().get(1).row().country() };
    }

    /** The competitions the data holds fixtures for, in the data's order. */
    public static List<String> competitions(GameData data) {
        List<String> ids = new ArrayList<>();
        for (Fixture f : fixtures(data, null)) {
            if (!ids.contains(f.competition())) {
                ids.add(f.competition());
            }
        }
        return ids;
    }

    /**
     * NAT-08: every tournament of the loaded game as the career sees it. An edition the career plays is read from its
     * saved {@link TournamentState}; one an older save had under way keeps the seeded model; one that ended before the
     * career has no state and is history on the seeded model (D17: never the real scores); one still to come (or
     * under way before today's step) shows its fixtures with no match played.
     */
    public static List<Result> all(SaveGame game) {
        long seed = game == null || game.getSeed() == null ? 0L : game.getSeed();
        if (game == null) {
            return all(seed);
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        List<Result> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        LocalDate today = game.getGameDate() == null ? null : game.getGameDate().toLocalDate();
        for (String id : competitions(data)) {
            TournamentState state = TournamentState.find(game, id);
            Result r = null;
            if (state != null && !state.isSeededModel()) {
                r = fromState(data, id, state, seed);
            } else if (state == null && TournamentGen.decidedByQualifying(data, id) && today != null
                    && !today.isAfter(fromState(data, id, null, seed).closes())) {
                continue; // NAT-11b: the finals field is not drawn yet, so the edition is not shown
            } else {
                Result empty = state == null ? fromState(data, id, null, seed) : null;
                if (empty != null && (today == null || !today.isAfter(empty.closes()))) {
                    r = empty;
                } else {
                    for (Result x : all(seed)) {
                        if (x.competition().equals(id)) {
                            r = x;
                        }
                    }
                }
            }
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    /** NAT-08: the career's tournament it is near on {@code today}, else its first; null when none. */
    public static Result featured(SaveGame game, LocalDate today) {
        List<Result> all = all(game);
        for (Result r : all) {
            if (!r.roundRobin() && WorldCupView.offered(r, today)) {
                return r;
            }
        }
        return firstTournament(all);
    }

    /** NAT-08: true when a round of a tournament of the career ended in [from, to). */
    public static boolean roundEndedIn(SaveGame game, LocalDate from, LocalDate to) {
        return roundEndedIn(all(game), from, to);
    }

    static void tally(Map<String, int[]> acc, String c, int gf, int ga) {
        int[] a = acc.computeIfAbsent(c, k -> new int[6]); // played, won, drawn, lost, for, against
        a[0]++;
        a[gf > ga ? 1 : gf == ga ? 2 : 3]++;
        a[4] += gf;
        a[5] += ga;
    }

    /** A group's table: points, then the goal rule, then lots (a seeded draw, deterministic). */
    static List<Row> table(Map<String, int[]> acc, String group, long seed, GoalRule rule) {
        List<Row> rows = new ArrayList<>();
        acc.forEach((c, a) -> rows.add(new Row(c, a[0], a[1], a[2], a[3], a[4], a[5], a[1] * 2 + a[2])));
        rows.sort(Comparator.comparingInt(Row::points).reversed()
                .thenComparing(goals(rule))
                .thenComparingLong(r -> mix(seed, "lots:" + group + ":" + r.country())));
        return rows;
    }

    /**
     * "1:A" winner of group A, "2:B" runner-up, "T:n" the nth best third-placed side of the first group stage,
     * "W:qf1" winner and "L:sf1" loser of a match.
     */
    private static String slot(String s, Map<String, List<Row>> tables, Map<String, String> winners,
            Map<String, String> losers, List<Fixture> fixtures, GoalRule rule) {
        String[] p = s.split(":");
        switch (p[0]) {
        case "B":
            return p[1];
        case "T": {
            List<Row> thirds = new ArrayList<>();
            for (Fixture f : fixtures) {
                if ("group".equals(f.stage()) && tables.get(f.group()) != null && tables.get(f.group()).size() > 2) {
                    Row third = tables.get(f.group()).get(2);
                    if (!thirds.contains(third)) {
                        thirds.add(third);
                    }
                }
            }
            thirds.sort(thirds(rule));
            return thirds.get(Integer.parseInt(p[1]) - 1).country();
        }
        case "1":
            return tables.get(p[1]).get(0).country();
        case "2":
            return tables.get(p[1]).get(1).country();
        case "W":
            return winners.get(p[1]);
        default:
            return losers.get(p[1]);
        }
    }

    /** 90 minutes, then 30 of extra time; a level final is replayed when the rules say so (1966), any other goes to the lots. */
    private static Played knockout(String host, Fixture f, String home, String away, Map<String, Double> strength, long seed,
            NationalData.Rules finalReplay) {
        int[] s = goals(host == null ? home : host, strength, home, away, MEAN_GOALS, seed, f.id());
        int hg = s[0];
        int ag = s[1];
        int hEt = hg;
        int aEt = ag;
        boolean et = false;
        boolean replay = false;
        boolean lots = false;
        String winner = hg > ag ? home : ag > hg ? away : null;
        if (winner == null) {
            et = true;
            int[] x = goals(host, strength, home, away, MEAN_GOALS / 3, seed, f.id() + ":et");
            hEt += x[0];
            aEt += x[1];
            winner = hEt > aEt ? home : aEt > hEt ? away : null;
        }
        if (winner == null && finalReplay.replays(f.stage())) {
            replay = true; // the final alone is replayed; the replay's result decides (lots only if level again)
            int[] r = goals(host, strength, home, away, MEAN_GOALS, seed, f.id() + ":replay");
            winner = r[0] > r[1] ? home : r[1] > r[0] ? away : null;
        }
        if (winner == null) {
            lots = true;
            winner = mix(seed, "lots:" + f.id()) % 2 == 0 ? home : away;
        }
        return new Played(f, home, away, hg, ag, hEt, aEt, et, replay, lots, winner);
    }

    /** Goals of a match: the mean split by the strengths (Elo-style share), each side a Poisson draw. */
    static int[] goals(String host, Map<String, Double> strength, String home, String away, double mean, long seed, String key) {
        double h = strength.getOrDefault(home, 0.5) + (home.equals(host) ? HOST_EDGE : 0);
        double a = strength.getOrDefault(away, 0.5) + (away.equals(host) ? HOST_EDGE : 0);
        double share = 1.0 / (1.0 + Math.exp(-STRENGTH_SPREAD * (h - a)));
        return new int[] { poisson(mean * share, seed, key + ":h"), poisson(mean * (1 - share), seed, key + ":a") };
    }

    /** NAT-08: goals of a match by the sides' strengths, drawn from {@code random} (a side with no squad, extra time). */
    static int[] goals(String host, Map<String, Double> strength, String home, String away, double mean,
            com.rndmodgames.futtoboru.engine.random.RandomSource random) {
        double h = strength.getOrDefault(home, 0.5) + (home.equals(host) ? HOST_EDGE : 0);
        double a = strength.getOrDefault(away, 0.5) + (away.equals(host) ? HOST_EDGE : 0);
        double share = 1.0 / (1.0 + Math.exp(-STRENGTH_SPREAD * (h - a)));
        return new int[] { poisson(mean * share, random), poisson(mean * (1 - share), random) };
    }

    private static int poisson(double lambda, com.rndmodgames.futtoboru.engine.random.RandomSource random) {
        double limit = Math.exp(-lambda);
        double p = 1;
        int k = 0;
        do {
            k++;
            p *= random.nextDouble();
        } while (p > limit && k < 12);
        return k - 1;
    }

    private static int poisson(double lambda, long seed, String key) {
        double limit = Math.exp(-lambda);
        double p = 1;
        int k = 0;
        long state = mix(seed, key);
        do {
            k++;
            state = next(state);
            p *= (state >>> 11) / (double) (1L << 53);
        } while (p > limit && k < 12);
        return k - 1;
    }

    /** A named, seeded draw: SplitMix64 over the seed and the name (no shared random stream, order-free). */
    static long mix(long seed, String name) {
        long h = seed ^ 0x9E3779B97F4A7C15L;
        for (int i = 0; i < name.length(); i++) {
            h = next(h ^ name.charAt(i));
        }
        return next(h) >>> 1;
    }

    private static long next(long x) {
        long z = x + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    // ------------------------------------------------------------------------------------------------ the paper

    /** Rounds in news order: key, last day of the round. */
    static final String[] ROUNDS = { "group", "group2", "round-of-16", "quarter-final", "semi-final", "final" };

    /** The last day of a round (the final round holds the third-place match), null when the data has none. */
    static LocalDate roundEnd(Result r, String round) {
        LocalDate end = null;
        for (Fixture f : r.schedule()) {
            String st = f.stage();
            boolean in = st.equals(round) || ("final".equals(round) && "third-place".equals(st));
            if (!in) {
                continue;
            }
            if (r.played(f.id()) == null) {
                return null; // NAT-08: a saved edition's round ends once all of it is played
            }
            if (end == null || f.date().isAfter(end)) {
                end = f.date();
            }
        }
        return end;
    }

    /** True when a round of the tournament ended in [from, to): the paper prints a number that week. */
    public static boolean roundEndedIn(long seed, LocalDate from, LocalDate to) {
        return roundEndedIn(all(seed), from, to);
    }

    private static boolean roundEndedIn(List<Result> results, LocalDate from, LocalDate to) {
        for (Result r : results) {
            if (r.roundRobin()) {
                continue;
            }
            for (String round : ROUNDS) {
                LocalDate end = roundEnd(r, round);
                if (end != null && !end.isBefore(from) && end.isBefore(to)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The paper's World Cup lines for the week [from, to): for each round that ended in it, the group tables, or the
     * round's results (with extra time, replay and lots told), and the champions after the final. Wording from
     * {@code text} ({@code paper_wc_*}); {@code name} turns a country id into its name.
     */
    public static List<String> weekLines(Result r, LocalDate from, LocalDate to, Function<String, String> name,
            Function<String, String> text) {
        List<String> out = new ArrayList<>();
        if (r == null || r.roundRobin()) {
            return out;
        }
        for (String round : ROUNDS) {
            LocalDate end = roundEnd(r, round);
            if (end == null || end.isBefore(from) || !end.isBefore(to)) {
                continue;
            }
            out.add(text.apply("paper_wc_round_" + round.replace('-', '_')));
            if ("group".equals(round)) {
                for (Map.Entry<String, List<Row>> g : r.tables().entrySet()) {
                    List<Row> t = g.getValue();
                    if (!r.firstGroups().contains(g.getKey()) || t.size() < 2) {
                        continue;
                    }
                    out.add(fill(text.apply("paper_wc_group"), g.getKey(), name.apply(t.get(0).country()),
                            t.get(0).points(), name.apply(t.get(1).country()), t.get(1).points(),
                            t.size() > 2 ? name.apply(t.get(2).country()) : "",
                            t.size() > 3 ? name.apply(t.get(3).country()) : ""));
                }
            } else {
                for (Played p : r.matches()) {
                    String st = p.fixture().stage();
                    if (st.equals(round) || ("final".equals(round) && "third-place".equals(st))) {
                        out.add(matchLine(p, name, text));
                    }
                }
            }
            if ("final".equals(round)) {
                out.add(fill(text.apply("paper_wc_champions"), name.apply(r.winner()), name.apply(r.runnerUp())));
            }
        }
        return out;
    }

    private static String matchLine(Played p, Function<String, String> name, Function<String, String> text) {
        String stage = p.fixture().stage();
        String line = fill(text.apply("paper_wc_row"), text.apply("paper_wc_stage_" + stage.replace('-', '_')),
                name.apply(p.home()), p.homeEt(), p.awayEt(), name.apply(p.away()));
        if (p.lots()) {
            line += " " + fill(text.apply("paper_wc_lots"), name.apply(p.winner()));
        } else if (p.replay()) {
            line += " " + text.apply("paper_wc_replay");
        } else if (p.extraTime()) {
            line += " " + text.apply("paper_wc_aet");
        }
        return line;
    }

    private static String fill(String template, Object... args) {
        String result = template;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
