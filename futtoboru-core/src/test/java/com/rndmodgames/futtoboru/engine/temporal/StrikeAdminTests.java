package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.Consequences;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ASM-23b (D89): a players' strike puts the League matches of the country's clubs off (the player's and the AI's
 * alike, with a why letter for his), at most the row's cap per match; a club's bankruptcy step takes a share of its
 * books, withdraws the bank's facility, and the club page says why.
 */
class StrikeAdminTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1969, 6, 7);
    private long nextId = 100;

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Club club(SaveGame g, String name, String country) {
        Club c = new Club(name);
        c.setId(nextId++);
        c.setDataId("club-" + c.getId());
        c.setCountry(country(country));
        c.setClubBalance(BigDecimal.valueOf(1000));
        Budget b = new Budget();
        b.setFacilityLimit(BigDecimal.valueOf(500));
        c.setBudget(b);
        g.getAllClubs().add(c);
        return c;
    }

    private Match league(Club h, Club a, LocalDate day) {
        Match m = new Match();
        m.setId(nextId++);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(h.getId());
        m.setAwayClubId(a.getId());
        m.setMatchDateTime(day.atTime(LocalTime.of(15, 0)));
        m.setIsAccepted(true);
        h.getScheduledMatches().add(m);
        a.getScheduledMatches().add(m);
        return m;
    }

    private static void strike(SaveGame g, String country) {
        PoliticsState.of(g).consequences().put("assoc/player/" + DAY.minusDays(7) + "/cons-players-strike",
                "players-strike|" + DAY.plusMonths(2) + "|" + country);
    }

    @Test
    void aStrikePutsTheCountrysLeagueMatchesOffForPlayerAndAiAlikeWithAWhyLetter() {
        SaveGame g = new SaveGame();
        Club mine = club(g, "Mine", "argentina");
        Club rival = club(g, "Rival", "argentina");
        Club ai1 = club(g, "Ai One", "argentina");
        Club ai2 = club(g, "Ai Two", "argentina");
        Club far1 = club(g, "Far One", "england");
        Club far2 = club(g, "Far Two", "england");
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        Match m1 = league(mine, rival, DAY);
        Match m2 = league(ai1, ai2, DAY);
        Match m3 = league(far1, far2, DAY);
        List<Message> letters = new ArrayList<>();

        assertTrue(Postponements.strikeDaily(g, DAY, letters::add).isEmpty(), "no strike, no change");
        strike(g, "argentina");
        List<Match> off = Postponements.strikeDaily(g, DAY, letters::add);
        assertEquals(2, off.size());
        assertTrue(m1.getMatchDateTime().toLocalDate().isAfter(DAY));
        assertTrue(m2.getMatchDateTime().toLocalDate().isAfter(DAY), "an AI club's match too (D31)");
        assertEquals(Postponements.STRIKE_WHY, m2.getPostponedWhy());
        assertEquals(DAY.atTime(15, 0), m3.getMatchDateTime().minusDays(0), "another country's clubs play on");
        assertEquals(1, letters.size(), "only his club's match writes to him");
        assertTrue(letters.get(0).getPlainTextMessage().contains("players are on strike"));
    }

    @Test
    void aMatchAlreadyPutOffTheCapIsPlayedAndAStrikeEnds() {
        SaveGame g = new SaveGame();
        Club a = club(g, "A", "argentina");
        Club b = club(g, "B", "argentina");
        strike(g, "argentina");
        Match m = league(a, b, DAY);
        m.setPostponements(Consequences.strikeCap("argentina", DAY));
        assertTrue(Postponements.strikeDaily(g, DAY, null).isEmpty(), "the fixture is never lost: it is played");
        assertEquals(DAY.atTime(15, 0), m.getMatchDateTime());
        Match later = league(a, b, DAY.plusMonths(3));
        assertTrue(Postponements.strikeDaily(g, DAY.plusMonths(3), null).isEmpty(), "the strike is over");
        assertEquals(DAY.plusMonths(3).atTime(15, 0), later.getMatchDateTime());
    }

    @Test
    void aBankruptcyStepTakesBooksAndCreditFromPlayerAndAiClubAlikeAndSaysWhy() {
        SaveGame g = new SaveGame();
        g.setGameDate(DAY.atTime(4, 0));
        Club mine = club(g, "Mine", "argentina");
        Club ai = club(g, "Ai", "argentina");
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        Consequences.Rule row = Consequences.available("argentina", DAY).stream()
                .filter(r -> r.kind().equals(Consequences.BANKRUPTCY)).findFirst().orElseThrow();
        assertNull(Consequences.administrationLine(g, mine), "a sound club says nothing");
        for (Club c : List.of(mine, ai)) {
            List<Message> sent = new ArrayList<>();
            assertEquals(1, Consequences.bankrupt(g, c, row, DAY, sent, null));
            assertEquals(BigDecimal.valueOf(1000).subtract(BigDecimal.valueOf(1000 * row.seizeShare()))
                    .setScale(0), c.getClubBalance().setScale(0), "the creditors took their share");
            assertEquals(0, c.getBudget().getFacilityLimit().signum(), "the bank's credit is gone");
            assertTrue(Consequences.creditEnded(g, c));
            String line = Consequences.administrationLine(g, c);
            assertNotNull(line);
            assertTrue(line.contains("step 1"), line);
            assertEquals(c == mine ? 1 : 0, sent.size(), "his club's trouble writes to him; an AI club's does not");
        }
        Club sound = club(g, "Sound", "argentina");
        assertFalse(Consequences.creditEnded(g, sound));
        assertEquals(500, sound.getBudget().getFacilityLimit().intValue());
    }
}
