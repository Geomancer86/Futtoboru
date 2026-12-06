package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.Json;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * SUB-01: the bench and the substitutions in the save. Both round-trip; a sheet or match from an old save (no field)
 * loads with an empty bench and no substitutions; an empty bench writes nothing, so today's saves are unchanged.
 */
class BenchSaveTests {

    private static TeamSheet sheet() {
        TeamSheet s = new TeamSheet(3L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            s.setPlayerId(i, 300L + i);
        }
        return s;
    }

    @Test
    void theBenchAndTheSubstitutionsRoundTrip() {
        Json json = SaveCodec.baseJson();
        Match m = new Match();
        m.setId(9L);
        TeamSheet s = sheet();
        s.setBench(List.of(311L, 312L));
        m.setHomeSheet(s);
        m.addSubstitution(new Substitution(3L, 43, 305L, 311L, Substitution.Reason.INJURY));

        Match back = json.fromJson(Match.class, json.toJson(m));
        assertEquals(List.of(311L, 312L), back.getHomeSheet().getBench());
        assertEquals(1, back.getSubstitutions().size());
        Substitution sub = back.getSubstitutions().get(0);
        assertEquals(3L, sub.getClubId());
        assertEquals(43, sub.getMinute());
        assertEquals(305L, sub.getOffId());
        assertEquals(311L, sub.getOnId());
        assertEquals(Substitution.Reason.INJURY, sub.getReason());
        assertEquals(json.toJson(m), json.toJson(back), "save, load, save gives the same text");
    }

    @Test
    void anOldSaveLoadsWithAnEmptyBench() {
        Json json = SaveCodec.baseJson();
        Match old = json.fromJson(Match.class, "{\"id\":4,\"homeSheet\":{\"clubId\":3,\"playerIds\":[300,301]}}");
        assertTrue(old.getHomeSheet().getBench().isEmpty());
        assertEquals(0, old.getHomeSheet().benchCount());
        assertTrue(old.getSubstitutions().isEmpty());
    }

    @Test
    void anEmptyBenchWritesNothingNew() {
        Json json = SaveCodec.baseJson();
        Match m = new Match();
        m.setId(5L);
        TeamSheet s = sheet();
        s.setBench(List.of());
        m.setHomeSheet(s);
        String text = json.toJson(m);
        assertFalse(text.contains("bench"), text);
        assertFalse(text.contains("substitutions"), text);
    }
}
