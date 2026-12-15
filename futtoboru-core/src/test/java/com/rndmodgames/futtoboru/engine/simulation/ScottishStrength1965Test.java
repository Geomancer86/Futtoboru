package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * FIX-SCO65-A (SCO65-05): the 1965-66 Scottish Division One on the pack's squads, ten rounds of a seeded round robin on
 * the instant result, over a few seeds: the top four of 1964-65 (Kilmarnock, Hearts, Dunfermline, Hibernian; reference
 * in test code, D17) start among the stronger sides, their mean place in the top half (placeholder band, D30).
 */
@Tag("slow")
class ScottishStrength1965Test extends BaseTest {

    /** the 1965-66 Division One (the 1964-65 top four first) */
    static final List<String> CLUBS = List.of("kilmarnock", "heart-of-midlothian", "dunfermline-athletic", "hibernian",
            "rangers", "dundee", "clyde", "celtic", "dundee-united", "greenock-morton", "partick-thistle", "aberdeen",
            "st-johnstone", "motherwell", "st-mirren", "falkirk", "hamilton-academical", "stirling-albion-fc");
    static final int ROUNDS = 10;
    static final long[] SEEDS = { 1L, 2L, 3L, 4L, 5L };

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theTopFourOf1964To65StartInTheTopHalf() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1965L));
        RandomSource root = RandomSource.seeded(1965L);
        LocalDate day = LocalDate.of(1965, 8, 21);
        Map<String, Club> clubs = new HashMap<>();
        Map<String, TeamSheet> sheets = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        for (String id : CLUBS) {
            Club c = DatabaseLoader.getInstance().getClubByDataId(id);
            assertNotNull(c, id);
            for (Player p : c.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getAcceleration() == null) {
                    attributes.generatePlayerAttributes(p, p.getPerson(), day.atStartOfDay(),
                            root.fork("attributes:" + p.getPerson().getId()));
                }
            }
            clubs.put(id, c);
            sheets.put(id, TeamSelector.bestSheet(c.getId(), TeamSheets.available(c), null));
        }
        double[] placeSum = new double[CLUBS.size()];
        for (long seed : SEEDS) {
            int[] pts = new int[CLUBS.size()];
            int[] gd = new int[CLUBS.size()];
            RandomSource rng = RandomSource.seeded(seed);
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < CLUBS.size(); i++) {
                order.add(i);
            }
            for (int i = order.size() - 1; i > 0; i--) { // seeded fixture list
                int j = rng.nextInt(i + 1);
                Integer t = order.get(i);
                order.set(i, order.get(j));
                order.set(j, t);
            }
            int n = order.size();
            for (int round = 0; round < ROUNDS; round++) {
                for (int k = 0; k < n / 2; k++) {
                    int a = order.get(k);
                    int b = order.get(n - 1 - k);
                    int home = round % 2 == 0 ? a : b;
                    int away = home == a ? b : a;
                    int[] s = play(clubs, sheets, CLUBS.get(home), CLUBS.get(away), day.plusWeeks(round), rng,
                            seed + ":" + round + ":" + k);
                    gd[home] += s[0] - s[1];
                    gd[away] += s[1] - s[0];
                    pts[home] += s[0] > s[1] ? 2 : s[0] == s[1] ? 1 : 0;
                    pts[away] += s[1] > s[0] ? 2 : s[0] == s[1] ? 1 : 0;
                }
                order.add(1, order.remove(n - 1)); // circle method
            }
            List<Integer> table = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                table.add(i);
            }
            table.sort((x, y) -> pts[y] != pts[x] ? pts[y] - pts[x] : gd[y] - gd[x]);
            StringBuilder line = new StringBuilder("seed " + seed + ":");
            for (int place = 0; place < n; place++) {
                placeSum[table.get(place)] += place + 1;
                line.append(' ').append(place + 1).append('.').append(CLUBS.get(table.get(place))).append('(')
                        .append(pts[table.get(place)]).append(')');
            }
            System.out.println(line);
        }
        StringBuilder mean = new StringBuilder("mean place:");
        for (int i = 0; i < CLUBS.size(); i++) {
            mean.append(' ').append(CLUBS.get(i)).append('=').append(placeSum[i] / SEEDS.length);
        }
        System.out.println(mean);
        double topFour = (placeSum[0] + placeSum[1] + placeSum[2] + placeSum[3]) / (4.0 * SEEDS.length);
        System.out.println("top four of 1964-65, mean place " + topFour);
        // FILL-R: banded R is stored for fillers, so Celtic and Rangers (flat tier 4 before: places 10.8 and 9.8) sit above the middle
        double oldFirm = (placeSum[CLUBS.indexOf("celtic")] + placeSum[CLUBS.indexOf("rangers")]) / (2.0 * SEEDS.length);
        System.out.println("Celtic and Rangers, mean place " + oldFirm);
        assertTrue(oldFirm < (CLUBS.size() + 1) / 2.0 - 0.5, "Celtic and Rangers are above the flat middle, got " + oldFirm);
        assertTrue(topFour <= CLUBS.size() / 2.0, "the 1964-65 top four average a top-half place, got " + topFour);
    }

    private static int[] play(Map<String, Club> clubs, Map<String, TeamSheet> sheets, String h, String a, LocalDate date,
            RandomSource root, String tag) {
        Club home = clubs.get(h);
        Club away = clubs.get(a);
        String key = "sco65:" + tag + ":" + h + "-" + a;
        MatchFixture f = new MatchFixture(key, home, away, date.atTime(15, 0),
                MatchWeather.of(root, date, MatchWeather.groundOf(home)), false, sheets.get(h), sheets.get(a),
                List.of(), List.of(), InjuryRules.current(), null, "scottish-league");
        MatchOutcome o = new InstantMatchEngine().play(f, root.fork("match:" + key));
        return new int[] { o.homeGoals(), o.awayGoals() };
    }
}
