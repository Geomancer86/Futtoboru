package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.BundleFragments;

/**
 * RG-9 (D75, REGENS.md section 5): the words of hype. Each event of a public claim (raised, grew loud, faded, settled
 * as lived up to it or bust) gives its own period line with the voice named and the man's club; the lines that judge
 * carry a word and stars (a loose voice's stars are a range), never a number; the wording is the same on every run;
 * the paper prints only what everyone can hear, at most two a number; a raised public claim is one paper line; the
 * club's own staff speak in a letter.
 */
class HypeLinesTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1889, 9, 2);
    private static final LocalDate FROM = MONDAY.minusDays(7);

    private static final Properties BUNDLE = BundleFragments.builtIn("en_uk");
    static final Function<String, String> TEXT = k -> BUNDLE.getProperty(k, "?" + k + "?");
    private static final Function<HypeClaim, String> PAPER = c -> "The Athletic News";

    private static Player man(long id, String last) {
        Person person = new Person();
        person.setId(id);
        person.setName("Young");
        person.setLastname(last);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    private static SaveGame world() {
        SaveGame g = new SaveGame();
        Club bolton = new Club();
        bolton.setId(1L);
        bolton.setName("Bolton");
        bolton.setPlayers(new ArrayList<>(List.of(man(11L, "Smith"), man(12L, "Jones"), man(13L, "Brown"),
                man(14L, "Green"))));
        Club derby = new Club();
        derby.setId(2L);
        derby.setName("Derby");
        derby.setPlayers(new ArrayList<>(List.of(man(21L, "Hall"))));
        g.setAllClubs(new ArrayList<>(List.of(bolton, derby)));
        Person owner = new Person();
        owner.setId(9L);
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        return g;
    }

    private static HypeClaim claim(SaveGame g, long man, String kind, double lo, double size, double hi) {
        HypeClaim c = new HypeClaim();
        c.setSubject(man);
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo("A:goodall");
        c.setComparedLabel("Goodall");
        c.setByKind(kind);
        c.setBy(HypeClaim.BY_PRESS.equals(kind) ? "paper:england" : HypeClaim.BY_TALK.equals(kind) ? "talk:1" : "trainer:7");
        c.setClubId(HypeClaim.BY_PRESS.equals(kind) ? null : 1L);
        c.setDate(MONDAY);
        c.setSeason(1889);
        c.setLo(lo);
        c.setSize(size);
        c.setHi(hi);
        c.setConfidence(0.5);
        g.getHypeClaims().add(c);
        return c;
    }

    private static String starless(String line) {
        return line.replaceAll("\\d+(\\.\\d)?( to \\d+(\\.\\d)?)? stars", "");
    }

    private static List<HypeLines.Line> lines(SaveGame g) {
        return HypeLines.paperLines(g, FROM, MONDAY, TEXT, PAPER, true);
    }

    @Test
    void aRaisedPaperClaimNamesThePaperTheManHisClubAndTheLikeness() {
        SaveGame g = world();
        claim(g, 11L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        List<HypeLines.Line> out = lines(g);
        assertEquals(1, out.size());
        assertEquals(HypeLines.Event.RAISED, out.get(0).event());
        String t = out.get(0).text();
        assertTrue(t.contains("The Athletic News") && t.contains("Smith") && t.contains("Bolton")
                && t.contains("Goodall"), t);
        assertTrue(t.contains("stars"), "a voice that judges gives its stars: " + t);
        assertTrue(t.contains("rare prospect") || t.contains("coming man") || t.contains("player for the ages"), t);
        assertFalse(t.contains("{") || t.contains("?hype_"), "no raw placeholder or key: " + t);
        assertFalse(starless(t).matches(".*\\d.*"), "no number but the stars: " + t);
        assertEquals(MONDAY, out.get(0).date());
    }

    @Test
    void theTownsTalkSpeaksWithoutAPaper() {
        SaveGame g = world();
        claim(g, 12L, HypeClaim.BY_TALK, 0.5, 0.7, 0.9);
        String t = lines(g).get(0).text();
        assertTrue(t.contains("Jones") && t.contains("Bolton") && t.contains("Goodall") && !t.contains("Athletic"), t);
    }

    @Test
    void grownFadedAndSettledClaimsEachGetTheirOwnLine() {
        SaveGame g = world();
        HypeClaim grew = claim(g, 11L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        grew.setDate(MONDAY.minusWeeks(4));
        grew.setGrownOn(MONDAY);
        HypeClaim faded = claim(g, 12L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        faded.setDate(MONDAY.minusWeeks(6));
        faded.setFadedOn(MONDAY);
        HypeClaim lived = claim(g, 13L, HypeClaim.BY_TALK, 0.65, 0.75, 0.85);
        lived.setDate(MONDAY.minusWeeks(60));
        lived.setSettled(true);
        lived.setSettledOn(MONDAY);
        lived.setLivedUp(true);
        HypeClaim bust = claim(g, 14L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        bust.setDate(MONDAY.minusWeeks(60));
        bust.setSettled(true);
        bust.setSettledOn(MONDAY);
        bust.setLivedUp(false);

        String lived1 = HypeLines.line(g, lived, HypeLines.Event.LIVED, g.getAllClubs().get(0).getPlayers().get(2), TEXT,
                "The Athletic News", true);
        assertTrue(lived1.contains("Brown") && lived1.contains("lived") || lived1.contains("right about"), lived1);
        String bust1 = HypeLines.line(g, bust, HypeLines.Event.BUST, g.getAllClubs().get(0).getPlayers().get(3), TEXT,
                "The Athletic News", true);
        assertTrue(bust1.contains("never became") && bust1.contains("Green"), bust1);
        String faded1 = HypeLines.line(g, faded, HypeLines.Event.FADED, g.getAllClubs().get(0).getPlayers().get(1), TEXT,
                "The Athletic News", true);
        assertTrue(faded1.contains("less to say") && faded1.contains("Jones") && !faded1.contains("stars"), faded1);
        String grew1 = HypeLines.line(g, grew, HypeLines.Event.GREW, g.getAllClubs().get(0).getPlayers().get(0), TEXT,
                "The Athletic News", true);
        assertTrue(grew1.contains("Smith") && grew1.contains("stars"), grew1);

        assertEquals(HypeLines.Event.GREW, HypeLines.eventOf(grew, FROM, MONDAY));
        assertEquals(HypeLines.Event.FADED, HypeLines.eventOf(faded, FROM, MONDAY));
        assertEquals(HypeLines.Event.LIVED, HypeLines.eventOf(lived, FROM, MONDAY));
        assertEquals(HypeLines.Event.BUST, HypeLines.eventOf(bust, FROM, MONDAY));

        // a number prints at most two lines, the story's endings first
        List<HypeLines.Line> out = lines(g);
        assertEquals(2, out.size());
        assertEquals(Set.of(HypeLines.Event.LIVED, HypeLines.Event.BUST),
                Set.of(out.get(0).event(), out.get(1).event()));
        for (HypeLines.Line l : out) {
            assertFalse(starless(l.text()).matches(".*\\d.*"), l.text());
        }
    }

    @Test
    void onlyTheWeekIsPrintedAndOnlyWhatEveryoneCanHear() {
        SaveGame g = world();
        HypeClaim old = claim(g, 11L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        old.setDate(FROM); // last Monday's: printed in last Monday's number
        HypeClaim staff = claim(g, 12L, HypeClaim.BY_OWN, 0.65, 0.75, 0.85);
        assertEquals(HypeClaim.BY_OWN, staff.getByKind());
        assertTrue(lines(g).isEmpty(), "last week's and the staff's talk are not in this number");
        assertEquals(1, HypeLines.paperLines(g, FROM.minusDays(7), FROM, TEXT, PAPER, true).size(),
                "it was in the number of its own week");
    }

    @Test
    void aLooseVoiceGivesARangeOfStarsAndASharpOneGivesFewer() {
        SaveGame g = world();
        HypeClaim sharp = claim(g, 11L, HypeClaim.BY_PRESS, 0.74, 0.75, 0.76);
        HypeClaim loose = claim(g, 12L, HypeClaim.BY_PRESS, 0.4, 0.7, 1.0);
        String s = HypeLines.sizePhrase(sharp, TEXT, true);
        String l = HypeLines.sizePhrase(loose, TEXT, true);
        assertTrue(s.contains(" stars") && !s.contains(" to "), s);
        assertTrue(l.contains(" to ") && l.contains("stars"), l);
        assertFalse(HypeLines.sizePhrase(loose, TEXT, false).contains("stars"), "stars off: the word alone");
    }

    @Test
    void theWordingIsStableAndBothVariantsAreUsed() {
        SaveGame g = world();
        Set<String> seen = new HashSet<>();
        for (long man = 100; man < 140; man++) {
            HypeClaim c = claim(g, man, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
            Player p = man(man, "Lad" + man);
            g.getAllClubs().get(0).getPlayers().add(p); // RG-18: a man in no club is read as a boy at school
            String a = HypeLines.line(g, c, HypeLines.Event.RAISED, p, TEXT, "The Athletic News", true);
            String b = HypeLines.line(g, c, HypeLines.Event.RAISED, p, TEXT, "The Athletic News", true);
            assertEquals(a, b, "the same claim, the same words");
            seen.add(a.contains("fancies") ? "one" : "two");
        }
        assertEquals(2, seen.size(), "both wordings come up");
    }

    @Test
    void aRaisedPublicClaimIsOneLineInThePaperOfTheWeek() {
        SaveGame g = world();
        claim(g, 11L, HypeClaim.BY_PRESS, 0.65, 0.75, 0.85);
        List<String> paper = WeeklyPaper.hypeLines(g, MONDAY, TEXT);
        assertEquals(1, paper.size(), paper.toString());
        assertTrue(paper.get(0).contains("Smith") && paper.get(0).contains("Goodall"), paper.get(0));
        assertTrue(WeeklyPaper.hypeLines(g, MONDAY.plusWeeks(1), TEXT).isEmpty(), "and not again the week after");
    }

    @Test
    void theClubsOwnStaffWriteALetterNamingTheVoiceWithItsStars() {
        SaveGame g = world();
        HypeClaim c = claim(g, 11L, HypeClaim.BY_OWN, 0.65, 0.75, 0.85);
        c.setByRole("trainer");
        c.setByName("Mr Boot");
        assertEquals(List.of(c), HypeLines.staffRaisedOn(g, g.getCurrentClub(), MONDAY));
        assertTrue(HypeLines.staffRaisedOn(g, g.getAllClubs().get(1), MONDAY).isEmpty(), "another club hears none of it");
        String[] letter = HypeLines.staffLetter(g, c, TEXT, true);
        assertNotNull(letter);
        assertTrue(letter[0].contains("The trainer, Mr Boot") && letter[0].contains("Smith"), letter[0]);
        assertTrue(letter[1].contains("Goodall") && letter[1].contains("stars"), letter[1]);
        assertFalse(starless(letter[1]).matches(".*\\d.*"), letter[1]);
        assertEquals("The trainer, Mr Boot calls him the next Goodall.", HypeLines.pageLine(c, TEXT, PAPER));
        assertEquals(1, HypeLetters.weekly(g, LocalDateTime.of(MONDAY, java.time.LocalTime.NOON), null).size());
        assertTrue(HypeLetters.weekly(g, LocalDateTime.of(MONDAY.plusDays(1), java.time.LocalTime.NOON), null).isEmpty());
    }
}
