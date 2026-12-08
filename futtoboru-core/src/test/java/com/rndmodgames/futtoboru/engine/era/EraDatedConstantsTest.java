package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.grounds.GroundLeases;
import com.rndmodgames.futtoboru.engine.recruitment.OutlawLeagues;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;

/** DC-04b (D80): the era dates that were Java constants now come from the era baseline, same values. */
class EraDatedConstantsTest {

    @Test
    void valuesUnchangedFromTheOldConstants() {
        assertEquals(LocalDate.of(1948, 11, 1), OutlawLeagues.strikeFrom());
        assertEquals(LocalDate.of(1949, 6, 1), OutlawLeagues.strikeTo());
        assertEquals(LocalDate.of(1954, 10, 15), OutlawLeagues.amnesty());
        assertEquals(LocalDate.of(1965, 7, 1), Position.modernWordsFrom());
        assertEquals(1958, TacticWords.modernFrom());
        assertEquals(1895, TrainingMethods.ballFrom());
        assertEquals(1891, GroundLeases.disputeYear());
        assertEquals(LocalDate.of(1946, 7, 1),
                EraRules.dateParam(LocalDate.of(1950, 1, 1), "england", "league.postwarFrom"));
    }
}
