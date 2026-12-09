package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.Json;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.schedule.FixtureTags;

/**
 * CONT-07: the competition kind of a match and of a competition in the save. CONTINENTAL round-trips; a record from an
 * older save (no field) loads as DOMESTIC; a domestic record writes nothing new, so the save version stays.
 */
class CompetitionKindSaveTests {

    @Test
    void theKindParsesWithDomesticAsTheDefault() {
        assertEquals(CompetitionKind.CONTINENTAL, CompetitionKind.of("CONTINENTAL"));
        assertEquals(CompetitionKind.CONTINENTAL, CompetitionKind.of(" continental "));
        assertEquals(CompetitionKind.DOMESTIC, CompetitionKind.of(null));
        assertEquals(CompetitionKind.DOMESTIC, CompetitionKind.of(""));
        assertEquals(CompetitionKind.DOMESTIC, CompetitionKind.of("INTERGALACTIC"));
        assertNull(CompetitionKind.DOMESTIC.saved());
        assertEquals("CONTINENTAL", CompetitionKind.CONTINENTAL.saved());
    }

    @Test
    void aContinentalMatchAndCompetitionRoundTrip() {
        Json json = SaveCodec.baseJson();
        Match m = new Match();
        m.setId(9L);
        m.setMatchType(Match.CUP_MATCH);
        m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        Match back = json.fromJson(Match.class, json.toJson(m));
        assertTrue(back.isContinental());
        assertEquals(CompetitionKind.CONTINENTAL, back.getCompetitionKind());
        assertEquals(json.toJson(m), json.toJson(back), "save, load, save gives the same text");

        Competition c = new Competition();
        c.setId(4L);
        c.setCompetitionType(Competition.COMPETITION_CUP);
        c.setKind(CompetitionKind.CONTINENTAL);
        Competition cBack = json.fromJson(Competition.class, json.toJson(c));
        assertTrue(cBack.isContinental());
    }

    @Test
    void anOldSaveLoadsAsDomestic() {
        Json json = SaveCodec.baseJson();
        Match old = json.fromJson(Match.class, "{\"id\":4,\"matchType\":" + Match.CUP_MATCH + "}");
        assertEquals(CompetitionKind.DOMESTIC, old.getCompetitionKind());
        assertFalse(old.isContinental());
        Competition oldCup = json.fromJson(Competition.class, "{\"id\":2,\"competitionType\":\"CUP\"}");
        assertEquals(CompetitionKind.DOMESTIC, oldCup.getKind());
    }

    @Test
    void aDomesticRecordWritesNothingNew() {
        Json json = SaveCodec.baseJson();
        Match m = new Match();
        m.setId(5L);
        m.setCompetitionKind(CompetitionKind.DOMESTIC);
        assertFalse(json.toJson(m).contains("competitionKind"), json.toJson(m));
        Competition c = new Competition();
        c.setId(6L);
        c.setKind(CompetitionKind.DOMESTIC);
        assertFalse(json.toJson(c).contains("\"kind\""), json.toJson(c));
    }

    @Test
    void aContinentalTieCarriesTheContinentalTagNotTheCupTag() {
        Match tie = new Match();
        tie.setMatchType(Match.CUP_MATCH);
        tie.setCompetitionKind(CompetitionKind.CONTINENTAL);
        assertFalse(FixtureTags.isCup(tie));
        assertTrue(FixtureTags.isContinental(tie));
        assertEquals(List.of(FixtureTags.Tag.CONTINENTAL), FixtureTags.of(null, tie));

        Match domestic = new Match();
        domestic.setMatchType(Match.CUP_MATCH);
        assertEquals(List.of(FixtureTags.Tag.CUP), FixtureTags.of(null, domestic));
        assertFalse(FixtureTags.isContinental(null));
    }
}
