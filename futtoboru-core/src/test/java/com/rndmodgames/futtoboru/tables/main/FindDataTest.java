package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.main.FindData.Entry;
import com.rndmodgames.futtoboru.tables.main.FindData.Figure;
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
        List<Figure<String>> people = List.of(
                new Figure<>("Walter Secretary", "Preston North End", true, "secretary"),
                new Figure<>("Harry Trainer", "Preston North End", true, "trainer"),
                new Figure<>("Unknown Rival Staff", "Stoke", false, "rivalstaff"));
        List<Entry<String>> all = new ArrayList<>(FindData.men(men));
        all.addAll(FindData.persons(people));
        all.add(new Entry<>(Kind.CLUB, "Burnley", "", "Burnley", "burnley"));
        all.add(new Entry<>(Kind.CLUB, "Brighton Ross", "", "Brighton Ross", "bross"));
        all.add(new Entry<>(Kind.COMPETITION, "Football League", "", "Football League", "league"));
        all.add(new Entry<>(Kind.COMPETITION, "FA Cup", "", "FA Cup", "cup"));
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
    void aKnownPersonIsFound() {
        // LINK-05: a staff person the club knows of (the secretary) is findable, listed as a PERSON
        List<Entry<String>> hits = FindData.search(entries(), "walter");
        assertEquals(1, hits.size());
        assertEquals(Kind.PERSON, hits.get(0).kind());
        assertEquals("secretary", hits.get(0).ref());
    }

    @Test
    void anUnknownPersonIsNotFound() {
        // LINK-05: Find must never surface a person the player has not come across
        assertTrue(refs(FindData.search(entries(), "rival")).isEmpty());
        assertTrue(FindData.persons(List.of(
                new Figure<>("Unknown Rival Staff", "Stoke", false, "rivalstaff"))).isEmpty());
    }

    @Test
    void aCompetitionIsFound() {
        // LINK-05: leagues and cups are findable
        assertEquals("league", FindData.search(entries(), "football").get(0).ref());
        List<Entry<String>> cup = FindData.search(entries(), "fa cup");
        assertEquals(1, cup.size());
        assertEquals(Kind.COMPETITION, cup.get(0).kind());
        assertEquals("cup", cup.get(0).ref());
    }

    @Test
    void everyTypedWordMustMatchAndEmptyFindsNothing() {
        assertEquals(List.of("nick"), refs(FindData.search(entries(), "nick ross")));
        assertTrue(FindData.search(entries(), "  ").isEmpty());
    }
}
