package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/**
 * AI-TAC66-ID (FUT-07 card 31, D86): do the AI clubs with a sourced 1965+ identity play it? For every club with an
 * identity in force (tactics/modern_identities.json, the sourced famous sides, and the dated 1965 rows of
 * identities.json) the dump records the book the AI picked (shape, steps) against the identity row, the shape held at
 * minute 60 against the starting shape, and the in-play orders (shape, step, plan) the captain gave. Asserts: the club
 * plays its identity's shape and steps, and holds its shape at 60 unless the captain reshaped it for a logged reason
 * (behind: chasing; a man sent off). Slice size: -Daitac.matches=N (default 300; TOSHIBA runs the full one).
 * Dumps to target/ai-tac66-identity.txt.
 */
@ReviewDump
class AiIdentityReviewDumpTest extends BaseTest {

    private static final int MATCHES = Integer.getInteger("aitac.matches", Integer.getInteger("aitac66.matches", 300));

    /** side-matches a club needs before its shape pick is asserted (a small slice only reports it) */
    private static final int MIN_SAMPLE = 5;

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** One side's match: what the identity says, what was picked, what was held at 60, what the captain ordered. */
    private record Row(String club, String sourceKind, String idShape, Map<String, String> idSteps, String pickedShape,
            Map<String, String> pickedSteps, String startShape, String shape60, String reshapeReason,
            List<String> orders, List<String> missing, String gate) {
        boolean playsShape() {
            return idShape == null || idShape.equals(pickedShape);
        }

        boolean holds() {
            return startShape.equals(shape60) || reshapeReason != null && !reshapeReason.startsWith("unexplained");
        }
    }

    private static Club club(Map<String, Club> clubs, Cal65AdvisoryTest.Pairing p, boolean homeSide) {
        return clubs.get(homeSide ? p.home() : p.away());
    }

    /** The era plays the shape (a 1958-70 shape the gates allow, or the W-M holdover), as AiTactics reads it. */
    private static boolean playedIn(com.rndmodgames.futtoboru.data.TeamShape shape, int season, String country) {
        return (shape.modern() || shape == com.rndmodgames.futtoboru.data.TeamShape.W_M)
                && com.rndmodgames.futtoboru.engine.tactics.TacticEra.shapePlayed(shape, season, country, false) == shape;
    }

