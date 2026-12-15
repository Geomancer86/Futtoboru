package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/** REV-NAC67-IN: NAC67-28, the Nacional champion letter's places read "(champions) and ...", not "(champions)and" */
class FixNac67InTests {

    @Test
    void placesJoinWithSpacesAroundAnd() {
        assertEquals("A (champions) and B (runners-up)", SplitYear.joinWho(List.of("A (champions)", "B (runners-up)"), "and"));
        assertEquals("A (champions) and B (runners-up)", SplitYear.joinWho(List.of("A (champions)", "B (runners-up)"), " and"));
        assertEquals("A", SplitYear.joinWho(List.of("A"), " and"));
    }
}
