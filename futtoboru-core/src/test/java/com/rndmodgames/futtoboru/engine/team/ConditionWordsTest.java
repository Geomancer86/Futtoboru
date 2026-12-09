package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.team.ConditionWords.Word;

/** PT-C02c: a man's condition in one word, and the figure shown beside it when "Show figures" is on. */
class ConditionWordsTest {

    @Test
    void bandsGiveTheFourWords() {
        assertEquals(Word.FRESH, ConditionWords.of(100));
        assertEquals(Word.FRESH, ConditionWords.of(ConditionWords.FRESH_FROM));
        assertEquals(Word.FIT, ConditionWords.of(84.9));
        assertEquals(Word.FIT, ConditionWords.of(ConditionWords.FIT_FROM));
        assertEquals(Word.TIRED, ConditionWords.of(69.99));
        assertEquals(Word.TIRED, ConditionWords.of(ConditionWords.TIRED_FROM));
        assertEquals(Word.JADED, ConditionWords.of(54));
        assertEquals(Word.JADED, ConditionWords.of(0));
    }

    @Test
    void aManNotYetCountedHasTheStartValuesWord() {
        Player p = new Player();
        assertEquals(ConditionWords.of(80), ConditionWords.of(p));
        p.setCondition(50.0);
        assertEquals(Word.JADED, ConditionWords.of(p));
    }

    @Test
    void figureIsRoundedAndClamped() {
        assertEquals(73, ConditionWords.figure(72.6));
        assertEquals(100, ConditionWords.figure(104));
        assertEquals(0, ConditionWords.figure(-3));
    }

    @Test
    void everyWordHasItsKey() {
        assertEquals("condition_fresh", Word.FRESH.key());
        assertEquals("condition_jaded", Word.JADED.key());
    }
}
