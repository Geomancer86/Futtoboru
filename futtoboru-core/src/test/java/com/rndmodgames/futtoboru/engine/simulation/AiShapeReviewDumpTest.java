package com.rndmodgames.futtoboru.engine.simulation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * TAC66AI review (D86): how AI clubs set up in a 1965-66 First Division ECS slice, and results by shape and by setting.
 * Dumps to target/tac66-ai-review.txt. Not an assertion test; ECS capped by -Dtac66ai.cap (default 300).
 */
@Tag("slow")
class AiShapeReviewDumpTest extends BaseTest {

    private static final int CAP = Integer.getInteger("tac66ai.cap", 300);
    /** FIX-TAC66AI-B (TAC66AI-08): matches per arm of each controlled comparison */
    private static final int CMP = Integer.getInteger("tac66ai.cmp", 60);

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** points, goals for, goals against, matches */
    private static final class Tally {
        int n, pts, gf, ga, wins;
        void add(int f, int a) {
            n++;
            gf += f;
            ga += a;
            pts += f > a ? 3 : f == a ? 1 : 0;
            wins += f > a ? 1 : 0;
        }
        String show() {
            return String.format(Locale.ROOT, "n=%d  pts/match %.2f  win %.1f%%  GF %.2f  GA %.2f", n,
                    n == 0 ? 0 : pts / (double) n, n == 0 ? 0 : 100.0 * wins / n, n == 0 ? 0 : gf / (double) n,
                    n == 0 ? 0 : ga / (double) n);
        }
    }

    private record Side(String key, TeamSheet sheet, Club club) {
    }

    private record Played(int hg, int ag, Map<String, String> home, Map<String, String> away, int subsH, int subsA,
            int reds, int injuries, int cornersAgainstHome, int cornerGoalsAgainstHome, int shotsH, int shotsA,
            int foulsH, int foulsA) {
    }

    /**
     * FIX-TAC66AI-B: the AI sheet as a career makes it: the venue known (TAC66AI-02's situational reshape) and the bench
     * the era names for the competition (TAC66AI-06: the harness named none, so no substitute could come on).
     */
    static TeamSheet aiSheet(Club club, Club opponent, boolean home, java.time.LocalDateTime kickOff, String competition,
            RandomSource rng) {
        List<Player> fit = com.rndmodgames.futtoboru.engine.team.TeamSheets.available(club);
        AiTactics.Choice c = AiTactics.choose(null, club, opponent, home, kickOff, fit,
                com.rndmodgames.futtoboru.engine.team.TeamSelector.form(fit, rng), rng);
        TeamSheet sheet = c != null ? c.sheet()
                : com.rndmodgames.futtoboru.engine.team.TeamSelector.bestSheet(club.getId(), fit, null);
        var rules = com.rndmodgames.futtoboru.engine.era.EraRules.matchAt(kickOff.toLocalDate(), competition,
                club.getCountry() != null ? club.getCountry().getDataId() : null);
        int size = com.rndmodgames.futtoboru.engine.era.PostwarRules.substitutesNamed(rules);
        sheet.setBench(size > 0 ? com.rndmodgames.futtoboru.engine.team.Bench.pick(sheet, club, size,
                com.rndmodgames.futtoboru.engine.era.PostwarRules.substituteReason(rules)) : null);
        return sheet;
    }

