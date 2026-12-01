package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Column;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Filter;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Item;
import java.util.List;
import org.junit.jupiter.api.Test;

class CandidateListDataTest {

    private static Item<String> man(String name, int age, Position pos, int level, double score, boolean fav) {
        return new Item<>(name, name, age, pos, level, score, 1, false, "Club", 0, fav);
    }

    private final List<Item<String>> men = List.of(
            man("Brown", 30, Position.HALF_BACK, 3, 2.0, false),
            man("Adams", 22, Position.CENTRE_FORWARD, 5, 9.0, true),
            man("Clark", 26, Position.FULL_BACK, 1, 4.0, false),
            man("Dunn", 19, Position.HALF_BACK, 4, 6.0, false),
            man("Eames", 24, null, 0, 0.0, false));

    private static List<String> names(List<Item<String>> l) {
        return l.stream().map(Item::ref).toList();
    }

    @Test
    void sortsByAnyColumnBothWays() {
        assertEquals(List.of("Adams", "Brown", "Clark", "Dunn", "Eames"),
                names(CandidateListData.apply(men, Column.NAME, false, null)));
        assertEquals(List.of("Dunn", "Adams", "Eames", "Clark", "Brown"),
                names(CandidateListData.apply(men, Column.AGE, false, null)));
        assertEquals(List.of("Brown", "Clark", "Eames", "Adams", "Dunn"),
                names(CandidateListData.apply(men, Column.AGE, true, null)));
        assertEquals(List.of("Adams", "Dunn", "Clark", "Brown", "Eames"),
                names(CandidateListData.apply(men, Column.PICK, true, null)));
        assertEquals(List.of("Adams", "Dunn", "Brown", "Clark", "Eames"),
                names(CandidateListData.apply(men, Column.TRAINER, true, null)));
    }

    @Test
    void positionSortKeepsUnknownLast() {
        List<String> asc = names(CandidateListData.apply(men, Column.POSITION, false, null));
        assertEquals("Eames", asc.get(asc.size() - 1));
        assertEquals("Clark", asc.get(0));
    }

    @Test
    void nullColumnKeepsListedOrder() {
        assertEquals(List.of("Brown", "Adams", "Clark", "Dunn", "Eames"),
                names(CandidateListData.apply(men, null, false, null)));
    }

    @Test
    void filtersByLine() {
        assertEquals(List.of("Brown", "Dunn"),
                names(CandidateListData.apply(men, null, false, new Filter(Position.Line.HALF, false))));
        assertEquals(List.of("Adams"),
                names(CandidateListData.apply(men, null, false, new Filter(Position.Line.FORWARD, false))));
        assertEquals(List.of(), CandidateListData.apply(men, null, false, new Filter(Position.Line.GOAL, false)));
    }

    @Test
    void filtersByCommitteeFavourAndCombines() {
        assertEquals(List.of("Adams"), names(CandidateListData.apply(men, null, false, new Filter(null, true))));
        assertEquals(List.of(),
                CandidateListData.apply(men, null, false, new Filter(Position.Line.HALF, true)));
    }
}
