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
            int reds) {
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
        try {
            for (int i = 0; i < sample.size(); i++) {
                Cal65AdvisoryTest.Pairing p = sample.get(i);
                final int idx = i;
                fs.add(pool.submit((Callable<Played>) () -> {
                    Club home = clubs.get(p.home());
                    Club away = clubs.get(p.away());
                    String key = "tac66ai:" + idx + ":" + p.date() + ":" + p.home() + "-" + p.away();
                    MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
                    InjuryRules rules = InjuryRules.current();
                    RandomSource hurt = root.fork("injuries:" + key);
                    TeamSheet hs = Cal65AdvisoryTest.aiSheet(home, away, p.date().atTime(15, 0), root.fork("ai:h:" + key));
                    TeamSheet as = Cal65AdvisoryTest.aiSheet(away, home, p.date().atTime(15, 0), root.fork("ai:a:" + key));
                    MatchFixture f = new MatchFixture(key, home, away, p.date().atTime(15, 0), weather, false, hs, as,
                            MatchInjuries.roll(InstantMatchEngine.onField(hs, home), rules, hurt.fork("home")),
                            MatchInjuries.roll(InstantMatchEngine.onField(as, away), rules, hurt.fork("away")), rules,
                            null, p.competition());
                    WatchedMatch w = ecs.watch(f, root.fork("match:" + key));
                    w.playToEnd();
                    MatchOutcome o = w.outcome();
                    int sh = 0, sa = 0, reds = 0;
                    MatchEventLog log = MatchEventLog.decode(o.eventLog());
                    if (log != null) {
                        for (MatchEvent e : log.events()) {
                            switch (e.type()) {
                                case SUBSTITUTION -> {
                                    if (e.side() == com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME) {
                                        sh++;
                                    } else {
                                        sa++;
                                    }
                                }
                                case SENDING_OFF -> reds++;
                                default -> {
                                }
                            }
                        }
                    }
                    return new Played(o.homeGoals(), o.awayGoals(), describe(hs), describe(as), sh, sa, reds);
                }));
            }
            Map<String, Tally> byKey = new TreeMap<>();
            Tally all = new Tally();
            int subs = 0, reds = 0, goals = 0;
            Map<String, Map<String, Integer>> clubShapes = new TreeMap<>();
            for (int i = 0; i < fs.size(); i++) {
                Played r = fs.get(i).get();
                Cal65AdvisoryTest.Pairing p = sample.get(i);
                subs += r.subsH() + r.subsA();
                reds += r.reds();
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
            b.append(String.format(Locale.ROOT, "goals/match %.2f, subs/match %.2f, reds/match %.3f%n",
                    goals / (double) sample.size(), subs / (double) sample.size(), reds / (double) sample.size()));
            b.append("\n== by setting (per side-match) ==\n");
            byKey.forEach((k, v) -> b.append(String.format("%-34s %s%n", k, v.show())));
            b.append("\n== club -> shapes drawn ==\n");
            clubShapes.forEach((k, v) -> b.append(String.format("%-28s %s%n", k, v)));
            Path out = Path.of("target/tac66-ai-review.txt");
            Files.createDirectories(out.getParent());
            Files.writeString(out, b.toString());
            System.out.println(b);
        } finally {
            pool.shutdown();
        }
    }
}
