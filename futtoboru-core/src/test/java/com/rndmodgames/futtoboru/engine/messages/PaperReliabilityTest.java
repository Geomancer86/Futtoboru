package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * PRESS-FIN (D46): a paper's reliability is a pure function of its papers.json fields (tone, rumour appetite, the
 * clubs it takes sides with), in a word and stars with a why; the reader's judgement narrows with the numbers kept.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PaperReliabilityTest {

    private static Press.Paper paper(String tone, int appetite, List<String> favours, List<String> needles) {
        return new Press.Paper("p-" + tone + appetite, "The Paper", "", List.of(), tone, "newsprint", "heavy",
                "heading", "center", 1, "plain", favours, needles, appetite, List.of(), List.of(), List.of(),
                List.of(), List.of());
    }

    @Test
    void theToneTheGossipAndTheSidesSetTheWord() {
        PaperReliability.Reading sober = PaperReliability.of(paper("sober", 0, List.of(), List.of()));
        assertEquals(5, sober.band());
        assertEquals("paper_reliability_5", sober.wordKey());
        assertEquals(List.of("paper_reliability_why_sober"), sober.whyKeys());

        PaperReliability.Reading partisan = PaperReliability.of(paper("partisan", 1, List.of("a", "b", "c"),
                List.of("d", "e")));
        assertEquals(3, partisan.band(), "3.5 - 0.5 gossip - 0.5 sides (capped)");
        assertEquals(List.of("paper_reliability_why_partisan", "paper_reliability_why_gossip",
                "paper_reliability_why_sides"), partisan.whyKeys());

        PaperReliability.Reading loud = PaperReliability.of(paper("sensational", 2, List.of("a"), List.of()));
        assertEquals(1, loud.band());
        assertEquals(1.0, loud.score(), 1e-9, "never below one");
        assertTrue(loud.whyKeys().contains("paper_reliability_why_gossip_much"));

        // more gossip is never more trustworthy
        assertTrue(PaperReliability.of(paper("sober", 2, List.of(), List.of())).score() < sober.score());
    }

    @Test
    void theShippedPapersSpreadAcrossTheWords() {
        Press press = Press.from(com.rndmodgames.futtoboru.system.data.GameData.loadDefault());
        assertEquals(5, PaperReliability.of(press.byId("northern-football-gazette")).band());
        assertEquals(3, PaperReliability.of(press.byId("mill-towns-pioneer")).band());
        assertEquals(1, PaperReliability.of(press.byId("mersey-sporting-herald")).band());
        assertEquals(4, PaperReliability.of(press.byId("metropolitan-football-review")).band());
    }

    @Test
    void theTrueStarsAgreeWithTheWord() {
        for (int appetite = 0; appetite <= 2; appetite++) {
            for (String tone : List.of("sober", "partisan", "sensational")) {
                Press.Paper p = paper(tone, appetite, List.of(), List.of());
                PerceptionStars.Rating stars = PaperReliability.stars(p);
                assertTrue(stars.exact());
                int band = PaperReliability.of(p).band();
                assertTrue(Math.abs(stars.lo() - band * 2) <= 1, tone + appetite + ": " + stars + " vs band " + band);
            }
        }
    }

    @Test
    void theReadersSpreadNarrowsWithEveryNumberUntilExact() {
        Press.Paper p = paper("partisan", 1, List.of("a"), List.of("b"));
        PerceptionStars.Rating fresh = PaperReliability.judged(p, 0);
        assertFalse(fresh.exact());
        int lastWidth = fresh.hi() - fresh.lo();
        for (int n = 1; n <= 20; n++) {
            PerceptionStars.Rating r = PaperReliability.judged(p, n);
            assertTrue(r.hi() - r.lo() <= lastWidth, "never wider after another number: " + n);
            lastWidth = r.hi() - r.lo();
        }
        PerceptionStars.Rating known = PaperReliability.judged(p, 20);
        assertTrue(known.exact());
        assertEquals(PaperReliability.stars(p), known, "the reader's stars meet the true ones");
    }

    @Test
    void theNumbersReadAreTheNumbersKeptOfThatPaper() {
        SaveGame game = new SaveGame();
        game.setAllMessages(new ArrayList<>());
        Press press = Press.of(List.of(paper("sober", 0, List.of(), List.of())));
        for (int w = 0; w < 3; w++) {
            Message m = new Message();
            m.setMessageType(WeeklyPaper.MSG_TYPE);
            m.setActionData("p-sober0");
            m.setMessageTime(LocalDate.of(1888, 9, 3).plusWeeks(w).atStartOfDay());
            game.getAllMessages().add(m);
        }
        Message other = new Message();
        other.setMessageType("LETTER");
        game.getAllMessages().add(other);
        assertEquals(3, PaperReliability.numbersRead(game, press, "p-sober0"));
        assertEquals(0, PaperReliability.numbersRead(game, press, "another"));
        assertEquals(0, PaperReliability.numbersRead(null, press, "p-sober0"));
    }

    @Test
    void theWhyJoinsTheReasons() {
        PaperReliability.Reading r = PaperReliability.of(paper("partisan", 1, List.of("a"), List.of()));
        String why = PaperReliability.why(r, key -> "paper_reliability_why_join".equals(key) ? "{0}, {1}" : key);
        assertEquals("paper_reliability_why_partisan, paper_reliability_why_gossip, paper_reliability_why_sides", why);
    }
}
