package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.report.SubstituteWordsTests;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUB-06 (D73, ERA_RULES_1946_1966 6.5): the first substitute in the country's game is news once, with a why line;
 * a club's first is news to its own secretary once; every club's first is counted (D31); a game begun after the rule
 * claims no first.
 */
class FirstSubstitutesTests {

    private static Country england() {
        Country c = new Country();
        c.setDataId("england");
        return c;
    }

    private static SaveGame world(Club bolton, Club charlton, LocalDateTime start, Club own) {
        bolton.setCountry(england());
        charlton.setCountry(england());
        SaveGame g = SubstituteWordsTests.game(bolton, charlton);
        g.setGameStartDate(start);
        if (own != null) {
            Person owner = new Person();
            owner.setId(1L);
            owner.setCurrentClubId(own.getId());
            g.setOwner(owner);
        }
        return g;
    }

    @Test
    void theCountrysFirstSubstituteIsNewsOnce() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        SaveGame g = world(bolton, charlton, LocalDateTime.of(1965, 8, 1, 9, 0), null);
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);

        List<Message> first = FirstSubstitutes.afterMatch(g, m, null);
        assertEquals(1, first.size());
        String body = first.get(0).getPlainTextMessage();
        assertTrue(body.contains("Keith Peacock") && body.contains("Charlton Athletic") && body.contains("Mick Rose"),
                body);
        assertTrue(body.contains("Why"), "a why line: " + body);
        assertTrue(body.contains("21 August 1965"), "the real first: " + body);
        assertEquals(FirstSubstitutes.MESSAGE_TYPE, first.get(0).getMessageType());
        assertTrue(g.getAnnouncedEraEvents().contains("sub06-first:england"));
        assertTrue(g.getAnnouncedEraEvents().contains("sub06-first-club:7"), "the AI club's first is counted");

        Match again = SubstituteWordsTests.peacockMatch(bolton, charlton);
        again.setId(1966L);
        assertTrue(FirstSubstitutes.afterMatch(g, again, null).isEmpty(), "never twice");
    }

    @Test
    void aClubsFirstIsNewsToItsSecretary() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        SaveGame g = world(bolton, charlton, LocalDateTime.of(1965, 8, 1, 9, 0), bolton);
        FirstSubstitutes.afterMatch(g, SubstituteWordsTests.peacockMatch(bolton, charlton), null); // the League's

        Match ours = SubstituteWordsTests.peacockMatch(bolton, charlton);
        ours.setId(2L);
        ours.addSubstitution(new Substitution(bolton.getId(), 70, 105L, 112L, Substitution.Reason.INJURY));
        List<Message> news = FirstSubstitutes.afterMatch(g, ours, null);
        assertEquals(1, news.size(), "Charlton's second is no news; Bolton's first is");
        assertTrue(news.get(0).getTitle().contains("Bolton Wanderers"), news.get(0).getTitle());
        assertTrue(news.get(0).getPlainTextMessage().contains("Freddie Hill"), news.get(0).getPlainTextMessage());
        assertTrue(news.get(0).getPlainTextMessage().contains("Why"));
    }

    @Test
    void aGameBegunAfterTheRuleClaimsNoFirst() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        SaveGame g = world(bolton, charlton, LocalDateTime.of(1966, 7, 1, 9, 0), charlton);
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        m.setMatchDateTime(LocalDateTime.of(1966, 8, 20, 15, 0));
        // POL-01: a League match (a friendly takes the era default, which allows none before the game began)
        com.rndmodgames.futtoboru.data.Competition league = new com.rndmodgames.futtoboru.data.Competition();
        league.setId(77L);
        league.setDataId("football-league");
        g.setAllLeagues(new java.util.ArrayList<>(List.of(league)));
        m.setCompetitionId(77L);
        assertTrue(FirstSubstitutes.afterMatch(g, m, null).isEmpty());
        assertTrue(g.getAnnouncedEraEvents().contains("sub06-first:england"), "counted all the same");
    }

    @Test
    void noSubstitutionNoNews() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        SaveGame g = world(bolton, charlton, LocalDateTime.of(1888, 8, 1, 9, 0), charlton);
        Match m = new Match();
        m.setHomeClubId(bolton.getId());
        m.setAwayClubId(charlton.getId());
        assertTrue(FirstSubstitutes.afterMatch(g, m, null).isEmpty());
        assertFalse(g.getAnnouncedEraEvents().stream().anyMatch(id -> id.startsWith("sub06")));
    }
}
