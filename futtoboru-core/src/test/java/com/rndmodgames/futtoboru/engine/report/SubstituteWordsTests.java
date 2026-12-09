package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUB-06 (D73, ERA_RULES_1946_1966 6.5): the line-up and report lines of the substitutes, read from the stored match;
 * a match without a bench (every match before 1965) has none. Also holds the small world the other SUB-06 tests use.
 */
public class SubstituteWordsTests {

    /** 21 Aug 1965, the League's first day with a substitute */
    public static final LocalDateTime DAY = LocalDateTime.of(1965, 8, 21, 15, 0);

    /** The English text of the SUB-06 fragment (the bundle files themselves, so a missing key shows). */
    static final Function<String, String> TEXT = text();

    private static Function<String, String> text() {
        Properties p = new Properties();
        for (String lane : new String[] { "SUB-06", "SUB-05d" }) {
            try (java.io.Reader r = java.nio.file.Files.newBufferedReader(java.nio.file.Paths.get(
                    "src/main/resources/mods/language/fragments/en_uk/" + lane + ".properties"),
                    java.nio.charset.StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        return k -> p.containsKey(k) ? p.getProperty(k) : com.rndmodgames.localization.LanguageModLoader.getValue(k);
    }

    public static Player player(long id, String first, String last) {
        Person person = new Person();
        person.setId(id + 1000);
        person.setName(first);
        person.setLastname(last);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    /** Charlton (id 7: Rose 1 in goal, ten more 2..11, Peacock 12 and Bailey 13 in reserve) */
    public static Club charlton() {
        Club c = club(7L, "Charlton Athletic", 1);
        c.getPlayers().get(0).getPerson().setName("Mick");
        c.getPlayers().get(0).getPerson().setLastname("Rose");
        c.getPlayers().add(player(12, "Keith", "Peacock"));
        c.getPlayers().add(player(13, "Mike", "Bailey"));
        return c;
    }

    /** Bolton (id 8: men 101..111, Hill 112 in reserve) */
    public static Club bolton() {
        Club c = club(8L, "Bolton Wanderers", 101);
        c.getPlayers().add(player(112, "Freddie", "Hill"));
        return c;
    }

    private static Club club(long id, String name, long first) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setClubBalance(new BigDecimal("1000.00"));
        for (long i = first; i < first + 11; i++) {
            c.getPlayers().add(player(i, "Man", "No" + i));
        }
        return c;
    }

    public static TeamSheet sheet(Club club, long first, Long... bench) {
        TeamSheet s = new TeamSheet(club.getId(), null, null);
        for (int i = 0; i < 11; i++) {
            s.setPlayerId(i, first + i);
        }
        s.setBench(bench.length == 0 ? null : new ArrayList<>(List.of(bench)));
        return s;
    }

    /** Bolton 2 Charlton 0 on 21 Aug 1965: Peacock on for Rose (11'), Bolton's Hill named and not used */
    public static Match peacockMatch(Club bolton, Club charlton) {
        Match m = new Match();
        m.setId(1965L);
        m.setHomeClubId(bolton.getId());
        m.setAwayClubId(charlton.getId());
        m.setMatchDateTime(DAY);
        m.setIsPlayed(true);
        m.setHomeGoals(2);
        m.setAwayGoals(0);
        m.setHomeSheet(sheet(bolton, 101, 112L));
        m.setAwaySheet(sheet(charlton, 1, 12L));
        m.addSubstitution(new Substitution(charlton.getId(), 11, 1L, 12L, Substitution.Reason.INJURY));
        return m;
    }

    public static SaveGame game(Club... clubs) {
        SaveGame g = new SaveGame();
        g.setAllClubs(new ArrayList<>(List.of(clubs)));
        return g;
    }

    @Test
    void lineUpNamesWhoCameOnForWhomAndTheUnusedMan() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        SaveGame g = game(bolton, charlton);
        assertTrue(SubstituteWords.hasBench(m));
        assertEquals(List.of("Peacock for Rose 11'"), SubstituteWords.lineUp(g, m, false, TEXT));
        List<String> home = SubstituteWords.lineUp(g, m, true, TEXT);
        assertEquals(1, home.size());
        assertTrue(home.get(0).startsWith("Sub: Hill"), home.toString());
        assertEquals(List.of(112L), SubstituteWords.unused(m, true));
        assertTrue(SubstituteWords.unused(m, false).isEmpty(), "Peacock came on: not unused");
    }

    @Test
    void theKeeperChangeReadsAsSuch() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        m.addSubstitution(new Substitution(bolton.getId(), 60, 101L, 112L, Substitution.Reason.KEEPER));
        SaveGame g = game(bolton, charlton);
        assertEquals(List.of("Hill for No101 60' (keeper hurt)"), SubstituteWords.lineUp(g, m, true, TEXT));
        List<String> report = SubstituteWords.reportLines(g, m, TEXT);
        assertEquals(2, report.size());
        assertEquals("Rose could not continue after 11 minutes and Peacock came on in his place for Charlton Athletic.",
                report.get(0));
        assertTrue(report.get(1).contains("Bolton Wanderers sent on Hill"), report.get(1));
    }

    /** SUB-05d: a keeper replaced by an outfield substitute: the line-up and the report say who went in goal. */
    @Test
    void theOutfieldManWhoWentInGoalIsNamed() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        // Bolton's keeper No101 hurt at 43', No109 takes the gloves, Hill (112, outfield) plays No109's place
        m.addSubstitution(new Substitution(bolton.getId(), 43, 101L, 112L, Substitution.Reason.INJURY, 109L));
        SaveGame g = game(bolton, charlton);
        assertEquals(List.of("No109 went in goal; Hill came on for No101 43'"),
                SubstituteWords.lineUp(g, m, true, TEXT));
        List<String> report = SubstituteWords.reportLines(g, m, TEXT);
        assertEquals(2, report.size());
        assertEquals("With their keeper No101 hurt after 43 minutes, No109 went in goal for Bolton Wanderers and Hill "
                + "came on in his place.", report.get(1));
        assertEquals(List.of("Peacock for Rose 11'"), SubstituteWords.lineUp(g, m, false, TEXT), "the other side's "
                + "change reads as before");
    }

