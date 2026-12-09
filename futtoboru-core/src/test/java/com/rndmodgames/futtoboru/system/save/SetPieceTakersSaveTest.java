package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.Json;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/** TAC66-12: the named takers are an optional sheet field: they round-trip, and naming nobody writes nothing new. */
class SetPieceTakersSaveTest {

    @Test
    void namesRoundTripAndNoNamesWriteNothing() {
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        sheet.setSetPieceTakers(new SetPieceTakers());
        assertNull(sheet.getSetPieceTakers(), "an empty set of names is no names");
        Json json = SaveCodec.baseJson();
        assertFalse(json.toJson(sheet).contains("setPieceTakers"));
        sheet.setSetPieceTakers(new SetPieceTakers(5L, null, 7L, 8L, 99L));
        TeamSheet back = json.fromJson(TeamSheet.class, json.toJson(sheet));
        assertEquals(sheet.getSetPieceTakers(), back.getSetPieceTakers());
        assertEquals(sheet.getSetPieceTakers(), sheet.copy().getSetPieceTakers());
        TeamSheet old = json.fromJson(TeamSheet.class, "{\"clubId\":3,\"playerIds\":[300,301]}");
        assertNull(old.getSetPieceTakers(), "an old sheet loads with none named");
    }
}