    private static Row playSide(EcsMatchEngineAdapter ecs, RandomSource root, Map<String, Club> clubs,
            Cal65AdvisoryTest.Pairing p, int idx, boolean homeSide) {
        Club home = clubs.get(p.home());
        Club away = clubs.get(p.away());
        String key = "aitacid:" + idx + ":" + p.date() + ":" + p.home() + "-" + p.away();
        Club me = homeSide ? home : away;
        LocalDateTime ko = p.date().atTime(15, 0);
        AiLeanings.Identity modern = AiLeanings.loadDefault().identity(me.getDataId(), p.date());
        ClubIdentities.Identity sourced = ClubIdentities.loadDefault().of(me.getDataId(), ko);
        // the dated 1965+ rows of identities.json (the undated 1888 ones are the old era's)
        boolean dated = sourced != null && sourced.sourced() && sourced.from() != null;
        if (modern == null && !dated) {
            return null;
        }
        int season = p.date().getMonthValue() >= 7 ? p.date().getYear() : p.date().getYear() - 1;
        String country = club(clubs, p, homeSide).getCountry() != null
                ? club(clubs, p, homeSide).getCountry().getDataId() : null;
        MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
        InjuryRules rules = InjuryRules.current();
        RandomSource hurt = root.fork("injuries:" + key);
        TeamSheet hs = AiShapeReviewDumpTest.aiSheet(home, away, true, ko, p.competition(), root.fork("ai:h:" + key));
        TeamSheet as = AiShapeReviewDumpTest.aiSheet(away, home, false, ko, p.competition(), root.fork("ai:a:" + key));
        TeamSheet mine = homeSide ? hs : as;
        MatchFixture f = new MatchFixture(key, home, away, ko, weather, false, hs, as,
                MatchInjuries.roll(InstantMatchEngine.onField(hs, home), rules, hurt.fork("home")),
                MatchInjuries.roll(InstantMatchEngine.onField(as, away), rules, hurt.fork("away")), rules, null,
                p.competition());
        WatchedMatch w = ecs.watch(f, root.fork("match:" + key));
        var live = w.live();
        var engine = live.world().engine();
        Team side = homeSide ? Team.HOME : Team.AWAY;
        TeamTacticsComponent tc = null;
        for (var e : engine.getEntitiesFor(com.rndmodgames.futtoboru.match.ecs.Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent t = e.getComponent(TeamTacticsComponent.class);
            if (t.team == side) {
                tc = t;
            }
        }
        int hz = (int) Math.round(1.0 / live.world().tickSeconds());
        Shape start = tc.shape;
        Shape at60 = start;
        boolean got60 = false;
        while (!live.finished()) {
            live.tick();
            if (!got60 && live.ticksDone() >= 60L * 60 * hz) {
                at60 = tc.shape;
                got60 = true;
            }
        }
        MatchOutcome o = w.outcome();
        MatchEventLog log = MatchEventLog.decode(o.eventLog());
        List<String> orders = new ArrayList<>();
        String reason = null;
        for (MatchCommand c : live.commands()) {
            if (c.side() != side) {
                continue;
            }
            int minute = (int) (c.tick() / hz / 60);
            switch (c.kind()) {
                case SHAPE -> {
                    String why = reasonAt(log, side, minute);
                    orders.add(minute + "' SHAPE " + Shape.values()[c.arg()] + " (" + why + ")");
                    if (minute <= 60 && reason == null) {
                        reason = why;
                    }
                }
                case STEP -> orders.add(minute + "' STEP#" + c.arg());
                case TACTIC -> orders.add(minute + "' PLAN" + c.arg());
                case INSTRUCTION -> orders.add(minute + "' ORDER" + c.arg());
                default -> {
                }
            }
        }
        // identity says: the dated modern row's shape if the era plays it, else the 1965 identity's (as AiTactics reads them)
        String idShape = null;
        String gate = null;
        if (modern != null && modern.shape() != null) {
            if (playedIn(modern.shape(), season, country)) {
                idShape = modern.shape().name();
            } else {
                gate = modern.shape().name() + " not open yet";
            }
        }
        if (idShape == null && dated && playedIn(sourced.shape(), season, country)) {
            idShape = sourced.shape().name();
        }
        Map<String, String> idSteps = new TreeMap<>();
        if (dated) {
            idSteps.putAll(sourced.settings());
        }
        if (modern != null) {
            idSteps.putAll(modern.settings());
        }
        TacticCatalogue cat = TacticCatalogue.loadDefault();
        Tactic played = mine.getTactic();
        Map<String, String> picked = new TreeMap<>(played.getSettings());
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> s : idSteps.entrySet()) {
            TacticCatalogue.Setting setting = cat.setting(s.getKey());
            TacticCatalogue.Step step = setting != null ? setting.step(s.getValue()) : null;
            if (step == null || !step.allowedIn(season, country)) {
                continue; // the era has not opened it
            }
            String have = played.getStep(s.getKey());
            if (!(s.getValue().equals(have) || have == null && setting.defaultId().equals(s.getValue()))) {
                missing.add(s.getKey() + "=" + s.getValue() + " (picked " + (have == null ? "default" : have) + ")");
            }
        }
        return new Row(me.getDataId(), modern != null ? "modern" : "identities", idShape, idSteps,
                String.valueOf(mine.getShape()), picked, String.valueOf(start), String.valueOf(at60), reason, orders,
                missing, gate);
    }

    /** Why a side's captain may reshape at {@code minute}: behind (chasing), a man sent off, or nothing the log shows. */
    private static String reasonAt(MatchEventLog log, Team side, int minute) {
        int gf = 0, ga = 0;
        boolean red = false;
        for (MatchEvent e : log == null ? List.<MatchEvent>of() : log.events()) {
            if (e.minute() > minute || e.side() == null) {
                continue;
            }
            if (e.type() == MatchEventType.GOAL) {
                if (e.side() == side) {
                    gf++;
                } else {
                    ga++;
                }
            } else if (e.type() == MatchEventType.SENDING_OFF && e.side() == side) {
                red = true;
            }
        }
        if (red) {
            return "man down";
        }
        if (gf < ga) {
            return "chasing, " + gf + "-" + ga;
        }
        return "unexplained: " + (gf > ga ? "ahead " : "level ") + gf + "-" + ga;
    }

