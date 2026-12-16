package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-DRINKDRIFT: the weekly drift is pulled back to each man's own base, so the league mean is stable over a decade. */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class DrinkDriftTests extends BaseTest {

    private static final int WEEKS = 520;

    private static double mean(List<Player> men) {
        double s = 0;
        for (Player p : men) {
            s += DrinkHabits.of(p);
        }
        return s / men.size();
    }

    private List<Player> allMen(SaveGame game) {
        List<Player> men = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getPlayers() != null) {
                men.addAll(c.getPlayers());
            }
        }
        return men;
    }

    @Test
    void leagueMeanStaysNearTheStartOverADecadeOfMixedConditions() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        List<Player> men = allMen(game);
        for (Player p : men) {
            p.setInjury(null);
        }
        double start = mean(men);
        LocalDateTime day = game.getGameStartDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        for (int w = 0; w < WEEKS; w++) {
            // a mix: one man in eight low in spirits at any time (rotating), drift up 0.04 a week on average, the rest content
            for (int i = 0; i < men.size(); i++) {
                men.get(i).setSpirits((i + w / 8) % 8 == 0 ? 20.0 : 60.0);
            }
            DrinkHabits.weekly(game, day, null, null);
            day = day.plusWeeks(1);
        }
        double end = mean(men);
        assertTrue(Math.abs(end - start) < 3.0, "mean drifted from " + start + " to " + end);
    }

    @Test
    void aManUnderHardConditionsStillRises() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Player p = game.getCurrentClub().getPlayers().get(3);
        double base = DrinkHabits.generate(p.getId());
        DrinkHabits.of(p);
        LocalDateTime day = game.getGameStartDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        for (int w = 0; w < 52; w++) {
            p.setSpirits(10.0);
            DrinkHabits.weekly(game, day, null, null);
            day = day.plusWeeks(1);
        }
        assertTrue(DrinkHabits.of(p) > base + 3, "a man in a bad spell should slide: " + base + " -> " + DrinkHabits.of(p));
        // and recovers once the spell ends
        double slid = DrinkHabits.of(p);
        for (int w = 0; w < 104; w++) {
            p.setSpirits(60.0);
            DrinkHabits.weekly(game, day, null, null);
            day = day.plusWeeks(1);
        }
        assertTrue(DrinkHabits.of(p) < slid - 2, "and recovers: " + slid + " -> " + DrinkHabits.of(p));
    }
}
