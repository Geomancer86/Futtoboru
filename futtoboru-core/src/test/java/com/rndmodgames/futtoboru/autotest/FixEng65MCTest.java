package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;

/**
 * FIX-ENG65MC-01: a man of unchanged standing at a club within its means asks near his own going wage, not a third
 * less (the best-paid man of Celtic or Liverpool asked 0.65 of his wage after the pay-scale shrink).
 */
@Tag("slow")
class FixEng65MCTest {

    private static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965-66", "england", "lincoln-city", List.of("england", "scotland"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static Club club(String dataId) {
        return run.game.getAllClubs().stream().filter(c -> dataId.equals(c.getDataId())).findFirst().orElseThrow();
    }

    @Test
    void bestPaidMenAskNearTheirWageAndTheMedianStaysNearOne() {
        LocalDate day = run.today();
        int season = ContractCalendar.seasonOf(day);
        for (String id : List.of("celtic", "liverpool", "lincoln-city")) {
            Club c = club(id);
            ContractBand mb = StartingTerms.meansBand(run.game, c, ContractManager.bandOf(run.game, c, season + 1), season + 1, day);
            List<double[]> men = new ArrayList<>();
            for (Player p : c.getPlayers()) {
                PlayerContract k = c.getContractForPlayer(p.getId());
                if (k != null && !k.isAmateur() && k.getWeeklyWage() != null && k.getWeeklyWage().signum() > 0) {
                    BigDecimal ask = StartingTerms.askNear(c, p, mb, day);
                    men.add(new double[] { k.getWeeklyWage().doubleValue(), ask.doubleValue() / k.getWeeklyWage().doubleValue() });
                }
            }
            men.sort((a, b) -> Double.compare(b[0], a[0]));
            StringBuilder o = new StringBuilder();
            List<Double> all = new ArrayList<>();
            for (double[] m : men) {
                all.add(m[1]);
            }
            for (int i = 0; i < Math.min(3, men.size()); i++) {
                o.append(String.format(" top%d %.2f", i + 1, men.get(i)[1]));
                assertTrue(men.get(i)[1] >= 0.85 && men.get(i)[1] <= 1.3, id + " " + o);
            }
            all.sort(null);
            double median = all.get(all.size() / 2);
            System.out.println("ENG65MC " + id + o + " median " + median);
            assertTrue(median >= 0.8 && median <= 1.3, id + " median " + median);
        }
    }
}
