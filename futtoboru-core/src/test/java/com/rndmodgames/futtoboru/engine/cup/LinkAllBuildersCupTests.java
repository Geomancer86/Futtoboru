package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LINK-ALL-03: letter builders that wrote plain names now mark them where they write them; the stored text is the
 * same words, and the spans resolve to the right club or man.
 */
class LinkAllBuildersCupTests extends BaseTest {

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        c.setClubBalance(new BigDecimal("100"));
        return c;
    }

    private static SaveGame game(Club... clubs) {
        SaveGame g = new SaveGame();
        g.setAllClubs(new ArrayList<>(List.of(clubs)));
        g.setAllPersons(new ArrayList<>());
        return g;
    }

    private static List<String> clubsLinked(SaveGame g, Message m) {
        List<String> out = new ArrayList<>();
        for (LetterTokens.Span s : LetterTokens.resolve(g, m)) {
            if (s.target().club() != null) {
                out.add(m.getPlainTextMessage().substring(s.start(), s.end()) + "=" + s.target().club().getId());
            }
        }
        return out;
    }

    @Test
    void aScratchedTieLetterLinksBothClubs() {
        Club home = club(1, "Anfield Rovers");
        Club away = club(2, "Kennington Wanderers");
        SaveGame g = game(home, away);
        Message m = CupScratch.letter(new com.rndmodgames.futtoboru.data.Match(), home, away);
        List<String> links = clubsLinked(g, m);
        assertTrue(links.contains("Anfield Rovers=1"), links.toString());
        assertTrue(links.contains("Kennington Wanderers=2"), links.toString());
        assertTrue(m.getPlainTextMessage().contains("Anfield Rovers"), m.getPlainTextMessage());
        assertTrue(!m.getPlainTextMessage().contains("\u0001"), "no marker reaches the stored text");
    }

    @Test
    void theFareWarningLinksTheHomeClub() {
        Club home = club(1, "Anfield Rovers");
        Club away = club(2, "Kennington Wanderers");
        SaveGame g = game(home, away);
        Message m = CupScratch.warning(new com.rndmodgames.futtoboru.data.Match(), home, away, new BigDecimal("5"));
        assertTrue(clubsLinked(g, m).contains("Anfield Rovers=1"), m.getPlainTextMessage());
    }

    @Test
    void aReserveDigestLineLinksTheOpponentAndKeepsPlainWords() {
        Club mine = club(1, "Anfield Rovers");
        Club other = club(2, "Kennington Wanderers");
        SaveGame g = game(mine, other);
        ReserveResult r = new ReserveResult(LocalDateTime.of(1893, 5, 2, 15, 0), 2L, true, 3, 1, List.of());
        String marked = InboxBudget.reserveLineMarked(g, r);
        assertEquals(InboxBudget.reserveLine(g, r), LetterTokens.strip(marked));
        Message m = new Message();
        LetterTokens.set(m, marked);
        assertEquals(List.of("Kennington Wanderers=2"), clubsLinked(g, m));
    }

    @Test
    void anApplicantLineLinksTheMan() {
        SaveGame g = game(club(1, "Anfield Rovers"));
        g.setGameDate(LocalDateTime.of(1893, 5, 1, 9, 0));
        Person man = new Person();
        man.setId(77L);
        man.setName("Tom");
        man.setLastname("Brindle");
        man.setBirthDate(LocalDateTime.of(1860, 1, 1, 0, 0));
        g.getAllPersons().add(man);
        String marked = TrainerHiring.describeMarked(g, man, 200);
        assertEquals(TrainerHiring.describe(g, man, 200), LetterTokens.strip(marked));
        Message m = new Message();
        LetterTokens.set(m, marked);
        List<LetterTokens.Span> spans = LetterTokens.resolve(g, m);
        assertEquals(1, spans.size());
        assertEquals("Tom Brindle", m.getPlainTextMessage().substring(spans.get(0).start(), spans.get(0).end()));
        assertEquals(77L, spans.get(0).target().person().getId());
    }
}
