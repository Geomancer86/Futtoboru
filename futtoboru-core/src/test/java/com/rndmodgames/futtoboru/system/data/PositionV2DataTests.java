package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Position;

/** TAC65-01: the 1888 squads parse as before Positions v2 (each slot is its own data id, no v2 place appears). */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PositionV2DataTests {

    @Test
    void the1888SquadsParseIdentically() {
        GameData data = GameData.loadDefault();
        int men = 0;
        for (DataRecord sq : data.records("squad", "1888-89")) {
            Map<String, Position> positions = data.squadPositions(sq);
            JsonValue table = sq.raw("positions");
            for (JsonValue e = table == null ? null : table.child; e != null; e = e.next) {
                String id = e.getString("position", null);
                Position p = positions.get(data.resolve(GameData.PERSON, e.name));
                assertNotNull(p, sq.where() + " " + e.name);
                assertFalse(p.isV2(), sq.where() + " " + e.name);
                if (GameData.LINE_FORWARD.equals(id)) {
                    assertEquals(Position.Line.FORWARD, p.getLine(), e.name);
                } else {
                    assertEquals(id, p.getDataId(), sq.where() + " " + e.name);
                }
                men++;
            }
        }
        assertTrue(men > 200, "squads read: " + men);
    }
}
