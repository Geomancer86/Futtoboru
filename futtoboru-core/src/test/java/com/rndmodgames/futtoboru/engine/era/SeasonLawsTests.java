package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** START65-13: the laws of the season are what EraRules returns for the date; 1888 has none. */
class SeasonLawsTests extends BaseTest {

    private static final LocalDate START_1965 = LocalDate.of(1965, 8, 21);

    @Test
    void theLetterListsTheRulesEraRulesReturnsFor1965() {
        EraProfile.Resolved era = EraRules.at(START_1965, "england", "football-league");
        assertEquals("INJURY", era.getString("rules.substituteReason"));
        assertEquals(1, era.getInt("rules.maxSubstitutes"));
        Message m = SeasonLaws.letter(START_1965.atTime(9, 0), "england");
        assertNotNull(m);
        assertEquals("Laws of 1965-66", m.getTitle());
        String text = m.getPlainTextMessage();
        assertTrue(text.contains("1 substitute may be named, and only for an injured man"), text);
        assertTrue(text.contains(era.getInt("league.pointsWin") + " points for a win"), text);
        assertTrue(text.contains("goal average"), text);
        assertTrue(text.contains("fewer than " + era.getInt("rules.offsideOpponents") + " opponents"), text);
        assertEquals(0, era.getInt("league.maxWagePerWeek"));
        assertTrue(text.contains("No maximum wage"), text);
        assertTrue(text.contains("League Cup final is played over two legs"), text);
        assertEquals(SeasonLaws.lines(START_1965).size(), text.lines().filter(l -> l.startsWith("- ")).count());
    }

    @Test
    void anySubstituteReasonShowsFrom1967() {
        List<String> lines = SeasonLaws.lines(LocalDate.of(1967, 8, 19));
        assertTrue(lines.get(0).contains("for any reason"), lines.get(0));
    }

    /** START65-14: a career opens on 1 April, before the rule's 21 August: the start still lists the season's laws */
    @Test
    void aStartOnTheFirstOfAprilListsTheSeasonsLaws() {
        LocalDateTime start = LocalDateTime.of(1965, 4, 1, 4, 0);
        assertEquals(SeasonLaws.lines(START_1965), SeasonLaws.lines(start.toLocalDate()));
        assertNotNull(SeasonLaws.letter(start, "england"));
        assertTrue(SeasonLaws.lines(LocalDate.of(1888, 4, 1)).isEmpty(), "nothing new on an 1888 start");
    }

    @Test
    void aStartIn1888GetsNoLawsLetter() {
        LocalDateTime start = LocalDateTime.of(1888, 9, 8, 9, 0);
        assertTrue(SeasonLaws.lines(start.toLocalDate()).isEmpty());
        assertNull(SeasonLaws.letter(start, "england"));
        assertFalse(SeasonLaws.lines(START_1965).isEmpty());
    }
}
