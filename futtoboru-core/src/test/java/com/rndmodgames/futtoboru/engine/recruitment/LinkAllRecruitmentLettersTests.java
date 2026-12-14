package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LINK-ALL-02: the recruitment letters that wrote plain names now mark them where the builder writes them: the
 * stored text is unchanged, the spans resolve to the right club and man, and the plain readers still get plain text.
 */
class LinkAllRecruitmentLettersTests extends BaseTest {

    /** the shown texts of every span that resolves, with the entity kind in front: "C:Club 1", "P:Juan M301" */
    private static List<String> shown(SaveGame g, Message m) {
        List<String> out = new ArrayList<>();
        for (LetterTokens.Span s : LetterTokens.resolve(g, m)) {
            String t = m.getPlainTextMessage().substring(s.start(), s.end());
            out.add((s.target().club() != null ? "C:" : s.target().player() != null ? "P:" : "?:") + t);
        }
        return out;
    }

    private static Message last(SaveGame g, String type) {
        Message found = null;
        for (Message m : g.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                found = m;
            }
        }
        assertNotNull(found, type);
        return found;
    }

    @Test
    void theAiBidLineIsMarkedForTheLetterAndStaysPlainWhereItIsStored() {
        Club mine = AmateurismoMarronTests.club(1, "england", 14, 10f);
        Club rival = AmateurismoMarronTests.club(2, "england", 14, 15f);
        SaveGame g = AmateurismoMarronTests.game(mine, rival);
        Player p = mine.getPlayers().get(3);
        LocalDate day = AmateurismoMarronTests.MAY_1893.toLocalDate();
        String marked = AiOffers.whyMarked(rival, mine, p, AiOffers.Need.GAP, Position.CENTRE_FORWARD, 100, day);
        String plain = AiOffers.why(rival, mine, p, AiOffers.Need.GAP, Position.CENTRE_FORWARD, 100, day);
        assertEquals(plain, LetterTokens.strip(marked));
        assertFalse(plain.contains("\u0001"), "the stored why carries no marker");
        Message m = new Message();
        LetterTokens.set(m, marked);
        assertEquals(plain, m.getPlainTextMessage());
        List<String> links = shown(g, m);
        assertTrue(links.contains("C:" + rival.getName()), links.toString());
        assertTrue(links.contains("P:" + CandidateSources.name(p.getPerson())), links.toString());
    }

    @Test
    void anOpenBidAnswerKeepsItsMarksForTheLetterAndGivesPlainWords() {
        Club c = AmateurismoMarronTests.club(1, "england", 14, 10f);
        OpenBid.Answer b = new OpenBid.Answer(OpenBid.Outcome.REFUSED, null, null, "From " + LetterTokens.club(c));
        assertEquals("From " + c.getName(), b.why());
        assertTrue(b.marked().contains("\u0001"));
        assertEquals("From Nowhere", new OpenBid.Answer(OpenBid.Outcome.GONE, null, null, "From Nowhere").why());
    }

    @Test
    void aRecruitmentLetterPostedFromTheCandidateSourcesLinksItsMan() {
        Club mine = AmateurismoMarronTests.club(1, "england", 14, 10f);
        SaveGame g = AmateurismoMarronTests.game(mine);
        Player p = mine.getPlayers().get(2);
        CandidateSources.post(g, mine, AmateurismoMarronTests.MAY_1893, CandidateSources.MSG_LETTER, "Title",
                "A man, " + LetterTokens.player(p, "Juan") + " of " + LetterTokens.club(mine), List.of());
        Message m = last(g, CandidateSources.MSG_LETTER);
        assertTrue(m.getPlainTextMessage().startsWith("A man, Juan of "), m.getPlainTextMessage());
        assertEquals(List.of("P:Juan", "C:" + mine.getName()), shown(g, m));
    }

    @Test
    void theMarronLettersLinkTheManAndHisClub() {
        Club lomas = AmateurismoMarronTests.club(1, "argentina", 14, 10f);
        Club flores = AmateurismoMarronTests.club(2, "argentina", 14, 15f);
        SaveGame g = AmateurismoMarronTests.game(lomas, flores);
        RandomSource root = RandomSource.seeded(3L);
        Player p = flores.getPlayers().get(3);
        AmateurismoMarron.lure(g, lomas, p, flores, UnderTheTable.MONEY, AmateurismoMarronTests.MAY_1893, root);
        UnderTheTable c = AmateurismoMarron.openLure(g, p);
        AmateurismoMarron.resolve(g, c.getDue(), root);
        List<String> links = shown(g, last(g, AmateurismoMarron.MSG_OUTCOME));
        assertTrue(links.contains("P:" + CandidateSources.name(p.getPerson())), links.toString());
        assertTrue(links.stream().anyMatch(s -> s.startsWith("C:")), links.toString());
    }

    @Test
    void theScotchLettersLinkTheManAndTheClubs() {
        Club eng = ScotchProfessorsTests.club(1, "england", 14, 10f);
        Club scot = ScotchProfessorsTests.club(2, "scotland", 14, 15f);
        SaveGame g = ScotchProfessorsTests.game(eng, scot);
        RandomSource root = RandomSource.seeded(5L);
        Player p = scot.getPlayers().get(3);
        ScotchProfessors.approach(g, eng, p, scot, ScotchProfessorsTests.JAN_1891, root);
        ScotchApproach a = ScotchProfessors.openFor(g, p);
        ScotchProfessors.resolve(g, a.getDue(), root);
        List<String> links = shown(g, last(g, ScotchProfessors.MSG_OUTCOME));
        assertTrue(links.contains("P:" + CandidateSources.name(p.getPerson())), links.toString());
        assertTrue(links.stream().anyMatch(s -> s.startsWith("C:")), links.toString());
    }

    @Test
    void theCouncilLetterLinksTheManAndBothClubs() {
        Club mine = AmateurismoMarronTests.club(1, "england", 14, 10f);
        Club from = AmateurismoMarronTests.club(2, "england", 14, 15f);
        SaveGame g = AmateurismoMarronTests.game(mine, from);
        Player p = from.getPlayers().get(1);
        Registrations.councilLetter(g, mine, from, p, null, AmateurismoMarronTests.MAY_1893);
        assertEquals(List.of("P:" + CandidateSources.name(p.getPerson()), "C:" + mine.getName(), "C:" + from.getName()),
                shown(g, last(g, Registrations.MSG_COUNCIL)));
    }

    @Test
    void aCountryWithoutADataIdStaysPlain() {
        Country none = new Country();
        assertEquals("Nowhere", LetterTokens.strip(LetterTokens.country(none, "Nowhere")));
        Message m = new Message();
        LetterTokens.set(m, "Based in " + LetterTokens.country(none, "Nowhere") + ".");
        assertNull(m.getTextLinks(), "a country without a data id is not a link");
        assertEquals("Based in Nowhere.", m.getPlainTextMessage());
    }

    @Test
    void theCupDrawLetterLinksTheCupAndBothClubs() {
        Club mine = AmateurismoMarronTests.club(1, "england", 14, 10f);
        Club other = AmateurismoMarronTests.club(2, "england", 14, 15f);
        SaveGame g = AmateurismoMarronTests.game(mine, other);
        com.rndmodgames.futtoboru.data.Competition cup = new com.rndmodgames.futtoboru.data.Competition();
        cup.setId(77L);
        cup.setName("The Cup");
        g.getAllCups().add(cup);
        Message m = new com.rndmodgames.futtoboru.engine.messages.MessageManager(null) {
        }.createCupDrawResultMessage(cup, mine, other, AmateurismoMarronTests.MAY_1893, "First round");
        assertTrue(m.getPlainTextMessage().contains("The Cup"), m.getPlainTextMessage());
        List<String> kinds = new ArrayList<>();
        for (LetterTokens.Span sp : LetterTokens.resolve(g, m)) {
            kinds.add(m.getPlainTextMessage().substring(sp.start(), sp.end()) + (sp.target().cup() != null ? "/cup" : "/club"));
        }
        assertTrue(kinds.contains("The Cup/cup"), kinds.toString());
        // FIX-CUP65-C (CUP65-08): the letter says "You are drawn at home to {1}": the cup and the opponent are linked, the own club is "You"
        assertTrue(kinds.contains(other.getName() + "/club"), kinds.toString());
    }
}
