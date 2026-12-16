package com.rndmodgames.futtoboru.engine.vices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.engine.discipline.DrinkRumours;
import com.rndmodgames.futtoboru.engine.discipline.Temperament;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.injuries.Influenza;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * VH-2a: {@code health/tuning.json}: loaded at start, equal to the old code defaults (so seeded tests do not move),
 * the code defaults as the fallback, and an era picked by the season's start year.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class VicesTuningTests extends BaseTest {

    @BeforeEach
    @AfterEach
    void clean() {
        VicesTuning.reset();
    }

    private static Map<String, Map<String, Double>> codeGroups() {
        Map<String, Map<String, Double>> m = new LinkedHashMap<>();
        m.put("drink-habits", DrinkHabits.codeDefaults());
        m.put("drink-rumours", DrinkRumours.codeDefaults());
        m.put("health-rumours", com.rndmodgames.futtoboru.engine.discipline.HealthRumours.codeDefaults());
        m.put("influenza", Influenza.codeDefaults());
        m.put("constitution", Constitution.codeDefaults());
        m.put("temperament", Temperament.codeDefaults());
        m.put("treatments", Treatments.codeDefaults());
        m.put("vices-form", com.rndmodgames.futtoboru.engine.vices.VicesForm.codeDefaults());
        return m;
    }

    @Test
    void theShippedFileHoldsExactlyTheOldCodeDefaults() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        List<VicesTuning.Entry> entries = VicesTuning.from(data);
        Set<String> seen = new HashSet<>();
        int expected = 0;
        for (Map.Entry<String, Map<String, Double>> group : codeGroups().entrySet()) {
            for (Map.Entry<String, Double> d : group.getValue().entrySet()) {
                expected++;
                List<VicesTuning.Entry> hits = entries.stream()
                        .filter(e -> e.group().equals(group.getKey()) && e.key().equals(d.getKey())).toList();
                assertEquals(1, hits.size(), group.getKey() + "/" + d.getKey() + " has one entry");
                VicesTuning.Entry e = hits.get(0);
                assertEquals(d.getValue(), e.value(), 0, group.getKey() + "/" + d.getKey());
                assertEquals(1888, e.from(), e.id());
                assertEquals(null, e.to(), e.id() + " is open-ended");
                assertEquals(group.getKey() + "-" + d.getKey() + "-1888", e.id());
                assertTrue(seen.add(e.id()));
            }
        }
        assertEquals(expected, entries.size(), "no entry without a code default");
    }

    @Test
    void theLoadedGameDataGivesTheSameDefaultsAsTheCode() {
        // the shipped entries installed: every group's numbers in force equal the code's, on any day
        VicesTuning.install(VicesTuning.from(GameData.loadDefault()));
        for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 1), LocalDate.of(1890, 2, 3),
                LocalDate.of(1891, 12, 1) }) {
            VicesTuning.setDay(day);
            assertEquals(DrinkHabits.codeDefaults(), DrinkHabits.defaults(), "drink habits " + day);
            assertEquals(DrinkRumours.codeDefaults(), DrinkRumours.defaults(), "rumours " + day);
        }
    }

    @Test
    void withNothingLoadedOrNoDayTheCodeDefaultsApply() {
        VicesTuning.install(List.of(new VicesTuning.Entry("x", "drink-habits", "mean", 99, 1888, null)));
        assertEquals(31.0, DrinkHabits.defaults().get("mean"), 0, "no day set: the code default");
        VicesTuning.setDay(LocalDate.of(1888, 9, 1));
        assertEquals(99.0, DrinkHabits.defaults().get("mean"), 0, "the entry applies once the day is known");
        VicesTuning.reset();
        VicesTuning.install(List.of());
        VicesTuning.setDay(LocalDate.of(1888, 9, 1));
        assertEquals(31.0, DrinkHabits.defaults().get("mean"), 0, "no entry: the code default");
        assertEquals(0.5, VicesTuning.num("nowhere", "nothing", 0.5), 0);
    }

    @Test
    void anEraIsPickedBySeasonStartYear() {
        VicesTuning.install(List.of(
                new VicesTuning.Entry("a", "drink-habits", "mean", 31, 1888, 1889),
                new VicesTuning.Entry("b", "drink-habits", "mean", 40, 1890, null)));
        // the season starts in July: Jan 1890 is still 1889-90
        assertEquals(1889, VicesTuning.seasonOf(LocalDate.of(1890, 1, 15)));
        assertEquals(1890, VicesTuning.seasonOf(LocalDate.of(1890, 9, 1)));
        assertEquals(31, VicesTuning.numAt(1888, "drink-habits", "mean", -1), 0);
        assertEquals(31, VicesTuning.numAt(1889, "drink-habits", "mean", -1), 0);
        assertEquals(40, VicesTuning.numAt(1890, "drink-habits", "mean", -1), 0);
        assertEquals(40, VicesTuning.numAt(1899, "drink-habits", "mean", -1), 0, "open-ended");
        assertEquals(-1, VicesTuning.numAt(1887, "drink-habits", "mean", -1), 0, "before the first era: the fallback");
        VicesTuning.setDay(LocalDate.of(1890, 1, 15));
        assertEquals(31, DrinkHabits.defaults().get("mean"), 0);
        VicesTuning.setDay(LocalDate.of(1890, 8, 1));
        assertEquals(40, DrinkHabits.defaults().get("mean"), 0);
    }

    @Test
    void theLaterStartingEntryWinsWhereErasOverlap() {
        VicesTuning.install(List.of(
                new VicesTuning.Entry("a", "constitution", "light-week", 0.1, 1888, null),
                new VicesTuning.Entry("b", "constitution", "light-week", 0.2, 1890, null)));
        assertEquals(0.1, VicesTuning.numAt(1889, "constitution", "light-week", 0), 0);
        assertEquals(0.2, VicesTuning.numAt(1890, "constitution", "light-week", 0), 0);
    }

    @Test
    void theSystemsReadTheirNumbersFromTheTuning() {
        Player man = new Player();
        man.setId(10L);
        man.setConstitution(0.0);
        man.setTemperament(0.0);
        LocalDate day = LocalDate.of(1889, 1, 7);
        // c = 0 and t = 0: the code spreads put the factors at 1 + spread
        assertEquals(1.6, Constitution.illnessFactor(man), 1e-12);
        assertEquals(1.1, Constitution.knockFactor(man), 1e-12);
        assertEquals(0.4, Temperament.offenceFactor(man), 1e-12);

        VicesTuning.install(List.of(
                new VicesTuning.Entry("s", "constitution", "illness-spread", 0.0, 1888, null),
                new VicesTuning.Entry("k", "constitution", "knock-spread", 0.5, 1888, 1889),
                new VicesTuning.Entry("t", "temperament", "offence-spread", 0.0, 1888, null)));
        VicesTuning.setDay(day);
        assertEquals(1.0, Constitution.illnessFactor(man), 1e-12, "no spread: every man alike");
        assertEquals(1.5, Constitution.knockFactor(man), 1e-12);
        assertEquals(1.0, Temperament.offenceFactor(man), 1e-12);
        VicesTuning.setDay(LocalDate.of(1890, 9, 1));
        assertEquals(1.1, Constitution.knockFactor(man), 1e-12, "the era ended: the code default again");
        assertNotNull(Influenza.codeDefaults().get("age-step"));
    }
}
