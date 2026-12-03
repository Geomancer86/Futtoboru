package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.morale.Spirits;

/** VH-3a: the hidden temperament: generation, offences other than drink, the size of spirits swings. */
class TemperamentTests extends BaseTest {

    private static Player man(long id, double t) {
        Player p = new Player();
        p.setId(id);
        p.setTemperament(t);
        p.setDrinkHabit(DrinkHabits.defaults().get("mean"));
        return p;
    }

    @Test
    void generationIsDeterministicAndSpreadAroundFifty() {
        int n = 20000;
        double sum = 0;
        int steady = 0;
        int hot = 0;
        for (long id = 1; id <= n; id++) {
            double t = Temperament.generate(id);
            assertEquals(t, Temperament.generate(id), 0);
            assertTrue(t >= 0 && t <= 100);
            sum += t;
            steady += Temperament.band(t) == 0 ? 1 : 0;
            hot += Temperament.band(t) == 4 ? 1 : 0;
        }
        assertEquals(50, sum / n, 1.0);
        assertTrue(steady > n * 0.03 && hot > n * 0.03, steady + " / " + hot);
        Player a = new Player();
        a.setId(5L);
        Player b = new Player();
        b.setId(5L);
        assertEquals(Temperament.of(a), Temperament.of(b), 0);
        assertTrue(Constitutionless(5L), "independent of the drink habit's draw");
    }

    private static boolean Constitutionless(long id) {
        return Temperament.generate(id) != DrinkHabits.generate(id)
                && Temperament.generate(id) != com.rndmodgames.futtoboru.engine.injuries.Constitution.generate(id);
    }

    @Test
    void aHotHeadIsLateAndInsolentMoreButTheMeanStaysWhereItWas() {
        Map<String, Double> rules = DisciplineCases.rules();
        Club club = new Club();
        double hotScale = DisciplineCases.habitScale(rules, club, man(1, 100));
        double steadyScale = DisciplineCases.habitScale(rules, club, man(2, 0));
        assertTrue(hotScale > steadyScale, hotScale + " vs " + steadyScale);
        int n = 20000;
        double with = 0;
        for (long id = 1; id <= n; id++) {
            Player p = new Player();
            p.setId(id);
            p.setDrinkHabit(DrinkHabits.defaults().get("mean")); // isolate the temper from the drink habit
            with += DisciplineCases.habitScale(rules, club, p);
        }
        assertEquals(1.0, with / n, 0.01, "club-wide offence rate near today's");
        assertEquals(1.6, Temperament.offenceFactor(man(3, 100)), 1e-9);
        assertEquals(0.4, Temperament.offenceFactor(man(3, 0)), 1e-9);
        assertTrue(DisciplineCases.hotKind(DisciplineCases.INSOLENCE) && DisciplineCases.hotKind(DisciplineCases.LATE_TRAIN));
        assertTrue(!DisciplineCases.hotKind(DisciplineCases.DRINK) && !DisciplineCases.hotKind(DisciplineCases.ABSENCE));
    }

    @Test
    void aFallOfSpiritsIsBiggerForAHotHeadAndARiseIsNot() {
        Player hot = man(1, 100);
        Player steady = man(2, 0);
        hot.setSpirits(50.0);
        steady.setSpirits(50.0);
        Spirits.fine(hot);
        Spirits.fine(steady);
        double fine = Spirits.defaults().get(Spirits.FINE);
        assertEquals(50 + fine * 1.5, hot.getSpirits(), 1e-9);
        assertEquals(50 + fine * 0.5, steady.getSpirits(), 1e-9);
        assertEquals(3.0, Temperament.swing(hot, 3.0), 0, "a rise is never scaled");
        assertEquals(-3.0, Temperament.swing(man(3, 50), -3.0), 1e-9, "the mean man is as before");
    }

    @Test
    void aStrictBookSoursAHotHeadHarder() {
        Club club = new Club();
        club.setPlayers(new java.util.ArrayList<>());
        Player hot = man(1, 100);
        Player steady = man(2, 0);
        hot.setSpirits(50.0);
        steady.setSpirits(50.0);
        club.getPlayers().add(hot);
        club.getPlayers().add(steady);
        com.rndmodgames.futtoboru.engine.discipline.RuleBook.weekly(club, java.time.LocalDateTime.of(1888, 10, 1, 9, 0));
        // an unset rule book is neutral: nothing moves
        assertEquals(50.0, hot.getSpirits(), 1e-9);
        double d = Temperament.swing(hot, -0.5);
        assertTrue(d < Temperament.swing(steady, -0.5));
        assertEquals("makeup_temper_4", Temperament.wordKey(hot));
        assertEquals("makeup_temper_0", Temperament.wordKey(steady));
    }
}
