package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Filter;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Item;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** FIX-CB65: a 1965 search for centre-backs returns men (sources name only "full-back"; the sheet is a back four). */
class CentreBackSearchTest {

    @Test
    void argentine1965SquadOfFullBacksGetsCentreHalvesAndTheSearchFindsThem() {
        assertTrue(TacticEra.modernSheet(1965, "argentina"));
        Map<String, Position> squad = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            squad.put("b" + i, Position.FULL_BACK);
        }
        squad.put("gk", Position.GOALKEEPER);
        PositionAssigner.modernBacks(squad);
        List<Item<String>> items = squad.entrySet().stream()
                .map(e -> new Item<>(e.getKey(), e.getKey(), 25, e.getValue(), 0, 1.0, 1, false, "C", 0, false))
                .toList();
        List<Item<String>> found = CandidateListData.apply(items, null, false,
                new Filter(null, false, Position.CENTRE_HALF));
        assertEquals(3, found.size());
        assertTrue(squad.values().stream().filter(p -> p == Position.FULL_BACK).count() >= 2);
    }
}
