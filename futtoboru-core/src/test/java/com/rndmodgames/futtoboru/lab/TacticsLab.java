package com.rndmodgames.futtoboru.lab;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TAC-LAB-01 (D86): the tactics lab harness. One club plays a fixed field of the start season's clubs, home and away,
 * for N seeded rounds, once as its own AI side (the baseline) and once per candidate tactic
 * ({@link TacticCandidates}), on the instant result and/or the ECS engine. Every evaluation starts from the same freshly
 * built database and the same match ids and seeds, so a result differs only by the tactic (and the engine's own draws).
 * Candidates are ranked by mean points per round (3-1-0, a lab measure), then goal difference, then goals for; one beats
 * the baseline only outside the noise band (TAC-LAB-01a: {@value #BAND_SIGMAS} standard errors of the PAIRED per-round
 * difference: round r of every tactic plays the same seeds, so the difference cancels the shared luck).
 *
 * <p>Output into a folder the caller names (the game's {@code tactics/} folder on a Jenkins run; never the repo):
 * {@code <Club>_<season>_<style>[_<engine>].tactic.json} through {@link TacticFiles}, its {@code .readme.txt},
 * {@code summary.csv} and {@code dominant.txt} (TAC-LAB-01a: a candidate that out-points EVERY field side head to head
 * beyond the noise band: a balance bug to fix at once, D31). A run is labelled {@code uncalibrated} unless its
 * baseline's goals per game, home-win and draw shares sit inside the CAL-66 band of the club's country and season
 * ({@code src/test/resources/cal66/bands.json}; no band = uncalibrated). Deterministic: {@link RandomSource} only, no
 * clock, no timestamps in the files. How to run: TACTICS_MODERN.md §11.
 */
public final class TacticsLab {

    /** The width of the noise band, in standard errors of the points difference (placeholder, D30). */
    public static final double BAND_SIGMAS = 2.0;
    public static final String UNCALIBRATED = "uncalibrated", CALIBRATED = "calibrated";
    /** The CAL-66 band file (test data, D17: never read by game code). */
    static final String BANDS = "cal66/bands.json";

    /**
     * @param season     a season data id ({@code 1888-89}) or a date ({@code 1965-08-14}: the latest season starting on or before it)
     * @param club       the club's name (case ignored); null or blank: the first club with players
     * @param candidates how many tactics to try
     * @param rounds     seeded rounds per tactic (each plays the field home and away)
     * @param field      opponents (the clubs after the subject that have players)
     * @param engine     {@code instant}, {@code ecs} or {@code both}
     * @param seed       the lab seed: database, candidates and every match derive from it
     * @param clubs      TAC-LAB-01a: the field by club name (case ignored, in this order, at most {@code field});
     *                   empty: the first {@code field} clubs of the season with players
     */
    public record Config(String season, String club, int candidates, int rounds, int field, String engine, long seed,
            List<String> clubs) {
        public Config {
            clubs = clubs == null ? List.of() : List.copyOf(clubs);
        }

        public Config(String season, String club, int candidates, int rounds, int field, String engine, long seed) {
            this(season, club, candidates, rounds, field, engine, seed, List.of());
        }

        /** TAC-LAB-01a: a comma list of club names ("ALL" or blank: none, the default field). */
        public static List<String> clubList(String text) {
            List<String> out = new ArrayList<>();
            for (String c : text == null ? new String[0] : text.split(",")) {
                if (!c.isBlank() && !"ALL".equalsIgnoreCase(c.strip())) {
                    out.add(c.strip());
                }
            }
            return out;
        }
    }

    /** One tactic's evaluation: per-round points plus goals, per opponent goal difference. */
    public static final class Eval {
        public final String name;
        public final Tactic tactic; // null: the baseline (the club's own AI tactic)
        public final double[] points;
        public int goalsFor;
        public int goalsAgainst;
        public final Map<String, Integer> goalDifferenceVs = new LinkedHashMap<>();
        /** TAC-LAB-01a: per opponent, per round: this side's points minus the opponent's over the two legs. */
        public final Map<String, double[]> marginVs = new LinkedHashMap<>();
        /** TAC-LAB-01a: the matches as played (for the CAL-66 check): count, goals, home wins, draws. */
        public int matches;
        public int goals;
        public int homeWins;
        public int draws;
        public double delta; // mean points minus the baseline's
        public double band;  // BAND_SIGMAS standard errors of the paired difference
        public boolean beatsBaseline;
        public boolean dominant;

        Eval(String name, Tactic tactic, int rounds) {
            this.name = name;
            this.tactic = tactic;
            this.points = new double[rounds];
        }

        public double mean() {
            double s = 0;
            for (double p : points) {
                s += p;
            }
            return points.length == 0 ? 0 : s / points.length;
        }

        double variance() {
            return TacticsLab.variance(points);
        }

        /** TAC-LAB-01a: the spread (standard deviation) of the points per round. */
        public double spread() {
            return Math.sqrt(variance());
        }

        public int goalDifference() {
            return goalsFor - goalsAgainst;
        }
    }

    /** One engine's run: the baseline and the ranked candidates. */
    public static final class Run {
        public final String engine;
        public Eval baseline;
        /** TAC-LAB-01a: {@link #CALIBRATED} when the baseline's numbers sit in the CAL-66 band, else uncalibrated. */
        public String label = UNCALIBRATED;
        public final List<Eval> ranked = new ArrayList<>();

        Run(String engine) {
            this.engine = engine;
        }
    }

    private final Config cfg;
    private final TacticCatalogue catalogue = TacticCatalogue.loadDefault();
    private final RoleCatalogue roles = RoleCatalogue.loadDefault();
    private String clubName;
    private String seasonId;
    private LocalDateTime start;
    private int year;
    private String country;
    private List<String> fieldNames;

    public TacticsLab(Config cfg) {
        this.cfg = cfg;
    }

    /** Plays the lab and writes the output into {@code outDir}. @return one run per engine */
    public List<Run> run(File outDir) throws IOException {
        List<Run> runs = new ArrayList<>();
        for (String engine : "both".equals(cfg.engine()) ? List.of("instant", "ecs") : List.of(cfg.engine())) {
            runs.add(runEngine(engine));
        }
        write(outDir, runs, "both".equals(cfg.engine()));
        return runs;
    }

    private Run runEngine(String engine) {
        freshDatabase();
        setup();
        List<Tactic> candidates = TacticCandidates.generate(catalogue, roles, year, country, cfg.candidates(),
                RandomSource.seeded(cfg.seed()).fork("candidates"));
        Run run = new Run(engine);
        run.baseline = evaluate(engine, "baseline", null);
        for (int i = 0; i < candidates.size(); i++) {
            run.ranked.add(evaluate(engine, candidates.get(i).getName(), candidates.get(i)));
        }
        for (Eval e : run.ranked) {
            double[] diff = new double[e.points.length];
            for (int r = 0; r < diff.length; r++) {
                diff[r] = e.points[r] - run.baseline.points[r]; // paired: round r plays the same seeds
            }
            e.delta = mean(diff);
            e.band = band(diff);
            e.beatsBaseline = e.delta > e.band;
            e.dominant = dominant(e.marginVs.values());
        }
        run.label = calibration(run.baseline, bandFor(country, year));
        run.ranked.sort(Comparator.<Eval>comparingDouble(e -> -e.mean()).thenComparingInt(e -> -e.goalDifference())
                .thenComparingInt(e -> -e.goalsFor).thenComparing(e -> e.name));
        return run;
    }

    private void freshDatabase() {
        DatabaseLoader.chooseStartSeason(cfg.season().matches("\\d{4}-\\d{2}-\\d{2}") ? null : cfg.season());
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(cfg.seed()));
    }

    /** Resolves the season, the club and the field's names once (the same on every rebuild of the database). */
    private void setup() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = null;
        if (cfg.season().matches("\\d{4}-\\d{2}-\\d{2}")) {
            LocalDateTime on = LocalDate.parse(cfg.season()).atTime(15, 0);
            for (Season s : db.getSeasons()) {
                if (!s.getStartDate().isAfter(on)
                        && (season == null || s.getStartDate().isAfter(season.getStartDate()))) {
                    season = s;
                }
            }
        } else {
            season = db.getSeasonByDataId(cfg.season());
        }
        if (season == null) {
            throw new IllegalArgumentException("tactics lab: no season " + cfg.season());
        }
        seasonId = season.getDataId();
        start = season.getStartDate().withHour(15).withMinute(0);
        year = season.getStartDate().getYear();
        List<Club> withPlayers = new ArrayList<>();
        for (Club c : season.getClubs()) {
            if (c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                withPlayers.add(c);
            }
        }
        Club subject = withPlayers.isEmpty() ? null : withPlayers.get(0);
        for (Club c : withPlayers) {
            if (cfg.club() != null && !cfg.club().isBlank() && c.getName().equalsIgnoreCase(cfg.club())) {
                subject = c;
            }
        }
        if (subject == null) {
            throw new IllegalArgumentException("tactics lab: no club with players in " + cfg.season());
        }
        clubName = subject.getName();
        country = EraRules.countryOf(subject);
        fieldNames = new ArrayList<>();
        for (String wanted : cfg.clubs()) { // TAC-LAB-01a: the club set named by the run
            for (Club c : withPlayers) {
                if (c != subject && c.getName().equalsIgnoreCase(wanted) && !fieldNames.contains(c.getName())
                        && fieldNames.size() < cfg.field()) {
                    fieldNames.add(c.getName());
                }
            }
        }
        for (Club c : withPlayers) {
            if (cfg.clubs().isEmpty() && c != subject && fieldNames.size() < cfg.field()) {
                fieldNames.add(c.getName());
            }
        }
        if (fieldNames.isEmpty()) {
            throw new IllegalArgumentException("tactics lab: the field is empty");
        }
    }

    private Eval evaluate(String engine, String name, Tactic tactic) {
        freshDatabase();
        Season season = DatabaseLoader.getInstance().getSeasonByDataId(seasonId);
        Club subject = byName(season, clubName);
        List<Club> field = new ArrayList<>();
        for (String n : fieldNames) {
            field.add(byName(season, n));
        }
        SaveGame save = new SaveGame();
        save.getAllClubs().add(subject);
        save.getAllClubs().addAll(field);
        save.setGameDate(start);
        save.setGameStartDate(start);
        if (tactic != null) { // the candidate is the player's: his sheet and library are what the club plays
            Person owner = new Person();
            owner.setId(save.getIdAllocator().nextId());
            owner.setCurrentClubId(subject.getId());
            save.setOwner(owner);
        }
        Futtoboru game = new Futtoboru(cfg.seed());
        game.setCurrentGame(save);
        if (tactic != null) {
            com.rndmodgames.futtoboru.engine.team.TeamSheets.standing(subject);
            TacticLibrary.ensure(subject, start);
            Tactic kept = TacticLibrary.add(subject, tactic);
            TacticLibrary.setActive(subject, kept.getId());
        }
        MatchSimulator sim = new MatchSimulator(game, RandomSource.seeded(cfg.seed()).fork("matches"),
                MatchEngines.create(engine));
        Eval eval = new Eval(name, tactic, cfg.rounds());
        long id = 900_000L;
        for (int r = 0; r < cfg.rounds(); r++) {
            for (Club opp : field) {
                for (int leg = 0; leg < 2; leg++) {
                    Match m = new Match();
                    m.setId(id++); // the same ids for every evaluation: the same streams (common random numbers)
                    m.setMatchType(Match.FRIENDLY_MATCH);
                    m.setMatchDateTime(start.plusDays(7L * r + leg));
                    boolean home = leg == 0;
                    m.setHomeClubId(home ? subject.getId() : opp.getId());
                    m.setAwayClubId(home ? opp.getId() : subject.getId());
                    if (!sim.simulateMatch(m)) {
                        throw new IllegalStateException("tactics lab: match not played " + m.getId());
                    }
                    int gf = home ? m.getHomeGoals() : m.getAwayGoals();
                    int ga = home ? m.getAwayGoals() : m.getHomeGoals();
                    eval.goalsFor += gf;
                    eval.goalsAgainst += ga;
                    eval.points[r] += gf > ga ? 3 : gf == ga ? 1 : 0;
                    eval.goalDifferenceVs.merge(opp.getName(), gf - ga, Integer::sum);
                    eval.marginVs.computeIfAbsent(opp.getName(), k -> new double[cfg.rounds()])[r] +=
                            (gf > ga ? 3 : gf == ga ? 1 : 0) - (ga > gf ? 3 : ga == gf ? 1 : 0);
                    eval.matches++;
                    eval.goals += gf + ga;
                    eval.homeWins += m.getHomeGoals() > m.getAwayGoals() ? 1 : 0;
                    eval.draws += gf == ga ? 1 : 0;
                }
            }
        }
        return eval;
    }

    private static Club byName(Season season, String name) {
        for (Club c : season.getClubs()) {
            if (name.equals(c.getName())) {
                return c;
            }
        }
        throw new IllegalStateException("tactics lab: club vanished " + name);
    }

    // ------------------------------------------------------------------------------------------------- stats

    static double mean(double[] x) {
        double s = 0;
        for (double v : x) {
            s += v;
        }
        return x.length == 0 ? 0 : s / x.length;
    }

    static double variance(double[] x) {
        double m = mean(x);
        double s = 0;
        for (double v : x) {
            s += (v - m) * (v - m);
        }
        return x.length < 2 ? 0 : s / (x.length - 1);
    }

    /**
     * TAC-LAB-01a: the noise band of a paired sample: {@value #BAND_SIGMAS} standard errors of its mean; infinite with
     * fewer than two rounds (one round cannot tell skill from luck).
     */
    static double band(double[] paired) {
        return paired.length < 2 ? Double.POSITIVE_INFINITY
                : BAND_SIGMAS * Math.sqrt(variance(paired) / paired.length);
    }

    /**
     * TAC-LAB-01a (D31/D86): dominant = against EVERY field side the mean per-round points margin (this side's points
     * minus the opponent's) is above zero beyond its noise band.
     */
    static boolean dominant(java.util.Collection<double[]> marginsByOpponent) {
        boolean all = !marginsByOpponent.isEmpty();
        for (double[] m : marginsByOpponent) {
            all &= mean(m) > 0 && mean(m) > band(m);
        }
        return all;
    }

    /**
     * TAC-LAB-01a: {@link #CALIBRATED} when the baseline's goals per game, home-win and draw shares (percent) sit inside
     * {@code band} (goalsLo, goalsHi, homeLo, homeHi, drawLo, drawHi); null band or no matches: uncalibrated.
     */
    static String calibration(Eval baseline, double[] band) {
        if (band == null || baseline == null || baseline.matches == 0) {
            return UNCALIBRATED;
        }
        double g = (double) baseline.goals / baseline.matches;
        double h = 100.0 * baseline.homeWins / baseline.matches;
        double d = 100.0 * baseline.draws / baseline.matches;
        return g >= band[0] && g <= band[1] && h >= band[2] && h <= band[3] && d >= band[4] && d <= band[5]
                ? CALIBRATED : UNCALIBRATED;
    }

    /** TAC-LAB-01a: the CAL-66 band of {@code country} for the season starting in {@code year}, or null. */
    static double[] bandFor(String country, int year) {
        try (InputStream in = TacticsLab.class.getClassLoader().getResourceAsStream(BANDS)) {
            if (in == null || country == null) {
                return null;
            }
            JsonValue root = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            for (JsonValue b = root.get("bands").child; b != null; b = b.next) {
                if (country.equals(b.getString("country")) && year >= b.getInt("fromSeason")
                        && year <= b.getInt("toSeason")) {
                    return new double[] { b.getDouble("goalsLo"), b.getDouble("goalsHi"), b.getDouble("homeLo"),
                            b.getDouble("homeHi"), b.getDouble("drawLo"), b.getDouble("drawHi") };
                }
            }
        } catch (IOException | RuntimeException ex) {
            return null;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ output

    private void write(File outDir, List<Run> runs, boolean tagEngine) throws IOException {
        Files.createDirectories(outDir.toPath());
        StringBuilder csv = new StringBuilder(
                "engine,rank,name,style,mean_points,spread,goal_difference,goals_for,delta_vs_baseline,band,beats_baseline,dominant,label\n");
        StringBuilder dominant = new StringBuilder("TACTICS LAB dominant-tactic report\n");
        dominant.append("club ").append(clubName).append(", season ").append(seasonId).append(", seed ")
                .append(cfg.seed()).append(", candidates ").append(cfg.candidates()).append(", rounds ")
                .append(cfg.rounds()).append(", field ").append(String.join("; ", fieldNames)).append('\n');
        dominant.append("A dominant tactic out-points every field side head to head beyond the noise band ")
                .append("(paired rounds): a balance bug (D31), fixed in the engine or data at once.\n");
        for (Run run : runs) {
            dominant.append(run.engine).append(": ").append(run.label).append('\n');
        }
        int flagged = 0;
        for (Run run : runs) {
            int rank = 0;
            Map<String, Eval> bestPerStyle = new LinkedHashMap<>();
            for (Eval e : run.ranked) {
                String style = TacticCandidates.styleOf(e.tactic, catalogue);
                bestPerStyle.putIfAbsent(style, e);
                csv.append(run.engine).append(',').append(++rank).append(',').append(e.name).append(',').append(style)
                        .append(',').append(f(e.mean())).append(',').append(f(e.spread())).append(',')
                        .append(e.goalDifference()).append(',')
                        .append(e.goalsFor).append(',').append(f(e.delta)).append(',').append(f(e.band)).append(',')
                        .append(e.beatsBaseline).append(',').append(e.dominant).append(',').append(run.label)
                        .append('\n');
                if (e.dominant) {
                    flagged++;
                    dominant.append("\nDOMINANT [").append(run.engine).append("] ").append(e.name).append(": ")
                            .append(TacticCandidates.describe(e.tactic, catalogue)).append("\n  mean points ")
                            .append(f(e.mean())).append(" against the baseline's ").append(f(run.baseline.mean()))
                            .append(" (band +-").append(f(e.band)).append("); points margin per round by opponent");
                    for (Map.Entry<String, double[]> m : e.marginVs.entrySet()) {
                        dominant.append(' ').append(m.getKey()).append(' ').append(f(mean(m.getValue())));
                    }
                    dominant.append('\n');
                }
            }
            csv.append(run.engine).append(",0,baseline,own,").append(f(run.baseline.mean())).append(',')
                    .append(f(run.baseline.spread())).append(',').append(run.baseline.goalDifference()).append(',')
                    .append(run.baseline.goalsFor).append(",0,0,false,false,").append(run.label).append('\n');
            for (Map.Entry<String, Eval> best : bestPerStyle.entrySet()) {
                writeTactic(outDir, run, best.getKey(), best.getValue(), tagEngine);
            }
        }
        if (flagged == 0) {
            dominant.append("\nNone: no candidate was dominant in this run.\n");
        }
        put(new File(outDir, "summary.csv"), csv.toString());
        put(new File(outDir, "dominant.txt"), dominant.toString());
    }

    private void writeTactic(File outDir, Run run, String style, Eval e, boolean tagEngine) throws IOException {
        String stem = clubName + " " + seasonId + " " + style + (tagEngine ? " " + run.engine : "");
        File json = TacticFiles.export(e.tactic, stem, catalogue, outDir);
        String fileName = json.getName();
        File readme = new File(outDir, fileName.substring(0, fileName.length() - TacticFiles.EXTENSION.length())
                + ".readme.txt");
        StringBuilder sb = new StringBuilder();
        sb.append(stem).append(" (").append(run.label).append(")\n\n");
        sb.append("The best '").append(style).append("' tactic tried for ").append(clubName).append(" in ")
                .append(seasonId).append(" on the ").append(run.engine).append(" engine.\n");
        sb.append("Choices: ").append(TacticCandidates.describe(e.tactic, catalogue)).append('\n');
        sb.append("Mean points a round (3-1-0, ").append(cfg.rounds()).append(" rounds): ").append(f(e.mean()))
                .append(" (spread ").append(f(e.spread())).append("); the club's own tactic: ")
                .append(f(run.baseline.mean())).append(".\n");
        sb.append(e.dominant ? "DOMINANT: it out-points every field side beyond the noise band (a balance bug, D31).\n"
                : "");
        sb.append(e.beatsBaseline
                ? "It beats the club's own tactic by more than the noise band (+-" + f(e.band) + ").\n"
                : "It does NOT beat the club's own tactic outside the noise band (+-" + f(e.band) + ").\n");
        sb.append("Goal difference ").append(e.goalDifference()).append(" (").append(e.goalsFor).append(" for, ")
                .append(e.goalsAgainst).append(" against).\n");
        sb.append("Stars (placeholder, D46): attack ").append(stars(e.goalsFor, run.baseline.goalsFor))
                .append(", defence ").append(stars(run.baseline.goalsAgainst, e.goalsAgainst)).append(" of 5.\n");
        put(readme, sb.toString());
    }

    /** 3 = level with the baseline; a fifth more or less moves one star (placeholder). */
    private static int stars(int value, int baseline) {
        double ratio = baseline <= 0 ? (value > 0 ? 2 : 1) : (double) value / baseline;
        return (int) Math.max(1, Math.min(5, Math.round(3 + (ratio - 1) / 0.2)));
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static void put(File f, String text) throws IOException {
        Files.writeString(f.toPath(), text, StandardCharsets.UTF_8);
    }
}