    @Test
    void identityClubsPlayTheirBook() throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1965L));
        RandomSource root = RandomSource.seeded(1965L);
        List<Cal65AdvisoryTest.Pairing> pairs = Cal65AdvisoryTest.read("results_1965-66_first.csv", "football-league");
        Map<String, Club> clubs = AiShapeReviewDumpTest.prepareClubs(pairs, root);
        List<Cal65AdvisoryTest.Pairing> sample = AiShapeReviewDumpTest.slice(pairs, MATCHES);
        EcsMatchEngineAdapter ecs = new EcsMatchEngineAdapter();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        Map<String, List<Row>> byClub = new TreeMap<>();
        try {
            List<Future<Row>> fs = new ArrayList<>();
            for (int i = 0; i < sample.size(); i++) {
                final int idx = i;
                for (boolean h : new boolean[] { true, false }) {
                    fs.add(pool.submit((Callable<Row>) () -> playSide(ecs, root, clubs, sample.get(idx), idx, h)));
                }
            }
            for (Future<Row> f : fs) {
                Row r = f.get();
                if (r != null) {
                    byClub.computeIfAbsent(r.club(), k -> new ArrayList<>()).add(r);
                }
            }
        } finally {
            pool.shutdown();
        }
        StringBuilder b = new StringBuilder();
        b.append("AI-TAC66-ID: identity clubs, 1965-66 First Division, ECS, ").append(sample.size())
                .append(" matches, identity-club side-matches: ")
                .append(byClub.values().stream().mapToInt(List::size).sum()).append("\n\n");
        b.append(String.format("%-22s %-5s %-30s %-24s %-18s %-14s%n", "club", "n", "identity says", "picked (shape)",
                "held at 60", "steps missing"));
        List<String> failures = new ArrayList<>();
        List<String> detail = new ArrayList<>();
        for (Map.Entry<String, List<Row>> e : byClub.entrySet()) {
            List<Row> rows = e.getValue();
            Row first = rows.get(0);
            Map<String, Integer> picks = new TreeMap<>();
            int held = 0, plays = 0, missingN = 0, steps = 0;
            Map<String, Integer> whyNot = new LinkedHashMap<>();
            for (Row r : rows) {
                picks.merge(r.pickedShape(), 1, Integer::sum);
                plays += r.playsShape() ? 1 : 0;
                missingN += r.missing().isEmpty() ? 0 : 1;
                steps += r.orders().stream().anyMatch(s -> s.contains("STEP#")) ? 1 : 0;
                if (r.startShape().equals(r.shape60())) {
                    held++;
                } else {
                    whyNot.merge(String.valueOf(r.reshapeReason()), 1, Integer::sum);
                }
                if (!r.missing().isEmpty()) {
                    failures.add(r.club() + ": steps not played " + r.missing());
                }
                if (!r.holds()) {
                    failures.add(r.club() + ": shape " + r.startShape() + " -> " + r.shape60() + " at 60 ("
                            + r.reshapeReason() + ")");
                }
            }
            // a club with a fair sample plays its book's shape in at least 40% of its matches (the rest: AiTactics' reshape
            // for the day's opponent, venue and form, TAC66AI-02, and the 6% strength margin of RESHAPE_MARGIN)
            if (first.idShape() != null && rows.size() >= MIN_SAMPLE && plays * 5 < rows.size() * 2) {
                failures.add(e.getKey() + ": identity " + first.idShape() + " but picked " + picks + " (" + plays + "/"
                        + rows.size() + ")");
            }
            b.append(String.format(Locale.ROOT, "%-22s %-5d %-30s %-24s %-18s %-14s%n", e.getKey(), rows.size(),
                    (first.idShape() != null ? first.idShape() : first.gate()) + " " + first.idSteps(), picks, "yes " + held + "/" + rows.size(),
                    missingN == 0 ? "none" : missingN + " matches"));
            detail.add(String.format(Locale.ROOT, "%-22s book(%s): picked shape %d/%d, held at 60 %d/%d, not held: %s, matches with in-play step orders %d/%d",
                    e.getKey(), first.sourceKind(), plays, rows.size(), held, rows.size(), whyNot.isEmpty() ? "-" : whyNot,
                    steps, rows.size()));
            rows.stream().filter(r -> !r.orders().isEmpty()).limit(3)
                    .forEach(r -> detail.add("      e.g. picked " + r.pickedShape() + " " + r.pickedSteps() + " orders " + r.orders()));
        }
        b.append("\n== per club ==\n");
        detail.forEach(d -> b.append(d).append('\n'));
        b.append("\nfailures: ").append(failures.isEmpty() ? "none" : "").append('\n');
        new TreeSet<>(failures).forEach(x -> b.append("  ").append(x).append('\n'));
        Path out = Path.of("target/ai-tac66-identity.txt");
        Files.createDirectories(out.getParent());
        DumpStamp.write(out, b);
        System.out.println(b);
        assertTrue(!byClub.isEmpty(), "no identity club in the slice");
        assertTrue(failures.isEmpty(), "identity clubs that do not play their book (D31):\n" + String.join("\n", new TreeSet<>(failures)));
    }
}