    /** SUB-05d: a change with nobody going in goal reads as before. */
    @Test
    void aNormalChangeIsUnchanged() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        SaveGame g = game(bolton, charlton);
        assertEquals(List.of("Peacock for Rose 11'"), SubstituteWords.lineUp(g, m, false, TEXT));
        assertEquals(List.of("Rose could not continue after 11 minutes and Peacock came on in his place for Charlton "
                + "Athletic."), SubstituteWords.reportLines(g, m, TEXT));
    }

    @Test
    void aMatchWithoutABenchHasNoLines() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        m.setHomeSheet(sheet(bolton, 101));
        m.setAwaySheet(sheet(charlton, 1));
        Match old = new Match();
        old.setHomeSheet(sheet(bolton, 101));
        old.setAwaySheet(sheet(charlton, 1));
        SaveGame g = game(bolton, charlton);
        assertFalse(SubstituteWords.hasBench(old));
        assertTrue(SubstituteWords.lineUp(g, old, true, TEXT).isEmpty());
        assertTrue(SubstituteWords.reportLines(g, old, TEXT).isEmpty());
        assertFalse(SubstituteWords.hasBench(new Match()));
    }

    @Test
    void theReportCarriesTheSubstitution() {
        Club bolton = bolton();
        Club charlton = charlton();
        Match m = peacockMatch(bolton, charlton);
        SaveGame g = game(bolton, charlton);
        String paragraph = MatchReport.of(g, m, TEXT).getParagraph();
        assertTrue(paragraph.contains("Peacock came on in his place"), paragraph);
    }
}
