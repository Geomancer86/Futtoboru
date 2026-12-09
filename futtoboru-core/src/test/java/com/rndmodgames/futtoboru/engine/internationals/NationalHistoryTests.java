package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;

/** NAT-23: a side's page counts only its own matches, ranks caps and goals, and starts empty. */
class NationalHistoryTests {

    private static NationalRecord.Entry match(String id, String date, String home, String away, int hg, int ag) {
        return new NationalRecord.Entry(id, date, "", "", home, away, hg, ag, List.of(), List.of(), List.of(),
                List.of(), "instant");
    }

    private static Player man(long id, String last) {
        Player p = new Player();
        p.setId(id);
        Person person = new Person();
        person.setId(id);
        person.setName("A.");
        person.setLastname(last);
        p.setPerson(person);
        return p;
    }

    @Test
    void theSideHistoryTalliesRanksAndStartsEmpty() {
        List<NationalRecord.Entry> record = List.of(match("a", "1889-03-01", "scotland", "wales", 3, 1),
                match("b", "1889-03-15", "england", "scotland", 2, 2), match("c", "1889-03-20", "england", "wales", 1, 0));
        Player x = man(1, "Smith");
        Player y = man(2, "Jones");
        Caps.award(List.of(x, y), List.of(1L, 1L), "scotland", "wales", "1889-03-01");
        Caps.award(List.of(x), List.of(), "scotland", "england", "1889-03-15");

        NationalHistory.Page page = NationalHistory.of("scotland", record, List.of(x, y), List.of());
        assertEquals(2, page.played());
        assertEquals(1, page.won());
        assertEquals(1, page.drawn());
        assertEquals(5, page.goalsFor());
        assertEquals("b", page.results().get(0).fixtureId(), "newest first");
        assertEquals(2, page.capsLeaders().get(0).caps());
        assertEquals("A. Smith", page.capsLeaders().get(0).name());
        assertEquals(1, page.scorers().size());
        assertEquals(2, page.scorers().get(0).goals());
        assertTrue(page.formBand() >= 1 && page.formBand() <= 5);

        NationalHistory.Page none = NationalHistory.of("wales", List.of(), List.of(x), List.of());
        assertEquals(0, none.played());
        assertEquals(0, none.formBand());
        assertTrue(none.capsLeaders().isEmpty() && none.honours().isEmpty());
    }
}
