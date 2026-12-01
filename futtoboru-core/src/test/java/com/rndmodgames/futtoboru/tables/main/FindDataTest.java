package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.main.FindData.Entry;
import com.rndmodgames.futtoboru.tables.main.FindData.Kind;
import com.rndmodgames.futtoboru.tables.main.FindData.Man;

/** QOL-11: the pure search of the Find box. */
class FindDataTest {

    private static List<Entry<String>> entries() {
        List<Man<String>> men = List.of(
                new Man<>("Jimmy Ross", "Preston North End", true, "", "ross"),
                new Man<>("Nick Ross", "Preston North End", true, "good header of a ball", "nick"),
                new Man<>("Pedro Cañizares", "Aston Villa", true, "", "pedro"),
                new Man<>("Stranger Rossi", "Stoke", false, "", "stranger"));
        List<Entry<String>> all = new ArrayList<>(FindData.men(men));
        all.add(new Entry<>(Kind.CLUB, "Burnley", "", "Burnley", "burnley"));
        all.add(new Entry<>(Kind.CLUB, "Brighton Ross", "", "Brighton Ross", "bross"));
        all.add(new Entry<>(Kind.LETTER, "A word from Mr Ross", "1 Oct", "A word from Mr Ross", "letter"));
        return all;
    }

    private static List<String> refs(List<Entry<String>> hits) {
        return hits.stream().map(Entry::ref).toList();
    }

    @Test
    void startAndMiddleOfAWord() {
        List<String> refs = refs(FindData.search(entries(), "ross"));
        // men, then clubs, then letters; "Rossi" is a man the club has not heard of
        assertEquals(List.of("ross", "nick", "bross", "letter"), refs);
        assertEquals(1, FindData.search(entries(), "urnle").size(), "the middle of a word is found");
        assertEquals("burnley", FindData.search(entries(), "urnle").get(0).ref());
    }

    @Test
    void accentsAreFolded() {
        assertEquals("pedro", FindData.search(entries(), "canizares").get(0).ref());
        assertEquals("pedro", FindData.search(entries(), "CAÑIZ").get(0).ref());
    }

    @Test
    void aManTheClubHasNotHeardOfIsNotFound() {
        assertTrue(refs(FindData.search(entries(), "stranger")).isEmpty());
    }

    @Test
    void aNotesWordsAreFound() {
        List<Entry<String>> hits = FindData.search(entries(), "header");
        assertEquals(1, hits.size());
        assertEquals(Kind.NOTE, hits.get(0).kind());
        assertEquals("nick", hits.get(0).ref());
    }

    @Test
    void everyTypedWordMustMatchAndEmptyFindsNothing() {
        assertEquals(List.of("nick"), refs(FindData.search(entries(), "nick ross")));
        assertTrue(FindData.search(entries(), "  ").isEmpty());
    }
}
