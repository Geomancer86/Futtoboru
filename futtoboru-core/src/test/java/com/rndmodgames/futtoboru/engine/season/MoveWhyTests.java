package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

/** FIX-SQUADTARGET: the move letter's why line names the rule and the table place in period words (D46). */
class MoveWhyTests extends BaseTest {

    @Test
    void numbersAreWords() {
        assertEquals("twenty-first", MoveWhy.ordinal(21));
        assertEquals("twenty-second", MoveWhy.ordinal(22));
        assertEquals("twentieth", MoveWhy.ordinal(20));
        assertEquals("thirteenth", MoveWhy.ordinal(13));
        assertEquals("twenty-two", MoveWhy.cardinal(22));
        assertEquals("forty", MoveWhy.cardinal(40));
        assertEquals("100", MoveWhy.cardinal(100), "beyond ninety-nine the digits stand");
    }

    @Test
    void theLineIsTheRuleAndThePlace() {
        assertEquals("The League's rules send the bottom two down; you finished twenty-first of twenty-two.",
                MoveWhy.line("move_why_down", 2, 21, 22));
        assertEquals("The League's rules send the last club down; you finished sixteenth of sixteen.",
                MoveWhy.line("move_why_down_one", 0, 16, 16));
        assertEquals("The rules of the Primera Division take the top two of the Primera B up; you finished second of "
                + "twenty-two.", MoveWhy.line("move_why_pyr_up", 2, 2, 22, "Primera Division", "Primera B"));
    }
}
