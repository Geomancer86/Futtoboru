package com.rndmodgames.futtoboru.autotest.drift;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Band;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Line;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Row;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DIV-00 drift and plausibility probe (WORLD_DIVERGENCE section 10 P1): plays N seeded careers from the 1888-89 start
 * with nobody at the desk (the fixture's manager at Preston takes no action, so every club runs on its AI/default
 * paths), then measures how far each season drifts from the real history (D17 reference data, read here only) and
 * whether the free world stays believable. Writes {@code target/drift/drift-report.md} and {@code drift-report.json}.
 *
 * Advisory: never asserts on a band; a row is GREEN, AMBER or RED. Tagged {@code drift}, out of every Maven tier; run
 * {@code ./mvnw -B -pl futtoboru-core test -Dtest=DriftProbe -Ddrift.seeds=4 -Ddrift.seasons=2}, or Jenkins
 * "Futtoboru DEV" with {@code RUN_DRIFT=true}. Knobs: {@code drift.seeds} (default 1), {@code drift.seasons} (1),
 * {@code drift.firstSeed} (1), {@code drift.engine} (instant | ecs).
 */
@Tag("drift")
class DriftProbe extends BaseTest {

    static final int DAY_BUDGET = 800;

    /** What one seed's season left behind. */
    record SeasonSample(String season, List<Row> table, Map<String, String> cupWinners, List<Double> balances,
            List<Integer> squads, List<Integer> arrivals, Set<String> leagueClubs) {
    }

    @Test
    void probe() throws IOException {
        int seeds = Integer.getInteger("drift.seeds", 1);
        int seasons = Integer.getInteger("drift.seasons", 1);
        int first = Integer.getInteger("drift.firstSeed", 1);
        String engine = MatchEngine.ECS.equalsIgnoreCase(System.getProperty("drift.engine", "").trim())
                ? MatchEngine.ECS : MatchEngine.INSTANT;
        Map<Integer, List<SeasonSample>> bySeason = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        long t0 = System.currentTimeMillis();
        for (int i = 0; i < seeds; i++) {
            long seed = first + i;
            long s0 = System.currentTimeMillis();
            MatchEngines.select(engine);
            try {
                List<SeasonSample> samples = playSeed(seed, seasons);
                for (int s = 0; s < samples.size(); s++) {
                    bySeason.computeIfAbsent(s, k -> new ArrayList<>()).add(samples.get(s));
                    SeasonSample x = samples.get(s);
                    notes.add("seed " + seed + " " + x.season() + ": champion " + top(x.table()) + ", cup "
                            + x.cupWinners() + " (" + (System.currentTimeMillis() - s0) / 1000 + " s)");
                }
            } catch (Throwable e) {
                notes.add("seed " + seed + " STOPPED: " + e); // advisory: a broken seed is reported, not thrown
            } finally {
                MatchEngines.reset();
            }
        }
        DatabaseLoader.resetDatabaseLoaderInstance();

        Path docs = DriftMetrics.findDocsData();
        List<Line> lines = new ArrayList<>();
        bySeason.forEach((idx, samples) -> lines.addAll(measure(samples, docs)));
        String header = String.format(Locale.ROOT, "%d seed(s) from %d, %d season(s) each, engine %s, %d s. History: %s.",
                seeds, first, seasons, engine, (System.currentTimeMillis() - t0) / 1000,
                docs == null ? "docs/data not found (plausibility bands only)" : "docs/data results_*.csv, facup_*.csv");
        Path out = Paths.get("target", "drift");
        Files.createDirectories(out);
        Files.writeString(out.resolve("drift-report.md"), DriftMetrics.markdown(header, lines, notes),
                StandardCharsets.UTF_8);
        Files.writeString(out.resolve("drift-report.json"), DriftMetrics.json(header, lines, notes),
                StandardCharsets.UTF_8);
        long red = lines.stream().filter(l -> l.band() == Band.RED).count();
        long amber = lines.stream().filter(l -> l.band() == Band.AMBER).count();
        // the first line is what Jenkins puts in the build description
        Files.writeString(out.resolve("drift-summary.txt"), "drift: " + DriftMetrics.worst(lines) + ", " + red
                + " red, " + amber + " amber of " + lines.size() + " rows\n", StandardCharsets.UTF_8);
        System.out.println("DRIFT " + header + " -> " + out.toAbsolutePath());
    }

    static String top(List<Row> table) {
        return table.isEmpty() ? "-" : table.get(0).clubId();
    }

