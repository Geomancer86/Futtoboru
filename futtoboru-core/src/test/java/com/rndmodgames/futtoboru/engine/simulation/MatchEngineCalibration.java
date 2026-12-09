package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * CAL-00 reusable calibration harness (test code only, D17): plays the 1888-89 League pairings (real clubs with their real data
 * squads and RAT-01/02 ratings as the game loads them (D39), each club's sheet picked per match as the AI does, seeded weather, G-02 injuries) through any {@link MatchEngine}, {@code repeats} times each on
 * distinct seeded streams, and reports goals per game, home / draw / away %, the goal distribution and the biggest
 * wins. The real scores are never fed in; the E-20 bands below are the reference.
 */
final class MatchEngineCalibration {

    /** POL-01: the competition of the calibration matches (a friendly would lose the League-scoped laws). */
    private static final String LEAGUE = "football-league";


    /** E-20 band from the real 1888-89 season: target and tolerance. */
    record Band(String name, double target, double tolerance) {
        boolean holds(double v) {
            return Math.abs(v - target) <= tolerance;
        }
    }

    static final Band GOALS = new Band("goals/game", 4.45, 0.25);
    static final Band HOME = new Band("home win %", 59, 5);
    static final Band DRAW = new Band("draw %", 17, 4);
    static final Band AWAY = new Band("away win %", 24, 5);

    /** CAL-E: a win by this many goals or more counts as a blowout. */
    static final int BLOWOUT_MARGIN = 5;

    /** The outcome of a run ({@code blowoutPct}: wins by {@link #BLOWOUT_MARGIN} or more, %). */
    record Report(int matches, double goals, double homePct, double drawPct, double awayPct, double[] totalGoalsPct,
            int[] biggestWin, double strongerWinPct, double blowoutPct) {

        /** CAL-E: share of 0-0 draws, %. */
        double zeroZeroPct() {
            return totalGoalsPct[0];
        }

        /** Names of the bands the run is outside of, empty when it lands inside all four. */
        List<String> misses() {
            List<String> out = new ArrayList<>();
            if (!GOALS.holds(goals)) {
                out.add(GOALS.name());
            }
            if (!HOME.holds(homePct)) {
                out.add(HOME.name());
            }
            if (!DRAW.holds(drawPct)) {
                out.add(DRAW.name());
            }
            if (!AWAY.holds(awayPct)) {
                out.add(AWAY.name());
            }
            return out;
        }

        @Override
        public String toString() {
            StringBuilder b = new StringBuilder(String.format(Locale.ROOT,
                    "N=%d goals/game %.2f (4.45)  H/D/A %.1f/%.1f/%.1f (59/17/24)  stronger side wins %.1f%%  "
                            + "biggest win %d-%d  0-0 %.1f%%  won by 5+ %.1f%%%ntotal goals 0..9,10+ %%:",
                    matches, goals, homePct, drawPct, awayPct, strongerWinPct, biggestWin[0], biggestWin[1],
                    zeroZeroPct(), blowoutPct));
            for (double v : totalGoalsPct) {
                b.append(String.format(Locale.ROOT, " %.1f", v));
            }
            return b.toString();
        }
    }

    private MatchEngineCalibration() {
    }

    /**
     * Plays every 1888-89 pairing {@code repeats} times through {@code engine} on a world seeded with {@code seed}.
     * Loads the database (the caller restores it afterwards).
     */
    static Report run(MatchEngine engine, long seed, int repeats) throws Exception {
        return run(engine, seed, repeats, clubs -> {
        });
    }

    /**
     * As {@link #run(MatchEngine, long, int)}, with {@code prepare} called once on the loaded clubs (with their
     * attributes) before any sheet is picked: MOR-03 sets their men's spirits there.
     */
    static Report run(MatchEngine engine, long seed, int repeats,
            java.util.function.Consumer<java.util.Collection<Club>> prepare) throws Exception {
        return play(engine, seed, repeats, prepare).report();
    }

    /** The scores of a run and its stronger-side count, so several runs pool into one report. */
    record Played(List<int[]> scores, int strongerWins, int decided) {
        Report report() {
            return summarise(scores, decided == 0 ? 0 : 100.0 * strongerWins / decided);
        }
    }

    /** The pooled report of several seeds and each seed's own, for the spread. */
    record Pooled(Report pooled, List<Report> perSeed) {
        @Override
        public String toString() {
            StringBuilder b = new StringBuilder("pooled ").append(pooled);
            for (int i = 0; i < perSeed.size(); i++) {
                Report r = perSeed.get(i);
                b.append(String.format(Locale.ROOT, "%n  seed %d: N=%d goals/game %.2f  H/D/A %.1f/%.1f/%.1f", i,
                        r.matches(), r.goals(), r.homePct(), r.drawPct(), r.awayPct()));
            }
            return b.toString();
        }
    }

    /**
     * ECS-WIND: one season of pairings per seed in {@code seeds} ({@code repeats} times each), pooled: about 130
     * matches a seed, so four seeds put the draw share's standard error near 1.7 points instead of 3.5 and one tick of
     * noise cannot flip a ±4 band. Each seed reloads the database (its own generated squads and weather).
     */
    static Pooled runSeeds(MatchEngine engine, long[] seeds, int repeats) throws Exception {
        return runSeeds(engine, seeds, repeats, EcsCalibrationHarness.readPairings());
    }

    /**
     * CAL-E: as {@link #runSeeds(MatchEngine, long[], int)} on {@code pairings} (another season's real pairings, played
     * on their own dates so the era of that day sets the Laws and ball). A pairing with a club the core data does not
     * hold yet is left out.
     */
    static Pooled runSeeds(MatchEngine engine, long[] seeds, int repeats, List<EcsCalibrationHarness.Pairing> pairings)
            throws Exception {
        List<int[]> all = new ArrayList<>();
        int stronger = 0;
        int decided = 0;
        List<Report> per = new ArrayList<>();
        for (long seed : seeds) {
            Played p = play(engine, seed, repeats, clubs -> {
            }, pairings);
            all.addAll(p.scores());
            stronger += p.strongerWins();
            decided += p.decided();
            per.add(p.report());
        }
        return new Pooled(new Played(all, stronger, decided).report(), per);
    }

    /**
     * TAC-08 (advisory, no bands asserted): as {@link #run(MatchEngine, long, int)} with familiarity and cohesion as a
     * season grows them: each repeat is one season played in date order on its own books (every club seeded at its
     * first match, as a new game does), each match read at kick-off and learnt after it. Same fixtures and streams as
     * the plain run, so the difference is the readings alone.
     */
    static Report runSeason(MatchEngine engine, long seed, int repeats) throws Exception {
        return play(engine, seed, repeats, clubs -> {
        }, EcsCalibrationHarness.readPairings(), true).report();
    }

    /** TAC-08 (advisory): {@link #runSeason} on each seed, pooled. */
    static Pooled runSeedsSeason(MatchEngine engine, long[] seeds, int repeats) throws Exception {
        List<int[]> all = new ArrayList<>();
        int stronger = 0;
        int decided = 0;
        List<Report> per = new ArrayList<>();
        for (long seed : seeds) {
            Played p = play(engine, seed, repeats, clubs -> {
            }, EcsCalibrationHarness.readPairings(), true);
            all.addAll(p.scores());
            stronger += p.strongerWins();
            decided += p.decided();
            per.add(p.report());
        }
        return new Pooled(new Played(all, stronger, decided).report(), per);
    }

    private static Played play(MatchEngine engine, long seed, int repeats,
            java.util.function.Consumer<java.util.Collection<Club>> prepare) throws Exception {
        return play(engine, seed, repeats, prepare, EcsCalibrationHarness.readPairings());
    }

    private static Played play(MatchEngine engine, long seed, int repeats,
            java.util.function.Consumer<java.util.Collection<Club>> prepare,
            List<EcsCalibrationHarness.Pairing> allPairings) throws Exception {
        return play(engine, seed, repeats, prepare, allPairings, false);
    }

    private static Played play(MatchEngine engine, long seed, int repeats,
            java.util.function.Consumer<java.util.Collection<Club>> prepare,
            List<EcsCalibrationHarness.Pairing> allPairings, boolean season) throws Exception {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(seed));
        List<EcsCalibrationHarness.Pairing> pairings = allPairings.stream()
                .filter(p -> DatabaseLoader.getInstance().getClubByDataId(p.home()) != null
                        && DatabaseLoader.getInstance().getClubByDataId(p.away()) != null)
                .toList();
        RandomSource root = RandomSource.seeded(seed);
        Map<String, Club> clubs = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        for (EcsCalibrationHarness.Pairing p : pairings) {
            for (String id : new String[] { p.home(), p.away() }) {
                clubs.computeIfAbsent(id, k -> {
                    Club c = DatabaseLoader.getInstance().getClubByDataId(k);
                    if (c == null) {
                        throw new IllegalStateException("no club " + k);
                    }
                    for (Player player : c.getPlayers()) {
                        if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                            attributes.generatePlayerAttributes(player, player.getPerson(),
                                    p.date().atStartOfDay(), root.fork("attributes:" + player.getPerson().getId()));
                        }
                    }
                    return c;
                });
            }
        }
        prepare.accept(clubs.values());
        // TAC-11: every club plays its identity, as the AI clubs of a new game do (sourced, or from the eleven)
        if (IDENTITIES) {
            for (Club c : clubs.values()) {
                com.rndmodgames.futtoboru.engine.team.AiTactics.ensure(c, pairings.get(0).date().atStartOfDay(),
                        com.rndmodgames.futtoboru.engine.tactics.ClubIdentities.loadDefault());
            }
        }
        InjuryRules rules = InjuryRules.current();
        if (season) {
            return playSeasons(engine, repeats, pairings, clubs, root, rules);
        }
        List<MatchFixture> fixtures = new ArrayList<>();
        List<RandomSource> streams = new ArrayList<>();
        for (int rep = 0; rep < repeats; rep++) {
            for (EcsCalibrationHarness.Pairing p : pairings) {
                Club home = clubs.get(p.home());
                Club away = clubs.get(p.away());
                String key = "cal:" + rep + ":" + p.date() + ":" + p.home() + "-" + p.away();
                // CAL-01: the sheet an AI club picks for each match (TeamSheets.aiPick: best eleven on seeded form)
                // TAC-11: an AI club's identity, shape for its men and a counter to the other side (AiTactics)
                TeamSheet homeSheet = pick(home, away, p.date().atTime(15, 30),
                        root.fork("teamsheet:" + key + ":" + home.getId()));
                TeamSheet awaySheet = pick(away, home, p.date().atTime(15, 30),
                        root.fork("teamsheet:" + key + ":" + away.getId()));
                MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
                RandomSource hurt = root.fork("injuries:" + key);
                fixtures.add(new MatchFixture(key, home, away, p.date().atTime(15, 30), weather, false,
                        homeSheet, awaySheet,
                        MatchInjuries.roll(InstantMatchEngine.onField(homeSheet, home), rules,
                                hurt.fork("home")),
                        MatchInjuries.roll(InstantMatchEngine.onField(awaySheet, away), rules,
                                hurt.fork("away")),
                        rules, null, LEAGUE)); // POL-01: the real results are League matches, not friendlies
                streams.add(root.fork("match:" + key));
            }
        }
        // CAL-01b: a result depends only on its fixture and its fork (RandomSource), so the matches run on a pool
        // in any order and give the same report as one after another
        int threads = Math.max(1, Math.min(fixtures.size(), Runtime.getRuntime().availableProcessors() / 2));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<MatchOutcome>> played = new ArrayList<>();
        try {
            for (int i = 0; i < fixtures.size(); i++) {
                MatchFixture f = fixtures.get(i);
                RandomSource rng = streams.get(i);
                played.add(pool.submit(() -> engine.play(f, rng)));
            }
            List<int[]> scores = new ArrayList<>();
            int strongerWins = 0;
            int decided = 0;
            for (int i = 0; i < fixtures.size(); i++) {
                MatchFixture f = fixtures.get(i);
                MatchOutcome o = played.get(i).get();
                scores.add(new int[] { o.homeGoals(), o.awayGoals() });
                double hs = strength(f.homeSheet(), f.home());
                double as = strength(f.awaySheet(), f.away());
                if (o.homeGoals() != o.awayGoals() && hs != as) {
                    decided++;
                    if ((hs > as) == (o.homeGoals() > o.awayGoals())) {
                        strongerWins++;
                    }
                }
            }
            return new Played(scores, strongerWins, decided);
        } finally {
            pool.shutdown();
        }
    }

    /** The fixture of pairing {@code p} in repeat {@code rep}, as the plain run builds it. */
    private static MatchFixture fixture(int rep, EcsCalibrationHarness.Pairing p, Map<String, Club> clubs,
            RandomSource root, InjuryRules rules) {
        Club home = clubs.get(p.home());
        Club away = clubs.get(p.away());
        String key = "cal:" + rep + ":" + p.date() + ":" + p.home() + "-" + p.away();
        TeamSheet homeSheet = pick(home, away, p.date().atTime(15, 30),
                root.fork("teamsheet:" + key + ":" + home.getId()));
        TeamSheet awaySheet = pick(away, home, p.date().atTime(15, 30),
                root.fork("teamsheet:" + key + ":" + away.getId()));
        MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
        RandomSource hurt = root.fork("injuries:" + key);
        return new MatchFixture(key, home, away, p.date().atTime(15, 30), weather, false, homeSheet, awaySheet,
                MatchInjuries.roll(InstantMatchEngine.onField(homeSheet, home), rules, hurt.fork("home")),
                MatchInjuries.roll(InstantMatchEngine.onField(awaySheet, away), rules, hurt.fork("away")), rules, null,
                LEAGUE);
    }

    /**
     * TAC-08: each repeat one season in date order on its own books (see {@link #runSeason}). TAC-CAL: the matches of
     * one date share no club, so each date's readings are taken first, its matches run on the harness's pool and the
     * books learn after them in the date's order: the same report as one match after another, in a fraction of the time.
     */
    private static Played playSeasons(MatchEngine engine, int repeats, List<EcsCalibrationHarness.Pairing> pairings,
            Map<String, Club> clubs, RandomSource root, InjuryRules rules) throws Exception {
        List<EcsCalibrationHarness.Pairing> byDate = new ArrayList<>(pairings);
        byDate.sort(java.util.Comparator.comparing(EcsCalibrationHarness.Pairing::date));
        List<int[]> scores = new ArrayList<>();
        int strongerWins = 0;
        int decided = 0;
        long id = 0;
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        double[] readings = new double[5];
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int rep = 0; rep < repeats; rep++) {
                com.rndmodgames.futtoboru.system.SaveGame game = new com.rndmodgames.futtoboru.system.SaveGame();
                game.setAllClubs(new ArrayList<>(clubs.values()));
                int i = 0;
                while (i < byDate.size()) {
                    java.time.LocalDate day = byDate.get(i).date();
                    List<MatchFixture> batch = new ArrayList<>();
                    java.util.Set<String> busy = new java.util.HashSet<>();
                    while (i < byDate.size() && byDate.get(i).date().equals(day)
                            && !busy.contains(byDate.get(i).home()) && !busy.contains(byDate.get(i).away())) {
                        EcsCalibrationHarness.Pairing p = byDate.get(i++);
                        busy.add(p.home());
                        busy.add(p.away());
                        MatchFixture plain = fixture(rep, p, clubs, root, rules);
                        batch.add(plain.withUnderstanding(
                                com.rndmodgames.futtoboru.engine.team.Understanding.prepare(game, plain.home(),
                                        plain.homeSheet()),
                                com.rndmodgames.futtoboru.engine.team.Understanding.prepare(game, plain.away(),
                                        plain.awaySheet())));
                    }
                    for (MatchFixture f : batch) {
                        for (SideUnderstanding u : new SideUnderstanding[] { f.homeUnderstanding(),
                                f.awayUnderstanding() }) {
                            if (u != null) {
                                readings[0] += u.kickOff();
                                readings[1] += u.side();
                                readings[2] += u.backs();
                                readings[3] += u.forwards();
                                readings[4]++;
                            }
                        }
                    }
                    List<Future<MatchOutcome>> played = new ArrayList<>();
                    for (MatchFixture f : batch) {
                        RandomSource rng = root.fork("match:" + f.matchKey());
                        played.add(pool.submit(() -> engine.play(f, rng)));
                    }
                    for (int b = 0; b < batch.size(); b++) {
                        MatchFixture f = batch.get(b);
                        MatchOutcome o = played.get(b).get();
                        scores.add(new int[] { o.homeGoals(), o.awayGoals() });
                        double hs = strength(f.homeSheet(), f.home());
                        double as = strength(f.awaySheet(), f.away());
                        if (o.homeGoals() != o.awayGoals() && hs != as) {
                            decided++;
                            if ((hs > as) == (o.homeGoals() > o.awayGoals())) {
                                strongerWins++;
                            }
                        }
                        com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
                        m.setId(++id);
                        m.setHomeClubId(f.home().getId());
                        m.setAwayClubId(f.away().getId());
                        m.setMatchDateTime(f.kickOff());
                        m.setHomeSheet(f.homeSheet());
                        m.setAwaySheet(f.awaySheet());
                        m.setHomeGoals(o.homeGoals());
                        m.setAwayGoals(o.awayGoals());
                        m.setIsPlayed(Boolean.TRUE);
                        com.rndmodgames.futtoboru.engine.team.Cohesion.afterMatch(game, m);
                        com.rndmodgames.futtoboru.engine.team.Familiarity.afterMatch(game, m);
                    }
                }
            }
        } finally {
            pool.shutdown();
        }
        double n = Math.max(1, readings[4]);
        System.out.println(String.format(Locale.ROOT,
                "TAC-CAL readings at kick-off (mean of %d sides): familiarity %.3f, cohesion side %.3f backs %.3f "
                        + "forwards %.3f",
                (int) readings[4], readings[0] / n, readings[1] / n, readings[2] / n, readings[3] / n));
        return new Played(scores, strongerWins, decided);
    }

    /** TAC-11: false plays the committee's old rule for every club (the before-TAC-11 numbers). */
    static final boolean IDENTITIES = !Boolean.getBoolean("futtoboru.cal.noIdentities");

    private static TeamSheet pick(Club club, Club opponent, java.time.LocalDateTime kickOff, RandomSource rng) {
        List<Player> fit = TeamSheets.available(club);
        java.util.Map<Long, Double> form = TeamSelector.form(fit, rng);
        com.rndmodgames.futtoboru.engine.team.AiTactics.Choice choice = IDENTITIES
                ? com.rndmodgames.futtoboru.engine.team.AiTactics.choose(null, club, opponent, kickOff, fit, form, rng)
                : null;
        return choice != null ? choice.sheet() : TeamSelector.bestSheet(club.getId(), fit, form);
    }

    private static double strength(TeamSheet sheet, Club club) {
        TeamStrength s = TeamStrength.of(sheet, TeamSheets.squadById(club));
        return s.attack() + s.defence();
    }

    static Report summarise(List<int[]> scores, double strongerWinPct) {
        double n = scores.size();
        double goals = 0;
        double h = 0;
        double d = 0;
        double a = 0;
        double[] hist = new double[11];
        int[] biggest = { 0, 0 };
        double blowouts = 0;
        for (int[] s : scores) {
            goals += s[0] + s[1];
            h += s[0] > s[1] ? 1 : 0;
            d += s[0] == s[1] ? 1 : 0;
            a += s[0] < s[1] ? 1 : 0;
            hist[Math.min(10, s[0] + s[1])] += 100 / n;
            blowouts += Math.abs(s[0] - s[1]) >= BLOWOUT_MARGIN ? 1 : 0;
            if (Math.abs(s[0] - s[1]) > Math.abs(biggest[0] - biggest[1])) {
                biggest = s;
            }
        }
        return new Report(scores.size(), goals / n, 100 * h / n, 100 * d / n, 100 * a / n, hist, biggest,
                strongerWinPct, 100 * blowouts / n);
    }
}
