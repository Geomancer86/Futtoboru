package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * CAL-00 reusable calibration harness (test code only, D17): plays the 1888-89 League pairings (real clubs, generated
 * squads and best sheets, seeded weather, G-02 injuries) through any {@link MatchEngine}, {@code repeats} times each on
 * distinct seeded streams, and reports goals per game, home / draw / away %, the goal distribution and the biggest
 * wins. The real scores are never fed in; the E-20 bands below are the reference.
 */
final class MatchEngineCalibration {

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

    /** The outcome of a run. */
    record Report(int matches, double goals, double homePct, double drawPct, double awayPct, double[] totalGoalsPct,
            int[] biggestWin, double strongerWinPct) {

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
                            + "biggest win %d-%d%ntotal goals 0..9,10+ %%:",
                    matches, goals, homePct, drawPct, awayPct, strongerWinPct, biggestWin[0], biggestWin[1]));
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
        List<EcsCalibrationHarness.Pairing> pairings = EcsCalibrationHarness.readPairings();
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(seed));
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
        Map<String, TeamSheet> sheets = new HashMap<>();
        for (Map.Entry<String, Club> e : clubs.entrySet()) {
            sheets.put(e.getKey(),
                    TeamSelector.bestSheet(e.getValue().getId(), TeamSheets.available(e.getValue()), null));
        }
        InjuryRules rules = InjuryRules.current();
        List<int[]> scores = new ArrayList<>();
        int strongerWins = 0;
        int decided = 0;
        for (int rep = 0; rep < repeats; rep++) {
            for (EcsCalibrationHarness.Pairing p : pairings) {
                Club home = clubs.get(p.home());
                Club away = clubs.get(p.away());
                String key = "cal:" + rep + ":" + p.date() + ":" + p.home() + "-" + p.away();
                MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
                RandomSource hurt = root.fork("injuries:" + key);
                MatchFixture f = new MatchFixture(key, home, away, p.date().atTime(15, 30), weather, false,
                        sheets.get(p.home()), sheets.get(p.away()),
                        MatchInjuries.roll(InstantMatchEngine.onField(sheets.get(p.home()), home), rules,
                                hurt.fork("home")),
                        MatchInjuries.roll(InstantMatchEngine.onField(sheets.get(p.away()), away), rules,
                                hurt.fork("away")),
                        rules);
                MatchOutcome o = engine.play(f, root.fork("match:" + key));
                scores.add(new int[] { o.homeGoals(), o.awayGoals() });
                double hs = strength(f.homeSheet(), home);
                double as = strength(f.awaySheet(), away);
                if (o.homeGoals() != o.awayGoals() && hs != as) {
                    decided++;
                    if ((hs > as) == (o.homeGoals() > o.awayGoals())) {
                        strongerWins++;
                    }
                }
            }
        }
        return summarise(scores, decided == 0 ? 0 : 100.0 * strongerWins / decided);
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
        for (int[] s : scores) {
            goals += s[0] + s[1];
            h += s[0] > s[1] ? 1 : 0;
            d += s[0] == s[1] ? 1 : 0;
            a += s[0] < s[1] ? 1 : 0;
            hist[Math.min(10, s[0] + s[1])] += 100 / n;
            if (Math.abs(s[0] - s[1]) > Math.abs(biggest[0] - biggest[1])) {
                biggest = s;
            }
        }
        return new Report(scores.size(), goals / n, 100 * h / n, 100 * d / n, 100 * a / n, hist, biggest,
                strongerWinPct);
    }
}