    static List<SeasonSample> playSeed(long seed, int seasons) {
        Futtoboru app = new Futtoboru(seed);
        SaveGame game = NewGameFixture.newGameInSession(app);
        Map<Long, Set<Long>> squads = squadIds(game);
        List<SeasonSample> out = new ArrayList<>();
        for (int season = 1; season <= seasons; season++) {
            int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
            int day = 0;
            while (app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before && ++day <= DAY_BUDGET) {
                NewGameFixture.play(app, game, 1, true);
            }
            for (int extra = 0; extra < 200 && !nextEditionsExist(game, season - 1); extra++) {
                NewGameFixture.play(app, game, 1, true);
            }
            Map<Long, Set<Long>> now = squadIds(game);
            out.add(sample(game, season - 1, squads, now));
            squads = now;
        }
        return out;
    }

    static boolean nextEditionsExist(SaveGame game, int index) {
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league.getEditions().size() > index && !league.getEditions().get(index).getFinalStandings().isEmpty()
                    && league.getEditions().size() <= index + 1) {
                return false;
            }
        }
        return true;
    }

    static Map<Long, Set<Long>> squadIds(SaveGame game) {
        Map<Long, Set<Long>> m = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            Set<Long> ids = new HashSet<>();
            if (c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    ids.add(p.getId());
                }
            }
            m.put(c.getId(), ids);
        }
        return m;
    }

    static SeasonSample sample(SaveGame game, int index, Map<Long, Set<Long>> before, Map<Long, Set<Long>> after) {
        Map<Long, String> dataIds = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            dataIds.put(c.getId(), c.getDataId() != null ? c.getDataId() : String.valueOf(c.getId()));
        }
        String season = "season " + (index + 1);
        List<Row> table = new ArrayList<>();
        // the top league (the Football League in 1888-89): the finished edition with the most clubs
        CompetitionEdition top = null;
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league.getEditions().size() <= index) {
                continue;
            }
            CompetitionEdition e = league.getEditions().get(index);
            if (top == null || e.getFinalStandings().size() > top.getFinalStandings().size()) {
                top = e;
            }
        }
        if (top != null) {
            season = label(top, season);
            for (LeagueStandingRow r : top.getFinalStandings()) {
                table.add(new Row(dataIds.get(r.getClubId()), n(r.getPlayed()), n(r.getWon()), n(r.getDrawn()),
                        n(r.getLost()), n(r.getGoalsFor()), n(r.getGoalsAgainst()), n(r.getPoints())));
            }
        }
        Map<String, String> cups = new LinkedHashMap<>();
        for (Competition cup : game.getAllCups()) {
            if (cup.getEditions().size() > index) {
                Long w = cup.getEditions().get(index).getChampionsId();
                cups.put(cup.getDataId() != null ? cup.getDataId() : cup.getName(), w == null ? null : dataIds.get(w));
            }
        }
        Set<String> leagueClubs = new HashSet<>();
        for (Row r : table) {
            leagueClubs.add(r.clubId());
        }
        List<Double> balances = new ArrayList<>();
        List<Integer> squadSizes = new ArrayList<>();
        List<Integer> arrivals = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (!leagueClubs.contains(dataIds.get(c.getId()))) {
                continue;
            }
            BigDecimal b = c.getClubBalance();
            if (b != null) {
                balances.add(b.doubleValue());
            }
            Set<Long> now = after.getOrDefault(c.getId(), Set.of());
            squadSizes.add(now.size());
            Set<Long> was = before.getOrDefault(c.getId(), Set.of());
            int in = 0;
            for (Long id : now) {
                if (!was.contains(id)) {
                    in++;
                }
            }
            arrivals.add(in);
        }
        return new SeasonSample(season, table, cups, balances, squadSizes, arrivals, leagueClubs);
    }

    static String label(CompetitionEdition e, String fallback) {
        if (e.getStartDate() == null) {
            return fallback;
        }
        int y = e.getStartDate().getYear();
        return String.format(Locale.ROOT, "%d-%02d", y, (y + 1) % 100);
    }

    static int n(Integer v) {
        return v == null ? 0 : v;
    }

    /** The rows for one season over all seeds. */
    static List<Line> measure(List<SeasonSample> samples, Path docs) {
        String season = samples.get(0).season();
        List<Line> lines = new ArrayList<>();
        List<Row> realTable = List.of();
        Map<String, String> realCup = Map.of();
        if (docs != null) {
            try {
                realTable = DriftMetrics.table(DriftMetrics.readResults(docs.resolve("results_" + season + ".csv")));
                realCup = DriftMetrics.cupReach(DriftMetrics.readResults(docs.resolve("facup_" + season + ".csv")));
            } catch (IOException | RuntimeException e) {
                realTable = List.of();
            }
        }
        boolean history = !realTable.isEmpty();

        if (history) {
            List<Double> rho = new ArrayList<>();
            List<Double> pos = new ArrayList<>();
            for (SeasonSample s : samples) {
                rho.add(DriftMetrics.spearman(s.table(), realTable));
                pos.add(DriftMetrics.meanPositionDiff(s.table(), realTable));
            }
            double r = DriftMetrics.mean(rho);
            lines.add(line(season, "table order vs history (Spearman)", rho, "1 = real order",
                    DriftMetrics.band(r, 0.5, 1, 0.2, 1), "real champion " + top(realTable)));
            double p = DriftMetrics.mean(pos);
            lines.add(line(season, "mean final-position shift", pos, "0 = real table",
                    DriftMetrics.band(p, 0, 2.5, 0, 4), null));
        }
        List<Double> gpg = new ArrayList<>();
        List<Double> share = new ArrayList<>();
        for (SeasonSample s : samples) {
            gpg.add(DriftMetrics.goalsPerGame(s.table()));
            share.add(DriftMetrics.championShare(s.table()));
        }
        double realGpg = history ? DriftMetrics.goalsPerGame(realTable) : Double.NaN;
        lines.add(line(season, "league goals per game", gpg,
                history ? "real " + DriftMetrics.fmt(realGpg) : "band 3.0..5.5",
                DriftMetrics.goalsBand(DriftMetrics.mean(gpg), realGpg), null));
        double realShare = history ? DriftMetrics.championShare(realTable) : Double.NaN;
        lines.add(line(season, "champion's share of points", share,
                (history ? "real " + DriftMetrics.fmt(realShare) + ", " : "") + "band 0.60..0.95",
                DriftMetrics.band(DriftMetrics.mean(share), 0.6, 0.95, 0.5, 0.97), null));

        // cup winners: one row per cup, the share of seeds whose winner is plausible
        Map<String, List<Double>> cupScores = new LinkedHashMap<>();
        Map<String, List<String>> cupWinners = new LinkedHashMap<>();
        for (SeasonSample s : samples) {
            for (Map.Entry<String, String> c : s.cupWinners().entrySet()) {
                Map<String, String> reach = "fa-cup".equals(c.getKey()) ? realCup : Map.of();
                Band b = DriftMetrics.cupWinnerBand(c.getValue(), reach, s.leagueClubs().contains(c.getValue()));
                cupScores.computeIfAbsent(c.getKey(), k -> new ArrayList<>())
                        .add(b == Band.GREEN ? 1.0 : b == Band.AMBER ? 0.5 : 0.0);
                cupWinners.computeIfAbsent(c.getKey(), k -> new ArrayList<>()).add(c.getValue());
            }
        }
        cupScores.forEach((cup, scores) -> {
            double m = DriftMetrics.mean(scores);
            lines.add(line(season, cup + " winner plausibility", scores,
                    "1 = a real semi-finalist, 0.5 = entered", DriftMetrics.band(m, 0.75, 1, 0.4, 1),
                    "winners " + cupWinners.get(cup)));
        });

        List<Double> debt = new ArrayList<>();
        List<Double> gini = new ArrayList<>();
        List<Double> squad = new ArrayList<>();
        List<Double> minSquad = new ArrayList<>();
        List<Double> signings = new ArrayList<>();
        for (SeasonSample s : samples) {
            long neg = s.balances().stream().filter(b -> b < 0).count();
            debt.add(s.balances().isEmpty() ? Double.NaN : (double) neg / s.balances().size());
            gini.add(DriftMetrics.gini(s.balances()));
            squad.add(s.squads().stream().mapToInt(Integer::intValue).average().orElse(Double.NaN));
            minSquad.add((double) s.squads().stream().mapToInt(Integer::intValue).min().orElse(0));
            signings.add(s.arrivals().stream().mapToInt(Integer::intValue).average().orElse(Double.NaN));
        }
        lines.add(line(season, "league clubs in debt (share)", debt, "band 0..0.25",
                DriftMetrics.band(DriftMetrics.mean(debt), 0, 0.25, 0, 0.5), null));
        lines.add(line(season, "club money spread (Gini of balances)", gini, "band 0..0.5",
                DriftMetrics.band(DriftMetrics.mean(gini), 0, 0.5, 0, 0.7), null));
        lines.add(line(season, "squad size (mean per league club)", squad, "band 16..35",
                DriftMetrics.band(DriftMetrics.mean(squad), 16, 35, 12, 45), null));
        lines.add(line(season, "smallest squad", minSquad, "band 14+",
                DriftMetrics.band(DriftMetrics.mean(minSquad), 14, 1000, 11, 1000), null));
        lines.add(line(season, "new players per league club", signings, "band 1..10",
                DriftMetrics.band(DriftMetrics.mean(signings), 1, 10, 0.3, 15), "arrivals in the squad list"));
        return lines;
    }

    static Line line(String season, String metric, List<Double> values, String reference, Band band, String note) {
        double min = Double.NaN;
        double max = Double.NaN;
        for (double v : values) {
            if (!Double.isNaN(v)) {
                min = Double.isNaN(min) ? v : Math.min(min, v);
                max = Double.isNaN(max) ? v : Math.max(max, v);
            }
        }
        return new Line(season, metric, DriftMetrics.mean(values), min, max, reference, band, note);
    }
}