    /** One played match of the dump, the home sheet's tactic optionally forced to {@code setting=step}. */
    private static Played play(EcsMatchEngineAdapter ecs, RandomSource root, Map<String, Club> clubs,
            Cal65AdvisoryTest.Pairing p, int idx, String setting, String step) {
        Club home = clubs.get(p.home());
        Club away = clubs.get(p.away());
        String key = "tac66ai:" + idx + ":" + p.date() + ":" + p.home() + "-" + p.away();
        MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
        InjuryRules rules = InjuryRules.current();
        RandomSource hurt = root.fork("injuries:" + key);
        java.time.LocalDateTime ko = p.date().atTime(15, 0);
        TeamSheet hs = aiSheet(home, away, true, ko, p.competition(), root.fork("ai:h:" + key));
        TeamSheet as = aiSheet(away, home, false, ko, p.competition(), root.fork("ai:a:" + key));
        if (setting != null) {
            com.rndmodgames.futtoboru.data.Tactic t = hs.getTactic().copy();
            t.setStep(setting, step);
            hs.applyTactic(t);
        }
        MatchFixture f = new MatchFixture(key, home, away, ko, weather, false, hs, as,
                MatchInjuries.roll(InstantMatchEngine.onField(hs, home), rules, hurt.fork("home")),
                MatchInjuries.roll(InstantMatchEngine.onField(as, away), rules, hurt.fork("away")), rules,
                null, p.competition());
        WatchedMatch w = ecs.watch(f, root.fork("match:" + key));
        w.playToEnd();
        MatchOutcome o = w.outcome();
        int sh = 0, sa = 0, reds = 0, injuries = 0, cornersAgainst = 0, cornerGoalsAgainst = 0;
        int shotsH = 0, shotsA = 0, foulsH = 0, foulsA = 0;
        int lastAwayCorner = -10;
        MatchEventLog log = MatchEventLog.decode(o.eventLog());
        if (log != null) {
            for (MatchEvent e : log.events()) {
                boolean homeSide = e.side() == com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME;
                switch (e.type()) {
                    case SUBSTITUTION -> {
                        if (homeSide) {
                            sh++;
                        } else {
                            sa++;
                        }
                    }
                    case SENDING_OFF -> reds++;
                    case SHOT -> {
                        if (homeSide) {
                            shotsH++;
                        } else {
                            shotsA++;
                        }
                    }
                    case FOUL -> {
                        if (homeSide) {
                            foulsH++;
                        } else {
                            foulsA++;
                        }
                    }
                    case INJURY -> injuries++;
                    case CORNER -> {
                        if (!homeSide) {
                            cornersAgainst++;
                            lastAwayCorner = e.minute();
                        }
                    }
                    case GOAL -> {
                        if (!homeSide && e.minute() - lastAwayCorner <= 1) {
                            cornerGoalsAgainst++;
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        return new Played(o.homeGoals(), o.awayGoals(), describe(hs), describe(as), sh, sa, reds, injuries,
                cornersAgainst, cornerGoalsAgainst, shotsH, shotsA, foulsH, foulsA);
    }

    private static double mean(double[] v) {
        double s = 0;
        for (double x : v) {
            s += x;
        }
        return v.length == 0 ? 0 : s / v.length;
    }

    private static double se(double[] v) {
        if (v.length < 2) {
            return 0;
        }
        double m = mean(v), s = 0;
        for (double x : v) {
            s += (x - m) * (x - m);
        }
        return Math.sqrt(s / (v.length - 1) / v.length);
    }

    private static Map<String, String> describe(TeamSheet s) {
        Map<String, String> m = new TreeMap<>();
        m.put("shape", String.valueOf(s.getShape()));
        s.getTactic().getSettings().forEach((k, v) -> m.put("step:" + k, k + "=" + v));
        for (String r : s.getTactic().getRoles().values()) {
            m.put("role:" + r, "role " + r);
        }
        m.put("book", "book " + s.hasCaptainsBook());
        boolean takers = s.getSetPieceTakers() != null;
        m.put("marker", "marker " + (takers && s.getSetPieceTakers().getMarkerId() != null));
        m.put("cornerTaker", "namedCornerTaker " + (takers && s.getSetPieceTakers().getCornerTakerId() != null));
        m.put("fkTaker", "namedFkTaker " + (takers && s.getSetPieceTakers().getFreeKickTakerId() != null));
        m.put("ltTaker", "namedLongThrowTaker " + (takers && s.getSetPieceTakers().getLongThrowTakerId() != null));
        return m;
    }

    @Test
    void dump() throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1965L));
        RandomSource root = RandomSource.seeded(1965L);
        List<Cal65AdvisoryTest.Pairing> pairs = Cal65AdvisoryTest.read("results_1965-66_first.csv", "football-league");
        Map<String, Club> clubs = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        for (Cal65AdvisoryTest.Pairing p : pairs) {
            for (String id : new String[] { p.home(), p.away() }) {
                if (!clubs.containsKey(id)) {
                    Club c = DatabaseLoader.getInstance().getClubByDataId(id);
                    for (Player player : c.getPlayers()) {
                        if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                            attributes.generatePlayerAttributes(player, player.getPerson(), p.date().atStartOfDay(),
                                    root.fork("attributes:" + player.getPerson().getId()));
                        }
                    }
                    // TAC66AI-07: a real game draws every club's manager trait at New Game; the harness did not
                    com.rndmodgames.futtoboru.engine.club.BoardTraits.ensure(c, GameData.loadDefault(),
                            root.fork("traits"), 1965);
                    clubs.put(id, c);
                    AiTactics.ensure(c, p.date().atStartOfDay(), ClubIdentities.loadDefault());
                }
            }
        }
        List<Cal65AdvisoryTest.Pairing> sample = new ArrayList<>();
        int step = Math.max(1, pairs.size() / CAP);
        for (int i = 0; i < pairs.size() && sample.size() < CAP; i += step) {
            sample.add(pairs.get(i));
        }
        EcsMatchEngineAdapter ecs = new EcsMatchEngineAdapter();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        List<Future<Played>> fs = new ArrayList<>();
        // CAL-TAC66: -Dtac66ai.cmpOnly=true skips the review slice (controlled comparisons only)
        boolean cmpOnly = Boolean.getBoolean("tac66ai.cmpOnly");
        try {
            for (int i = 0; i < (cmpOnly ? 0 : sample.size()); i++) {
                Cal65AdvisoryTest.Pairing p = sample.get(i);
                final int idx = i;
                fs.add(pool.submit((Callable<Played>) () -> play(ecs, root, clubs, p, idx, null, null)));
            }
            Map<String, Tally> byKey = new TreeMap<>();
            Tally all = new Tally();
            int subs = 0, reds = 0, goals = 0, injuries = 0;
            Map<String, Map<String, Integer>> clubShapes = new TreeMap<>();
            for (int i = 0; i < fs.size(); i++) {
                Played r = fs.get(i).get();
                Cal65AdvisoryTest.Pairing p = sample.get(i);
                subs += r.subsH() + r.subsA();
                reds += r.reds();
                injuries += r.injuries();
                goals += r.hg() + r.ag();
                for (int side = 0; side < 2; side++) {
                    Map<String, String> d = side == 0 ? r.home() : r.away();
                    int f = side == 0 ? r.hg() : r.ag();
                    int a = side == 0 ? r.ag() : r.hg();
                    all.add(f, a);
                    String club = side == 0 ? p.home() : p.away();
                    clubShapes.computeIfAbsent(club, k -> new TreeMap<>()).merge(d.get("shape"), 1, Integer::sum);
                    for (String v : d.values()) {
                        byKey.computeIfAbsent(v, k -> new Tally()).add(f, a);
                    }
                    if (side == 0) {
                        byKey.computeIfAbsent("HOME SIDE", k -> new Tally()).add(f, a);
                    }
                }
            }
            StringBuilder b = new StringBuilder();
            b.append("TAC66AI review, 1965-66 First Division, ECS, ").append(sample.size()).append(" matches\n");
            b.append("all sides: ").append(all.show()).append("\n");
            b.append(String.format(Locale.ROOT, "goals/match %.2f, subs/match %.2f, ECS injuries/match %.2f, reds/match %.3f%n",
                    goals / (double) sample.size(), subs / (double) sample.size(), injuries / (double) sample.size(),
                    reds / (double) sample.size()));
            b.append("\n== by setting (per side-match) ==\n");
            byKey.forEach((k, v) -> b.append(String.format("%-34s %s%n", k, v.show())));
            b.append("\n== club -> shapes drawn ==\n");
            clubShapes.forEach((k, v) -> b.append(String.format("%-28s %s%n", k, v)));
            // TAC66AI-08: strength-controlled comparisons: the same home club, the same seeds, one setting forced
            b.append("\n== controlled comparisons (home side forced, same club, same seeds; ").append(CMP)
                    .append(" matches per arm) ==\n");
            // CAL-TAC66: -Dtac66ai.arms=setting:step,... (the first arm of each setting is the paired base)
            String[][] arms = java.util.Arrays.stream(System.getProperty("tac66ai.arms",
                    "cornerDefence:zonal,cornerDefence:man,closing:wait,closing:goToMan,tempo:usual,tempo:patient")
                    .split(",")).map(a -> a.split(":")).toArray(String[][]::new);
            Map<String, List<Played>> base = new HashMap<>();
            for (String[] arm : arms) {
                List<Future<Played>> cf = new ArrayList<>();
                for (int i = 0; i < Math.min(CMP, sample.size()); i++) {
                    Cal65AdvisoryTest.Pairing p = sample.get(i);
                    final int idx = i;
                    cf.add(pool.submit((Callable<Played>) () -> play(ecs, root, clubs, p, idx, arm[0], arm[1])));
                }
                Tally t = new Tally();
                int ca = 0, cga = 0, shf = 0, sha = 0, ff = 0, fa = 0;
                List<Played> rows = new ArrayList<>();
                for (Future<Played> f : cf) {
                    Played r = f.get();
                    rows.add(r);
                    t.add(r.hg(), r.ag());
                    ca += r.cornersAgainstHome();
                    cga += r.cornerGoalsAgainstHome();
                    shf += r.shotsH();
                    sha += r.shotsA();
                    ff += r.foulsH();
                    fa += r.foulsA();
                }
                double n = Math.max(1, t.n);
                b.append(String.format(Locale.ROOT,
                        "%-24s %s  shots %.1f-%.1f  fouls by %.1f against %.1f  corners against %.2f  goals <=1' after them %d%n",
                        arm[0] + "=" + arm[1], t.show(), shf / n, sha / n, ff / n, fa / n, ca / n, cga));
                List<Played> b0 = base.putIfAbsent(arm[0], rows);
                if (b0 != null) { // paired difference to the setting's base arm (same fixtures, same seeds)
                    double[] dF = new double[rows.size()], dA = new double[rows.size()];
                    for (int k = 0; k < rows.size(); k++) {
                        dF[k] = rows.get(k).hg() - b0.get(k).hg();
                        dA[k] = rows.get(k).ag() - b0.get(k).ag();
                    }
                    b.append(String.format(Locale.ROOT, "%-24s paired vs base: GF %+.2f (se %.2f)  GA %+.2f (se %.2f)%n",
                            "", mean(dF), se(dF), mean(dA), se(dA)));
                }
            }
            Path out = Path.of("target/tac66-ai-review.txt");
            Files.createDirectories(out.getParent());
            Files.writeString(out, b.toString());
            System.out.println(b);
        } finally {
            pool.shutdown();
        }
    }
}
