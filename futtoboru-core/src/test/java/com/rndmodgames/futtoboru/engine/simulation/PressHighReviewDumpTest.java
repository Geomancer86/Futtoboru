package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.DumpStamp;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * CAL-PRESS-A (FUT-07 card 9, D86/D31): why closing:pressHigh still nets goals after CAL-TAC66-B and FATIGUE-BITE.
 * Plays N paired 1965-66 First Division ECS matches (the home AI sheet forced to closing:wait, then closing:pressHigh;
 * same club, same seeds: AiShapeReviewDumpTest's paired arms) and reads, by 15-minute period: paired GF/GA with
 * standard errors, balls the home side wins in their third and what follows within 15 s, the beaten-press gap (the
 * engine's {@code trackPress} rule replayed by the probe; for the wait arm a shadow with the press arm's zone depth)
 * and what the other side does in it, and the sides' reserve at 45/60/75/90. Measure only: reads components, changes
 * no match. Dumps to target/cal-press-a.txt. {@code -Dpresshigh.pairs} (300), {@code -Dpresshigh.threads}
 * (cores / 2), {@code -Dpresshigh.budgetMin} (20: pairs not done by then are left out of the table).
 * CAL-PRESS-B: the press arm's windows are the engine's own ({@code pressBeatenUntil}, the real-break rule); the
 * wait arm keeps the shadow of CAL-TAC66-B's rule. The wait arm's "engine windows" are its captain's book ordering
 * closing:pressHigh when behind from the 60th minute (leanings.json book.chasing, TAC66-17), not a zone switch bug.
 */
@ReviewDump(minutes = 30)
class PressHighReviewDumpTest extends BaseTest {

    private static final int PAIRS = Integer.getInteger("presshigh.pairs", 300);
    private static final int THREADS = Integer.getInteger("presshigh.threads",
            Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
    private static final int BUDGET_MIN = Integer.getInteger("presshigh.budgetMin", 20);
    private static final double FOLLOW_S = 15, GATE = 0.45;
    private static final int P = 6; // 15-minute periods, added time in the last of each half's
    private static final int[] MARKS = { 45, 60, 75, 90 };
    private static final String[] PERIOD = { "0-15", "15-30", "30-45", "45-60", "60-75", "75-90" };

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** One played match, home frame. */
    static final class Probe {
        int gf, ga;
        final int[] gfP = new int[P], gaP = new int[P];
        final int[] shotsF = new int[P], shotsA = new int[P];
        /** raw last-touch flips the home side wins in their third (CAL-TAC66-B's count; deflections included) */
        int rawWonAtt;
        /** home wins the ball (confirmed owner) in their third, and a home shot / goal within 15 s */
        final int[] wonAtt = new int[P], wonAttShot = new int[P], wonAttGoal = new int[P];
        /** any open-play turnover: home wins (shot within 15 s) and away wins (away shot within 15 s) */
        int wonAll, wonAllShot, lostAll, lostAllShotAgainst;
        /** ticks the ball is theirs in the home press zone (the press arm presses there; the wait arm does not) */
        final long[] pressTicks = new long[P];
        /** beaten-press windows (home's press played through) and what follows within 15 s */
        final int[] windows = new int[P], winShotA = new int[P], winGoalA = new int[P], winShotF = new int[P],
                winGoalF = new int[P];
        /** shots against while the window is actually open (until won back / dead / 15 s) */
        int winShotAOpen;
        /** how windows end: won back by home, ball dead, ran out 15 s, replaced by a new window */
        final int[] winEnd = new int[4];
        long winTicks;
        /** engine's own windows (press arm: cross-check of the replay) */
        int engineWindows;
        /** each goal / shot counted once: for, after a home win in their third (<= 15 s); against, after a window opened */
        int pressGoalsF, windowGoalsA, pressShotsF, windowShotsA;
        final double[][] reserve = new double[2][MARKS.length];
        final double[] fitShare = new double[MARKS.length];
        long homeTicks, inPlayTicks;
        double depth;
        int hz = 10;
    }

    private record Arm(String step, Probe probe) {
    }

    private static Probe play(EcsMatchEngineAdapter ecs, RandomSource root, Map<String, Club> clubs,
            Cal65AdvisoryTest.Pairing p, int idx, String step, double shadowDepth) {
        Club home = clubs.get(p.home());
        Club away = clubs.get(p.away());
        // the same key as AiShapeReviewDumpTest's controlled arms: same seeds
        String key = "tac66ai:" + idx + ":" + p.date() + ":" + p.home() + "-" + p.away();
        MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
        InjuryRules rules = InjuryRules.current();
        RandomSource hurt = root.fork("injuries:" + key);
        LocalDateTime ko = p.date().atTime(15, 0);
        TeamSheet hs = AiShapeReviewDumpTest.aiSheet(home, away, true, ko, p.competition(), root.fork("ai:h:" + key));
        TeamSheet as = AiShapeReviewDumpTest.aiSheet(away, home, false, ko, p.competition(), root.fork("ai:a:" + key));
        Tactic t = hs.getTactic().copy();
        t.setStep("closing", step);
        hs.applyTactic(t);
        MatchFixture f = new MatchFixture(key, home, away, ko, weather, false, hs, as,
                MatchInjuries.roll(InstantMatchEngine.onField(hs, home), rules, hurt.fork("home")),
                MatchInjuries.roll(InstantMatchEngine.onField(as, away), rules, hurt.fork("away")), rules, null,
                p.competition());
        WatchedMatch w = ecs.watch(f, root.fork("match:" + key));
        Probe q = new Probe();
        List<long[]> changes = new ArrayList<>(); // {tick, team, third}
        List<long[]> wins = new ArrayList<>(); // {open, end}
        run(w.live(), EcsMatchEngineAdapter.pitchParams(f).lengthM() / 2, shadowDepth, q, changes, wins);
        MatchOutcome o = w.outcome();
        MatchEventLog log = MatchEventLog.decode(o.eventLog());
        q.gf = o.homeGoals();
        q.ga = o.awayGoals();
        int hz = log.tickHz();
        long follow = Math.round(FOLLOW_S * hz);
        List<MatchEvent> ev = new ArrayList<>();
        for (MatchEvent e : log.events()) {
            if (e.side() == null) {
                continue;
            }
            boolean h = e.side() == Team.HOME;
            int per = period(e.tick(), hz);
            if (e.type() == MatchEventType.GOAL) {
                (h ? q.gfP : q.gaP)[per]++;
                ev.add(e);
            } else if (e.type() == MatchEventType.SHOT) {
                (h ? q.shotsF : q.shotsA)[per]++;
                ev.add(e);
            }
        }
        for (long[] c : changes) {
            boolean homeWon = c[1] == 0;
            boolean shot = false, goal = false;
            for (MatchEvent e : ev) {
                if (e.tick() > c[0] && e.tick() <= c[0] + follow && e.side().ordinal() == c[1]) {
                    shot |= e.type() == MatchEventType.SHOT;
                    goal |= e.type() == MatchEventType.GOAL;
                }
            }
            int per = period(c[0], hz);
            if (homeWon) {
                q.wonAll++;
                q.wonAllShot += shot ? 1 : 0;
                if (c[2] == 2) {
                    q.wonAtt[per]++;
                    q.wonAttShot[per] += shot ? 1 : 0;
                    q.wonAttGoal[per] += goal ? 1 : 0;
                }
            } else {
                q.lostAll++;
                q.lostAllShotAgainst += shot ? 1 : 0;
            }
        }
        for (long[] win : wins) {
            int per = period(win[0], hz);
            q.windows[per]++;
            boolean sA = false, gA = false, sF = false, gF = false, sOpen = false;
            for (MatchEvent e : ev) {
                if (e.tick() <= win[0] || e.tick() > win[0] + follow) {
                    continue;
                }
                boolean h = e.side() == Team.HOME;
                boolean shot = e.type() == MatchEventType.SHOT;
                if (h) {
                    sF |= shot;
                    gF |= !shot;
                } else {
                    sA |= shot;
                    gA |= !shot;
                    sOpen |= shot && e.tick() <= win[1];
                }
            }
            q.winShotA[per] += sA ? 1 : 0;
            q.winGoalA[per] += gA ? 1 : 0;
            q.winShotF[per] += sF ? 1 : 0;
            q.winGoalF[per] += gF ? 1 : 0;
            q.winShotAOpen += sOpen ? 1 : 0;
        }
        for (MatchEvent e : ev) {
            boolean goal = e.type() == MatchEventType.GOAL;
            if (e.side() == Team.HOME) {
                boolean after = false;
                for (long[] c : changes) {
                    after |= c[1] == 0 && c[2] == 2 && c[0] < e.tick() && e.tick() <= c[0] + follow;
                }
                q.pressGoalsF += goal && after ? 1 : 0;
                q.pressShotsF += !goal && after ? 1 : 0;
            } else {
                boolean after = false;
                for (long[] win : wins) {
                    after |= win[0] < e.tick() && e.tick() <= win[0] + follow;
                }
                q.windowGoalsA += goal && after ? 1 : 0;
                q.windowShotsA += !goal && after ? 1 : 0;
            }
        }
        return q;
    }

    private static int period(long tick, int hz) {
        return (int) Math.min(P - 1, tick / (15L * 60 * hz));
    }

    /** Plays to the end, replaying the engine's trackPress for the home side and reading turnovers and reserve. */
    private static void run(EcsMatchEngine.Live live, double hl, double shadowDepth, Probe q, List<long[]> changes,
            List<long[]> wins) {
        var engine = live.world().engine();
        Entity ballE = engine.getEntitiesFor(Families.all(BallComponent.class)).get(0);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        TeamTacticsComponent homeTc = null;
        for (Entity e : engine.getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                homeTc = tc;
            }
        }
        TeamPhaseComponent homePh = null;
        for (Entity e : engine.getEntitiesFor(Families.all(TeamPhaseComponent.class))) {
            TeamPhaseComponent ph = e.getComponent(TeamPhaseComponent.class);
            if (ph.team == Team.HOME.ordinal()) {
                homePh = ph;
            }
        }
        var playE = engine.getEntitiesFor(Families.all(PlayStateComponent.class));
        PlayStateComponent play = playE.size() == 0 ? null : playE.get(0).getComponent(PlayStateComponent.class);
        var men = engine.getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class));
        int hz = (int) Math.round(1.0 / live.world().tickSeconds());
        q.hz = hz;
        double depth = homeTc != null && homeTc.knobs().pressFromM() > 0 ? homeTc.knobs().pressFromM() : shadowDepth;
        q.depth = depth;
        boolean engineArm = homeTc != null && homeTc.knobs().pressFromM() > 0;
        long windowTicks = Math.round(FOLLOW_S * hz);
        int lastTeam = -1, lastOwner = -1;
        long inPlaySince = -1;
        int mark = 0;
        boolean pressing = false;
        long open = -1, until = -1, lastEngine = -1;
        while (!live.finished()) {
            live.tick();
            long t = live.ticksDone();
            boolean inPlay = play == null || play.inPlay();
            if (!inPlay) {
                inPlaySince = -1;
            } else if (inPlaySince < 0) {
                inPlaySince = t;
            }
            PossessionComponent poss = ballE.getComponent(PossessionComponent.class);
            int team = poss == null ? -1 : poss.lastTouchTeam;
            if (inPlay) {
                q.inPlayTicks++;
                q.homeTicks += team == 0 ? 1 : 0;
            }
            if (team == 0 && lastTeam == 1 && inPlay && t - inPlaySince > hz && homeTc != null
                    && homeTc.attackSign * ball.x >= hl / 3) {
                q.rawWonAtt++;
            }
            int owner = homePh == null ? -1 : homePh.ownerTeam;
            if (owner >= 0 && lastOwner >= 0 && owner != lastOwner && inPlay && t - inPlaySince > hz && homeTc != null) {
                double fwd = homeTc.attackSign * ball.x;
                int third = fwd < -hl / 3 ? 0 : fwd < hl / 3 ? 1 : 2;
                changes.add(new long[] { t, owner, third });
            }
            if (owner >= 0) {
                lastOwner = owner;
            }
            if (team >= 0) {
                lastTeam = team;
            }
            // CAL-PRESS-B: the press arm reads the engine's own window (TeamPhaseComponent.pressBeatenUntil); the wait
            // arm replays CAL-TAC66-B's rule (any ball out of the zone) as a shadow with the press arm's zone depth
            if (engineArm && homePh != null) {
                long u = homePh.pressBeatenUntil;
                if (open >= 0 && (u < 0 || t >= until)) {
                    int end = t >= until ? 2 : inPlay ? 0 : 1;
                    q.winEnd[end]++;
                    long close = end == 2 ? until : t;
                    q.winTicks += close - open;
                    wins.add(new long[] { open, close });
                    open = -1;
                }
                if (u >= 0 && u > t && u != until) {
                    if (open >= 0) {
                        q.winEnd[3]++;
                        q.winTicks += t - open;
                        wins.add(new long[] { open, t });
                    }
                    open = t;
                    until = u;
                }
                if (homePh.pressing) {
                    q.pressTicks[period(t, hz)]++;
                }
            } else if (homeTc != null && depth > 0) {
                double fwd = homeTc.attackSign * ball.x;
                if (open >= 0 && t >= until) {
                    q.winEnd[2]++;
                    q.winTicks += until - open;
                    wins.add(new long[] { open, until });
                    open = -1;
                }
                if (!inPlay || team == 0 || team < 0) {
                    if (open >= 0) {
                        q.winEnd[inPlay ? 0 : 1]++;
                        q.winTicks += t - open;
                        wins.add(new long[] { open, t });
                        open = -1;
                    }
                    pressing = false;
                } else if (fwd >= hl - depth) {
                    pressing = true;
                } else if (pressing) {
                    pressing = false;
                    if (open >= 0) {
                        q.winEnd[3]++;
                        q.winTicks += t - open;
                        wins.add(new long[] { open, t });
                    }
                    open = t;
                    until = t + windowTicks;
                }
                if (pressing) {
                    q.pressTicks[period(t, hz)]++;
                }
            }
            if (homePh != null && homePh.pressBeatenUntil >= 0 && homePh.pressBeatenUntil != lastEngine) {
                q.engineWindows++;
                lastEngine = homePh.pressBeatenUntil;
            }
            if (mark < MARKS.length && t >= (long) MARKS[mark] * 60 * hz) {
                double[] sum = new double[2];
                int[] n = new int[2];
                int fit = 0;
                for (Entity e : men) {
                    BodyComponent b = e.getComponent(BodyComponent.class);
                    if (b.slot == 0) {
                        continue;
                    }
                    double r = e.getComponent(AthleteComponent.class).reserve;
                    sum[b.team.ordinal()] += r;
                    n[b.team.ordinal()]++;
                    fit += b.team == Team.HOME && r >= GATE ? 1 : 0;
                }
                for (int s = 0; s < 2; s++) {
                    q.reserve[s][mark] = n[s] == 0 ? 0 : sum[s] / n[s];
                }
                q.fitShare[mark] = n[0] == 0 ? 0 : fit / (double) n[0];
                mark++;
            }
        }
        if (open >= 0) {
            q.winEnd[2]++;
            q.winTicks += Math.min(until, live.ticksDone()) - open;
            wins.add(new long[] { open, until });
        }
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

    private interface Field {
        double of(Probe q);
    }

    /** "wait  press  diff (se)" of one per-match figure over the paired rows. */
    private static String row(String label, List<Arm[]> rows, Field f) {
        int n = rows.size();
        double[] a = new double[n], b = new double[n], d = new double[n];
        for (int i = 0; i < n; i++) {
            a[i] = f.of(rows.get(i)[0].probe());
            b[i] = f.of(rows.get(i)[1].probe());
            d[i] = b[i] - a[i];
        }
        return String.format(Locale.ROOT, "%-44s %8.3f %8.3f %+8.3f (se %.3f)%n", label, mean(a), mean(b), mean(d), se(d));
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
                    BoardTraits.ensure(c, GameData.loadDefault(), root.fork("traits"), 1965);
                    clubs.put(id, c);
                    AiTactics.ensure(c, p.date().atStartOfDay(), ClubIdentities.loadDefault());
                }
            }
        }
        List<Cal65AdvisoryTest.Pairing> sample = new ArrayList<>();
        // pairs.size() >= PAIRS takes the first PAIRS fixtures, as AiShapeReviewDumpTest's controlled arms do
        int step = Math.max(1, pairs.size() / PAIRS);
        for (int i = 0; i < pairs.size() && sample.size() < PAIRS; i += step) {
            sample.add(pairs.get(i));
        }
        EcsMatchEngineAdapter ecs = new EcsMatchEngineAdapter();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS, r -> {
            Thread th = new Thread(r, "cal-press-a");
            th.setDaemon(true);
            return th;
        });
        long started = System.nanoTime();
        long deadline = started + TimeUnit.MINUTES.toNanos(BUDGET_MIN);
        List<Future<Arm[]>> fs = new ArrayList<>();
        List<Arm[]> rows = new ArrayList<>();
        try {
            for (int i = 0; i < sample.size(); i++) {
                Cal65AdvisoryTest.Pairing p = sample.get(i);
                final int idx = i;
                fs.add(pool.submit(() -> {
                    Probe press = play(ecs, root, clubs, p, idx, "pressHigh", 0);
                    Probe wait = play(ecs, root, clubs, p, idx, "wait", press.depth);
                    return new Arm[] { new Arm("wait", wait), new Arm("pressHigh", press) };
                }));
            }
            int late = 0;
            for (Future<Arm[]> f : fs) {
                long left = deadline - System.nanoTime();
                try {
                    rows.add(f.get(Math.max(1, left), TimeUnit.NANOSECONDS));
                } catch (TimeoutException e) {
                    f.cancel(false);
                    late++;
                }
            }
            double mins = (System.nanoTime() - started) / 6e10;
            StringBuilder b = new StringBuilder();
            b.append(String.format(Locale.ROOT,
                    "CAL-PRESS-A, %s, 1965-66 First Division, home AI sheet forced closing:wait v closing:pressHigh "
                            + "(same club, same seeds); %d pairs (%d left out by the %d-min budget), %.1f min, %d threads%n",
                    EcsMatchEngine.ENGINE_VERSION, rows.size(), late, BUDGET_MIN, mins, THREADS));
            if (!rows.isEmpty()) {
                b.append(String.format(Locale.ROOT, "press zone depth %.1f m (wait arm: shadow windows with the same rule)%n%n",
                        rows.get(0)[1].probe().depth));
            }
            b.append(String.format(Locale.ROOT, "%-44s %8s %8s %8s%n", "per match (home side)", "wait", "press", "diff"));
            b.append(row("GF", rows, q -> q.gf));
            b.append(row("GA", rows, q -> q.ga));
            b.append(row("net (GF - GA)", rows, q -> q.gf - q.ga));
            b.append(row("shots for", rows, q -> sum(q.shotsF)));
            b.append(row("shots against", rows, q -> sum(q.shotsA)));
            b.append(row("possession %", rows, q -> 100.0 * q.homeTicks / Math.max(1, q.inPlayTicks)));
            b.append("(balls won/lost: confirmed owner changes in open play, TeamPhaseComponent.ownerTeam)\n");
            b.append(row("balls won (all thirds)", rows, q -> q.wonAll));
            b.append(row("  ... shot within 15 s", rows, q -> q.wonAllShot));
            b.append(row("balls lost (all thirds)", rows, q -> q.lostAll));
            b.append(row("  ... shot against within 15 s", rows, q -> q.lostAllShotAgainst));
            b.append(row("raw touch flips won in their third", rows, q -> q.rawWonAtt));
            b.append(row("balls won in their third", rows, q -> sum(q.wonAtt)));
            b.append(row("  ... shot within 15 s", rows, q -> sum(q.wonAttShot)));
            b.append(row("  ... goal within 15 s", rows, q -> sum(q.wonAttGoal)));
            b.append(row("ball theirs in press zone, seconds", rows, q -> sumL(q.pressTicks) / (double) q.hz));
            b.append(row("beaten-press windows", rows, q -> sum(q.windows)));
            b.append(row("  engine windows (press arm check)", rows, q -> q.engineWindows));
            b.append(row("  ... shot against within 15 s", rows, q -> sum(q.winShotA)));
            b.append(row("  ... shot against while open", rows, q -> q.winShotAOpen));
            b.append(row("  ... goal against within 15 s", rows, q -> sum(q.winGoalA)));
            b.append(row("  ... shot for within 15 s", rows, q -> sum(q.winShotF)));
            b.append(row("  ... goal for within 15 s", rows, q -> sum(q.winGoalF)));
            b.append(row("  ... ended: won back", rows, q -> q.winEnd[0]));
            b.append(row("  ... ended: ball dead", rows, q -> q.winEnd[1]));
            b.append(row("  ... ended: ran 15 s", rows, q -> q.winEnd[2]));
            b.append(row("  ... ended: new window", rows, q -> q.winEnd[3]));
            b.append(row("  ... mean open seconds", rows,
                    q -> sum(q.windows) == 0 ? 0 : q.winTicks / (double) q.hz / sum(q.windows)));
            b.append(row("shots for <=15 s after a win in their third", rows, q -> q.pressShotsF));
            b.append(row("goals for <=15 s after a win in their third", rows, q -> q.pressGoalsF));
            b.append(row("shots against <=15 s after a beaten press", rows, q -> q.windowShotsA));
            b.append(row("goals against <=15 s after a beaten press", rows, q -> q.windowGoalsA));
            b.append(row("other goals for", rows, q -> q.gf - q.pressGoalsF));
            b.append(row("other goals against", rows, q -> q.ga - q.windowGoalsA));
            for (int m = 0; m < MARKS.length; m++) {
                final int k = m;
                b.append(row("reserve home outfield at " + MARKS[m] + "'", rows, q -> q.reserve[0][k]));
                b.append(row("reserve away outfield at " + MARKS[m] + "'", rows, q -> q.reserve[1][k]));
                b.append(row("home outfield share >= " + GATE + " at " + MARKS[m] + "'", rows, q -> q.fitShare[k]));
            }
            b.append("\n== by period ==\n");
            for (int per = 0; per < P; per++) {
                final int k = per;
                b.append("-- ").append(PERIOD[per]).append(" --\n");
                b.append(row("GF", rows, q -> q.gfP[k]));
                b.append(row("GA", rows, q -> q.gaP[k]));
                b.append(row("shots for", rows, q -> q.shotsF[k]));
                b.append(row("shots against", rows, q -> q.shotsA[k]));
                b.append(row("ball theirs in press zone, s", rows, q -> q.pressTicks[k] / (double) q.hz));
                b.append(row("won in their third", rows, q -> q.wonAtt[k]));
                b.append(row("  ... shot within 15 s", rows, q -> q.wonAttShot[k]));
                b.append(row("  ... goal within 15 s", rows, q -> q.wonAttGoal[k]));
                b.append(row("beaten-press windows", rows, q -> q.windows[k]));
                b.append(row("  ... counter shot against within 15 s", rows, q -> q.winShotA[k]));
                b.append(row("  ... goal against within 15 s", rows, q -> q.winGoalA[k]));
            }
            Path out = Path.of("target/cal-press-a.txt");
            Files.createDirectories(out.getParent());
            DumpStamp.write(out, b);
            System.out.println(b);
        } finally {
            pool.shutdownNow();
        }
    }

    private static int sum(int[] v) {
        int s = 0;
        for (int x : v) {
            s += x;
        }
        return s;
    }

    private static long sumL(long[] v) {
        long s = 0;
        for (long x : v) {
            s += x;
        }
        return s;
    }
}
