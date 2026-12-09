package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;

/**
 * START65-12: the League Cup's opt-in. The sourced 1965-66 decliners, the AI following {@code declined}, decline and
 * enter on the edition's draw, and a cup with no {@code optIn} asking nobody.
 */
class CupOptInTests {

    private static final String BLOCK = "[{\"from\":\"1965-66\",\"optIn\":{\"levels\":[1],\"decline\":2,"
            + "\"declined\":[\"club-b\",\"club-d\"]}}]";

    @AfterEach
    void clear() {
        CupStructure.testBlocks(null, null);
    }

    private static Club club(long id, String dataId, double stature) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setDataId(dataId);
        c.setStature(stature);
        return c;
    }

    private static List<Club> clubs() {
        return new ArrayList<>(List.of(club(1, "club-a", 90), club(2, "club-b", 10), club(3, "club-c", 80),
                club(4, "club-d", 5), club(5, "club-e", 70)));
    }

    @Test
    void theShippedBlockListsTheNineSourcedDecliners() throws Exception {
        Path p = Path.of("src/main/resources/gamedata/core/competitions.json");
        JsonValue all = new JsonReader().parse(Files.readString(p));
        JsonValue cup = null;
        for (JsonValue c = all.child; c != null; c = c.next) {
            if ("football-league-cup".equals(c.getString("id", null))) {
                cup = c;
            }
        }
        assertNotNull(cup);
        CupStructure.testBlocks("football-league-cup", cup.get("structure").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        CupStructure s = CupStructure.at(1965, "football-league-cup");
        assertEquals(List.of("royal-arsenal", "chelsea", "everton", "liverpool", "newton-heath", "nottingham-forest",
                "sheffield-wednesday", "tottenham-hotspur", "wolverhampton-wanderers"), s.declined());
        assertTrue(s.sourcedSeason());
        assertFalse(CupStructure.at(1966, "football-league-cup").sourcedSeason(), "later seasons: the placeholder rule");
    }

    @Test
    void aiClubsFollowTheDeclinedListNotStature() {
        CupStructure.testBlocks("cup", BLOCK);
        CupStructure s = CupStructure.at(1965, "cup");
        List<Club> clubs = clubs();
        List<Long> out = s.decliners(clubs, 4L, c -> 1);
        assertEquals(List.of(2L), out, "club-b declines; club-d is the player's, never declined for him");
        assertTrue(s.decliners(clubs, null, c -> 1).containsAll(List.of(2L, 4L)));
        assertFalse(s.decliners(clubs, null, c -> 1).contains(1L), "the grandest club is not listed: it accepts");
    }

    @Test
    void afterTheSourcedSeasonTheStaturePlaceholderDecides() {
        CupStructure.testBlocks("cup", BLOCK);
        List<Long> out = CupStructure.at(1966, "cup").decliners(clubs(), null, c -> 1);
        assertEquals(List.of(1L, 3L), out, "the two grandest decline by the placeholder rule");
    }

    @Test
    void onlyAnOptInStructureAsksAClub() {
        CupStructure.testBlocks("cup", BLOCK);
        assertTrue(CupStructure.at(1965, "cup").asks(1));
        assertFalse(CupStructure.at(1965, "cup").asks(2), "a Second Division club is not asked");
        CupStructure.testBlocks("plain", "[{\"from\":\"1965-66\"}]");
        assertFalse(CupStructure.at(1965, "plain").optIn());
        assertFalse(CupStructure.at(1965, "plain").asks(1), "a cup with no optIn asks nobody");
        assertNull(CupOptIn.send(null, new CompetitionEdition(), CupStructure.at(1965, "plain"), null, null),
                "no letter");
        assertNull(CupOptIn.send(null, new CompetitionEdition(), null, null, null), "1888: no structure, no letter");
    }

    @Test
    void declineTakesTheClubOutOfTheDrawAndEnterKeepsIt() {
        CompetitionEdition e = new CompetitionEdition();
        e.setParticipantClubsIds(new ArrayList<>(List.of(1L, 2L, 3L)));
        e.setExemptClubsIds(new ArrayList<>(List.of(2L)));
        e.setParticipantClubs(3);

        CupOptIn.apply(null, null, e, club(2, "club-b", 1), false);
        assertEquals(List.of(1L, 3L), e.getParticipantClubsIds());
        assertEquals(2, e.getParticipantClubs());
        assertTrue(e.getExemptClubsIds().isEmpty(), "out of the draw, and no longer exempt");

        CupOptIn.apply(null, null, e, club(3, "club-c", 1), true);
        assertEquals(List.of(1L, 3L), e.getParticipantClubsIds(), "accept keeps the club");

        CupOptIn.apply(null, null, e, club(2, "club-b", 1), true);
        assertEquals(List.of(1L, 2L, 3L), e.getParticipantClubsIds(), "a club history left out may enter");
    }

    @Test
    void anAnsweredLetterCannotBeAnsweredAgain() {
        Message m = new Message();
        m.setMessageType(CupOptIn.MSG_LETTER);
        assertNull(CupOptIn.answerOf(m));
        m.setHandledChoiceKey(CupOptIn.DECLINE);
        assertEquals(Boolean.FALSE, CupOptIn.answerOf(m));
        m.setHandledChoiceKey(CupOptIn.ENTER);
        assertEquals(Boolean.TRUE, CupOptIn.answerOf(m));
    }
}
